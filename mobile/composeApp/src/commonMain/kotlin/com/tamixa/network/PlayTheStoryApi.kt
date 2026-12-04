package com.tamixa.network

import com.tamixa.util.TamixaLog
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.timeout
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** "Play the story" calls: "Play as me" turns a picture into the story character (nothing is kept on the server). */
class PlayTheStoryApi(private val client: HttpClient) {

    sealed interface CartoonResult {
        data class Ready(val portrait: ByteArray, val thinking: ByteArray?) : CartoonResult
        data object ConsentRequired : CartoonResult
        /** [message] from the server when it has one (e.g. daily limit, picture not usable). */
        data class Failed(val message: String?) : CartoonResult
    }

    @Serializable
    private data class CartoonResponse(val portrait: String? = null, val thinking: String? = null)

    @Serializable
    private data class ErrorResponse(val code: String? = null, val message: String? = null)

    /** True when a parent already agreed to "Play as me" pictures. */
    suspend fun hasPlayAsMeConsent(): Boolean =
        runCatching {
            client.get("${ApiConfig.API_VERSION}/consent").body<List<ConsentRecordDto>>().any { it.consentType == PLAY_AS_ME_CONSENT }
        }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
            .getOrDefault(false)

    /**
     * Sends [picture] and gets [characterId] of [storyId] drawn to look like it (about 30–60 s). [consent] = the
     * parent just agreed on the consent screen (recorded by the server with this upload).
     */
    @OptIn(ExperimentalEncodingApi::class)
    suspend fun makeCartoon(storyId: Long, characterId: String, picture: ByteArray, mimeType: String?, consent: Boolean): CartoonResult =
        try {
            val resp = client.post(
                "${ApiConfig.API_VERSION}/play-the-story/stories/$storyId/characters/${characterId.encodeURLPathPart()}/cartoon"
            ) {
                parameter("consent", consent)
                setBody(MultiPartFormDataContent(formData {
                    append("picture", picture, Headers.build {
                        append(HttpHeaders.ContentType, mimeType?.takeIf { it.startsWith("image/") } ?: "image/jpeg")
                        append(HttpHeaders.ContentDisposition, "filename=\"picture\"")
                    })
                }))
                timeout {
                    requestTimeoutMillis = CARTOON_TIMEOUT_MS
                    socketTimeoutMillis = CARTOON_TIMEOUT_MS
                }
            }
            if (resp.status.isSuccess()) {
                val body = resp.body<CartoonResponse>()
                val portrait = body.portrait?.let(::decodeDataUrl)
                if (portrait == null) CartoonResult.Failed(null)
                else CartoonResult.Ready(portrait, body.thinking?.let(::decodeDataUrl))
            } else {
                val err = runCatching { resp.body<ErrorResponse>() }.getOrNull()
                TamixaLog.w("PlayTheStory", "Play-as-me failed story=$storyId character=$characterId HTTP ${resp.status.value} code=${err?.code}")
                if (err?.code == "PLAY_AS_ME_CONSENT_REQUIRED") CartoonResult.ConsentRequired else CartoonResult.Failed(err?.message)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            TamixaLog.w("PlayTheStory", "Play-as-me request failed story=$storyId character=$characterId", e)
            CartoonResult.Failed(null)
        }

    @OptIn(ExperimentalEncodingApi::class)
    private fun decodeDataUrl(dataUrl: String): ByteArray? =
        runCatching { Base64.decode(dataUrl.substringAfter("base64,")) }.getOrNull()

    companion object {
        /** Consent type the backend checks on the cartoon upload. */
        const val PLAY_AS_ME_CONSENT = "play_as_me_picture"
        private const val CARTOON_TIMEOUT_MS = 150_000L
    }
}
