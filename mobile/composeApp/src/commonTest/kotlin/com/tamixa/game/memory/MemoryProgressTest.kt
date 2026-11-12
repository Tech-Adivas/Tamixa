package com.tamixa.game.memory

import com.tamixa.game.tangram.FakeTangramPreferences
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Unlocking, best results, encoding and persistence through [PreferencesPort]. */
class MemoryProgressTest {
    @Test
    fun onlyLevelOneIsUnlockedAtFirst() {
        val p = MemoryMatchProgress()
        assertTrue(p.isUnlocked(1))
        assertFalse(p.isUnlocked(2))
        assertEquals(1, p.highestUnlocked)
        assertEquals(0, p.completedCount)
    }

    @Test
    fun completingALevelUnlocksTheNextOnly() {
        val p = MemoryMatchProgress().withResult(1, stars = 2, moves = 4, timeMs = 9000)
        assertTrue(p.isCompleted(1))
        assertTrue(p.isUnlocked(2))
        assertFalse(p.isUnlocked(3))
        val p2 = p.withResult(2, 3, 3, 5000)
        assertTrue(p2.isUnlocked(3))
        assertTrue(p2.isUnlocked(1), "completed levels stay open")
    }

    @Test
    fun replayKeepsBestResults() {
        val p = MemoryMatchProgress()
            .withResult(1, stars = 3, moves = 2, timeMs = 9000)
            .withResult(1, stars = 1, moves = 9, timeMs = 4000)
        val r = p.resultFor(1)!!
        assertEquals(3, r.stars)
        assertEquals(2, r.bestMoves)
        assertEquals(4000, r.bestTimeMs)
        assertEquals(1, p.completedCount)
    }

    @Test
    fun replayingAnEarlierLevelNeverLocksLaterOnes() {
        var p = MemoryMatchProgress()
        for (n in 1..5) p = p.withResult(n, 2, 10, 1000)
        p = p.withResult(2, 1, 30, 9000)
        assertEquals(6, p.highestUnlocked)
        assertEquals(5, p.completedCount)
    }

    @Test
    fun starsAreClampedToAtLeastOne() {
        val p = MemoryMatchProgress().withResult(1, stars = 0, moves = 50, timeMs = 1)
        assertEquals(1, p.resultFor(1)!!.stars)
    }

    @Test
    fun lastLevelDoesNotUnlockPastTwenty() {
        var p = MemoryMatchProgress()
        for (n in 1..20) p = p.withResult(n, 3, n, 1000)
        assertEquals(20, p.highestUnlocked)
        assertEquals(60, p.totalStars)
    }

    @Test
    fun encodeDecodeRoundTrip() {
        val p = MemoryMatchProgress(soundOn = false)
            .withResult(1, 3, 2, 12_345)
            .withResult(2, 2, 7, 60_000)
        assertEquals(p, MemoryMatchProgress.decode(p.encode()))
        assertEquals(MemoryMatchProgress(), MemoryMatchProgress.decode(MemoryMatchProgress().encode()))
    }

    @Test
    fun corruptDataGivesEmptyProgressNeverACrash() {
        for (raw in listOf("", "garbage", "v2|s1|1:3:2:5", "v1|s1|x:y", "v1|s1|99:3:2:5,1:9:2:5,1:2")) {
            val p = MemoryMatchProgress.decode(raw)
            assertEquals(0, p.completedCount, raw)
        }
        // Valid rows survive next to broken ones.
        assertEquals(1, MemoryMatchProgress.decode("v1|s1|1:3:2:5,bad,2:7:1:1").completedCount)
    }

    @Test
    fun storePersistsAcrossInstancesLikeAnAppRestart() = runTest {
        val prefs = FakeTangramPreferences()
        val store = MemoryProgressStore(prefs)
        val level1 = MemoryLevels.byNumber(1)!!
        val stars = store.recordCompletion(level1, moves = 2, timeMs = 8000)
        assertEquals(3, stars)
        store.setSoundOn(false)

        val reopened = MemoryProgressStore(prefs)
        val loaded = reopened.loadProgress()
        assertTrue(loaded.isCompleted(1))
        assertTrue(loaded.isUnlocked(2))
        assertEquals(3, loaded.resultFor(1)!!.stars)
        assertFalse(loaded.soundOn)
        assertNull(loaded.resultFor(2))
        // Untouched: Tangram's own progress.
        assertEquals("", prefs.tangram)
    }

    @Test
    fun recordCompletionReturnsStarsForThisRunEvenIfBestIsHigher() = runTest {
        val store = MemoryProgressStore(FakeTangramPreferences())
        val level4 = MemoryLevels.byNumber(4)!!
        assertEquals(3, store.recordCompletion(level4, 5, 1000))
        assertEquals(1, store.recordCompletion(level4, 30, 1000))
        assertEquals(3, store.progress.value.resultFor(4)!!.stars)
    }
}
