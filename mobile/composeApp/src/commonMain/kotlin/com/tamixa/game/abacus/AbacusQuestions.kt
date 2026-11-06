package com.tamixa.game.abacus

import kotlinx.serialization.Serializable
import kotlin.random.Random

enum class AbacusOp(val key: String, val symbol: String, val title: String) {
    ADD("add", "+", "Addition"),
    SUB("sub", "−", "Subtraction"),
    MUL("mul", "×", "Multiplication"),
    DIV("div", "÷", "Division");

    companion object {
        fun byKey(key: String): AbacusOp? = entries.firstOrNull { it.key == key }
    }
}

/** The arithmetic itself. The game always takes answers from here, never from the screen. */
object AbacusMath {
    /** The exact answer, or null when the question is not allowed (negative result, division by zero, a remainder). */
    fun answer(op: AbacusOp, a: Int, b: Int): Int? {
        if (a < 0 || b < 0) return null
        return when (op) {
            AbacusOp.ADD -> a + b
            AbacusOp.SUB -> (a - b).takeIf { it >= 0 }
            AbacusOp.MUL -> a * b
            AbacusOp.DIV -> if (b == 0 || a % b != 0) null else a / b
        }
    }

    /** Quotient and remainder (for the remainder lessons); null when dividing by zero. */
    fun divide(a: Int, b: Int): Pair<Int, Int>? = if (b == 0 || a < 0 || b < 0) null else (a / b) to (a % b)

    /** Does the question, and every number the player sets while solving it, fit on the abacus? */
    fun fits(op: AbacusOp, a: Int, b: Int, rods: Int = Soroban.DEFAULT_RODS): Boolean {
        val result = answer(op, a, b) ?: return false
        val cap = Soroban.capacity(rods)
        return a <= cap && b <= cap && result <= cap
    }

    /** How many places carry when adding a and b. */
    fun carries(a: Int, b: Int): Int {
        var x = a; var y = b; var carry = 0; var count = 0
        while (x > 0 || y > 0) {
            carry = if (x % 10 + y % 10 + carry >= 10) 1 else 0
            count += carry
            x /= 10; y /= 10
        }
        return count
    }

    /** How many places borrow when taking b from a (a ≥ b). */
    fun borrows(a: Int, b: Int): Int {
        var x = a; var y = b; var borrow = 0; var count = 0
        while (y > 0 || borrow > 0) {
            borrow = if (x % 10 - borrow < y % 10) 1 else 0
            count += borrow
            x /= 10; y /= 10
            if (x == 0 && y == 0) break
        }
        return count
    }
}

@Serializable
data class AbacusQuestion(
    val id: String,
    /** The campaign level (1–20), or 0 for a game mode. */
    val level: Int,
    val op: AbacusOp,
    val a: Int,
    val b: Int,
    val answer: Int,
    /** Difficulty within the operation, 1 (beginner) to 5 (expert). */
    val stage: Int,
    val targetSeconds: Int? = null,
) {
    val text: String get() = "$a ${op.symbol} $b"
    val explanation: String get() = "$a ${op.symbol} $b = $answer"
}

/** One campaign level: its operation, difficulty and time limit. */
data class AbacusLevel(
    val number: Int,
    val op: AbacusOp,
    val stage: Int,
    val difficulty: String,
    val range: String,
    val example: String,
    val timeLimitSeconds: Int,
)

object AbacusLevels {
    const val COUNT = 20
    const val QUESTIONS = 10
    const val MAX_STARS = COUNT * 3

    private val DIFFICULTY = listOf("Beginner", "Easy", "Medium", "Advanced", "Expert")

    /** Seconds for the 10 questions; it shrinks inside each operation as the questions get harder. */
    private val TIME_LIMITS = listOf(180, 170, 160, 150, 140, 135, 125, 115, 105, 95, 100, 95, 90, 85, 80, 90, 85, 80, 75, 70)

    private val RANGES = listOf(
        "Single-digit addition" to "3 + 4",
        "Single digits, totals above 10" to "8 + 7",
        "Two-digit, no carrying" to "23 + 14",
        "Two-digit with carrying" to "28 + 17",
        "Three-digit addition" to "125 + 243",
        "Single-digit subtraction" to "9 − 4",
        "Two-digit, no borrowing" to "58 − 23",
        "Two-digit with borrowing" to "52 − 28",
        "Three-digit subtraction" to "325 − 178",
        "Larger three-digit subtraction" to "846 − 379",
        "Single-digit multiplication" to "4 × 3",
        "Bigger single-digit products" to "8 × 7",
        "Two-digit × one-digit" to "23 × 4",
        "Two-digit × two-digit" to "12 × 13",
        "Larger multiplication" to "24 × 16",
        "Basic exact division" to "12 ÷ 3",
        "Two-digit exact division" to "48 ÷ 6",
        "Larger exact division" to "96 ÷ 8",
        "Three-digit exact division" to "144 ÷ 12",
        "Larger exact division" to "360 ÷ 15",
    )

