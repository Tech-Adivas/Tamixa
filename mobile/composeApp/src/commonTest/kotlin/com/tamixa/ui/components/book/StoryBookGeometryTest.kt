package com.tamixa.ui.components.book

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StoryBookGeometryTest {
    private val pw = 400f
    private val ph = 520f

    private fun area(poly: List<Offset>): Float {
        var a = 0f
        for (i in poly.indices) {
            val p = poly[i]
            val q = poly[(i + 1) % poly.size]
            a += p.x * q.y - q.x * p.y
        }
        return abs(a) / 2f
    }

    @Test
    fun flatPageHasNoFold() {
        assertNull(fold(0f, 0f, pw, ph))
    }

    @Test
    fun frontAndFlapAlwaysMakeTheWholePage() {
        for (step in 1..20) {
            val g = fold(step / 20f, 0f, pw, ph)!!
            assertEquals(pw * ph, area(g.front) + area(g.flap), pw * ph * 0.001f, "f=${step / 20f}")
        }
    }

    @Test
    fun fullTurnFoldsAtTheSpine() {
        val g = fold(1f, 0f, pw, ph)!!
        assertEquals(pw, g.mid.x, 0.5f)
        assertEquals(1f, g.normal.x, 1e-3f)
        assertEquals(0f, area(g.front), 1f)
        // Back face lands unrotated on the left page.
        assertEquals(0f, g.backRotationDeg, 0.05f)
        assertEquals(0f, g.backTranslation.x, 0.5f)
        assertEquals(0f, g.backTranslation.y, 0.5f)
    }

    @Test
    fun backFaceLiesExactlyOnTheReflectedFlap() {
        for (step in 1..19) {
            for (lift in listOf(-120f, 0f, 60f)) {
                val g = fold(step / 20f, lift, pw, ph) ?: continue
                val rad = g.backRotationDeg * PI.toFloat() / 180f
                g.flap.forEach { p ->
                    // Where the back page's own point (the flap mirrored across the spine) is drawn...
                    val q = Offset(2f * pw - p.x, p.y)
                    val drawn = Offset(
                        cos(rad) * q.x - sin(rad) * q.y + g.backTranslation.x,
                        sin(rad) * q.x + cos(rad) * q.y + g.backTranslation.y,
                    )
                    // ...must equal the flap point reflected across the fold.
                    val dist = (p.x - g.mid.x) * g.normal.x + (p.y - g.mid.y) * g.normal.y
                    val expected = Offset(p.x - 2f * dist * g.normal.x, p.y - 2f * dist * g.normal.y)
                    assertTrue((drawn - expected).getDistance() < 0.5f, "f=${step / 20f} lift=$lift p=$p")
                }
            }
        }
    }

    @Test
    fun liftedSheetNeverRisesAboveThePageTop() {
        for (step in 1..40) {
            for (lift in listOf(-300f, -120f, 0f, 60f)) {
                val g = fold(step / 40f, lift, pw, ph) ?: continue
                g.flap.forEach { p ->
                    val dist = (p.x - g.mid.x) * g.normal.x + (p.y - g.mid.y) * g.normal.y
                    val mirroredY = p.y - 2f * dist * g.normal.y
                    assertTrue(mirroredY >= -0.5f, "f=${step / 40f} lift=$lift p=$p y=$mirroredY")
                }
            }
        }
    }

    @Test
    fun clipKeepsTheRightSide() {
        val square = listOf(Offset(0f, 0f), Offset(10f, 0f), Offset(10f, 10f), Offset(0f, 10f))
        val right = clipHalfPlane(square, Offset(5f, 0f), Offset(1f, 0f), keepPositive = true)
        assertEquals(50f, area(right), 1e-3f)
        assertTrue(right.all { it.x >= 5f - 1e-3f })
    }
}
