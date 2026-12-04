package com.tamixa.discovery

import com.tamixa.application.port.PreferencesPort
import com.tamixa.util.TamixaLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Where published discoveries come from. Throws when unreachable (the device then works from its cached queue). */
interface DiscoveryContentSource {
    /** Published discoveries in editorial order (the order the library should be explored). */
    suspend fun publishedLibrary(): List<Discovery>
}

/** The child the discoveries are for. Siblings get separate ids, so separate histories. */
data class DiscoveryProfile(val id: String, val ageGroup: AgeGroup)

interface DiscoveryProfileProvider {
    /** Null when unknown right now (offline / signed out); the last known profile is used instead. */
    suspend fun current(): DiscoveryProfile?
}

fun interface DiscoveryAnalytics {
    /** Ids only — never content, answers text or anything that could profile the child's interests. */
    fun track(event: String, discoveryId: String?, extra: String?)
}

/** What the Home banner shows. */
sealed interface TodayState {
    data object Loading : TodayState
    data class Ready(val discovery: Discovery, val opened: Boolean, val ageGroup: AgeGroup) : TodayState
    /** Every published discovery in the volume has been shown: no random repeats as "new". */
    data class VolumeExplored(val volume: Int) : TodayState
    /** Nothing cached and nothing reachable (first launch offline). */
    data object Unavailable : TodayState
}

/**
 * "Do You Know?" repository: daily assignment, the ~7-item offline queue, per-profile history, My Discoveries and
 * Remember? reviews. Persisted as one JSON value through [PreferencesPort], like the games.
 */
