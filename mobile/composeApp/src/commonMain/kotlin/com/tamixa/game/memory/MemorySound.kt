package com.tamixa.game.memory

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** The gentle sounds of Memory Match. There is no "wrong" sound: a mismatch is silent. */
enum class MemoryTone {
    Tap, Flip, Match, Complete,
    /** Abacus Speed Maths: a soft wooden click for a bead, a gentle low "try again" and a timer tick. */
    Bead, TryAgain, TimerTick,
    /** Home storybook: a soft paper swish with a light landing tap when a child turns a page. */
    PageTurn,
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
        // Not a note: shaped noise, see [paperSwish].
        MemoryTone.PageTurn -> Spec(440, 0.08, emptyList())
        // Little arpeggio (C5 E5 G5 C6) for finishing a level.
        MemoryTone.Complete -> Spec(
            1_100, 0.30,
            listOf(Note(523.25, 0.0, 0.18), Note(659.25, 0.13, 0.18), Note(783.99, 0.26, 0.2), Note(1046.5, 0.39, 0.32)),
        )
    }

    /** Mono 16-bit PCM samples. */
    fun pcm16(tone: MemoryTone, sampleRate: Int = SAMPLE_RATE): ShortArray {
        val s = spec(tone)
        if (tone == MemoryTone.PageTurn) return paperSwish(s.durationMs, s.peak, sampleRate)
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

    /**
     * A page turning: band-limited noise that swells and fades (the sheet moving through the air), its brightness
     * falling as the page comes down, a light rustle flutter, and a soft low tap as it lands. Deterministic noise,
     * so it sounds the same every time.
     */
    private fun paperSwish(durationMs: Int, peak: Double, sampleRate: Int): ShortArray {
        val n = sampleRate * durationMs / 1000
        val out = ShortArray(n)
        var seed = 0x2545F491L
        var low = 0.0
        var lowSlow = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val p = t * 1000.0 / durationMs // 0..1
            seed = (seed * 6364136223846793005L + 1442695040888963407L)
            val white = ((seed ushr 33).toDouble() / (1L shl 31).toDouble()) * 2.0 - 1.0
            // Band-pass: a sweeping low-pass minus a slow one (removes rumble).
            val bright = 0.45 - 0.3 * p
            low += bright * (white - low)
            lowSlow += 0.02 * (low - lowSlow)
            val band = low - lowSlow
            // Swell (0–45 %), then fade; a light flutter for the paper texture.
            val env = if (p < 0.45) sin(p / 0.45 * PI / 2) else exp(-(p - 0.45) * 7.0)
            val flutter = 0.78 + 0.22 * sin(2 * PI * 31.0 * t)
            var v = band * 2.4 * env * flutter
            // Landing tap near the end.
            val tapT = t - durationMs * 0.62 / 1000.0
            if (tapT >= 0) v += 0.2 * exp(-tapT / 0.025) * sin(2 * PI * 150.0 * tapT)
            val tail = ((n - i) / (sampleRate * 0.015)).coerceAtMost(1.0)
            out[i] = (v * tail * peak * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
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
