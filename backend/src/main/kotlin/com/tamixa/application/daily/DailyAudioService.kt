package com.tamixa.application.daily

import com.fasterxml.jackson.databind.JsonNode
import com.tamixa.application.narration.AudioStorageService
import com.tamixa.application.narration.TTSService
import com.tamixa.application.port.DailyProgressRepositoryPort
import com.tamixa.application.stream.AudioLinkSigner
import com.tamixa.domain.daily.DailyAudio
import com.tamixa.domain.daily.DailyCategory
import com.tamixa.domain.daily.DailyContentItem
import com.tamixa.domain.daily.Thirukkural
import com.tamixa.infrastructure.cdn.S3SignedUrlGenerator
import com.tamixa.infrastructure.config.AppProperties
import com.tamixa.infrastructure.narration.Mp3DurationReader
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

class DailyAudioUnavailableException(message: String) : RuntimeException(message)

data class DailyAudioLink(val audioUrl: String, val durationSeconds: Int, val cached: Boolean)

/**
 * "Listen" for daily items: the stock narrator reads a part of an item in Tamil or English. Each (item, language, part)
 * is synthesised once and reused by every family; if an admin edits the text, its hash changes and it is re-narrated.
 * Parts: "main" for every category; THIRUKKURAL also has "couplet" (Tamil only, the verified text) and "explanation".
 */
@Service
class DailyAudioService(
    private val service: DailyContentService,
    private val repo: DailyProgressRepositoryPort,
    private val appProperties: AppProperties,
    private val audioLinkSigner: AudioLinkSigner,
    @Autowired(required = false) private val ttsService: TTSService?,
    @Autowired(required = false) private val audioStorage: AudioStorageService?,
    @Autowired(required = false) private val s3SignedUrlGenerator: S3SignedUrlGenerator?,
    @Value("\${app.narration.tts-provider:tamixa}") private val narratorProvider: String = "tamixa",
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val locks = ConcurrentHashMap<String, Any>()

    fun audio(itemId: Long, language: String, part: String): DailyAudioLink {
        val lang = if (language.lowercase() == "ta") "ta" else "en"
        val p = part.lowercase().takeIf { it in PARTS } ?: "main"
        val view = service.itemView(0L, itemId)
        val text = narrationText(view.item, view.kural, lang, p, view.proverb?.text)
            ?: throw DailyAudioUnavailableException("Nothing to read for this part")
        val hash = sha256("$NARRATION_CONFIG|$lang|$p|$text")
        repo.findAudio(itemId, lang, p)?.takeIf { it.textHash == hash }?.let { return DailyAudioLink(playableUrl(it.storagePath), it.durationSeconds, true) }

        val key = "$itemId|$lang|$p"
        val lock = locks.computeIfAbsent(key) { Any() }
        try {
            synchronized(lock) {
                repo.findAudio(itemId, lang, p)?.takeIf { it.textHash == hash }?.let { return DailyAudioLink(playableUrl(it.storagePath), it.durationSeconds, true) }
                val tts = ttsService ?: throw DailyAudioUnavailableException("Narration is not configured on this server")
                val storage = audioStorage ?: throw DailyAudioUnavailableException("Audio storage is not configured")
                if (narratorProvider.lowercase() in PLACEHOLDER_PROVIDERS) throw DailyAudioUnavailableException("The narrator voice is not configured")
                val bytes = try {
                    tts.synthesize(ssml(text), lang, "default")
                } catch (e: Exception) {
                    log.warn("Daily audio provider error itemId={} lang={} part={}: {}", itemId, lang, p, e.message)
                    null
                }
                if (bytes == null || bytes.isEmpty()) throw DailyAudioUnavailableException("The voice service could not read this right now. Please try again.")
                val path = "stories/daily/${view.item.contentDate}/$itemId/$lang-$p-${hash.take(10)}.mp3"
                if (!storage.putNarrationObject(path, bytes, "audio/mpeg")) throw DailyAudioUnavailableException("Could not save the audio")
                val duration = Mp3DurationReader.durationSecondsOrNull(bytes) ?: (bytes.size * 8 / 128_000).coerceAtLeast(1)
                repo.saveAudio(DailyAudio(itemId, lang, p, hash, path, duration))
                log.info("Daily audio narrated itemId={} lang={} part={} bytes={}", itemId, lang, p, bytes.size)
                return DailyAudioLink(playableUrl(path), duration, false)
            }
        } finally {
            locks.remove(key)
        }
    }

    private fun playableUrl(key: String): String {
        val base = appProperties.audio.publicBaseUrl.trimEnd('/')
        val local = base.contains("10.0.2.2") || base.contains("localhost") || base.contains("127.0.0.1")
        if (!local && appProperties.storage.type == "s3" && s3SignedUrlGenerator != null) {
            s3SignedUrlGenerator.signUrl(key, 10L.coerceAtMost(appProperties.cdn.signedUrlExpiryMinutes))?.let { return it.toString() }
        }
        val raw = "$base/audio/$key"
        return if (audioLinkSigner.requiresSignature(key)) "$raw?${audioLinkSigner.signatureQuery(key)}" else raw
    }

    companion object {
        val PARTS = setOf("main", "couplet", "explanation")
        const val NARRATION_CONFIG = "daily-v1"
        private val PLACEHOLDER_PROVIDERS = setOf("tamixa", "sample", "simulated")

        private fun JsonNode.l(path: String, lang: String): String? =
            PayloadCheck.walk(this, path)?.get(lang)?.asText()?.takeIf { it.isNotBlank() }

        /** What the narrator reads; null when the part does not apply. */
        fun narrationText(item: DailyContentItem, kural: Thirukkural?, lang: String, part: String, proverbText: String? = null): String? {
            val p = item.payload
            if (item.category == DailyCategory.THIRUKKURAL) {
                return when (part) {
                    "couplet" -> kural?.takeIf { it.verified }?.let { "${it.line1}\n${it.line2}" }
                    "explanation" -> listOfNotNull(p.l("meaning", lang), p.l("explanation", lang)).joinToString("\n").ifBlank { null }
                    else -> listOfNotNull(kural?.takeIf { it.verified && lang == "ta" }?.let { "${it.line1}\n${it.line2}" }, p.l("meaning", lang)).joinToString("\n").ifBlank { null }
                }
            }
            if (part != "main") return null
            val parts = when (item.category) {
                DailyCategory.RIDDLE -> listOf(p.l("question", lang))
                DailyCategory.TONGUE_TWISTER -> listOf(p.l("narrationText", lang) ?: p.l("twister", lang))
                DailyCategory.WORD_OF_THE_DAY -> listOf(p.path("word").path(lang).asText(null), p.l("meaning", lang), p.l("example", lang))
                DailyCategory.AFFIRMATION -> listOf(p.l("narrationText", lang) ?: p.l("affirmation", lang))
                DailyCategory.BRAIN_TEASER -> listOf(p.l("question", lang))
                DailyCategory.PROVERB -> if (lang == "ta") listOf(proverbText, p.l("meaning", "ta"))
                    else listOf(p.path("englishEquivalent").takeIf { it.isTextual }?.asText(), p.l("meaning", "en"))
                DailyCategory.THIRUKKURAL -> emptyList()
            }
            return parts.filterNotNull().filter { it.isNotBlank() }.joinToString("\n").ifBlank { null }
        }

        private fun ssml(text: String): String {
            val body = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
                .joinToString("\n<break time=\"500ms\"/>\n") { it.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;") }
            return "<speak>\n$body\n</speak>"
        }

        private fun sha256(s: String): String =
            MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}
