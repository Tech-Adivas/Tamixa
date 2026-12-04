package com.tamixa.world

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Orthographic globe maths (pure, no Compose): the globe is seen from far away, centred on ([lon0], [lat0]).
 * Screen coordinates are unit-disc coordinates: x to the right, y UP, both in -1..1 inside the globe.
 */

private const val DEG = (PI / 180.0).toFloat()

/** A point of the globe on screen. [z] > 0 = on the visible side. */
data class GlobePoint(val x: Float, val y: Float, val z: Float)

/** Projects ([lon], [lat]) (degrees) for a globe centred on ([lon0], [lat0]). */
fun projectGlobe(lon: Float, lat: Float, lon0: Float, lat0: Float): GlobePoint {
    val la = lat * DEG
    val dl = (lon - lon0) * DEG
    val la0 = lat0 * DEG
    val cl = cos(la)
    return GlobePoint(
        x = cl * sin(dl),
        y = cos(la0) * sin(la) - sin(la0) * cl * cos(dl),
        z = sin(la0) * sin(la) + cos(la0) * cl * cos(dl),
    )
}

/** The (lon, lat) under unit-disc point ([x], [y]), or null outside the globe. Longitude is in -180..180. */
fun unprojectGlobe(x: Float, y: Float, lon0: Float, lat0: Float): Pair<Float, Float>? {
    val rho = sqrt(x * x + y * y)
    if (rho > 1f) return null
    if (rho < 1e-6f) return wrapLon(lon0) to lat0
    val c = asin(rho)
    val la0 = lat0 * DEG
    val lat = asin((cos(c) * sin(la0) + y * sin(c) * cos(la0) / rho).coerceIn(-1f, 1f))
    val lon = lon0 * DEG + atan2(x * sin(c), rho * cos(c) * cos(la0) - y * sin(c) * sin(la0))
    return wrapLon(lon / DEG) to lat / DEG
}

/** Longitude folded into -180..180. */
fun wrapLon(lon: Float): Float {
    var l = (lon + 180f) % 360f
    if (l < 0f) l += 360f
    return l - 180f
}

/** Shortest signed turn (degrees, -180..180) from longitude [from] to [to]. */
fun lonDelta(from: Float, to: Float): Float = wrapLon(to - from)

/** Even-odd point-in-polygon for a ring of (lon, lat) pairs. */
fun ringContains(ring: FloatArray, lon: Float, lat: Float): Boolean {
    var inside = false
    val n = ring.size / 2
    var j = n - 1
    for (i in 0 until n) {
        val xi = ring[2 * i]; val yi = ring[2 * i + 1]
        val xj = ring[2 * j]; val yj = ring[2 * j + 1]
        if ((yi > lat) != (yj > lat) && lon < (xj - xi) * (lat - yi) / (yj - yi) + xi) inside = !inside
        j = i
    }
    return inside
}

/** The continent whose land is at ([lon], [lat]), or null for sea. */
fun continentAt(shapes: List<ContinentShape>, lon: Float, lat: Float): Continent? =
    shapes.firstOrNull { s -> s.rings.any { ringContains(it, lon, lat) } }?.continent

/**
 * The continent under a tap at unit-disc point ([x], [y]), forgiving for small fingers: if the exact spot is sea,
 * tries points around it (up to [reach] of the globe's radius) and takes the nearest land. Null when there is none.
 */
fun continentNearTap(shapes: List<ContinentShape>, x: Float, y: Float, lon0: Float, lat0: Float, reach: Float = 0.1f): Continent? {
    fun at(px: Float, py: Float) = unprojectGlobe(px, py, lon0, lat0)?.let { (lo, la) -> continentAt(shapes, lo, la) }
    at(x, y)?.let { return it }
    for (step in 1..3) {
        val d = reach * step / 3f
        for (k in 0 until 8) {
            val a = k * (PI.toFloat() / 4f)
            at(x + d * cos(a), y + d * sin(a))?.let { return it }
        }
    }
    return null
}
