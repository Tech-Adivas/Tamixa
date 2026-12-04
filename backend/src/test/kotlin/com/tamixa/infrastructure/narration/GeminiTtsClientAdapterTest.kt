package com.tamixa.infrastructure.narration

import com.fasterxml.jackson.databind.ObjectMapper
import com.tamixa.infrastructure.config.AppProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.http.HttpEntity
import org.springframework.http.HttpStatus
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestTemplate
import java.util.Base64

/** Gemini narrator: native-storyteller instruction, voice per profile, PCM → joinable MP3, rate-limit retry. */
class GeminiTtsClientAdapterTest {

    private val mapper = ObjectMapper()
    private val rest: RestTemplate = mock()
    private val props = AppProperties(
        llm = AppProperties.LlmProperties(
            gemini = AppProperties.LlmProperties.GeminiLlmProperties(
                apiKey = "test-key", baseUrl = "https://us-central1-aiplatform.googleapis.com", apiUrlStyle = "vertex",
            ),
        ),
    )
    private val ssml = """
        <speak><lang xml:lang="ta-IN"><prosody rate="100%">
        [Warm tone] ஒரு காலத்தில்,<break time="120ms"/> மீரா வாழ்ந்தாள்.<break time="250ms"/>
        “வா” என்றது பறவை.
        </prosody></lang></speak>
    """.trimIndent()

    /** [seconds] of a quiet 16-bit mono tone at 24 kHz, as Gemini sends it. */
    private fun pcmReply(seconds: Double = 0.2, finish: String = "STOP"): String {
        val samples = (24_000 * seconds).toInt()
        val pcm = ByteArray(samples * 2)
        for (i in 0 until samples) {
            val v = (Math.sin(i * 2 * Math.PI * 440 / 24_000) * 3_000).toInt()
            pcm[2 * i] = (v and 0xFF).toByte()
            pcm[2 * i + 1] = ((v shr 8) and 0xFF).toByte()
        }
        val data = Base64.getEncoder().encodeToString(pcm)
        return """{"candidates":[{"content":{"parts":[{"inlineData":{"mimeType":"audio/L16;codec=pcm;rate=24000","data":"$data"}}]},"finishReason":"$finish"}]}"""
    }

    private fun adapter(companion: String = "Leda", style: String = "") =
        GeminiTtsClientAdapter(rest, mapper, props, "gemini-2.5-flash-tts", "Sulafat", companion, style, longArrayOf(0, 0))

    @Test
    fun `narration is spoken by the narrator voice with a Tamil Nadu accent and returned as MP3`() {
        whenever(rest.postForObject(any<String>(), any<HttpEntity<String>>(), eq(String::class.java))).thenReturn(pcmReply())

        val mp3 = adapter().synthesizeToMp3(ssml, "ta", "default")!!

        // An MP3 frame (sync word 0xFFE) that Mp3Joiner can join with other parts.
        assertThat(Mp3Joiner.audioFrames(mp3)).isNotEmpty()
        assertThat(mp3[0].toInt() and 0xFF).isEqualTo(0xFF)
        val url = argumentCaptor<String>()
        val body = argumentCaptor<HttpEntity<String>>()
        verify(rest).postForObject(url.capture(), body.capture(), eq(String::class.java))
        assertThat(url.firstValue).startsWith("https://us-central1-aiplatform.googleapis.com/v1/publishers/google/models/gemini-2.5-flash-tts:generateContent?key=")
        val sent = mapper.readTree(body.firstValue.body)
        assertThat(sent.at("/generationConfig/speechConfig/voiceConfig/prebuiltVoiceConfig/voiceName").asText()).isEqualTo("Sulafat")
        assertThat(sent.at("/generationConfig/responseModalities/0").asText()).isEqualTo("AUDIO")
        val prompt = sent.at("/contents/0/parts/0/text").asText()
        // One short reading direction: longer role-play wording made the model invent its own story.
        assertThat(prompt).startsWith("Say in a warm, gentle, slow voice with a natural Tamil Nadu accent: ")
        assertThat(sent.at("/generationConfig/maxOutputTokens").asInt()).isGreaterThan(0)
        // Markers are not read aloud; the paragraph break stays.
        assertThat(prompt).endsWith("ஒரு காலத்தில், மீரா வாழ்ந்தாள்.\n\n“வா” என்றது பறவை.")
        assertThat(prompt).doesNotContain("Warm tone")
    }

