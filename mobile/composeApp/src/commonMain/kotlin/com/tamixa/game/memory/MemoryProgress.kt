package com.tamixa.game.memory

import com.tamixa.application.port.PreferencesPort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Best result for one level. */
data class MemoryLevelResult(val stars: Int, val bestMoves: Int, val bestTimeMs: Long)

/** Device-local Memory Match progress: completed levels with their best results, plus the sound setting. */
data class MemoryMatchProgress(
    val results: Map<Int, MemoryLevelResult> = emptyMap(),
    val soundOn: Boolean = true,
) {
    val completedCount: Int get() = results.size
    val totalStars: Int get() = results.values.sumOf { it.stars }

    /** Level 1 is always open; finishing a level opens the next one. */
    val highestUnlocked: Int get() = ((results.keys.maxOrNull() ?: 0) + 1).coerceAtMost(MemoryLevels.count)

    fun isUnlocked(level: Int): Boolean = level in 1..highestUnlocked || results.containsKey(level)
    fun isCompleted(level: Int): Boolean = results.containsKey(level)
    fun resultFor(level: Int): MemoryLevelResult? = results[level]

    /** Records a finish, keeping the best of old and new (stars up, moves / time down). Unlocks the next level. */
    fun withResult(level: Int, stars: Int, moves: Int, timeMs: Long): MemoryMatchProgress {
        val new = MemoryLevelResult(stars.coerceIn(1, 3), moves.coerceAtLeast(0), timeMs.coerceAtLeast(0))
        val old = results[level]
        val best = if (old == null) new else MemoryLevelResult(
            stars = maxOf(old.stars, new.stars),
            bestMoves = minOf(old.bestMoves, new.bestMoves),
            bestTimeMs = minOf(old.bestTimeMs, new.bestTimeMs),
        )
        return copy(results = results + (level to best))
    }

    /** "v1|s1|level:stars:moves:timeMs,..." — tiny and forward-compatible. */
    fun encode(): String =
        "v1|s${if (soundOn) 1 else 0}|" + results.entries.sortedBy { it.key }
            .joinToString(",") { (n, r) -> "$n:${r.stars}:${r.bestMoves}:${r.bestTimeMs}" }

    companion object {
        /** Unknown / corrupt data gives empty progress (never crashes the game). */
        fun decode(raw: String): MemoryMatchProgress {
            val parts = raw.split('|')
            if (parts.size != 3 || parts[0] != "v1") return MemoryMatchProgress()
            val sound = parts[1] != "s0"
            val map = parts[2].split(',').mapNotNull { row ->
                val f = row.split(':').map { it.trim() }
                val level = f.getOrNull(0)?.toIntOrNull()
                val stars = f.getOrNull(1)?.toIntOrNull()
                val moves = f.getOrNull(2)?.toIntOrNull()
                val time = f.getOrNull(3)?.toLongOrNull()
                if (f.size != 4 || level == null || stars == null || moves == null || time == null) null
                else if (level !in 1..MemoryLevels.count || stars !in 1..3) null
                else level to MemoryLevelResult(stars, moves.coerceAtLeast(0), time.coerceAtLeast(0))
            }.toMap()
            return MemoryMatchProgress(map, sound)
        }
    }
}

/** Loads and saves [MemoryMatchProgress] through [PreferencesPort] (DataStore / NSUserDefaults). */
class MemoryProgressStore(private val preferences: PreferencesPort) {
    private val _progress = MutableStateFlow(MemoryMatchProgress())
    val progress: StateFlow<MemoryMatchProgress> = _progress.asStateFlow()
    private val mutex = Mutex()
    private var loaded = false

    suspend fun loadProgress(): MemoryMatchProgress = mutex.withLock {
        if (!loaded) {
            _progress.value = runCatching { MemoryMatchProgress.decode(preferences.getMemoryMatchProgress()) }
                .onFailure { println("MemoryProgressStore: load failed (${it::class.simpleName})") }
                .getOrDefault(MemoryMatchProgress())
            loaded = true
        }
        _progress.value
    }

    /** Records a finished level (unlocking the next one) and returns the stars earned this time. */
    suspend fun recordCompletion(level: MemoryLevel, moves: Int, timeMs: Long): Int {
        val stars = MemoryEngine.calculateStars(level, moves)
        update { it.withResult(level.number, stars, moves, timeMs) }
        return stars
    }

    suspend fun setSoundOn(on: Boolean) = update { it.copy(soundOn = on) }

    private suspend fun update(change: (MemoryMatchProgress) -> MemoryMatchProgress) {
        loadProgress()
        mutex.withLock {
            val updated = change(_progress.value)
            _progress.value = updated
            saveProgress(updated)
        }
    }

    private suspend fun saveProgress(progress: MemoryMatchProgress) {
        runCatching { preferences.setMemoryMatchProgress(progress.encode()) }
            .onFailure { println("MemoryProgressStore: save failed (${it::class.simpleName})") }
    }
}
