package com.tamixa.ui.screen.home

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ZoomWallLayoutTest {
    private val heroW = 360f
    private val heroH = 600f

    @Test
    fun every_feature_has_posters_in_the_wall() {
        for (f in 0 until ZoomWallLayout.FEATURE_COUNT) {
            assertTrue(ZoomWallLayout.occurrences(f).size >= 2, "feature $f needs at least two posters")
        }
    }

    @Test
    fun row_offset_stays_within_one_strip_and_rows_move_opposite_ways() {
        for (t in listOf(0f, 1.3f, 47f, 500f)) for (row in 0 until ZoomWallLayout.ROWS) {
            val o = ZoomWallLayout.rowOffset(row, t)
            assertTrue(o <= 0f && o > -ZoomWallLayout.STRIP_W - 0.001f, "row $row at $t: $o")
        }
        val even = ZoomWallLayout.rowOffset(0, 1f) - ZoomWallLayout.rowOffset(0, 0f)
        val odd = ZoomWallLayout.rowOffset(1, 1f) - ZoomWallLayout.rowOffset(1, 0f)
        assertTrue(even < 0f && odd > 0f)
    }

    @Test
    fun rotation_about_the_pivot_keeps_the_distance() {
        val (x, y) = ZoomWallLayout.rotate(100f, 50f, 180f, 300f, ZoomWallLayout.SLANT_DEG)
        val before = kotlin.math.hypot(100f - 180f, 50f - 300f)
        val after = kotlin.math.hypot(x - 180f, y - 300f)
        assertTrue(abs(before - after) < 0.01f)
    }

    @Test
    fun picked_poster_is_on_screen_whenever_one_exists() {
        for (f in 0 until ZoomWallLayout.FEATURE_COUNT) for (t in listOf(0f, 5f, 20f, 61f)) {
            val pick = ZoomWallLayout.pickVisible(f, t, heroW, heroH, cardTop = 92f, cardBottom = 422f, preferY = 480f) ?: continue
            val (x, y) = ZoomWallLayout.tileCenter(pick.first, pick.second, t, heroW, heroH)
            assertTrue(x in 0f..heroW && y in 0f..heroH, "feature $f at $t picked off-screen ($x, $y)")
        }
        assertNotNull((0 until ZoomWallLayout.FEATURE_COUNT).firstNotNullOfOrNull { ZoomWallLayout.pickVisible(it, 0f, heroW, heroH, 92f, 422f, 480f) })
    }

    @Test
    fun every_feature_change_gets_a_poster_to_pan_and_push_to() {
        // Before 2026-11-28 the camera only went to posters already on screen, so most changes fell back to a plain fade.
        val originX = (heroW - ZoomWallLayout.wallWidth(heroW)) / 2f
        for (f in 0 until ZoomWallLayout.FEATURE_COUNT) for (i in 0 until 200) {
            val t = i * 0.73f
            val pick = assertNotNull(ZoomWallLayout.pickForPush(f, t, heroW, heroH), "feature $f at $t has no poster")
            assertEquals(f, ZoomWallLayout.featureAt(pick.first, pick.second))
            val (x, y) = ZoomWallLayout.straightTileCenter(pick.first, pick.second, t, heroW, heroH)
            // Close enough to pan to, inside the hero's height, and with wall on both sides once the camera is there.
            assertTrue(kotlin.math.abs(x - heroW / 2f) <= ZoomWallLayout.STRIP_W, "feature $f at $t: x=$x")
            assertTrue(y in 0f..heroH, "feature $f at $t: y=$y")
            val rowStart = originX + ZoomWallLayout.rowOffset(pick.first, t)
            assertTrue(x - heroW * 0.75f >= rowStart && x + heroW * 0.75f <= rowStart + 2 * ZoomWallLayout.STRIP_W, "feature $f at $t: wall gap")
        }
    }

    @Test
    fun straighten_camera_brings_every_feature_poster_level_to_the_middle() {
        // Design 127: the camera glides onto the chosen poster of the slanted wall and turns by -WALL_SLANT.
        for (f in 0 until ZoomWallLayout.FEATURE_COUNT) for (i in 0 until 60) {
            val t = i * 1.37f
            val slot = assertNotNull(ZoomWallLayout.pickPoster(f, t, heroW, heroH), "feature $f at $t has no poster")
            assertEquals(f, ZoomWallLayout.featureAt(slot.first, slot.second))
            val (qx, qy) = ZoomWallLayout.slantedCenter(slot.first, slot.second, t, heroW, heroH)
            val (x, y) = ZoomWallLayout.throughCamera(
                qx, qy, pivotX = qx, pivotY = qy, camX = heroW / 2f - qx, camY = heroH / 2f - qy,
                scale = ZoomWallLayout.PUSH_ZOOM, rotDeg = -ZoomWallLayout.WALL_SLANT,
            )
            assertTrue(kotlin.math.abs(x - heroW / 2f) < 0.01f && kotlin.math.abs(y - heroH / 2f) < 0.01f, "feature $f at $t lands at ($x, $y)")
        }
        // A poster shown on screen is preferred; an on-screen-only pick never returns one off screen.
        for (f in 0 until ZoomWallLayout.FEATURE_COUNT) {
            val s = ZoomWallLayout.pickPoster(f, 3f, heroW, heroH, onScreenOnly = true) ?: continue
            val (x, y) = ZoomWallLayout.slantedCenter(s.first, s.second, 3f, heroW, heroH)
            assertTrue(x in 0f..heroW && y in 0f..heroH, "feature $f off screen ($x, $y)")
        }
    }

    @Test
    fun camera_keeps_the_pivot_in_place() {
        val (x, y) = ZoomWallLayout.throughCamera(120f, 300f, pivotX = 120f, pivotY = 300f, camX = 0f, camY = 0f, scale = 1.5f)
        assertEquals(120f, x)
        assertEquals(300f, y)
    }

    @Test
    fun placement_shows_exactly_the_target_rectangle() {
        val p = ZoomWallLayout.placement(100f, 200f, 84f, 118f, heroW, heroH)
        // the visible local box (inset on each side) lands on the target rectangle
        assertTrue(abs(p.tx + p.insetX * p.scale - 100f) < 0.01f)
        assertTrue(abs(p.ty + p.insetY * p.scale - 200f) < 0.01f)
        assertTrue(abs((heroW - 2 * p.insetX) * p.scale - 84f) < 0.01f || abs((heroH - 2 * p.insetY) * p.scale - 118f) < 0.01f)
        val full = ZoomWallLayout.placement(0f, 0f, heroW, heroH, heroW, heroH)
        assertEquals(1f, full.scale)
        assertEquals(0f, full.tx)
        assertEquals(0f, full.insetX)
    }

    @Test
    fun ease_starts_at_zero_and_ends_at_one() {
        assertEquals(0f, ZoomWallLayout.quadInOut(0f))
        assertEquals(1f, ZoomWallLayout.quadInOut(1f))
        assertEquals(0f, ZoomWallLayout.expoInOut(0f))
        assertEquals(1f, ZoomWallLayout.expoInOut(1f))
        assertTrue(abs(ZoomWallLayout.expoInOut(0.5f) - 0.5f) < 0.01f)
    }
}
