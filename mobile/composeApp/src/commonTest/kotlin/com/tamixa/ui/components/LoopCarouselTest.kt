package com.tamixa.ui.components

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LoopCarouselTest {
    private fun near(a: Float, b: Float) = assertTrue(abs(a - b) < 1e-4f, "expected $b, got $a")

    @Test
    fun fewStoriesAreRepeatedSoBothSidesAreFull() {
        assertEquals(7, 1 * loopCopies(1))
        assertEquals(8, 4 * loopCopies(4))
        assertEquals(7, 7 * loopCopies(7))
        assertEquals(10, 10 * loopCopies(10))
    }

    @Test
    fun offsetIsTheShortestWayAroundTheRing() {
        near(loopOffset(1, 0f, 8), 1f)
        near(loopOffset(7, 0f, 8), -1f)        // last item sits just left of the first
        near(loopOffset(0, 7f, 8), 1f)         // and the first just right of the last
        near(loopOffset(3, -0.5f, 8), 3.5f)
        near(loopOffset(2, 41f, 8), 1f) // 41 ≡ 1 (mod 8) → item 2 is one to the right
    }

    @Test
    fun indexOfNearestItemWrapsBothWays() {
        assertEquals(0, loopIndex(0.4f, 8))
        assertEquals(1, loopIndex(0.6f, 8))
        assertEquals(7, loopIndex(-1f, 8))
        assertEquals(3, loopIndex(19f, 8))
    }

    @Test
    fun itemsFadeOutRightAtTheWrapEdge() {
        near(loopEdgeAlpha(0f, 8), 1f)
        near(loopEdgeAlpha(3f, 8), 1f)
        near(loopEdgeAlpha(-4f, 8), 0f)
        assertTrue(loopEdgeAlpha(3.7f, 8) in 0.4f..0.6f)
    }
}
