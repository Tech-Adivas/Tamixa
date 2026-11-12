package com.tamixa.game.memory

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** The gentle sounds of Memory Match. There is no "wrong" sound: a mismatch is silent. */
enum class MemoryTone {
    Tap, Flip, Match, Complete,
    /** Abacus Speed Maths: a soft wooden click for a bead, a gentle low "try again" and a timer tick. */
    Bead, TryAgain, TimerTick,
}

/**
 * Soft tones synthesised in code (no audio assets), like [com.tamixa.game.tangram.TangramChime]:
 * quick attack, smooth decay and a low peak level so they never startle.
 */
object MemoryTones {
    const val SAMPLE_RATE = 44_100

    private data class Note(val freq: Double, val start: Double, val decay: Double)
    private data class Spec(val durationMs: Int, val peak: Double, val notes: List<Note>)

    private fun spec(tone: MemoryTone): Spec = when (tone) {
        // Tiny wooden "tick" for buttons.
        MemoryTone.Tap -> Spec(90, 0.18, listOf(Note(880.0, 0.0, 0.025)))
        // Soft "whoop" for turning a card.
        MemoryTone.Flip -> Spec(140, 0.20, listOf(Note(660.0, 0.0, 0.04), Note(990.0, 0.03, 0.04)))
        // Bright rising fifth (C6 → G6) for a pair.
        MemoryTone.Match -> Spec(450, 0.30, listOf(Note(1046.5, 0.0, 0.12), Note(1568.0, 0.08, 0.14)))
        MemoryTone.Bead -> Spec(70, 0.16, listOf(Note(520.0, 0.0, 0.012), Note(1560.0, 0.0, 0.006)))
        // Two soft falling notes: never a harsh buzzer.
        MemoryTone.TryAgain -> Spec(380, 0.20, listOf(Note(440.0, 0.0, 0.10), Note(349.23, 0.12, 0.14)))
        MemoryTone.TimerTick -> Spec(80, 0.14, listOf(Note(1318.5, 0.0, 0.015)))
        // Little arpeggio (C5 E5 G5 C6) for finishing a level.
        MemoryTone.Complete -> Spec(
            1_100, 0.30,
            listOf(Note(523.25, 0.0, 0.18), Note(659.25, 0.13, 0.18), Note(783.99, 0.26, 0.2), Note(1046.5, 0.39, 0.32)),
        )
    }

    /** Mono 16-bit PCM samples. */
    fun pcm16(tone: MemoryTone, sampleRate: Int = SAMPLE_RATE): ShortArray {
        val s = spec(tone)
        val n = sampleRate * s.durationMs / 1000
        val out = ShortArray(n)
        val fadeSamples = sampleRate * 0.015
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            var v = 0.0
            for (note in s.notes) {
                val nt = t - note.start
                if (nt < 0) continue
                val attack = (nt / 0.005).coerceAtMost(1.0)
                val env = attack * exp(-nt / note.decay)
                v += env * (sin(2 * PI * note.freq * nt) + 0.2 * sin(2 * PI * note.freq * 2 * nt))
            }
            val tail = ((n - i) / fadeSamples).coerceAtMost(1.0)
            out[i] = (v / (1.2 * s.notes.size.coerceAtLeast(1)) * tail * s.peak * Short.MAX_VALUE)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** The tone as a complete WAV file (for players that need a data blob, e.g. iOS). */
    fun wav(tone: MemoryTone, sampleRate: Int = SAMPLE_RATE): ByteArray {
        val pcm = pcm16(tone, sampleRate)
        val dataSize = pcm.size * 2
        val b = ByteArray(44 + dataSize)
        fun putStr(at: Int, s: String) = s.forEachIndexed { k, c -> b[at + k] = c.code.toByte() }
        fun putInt(at: Int, v: Int) { for (k in 0 until 4) b[at + k] = (v shr (8 * k)).toByte() }
        fun putShort(at: Int, v: Int) { b[at] = v.toByte(); b[at + 1] = (v shr 8).toByte() }
        putStr(0, "RIFF"); putInt(4, 36 + dataSize); putStr(8, "WAVE")
        putStr(12, "fmt "); putInt(16, 16); putShort(20, 1); putShort(22, 1)
        putInt(24, sampleRate); putInt(28, sampleRate * 2); putShort(32, 2); putShort(34, 16)
        putStr(36, "data"); putInt(40, dataSize)
        pcm.forEachIndexed { k, v -> putShort(44 + 2 * k, v.toInt()) }
        return b
    }
}

/** Plays a [MemoryTone] on the device (Android: AudioTrack, iOS: AVAudioPlayer). Never throws; never required to play. */
expect object MemorySound {
    fun play(tone: MemoryTone)
}
