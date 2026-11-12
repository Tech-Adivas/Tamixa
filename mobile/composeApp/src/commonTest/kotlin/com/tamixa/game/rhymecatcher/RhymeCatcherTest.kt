package com.tamixa.game.rhymecatcher

import com.tamixa.domain.RhymeDetail
import com.tamixa.domain.RhymeLine
import com.tamixa.domain.RhymeNarration
import com.tamixa.domain.RhymeWordTiming
import com.tamixa.domain.SingAttemptResult
import com.tamixa.domain.SungWord
import com.tamixa.game.tangram.FakeTangramPreferences
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val TWINKLE = listOf(
    "Twinkle, twinkle, little star," to 0, "How I wonder what you are!" to 0, "Up above the world so high," to 0,
    "Like a diamond in the sky." to 0, "Twinkle, twinkle, little star," to 0, "How I wonder what you are!" to 0,
)

private fun detail(id: Long = 7, lines: List<Pair<String, Int>> = TWINKLE) = RhymeDetail(
    id = id, title = "Twinkle", category = "bedtime",
    lyrics = lines.joinToString("\n") { it.first }, lines = lines.map { RhymeLine(it.first, it.second) },
)

/** Real-looking timings: every lyric word 400 ms apart. */
private fun timings(d: RhymeDetail, skip: Set<Int> = emptySet()): List<RhymeWordTiming> {
    val words = RhymeCatcherAdapter.wordsOf(d).second
    return words.filter { it.index !in skip }.map { RhymeWordTiming(it.text.trim(',', '!', '.'), 1000L + it.index * 400, 1000L + it.index * 400 + 350) }
}

private fun narration(d: RhymeDetail, status: String = "READY", seconds: Int = 20, words: List<RhymeWordTiming> = timings(d)) =
    RhymeNarration(rhymeId = d.id, voiceKey = "default", audioUrl = "https://x/a.mp3", durationSeconds = seconds, timingStatus = status, words = if (status == "READY") words else emptyList())

private fun result(accuracy: Int, total: Int = 1, status: String = "SCORED") =
    SingAttemptResult(rhymeId = 7, status = status, heardText = "star", words = List(total) { SungWord("star", "star", accuracy >= 50) },
        correct = (accuracy * total + 50) / 100, total = total, accuracy = accuracy)

class RhymeCatcherAdapterTest {
    @Test
    fun keepsTheOriginalRhymeIdTitleAndWords() {
        val d = detail()
        val r = RhymeCatcherAdapter.build(d, narration(d))
        assertEquals(7, r.rhymeId)
        assertEquals("Twinkle", r.title)
        assertEquals(6, r.lines.size)
        assertEquals("Twinkle,", r.words.first().text)
        assertEquals("twinkle", r.words.first().key)
    }

    @Test
    fun realTimingsAreAttachedAndMakeTheRhymeSynced() {
        val d = detail()
        val r = RhymeCatcherAdapter.build(d, narration(d))
        assertTrue(r.synced)
        assertEquals(1000L, r.words[0].startMs)
        assertTrue(r.challenges.all { it.synced })
    }

    @Test
    fun noTimingsAreInventedWhenThereAreNone() {
        val d = detail()
        for (status in listOf("PENDING", "FAILED", "UNAVAILABLE")) {
            val r = RhymeCatcherAdapter.build(d, narration(d, status = status))
            assertFalse(r.synced, status)
            assertTrue(r.words.all { it.startMs == null }, status)
            assertTrue(r.challenges.none { it.synced }, status)
        }
        val noAudio = RhymeCatcherAdapter.build(d, null)
        assertNull(noAudio.audioUrl)
        assertEquals("NO_AUDIO", noAudio.timingStatus)
        assertTrue(noAudio.challenges.isNotEmpty(), "rhymes without audio are still playable (guided)")
    }

    @Test
    fun aWordTheAlignerSkippedStaysUntimed() {
        val d = detail()
        val r = RhymeCatcherAdapter.build(d, narration(d, words = timings(d, skip = setOf(3))))
        assertNull(r.words[3].startMs)
        assertNotNull(r.words[4].startMs, "matching continues after the gap")
    }

    @Test
    fun challengesComeFromThisRhymesOwnWords() {
        val d = detail()
        val r = RhymeCatcherAdapter.build(d, narration(d))
        val allKeys = r.words.map { it.key }
        r.challenges.forEach { ch ->
            assertEquals(ch.words.joinToString(" ") { r.words[it].text }, ch.expectedText)
            assertTrue(ch.words.all { it in r.lines[ch.line].wordIndices })
            assertTrue(ch.words.all { r.words[it].key in allKeys })
            assertTrue(ch.line >= 1, "the first line is heard before any challenge")
        }
        // Blanks are whole lines, or the ending phrase of a long line.
        r.challenges.forEach { ch ->
            val line = r.lines[ch.line]
            when (ch.type) {
                ChallengeType.MissingLine -> assertEquals(line.wordIndices, ch.words)
                ChallengeType.MissingPhrase -> {
                    assertEquals(line.lastWord, ch.words.last)
                    assertEquals(ChallengePlanner.PHRASE_WORDS, ch.wordCount)
                }
            }
        }
    }