class DoYouKnowRepository(
    private val preferences: PreferencesPort,
    private val source: DiscoveryContentSource,
    private val profiles: DiscoveryProfileProvider,
    private val analytics: DiscoveryAnalytics = DiscoveryAnalytics { _, _, _ -> },
    private val now: () -> Long = { kotlinx.datetime.Clock.System.now().toEpochMilliseconds() },
    private val zone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) {
    private val _save = MutableStateFlow(DiscoverySave())
    val save: StateFlow<DiscoverySave> = _save.asStateFlow()
    private val mutex = Mutex()
    private var loaded = false
    private var lastProfile: DiscoveryProfile? = null
    private var lastRefillAt = Long.MIN_VALUE / 2

    private fun localToday(): LocalDate = Instant.fromEpochMilliseconds(now()).toLocalDateTime(zone()).date

    private suspend fun load() {
        mutex.withLock {
            if (loaded) return
            _save.value = runCatching { DiscoverySave.decode(preferences.getDiscoveryData()) }.getOrDefault(DiscoverySave())
            loaded = true
        }
    }

    private suspend fun update(change: (DiscoverySave) -> DiscoverySave): DiscoverySave {
        load()
        return mutex.withLock {
            val next = change(_save.value)
            _save.value = next
            runCatching { preferences.setDiscoveryData(DiscoverySave.encode(next)) }
                .onFailure { TamixaLog.w(TAG, "save failed (${it::class.simpleName})", it) }
            next
        }
    }

    private suspend fun updateProfile(profileId: String, change: (ProfileDiscoveryState) -> ProfileDiscoveryState) =
        update { s -> s.copy(profiles = s.profiles + (profileId to change(s.profile(profileId)))) }

    /** The active child, or the last known one when offline. */
    suspend fun profile(): DiscoveryProfile {
        val resolved = runCatching { profiles.current() }.getOrNull()
        if (resolved != null) lastProfile = resolved
        return resolved ?: lastProfile ?: DiscoveryProfile(DEVICE_PROFILE, AgeGroup.Age7to10)
    }

    fun discovery(id: String): Discovery? = _save.value.cachedContent[id]

    // ---------- Queue ----------

    /**
     * Tops the profile's queue up to [QUEUE_SIZE] published, unseen, assignable items and caches their content.
     * Returns false when the source could not be reached (the existing queue keeps working offline).
     */
    suspend fun refillQueue(profileId: String): Boolean {
        load()
        val library = try {
            source.publishedLibrary()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            TamixaLog.w(TAG, "content source unavailable (${e::class.simpleName}); using cached queue")
            return false
        }
        lastRefillAt = now()
        val today = localToday()
        val at = now()
        update { s ->
            val p = s.profile(profileId)
            val shown = p.history.values.filter { it.firstAssignedDate != null }.map { it.discoveryId }.toSet()
            val fresh = library.filter { it.isAssignable(today) && it.id !in shown }
            val kept = p.queue.filter { q -> fresh.any { it.id == q.discoveryId } }
            val added = fresh.filter { f -> kept.none { it.discoveryId == f.id } }.take((QUEUE_SIZE - kept.size).coerceAtLeast(0))
            val queue = (kept.map { it.discoveryId } + added.map { it.id }).mapIndexed { i, id ->
                val d = library.first { it.id == id }
                DiscoveryQueueItem(id, i, kept.firstOrNull { it.discoveryId == id }?.downloadedAt ?: at, d.contentVersion)
            }
            // Cache queued content; refresh cached copies of anything already viewed (keeps original asOf when removed).
            val cached = s.cachedContent + library.filter { d -> queue.any { it.discoveryId == d.id } || d.id in s.cachedContent }.associateBy { it.id }
            s.copy(
                profiles = s.profiles + (profileId to p.copy(queue = queue)),
                cachedContent = cached,
                exhaustedVolumes = if (fresh.isEmpty()) s.exhaustedVolumes + (profileId to (library.maxOfOrNull { it.volume } ?: 1)) else s.exhaustedVolumes - profileId,
            )
        }
        return true
    }

    // ---------- Today ----------

    /**
     * Today's discovery for the profile, assigning one on the first open of a new local day. Reopening the app,
     * switching tabs or restarting the device returns the same one. Missed days consume nothing; a clock moved
     * backwards keeps the current assignment.
     */
    suspend fun today(profile: DiscoveryProfile): TodayState {
        load()
        val today = localToday()
        val state = _save.value.profile(profile.id)
        val current = state.assignment
        val stays = current != null && (current.localDate == today || (state.lastAssignedDate != null && today < state.lastAssignedDate))
        if (stays) {
            // Keep the queue topped up for offline days ahead, without changing today's card.
            if (now() - lastRefillAt > REFILL_INTERVAL_MS) refillQueue(profile.id)
            return readyOrFallback(profile, current!!.discoveryId)
        }

        refillQueue(profile.id)
        val s = _save.value
        val p = s.profile(profile.id)
        val candidates = p.queue.sortedBy { it.queuePosition }.mapNotNull { s.cachedContent[it.discoveryId] }
        val chosen = DailySelector.select(candidates, p, today, categoryOf = { s.cachedContent[it]?.category })
        if (chosen == null) {
            s.exhaustedVolumes[profile.id]?.let { return TodayState.VolumeExplored(it) }
            // Offline with nothing new cached: show the last valid discovery rather than an empty banner.
            return current?.let { readyOrFallback(profile, it.discoveryId) } ?: TodayState.Unavailable
        }
        val at = now()
        updateProfile(profile.id) { ps ->
            val h = ps.history[chosen.id] ?: DiscoveryHistory(chosen.id)
            ps.copy(
                assignment = DailyAssignment(today, chosen.id, at),
                lastAssignedDate = today,
                history = ps.history + (chosen.id to h.copy(firstAssignedDate = today)),
                queue = ps.queue.filterNot { it.discoveryId == chosen.id }.mapIndexed { i, q -> q.copy(queuePosition = i) },
            )
        }
        analytics.track("daily_discovery_assigned", chosen.id, null)
        return TodayState.Ready(chosen, opened = false, ageGroup = profile.ageGroup)
    }

    private fun readyOrFallback(profile: DiscoveryProfile, id: String): TodayState {
        val d = _save.value.cachedContent[id] ?: return TodayState.Unavailable
        val opened = _save.value.profile(profile.id).history[id]?.firstViewedAt != null
        return TodayState.Ready(d, opened, profile.ageGroup)
    }

    /** The child opened a discovery: saved to My Discoveries; on the first view, reviews are scheduled for day 2 and 7. */
    suspend fun markViewed(profileId: String, discoveryId: String) {
        val at = now()
        val date = localToday()
        val z = zone()
        val firstTime = _save.value.profile(profileId).history[discoveryId]?.firstViewedAt == null
        updateProfile(profileId) { ps ->
            val h = ps.history[discoveryId] ?: DiscoveryHistory(discoveryId)
            ps.copy(history = ps.history + (discoveryId to ReviewScheduler.schedule(h, at, date, z)))
        }
        analytics.track(if (firstTime) "daily_discovery_opened" else "daily_discovery_reopened", discoveryId, null)
    }

    fun myDiscoveries(profileId: String): List<Pair<DiscoveryHistory, Discovery>> =
        _save.value.profile(profileId).myDiscoveries.mapNotNull { h -> _save.value.cachedContent[h.discoveryId]?.let { h to it } }

    // ---------- Remember? ----------

    fun dueReview(profileId: String): Pair<DueReview, Discovery>? {
        val review = ReviewScheduler.due(_save.value.profile(profileId), now(), localToday()) ?: return null
        val d = _save.value.cachedContent[review.discoveryId] ?: return null
        return review to d
    }

    suspend fun completeReview(profileId: String, review: DueReview, correct: Boolean) {
        val at = now()
        val date = localToday()
        updateProfile(profileId) { ps ->
            val h = ps.history[review.discoveryId] ?: return@updateProfile ps
            ps.copy(history = ps.history + (review.discoveryId to ReviewScheduler.complete(h, review.kind, correct, at)), lastReviewDate = date)
        }
        val kind = if (review.kind == ReviewKind.Day2) "day2" else "day7"
        analytics.track("remember_review_answered", review.discoveryId, kind)
        if (correct) analytics.track("remember_review_correct", review.discoveryId, kind)
        analytics.track("remember_completed", review.discoveryId, kind)
    }

    fun trackReviewShown(review: DueReview) =
        analytics.track("remember_review_shown", review.discoveryId, if (review.kind == ReviewKind.Day2) "day2" else "day7")

    fun track(event: String, discoveryId: String?) = analytics.track(event, discoveryId, null)

    companion object {
        const val QUEUE_SIZE = 7
        private const val REFILL_INTERVAL_MS = 60 * 60 * 1000L
        const val DEVICE_PROFILE = "device"
        private const val TAG = "DoYouKnow"
    }
}
