package com.tamixa.game.kindora

import com.tamixa.application.port.PreferencesPort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Best legitimate result of one level (kept across replays; replays only ever raise it). */
@Serializable
data class KindoraLevelBest(val stars: Int, val kindnessKnowledge: Int, val plays: Int = 1)

@Serializable
data class KindoraSettings(
    val music: Boolean = true,
    val soundEffects: Boolean = true,
    val narration: Boolean = false,
    val reducedMotion: Boolean = false,
    val largeText: Boolean = false,
)

/** A level left part-way; resumed exactly where it stopped. ([sort] is the older Level-1-only form.) */
@Serializable
data class KindoraSuspended(val level: Int, val age: String, val sort: SortState? = null, val state: KindoraState? = null) {
    val puzzleState: KindoraState? get() = state ?: sort
}

@Serializable
data class KindoraSave(
    val version: Int = 1,
    /** Chosen age group key ("1-3" …); null until a parent picks one. */
    val age: String? = null,
    val levels: Map<Int, KindoraLevelBest> = emptyMap(),
    val settings: KindoraSettings = KindoraSettings(),
    val suspended: KindoraSuspended? = null,
    /** Nature facts / discoveries already seen (so they are not repeated soon). */
    val seenFacts: List<String> = emptyList(),
) {
    val ageGroup: KindoraAge? get() = KindoraAge.fromKey(age)

    fun isCompleted(level: Int) = levels.containsKey(level)
    fun starsOf(level: Int) = levels[level]?.stars ?: 0

    /** Level 1 is open; finishing a level opens the next. */
    fun isUnlocked(level: Int) = level == 1 || isCompleted(level) || isCompleted(level - 1)

    val completedLevels: Int get() = levels.keys.count { it in 1..KindoraCatalog.LEVEL_COUNT }
    val totalStars: Int get() = levels.filterKeys { it in 1..KindoraCatalog.LEVEL_COUNT }.values.sumOf { it.stars.coerceIn(0, 3) }
    val kindnessKnowledge: Int get() = levels.values.sumOf { it.kindnessKnowledge }

    fun worldCompleted(world: Int) = KindoraCatalog.levelsOf(world).all { isCompleted(it.number) }
    fun worldUnlocked(world: Int) = isUnlocked(KindoraCatalog.levelsOf(world).first().number)
    fun worldLevelsDone(world: Int) = KindoraCatalog.levelsOf(world).count { isCompleted(it.number) }
    fun worldStars(world: Int) = KindoraCatalog.levelsOf(world).sumOf { starsOf(it.number) }
    val completedWorlds: Int get() = (1..KindoraCatalog.WORLD_COUNT).count { worldCompleted(it) }

    /** Cosmetics Pip wears: one per completed world. */
    val cosmetics: List<Int> get() = (1..KindoraCatalog.WORLD_COUNT).filter { worldCompleted(it) }

    /** Overall progress 0..1 (stars count, so improving a level also shows). */
    val overallFraction: Float get() = totalStars / KindoraCatalog.MAX_STARS.toFloat()

    /** The first level that is unlocked but not completed (where "Continue" goes). */
    val nextLevel: Int get() = (1..KindoraCatalog.LEVEL_COUNT).firstOrNull { isUnlocked(it) && !isCompleted(it) } ?: KindoraCatalog.LEVEL_COUNT

    /** Keeps the best of the old and new result; never lowers anything. */
    fun withResult(level: Int, stars: Int, kk: Int): KindoraSave {
        val old = levels[level]
        val best = KindoraLevelBest(
            stars = maxOf(old?.stars ?: 0, stars.coerceIn(1, KindoraCatalog.MAX_STARS_PER_LEVEL)),
            kindnessKnowledge = maxOf(old?.kindnessKnowledge ?: 0, kk.coerceAtLeast(0)),
            plays = (old?.plays ?: 0) + 1,
        )
        return copy(levels = levels + (level to best), suspended = suspended?.takeIf { it.level != level })
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

        fun encode(save: KindoraSave): String = json.encodeToString(serializer(), save)

        /** Unknown, corrupt or out-of-range data never crashes the game: bad parts are dropped. */
        fun decode(raw: String): KindoraSave {
            if (raw.isBlank()) return KindoraSave()
            val parsed = runCatching { json.decodeFromString(serializer(), raw) }.getOrNull() ?: return KindoraSave()
            return parsed.copy(
                levels = parsed.levels
                    .filterKeys { it in 1..KindoraCatalog.LEVEL_COUNT }
                    .mapValues { (_, b) -> b.copy(stars = b.stars.coerceIn(1, 3), kindnessKnowledge = b.kindnessKnowledge.coerceAtLeast(0)) },
                suspended = parsed.suspended?.takeIf { it.level in 1..KindoraCatalog.LEVEL_COUNT && KindoraAge.fromKey(it.age) != null },
            )
        }
    }
}

/** Result of finishing a level once. */
data class KindoraCompletion(
    val stars: Int,
    val kindnessKnowledge: Int,
    val newBestStars: Boolean,
    val firstCompletion: Boolean,
    val worldJustCompleted: Int?,
)

/** Loads and saves [KindoraSave] through [PreferencesPort] (DataStore / NSUserDefaults). */
class KindoraProgressStore(private val preferences: PreferencesPort) {
    private val _save = MutableStateFlow(KindoraSave())
    val save: StateFlow<KindoraSave> = _save.asStateFlow()
    private val mutex = Mutex()
    private var loaded = false

    suspend fun load(): KindoraSave = mutex.withLock {
        if (!loaded) {
            _save.value = runCatching { KindoraSave.decode(preferences.getKindoraProgress()) }
                .onFailure { println("KindoraProgressStore: load failed (${it::class.simpleName})") }
                .getOrDefault(KindoraSave())
            loaded = true
        }
        _save.value
    }

    private suspend fun update(change: (KindoraSave) -> KindoraSave): KindoraSave {
        load()
        return mutex.withLock {
            val updated = change(_save.value)
            _save.value = updated
            runCatching { preferences.setKindoraProgress(KindoraSave.encode(updated)) }
                .onFailure { println("KindoraProgressStore: save failed (${it::class.simpleName})") }
            updated
        }
    }

    suspend fun setAge(age: KindoraAge) { update { it.copy(age = age.key, suspended = null) } }
    suspend fun setSettings(settings: KindoraSettings) { update { it.copy(settings = settings) } }
    suspend fun suspend(state: KindoraSuspended) { update { it.copy(suspended = state) } }
    suspend fun clearSuspended(level: Int) { update { s -> s.copy(suspended = s.suspended?.takeIf { it.level != level }) } }
    suspend fun markFactSeen(id: String) { update { s -> s.copy(seenFacts = (s.seenFacts - id + id).takeLast(40)) } }

    /** Records a finished level; replays only keep the best result, so nothing is counted twice. */
    suspend fun recordCompletion(level: Int, score: KindoraScore, age: KindoraAge): KindoraCompletion {
        val stars = KindoraScoring.stars(score, age)
        val kk = KindoraScoring.kindnessKnowledge(score, age)
        var result: KindoraCompletion? = null
        update { before ->
            val after = before.withResult(level, stars, kk)
            val world = KindoraCatalog.level(level).world
            result = KindoraCompletion(
                stars = stars,
                kindnessKnowledge = kk,
                newBestStars = stars > before.starsOf(level),
                firstCompletion = !before.isCompleted(level),
                worldJustCompleted = world.takeIf { !before.worldCompleted(it) && after.worldCompleted(it) },
            )
            after
        }
        return result!!
    }
}