    val all: List<AbacusLevel> = (1..COUNT).map { n ->
        val (range, example) = RANGES[n - 1]
        AbacusLevel(n, opOf(n), stageOf(n), DIFFICULTY[stageOf(n) - 1], range, example, TIME_LIMITS[n - 1])
    }

    fun level(n: Int): AbacusLevel = all[(n - 1).coerceIn(0, COUNT - 1)]
    fun opOf(level: Int): AbacusOp = AbacusOp.entries[((level - 1) / 5).coerceIn(0, 3)]
    fun stageOf(level: Int): Int = (level - 1) % 5 + 1
    fun firstLevelOf(op: AbacusOp): Int = op.ordinal * 5 + 1
    fun levelsOf(op: AbacusOp): IntRange = firstLevelOf(op)..firstLevelOf(op) + 4
}

/**
 * Random questions inside each difficulty's boundaries. Answers are worked out by [AbacusMath]; anything outside
 * the rules (negative, remainder, division by zero, too big for the abacus) is never produced.
 */
object AbacusQuestionGenerator {

    /** Draws one (a, b) pair for an operation at a difficulty stage (1–5). */
    fun draw(op: AbacusOp, stage: Int, random: Random): Pair<Int, Int> {
        val s = stage.coerceIn(1, 5)
        repeat(1_000) {
            val pair = candidate(op, s, random)
            if (accepts(op, s, pair.first, pair.second)) return pair
        }
        error("no question for $op stage $s")
    }

    private fun Random.between(lo: Int, hi: Int) = nextInt(lo, hi + 1)

    private fun candidate(op: AbacusOp, s: Int, r: Random): Pair<Int, Int> = when (op) {
        AbacusOp.ADD -> when (s) {
            1 -> r.between(1, 8) to r.between(1, 8)
            2 -> r.between(2, 9) to r.between(2, 9)
            3 -> r.between(10, 88) to r.between(10, 88)
            4 -> r.between(11, 98) to r.between(11, 98)
            else -> r.between(100, 999) to r.between(100, 999)
        }
        AbacusOp.SUB -> when (s) {
            1 -> r.between(2, 9).let { a -> a to r.between(1, a - 1) }
            2 -> r.between(21, 99).let { a -> a to r.between(10, a - 1) }
            3 -> r.between(21, 99).let { a -> a to r.between(11, a - 1) }
            4 -> r.between(200, 999).let { a -> a to r.between(100, a - 1) }
            else -> r.between(500, 999).let { a -> a to r.between(100, a - 1) }
        }
        AbacusOp.MUL -> when (s) {
            1 -> r.between(2, 5) to r.between(2, 5)
            2 -> r.between(3, 9) to r.between(3, 9)
            3 -> r.between(11, 99) to r.between(2, 9)
            4 -> r.between(11, 19) to r.between(11, 19)
            else -> r.between(21, 59) to r.between(13, 29)
        }
        AbacusOp.DIV -> {
            val (divisor, quotient) = when (s) {
                1 -> r.between(2, 5) to r.between(2, 5)
                2 -> r.between(2, 9) to r.between(3, 9)
                3 -> r.between(2, 9) to r.between(10, 24)
                4 -> r.between(11, 19) to r.between(6, 19)
                else -> r.between(12, 25) to r.between(12, 39)
            }
            divisor * quotient to divisor
        }
    }

    /** The boundary rules of each difficulty stage (also used by the tests). */
    fun accepts(op: AbacusOp, s: Int, a: Int, b: Int): Boolean {
        if (!AbacusMath.fits(op, a, b)) return false
        val result = AbacusMath.answer(op, a, b) ?: return false
        return when (op) {
            AbacusOp.ADD -> when (s) {
                1 -> a in 1..9 && b in 1..9 && result <= 9
                2 -> a in 2..9 && b in 2..9 && result > 10
                3 -> a in 10..99 && b in 10..99 && AbacusMath.carries(a, b) == 0
                4 -> a in 10..99 && b in 10..99 && a % 10 + b % 10 >= 10
                else -> a in 100..999 && b in 100..999
            }
            AbacusOp.SUB -> result >= 1 && when (s) {
                1 -> a in 2..9 && b in 1..9
                2 -> a in 10..99 && b in 10..99 && AbacusMath.borrows(a, b) == 0
                3 -> a in 10..99 && b in 10..99 && AbacusMath.borrows(a, b) >= 1
                4 -> a in 100..999 && b in 100..999 && AbacusMath.borrows(a, b) >= 1
                else -> a in 500..999 && b in 100..999 && AbacusMath.borrows(a, b) >= 2
            }
            AbacusOp.MUL -> when (s) {
                1 -> a in 2..5 && b in 2..5
                2 -> a in 3..9 && b in 3..9 && result >= 30
                3 -> a in 11..99 && b in 2..9
                4 -> a in 11..19 && b in 11..19
                else -> a in 21..59 && b in 13..29
            }
            AbacusOp.DIV -> when (s) {
                1 -> b in 2..5 && result in 2..5
                2 -> b in 2..9 && result in 3..9 && a >= 10
                3 -> b in 2..9 && result >= 10 && a <= 99
                4 -> b in 11..19 && a in 100..999
                else -> b in 12..25 && result >= 12 && a in 150..999
            }
        }
    }

