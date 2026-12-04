package com.tamixa.game.memory

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log

/** One static AudioTrack per tone, built on first use and replayed from the start. Follows the media volume. */
actual object MemorySound {
    private val tracks = mutableMapOf<MemoryTone, AudioTrack>()

    actual fun play(tone: MemoryTone) {
        try {
            val t = synchronized(tracks) { tracks.getOrPut(tone) { build(tone) } }
            if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop()
            t.reloadStaticData()
            t.play()
        } catch (e: Exception) {
            Log.w("MemorySound", "tone $tone failed: ${e::class.simpleName}")
            synchronized(tracks) { tracks.remove(tone)?.let { runCatching { it.release() } } }
        }
    }

    private fun build(tone: MemoryTone): AudioTrack {
        val pcm = MemoryTones.pcm16(tone)
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(MemoryTones.SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .build()
        t.write(pcm, 0, pcm.size)
        return t
    }
}
