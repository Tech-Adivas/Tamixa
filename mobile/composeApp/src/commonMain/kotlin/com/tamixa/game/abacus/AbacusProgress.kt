package com.tamixa.game.abacus

import com.tamixa.application.port.PreferencesPort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.random.Random
import com.tamixa.ui.strings.AbacusStrings

@Serializable
data class AbacusLevelBest(
    val stars: Int = 0,
    val score: Int = 0,
    val accuracy: Int = 0,
    /** Fastest completion, in milliseconds (0 = never completed). */
    val bestTimeMs: Long = 0,
    val plays: Int = 0,
)

@Serializable
data class AbacusOpStats(val attempted: Int = 0, val firstTryCorrect: Int = 0, val solved: Int = 0) {
    val accuracy: Int get() = if (attempted == 0) 0 else firstTryCorrect * 100 / attempted
}

@Serializable
data class AbacusModeBest(
    val plays: Int = 0,
    val bestScore: Int = 0,
    val mostCorrect: Int = 0,
    val bestStreak: Int = 0,
    val bestAccuracy: Int = 0,
)

@Serializable
data class AbacusDailyRecord(val date: String, val score: Int, val correct: Int, val accuracy: Int, val timeMs: Long)

@Serializable
enum class AbacusMotion {
    FULL, GENTLE, OFF;

    /** Display name in the app language. */
    val title: String get() = when (this) {
        FULL -> AbacusStrings.motionFull()
        GENTLE -> AbacusStrings.motionGentle()
        OFF -> AbacusStrings.motionOff()
    }
}

@Serializable
data class AbacusSettings(
    val soundEffects: Boolean = true,
    val motion: AbacusMotion = AbacusMotion.FULL,
    /** Show the number the beads make under the abacus. */
    val showReadout: Boolean = true,
)

/** Tutorial ids: the Soroban basics and one per operation. */
object AbacusTutorials {
    const val BASICS = "basics"
    fun of(op: AbacusOp): String = op.key
    val all: List<String> = listOf(BASICS) + AbacusOp.entries.map { it.key }

    /** The tutorial the player still has to see before [level], or null. Skipping a tutorial counts as seeing it. */
    fun requiredBefore(level: Int, seen: Set<String>): String? {
        if (BASICS !in seen) return BASICS
        val op = AbacusLevels.opOf(level)
        return of(op).takeIf { level == AbacusLevels.firstLevelOf(op) && it !in seen }
    }
}

