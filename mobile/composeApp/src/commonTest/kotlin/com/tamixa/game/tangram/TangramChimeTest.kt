package com.tamixa.game.tangram

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TangramChimeTest {
    @Test
    fun chimeIsShortAndGentle() {
        val pcm = TangramChime.pcm16()
        assertEquals(TangramChime.SAMPLE_RATE * TangramChime.DURATION_MS / 1000, pcm.size)
        val peak = pcm.maxOf { abs(it.toInt()) }
        assertTrue(peak > 1000, "chime must be audible")
        assertTrue(peak <= (TangramChime.PEAK * Short.MAX_VALUE).toInt() + 1, "chime must stay quiet")
        assertTrue(abs(pcm.last().toInt()) < 50, "no click at the end")
    }

    @Test
    fun wavHeaderIsValid() {
        val wav = TangramChime.wav()
        assertEquals("RIFF", wav.copyOfRange(0, 4).decodeToString())
        assertEquals("WAVE", wav.copyOfRange(8, 12).decodeToString())
        assertEquals(44 + TangramChime.pcm16().size * 2, wav.size)
    }
}
