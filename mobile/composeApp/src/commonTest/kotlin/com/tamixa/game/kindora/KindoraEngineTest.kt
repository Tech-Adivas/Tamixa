package com.tamixa.game.kindora

import com.tamixa.game.tangram.FakeTangramPreferences
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KindoraEngineTest {

    // ------------------------------------------------------------------------------------------- catalogue

    @Test
    fun campaignHasFiveWorldsTwentyLevelsAndSixtyStars() {
        assertEquals(5, KindoraCatalog.worlds.size)
        assertEquals(20, KindoraCatalog.levels.size)
        assertEquals(60, KindoraCatalog.MAX_STARS)
        KindoraCatalog.worlds.forEach { assertEquals(4, KindoraCatalog.levelsOf(it.number).size) }
        assertEquals("Pip's First Clean Park", KindoraCatalog.level(1).title)
        assertEquals("Pip's World of Tomorrow", KindoraCatalog.level(20).title)
    }

    @Test
    fun allFourteenMechanicsAreUsedAndNeverTwiceInARow() {
        val mechanics = KindoraCatalog.levels.map { it.mechanic }
        assertEquals(KindoraMechanic.entries.toSet(), mechanics.toSet())
        mechanics.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
    }

    // ------------------------------------------------------------------------------------------- level 1

    @Test
    fun ageChangesTheRealPuzzleConfiguration() {
        val sizes = KindoraAge.entries.map { KindoraLevels.cleanPark(it) }.map { it.tokens.size to it.bins.size }
        assertEquals(listOf(3 to 2, 6 to 3, 8 to 4, 10 to 6), sizes)
    }

    @Test
    fun everyLevelOneItemHasAValidBinAndAnExplanation() {
        KindoraAge.entries.forEach { age ->
            val spec = KindoraLevels.cleanPark(age)
            val bins = spec.bins.map { it.id }.toSet()
            spec.tokens.forEach { t ->
                assertTrue(t.target in bins, "${t.id} → ${t.target} for $age")
                assertTrue(t.why.isNotBlank())
            }
            assertTrue(spec.hints.isNotEmpty())
        }
    }

    @Test
    fun wrongDropIsExplainedAndCanBeCorrected() {
        val spec = KindoraLevels.cleanPark(KindoraAge.EXPLORER)
        val (afterWrong, wrong) = SortEngine.drop(spec, SortState(), "banana", "plastic")
        assertIs<KindoraFeedback.Incorrect>(wrong)
        assertTrue(wrong.message.contains("food", ignoreCase = true))
        assertFalse("banana" in afterWrong.placed)
        assertEquals(1, afterWrong.score.mistakes)

        val (afterFix, right) = SortEngine.drop(spec, afterWrong, "banana", "compost")
        assertIs<KindoraFeedback.Correct>(right)
        assertEquals(1, afterFix.score.corrections)
    }

    @Test
    fun solvingEverythingCompletesTheLevel() {
        val spec = KindoraLevels.cleanPark(KindoraAge.INVENTOR)
        var state = SortState()
        var last: KindoraFeedback? = null
        spec.tokens.forEach { t ->
            val (s, f) = SortEngine.drop(spec, state, t.id, t.target!!)
            state = s; last = f
        }
        assertIs<KindoraFeedback.Solved>(last)
        assertTrue(SortEngine.isSolved(spec, state))
        assertEquals(1f, SortEngine.progress(spec, state))
        assertEquals(3, KindoraScoring.stars(state.score, KindoraAge.INVENTOR))
    }

    @Test
    fun droppingAPlacedItemAgainChangesNothing() {
        val spec = KindoraLevels.cleanPark(KindoraAge.TODDLER)
        val (s1, _) = SortEngine.drop(spec, SortState(), "bottle", "recycle")
        val (s2, f) = SortEngine.drop(spec, s1, "bottle", "compost")
        assertEquals(s1, s2)
        assertIs<KindoraFeedback.Info>(f)
    }

    // ------------------------------------------------------------------------------------------- scoring

    @Test
    fun starsAreNeverZeroAndHintsDoNotRemoveEverything() {
        val messy = KindoraScore(helpfulActions = 6, mistakes = 12, corrections = 0, hintsUsed = 9)
        KindoraAge.entries.forEach { assertTrue(KindoraScoring.stars(messy, it) >= 1) }
        assertEquals(3, KindoraScoring.stars(messy, KindoraAge.TODDLER))
        assertEquals(2, KindoraScoring.stars(KindoraScore(helpfulActions = 6, hintsUsed = 3), KindoraAge.EXPLORER))
    }

    @Test
    fun kindnessKnowledgeRewardsCorrections() {
        val a = KindoraScoring.kindnessKnowledge(KindoraScore(helpfulActions = 6, mistakes = 1, corrections = 0), KindoraAge.EXPLORER)
        val b = KindoraScoring.kindnessKnowledge(KindoraScore(helpfulActions = 6, mistakes = 1, corrections = 1), KindoraAge.EXPLORER)
        assertTrue(b > a)
    }

    // ------------------------------------------------------------------------------------------- progress

    @Test
    fun replayKeepsTheBestResultAndNeverDoublesTotals() = runTest {
        val store = KindoraProgressStore(FakeTangramPreferences())
        val first = store.recordCompletion(1, KindoraScore(helpfulActions = 6, mistakes = 5, hintsUsed = 3), KindoraAge.EXPLORER)
        assertTrue(first.firstCompletion)
        val firstStars = store.save.value.totalStars
        val firstKk = store.save.value.kindnessKnowledge

        // A worse replay changes nothing but the play count.
        val replay = store.recordCompletion(1, KindoraScore(helpfulActions = 6, mistakes = 9, hintsUsed = 6), KindoraAge.EXPLORER)
        assertFalse(replay.firstCompletion)
        assertEquals(firstStars, store.save.value.totalStars)
        assertEquals(firstKk, store.save.value.kindnessKnowledge)
        assertEquals(1, store.save.value.completedLevels)

        // A better replay raises the level to 3 stars, still counted once.
        store.recordCompletion(1, KindoraScore(helpfulActions = 6), KindoraAge.EXPLORER)
        assertEquals(3, store.save.value.totalStars)
        assertEquals(2 + 1, store.save.value.levels.getValue(1).plays)
    }

    @Test
    fun unlockingAndWorldCompletionFollowTheRules() = runTest {
        val store = KindoraProgressStore(FakeTangramPreferences())
        val save0 = store.load()
        assertTrue(save0.isUnlocked(1))
        assertFalse(save0.isUnlocked(2))
        assertFalse(save0.worldUnlocked(2))

        for (level in 1..3) store.recordCompletion(level, KindoraScore(helpfulActions = 3), KindoraAge.EXPLORER)
        assertFalse(store.save.value.worldCompleted(1))
        val fourth = store.recordCompletion(4, KindoraScore(helpfulActions = 3), KindoraAge.EXPLORER)
        assertEquals(1, fourth.worldJustCompleted)
        assertTrue(store.save.value.worldCompleted(1))
        assertTrue(store.save.value.worldUnlocked(2))
        assertEquals(listOf(1), store.save.value.cosmetics)
        // Replaying a level of a finished world does not "complete" it again.
        assertNull(store.recordCompletion(4, KindoraScore(helpfulActions = 3), KindoraAge.EXPLORER).worldJustCompleted)
    }

    @Test
    fun progressSurvivesARestartAndPausedPuzzlesResume() = runTest {
        val prefs = FakeTangramPreferences()
        val store = KindoraProgressStore(prefs)
        store.setAge(KindoraAge.INVENTOR)
        store.recordCompletion(1, KindoraScore(helpfulActions = 8), KindoraAge.INVENTOR)
        val paused = SortState(placed = mapOf("bottle" to "plasticmetal"), score = KindoraScore(helpfulActions = 1))
        store.suspend(KindoraSuspended(2, KindoraAge.INVENTOR.key, sort = paused))

        val reopened = KindoraProgressStore(prefs).load()
        assertEquals(KindoraAge.INVENTOR, reopened.ageGroup)
        assertTrue(reopened.isCompleted(1))
        assertEquals(paused, reopened.suspended?.sort)
    }

    @Test
    fun corruptOrOutOfRangeSavesAreHandledGracefully() {
        assertEquals(KindoraSave(), KindoraSave.decode("{not json"))
        val tampered = KindoraSave.decode("""{"levels":{"1":{"stars":9,"kindnessKnowledge":-5},"99":{"stars":3,"kindnessKnowledge":10}}}""")
        assertEquals(setOf(1), tampered.levels.keys)
        assertEquals(3, tampered.totalStars)
        assertEquals(0, tampered.kindnessKnowledge)
        assertTrue(tampered.totalStars <= KindoraCatalog.MAX_STARS)
    }
}