    @Test
    fun syncedChallengePausesJustBeforeTheHiddenWords() {
        val d = detail()
        val ch = RhymeCatcherAdapter.build(d, narration(d)).challenges.first()
        assertEquals(ch.gapStartMs!! - RhymeCatcherAdapter.PAUSE_LEAD_MS, ch.pauseAtMs)
        assertTrue(ch.gapEndMs!! > ch.gapStartMs!!)
        assertTrue(ch.lineStartMs!! <= ch.gapStartMs!!)
    }

    @Test
    fun indicScriptsKeepVowelSigns() {
        assertEquals("நிலா", RhymeCatcherAdapter.key("நிலா,"))
    }
}

class ChallengePlannerTest {
    @Test
    fun twoBlanksForShortAndMediumRhymesThreeForLongOnes() {
        assertEquals(2, ChallengePlanner.blankCount(45_000, 8))
        assertEquals(2, ChallengePlanner.blankCount(110_000, 8))
        assertEquals(3, ChallengePlanner.blankCount(150_000, 8))
        assertEquals(3, ChallengePlanner.blankCount(60_000, 14), "many lines count as long")
        assertEquals(1, ChallengePlanner.blankCount(150_000, 1), "never more blanks than lines")
        for (seed in 0 until 50) {
            val n = RhymeCatcherAdapter.build(detail(), null, seed = seed).challenges.size
            assertTrue(n in 2..3, "seed $seed gave $n blanks")
        }
    }

    @Test
    fun repeatedLinesAreNeverBothBlanks() {
        // Twinkle repeats "Twinkle, twinkle, little star," and "How I wonder what you are!".
        for (seed in 0 until 100) {
            val r = RhymeCatcherAdapter.build(detail(), null, seed = seed)
            val texts = r.challenges.map { ch -> ch.words.joinToString(" ") { r.words[it].key } }
            assertEquals(texts.size, texts.toSet().size, "seed $seed")
        }
    }

    @Test
    fun freshSessionsPickDifferentBlanksButASessionIsStable() {
        val lines = (1..16).map { "Line number $it goes here" to 0 }
        val d = detail(lines = lines)
        val picks = (0 until 20).map { seed -> RhymeCatcherAdapter.build(d, null, seed = seed).challenges.map { it.line } }.toSet()
        assertTrue(picks.size > 5, "sessions vary")
        val a = RhymeCatcherAdapter.build(d, null, seed = 42).challenges.map { it.line }
        assertEquals(a, RhymeCatcherAdapter.build(d, null, seed = 42).challenges.map { it.line }, "same session, same blanks")
        // Rebuilding with the session's saved lines (e.g. after word timings arrive, or resume) keeps them exactly.
        assertEquals(a, RhymeCatcherAdapter.build(d, null, seed = 999, fixedBlankLines = a).challenges.map { it.line })
    }

    @Test
    fun theNextSessionAvoidsLastSessionsLines() {
        val lines = (1..16).map { "Line number $it goes here" to 0 }
        val d = detail(lines = lines)
        for (seed in 0 until 30) {
            val first = RhymeCatcherAdapter.build(d, null, seed = seed).challenges.map { it.line }
            val next = RhymeCatcherAdapter.build(d, null, seed = seed + 1000, avoidLines = first.toSet()).challenges.map { it.line }
            assertTrue(next.none { it in first }, "seed $seed: $first then $next")
        }
    }

    @Test
    fun longLinesBecomeShortPhraseBlanks() {
        val d = detail(lines = listOf(
            "A short opening line" to 0,
            "This is a very long line with far too many words to sing back" to 0,
            "Another short line here" to 0,
            "And one more line" to 0,
        ))
        val r = RhymeCatcherAdapter.build(d, null, fixedBlankLines = listOf(1))
        assertEquals(ChallengeType.MissingPhrase, r.challenges.single().type)
        assertEquals("to sing back", r.challenges.single().expectedText.substringAfter("words "))
    }

    @Test
    fun veryShortRhymesStillGetAChallenge() {
        val d = detail(lines = listOf("Ding, dong, bell," to 0, "Pussy's in the well." to 0))
        val r = RhymeCatcherAdapter.build(d, null)
        assertTrue(r.challenges.isNotEmpty())
    }
}

