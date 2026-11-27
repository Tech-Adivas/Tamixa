package com.tamixa.ui.components

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/*
 * Shared maths for the endless (looping) Home story rows: a row of m items is a ring, and a continuous position `pos`
 * (in items, any real number) says which item is centred. Each item sits at its shortest signed distance from `pos`
 * around the ring, so there is never an empty end.
 */

/** Smallest number of items a looping row draws, so both sides of the centre are filled even with a few stories. */
internal const val LoopMinItems = 7

/** How many times to repeat [n] stories so the ring has at least [LoopMinItems] items. */
internal fun loopCopies(n: Int): Int = if (n <= 0) 0 else ceil(LoopMinItems / n.toDouble()).toInt().coerceAtLeast(1)

/** Signed distance (in items) from [pos] to item [index] around a ring of [m] items, in -m/2 until m/2. */
internal fun loopOffset(index: Int, pos: Float, m: Int): Float {
    if (m <= 0) return 0f
    var d = (index - pos) % m
    if (d < -m / 2f) d += m
    if (d >= m / 2f) d -= m
    return d
}

/** Ring index (0 until m) of the item nearest to [pos]. */
internal fun loopIndex(pos: Float, m: Int): Int {
    if (m <= 0) return 0
    val r = floor(pos + 0.5f).toInt() % m
    return if (r < 0) r + m else r
}

/**
 * 1 for items comfortably inside the ring, fading to 0 within [fadeItems] of the far edge, so an item is invisible at
 * the moment it wraps from one side to the other.
 */
internal fun loopEdgeAlpha(offset: Float, m: Int, fadeItems: Float = 0.6f): Float =
    ((m / 2f - abs(offset)) / fadeItems).coerceIn(0f, 1f)
