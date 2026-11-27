package com.tamixa.infrastructure.narration

import de.sciss.jump3r.lowlevel.LameEncoder
import java.io.ByteArrayOutputStream
import javax.sound.sampled.AudioFormat

/**
 * Encodes raw 16-bit little-endian mono PCM (what Gemini TTS returns) to MP3 in-process, so narration needs no ffmpeg
 * on the host or in the image. Output is CBR so [Mp3Joiner] can join story parts frame by frame.
 */
object PcmMp3Encoder {

    fun encode(pcm: ByteArray, sampleRate: Int, bitRateKbps: Int = DEFAULT_BITRATE_KBPS): ByteArray {
        require(sampleRate > 0) { "sampleRate must be positive" }
        if (pcm.isEmpty()) return ByteArray(0)
        val format = AudioFormat(sampleRate.toFloat(), 16, 1, true, false)
        val encoder = LameEncoder(format, bitRateKbps, LameEncoder.CHANNEL_MODE_MONO, LameEncoder.QUALITY_HIGH, false)
        try {
            val out = ByteArrayOutputStream(pcm.size / 4)
            val chunk = encoder.pcmBufferSize
            val buffer = ByteArray(encoder.mP3BufferSize)
            var pos = 0
            while (pos < pcm.size) {
                val length = minOf(chunk, pcm.size - pos)
                val written = encoder.encodeBuffer(pcm, pos, length, buffer)
                if (written > 0) out.write(buffer, 0, written)
                pos += length
            }
            val tail = encoder.encodeFinish(buffer)
            if (tail > 0) out.write(buffer, 0, tail)
            return out.toByteArray()
        } finally {
            encoder.close()
        }
    }

    const val DEFAULT_BITRATE_KBPS = 128
}
