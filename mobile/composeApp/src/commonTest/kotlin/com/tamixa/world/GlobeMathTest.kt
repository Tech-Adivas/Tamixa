package com.tamixa.world

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GlobeMathTest {
    private fun near(a: Float, b: Float, eps: Float = 0.05f) = assertTrue(abs(a - b) < eps, "expected $b, got $a")

    @Test
    fun centreOfViewIsTheMiddleOfTheDiscAndFacesUs() {
        val p = projectGlobe(80f, 18f, 80f, 18f)
        near(p.x, 0f); near(p.y, 0f); near(p.z, 1f)
    }

    @Test
    fun pointBehindTheGlobeIsHidden() {
        assertTrue(projectGlobe(-100f, -18f, 80f, 18f).z < 0f)
    }

    @Test
    fun unprojectUndoesProject() {
        for ((lon, lat) in listOf(78f to 11f, 100f to 40f, 60f to -10f, 120f to 30f)) {
            val p = projectGlobe(lon, lat, 80f, 18f)
            val back = assertNotNull(unprojectGlobe(p.x, p.y, 80f, 18f))
            near(back.first, lon, 0.1f); near(back.second, lat, 0.1f)
        }
    }

    @Test
    fun tapOutsideTheGlobeIsNothing() {
        assertNull(unprojectGlobe(0.9f, 0.9f, 0f, 0f))
    }

    @Test
    fun longitudeWrapsAndTurnsTheShortWay() {
        near(wrapLon(190f), -170f); near(wrapLon(-190f), 170f)
        near(lonDelta(170f, -170f), 20f); near(lonDelta(-170f, 170f), -20f)
    }

    @Test
    fun pointInRing() {
        val square = floatArrayOf(0f, 0f, 10f, 0f, 10f, 10f, 0f, 10f)
        assertTrue(ringContains(square, 5f, 5f))
        assertFalse(ringContains(square, 15f, 5f))
    }

    @Test
    fun tappingIndiaPicksAsia() {
        val india = ContinentShape(Continent.Asia, listOf(floatArrayOf(68f, 8f, 90f, 8f, 90f, 30f, 68f, 30f)))
        val africa = ContinentShape(Continent.Africa, listOf(floatArrayOf(-15f, -30f, 45f, -30f, 45f, 30f, -15f, 30f)))
        assertEquals(Continent.Asia, continentAt(listOf(africa, india), 78f, 11f))
        assertEquals(Continent.Africa, continentAt(listOf(africa, india), 20f, 0f))
        assertNull(continentAt(listOf(africa, india), 70f, -20f))
    }

    @Test
    fun tapJustOffTheCoastStillPicksTheLand() {
        val india = ContinentShape(Continent.Asia, listOf(floatArrayOf(68f, 8f, 90f, 8f, 90f, 30f, 68f, 30f)))
        // Globe centred on the sea just south of the square; a tap at the centre is sea, but land is close by.
        assertNull(continentAt(listOf(india), 79f, 5f))
        assertEquals(Continent.Asia, continentNearTap(listOf(india), 0f, 0f, 79f, 5f))
        // Far out in the ocean nothing is picked.
        assertNull(continentNearTap(listOf(india), 0f, 0f, 79f, -40f))
    }
}

class WorldQuizProgressTest {
    @Test
    fun keepsTheFurthestCardReadAndRoundTrips() {
        val p = WorldQuizProgress().withRead(Continent.Asia, 12).withRead(Continent.Asia, 9).withRead(Continent.Africa, 3)
        assertEquals(12, p.readFor(Continent.Asia))
        assertEquals(0, p.readFor(Continent.Europe))
        assertEquals(p, WorldQuizProgress.decode(p.encode()))
    }

    @Test
    fun badStoredValueGivesEmptyProgress() {
        assertEquals(WorldQuizProgress(), WorldQuizProgress.decode("garbage"))
        assertEquals(emptyMap(), WorldQuizProgress.decode("v1|mars:5,asia:x").read)
    }
}
