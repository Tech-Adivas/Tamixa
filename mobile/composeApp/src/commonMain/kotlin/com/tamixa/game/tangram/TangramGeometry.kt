package com.tamixa.game.tangram

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Point / vector in puzzle units (small-triangle leg = 1, y up). */
data class Vec2(val x: Double, val y: Double) {
    operator fun plus(o: Vec2) = Vec2(x + o.x, y + o.y)
    operator fun minus(o: Vec2) = Vec2(x - o.x, y - o.y)
    operator fun times(s: Double) = Vec2(x * s, y * s)
    fun length(): Double = sqrt(x * x + y * y)

    /** Rotated counter-clockwise by [steps] × 45° around the origin. */
    fun rotated(steps: Int): Vec2 {
        val a = floorMod8(steps) * PI / 4.0
        val c = cos(a)
        val s = sin(a)
        return Vec2(x * c - y * s, x * s + y * c)
    }

    companion object {
        val Zero = Vec2(0.0, 0.0)
    }
}

internal fun floorMod8(v: Int): Int = ((v % 8) + 8) % 8

/**
 * Exact-enough polygon maths for the puzzle. All tangram pieces are convex, so overlap and coverage are
 * measured with convex–convex clipping (Sutherland–Hodgman) and real areas — never bounding boxes.
 */
object TangramGeometry {
    /** Areas below this are treated as "touching only" (shared edge / corner), not overlapping. */
    const val AREA_EPSILON = 1e-4
    private const val EDGE_EPSILON = 1e-9

    fun signedArea(poly: List<Vec2>): Double {
        var s = 0.0
        for (i in poly.indices) {
            val a = poly[i]
            val b = poly[(i + 1) % poly.size]
            s += a.x * b.y - b.x * a.y
        }
        return s / 2.0
    }

    fun area(poly: List<Vec2>): Double = abs(signedArea(poly))

    fun centroid(poly: List<Vec2>): Vec2 {
        val a = signedArea(poly)
        if (abs(a) < EDGE_EPSILON) {
            return Vec2(poly.sumOf { it.x } / poly.size, poly.sumOf { it.y } / poly.size)
        }
        var cx = 0.0
        var cy = 0.0
        for (i in poly.indices) {
            val p = poly[i]
            val q = poly[(i + 1) % poly.size]
            val f = p.x * q.y - q.x * p.y
            cx += (p.x + q.x) * f
            cy += (p.y + q.y) * f
        }
        return Vec2(cx / (6.0 * a), cy / (6.0 * a))
    }

    fun counterClockwise(poly: List<Vec2>): List<Vec2> = if (signedArea(poly) < 0) poly.reversed() else poly

    /** Intersection polygon of two convex polygons (either winding). Empty when they do not overlap. */
    fun clipConvex(subject: List<Vec2>, clipper: List<Vec2>): List<Vec2> {
        var output = counterClockwise(subject)
        val clip = counterClockwise(clipper)
        for (i in clip.indices) {
            if (output.isEmpty()) return output
            val a = clip[i]
            val b = clip[(i + 1) % clip.size]
            val input = output
            output = ArrayList(input.size + 2)
            for (j in input.indices) {
                val cur = input[j]
                val prev = input[(j + input.size - 1) % input.size]
                val curIn = side(a, b, cur) >= -EDGE_EPSILON
                val prevIn = side(a, b, prev) >= -EDGE_EPSILON
                if (curIn) {
                    if (!prevIn) output.add(lineIntersection(prev, cur, a, b))
                    output.add(cur)
                } else if (prevIn) {
                    output.add(lineIntersection(prev, cur, a, b))
                }
            }
        }
        return output
    }

    fun convexIntersectionArea(a: List<Vec2>, b: List<Vec2>): Double {
        val clipped = clipConvex(a, b)
        return if (clipped.size < 3) 0.0 else area(clipped)
    }

    /** True when the two convex polygons share interior (touching edges or corners does not count). */
    fun overlaps(a: List<Vec2>, b: List<Vec2>): Boolean = convexIntersectionArea(a, b) > AREA_EPSILON

    fun pointInPolygon(p: Vec2, poly: List<Vec2>): Boolean {
        var inside = false
        var j = poly.size - 1
        for (i in poly.indices) {
            val pi = poly[i]
            val pj = poly[j]
            if ((pi.y > p.y) != (pj.y > p.y)) {
                val xCross = pj.x + (p.y - pj.y) * (pi.x - pj.x) / (pi.y - pj.y)
                if (p.x < xCross) inside = !inside
            }
            j = i
        }
        return inside
    }

    /** Same vertices (any order) within [tolerance]. */
    fun sameVertexSet(a: List<Vec2>, b: List<Vec2>, tolerance: Double = 1e-6): Boolean {
        if (a.size != b.size) return false
        return a.all { p -> b.any { (it - p).length() <= tolerance } } &&
            b.all { p -> a.any { (it - p).length() <= tolerance } }
    }

    private fun side(a: Vec2, b: Vec2, p: Vec2): Double = (b.x - a.x) * (p.y - a.y) - (b.y - a.y) * (p.x - a.x)

    private fun lineIntersection(p1: Vec2, p2: Vec2, a: Vec2, b: Vec2): Vec2 {
        val d1 = side(a, b, p1)
        val d2 = side(a, b, p2)
        val t = d1 / (d1 - d2)
        return Vec2(p1.x + (p2.x - p1.x) * t, p1.y + (p2.y - p1.y) * t)
    }
}
