package com.tamixa.game.memory

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PageTurnSoundTest {
    private val pcm = MemoryTones.pcm16(MemoryTone.PageTurn)

    @Test
    fun lastsAboutHalfASecond() {
        assertEquals(MemoryTones.SAMPLE_RATE * 440 / 1000, pcm.size)
    }

    @Test
    fun isAudibleButSoft() {
        val peak = pcm.maxOf { abs(it.toInt()) }
        val rms = sqrt(pcm.sumOf { it.toDouble() * it } / pcm.size)
        assertTrue(rms > 150, "too quiet: rms $rms")
        // A quiet background effect: well under 20 % of full scale.
        assertTrue(peak < 32767 * 0.2, "too loud: peak $peak")
    }

    @Test
    fun startsAndEndsSilently() {
        assertTrue(abs(pcm.first().toInt()) < 200)
        assertTrue(abs(pcm.last().toInt()) < 200)
    }

    @Test
    fun soundsTheSameEveryTime() {
        assertContentEquals(pcm, MemoryTones.pcm16(MemoryTone.PageTurn))
    }
}
