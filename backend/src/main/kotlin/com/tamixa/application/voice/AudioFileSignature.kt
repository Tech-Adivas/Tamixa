package com.tamixa.application.voice

/**
 * Recognizes supported audio containers from a file's first bytes (not its name or declared content type),
 * so non-audio files are never stored as voice recordings or sent to a cloning provider, and stored recordings
 * are labelled with their real type (a phone's .m4a is not "audio/mpeg").
 * Supported: MP3, WAV, M4A/MP4/AAC-in-MP4, raw AAC (ADTS), OGG, FLAC, WebM.
 */
object AudioFileSignature {

    /** Fallback when neither the bytes nor the file name tell the type (unknown, still served as a download). */
    const val UNKNOWN_CONTENT_TYPE = "application/octet-stream"

    fun isSupportedAudio(bytes: ByteArray): Boolean = contentType(bytes) != null

    /** MIME type of the audio in [bytes], or null when they are not a supported audio file. */
    fun contentType(bytes: ByteArray): String? {
        if (bytes.size < 12) return null
        return when {
            startsWith(bytes, 0, "ID3") -> "audio/mpeg"                                 // MP3 with ID3 tag
            startsWith(bytes, 0, "RIFF") && startsWith(bytes, 8, "WAVE") -> "audio/wav"  // WAV
            startsWith(bytes, 4, "ftyp") -> "audio/mp4"                                 // M4A / MP4 / 3GP (phone recordings)
            startsWith(bytes, 0, "OggS") -> "audio/ogg"                                 // OGG (Vorbis / Opus)
            startsWith(bytes, 0, "fLaC") -> "audio/flac"                                // FLAC
            bytes[0] == 0x1A.toByte() && bytes[1] == 0x45.toByte() &&
                bytes[2] == 0xDF.toByte() && bytes[3] == 0xA3.toByte() -> "audio/webm"  // WebM / Matroska
            else -> mpegAudioFrameType(bytes)                                           // MP3 without tag, or raw AAC (ADTS)
        }
    }

    /**
     * Type of a stored recording: from its bytes when they are known audio, else from the extension of its
     * storage [path] (older recordings), else [UNKNOWN_CONTENT_TYPE].
     */
    fun contentTypeOf(bytes: ByteArray?, path: String?): String =
        bytes?.let(::contentType) ?: contentTypeForExtension(path) ?: UNKNOWN_CONTENT_TYPE

    /** MIME type for the audio file extension of [path] (e.g. "voices/8/x.m4a" → "audio/mp4"), or null. */
    fun contentTypeForExtension(path: String?): String? =
        when (path?.substringAfterLast('/')?.substringAfterLast('.', "")?.lowercase()) {
            "mp3" -> "audio/mpeg"
            "m4a", "mp4" -> "audio/mp4"
            "aac" -> "audio/aac"
            "wav" -> "audio/wav"
            "ogg", "opus" -> "audio/ogg"
            "flac" -> "audio/flac"
            "webm" -> "audio/webm"
            else -> null
        }

    /**
     * 11 set sync bits, then a valid MPEG version / layer: MP3 frames (layer 1-3) are "audio/mpeg",
     * ADTS AAC (layer 0) is "audio/aac".
     */
    private fun mpegAudioFrameType(bytes: ByteArray): String? {
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        if (b0 != 0xFF || (b1 and 0xE0) != 0xE0) return null
        val version = (b1 shr 3) and 0x03
        if (version == 0x01) return null // 01 is reserved
        val layer = (b1 shr 1) and 0x03
        return if (layer == 0) "audio/aac" else "audio/mpeg"
    }

    private fun startsWith(bytes: ByteArray, offset: Int, ascii: String): Boolean =
        ascii.indices.all { bytes[offset + it] == ascii[it].code.toByte() }
}
