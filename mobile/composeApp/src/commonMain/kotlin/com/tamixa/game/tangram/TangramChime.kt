package com.tamixa.game.tangram

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * A short, gentle two-note "bling" played when a piece lands on its correct spot.
 * Synthesised in code (no audio asset): soft attack, quick decay, quiet overall level for small ears.
 */
object TangramChime {
    const val SAMPLE_RATE = 44_100
    const val DURATION_MS = 420
    /** Peak level (0..1 of full scale) — kept low so it never startles. */
    const val PEAK = 0.32

    /** Mono 16-bit PCM samples. */
    fun pcm16(sampleRate: Int = SAMPLE_RATE): ShortArray {
        val n = sampleRate * DURATION_MS / 1000
        val out = ShortArray(n)
        // E6 then B6 — a bright, friendly rising fifth.
        val notes = listOf(Note(1318.5, 0.0), Note(1975.5, 0.075))
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            var v = 0.0
            for (note in notes) {
                val nt = t - note.start
                if (nt < 0) continue
                val attack = (nt / 0.006).coerceAtMost(1.0)
                val env = attack * exp(-nt / 0.11)
                v += env * (sin(2 * PI * note.freq * nt) + 0.25 * sin(2 * PI * note.freq * 2 * nt))
            }
            // Fade the very end to avoid a click.
            val tail = ((n - i).toDouble() / (sampleRate * 0.02)).coerceAtMost(1.0)
            out[i] = (v / 2.5 * tail * PEAK * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** The chime as a complete WAV file (for players that need a file / data blob, e.g. iOS). */
    fun wav(sampleRate: Int = SAMPLE_RATE): ByteArray {
        val pcm = pcm16(sampleRate)
        val dataSize = pcm.size * 2
        val b = ByteArray(44 + dataSize)
        fun putStr(at: Int, s: String) = s.forEachIndexed { k, c -> b[at + k] = c.code.toByte() }
        fun putInt(at: Int, v: Int) { for (k in 0 until 4) b[at + k] = (v shr (8 * k)).toByte() }
        fun putShort(at: Int, v: Int) { b[at] = v.toByte(); b[at + 1] = (v shr 8).toByte() }
        putStr(0, "RIFF"); putInt(4, 36 + dataSize); putStr(8, "WAVE")
        putStr(12, "fmt "); putInt(16, 16); putShort(20, 1); putShort(22, 1)
        putInt(24, sampleRate); putInt(28, sampleRate * 2); putShort(32, 2); putShort(34, 16)
        putStr(36, "data"); putInt(40, dataSize)
        pcm.forEachIndexed { k, s -> putShort(44 + 2 * k, s.toInt()) }
        return b
    }

    private data class Note(val freq: Double, val start: Double)
}

/** Plays [TangramChime] on the device (Android: AudioTrack, iOS: AVAudioPlayer). Never throws. */
expect object TangramSound {
    fun playCorrectPlacement()
}