    @Test
    fun `Tamixa speaks with the companion voice, or the narrator when none is set`() {
        assertThat(adapter().voiceFor("companion")).isEqualTo("Leda")
        assertThat(adapter().voiceFor("calm")).isEqualTo("Sulafat")
        assertThat(adapter(companion = "").voiceFor("companion")).isEqualTo("Sulafat")
        // A story's own narrator ("voice:<Name>"); an odd name falls back to the narrator.
        assertThat(adapter().voiceFor("voice:Leda")).isEqualTo("Leda")
        assertThat(adapter().voiceFor("voice:Le da!")).isEqualTo("Sulafat")
    }

    @Test
    fun `an editor style replaces the default instruction`() {
        assertThat(adapter(style = "Say like a grandmother:").instructionFor("ta", "default")).isEqualTo("Say like a grandmother: ")
        assertThat(adapter().instructionFor("en", "default")).isEqualTo("Say in a warm, gentle, slow voice with a natural English accent: ")
        assertThat(adapter().instructionFor("ta", "companion")).isEqualTo("Say in a friendly, cheerful voice with a natural Tamil Nadu accent: ")
    }

    @Test
    fun `audio much longer than the text could take is never used - the model made up speech`() {
        // A few words cannot take a minute to read; the token limit cutting the reply off is the same sign.
        whenever(rest.postForObject(any<String>(), any<HttpEntity<String>>(), eq(String::class.java)))
            .thenReturn(pcmReply(seconds = 60.0))
            .thenReturn(pcmReply(seconds = 1.0, finish = "MAX_TOKENS"))
        assertThat(adapter().synthesizeToMp3(ssml, "ta", "default")).isNull()
        verify(rest, times(2)).postForObject(any<String>(), any<HttpEntity<String>>(), eq(String::class.java))
    }

    @Test
    fun `a rate limit is retried, a bad request is not`() {
        whenever(rest.postForObject(any<String>(), any<HttpEntity<String>>(), eq(String::class.java)))
            .thenThrow(HttpClientErrorException(HttpStatus.TOO_MANY_REQUESTS))
            .thenReturn(pcmReply())
        assertThat(adapter().synthesizeToMp3(ssml, "ta", "default")).isNotNull()
        verify(rest, times(2)).postForObject(any<String>(), any<HttpEntity<String>>(), eq(String::class.java))

        val badRest: RestTemplate = mock()
        whenever(badRest.postForObject(any<String>(), any<HttpEntity<String>>(), eq(String::class.java)))
            .thenThrow(HttpClientErrorException(HttpStatus.BAD_REQUEST))
        val bad = GeminiTtsClientAdapter(badRest, mapper, props, "gemini-2.5-flash-tts", "Sulafat", "", "", longArrayOf(0, 0))
        assertThat(bad.synthesizeToMp3(ssml, "ta", "default")).isNull()
        verify(badRest, times(1)).postForObject(any<String>(), any<HttpEntity<String>>(), eq(String::class.java))
    }

    @Test
    fun `nothing is sent without a key`() {
        val noKey = GeminiTtsClientAdapter(rest, mapper, AppProperties(), "m", "Sulafat", "", "", longArrayOf(0))
        assertThat(noKey.synthesizeToMp3(ssml, "ta", "default")).isNull()
        verify(rest, never()).postForObject(any<String>(), any<HttpEntity<String>>(), eq(String::class.java))
    }
}
