package com.tamixa.ui.screen.home

import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure layout and timing maths for the "Zoom From Wall" Emerald home hero (gallery design 106, approved 2026-11-27).
 *
 * The hero shows a slanted wall of story covers that keeps scrolling. Eight feature posters live inside the wall. On a
 * feature's turn its poster zooms out of the wall into the big card; when the next feature comes, the card flies back
 * and lands exactly in one of its own (still moving) posters. Everything here is in dp and seconds so the composable
 * can convert once and the maths stays unit-testable.
 */
internal object ZoomWallLayout {
    const val ROWS = 6
    /** Tiles in one copy of a row; each row draws two copies side by side for a seamless loop. */
    const val ITEMS_PER_ROW = 10
    const val TILE_W = 84f
    const val TILE_H = 118f
    const val GAP = 8f
    const val ROW_PITCH = 128f
    const val SLANT_DEG = -10f
    const val FEATURE_COUNT = 8

    /** How long each feature stays in front, and the two flight lengths (seconds). */
    const val HOLD_SECONDS = 3.6f
    const val BACK_FLIGHT_SECONDS = 0.8f
    const val OUT_FLIGHT_SECONDS = 0.85f
    /** The outgoing card starts flying back a moment before the next poster leaves the wall. */
    const val OUT_DELAY_SECONDS = 0.18f

    val STRIP_W: Float get() = ITEMS_PER_ROW * (TILE_W + GAP)
    val WALL_H: Float get() = ROWS * ROW_PITCH

    /** Seconds for one full strip to pass; lower rows are a little slower. */
    fun rowPeriod(row: Int): Float = 46f + row * 7f

    fun isFeatureSlot(index: Int): Boolean = index % ITEMS_PER_ROW % 3 == 1
    /** Feature slots are numbered across the wall (3 per row), so all eight features get posters in every copy. */
    fun featureAt(row: Int, index: Int): Int = (row * 3 + (index % ITEMS_PER_ROW) / 3) % FEATURE_COUNT
    fun storyAt(row: Int, index: Int): Int = row * 5 + index % ITEMS_PER_ROW

    /** Row translation (dp) at time [t]; even rows move left, odd rows move right. Always in (-STRIP_W, 0]. */
    fun rowOffset(row: Int, t: Float): Float {
        val p = ((t / rowPeriod(row)) % 1f + 1f) % 1f
        return if (row % 2 == 0) -p * STRIP_W else -(1f - p) * STRIP_W
    }

    /** The whole wall slowly breathes in and out (about ±5 %) so it never looks static. */
    fun wallScale(t: Float): Float = 1f + 0.05f * sin(t * 0.3f)

    /** Wall width for a hero of width [heroW]: wide enough that the slant never shows an empty corner. */
    fun wallWidth(heroW: Float): Float = heroW * 1.8f

    /**
     * Centre of tile ([row], [index] in 0 until 2 * ITEMS_PER_ROW) in hero coordinates at time [t]. The wall is centred
     * on the hero and rotated by [SLANT_DEG] around the hero centre, exactly like the composable draws it.
     */
    fun tileCenter(row: Int, index: Int, t: Float, heroW: Float, heroH: Float): Pair<Float, Float> {
        val wallW = wallWidth(heroW)
        val originX = (heroW - wallW) / 2f
        val originY = (heroH - WALL_H) / 2f
        val x = originX + rowOffset(row, t) + index * (TILE_W + GAP) + TILE_W / 2f
        val y = originY + row * ROW_PITCH + TILE_H / 2f
        val s = wallScale(t)
        val px = heroW / 2f
        val py = heroH / 2f
        return rotate(px + (x - px) * s, py + (y - py) * s, px, py, SLANT_DEG)
    }

    fun rotate(x: Float, y: Float, px: Float, py: Float, deg: Float): Pair<Float, Float> {
        val r = deg * (kotlin.math.PI.toFloat() / 180f)
        val dx = x - px
        val dy = y - py
        return (px + dx * cos(r) - dy * sin(r)) to (py + dx * sin(r) + dy * cos(r))
    }

