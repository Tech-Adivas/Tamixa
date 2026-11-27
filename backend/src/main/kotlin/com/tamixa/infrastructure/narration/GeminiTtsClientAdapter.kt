package com.tamixa.infrastructure.narration

import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.application.narration.NarrationTextUtils
import com.tamixa.application.port.narration.TtsClientPort
import com.tamixa.infrastructure.config.AppProperties
import com.tamixa.infrastructure.gemini.GeminiUrlBuilder
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Primary
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.HttpStatusCodeException
import org.springframework.web.client.RestTemplate
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Base64

/**
 * Story narrator on Gemini TTS (NARRATION_TTS_PROVIDER=gemini): a native-sounding storyteller in the story's language,
 * using the same Gemini key / base URL as the rest of the app (app.llm.gemini). The model is told how to read
 * ([style]: a warm Tamil-Nadu storyteller for Tamil) and which prebuilt voice to use per profile: `default` and
 * `calm` = the narrator, `companion` = Tamixa. Long stories are spoken in parts of whole paragraphs; each part's PCM
 * is encoded to MP3 in-process ([PcmMp3Encoder]) and the parts are joined ([Mp3Joiner]).
 *
 * Gemini TTS on Vertex is served in us-central1: set GEMINI_BASE_URL=https://us-central1-aiplatform.googleapis.com.
 */