/** Everything Abacus Speed Maths keeps on the device. */
@Serializable
data class AbacusSave(
    val version: Int = 1,
    /** Random id made on first launch; seeds the daily challenge so it is the same all day for this player. */
    val playerId: String = "",
    val levels: Map<Int, AbacusLevelBest> = emptyMap(),
    val tutorialsSeen: Set<String> = emptySet(),
    val ops: Map<String, AbacusOpStats> = emptyMap(),
    val practiceMs: Long = 0,
    val totalScore: Long = 0,
    val modes: Map<String, AbacusModeBest> = emptyMap(),
    val daily: List<AbacusDailyRecord> = emptyList(),
    /** The day's difficulty is fixed the first time the day's challenge opens, so the questions never change mid-day. */
    val dailyStageDate: String = "",
    val dailyStage: Int = 1,
    /** A level in progress (paused, or left), with its questions and the time already used. */
    val suspended: AbacusRun? = null,
    val settings: AbacusSettings = AbacusSettings(),
) {
    fun best(level: Int): AbacusLevelBest = levels[level] ?: AbacusLevelBest()
    fun isCompleted(level: Int): Boolean = best(level).stars > 0
    fun isUnlocked(level: Int): Boolean = level == 1 || isCompleted(level) || isCompleted(level - 1)
    val completedLevels: Int get() = (1..AbacusLevels.COUNT).count { isCompleted(it) }
    val totalStars: Int get() = (1..AbacusLevels.COUNT).sumOf { best(it).stars }
    val totalAttempted: Int get() = ops.values.sumOf { it.attempted }
    val totalFirstTry: Int get() = ops.values.sumOf { it.firstTryCorrect }
    val totalSolved: Int get() = ops.values.sumOf { it.solved }
    val accuracy: Int get() = if (totalAttempted == 0) 0 else totalFirstTry * 100 / totalAttempted
    fun opStats(op: AbacusOp): AbacusOpStats = ops[op.key] ?: AbacusOpStats()
    fun mode(kind: AbacusRunKind): AbacusModeBest = modes[kind.key] ?: AbacusModeBest()
    fun levelsCompleted(op: AbacusOp): Int = AbacusLevels.levelsOf(op).count { isCompleted(it) }
    fun stars(op: AbacusOp): Int = AbacusLevels.levelsOf(op).sumOf { best(it).stars }
    fun bestTime(op: AbacusOp): Long? = AbacusLevels.levelsOf(op).mapNotNull { best(it).bestTimeMs.takeIf { t -> t > 0 } }.minOrNull()

    /** The first level not completed yet that is open (the one "Continue" plays). */
    val nextLevel: Int get() = (1..AbacusLevels.COUNT).firstOrNull { !isCompleted(it) && isUnlocked(it) } ?: AbacusLevels.COUNT

    fun dailyRecord(date: String): AbacusDailyRecord? = daily.firstOrNull { it.date == date }

    /** Consecutive days with an official daily challenge, ending today (or yesterday, if today is not played yet). */
    fun dailyStreak(today: LocalDate): Int {
        val days = daily.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.toSet()
        var day = if (today in days) today else today.minusDays(1)
        var count = 0
        while (day in days) { count++; day = day.minusDays(1) }
        return count
    }

    val longestDailyStreak: Int get() {
        val days = daily.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.sorted()
        var best = 0; var run = 0; var prev: LocalDate? = null
        for (d in days) {
            run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
            best = maxOf(best, run); prev = d
        }
        return best
    }

    val dailyBest: Int get() = daily.maxOfOrNull { it.score } ?: 0

    val rank: String get() = when {
        completedLevels == AbacusLevels.COUNT && totalStars >= 50 -> AbacusStrings.rankAbacusMaster()
        totalStars >= 40 -> AbacusStrings.rankAbacusAce()
        totalStars >= 25 -> AbacusStrings.rankSpeedCounter()
        totalStars >= 10 -> AbacusStrings.rankRodRanger()
        else -> AbacusStrings.rankBeadBeginner()
    }

    /** The difficulty stage that suits the player now: one stage up for every 4 completed levels. */
    val suggestedStage: Int get() = (1 + completedLevels / 4).coerceIn(1, 5)

    companion object {
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

        fun encode(save: AbacusSave): String = json.encodeToString(serializer(), save)

        /** Reads a save; anything broken or out of range is dropped or clamped instead of crashing. */
        fun decode(text: String): AbacusSave {
            if (text.isBlank()) return AbacusSave()
            val raw = runCatching { json.decodeFromString(serializer(), text) }.getOrElse { return AbacusSave() }
            return raw.copy(
                levels = raw.levels.filterKeys { it in 1..AbacusLevels.COUNT }.mapValues { (_, b) ->
                    b.copy(stars = b.stars.coerceIn(0, 3), accuracy = b.accuracy.coerceIn(0, 100), score = b.score.coerceAtLeast(0))
                },
                tutorialsSeen = raw.tutorialsSeen.filter { it in AbacusTutorials.all }.toSet(),
                daily = raw.daily.distinctBy { it.date }.takeLast(400),
                dailyStage = raw.dailyStage.coerceIn(1, 5),
                suspended = raw.suspended?.takeIf { it.kind == AbacusRunKind.LEVEL && !it.ended && it.answers.size == AbacusLevels.QUESTIONS },
            )
        }
    }
}

private fun LocalDate.minusDays(n: Int): LocalDate = LocalDate.fromEpochDays(toEpochDays() - n)
private fun LocalDate.plusDays(n: Int): LocalDate = LocalDate.fromEpochDays(toEpochDays() + n)

/** What a finished run changed, for the results screen. */
data class AbacusOutcome(
    val score: Int,
    val stars: Int,
    val previous: AbacusLevelBest?,
    val newBest: Boolean,
    val firstCompletion: Boolean,
    /** Daily: false when today's official score was already recorded (this was practice). */
    val officialDaily: Boolean = false,
    val previousModeBest: AbacusModeBest? = null,
)

class AbacusProgressStore(private val preferences: PreferencesPort) {
    private val _save = MutableStateFlow(AbacusSave())
    val save: StateFlow<AbacusSave> = _save.asStateFlow()
    private val mutex = Mutex()
    private var loaded = false

    suspend fun load(): AbacusSave {
        mutex.withLock {
            if (!loaded) {
                _save.value = runCatching { AbacusSave.decode(preferences.getAbacusProgress()) }
                    .onFailure { println("AbacusProgressStore: load failed (${it::class.simpleName})") }
                    .getOrDefault(AbacusSave())
                loaded = true
            }
        }
        if (_save.value.playerId.isEmpty()) update { it.copy(playerId = newPlayerId()) }
        return _save.value
    }