    /** Every (row, index) slot that shows [feature] (both copies of each row). */
    fun occurrences(feature: Int): List<Pair<Int, Int>> = buildList {
        for (row in 0 until ROWS) for (i in 0 until ITEMS_PER_ROW * 2) {
            if (isFeatureSlot(i) && featureAt(row, i) == feature) add(row to i)
        }
    }

    /**
     * The poster of [feature] the eye can follow best at time [t]: fully inside the hero, not hidden under the card
     * ([cardTop]..[cardBottom]), nearest to [preferY]. Falls back to any on-screen slot, then null.
     */
    fun pickVisible(
        feature: Int, t: Float, heroW: Float, heroH: Float,
        cardTop: Float, cardBottom: Float, preferY: Float,
    ): Pair<Int, Int>? {
        val margin = 12f
        val onScreen = occurrences(feature).map { it to tileCenter(it.first, it.second, t, heroW, heroH) }.filter { (_, c) ->
            c.first > TILE_W / 2 + margin && c.first < heroW - TILE_W / 2 - margin &&
                c.second > TILE_H / 2 + margin && c.second < heroH - TILE_H / 2 - margin
        }
        val clear = onScreen.filter { (_, c) -> c.second < cardTop - TILE_H / 3 || c.second > cardBottom + TILE_H / 3 }
        return (clear.ifEmpty { onScreen }).minByOrNull { (_, c) -> kotlin.math.abs(c.second - preferY) }?.first
    }

    // ---- Pan Then Push (gallery design 123, approved 2026-11-28): straight wall, camera pans to the poster then pushes in ----

    /** Camera push-in zoom and the poster's highlight scale. */
    const val PUSH_ZOOM = 1.5f
    const val HIGHLIGHT_SCALE = 1.45f

    /** Centre of tile ([row], [index]) on the straight (unrotated, unscaled) wall at wall time [wallT], in hero coordinates. */
    fun straightTileCenter(row: Int, index: Int, wallT: Float, heroW: Float, heroH: Float): Pair<Float, Float> {
        val originX = (heroW - wallWidth(heroW)) / 2f
        val originY = (heroH - WALL_H) / 2f
        return (originX + rowOffset(row, wallT) + index * (TILE_W + GAP) + TILE_W / 2f) to (originY + row * ROW_PITCH + TILE_H / 2f)
    }

    /**
     * The poster of [feature] the camera goes to: the one nearest the middle of the hero, on screen or not (the camera
     * pans across the wall to it, which is the "pan" of Pan Then Push). Only posters with wall on both sides after the
     * pan are used (each row is two strip copies wide, so one copy of every slot always qualifies), and rows inside the
     * hero are preferred over the half-hidden top and bottom rows. Null only if the wall had no poster of [feature].
     */
    fun pickForPush(feature: Int, wallT: Float, heroW: Float, heroH: Float): Pair<Int, Int>? {
        val originX = (heroW - wallWidth(heroW)) / 2f
        val reach = heroW * 0.75f
        val candidates = occurrences(feature).map { it to straightTileCenter(it.first, it.second, wallT, heroW, heroH) }
            .filter { (slot, c) ->
                val rowStart = originX + rowOffset(slot.first, wallT)
                c.first - reach >= rowStart && c.first + reach <= rowStart + 2 * STRIP_W
            }
        val inside = candidates.filter { (_, c) -> c.second > TILE_H / 2 + 40f && c.second < heroH - TILE_H / 2 }
        return inside.ifEmpty { candidates }
            .minByOrNull { (_, c) -> kotlin.math.abs(c.second - heroH * 0.5f) + kotlin.math.abs(c.first - heroW / 2f) * 0.7f }?.first
    }

    /**
     * A wall point (x, y) seen through the camera: zoom [scale] and turn [rotDeg] about [pivotX], [pivotY], then moved by
     * [camX], [camY].
     */
    fun throughCamera(
        x: Float, y: Float, pivotX: Float, pivotY: Float, camX: Float, camY: Float, scale: Float, rotDeg: Float = 0f,
    ): Pair<Float, Float> {
        val (rx, ry) = rotate(pivotX + (x - pivotX) * scale, pivotY + (y - pivotY) * scale, pivotX, pivotY, rotDeg)
        return (rx + camX) to (ry + camY)
    }