@Component
@Primary
@ConditionalOnProperty(name = ["app.narration.tts-provider"], havingValue = "gemini")
class GeminiTtsClientAdapter(
    private val restTemplate: RestTemplate,
    private val objectMapper: ObjectMapper,
    private val appProperties: AppProperties,
    @Value("\${app.narration.gemini-tts-model:gemini-2.5-flash-tts}") private val model: String = DEFAULT_MODEL,
    @Value("\${app.narration.gemini-tts-voice:Sulafat}") narratorVoiceRaw: String = DEFAULT_VOICE,
    @Value("\${app.narration.gemini-tts-companion-voice:}") companionVoiceRaw: String = "",
    @Value("\${app.narration.gemini-tts-style:}") styleRaw: String = "",
    /** Pause after a failed part before trying again (rate limits); the last 0 = give up. */
    private val retryPausesMs: LongArray = longArrayOf(5_000, 15_000, 0),
) : TtsClientPort {

    private val log = LoggerFactory.getLogger(javaClass)
    private val narratorVoice = narratorVoiceRaw.trim().ifBlank { DEFAULT_VOICE }
    private val companionVoice = companionVoiceRaw.trim().ifBlank { narratorVoice }
    private val style = styleRaw.trim()

    init {
        if (appProperties.llm.gemini.apiKey.isBlank()) {
            log.warn("Narration TTS provider is gemini but GEMINI_API_KEY is not set; narration will fail")
        } else {
            log.info("Narration TTS: Gemini model={} voice={} companionVoice={}", model, narratorVoice, companionVoice)
        }
    }

    override fun synthesizeToMp3(ssml: String, language: String, voiceProfile: String): ByteArray? {
        val g = appProperties.llm.gemini
        if (g.apiKey.isBlank()) return null
        val text = NarrationTextUtils.ssmlToSpeechText(ssml)
        if (text.isBlank()) {
            log.warn("Gemini narration: SSML yielded empty text")
            return null
        }
        val voice = voiceFor(voiceProfile)
        val parts = NarrationTextUtils.splitForSpeech(text, MAX_CHARS_PER_PART)
        log.info("Gemini narration lang={} voiceProfile={} voice={} chars={} parts={}", language, voiceProfile, voice, text.length, parts.size)
        val mp3Parts = parts.mapIndexed { i, part ->
            speak(instructionFor(language, voiceProfile) + part, voice, maxSecondsFor(part))
                ?.let { PcmMp3Encoder.encode(it, SAMPLE_RATE) }
                ?: run {
                    log.warn("Gemini narration failed at part {}/{} lang={} voice={}", i + 1, parts.size, language, voice)
                    return null
                }
        }
        return Mp3Joiner.join(mp3Parts)
    }

    /**
     * The Gemini voice for [voiceProfile]: "companion" = the companion voice, "voice:<Name>" = that prebuilt voice
     * (a story's own narrator, see [com.tamixa.application.narration.InteractiveEpisodeAdminService]), else the narrator.
     */
    internal fun voiceFor(voiceProfile: String): String {
        val profile = voiceProfile.trim()
        if (profile.equals("companion", ignoreCase = true)) return companionVoice
        storyVoiceName(profile)?.let { return it }
        return narratorVoice
    }

    /**
     * How to read the text, as one short "Say in a … voice:" line before it — the form Gemini TTS treats as a reading
     * direction. Longer role-play wording ("read as a storyteller…") makes the model tell its own story after the
     * text (an invented 11-minute story for one word), so the direction only names the voice. The editor's [style]
     * replaces it.
     */
    internal fun instructionFor(language: String, voiceProfile: String): String {
        if (style.isNotBlank()) return "${style.trimEnd(':', ' ')}: "
        val lang = languageName(language)
        val accent = if (lang == "Tamil") "a natural Tamil Nadu accent" else "a natural $lang accent"
        val voice = if (voiceProfile.trim().equals("companion", ignoreCase = true)) "a friendly, cheerful voice" else "a warm, gentle, slow voice"
        return "Say in $voice with $accent: "
    }

    /** Longest believable reading of [text]: slow Tamil narration is ~6–12 characters a second. */
    internal fun maxSecondsFor(text: String): Int = MIN_SECONDS + text.length / SLOWEST_CHARS_PER_SECOND

    /**
     * One generateContent call; the reply's base64 audio is 24 kHz 16-bit mono PCM. Retries rate limits / 5xx. Audio
     * longer than [maxSeconds] (or cut at the token limit) means the model added speech of its own: it is never used.
     */
    private fun speak(prompt: String, voice: String, maxSeconds: Int): ByteArray? {
        val g = appProperties.llm.gemini
        val url = GeminiUrlBuilder.generateContentUrl(
            g.baseUrl, model, URLEncoder.encode(g.apiKey.trim(), StandardCharsets.UTF_8), g.apiUrlStyle,
        )
        val body = mapOf(
            "contents" to listOf(mapOf("role" to "user", "parts" to listOf(mapOf("text" to prompt)))),
            "generationConfig" to mapOf(
                "responseModalities" to listOf("AUDIO"),
                // Audio is ~25 tokens a second: stop a runaway reading instead of paying for it.
                "maxOutputTokens" to (maxSeconds + 5) * AUDIO_TOKENS_PER_SECOND,
                "speechConfig" to mapOf("voiceConfig" to mapOf("prebuiltVoiceConfig" to mapOf("voiceName" to voice))),
            ),
        )
        val headers = HttpHeaders().apply { contentType = MediaType.APPLICATION_JSON }
        retryPausesMs.forEachIndexed { attempt, pauseMs ->
            try {
                val reply = restTemplate.postForObject(url, HttpEntity(objectMapper.writeValueAsString(body), headers), String::class.java)
                val candidate = reply?.let { objectMapper.readTree(it) }?.path("candidates")?.path(0)
                val data = candidate?.path("content")?.path("parts")
                    ?.firstOrNull { it.has("inlineData") }?.path("inlineData")?.path("data")?.asText("")
                val finish = candidate?.path("finishReason")?.asText("").orEmpty()
                if (!data.isNullOrBlank()) {
                    val pcm = Base64.getDecoder().decode(data)
                    val seconds = pcm.size / (SAMPLE_RATE * 2.0)
                    if (finish != "MAX_TOKENS" && seconds <= maxSeconds) return pcm
                    log.warn(
                        "Gemini narration: audio longer than the text ({}s, limit {}s, finish={}) - model added speech (attempt {})",
                        "%.1f".format(seconds), maxSeconds, finish, attempt + 1,
                    )
                } else {
                    log.warn("Gemini narration: reply without audio (finish={}, attempt {})", finish, attempt + 1)
                }
            } catch (e: HttpStatusCodeException) {
                val code = e.statusCode.value()
                log.warn("Gemini narration HTTP {} (attempt {}): {}", code, attempt + 1, e.responseBodyAsString.take(300))
                if (code != 429 && code < 500) return null
            } catch (e: Exception) {
                log.warn("Gemini narration request failed (attempt {}): {}", attempt + 1, e.message)
            }
            if (pauseMs > 0) Thread.sleep(pauseMs)
        }
        return null
    }

    companion object {
        const val DEFAULT_MODEL = "gemini-2.5-flash-tts"
        const val DEFAULT_VOICE = "Sulafat"
        /** Gemini TTS output format. */
        const val SAMPLE_RATE = 24_000
        /** Whole paragraphs per request: a scene (~2 min) fits in one; longer stories are split. */
        const val MAX_CHARS_PER_PART = 2_500
        private const val AUDIO_TOKENS_PER_SECOND = 25
        private const val MIN_SECONDS = 8
        /** Slower than any real reading, so a genuine slow narration never trips the limit. */
        private const val SLOWEST_CHARS_PER_SECOND = 4

        /** Voice profile prefix naming a story's own prebuilt Gemini voice, e.g. "voice:Leda". */
        const val STORY_VOICE_PREFIX = "voice:"
        private val VOICE_NAME = Regex("[A-Za-z]{2,30}")

        /** The voice name in a "voice:<Name>" profile, or null (any other profile, or an odd name). */
        fun storyVoiceName(profile: String): String? =
            profile.trim().takeIf { it.startsWith(STORY_VOICE_PREFIX, ignoreCase = true) }
                ?.substring(STORY_VOICE_PREFIX.length)?.trim()?.takeIf { VOICE_NAME.matches(it) }

        fun languageName(code: String): String = when (code.trim().lowercase().substringBefore('-').substringBefore('_')) {
            "ta" -> "Tamil"
            "en" -> "English"
            "hi" -> "Hindi"
            "te" -> "Telugu"
            "kn", "ka" -> "Kannada"
            "ml" -> "Malayalam"
            else -> "Tamil"
        }
    }
}
