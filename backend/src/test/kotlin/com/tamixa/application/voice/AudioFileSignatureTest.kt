package com.tamixa.application.voice

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Audio is recognized from its first bytes, whatever the file is called. */
class AudioFileSignatureTest {

    @Test
    fun `supported audio containers are accepted`() {
        assertThat(accepted(header(0, 0, 0, 0x1C) + ascii("ftypM4A "))).isTrue // phone m4a
        assertThat(accepted(ascii("ID3") + header(4, 0, 0))).isTrue
        assertThat(accepted(header(0xFF, 0xFB, 0x90, 0x64))).isTrue // MP3 frame
        assertThat(accepted(header(0xFF, 0xF1, 0x50, 0x80))).isTrue // AAC ADTS
        assertThat(accepted(ascii("RIFF") + header(0, 0, 0, 0) + ascii("WAVE"))).isTrue
        assertThat(accepted(ascii("OggS"))).isTrue
        assertThat(accepted(ascii("fLaC"))).isTrue
        assertThat(accepted(header(0x1A, 0x45, 0xDF, 0xA3))).isTrue // WebM
    }

    @Test
    fun `other files are refused`() {
        assertThat(accepted(ascii("%PDF-1.7"))).isFalse
        assertThat(accepted(header(0x89) + ascii("PNG"))).isFalse
        assertThat(accepted(ascii("PK") + header(3, 4))).isFalse // zip / apk
        assertThat(accepted(ascii("RIFF") + header(0, 0, 0, 0) + ascii("AVI "))).isFalse
        assertThat(accepted(header(0xFF, 0xE8))).isFalse // reserved MPEG version
        assertThat(AudioFileSignature.isSupportedAudio(byteArrayOf(1, 2, 3))).isFalse // too short
    }

    @Test
    fun `each recording gets its real type from its bytes, whatever the file is called`() {
        assertThat(type(header(0, 0, 0, 0x1C) + ascii("ftypM4A "))).isEqualTo("audio/mp4") // phone m4a
        assertThat(type(ascii("ID3") + header(4, 0, 0))).isEqualTo("audio/mpeg")
        assertThat(type(header(0xFF, 0xFB, 0x90, 0x64))).isEqualTo("audio/mpeg") // MP3 frame
        assertThat(type(header(0xFF, 0xF1, 0x50, 0x80))).isEqualTo("audio/aac") // ADTS
        assertThat(type(ascii("RIFF") + header(0, 0, 0, 0) + ascii("WAVE"))).isEqualTo("audio/wav")
        assertThat(type(ascii("OggS"))).isEqualTo("audio/ogg")
        assertThat(type(ascii("fLaC"))).isEqualTo("audio/flac")
        assertThat(type(header(0x1A, 0x45, 0xDF, 0xA3))).isEqualTo("audio/webm")
        assertThat(type(ascii("%PDF-1.7"))).isNull()
    }

    @Test
    fun `stored recording type prefers the bytes over a wrong extension, then the extension, then unknown`() {
        val wav = pad(ascii("RIFF") + header(0, 0, 0, 0) + ascii("WAVE"))
        assertThat(AudioFileSignature.contentTypeOf(wav, "voices/8/cloning_1_ref_voice.mp3")).isEqualTo("audio/wav")
        assertThat(AudioFileSignature.contentTypeOf(null, "voices/8/my_voice_1.m4a")).isEqualTo("audio/mp4")
        assertThat(AudioFileSignature.contentTypeOf(ascii("not audio!!!"), "voices/8/Dad.WAV")).isEqualTo("audio/wav")
        assertThat(AudioFileSignature.contentTypeOf(null, "voices/8/voice")).isEqualTo("application/octet-stream")
        assertThat(AudioFileSignature.contentTypeOf(null, null)).isEqualTo("application/octet-stream")
    }

    private fun type(bytes: ByteArray) = AudioFileSignature.contentType(pad(bytes))
    private fun pad(bytes: ByteArray) = if (bytes.size >= 12) bytes else bytes + ByteArray(12 - bytes.size)

    /** Pads [bytes] to 12 (the minimum checked) after the signature, so short headers test the signature only. */
    private fun accepted(bytes: ByteArray) =
        AudioFileSignature.isSupportedAudio(if (bytes.size >= 12) bytes else bytes + ByteArray(12 - bytes.size))
    private fun ascii(s: String) = s.toByteArray(Charsets.US_ASCII)
    private fun header(vararg b: Int) = ByteArray(b.size) { b[it].toByte() }
}
