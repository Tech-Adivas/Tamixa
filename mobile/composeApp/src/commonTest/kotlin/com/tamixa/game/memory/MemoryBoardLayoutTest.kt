package com.tamixa.game.memory

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Board sizing on phones: every card stays tappable and every card is laid out. */
class MemoryBoardLayoutTest {
    private val gap = 8f
    private val minCard = 58f
    private val maxCard = 150f

    private fun fit(level: MemoryLevel, w: Float, h: Float) =
        MemoryBoardLayout.fit(level.cardCount, level.rows, level.columns, w, h, gap, minCard, maxCard)

    @Test
    fun cardsStayTappableOnASmallPhoneForEveryLevel() {
        // ~320 dp wide phone, board area after header / controls.
        MemoryLevels.all.forEach { level ->
            val f = fit(level, 296f, 420f)
            assertTrue(f.cardSize >= minCard, "level ${level.number}: card ${f.cardSize}dp")
            assertTrue(f.columns * f.rows >= level.cardCount, "level ${level.number}: not every card has a slot")
            val usedWidth = f.columns * f.cardSize + (f.columns - 1) * gap
            assertTrue(usedWidth <= 296f + 0.5f, "level ${level.number}: board wider than screen")
        }
    }

    @Test
    fun smallLevelsUseTheirLogicalGridAndFitWithoutScrolling() {
        val l1 = MemoryLevels.byNumber(1)!!
        val f = fit(l1, 360f, 500f)
        assertEquals(2, f.columns)
        assertEquals(2, f.rows)
        assertFalse(f.scrolls)
        assertEquals(maxCard, f.cardSize)
    }

    @Test
    fun longThinGridsReflowInsteadOfTinyCards() {
        val l10 = MemoryLevels.byNumber(10)!! // 2 × 11
        val f = fit(l10, 360f, 520f)
        assertTrue(f.columns in 3..6, "columns ${f.columns}")
        assertTrue(f.cardSize >= minCard)
    }

    @Test
    fun largestLevelScrollsOnlyWhenItMust() {
        val l20 = MemoryLevels.byNumber(20)!!
        val roomy = fit(l20, 700f, 900f) // tablet
        assertFalse(roomy.scrolls)
        val tiny = fit(l20, 296f, 360f)
        assertTrue(tiny.scrolls)
        assertTrue(tiny.cardSize >= minCard)
    }
}
