package com.tamixa.network

import com.tamixa.domain.RhymeDetail
import com.tamixa.domain.RhymeNarration
import com.tamixa.domain.RhymeNarrationRequest
import com.tamixa.domain.RhymeSummary
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import com.tamixa.domain.SingAttemptResult
import io.ktor.client.plugins.timeout
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess

/** Generating narration in a cloned voice can take several seconds the first time (later requests are cached). */
internal const val RHYME_NARRATION_TIMEOUT_MS = 90_000L

/** Server refused or could not narrate; [message] is child-/parent-friendly text from the server when available. */
class RhymeNarrationException(val status: Int, message: String) : Exception(message)

/** Listening to a sung attempt takes a few seconds (upload + transcription). */
internal const val RHYME_SING_TIMEOUT_MS = 30_000L

/** The server could not score a singing attempt; [status] 409 = the rhyme changed (reload it), 503 = try again. */
class RhymeSingingException(val status: Int, message: String) : Exception(message)

/** Rhymes library (Categories → Rhymes). All content comes from the server; nothing is bundled in the app. */
class RhymeApi(private val client: HttpClient) {

    suspend fun list(language: String? = null, category: String? = null, query: String? = null): List<RhymeSummary> =
        client.get("${ApiConfig.API_VERSION}/rhymes") {
            language?.takeIf { it.isNotBlank() }?.let { parameter("language", it) }
            category?.takeIf { it.isNotBlank() }?.let { parameter("category", it) }
            query?.takeIf { it.isNotBlank() }?.let { parameter("q", it) }
        }.requireBodyOrThrow()

    suspend fun categories(language: String? = null): List<String> =
        client.get("${ApiConfig.API_VERSION}/rhymes/categories") {
            language?.takeIf { it.isNotBlank() }?.let { parameter("language", it) }
        }.requireBodyOrThrow()

    suspend fun get(id: Long): RhymeDetail = client.get("${ApiConfig.API_VERSION}/rhymes/$id").requireBodyOrThrow()

    /** Cached audio is returned at once; otherwise the server narrates it once with the chosen voice. */
    suspend fun narration(id: Long, voiceProfileId: Long?): RhymeNarration {
        val response = client.post("${ApiConfig.API_VERSION}/rhymes/$id/narration") {
            contentType(ContentType.Application.Json)
            setBody(RhymeNarrationRequest(voiceProfileId))
            timeout {
                requestTimeoutMillis = RHYME_NARRATION_TIMEOUT_MS
                socketTimeoutMillis = RHYME_NARRATION_TIMEOUT_MS
            }
        }
        if (!response.status.isSuccess()) {
            val message = runCatching { response.body<ApiErrorResponse>().message }.getOrNull()
            throw RhymeNarrationException(response.status.value, message?.takeIf { it.isNotBlank() } ?: "Narration failed (${response.status.value})")
        }
        return response.body()
    }

    /**
     * Rhymes Catcher: scores a recording (AAC .m4a) of the child singing [expected] — consecutive words of this
     * rhyme's lyrics. The server transcribes it in memory only and returns the word-level result.
     */
    suspend fun singAttempt(id: Long, expected: String, audio: ByteArray): SingAttemptResult {
        val response = client.post("${ApiConfig.API_VERSION}/rhymes/$id/sing-attempts") {
            setBody(MultiPartFormDataContent(formData {
                append("expected", expected)
                append("audio", audio, Headers.build {
                    append(HttpHeaders.ContentType, "audio/mp4")
                    append(HttpHeaders.ContentDisposition, "filename=\"singing.m4a\"")
                })
            }))
            timeout {
                requestTimeoutMillis = RHYME_SING_TIMEOUT_MS
                socketTimeoutMillis = RHYME_SING_TIMEOUT_MS
            }
        }
        if (!response.status.isSuccess()) {
            val message = runCatching { response.body<ApiErrorResponse>().message }.getOrNull()
            throw RhymeSingingException(response.status.value, message?.takeIf { it.isNotBlank() } ?: "Listening failed (${response.status.value})")
        }
        return response.body()
    }
}