    fun question(id: String, level: Int, op: AbacusOp, stage: Int, a: Int, b: Int, targetSeconds: Int? = null) =
        AbacusQuestion(id, level, op, a, b, AbacusMath.answer(op, a, b)!!, stage, targetSeconds)

    /** The 10 questions of a fresh level attempt: random, inside the level's range, no repeats. */
    fun levelQuestions(level: Int, random: Random): List<AbacusQuestion> {
        val spec = AbacusLevels.level(level)
        return unique(List(AbacusLevels.QUESTIONS) { spec.op }, List(AbacusLevels.QUESTIONS) { spec.stage }, random)
            .mapIndexed { i, (op, pair) ->
                question("L$level-${i + 1}", level, op, spec.stage, pair.first, pair.second, spec.timeLimitSeconds / AbacusLevels.QUESTIONS)
            }
    }

    /** Questions for ops/stages given position by position, with no (op, a, b) repeated. */
    private fun unique(ops: List<AbacusOp>, stages: List<Int>, random: Random): List<Pair<AbacusOp, Pair<Int, Int>>> {
        val seen = HashSet<Triple<AbacusOp, Int, Int>>()
        return ops.mapIndexed { i, op ->
            var pair = draw(op, stages[i], random)
            var tries = 0
            while (!seen.add(Triple(op, pair.first, pair.second)) && tries++ < 200) pair = draw(op, stages[i], random)
            op to pair
        }
    }

    /** A shuffled, balanced list of operations: 3 + 3 + 2 + 2 for 10 questions, the extra ones rotating with [rotate]. */
    fun balancedOps(count: Int, random: Random, rotate: Int = 0): List<AbacusOp> {
        val ops = AbacusOp.entries
        val list = List(count) { i -> ops[(i + rotate).mod(ops.size)] }
        return list.shuffled(random)
    }

    /**
     * Question [index] of an open-ended run (Time Attack, Endless). The difficulty grows with [progress]
     * (correct answers so far): a new stage every [perStage] correct answers, up to stage 5.
     */
    fun runQuestion(seed: Long, index: Int, progress: Int, perStage: Int): AbacusQuestion {
        val random = Random(seed * 31 + index)
        val stage = (1 + progress / perStage).coerceIn(1, 5)
        val op = AbacusOp.entries[random.nextInt(AbacusOp.entries.size)]
        val (a, b) = draw(op, stage, random)
        return question("R$index", 0, op, stage, a, b)
    }

    /** The Accuracy Challenge: 10 questions, all four operations, inside the chosen stage band. */
    fun accuracyQuestions(difficulty: AccuracyDifficulty, random: Random): List<AbacusQuestion> {
        val ops = balancedOps(AbacusLevels.QUESTIONS, random, random.nextInt(4))
        val stages = List(ops.size) { i -> difficulty.stages.first + (i * difficulty.stages.count() / ops.size) }.shuffled(random)
        return unique(ops, stages, random).mapIndexed { i, (op, pair) -> question("A${i + 1}", 0, op, stages[i], pair.first, pair.second) }
    }

    /**
     * Today's Daily Abacus Challenge: the same 10 questions all day for the same player (seeded by the date and the
     * player id), all four operations balanced, at the player's stage.
     */
    fun dailyQuestions(dateIso: String, playerId: String, stage: Int): List<AbacusQuestion> {
        val random = Random(seedOf("$dateIso|$playerId"))
        val ops = balancedOps(AbacusLevels.QUESTIONS, random, rotate = seedOf(dateIso).mod(4))
        val stages = List(ops.size) { stage.coerceIn(1, 5) }
        return unique(ops, stages, random).mapIndexed { i, (op, pair) -> question("D$dateIso-${i + 1}", 0, op, stages[i], pair.first, pair.second) }
    }

    /** A stable string hash (the same on every device and platform). */
    fun seedOf(text: String): Int = text.fold(17) { h, c -> h * 31 + c.code }
}

enum class AccuracyDifficulty(val key: String, val title: String, val stages: IntRange) {
    EASY("easy", "Easy", 1..2),
    MEDIUM("medium", "Medium", 2..3),
    HARD("hard", "Hard", 4..5);

    companion object {
        fun byKey(key: String): AccuracyDifficulty = entries.firstOrNull { it.key == key } ?: EASY
    }
}
