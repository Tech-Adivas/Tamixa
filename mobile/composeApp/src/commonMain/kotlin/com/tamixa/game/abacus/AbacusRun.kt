package com.tamixa.game.abacus

import kotlinx.serialization.Serializable
import kotlin.random.Random
import com.tamixa.ui.strings.AbacusStrings

/** What the player is playing. */
@Serializable
enum class AbacusRunKind(val key: String) {
    LEVEL("level"),
    TIME_ATTACK("time-attack"),
    ACCURACY("accuracy"),
    ENDLESS("endless"),
    DAILY("daily");

    /** Display name in the app language. */
    val title: String get() = when (this) {
        LEVEL -> AbacusStrings.modeLevel()
        TIME_ATTACK -> AbacusStrings.timeAttack()
        ACCURACY -> AbacusStrings.accuracyChallenge()
        ENDLESS -> AbacusStrings.endlessChallenge()
        DAILY -> AbacusStrings.dailyAbacusChallenge()
    }

    companion object {
        fun byKey(key: String): AbacusRunKind? = entries.firstOrNull { it.key == key }
    }
}

@Serializable
enum class AbacusEnd { NONE, COMPLETE, TIME_UP, MISTAKE, STOPPED }

/** One question of a run and how the player did on it. */
@Serializable
data class AbacusAnswer(
    val question: AbacusQuestion,
    val wrongAttempts: Int = 0,
    val solved: Boolean = false,
    /** Moved on without solving it. */
    val skipped: Boolean = false,
    val points: Int = 0,
) {
    val firstTry: Boolean get() = solved && wrongAttempts == 0
    val done: Boolean get() = solved || skipped
}

/** What a submission did. */
sealed interface AbacusFeedback {
    data class Correct(val points: Int, val firstTry: Boolean) : AbacusFeedback
    data class Wrong(val shown: Int, val expected: Int) : AbacusFeedback
    /** The question was already answered; nothing changed (no double points). */
    data object Ignored : AbacusFeedback
}

/**
 * A run: a campaign level, or one of the four modes. Pure and serialisable, so a paused level survives the app
 * being closed. Time is counted by the screen with a monotonic clock and stored in [elapsedMs]; the run ends by
 * itself when [elapsedMs] reaches [limitMs].
 */
@Serializable
data class AbacusRun(
    val kind: AbacusRunKind,
    /** Campaign level (1–20), or 0. */
    val level: Int = 0,
    val answers: List<AbacusAnswer>,
    val index: Int = 0,
    val elapsedMs: Long = 0,
    /** Null = no time limit. */
    val limitMs: Long? = null,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val end: AbacusEnd = AbacusEnd.NONE,
    /** Seed of the open-ended modes, so the next question is reproducible. */
    val seed: Long = 0,
    /** A replay of an already finished daily challenge: it does not change the official score. */
    val practice: Boolean = false,
    val label: String = "",
) {
    val current: AbacusAnswer? get() = answers.getOrNull(index)
    val ended: Boolean get() = end != AbacusEnd.NONE
    val correct: Int get() = answers.count { it.solved }
    val firstTryCorrect: Int get() = answers.count { it.firstTry }
    val wrongAttempts: Int get() = answers.sumOf { it.wrongAttempts }
    val answered: Int get() = answers.count { it.done }
    val points: Int get() = answers.sumOf { it.points }
    val remainingMs: Long? get() = limitMs?.let { (it - elapsedMs).coerceAtLeast(0) }
    val fixedLength: Boolean get() = kind == AbacusRunKind.LEVEL || kind == AbacusRunKind.ACCURACY || kind == AbacusRunKind.DAILY

    /** Accuracy in percent: first-attempt correct answers out of the questions in the run. */
    val accuracy: Int get() {
        val total = if (fixedLength) answers.size else answers.count { it.done || it.wrongAttempts > 0 }
        return if (total == 0) 0 else firstTryCorrect * 100 / total
    }
}

object AbacusScoring {
    const val FIRST_TRY = 100
    const val AFTER_CORRECTION = 50
    const val COMPLETION_BONUS = 100
    /** The speed bonus is capped well below one question's points, so accuracy always matters more. */
    const val MAX_SPEED_BONUS = 50

    fun speedBonus(run: AbacusRun): Int {
        if (run.end != AbacusEnd.COMPLETE) return 0
        val left = run.remainingMs ?: return 0
        return (left / 2_000).toInt().coerceAtMost(MAX_SPEED_BONUS)
    }

    fun completionBonus(run: AbacusRun): Int = if (run.fixedLength && run.end == AbacusEnd.COMPLETE) COMPLETION_BONUS else 0

    fun total(run: AbacusRun): Int = run.points + completionBonus(run) + speedBonus(run)

    /**
     * Stars of a finished level: 3 for 90–100 % accuracy, 2 for 70–89 %, 1 when the level was completed with at
     * least one correct answer, 0 when nothing was correct or time ran out first.
     */
    fun stars(run: AbacusRun): Int {
        if (run.end != AbacusEnd.COMPLETE || run.correct == 0) return 0
        return when {
            run.accuracy >= 90 -> 3
            run.accuracy >= 70 -> 2
            else -> 1
        }
    }
}

/** The rules of a run; every function returns a new run. */
object AbacusRuns {
    const val TIME_ATTACK_MS = 60_000L
    const val ACCURACY_TIMER_MS = 180_000L
    /** Open-ended modes move up a difficulty stage every few correct answers. */
    const val TIME_ATTACK_PER_STAGE = 4
    const val ENDLESS_PER_STAGE = 3

