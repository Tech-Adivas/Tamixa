package com.tamixa.game.tangram

import com.tamixa.application.port.PreferencesPort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Best result for one level. */
data class TangramLevelResult(val stars: Int, val bestMoves: Int, val fewestHintSteps: Int)

/** Device-local Tangram progress: completed levels with their best results. */
data class TangramProgress(val results: Map<Int, TangramLevelResult> = emptyMap()) {
    val completedCount: Int get() = results.size
    val totalStars: Int get() = results.values.sumOf { it.stars }

    /** Level 1 is always open; finishing a level opens the next one. */
    val highestUnlocked: Int get() = ((results.keys.maxOrNull() ?: 0) + 1).coerceAtMost(TangramLevels.count)

    fun isUnlocked(level: Int): Boolean = level in 1..highestUnlocked || results.containsKey(level)
    fun resultFor(level: Int): TangramLevelResult? = results[level]

    /** Keeps the best of the old and new result (stars up, moves / hints down). */
    fun withResult(level: Int, moves: Int, hintSteps: Int): TangramProgress {
        val new = TangramLevelResult(TangramEngine.stars(hintSteps), moves, hintSteps)
        val old = results[level]
        val best = if (old == null) new else TangramLevelResult(
            stars = maxOf(old.stars, new.stars),
            bestMoves = minOf(old.bestMoves, new.bestMoves),
            fewestHintSteps = minOf(old.fewestHintSteps, new.fewestHintSteps),
        )
        return copy(results = results + (level to best))
    }

    /** "v1|level:stars:moves:hints,..." — tiny and forward-compatible. */
    fun encode(): String =
        "v1|" + results.entries.sortedBy { it.key }
            .joinToString(",") { (n, r) -> "$n:${r.stars}:${r.bestMoves}:${r.fewestHintSteps}" }

    companion object {
        /** Unknown / corrupt data gives empty progress (never crashes the game). */
        fun decode(raw: String): TangramProgress {
            if (!raw.startsWith("v1|")) return TangramProgress()
            val map = raw.removePrefix("v1|").split(',').mapNotNull { row ->
                val f = row.split(':').mapNotNull { it.trim().toIntOrNull() }
                if (f.size != 4 || f[0] !in 1..TangramLevels.count || f[1] !in 1..3) null
                else f[0] to TangramLevelResult(f[1], f[2].coerceAtLeast(0), f[3].coerceAtLeast(0))
            }.toMap()
            return TangramProgress(map)
        }
    }
}

/** Loads and saves [TangramProgress] through [PreferencesPort] (DataStore / NSUserDefaults). */
class TangramProgressStore(private val preferences: PreferencesPort) {
    private val _progress = MutableStateFlow(TangramProgress())
    val progress: StateFlow<TangramProgress> = _progress.asStateFlow()
    private val mutex = Mutex()
    private var loaded = false

    suspend fun load(): TangramProgress = mutex.withLock {
        if (!loaded) {
            _progress.value = runCatching { TangramProgress.decode(preferences.getTangramProgress()) }
                .onFailure { println("TangramProgressStore: load failed (${it::class.simpleName})") }
                .getOrDefault(TangramProgress())
            loaded = true
        }
        _progress.value
    }

    /** Records a finished level and returns the stars earned this time. */
    suspend fun recordCompletion(level: Int, moves: Int, hintSteps: Int): Int {
        load()
        mutex.withLock {
            val updated = _progress.value.withResult(level, moves, hintSteps)
            _progress.value = updated
            runCatching { preferences.setTangramProgress(updated.encode()) }
                .onFailure { println("TangramProgressStore: save failed (${it::class.simpleName})") }
        }
        return TangramEngine.stars(hintSteps)
    }
}
