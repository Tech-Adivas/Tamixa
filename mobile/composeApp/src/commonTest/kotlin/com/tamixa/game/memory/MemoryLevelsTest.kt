package com.tamixa.game.memory

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The 20-level table, previews, picture pools and star thresholds. */
class MemoryLevelsTest {
    /** (pairs, rows, columns) per level, exactly as specified. */
    private val expected = listOf(
        Triple(2, 2, 2), Triple(3, 2, 3), Triple(4, 2, 4), Triple(5, 2, 5), Triple(6, 3, 4),
        Triple(7, 2, 7), Triple(8, 4, 4), Triple(9, 3, 6), Triple(10, 4, 5), Triple(11, 2, 11),
        Triple(12, 4, 6), Triple(13, 2, 13), Triple(14, 4, 7), Triple(15, 5, 6), Triple(16, 4, 8),
        Triple(17, 2, 17), Triple(18, 6, 6), Triple(19, 2, 19), Triple(20, 5, 8), Triple(22, 4, 11),
    )

    @Test
    fun exactlyTwentyLevelsMatchTheSpecifiedProgression() {
        assertEquals(20, MemoryLevels.count)
        MemoryLevels.all.forEachIndexed { i, level ->
            val (pairs, rows, cols) = expected[i]
            assertEquals(i + 1, level.number)
            assertEquals(pairs, level.pairs, "level ${level.number} pairs")
            assertEquals(rows, level.rows, "level ${level.number} rows")
            assertEquals(cols, level.columns, "level ${level.number} columns")
            assertEquals(level.cardCount, rows * cols, "level ${level.number}: grid must hold every card")
            assertEquals(0, level.cardCount % 2)
        }
    }

    @Test
    fun pairsNeverDecrease() {
        MemoryLevels.all.zipWithNext().forEach { (a, b) -> assertTrue(b.pairs > a.pairs, "level ${b.number}") }
    }

    @Test
    fun previewDurationsFollowTheBands() {
        val expectedMs = listOf(5000, 5000, 5000, 4000, 4000, 4000, 3500, 3500, 3500, 3000, 3000, 3000, 2500, 2500, 2500, 2000, 2000, 2000, 1500, 1500)
        assertEquals(expectedMs.map { it.toLong() }, MemoryLevels.all.map { it.previewMs })
    }

    @Test
    fun everyThemeHasEnoughDistinctPictures() {
        MemoryLevels.all.forEach { level ->
            val pictures = level.theme.pictures
            assertTrue(pictures.size >= level.pairs, "level ${level.number}: ${level.theme} has ${pictures.size} < ${level.pairs}")
            assertEquals(pictures.size, pictures.map { it.glyph }.toSet().size, "${level.theme} has duplicate pictures")
            assertEquals(pictures.size, pictures.map { it.key }.toSet().size)
        }
    }

    @Test
    fun specExampleThresholdsForFivePairs() {
        val level4 = MemoryLevels.byNumber(4)!!
        assertEquals(5, level4.pairs)
        assertEquals(3, MemoryEngine.calculateStars(level4, 5))
        assertEquals(3, MemoryEngine.calculateStars(level4, 7))
        assertEquals(2, MemoryEngine.calculateStars(level4, 8))
        assertEquals(2, MemoryEngine.calculateStars(level4, 11))
        assertEquals(1, MemoryEngine.calculateStars(level4, 12))
    }

    @Test
    fun finishingAlwaysEarnsAtLeastOneStar() {
        MemoryLevels.all.forEach { level ->
            for (moves in listOf(level.pairs, level.pairs * 3, 10_000)) {
                assertTrue(MemoryEngine.calculateStars(level, moves) in 1..3)
            }
            assertEquals(3, MemoryEngine.calculateStars(level, level.pairs), "perfect game on level ${level.number}")
        }
    }
}
