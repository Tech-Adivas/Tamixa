package com.tamixa.game.abacus

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AbacusEngineTest {

    private val empty = Soroban.empty()

    @Test
    fun beadValues() {
        assertEquals(0, empty.value)
        assertEquals(1, empty.tapEarth(0, 0).value, "one earth bead = 1")
        assertEquals(2, empty.tapEarth(0, 1).value, "tapping the second bead pushes two")
        assertEquals(4, empty.tapEarth(0, 3).value, "four earth beads = 4")
        assertEquals(5, empty.tapHeaven(0).value, "heaven bead = 5")
        assertEquals(8, empty.tapHeaven(0).tapEarth(0, 2).value, "heaven + three earth = 8")
        assertEquals(9, empty.tapHeaven(0).tapEarth(0, 3).value)
    }

    @Test
    fun placeValues() {
        val s25 = empty.tapEarth(1, 1).tapHeaven(0)
        assertEquals(25, s25.value)
        assertEquals(2, s25.digit(1))
        assertEquals(5, s25.digit(0))
        val s138 = empty.tapEarth(2, 0).tapEarth(1, 2).tapHeaven(0).tapEarth(0, 2)
        assertEquals(138, s138.value)
        assertEquals(99_999, Soroban.of(99_999).value)
        for (n in listOf(0, 7, 40, 506, 1234, 98765)) assertEquals(n, Soroban.of(n).value)
    }

    @Test
    fun tapToggles() {
        val one = empty.tapEarth(0, 0)
        assertEquals(0, one.tapEarth(0, 0).value, "tapping an active bead pulls it (and the ones below) down")
        val four = empty.tapEarth(0, 3)
        assertEquals(1, four.tapEarth(0, 1).value, "pulling bead 2 down also pulls beads 3 and 4")
        assertEquals(0, empty.tapHeaven(0).tapHeaven(0).value)
    }

    @Test
    fun dragMoves() {
        val up = empty.dragEarth(0, 2, towardBeam = true)
        assertEquals(3, up.value, "dragging bead 3 up pushes the two above it too")
        assertEquals(3, up.dragEarth(0, 1, towardBeam = true).value, "already at the beam: no change")
        assertEquals(1, up.dragEarth(0, 1, towardBeam = false).value)
        assertEquals(5, empty.dragHeaven(0, towardBeam = true).value)
        assertEquals(0, empty.dragHeaven(0, towardBeam = true).dragHeaven(0, towardBeam = false).value)
    }

    @Test
    fun invalidMovesChangeNothing() {
        val s = Soroban.of(42)
        assertEquals(s, s.tapEarth(5, 0), "no rod 6")
        assertEquals(s, s.tapEarth(-1, 0))
        assertEquals(s, s.tapEarth(0, 4), "no fifth earth bead")
        assertEquals(s, s.tapHeaven(9))
        assertEquals(s, s.withEarth(0, 5))
        assertEquals(s, s.withDigit(0, 10))
        assertEquals(0, s.cleared().value, "reset")
        assertEquals(5, s.cleared().rods)
    }

    @Test
    fun arithmetic() {
        assertEquals(7, AbacusMath.answer(AbacusOp.ADD, 3, 4))
        assertEquals(45, AbacusMath.answer(AbacusOp.ADD, 28, 17))
        assertEquals(24, AbacusMath.answer(AbacusOp.SUB, 52, 28))
        assertNull(AbacusMath.answer(AbacusOp.SUB, 3, 8), "no negative results")
        assertEquals(156, AbacusMath.answer(AbacusOp.MUL, 12, 13))
        assertEquals(12, AbacusMath.answer(AbacusOp.DIV, 144, 12))
        assertNull(AbacusMath.answer(AbacusOp.DIV, 5, 0), "division by zero is rejected")
        assertNull(AbacusMath.answer(AbacusOp.DIV, 10, 3), "exact-division levels have no remainders")
        assertEquals(3 to 1, AbacusMath.divide(10, 3))
        assertNull(AbacusMath.divide(10, 0))
        assertTrue(AbacusMath.fits(AbacusOp.MUL, 316, 316))
        assertFalse(AbacusMath.fits(AbacusOp.MUL, 400, 400), "160000 does not fit on 5 rods")
        assertEquals(0, AbacusMath.carries(23, 14))
        assertEquals(1, AbacusMath.carries(28, 17))
        assertEquals(0, AbacusMath.borrows(58, 23))
        assertEquals(1, AbacusMath.borrows(52, 28))
        assertEquals(2, AbacusMath.borrows(846, 379))
    }

    /** Every worked method ends with the right answer, and every step is one real bead move on one rod. */
    @Test
    fun methodsAreRealBeadMoves() {
        fun check(op: AbacusOp, a: Int, b: Int) {
            val steps = AbacusMethod.steps(op, a, b)
            val expected = AbacusMath.answer(op, a, b)!!
            assertEquals(expected, steps.last().soroban.value, "$a ${op.symbol} $b")
            for ((prev, step) in steps.zipWithNext()) {
                val changed = (0 until 5).filter { prev.soroban.digit(it) != step.soroban.digit(it) }
                if (step.rod >= 0) {
                    assertEquals(listOf(step.rod), changed, "a bead move changes only its own rod: ${step.caption}")
                    val heavenMoved = prev.soroban.heaven[step.rod] != step.soroban.heaven[step.rod]
                    val earthMoved = prev.soroban.earth[step.rod] != step.soroban.earth[step.rod]
                    assertTrue(heavenMoved != earthMoved, "one kind of bead per step: ${step.caption}")
                }
            }
        }
        for (a in 0..120) for (b in 0..120) {
            check(AbacusOp.ADD, a, b)
            if (a >= b) check(AbacusOp.SUB, a, b)
        }
        for (a in listOf(999, 846, 500, 1000, 9999)) for (b in listOf(1, 99, 379, 999)) {
            check(AbacusOp.ADD, a, b)
            if (a >= b) check(AbacusOp.SUB, a, b)
        }
        for (a in 1..60) for (b in 1..30) check(AbacusOp.MUL, a, b)
        for (b in 1..25) for (q in 1..39) check(AbacusOp.DIV, b * q, b)
        val division = AbacusMethod.division(144, 12)
        assertEquals(12, division.last().tally, "the quotient is counted while dividing")
    }

    @Test
    fun tutorialExamplesCarryAndBorrow() {
        val add = AbacusMethod.addition(8, 4)
        assertTrue(add.any { "10's friend" in it.caption }, "8 + 4 carries")
        assertTrue(AbacusMethod.addition(3, 2).any { "5's friend" in it.caption }, "3 + 2 uses 5's friend")
        assertTrue(AbacusMethod.subtraction(52, 28).any { "borrow" in it.caption })
        assertTrue(AbacusMethod.subtraction(12, 5).last().soroban.value == 7)
        assertEquals(156, AbacusMethod.multiplication(12, 13).last().soroban.value)
    }

    @Test
    fun generatorStaysInsideEveryLevel() {
        val random = Random(7)
        for (level in 1..AbacusLevels.COUNT) {
            val spec = AbacusLevels.level(level)
            repeat(40) {
                val questions = AbacusQuestionGenerator.levelQuestions(level, random)
                assertEquals(10, questions.size, "10 questions per level")
                assertEquals(10, questions.map { it.a to it.b }.toSet().size, "no repeats in level $level")
                for (q in questions) {
                    assertEquals(spec.op, q.op, "level $level is ${spec.op}")
                    assertEquals(AbacusMath.answer(q.op, q.a, q.b), q.answer, "answer from the engine")
                    assertTrue(AbacusQuestionGenerator.accepts(q.op, spec.stage, q.a, q.b), "level $level: ${q.text}")
                    assertTrue(q.answer in 0..Soroban.of(99_999).value)
                    if (q.op == AbacusOp.DIV) { assertTrue(q.b > 0); assertEquals(0, q.a % q.b) }
                    if (q.op == AbacusOp.SUB) assertTrue(q.answer >= 1)
                }
            }
        }
    }

    @Test
    fun levelsOrderAndTimes() {
        assertEquals(20, AbacusLevels.all.size)
        assertTrue((1..5).all { AbacusLevels.opOf(it) == AbacusOp.ADD })
        assertTrue((6..10).all { AbacusLevels.opOf(it) == AbacusOp.SUB })
        assertTrue((11..15).all { AbacusLevels.opOf(it) == AbacusOp.MUL })
        assertTrue((16..20).all { AbacusLevels.opOf(it) == AbacusOp.DIV })
        assertEquals(
            listOf(180, 170, 160, 150, 140, 135, 125, 115, 105, 95, 100, 95, 90, 85, 80, 90, 85, 80, 75, 70),
            AbacusLevels.all.map { it.timeLimitSeconds },
        )
        for (op in AbacusOp.entries) {
            val times = AbacusLevels.levelsOf(op).map { AbacusLevels.level(it).timeLimitSeconds }
            assertEquals(times.sortedDescending(), times, "less time as $op gets harder")
        }
    }

    /**
     * Each level is harder than the one before it, in the order the level table uses: more digits first; with the
     * same digits, more carrying / borrowing; with both the same, bigger answers.
     */
    @Test
    fun difficultyGrows() {
        val random = Random(3)
        fun digits(n: Int) = n.toString().length
        for (op in AbacusOp.entries) {
            val profiles = (1..5).map { stage ->
                val qs = List(400) { AbacusQuestionGenerator.draw(op, stage, random) }
                listOf(
                    qs.map { (a, b) -> digits(a) + digits(b) }.average(),
                    qs.map { (a, b) -> when (op) { AbacusOp.ADD -> AbacusMath.carries(a, b); AbacusOp.SUB -> AbacusMath.borrows(a, b); else -> 0 } }.average(),
                    qs.map { (a, b) -> AbacusMath.answer(op, a, b)!! }.average(),
                )
            }
            for ((stage, pair) in profiles.zipWithNext().withIndex()) {
                val (easier, harder) = pair
                val decided = easier.zip(harder).firstOrNull { (e, h) -> kotlin.math.abs(e - h) > 1e-9 }
                assertTrue(decided != null && decided.second > decided.first, "$op stage ${stage + 1} → ${stage + 2}: $profiles")
            }
        }
    }

    @Test
    fun freshAttemptsAreRandom() {
        val a = AbacusQuestionGenerator.levelQuestions(4, Random(1)).map { it.text }
        val b = AbacusQuestionGenerator.levelQuestions(4, Random(2)).map { it.text }
        assertTrue(a != b)
    }

    @Test
    fun dailyIsStableForTheDayAndChangesNextDay() {
        val today = AbacusQuestionGenerator.dailyQuestions("2026-11-06", "player1", 2)
        assertEquals(today, AbacusQuestionGenerator.dailyQuestions("2026-11-06", "player1", 2))
        assertTrue(today != AbacusQuestionGenerator.dailyQuestions("2026-11-07", "player1", 2))
        assertTrue(today != AbacusQuestionGenerator.dailyQuestions("2026-11-06", "player2", 2))
        assertEquals(10, today.size)
        assertEquals(AbacusOp.entries.toSet(), today.map { it.op }.toSet(), "all four operations")
        assertTrue(today.groupingBy { it.op }.eachCount().values.all { it in 2..3 }, "balanced")
        assertEquals(10, today.map { Triple(it.op, it.a, it.b) }.toSet().size)
    }
}
