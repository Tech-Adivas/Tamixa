package com.tamixa.application.worddetective

import com.tamixa.application.narration.AudioStorageService
import com.tamixa.application.narration.TTSService
import com.tamixa.application.port.ProxyStoragePort
import com.tamixa.application.stream.AudioLinkSigner
import com.tamixa.infrastructure.cdn.S3SignedUrlGenerator
import com.tamixa.infrastructure.config.AppProperties
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.security.MessageDigest
import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap

/** The word could not be pronounced (voice not configured or provider failed); nothing was cached. */
class WordPronunciationUnavailableException(message: String) : RuntimeException(message)

data class WordPronunciation(val text: String, val language: String, val audioUrl: String, val cached: Boolean)

/**
 * Word Detective pronunciation: one short word in English or Tamil, spoken once by the Tamixa narrator voice
 * (the same [TTSService] as story and rhyme narration) and cached in narration storage, so every later play is free.
 * Only short single words in the selected language's script are accepted, which bounds cost and misuse.
 */
@Service
class WordPronunciationService(
    private val appProperties: AppProperties,
    private val audioLinkSigner: AudioLinkSigner,
    @Autowired(required = false) private val ttsService: TTSService?,
    @Autowired(required = false) private val audioStorage: AudioStorageService?,
    @Autowired(required = false) private val proxyStorage: ProxyStoragePort?,
    @Autowired(required = false) private val s3SignedUrlGenerator: S3SignedUrlGenerator?,
    @Value("\${app.narration.tts-provider:tamixa}") private val narratorProvider: String = "tamixa",
    @Value("\${app.narration.elevenlabs-voice-id:}") private val narratorVoiceId: String = "",
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val locks = ConcurrentHashMap<String, Any>()

    fun pronounce(rawText: String, rawLanguage: String): WordPronunciation {
        val language = rawLanguage.trim().lowercase()
        val text = normalizeWord(rawText, language)
        val key = storageKey(text, language)

        if (proxyStorage?.getContentLength(key) != null) return WordPronunciation(text, language, playableUrl(key), cached = true)

        val tts = ttsService ?: throw WordPronunciationUnavailableException("Pronunciation is not configured on this server")
        val storage = audioStorage ?: throw WordPronunciationUnavailableException("Audio storage is not configured")
        if (narratorProvider.lowercase() in PLACEHOLDER_PROVIDERS) {
            throw WordPronunciationUnavailableException("The narrator voice is not configured")
        }
        synchronized(locks.computeIfAbsent(key) { Any() }) {
            try {
                if (proxyStorage?.getContentLength(key) != null) return WordPronunciation(text, language, playableUrl(key), cached = true)
                val spoken = if (language == "en" && ' ' !in text) text.replaceFirstChar { it.uppercase() } else text
                val bytes = try {
                    tts.synthesize("<speak>${escapeXml(spoken)}.</speak>", language, DEFAULT_VOICE)
                } catch (e: Exception) {
                    log.warn("Word pronunciation provider error lang={}: {}", language, e.message)
                    null
                }
                if (bytes == null || bytes.isEmpty()) throw WordPronunciationUnavailableException("The voice is resting right now. Please try again.")
                if (!storage.putNarrationObject(key, bytes, "audio/mpeg")) throw WordPronunciationUnavailableException("Could not save the pronunciation")
                log.info("Word pronounced lang={} chars={} bytes={}", language, text.length, bytes.size)
                return WordPronunciation(text, language, playableUrl(key), cached = false)
            } finally {
                locks.remove(key)
            }
        }
    }

    /** Short-lived link: presigned S3 in production, the /audio proxy on local / emulator setups. */
    private fun playableUrl(key: String): String {
        val base = appProperties.audio.publicBaseUrl.trimEnd('/')
        val local = base.contains("10.0.2.2") || base.contains("localhost") || base.contains("127.0.0.1")
        if (!local && appProperties.storage.type == "s3" && s3SignedUrlGenerator != null) {
            s3SignedUrlGenerator.signUrl(key, 10L.coerceAtMost(appProperties.cdn.signedUrlExpiryMinutes))?.let { return it.toString() }
        }
        val raw = "$base/audio/$key"
        return if (audioLinkSigner.requiresSignature(key)) "$raw?${audioLinkSigner.signatureQuery(key)}" else raw
    }

    private fun storageKey(text: String, language: String): String =
        "stories/words/$language/${sha256("$VOICE_CONFIG|${narratorProvider.lowercase()}|$narratorVoiceId|$text").take(24)}.mp3"

    companion object {
        const val DEFAULT_VOICE = "default"
        /** Bump to regenerate every cached word (e.g. after changing the narrator). */
        private const val VOICE_CONFIG = "word-v1"
        private const val MAX_WORD_CHARS = 24
        private const val MAX_SENTENCE_CHARS = 140
        private val PLACEHOLDER_PROVIDERS = setOf("tamixa", "sample", "simulated")
        private val ENGLISH_WORD = Regex("^[a-z]{2,$MAX_WORD_CHARS}$")
        private val ENGLISH_SENTENCE = Regex("^[A-Za-z][A-Za-z ,.!?'’-]{1,${MAX_SENTENCE_CHARS - 1}}$")
        /** Tamil block letters, vowel signs and pulli only. */
        private val TAMIL_WORD = Regex("^[\\u0B80-\\u0BFF]{2,$MAX_WORD_CHARS}$")
        private val TAMIL_SENTENCE = Regex("^[\\u0B80-\\u0BFF][\\u0B80-\\u0BFF ,.!?]{1,${MAX_SENTENCE_CHARS - 1}}$")

        /**
         * Validates and normalises one word, or one short riddle sentence (AI Detective clues), written in the
         * session language's own script; throws [IllegalArgumentException] for anything else.
         */
        fun normalizeWord(raw: String, language: String): String {
            val t = Normalizer.normalize(raw.trim().replace(Regex("\\s+"), " "), Normalizer.Form.NFC)
            val sentence = ' ' in t
            return when (language) {
                "en" -> if (sentence) {
                    t.takeIf { ENGLISH_SENTENCE.matches(it) } ?: throw IllegalArgumentException("Not an English sentence")
                } else {
                    t.lowercase().takeIf { ENGLISH_WORD.matches(it) } ?: throw IllegalArgumentException("Not an English word")
                }
                "ta" -> if (sentence) {
                    t.takeIf { TAMIL_SENTENCE.matches(it) } ?: throw IllegalArgumentException("Not a Tamil sentence")
                } else {
                    t.takeIf { TAMIL_WORD.matches(it) } ?: throw IllegalArgumentException("Not a Tamil word")
                }
                else -> throw IllegalArgumentException("Unsupported language")
            }
        }

        private fun escapeXml(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

        private fun sha256(s: String): String =
            MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}
