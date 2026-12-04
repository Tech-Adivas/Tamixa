package com.tamixa.discovery

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One spaced review of a discovery (day 2 or day 7 after it was first viewed). */
@Serializable
data class ReviewSlot(val dueAt: Long, val completedAt: Long? = null, val correct: Boolean? = null) {
    val done: Boolean get() = completedAt != null
}

/**
 * What one profile did with one discovery. Deliberately minimal: no dwell time, open counts or category tallies —
 * nothing that could become a behavioural interest profile.
 */
@Serializable
data class DiscoveryHistory(
    val discoveryId: String,
    /** Local date it was assigned as the main Daily Discovery (it is never assigned as new again). */
    val firstAssignedDate: LocalDate? = null,
    val firstViewedAt: Long? = null,
    val lastViewedAt: Long? = null,
    val review2Day: ReviewSlot? = null,
    val review7Day: ReviewSlot? = null,
    val savedToDiscoveries: Boolean = false,
)

/** The discovery fixed for one local day, so Home shows the same one all day. */
@Serializable
data class DailyAssignment(val localDate: LocalDate, val discoveryId: String, val assignedAt: Long)

/** A published discovery downloaded and ready on the device (about 7 are kept so the feature works offline). */
@Serializable
data class DiscoveryQueueItem(val discoveryId: String, val queuePosition: Int, val downloadedAt: Long, val contentVersion: Int)

@Serializable
data class ProfileDiscoveryState(
    val profileId: String,
    val assignment: DailyAssignment? = null,
    /** Last local date anything was assigned; a clock moved backwards never assigns twice. */
    val lastAssignedDate: LocalDate? = null,
    val history: Map<String, DiscoveryHistory> = emptyMap(),
    val queue: List<DiscoveryQueueItem> = emptyList(),
    /** Local date of the last completed Remember? (only one review per day, so they never stack up). */
    val lastReviewDate: LocalDate? = null,
) {
    /** Categories of past Daily Discoveries, most recent first (for variety only — never for interest inference). */
    fun recentDailyIds(): List<String> =
        history.values.filter { it.firstAssignedDate != null }.sortedByDescending { it.firstAssignedDate }.map { it.discoveryId }

    val myDiscoveries: List<DiscoveryHistory>
        get() = history.values.filter { it.savedToDiscoveries }.sortedByDescending { it.firstViewedAt ?: 0 }
}

/** Everything "Do You Know?" keeps on the device: per-profile state plus cached content for offline use. */
@Serializable
data class DiscoverySave(
    val version: Int = 1,
    val profiles: Map<String, ProfileDiscoveryState> = emptyMap(),
    /** Downloaded discoveries (queue + viewed ones), so today's card, My Discoveries and reviews work offline. */
    val cachedContent: Map<String, Discovery> = emptyMap(),
    /** Profile id → volume whose published discoveries have all been shown to that profile. */
    val exhaustedVolumes: Map<String, Int> = emptyMap(),
) {
    fun profile(id: String): ProfileDiscoveryState = profiles[id] ?: ProfileDiscoveryState(id)

    companion object {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = false; explicitNulls = false }

        fun encode(save: DiscoverySave): String = json.encodeToString(serializer(), save)

        fun decode(text: String): DiscoverySave =
            if (text.isBlank()) DiscoverySave() else runCatching { json.decodeFromString(serializer(), text) }.getOrElse { DiscoverySave() }
    }
}