    private fun newPlayerId(): String = List(12) { "abcdefghijklmnopqrstuvwxyz0123456789"[Random.nextInt(36)] }.joinToString("")

    private suspend fun update(change: (AbacusSave) -> AbacusSave): AbacusSave {
        if (!loaded) load()
        return mutex.withLock {
            val updated = change(_save.value)
            _save.value = updated
            runCatching { preferences.setAbacusProgress(AbacusSave.encode(updated)) }
                .onFailure { println("AbacusProgressStore: save failed (${it::class.simpleName})") }
            updated
        }
    }

    suspend fun markTutorialSeen(id: String) { update { it.copy(tutorialsSeen = it.tutorialsSeen + id) } }
    suspend fun setSettings(settings: AbacusSettings) { update { it.copy(settings = settings) } }
    suspend fun suspendRun(run: AbacusRun) {
        if (run.kind != AbacusRunKind.LEVEL || run.ended) return
        update { it.copy(suspended = run) }
    }
    suspend fun clearSuspended() { update { it.copy(suspended = null) } }

    /** Fixes today's difficulty the first time the day's challenge opens and returns it. */
    suspend fun dailyStage(dateIso: String): Int = update { s ->
        if (s.dailyStageDate == dateIso) s else s.copy(dailyStageDate = dateIso, dailyStage = s.suggestedStage)
    }.dailyStage

    /** Records a finished run. Replays keep the best result; the daily score is recorded once per day. */
    suspend fun record(run: AbacusRun, dateIso: String): AbacusOutcome {
        val score = AbacusScoring.total(run)
        val stars = if (run.kind == AbacusRunKind.LEVEL) AbacusScoring.stars(run) else 0
        var outcome: AbacusOutcome? = null
        update { before ->
            var after = before.copy(
                ops = before.ops.toMutableMap().also { map ->
                    for (answer in run.answers.filter { it.done || it.wrongAttempts > 0 }) {
                        val key = answer.question.op.key
                        val old = map[key] ?: AbacusOpStats()
                        map[key] = old.copy(
                            attempted = old.attempted + 1,
                            firstTryCorrect = old.firstTryCorrect + if (answer.firstTry) 1 else 0,
                            solved = old.solved + if (answer.solved) 1 else 0,
                        )
                    }
                },
                practiceMs = before.practiceMs + run.elapsedMs,
                totalScore = before.totalScore + score,
            )
            when (run.kind) {
                AbacusRunKind.LEVEL -> {
                    val old = before.best(run.level)
                    val completed = stars > 0
                    after = after.copy(
                        levels = after.levels + (run.level to old.copy(
                            stars = maxOf(old.stars, stars),
                            score = maxOf(old.score, score),
                            accuracy = maxOf(old.accuracy, if (completed) run.accuracy else 0),
                            bestTimeMs = if (!completed) old.bestTimeMs else if (old.bestTimeMs == 0L) run.elapsedMs else minOf(old.bestTimeMs, run.elapsedMs),
                            plays = old.plays + 1,
                        )),
                        suspended = before.suspended?.takeIf { it.level != run.level },
                    )
                    outcome = AbacusOutcome(score, stars, old.takeIf { it.plays > 0 }, stars > old.stars || score > old.score, completed && !before.isCompleted(run.level))
                }
                AbacusRunKind.DAILY -> {
                    val official = !run.practice && before.dailyRecord(dateIso) == null && run.end == AbacusEnd.COMPLETE
                    if (official) after = after.copy(daily = after.daily + AbacusDailyRecord(dateIso, score, run.correct, run.accuracy, run.elapsedMs))
                    outcome = AbacusOutcome(score, 0, null, official && score >= before.dailyBest, false, officialDaily = official)
                }
                else -> {
                    val old = before.mode(run.kind)
                    val counts = run.kind != AbacusRunKind.ACCURACY || run.end == AbacusEnd.COMPLETE
                    val updated = if (!counts) old.copy(plays = old.plays + 1) else old.copy(
                        plays = old.plays + 1,
                        bestScore = maxOf(old.bestScore, score),
                        mostCorrect = maxOf(old.mostCorrect, run.correct),
                        bestStreak = maxOf(old.bestStreak, run.bestStreak),
                        bestAccuracy = maxOf(old.bestAccuracy, run.accuracy),
                    )
                    after = after.copy(modes = after.modes + (run.kind.key to updated))
                    outcome = AbacusOutcome(score, 0, null, counts && score > old.bestScore && old.plays > 0, false, previousModeBest = old)
                }
            }
            after
        }
        return outcome!!
    }
}