class RhymeCatcherEngineTest {
    private fun guided() = RhymeCatcherAdapter.build(detail(), null)
    private fun synced() = detail().let { RhymeCatcherAdapter.build(it, narration(it)) }

    @Test
    fun bandsUseThe75PercentPassMark() {
        assertEquals(CatcherBand.Excellent, CatcherBand.of(90))
        assertEquals(CatcherBand.Great, CatcherBand.of(75))
        assertEquals(CatcherBand.GuidedRetry, CatcherBand.of(74))
        assertEquals(CatcherBand.GuidedRetry, CatcherBand.of(50))
        assertEquals(CatcherBand.PatientTeaching, CatcherBand.of(49))
        assertTrue(CatcherBand.Great.passed)
        assertFalse(CatcherBand.GuidedRetry.passed)
    }

    @Test
    fun syncedSessionApproachesThenPausesAtEachChallenge() {
        var s = RhymeCatcherEngine.start(synced())
        s = RhymeCatcherEngine.finishLearning(RhymeCatcherEngine.startLearning(s))
        assertEquals(CatcherPhase.Learned, s.phase)
        s = RhymeCatcherEngine.startSinging(s)
        assertIs<CatcherPhase.Approaching>(s.phase)
        s = RhymeCatcherEngine.reachedPause(s)
        assertEquals(CatcherPhase.Challenge(0), s.phase)
        assertEquals(MicState.READY, s.mic)
    }

    @Test
    fun guidedSessionGoesStraightToChallenges() {
        val s = RhymeCatcherEngine.startSinging(RhymeCatcherEngine.start(guided()))
        assertEquals(CatcherPhase.Challenge(0), s.phase)
    }

    @Test
    fun belowPassMarkTeachesAndDoesNotAdvance() {
        var s = RhymeCatcherEngine.startSinging(RhymeCatcherEngine.start(guided()))
        s = RhymeCatcherEngine.onResult(s, result(40))
        assertEquals(CatcherBand.PatientTeaching, s.lastBand)
        assertFalse(s.currentOutcome!!.passed)
        assertEquals(CatcherPhase.Challenge(0), RhymeCatcherEngine.next(s).phase, "can't skip ahead without passing")
        s = RhymeCatcherEngine.retry(s)
        assertEquals(MicState.READY, s.mic)
        s = RhymeCatcherEngine.onResult(s, result(80))
        assertTrue(s.currentOutcome!!.passed)
        assertEquals(80, s.currentOutcome!!.bestAccuracy)
        assertEquals(40, s.currentOutcome!!.firstAccuracy)
        assertEquals(CatcherPhase.Challenge(1), RhymeCatcherEngine.next(s).phase)
    }

    @Test
    fun unclearRecordingsAreNotScoredOrCounted() {
        var s = RhymeCatcherEngine.startSinging(RhymeCatcherEngine.start(guided()))
        s = RhymeCatcherEngine.onResult(s, result(0, status = "UNCLEAR"))
        assertEquals(MicState.ERROR, s.mic)
        assertEquals(CatcherNotice.Unclear, s.notice)
        assertEquals(0, s.attempts)
        assertNull(s.currentOutcome)
    }

    @Test
    fun repeatedDifficultyOffersFinishingTogether() {
        var s = RhymeCatcherEngine.startSinging(RhymeCatcherEngine.start(guided()))
        repeat(RhymeCatcherEngine.ATTEMPTS_BEFORE_GUIDED) {
            assertFalse(s.offerGuidedFinish)
            s = RhymeCatcherEngine.retry(RhymeCatcherEngine.onResult(s, result(30)))
        }
        assertTrue(s.offerGuidedFinish)
        s = RhymeCatcherEngine.finishTogether(s)
        assertEquals(CatcherPhase.Challenge(1), s.phase)
        assertTrue(s.outcomes[0]!!.assisted)
        assertEquals(30, s.outcomes[0]!!.bestAccuracy, "the real best score is kept")
    }

    @Test
    fun completingAllChallengesFinishesAndSummarisesRealScores() {
        var s = RhymeCatcherEngine.startSinging(RhymeCatcherEngine.start(guided()))
        val n = s.rhyme.challenges.size
        repeat(n) { s = RhymeCatcherEngine.next(RhymeCatcherEngine.onResult(s, result(if (it == 0) 100 else 80))) }
        assertEquals(CatcherPhase.Completed, s.phase)
        val sum = RhymeCatcherEngine.summary(s)
        assertEquals(n, sum.challengesCompleted)
        assertEquals((100 + 80 * (n - 1) + n / 2) / n, sum.score)
    }