    fun level(level: Int, random: Random = Random.Default): AbacusRun {
        val spec = AbacusLevels.level(level)
        return AbacusRun(
            kind = AbacusRunKind.LEVEL,
            level = spec.number,
            answers = AbacusQuestionGenerator.levelQuestions(spec.number, random).map { AbacusAnswer(it) },
            limitMs = spec.timeLimitSeconds * 1_000L,
            label = AbacusStrings.level(spec.number),
        )
    }

    fun timeAttack(seed: Long = Random.nextLong()): AbacusRun = AbacusRun(
        kind = AbacusRunKind.TIME_ATTACK,
        answers = listOf(AbacusAnswer(AbacusQuestionGenerator.runQuestion(seed, 0, 0, TIME_ATTACK_PER_STAGE))),
        limitMs = TIME_ATTACK_MS,
        seed = seed,
        label = AbacusRunKind.TIME_ATTACK.title,
    )

    fun endless(seed: Long = Random.nextLong()): AbacusRun = AbacusRun(
        kind = AbacusRunKind.ENDLESS,
        answers = listOf(AbacusAnswer(AbacusQuestionGenerator.runQuestion(seed, 0, 0, ENDLESS_PER_STAGE))),
        seed = seed,
        label = AbacusRunKind.ENDLESS.title,
    )

    fun accuracy(difficulty: AccuracyDifficulty, timed: Boolean, random: Random = Random.Default): AbacusRun = AbacusRun(
        kind = AbacusRunKind.ACCURACY,
        answers = AbacusQuestionGenerator.accuracyQuestions(difficulty, random).map { AbacusAnswer(it) },
        limitMs = if (timed) ACCURACY_TIMER_MS else null,
        label = AbacusStrings.accuracyWithDifficulty(difficulty.title),
    )

    fun daily(dateIso: String, playerId: String, stage: Int, practice: Boolean): AbacusRun = AbacusRun(
        kind = AbacusRunKind.DAILY,
        answers = AbacusQuestionGenerator.dailyQuestions(dateIso, playerId, stage).map { AbacusAnswer(it) },
        practice = practice,
        label = if (practice) AbacusStrings.dailyPractice() else AbacusStrings.dailyChallenge(),
    )

    /** Checks the number read from the abacus against the current question. */
    fun submit(run: AbacusRun, abacusValue: Int): Pair<AbacusRun, AbacusFeedback> {
        val current = run.current
        if (run.ended || current == null || current.done) return run to AbacusFeedback.Ignored
        return if (abacusValue == current.question.answer) {
            val points = if (current.wrongAttempts == 0) AbacusScoring.FIRST_TRY else AbacusScoring.AFTER_CORRECTION
            val streak = run.streak + 1
            val updated = run.copy(
                answers = run.answers.replace(run.index, current.copy(solved = true, points = points)),
                streak = streak,
                bestStreak = maxOf(run.bestStreak, streak),
            )
            updated to AbacusFeedback.Correct(points, current.wrongAttempts == 0)
        } else {
            val updated = run.copy(
                answers = run.answers.replace(run.index, current.copy(wrongAttempts = current.wrongAttempts + 1)),
                streak = 0,
                end = if (run.kind == AbacusRunKind.ENDLESS) AbacusEnd.MISTAKE else run.end,
            )
            updated to AbacusFeedback.Wrong(abacusValue, current.question.answer)
        }
    }

    /** Leaves an unsolved question (only after at least one wrong try) and moves on. */
    fun skip(run: AbacusRun): AbacusRun {
        val current = run.current ?: return run
        if (run.ended || current.done || current.wrongAttempts == 0) return run
        return next(run.copy(answers = run.answers.replace(run.index, current.copy(skipped = true))))
    }

    /** Moves to the next question once the current one is done; ends a fixed-length run after its last question. */
    fun next(run: AbacusRun): AbacusRun {
        if (run.ended || run.current?.done != true) return run
        if (run.fixedLength) {
            return if (run.index >= run.answers.lastIndex) run.copy(end = AbacusEnd.COMPLETE) else run.copy(index = run.index + 1)
        }
        val perStage = if (run.kind == AbacusRunKind.TIME_ATTACK) TIME_ATTACK_PER_STAGE else ENDLESS_PER_STAGE
        val nextQuestion = AbacusQuestionGenerator.runQuestion(run.seed, run.answers.size, run.correct, perStage)
        return run.copy(answers = run.answers + AbacusAnswer(nextQuestion), index = run.answers.size)
    }

    /** Updates the time; a timed run ends when its time is up. */
    fun tick(run: AbacusRun, elapsedMs: Long): AbacusRun {
        if (run.ended) return run
        val updated = run.copy(elapsedMs = elapsedMs.coerceAtLeast(run.elapsedMs))
        val limit = updated.limitMs ?: return updated
        if (updated.elapsedMs < limit) return updated
        val end = if (run.kind == AbacusRunKind.TIME_ATTACK) AbacusEnd.COMPLETE else AbacusEnd.TIME_UP
        return updated.copy(elapsedMs = limit, end = end)
    }

    /** The player chose to stop (Endless: a normal ending; elsewhere: the run is not completed). */
    fun stop(run: AbacusRun): AbacusRun = if (run.ended) run else run.copy(end = AbacusEnd.STOPPED)

    private fun <T> List<T>.replace(i: Int, value: T): List<T> = toMutableList().also { it[i] = value }
}
