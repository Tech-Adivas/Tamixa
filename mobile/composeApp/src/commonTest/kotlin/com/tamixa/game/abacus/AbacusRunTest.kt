package com.tamixa.game.abacus

import com.tamixa.game.tangram.FakeTangramPreferences
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AbacusRunTest {

    private fun AbacusRun.answerAll(firstTry: Int): AbacusRun {
        var run = this
        for (i in 0 until 10) {
            val q = run.current!!.question
            if (i >= firstTry) run = AbacusRuns.submit(run, q.answer + 1).first
            run = AbacusRuns.next(AbacusRuns.submit(run, q.answer).first)
        }
        return run
    }

    @Test
    fun scoringAndStars() {
        val perfect = AbacusRuns.tick(AbacusRuns.level(1, Random(1)), 60_000).answerAll(firstTry = 10)
        assertEquals(AbacusEnd.COMPLETE, perfect.end)
        assertEquals(100, perfect.accuracy)
        assertEquals(3, AbacusScoring.stars(perfect))
        assertEquals(10 * 100 + 100 + 50, AbacusScoring.total(perfect), "points + completion bonus + capped speed bonus")

        val eight = AbacusRuns.level(1, Random(1)).answerAll(firstTry = 8)
        assertEquals(80, eight.accuracy)
        assertEquals(2, AbacusScoring.stars(eight))
        assertEquals(8 * 100 + 2 * 50, eight.points, "a corrected answer earns 50")
        assertEquals(2, eight.wrongAttempts)

        val five = AbacusRuns.level(1, Random(1)).answerAll(firstTry = 5)
        assertEquals(1, AbacusScoring.stars(five), "completed with correct answers = at least 1 star")
    }

    @Test
    fun noDoublePoints() {
        var run = AbacusRuns.level(2, Random(4))
        val answer = run.current!!.question.answer
        run = AbacusRuns.submit(run, answer).first
        val (again, feedback) = AbacusRuns.submit(run, answer)
        assertEquals(AbacusFeedback.Ignored, feedback)
        assertEquals(100, again.points)
    }

    @Test
    fun wrongAnswerDoesNotBlock() {
        var run = AbacusRuns.level(3, Random(4))
        val (afterWrong, feedback) = AbacusRuns.submit(run, 0)
        assertIs<AbacusFeedback.Wrong>(feedback)
        assertEquals(run.current!!.question.answer, feedback.expected)
        assertEquals(run, AbacusRuns.next(run), "cannot move on before answering")
        assertEquals(run, AbacusRuns.skip(run), "cannot skip before trying")
        run = AbacusRuns.skip(afterWrong)
        assertEquals(1, run.index, "after a wrong try the player may move on")
        assertTrue(run.answers[0].skipped)
    }

    @Test
    fun timerEndsLevelsAndTimeAttack() {
        val level = AbacusRuns.level(20)
        assertEquals(70_000, level.limitMs)
        val late = AbacusRuns.tick(level, 70_001)
        assertEquals(AbacusEnd.TIME_UP, late.end)
        assertEquals(0, AbacusScoring.stars(late), "an unfinished level earns no stars")
        assertEquals(late, AbacusRuns.submit(late, 1).first, "no answers after time is up")
        assertEquals(30_000, AbacusRuns.tick(AbacusRuns.tick(level, 30_000), 10_000).elapsedMs, "time never goes back")

        var attack = AbacusRuns.timeAttack(seed = 9)
        repeat(12) { attack = AbacusRuns.next(AbacusRuns.submit(attack, attack.current!!.question.answer).first) }
        assertEquals(13, attack.answers.size, "no fixed number of questions")
        assertEquals(12, attack.bestStreak)
        assertEquals(AbacusEnd.NONE, AbacusRuns.tick(attack, 59_999).end)
        assertEquals(AbacusEnd.COMPLETE, AbacusRuns.tick(attack, 60_000).end, "Time Attack ends at 60 seconds")
        assertTrue(attack.answers.last().question.stage > 1, "it gets harder")
    }

    @Test
    fun endlessEndsOnFirstMistake() {
        var run = AbacusRuns.endless(seed = 5)
        repeat(7) { run = AbacusRuns.next(AbacusRuns.submit(run, run.current!!.question.answer).first) }
        assertEquals(AbacusEnd.NONE, run.end)
        assertNull(run.limitMs)
        run = AbacusRuns.submit(run, run.current!!.question.answer + 1).first
        assertEquals(AbacusEnd.MISTAKE, run.end)
        assertEquals(7, run.correct)
        assertEquals(AbacusEnd.STOPPED, AbacusRuns.stop(AbacusRuns.endless(seed = 5)).end, "the player may stop")
    }

    @Test
    fun accuracyChallengeHasTenMixedQuestions() {
        for (difficulty in AccuracyDifficulty.entries) {
            val run = AbacusRuns.accuracy(difficulty, timed = false, Random(difficulty.ordinal))
            assertEquals(10, run.answers.size)
            assertNull(run.limitMs, "no timer unless chosen")
            assertEquals(AbacusOp.entries.toSet(), run.answers.map { it.question.op }.toSet())
            assertTrue(run.answers.all { it.question.stage in difficulty.stages })
        }
        assertEquals(AbacusRuns.ACCURACY_TIMER_MS, AbacusRuns.accuracy(AccuracyDifficulty.EASY, timed = true).limitMs)
    }

    @Test
    fun tutorialsAppearAtTheRightLevels() {
        assertEquals(AbacusTutorials.BASICS, AbacusTutorials.requiredBefore(1, emptySet()))
        assertEquals("add", AbacusTutorials.requiredBefore(1, setOf("basics")))
        assertNull(AbacusTutorials.requiredBefore(2, setOf("basics")))
        assertEquals("sub", AbacusTutorials.requiredBefore(6, setOf("basics", "add")))
        assertEquals("mul", AbacusTutorials.requiredBefore(11, setOf("basics", "add", "sub")))
        assertEquals("div", AbacusTutorials.requiredBefore(16, setOf("basics", "add", "sub", "mul")))
        assertNull(AbacusTutorials.requiredBefore(16, AbacusTutorials.all.toSet()))
    }

    @Test
    fun progressSurvivesRestartAndUnlocks() = runTest {
        val prefs = FakeTangramPreferences()
        val store = AbacusProgressStore(prefs)
        assertTrue(store.load().playerId.isNotEmpty())
        assertTrue(store.save.value.isUnlocked(1))
        assertFalse(store.save.value.isUnlocked(2))

        val timedOut = AbacusRuns.tick(AbacusRuns.level(1, Random(2)), 999_000)
        store.record(timedOut, "2026-11-06")
        assertFalse(store.save.value.isUnlocked(2), "an unfinished level does not unlock the next")

        val okay = AbacusRuns.level(1, Random(2)).answerAll(firstTry = 6)
        val first = store.record(okay, "2026-11-06")
        assertEquals(1, first.stars)
        assertTrue(first.firstCompletion)
        assertTrue(store.save.value.isUnlocked(2), "1 star is enough to unlock the next level")
        assertFalse(store.save.value.isUnlocked(3))

        val better = AbacusRuns.level(1, Random(3)).answerAll(firstTry = 10)
        store.record(better, "2026-11-06")
        val worse = AbacusRuns.level(1, Random(4)).answerAll(firstTry = 7)
        store.record(worse, "2026-11-06")
        store.markTutorialSeen("basics")
        store.suspendRun(AbacusRuns.level(2, Random(5)))

        val reopened = AbacusProgressStore(prefs).load()
        assertEquals(3, reopened.best(1).stars, "the best result is kept")
        assertEquals(4, reopened.best(1).plays)
        assertEquals(3, reopened.totalStars, "a level is never counted twice")
        assertEquals(1, reopened.completedLevels)
        assertTrue("basics" in reopened.tutorialsSeen)
        assertEquals(2, reopened.suspended?.level, "a paused level survives a restart")
        assertEquals(store.save.value.playerId, reopened.playerId)
        assertEquals(30, reopened.opStats(AbacusOp.ADD).attempted)
    }

    @Test
    fun dailyCountsOncePerDay() = runTest {
        val store = AbacusProgressStore(FakeTangramPreferences())
        val save = store.load()
        val stage = store.dailyStage("2026-11-06")
        val run = AbacusRuns.daily("2026-11-06", save.playerId, stage, practice = false).answerAll(firstTry = 9)
        assertTrue(store.record(run, "2026-11-06").officialDaily)
        val again = AbacusRuns.daily("2026-11-06", save.playerId, stage, practice = true).answerAll(firstTry = 10)
        assertFalse(store.record(again, "2026-11-06").officialDaily, "only one official score a day")
        assertEquals(1, store.save.value.daily.size)
        assertEquals(AbacusScoring.total(run), store.save.value.dailyRecord("2026-11-06")?.score)
        assertEquals(1, store.save.value.dailyStreak(LocalDate(2026, 11, 6)))
        val next = AbacusRuns.daily("2026-11-07", save.playerId, store.dailyStage("2026-11-07"), practice = false).answerAll(firstTry = 10)
        store.record(next, "2026-11-07")
        assertEquals(2, store.save.value.dailyStreak(LocalDate(2026, 11, 7)))
        assertEquals(2, store.save.value.dailyStreak(LocalDate(2026, 11, 8)), "today not played yet: the streak still counts")
        assertEquals(0, store.save.value.dailyStreak(LocalDate(2026, 11, 10)))
        assertEquals(2, store.save.value.longestDailyStreak)
    }

    @Test
    fun modeRecordsKeepTheBest() = runTest {
        val store = AbacusProgressStore(FakeTangramPreferences())
        var run = AbacusRuns.endless(seed = 1)
        repeat(5) { run = AbacusRuns.next(AbacusRuns.submit(run, run.current!!.question.answer).first) }
        store.record(AbacusRuns.stop(run), "2026-11-06")
        store.record(AbacusRuns.stop(AbacusRuns.endless(seed = 2)), "2026-11-06")
        val endless = store.save.value.mode(AbacusRunKind.ENDLESS)
        assertEquals(2, endless.plays)
        assertEquals(5, endless.mostCorrect)
        assertEquals(5, endless.bestStreak)
        assertEquals(500, endless.bestScore)
    }

    @Test
    fun brokenSavesDoNotCrash() {
        assertEquals(AbacusSave(), AbacusSave.decode("not json"))
        assertEquals(AbacusSave(), AbacusSave.decode(""))
        val tampered = AbacusSave.decode("""{"levels":{"1":{"stars":9,"accuracy":400},"99":{"stars":3}},"tutorialsSeen":["basics","hack"],"dailyStage":40}""")
        assertEquals(3, tampered.best(1).stars)
        assertEquals(100, tampered.best(1).accuracy)
        assertNull(tampered.levels[99])
        assertEquals(setOf("basics"), tampered.tutorialsSeen)
        assertEquals(5, tampered.dailyStage)
        val round = AbacusSave.decode(AbacusSave.encode(tampered.copy(suspended = AbacusRuns.level(5, Random(1)))))
        assertNotNull(round.suspended)
        assertEquals(10, round.suspended!!.answers.size)
    }
}
