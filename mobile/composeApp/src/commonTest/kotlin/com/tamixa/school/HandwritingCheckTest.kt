package com.tamixa.school

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HandwritingCheckTest {
    private val n = 96

    /** A simple "letter": an L shape (vertical then horizontal bar), 3 cells thick. */
    private val letterL: ShapeGrid = ShapeGrid(n).also { g ->
        for (y in 20..70) for (x in 30..32) g.set(x, y)
        for (x in 30..70) for (y in 68..70) g.set(x, y)
    }

    private fun pt(x: Float, y: Float) = (x / n) to (y / n)

    private val traceOfL = listOf(listOf(pt(31f, 20f), pt(31f, 45f), pt(31f, 69f), pt(50f, 69f), pt(70f, 69f)))

    @Test
    fun tracing_on_the_letter_passes() {
        assertTrue(HandwritingCheck.score(letterL, traceOfL, CheckMode.InPlace).passed)
    }

    @Test
    fun tracing_only_part_of_the_letter_fails() {
        val half = listOf(listOf(pt(31f, 20f), pt(31f, 45f)))
        assertFalse(HandwritingCheck.score(letterL, half, CheckMode.InPlace).passed)
    }

    @Test
    fun scribble_fails_in_both_modes() {
        val scribble = listOf(listOf(pt(10f, 10f), pt(85f, 85f), pt(10f, 85f), pt(85f, 10f)))
        assertFalse(HandwritingCheck.score(letterL, scribble, CheckMode.InPlace).passed)
        assertFalse(HandwritingCheck.score(letterL, scribble, CheckMode.FitToLetter).passed)
    }

    @Test
    fun free_writing_small_and_elsewhere_still_passes() {
        // Same L, half size, in the top-right corner.
        val small = listOf(listOf(pt(60f, 5f), pt(60f, 30f), pt(80f, 30f)))
        assertTrue(HandwritingCheck.score(letterL, small, CheckMode.FitToLetter).passed)
    }

    @Test
    fun free_writing_of_a_different_shape_fails() {
        // A mirrored L (bar on the right) is not this letter.
        val mirrored = listOf(listOf(pt(70f, 20f), pt(70f, 69f), pt(30f, 69f)))
        assertFalse(HandwritingCheck.score(letterL, mirrored, CheckMode.FitToLetter).passed)
    }

    @Test
    fun a_dot_is_not_a_letter() {
        assertFalse(HandwritingCheck.score(letterL, listOf(listOf(pt(31f, 31f), pt(31f, 31f))), CheckMode.FitToLetter).passed)
    }
}
