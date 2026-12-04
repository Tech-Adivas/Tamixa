package com.tamixa.game.rhymecatcher

import com.tamixa.application.port.PreferencesPort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Personal record for one existing rhyme, keyed by its original rhyme ID. */
@Serializable
data class RhymeCatcherRecord(
    val rhymeId: Long,
    val bestScore: Int = 0,
    val stars: Int = 0,
    val timesCompleted: Int = 0,
    val lastScore: Int = 0,
    val bestWordsCaught: Int = 0,
)

/**
 * Device-local Rhymes Catcher records (best score / stars per rhyme), separate from rhyme-learning data.
 * Stars and coins balances are NOT kept here: they come from the shared Tamixa reward service
 * ([com.tamixa.game.rewards.TamixaRewardRepository]).
 */
@Serializable
data class RhymeCatcherProgress(
    val records: Map<Long, RhymeCatcherRecord> = emptyMap(),
    /** The session in progress (resumable after the app closes); null when none. */
    val active: ActiveCatcherSession? = null,
    /** Lines that were blanks in the last session of each rhyme, so the next session picks others. */
    val lastBlankLines: Map<Long, List<Int>> = emptyMap(),
) {
    val completedRhymes: Int get() = records.values.count { it.timesCompleted > 0 }

    fun recordFor(rhymeId: Long): RhymeCatcherRecord? = records[rhymeId]

    companion object {
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

        fun decode(raw: String): RhymeCatcherProgress =
            if (raw.isBlank()) RhymeCatcherProgress() else runCatching { json.decodeFromString(serializer(), raw) }.getOrDefault(RhymeCatcherProgress())

        fun encode(p: RhymeCatcherProgress): String = json.encodeToString(serializer(), p)
    }
}

/** A resumable session: same rhyme, same lyrics version, same blanks (seed), next challenge and outcomes so far. */
@Serializable
data class ActiveCatcherSession(
    val rhymeId: Long,
    val lyricsVersion: Int,
    val seed: Int,
    /** The lyric lines chosen as blanks — kept so a resumed session has exactly the same blanks. */
    val blankLines: List<Int> = emptyList(),
    val challengeIndex: Int,
    val outcomes: Map<Int, ChallengeOutcome> = emptyMap(),
)

/** This play's result for the rhyme (the game's own star rating; Tamixa rewards are decided by the server). */
data class CatcherResult(
    val stars: Int,
    val personalBest: Int,
    /** True when this run beat an earlier best (first runs set a best but do not "beat" one). */
    val beatPersonalBest: Boolean,
)

object CatcherProgressRules {
    fun apply(progress: RhymeCatcherProgress, rhymeId: Long, summary: SessionSummary): Pair<RhymeCatcherProgress, CatcherResult> {
        val old = progress.records[rhymeId]
        val beat = old != null && old.timesCompleted > 0 && summary.score > old.bestScore
        val stars = CatcherRewards.stars(summary.score)
        val record = RhymeCatcherRecord(
            rhymeId = rhymeId,
            bestScore = maxOf(old?.bestScore ?: 0, summary.score),
            stars = maxOf(old?.stars ?: 0, stars),
            timesCompleted = (old?.timesCompleted ?: 0) + 1,
            lastScore = summary.score,
            bestWordsCaught = maxOf(old?.bestWordsCaught ?: 0, summary.correctWords),
        )
        val finished = progress.copy(records = progress.records + (rhymeId to record), active = progress.active?.takeIf { it.rhymeId != rhymeId })
        return finished to CatcherResult(stars, record.bestScore, beat)
    }
}

/** Loads and saves [RhymeCatcherProgress] through [PreferencesPort] (DataStore / NSUserDefaults). */
class RhymeCatcherProgressStore(private val preferences: PreferencesPort) {
    private val _progress = MutableStateFlow(RhymeCatcherProgress())
    val progress: StateFlow<RhymeCatcherProgress> = _progress.asStateFlow()
    private val mutex = Mutex()
    private var loaded = false

    suspend fun load(): RhymeCatcherProgress = mutex.withLock {
        if (!loaded) {
            _progress.value = runCatching { RhymeCatcherProgress.decode(preferences.getRhymeCatcherProgress()) }
                .onFailure { println("RhymeCatcherProgressStore: load failed (${it::class.simpleName})") }
                .getOrDefault(RhymeCatcherProgress())
            loaded = true
        }
        _progress.value
    }

    /** Remembers the session in progress so it can be resumed (blanks stay the same). */
    suspend fun saveActive(session: ActiveCatcherSession, blankLines: List<Int>) = update { p ->
        p.copy(active = session, lastBlankLines = p.lastBlankLines + (session.rhymeId to blankLines))
    }

    suspend fun clearActive(rhymeId: Long) = update { p -> if (p.active?.rhymeId == rhymeId) p.copy(active = null) else p }

    private suspend fun update(change: (RhymeCatcherProgress) -> RhymeCatcherProgress) {
        load()
        mutex.withLock {
            val updated = change(_progress.value)
            _progress.value = updated
            runCatching { preferences.setRhymeCatcherProgress(RhymeCatcherProgress.encode(updated)) }
                .onFailure { println("RhymeCatcherProgressStore: save failed (${it::class.simpleName})") }
        }
    }

    /** Saves a finished rhyme against its original [rhymeId] and returns this play's result. */
    suspend fun recordCompletion(rhymeId: Long, summary: SessionSummary): CatcherResult {
        load()
        return mutex.withLock {
            val (updated, reward) = CatcherProgressRules.apply(_progress.value, rhymeId, summary)
            _progress.value = updated
            runCatching { preferences.setRhymeCatcherProgress(RhymeCatcherProgress.encode(updated)) }
                .onFailure { println("RhymeCatcherProgressStore: save failed (${it::class.simpleName})") }
            reward
        }
    }
}