    @Test
    fun anInterruptedSessionResumesAtTheSameBlank() {
        var s = RhymeCatcherEngine.startSinging(RhymeCatcherEngine.start(guided()))
        s = RhymeCatcherEngine.next(RhymeCatcherEngine.onResult(s, result(90)))
        val saved = s.outcomes
        val resumed = RhymeCatcherEngine.resume(guided(), 1, saved)
        assertEquals(CatcherPhase.Challenge(1), resumed.phase)
        assertEquals(90, resumed.outcomes[0]!!.bestAccuracy)
    }

    @Test
    fun tappedWordsAreScoredByWhatWasActuallyTapped() {
        val s = RhymeCatcherEngine.startSinging(RhymeCatcherEngine.start(guided()))
        val ch = s.currentChallenge!!
        val words = ch.words.map { s.rhyme.words[it].text.trim(',', '.', '!') }
        val all = RhymeCatcherEngine.choiceResult(s, words)
        assertEquals(100, all.accuracy)
        val half = RhymeCatcherEngine.choiceResult(s, words.take(words.size / 2))
        assertEquals(words.size / 2, half.correct)
        assertTrue(half.accuracy < 75)
        val wrongOrder = RhymeCatcherEngine.choiceResult(s, words.reversed())
        assertTrue(wrongOrder.accuracy < 100)
    }

    @Test
    fun syncedSessionPlaysTheRestOfTheRhymeAfterTheLastChallenge() {
        var s = RhymeCatcherEngine.startSinging(RhymeCatcherEngine.start(synced()))
        val n = s.rhyme.challenges.size
        repeat(n) {
            s = RhymeCatcherEngine.reachedPause(s)
            s = RhymeCatcherEngine.next(RhymeCatcherEngine.onResult(s, result(95)))
        }
        assertEquals(CatcherPhase.Finale, s.phase)
        assertEquals(CatcherPhase.Completed, RhymeCatcherEngine.finishFinale(s).phase)
    }
}

class RhymeCatcherProgressTest {
    private fun summary(score: Int) = SessionSummary(
        score = score, correctWords = 5, totalWords = 6, challengesCompleted = 3, challengesPassed = 3, challengeCount = 3,
        improvedChallenges = 0, excellentChallenges = 0, assistedChallenges = 0,
    )

    @Test
    fun starsAlwaysAtLeastOneForFinishing() {
        assertEquals(1, CatcherRewards.stars(10))
        assertEquals(2, CatcherRewards.stars(75))
        assertEquals(3, CatcherRewards.stars(90))
    }

    @Test
    fun recordsAreKeptPerOriginalRhymeIdAndKeepBests() {
        val (p1, r1) = CatcherProgressRules.apply(RhymeCatcherProgress(), 7, summary(80))
        assertEquals(80, p1.recordFor(7)!!.bestScore)
        assertFalse(r1.beatPersonalBest, "a first run sets a best, it doesn't beat one")
        val (p2, r2) = CatcherProgressRules.apply(p1, 7, summary(60))
        assertEquals(80, p2.recordFor(7)!!.bestScore)
        assertEquals(60, p2.recordFor(7)!!.lastScore)
        assertEquals(2, p2.recordFor(7)!!.timesCompleted)
        assertFalse(r2.beatPersonalBest)
        val (p3, r3) = CatcherProgressRules.apply(p2, 7, summary(95))
        assertTrue(r3.beatPersonalBest)
        assertEquals(3, p3.recordFor(7)!!.stars)
        assertNull(p3.recordFor(8))
    }

    @Test
    fun storePersistsAcrossRestartsAndLeavesOtherGamesAlone() = runTest {
        val prefs = FakeTangramPreferences()
        val result = RhymeCatcherProgressStore(prefs).recordCompletion(7, summary(92))
        assertEquals(3, result.stars)
        val reopened = RhymeCatcherProgressStore(prefs).load()
        assertEquals(92, reopened.recordFor(7)!!.bestScore)
        assertEquals("", prefs.memoryMatch)
        assertEquals("", prefs.tangram)
    }

    @Test
    fun oldSavedDataWithLocalCoinsStillLoads() {
        val old = """{"records":{"7":{"rhymeId":7,"bestScore":88,"stars":2,"timesCompleted":1}},"coins":40,"trophies":1}"""
        assertEquals(88, RhymeCatcherProgress.decode(old).recordFor(7)!!.bestScore)
    }

    @Test
    fun corruptDataGivesEmptyProgress() {
        assertEquals(RhymeCatcherProgress(), RhymeCatcherProgress.decode("{not json"))
        assertEquals(RhymeCatcherProgress(), RhymeCatcherProgress.decode(""))
    }
}