    // ---- Straighten Back Into Wall (gallery design 127, approved 2026-11-28) ----

    /** The wall leans this way; the camera turns by -WALL_SLANT while it pushes in, so the poster ends up level. */
    const val WALL_SLANT = -10f

    /** Centre of tile ([row], [index]) on the wall slanted by [slantDeg] around the hero centre, camera at rest. */
    fun slantedCenter(row: Int, index: Int, wallT: Float, heroW: Float, heroH: Float, slantDeg: Float = WALL_SLANT): Pair<Float, Float> {
        val (x, y) = straightTileCenter(row, index, wallT, heroW, heroH)
        return rotate(x, y, heroW / 2f, heroH / 2f, slantDeg)
    }

    /**
     * The poster of [feature] the camera goes to on the [slantDeg] wall: a poster fully on screen nearest the hero's middle
     * (like the gallery's pick), else, unless [onScreenOnly], the nearest one the camera can pan to with wall all around.
     */
    fun pickPoster(feature: Int, wallT: Float, heroW: Float, heroH: Float, slantDeg: Float = WALL_SLANT, onScreenOnly: Boolean = false): Pair<Int, Int>? {
        val score = { c: Pair<Float, Float> -> kotlin.math.abs(c.second - heroH * 0.5f) + kotlin.math.abs(c.first - heroW / 2f) * 0.7f }
        val all = occurrences(feature).map { it to slantedCenter(it.first, it.second, wallT, heroW, heroH, slantDeg) }
        val onScreen = all.filter { (_, c) ->
            c.first > TILE_W / 2 + 30f && c.first < heroW - TILE_W / 2 - 30f && c.second > TILE_H / 2 + 80f && c.second < heroH - TILE_H / 2 - 20f
        }
        onScreen.minByOrNull { score(it.second) }?.let { return it.first }
        if (onScreenOnly) return null
        val originX = (heroW - wallWidth(heroW)) / 2f
        val reach = heroW * 0.75f
        return all.filter { (slot, _) ->
            val x = straightTileCenter(slot.first, slot.second, wallT, heroW, heroH).first
            val rowStart = originX + rowOffset(slot.first, wallT)
            x - reach >= rowStart && x + reach <= rowStart + 2 * STRIP_W
        }.minByOrNull { score(it.second) }?.first
    }

    /**
     * How to draw a full-hero card ([fullW] x [fullH]) so that exactly the rectangle ([x], [y], [w], [h]) of it shows,
     * centred: scale it by [scale] (origin top-left), move it by [tx], [ty], and clip its local box to
     * [insetX], [insetY] on each side. At the full rectangle this is the identity.
     */
    data class Placement(val scale: Float, val tx: Float, val ty: Float, val insetX: Float, val insetY: Float)

    fun placement(x: Float, y: Float, w: Float, h: Float, fullW: Float, fullH: Float): Placement {
        val s = maxOf(w / fullW, h / fullH)
        val insetX = (fullW - w / s) / 2f
        val insetY = (fullH - h / s) / 2f
        return Placement(s, x - insetX * s, y - insetY * s, insetX, insetY)
    }

    /** Smooth in-out ease for the camera and the card (like power2.inOut in the gallery). */
    fun quadInOut(p: Float): Float = when {
        p <= 0f -> 0f
        p >= 1f -> 1f
        p < 0.5f -> 2f * p * p
        else -> 1f - (-2f * p + 2f).let { it * it } / 2f
    }

    /** Smooth ease used for both flights (expo in-out, as in the gallery). */
    fun expoInOut(p: Float): Float = when {
        p <= 0f -> 0f
        p >= 1f -> 1f
        p < 0.5f -> kotlin.math.exp(kotlin.math.ln(2f) * (20f * p - 10f)) / 2f
        else -> (2f - kotlin.math.exp(kotlin.math.ln(2f) * (-20f * p + 10f))) / 2f
    }
}
