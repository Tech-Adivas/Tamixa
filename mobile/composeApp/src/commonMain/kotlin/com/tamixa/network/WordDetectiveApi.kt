package com.tamixa.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.timeout
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable

@Serializable
data class WordPronunciationRequest(val text: String, val language: String)

@Serializable
data class WordPronunciation(val text: String, val language: String, val audioUrl: String, val cached: Boolean = false)

/** Word Detective: spoken pronunciation of a word in the session language (generated once, then cached). */
class WordDetectiveApi(private val client: HttpClient) {
    private val cache = mutableMapOf<String, String>()

    /** Playable URL, or null when pronunciation isn't available right now (the game works without sound). */
    suspend fun pronunciationUrl(text: String, language: String): String? {
        val key = "$language|$text"
        cache[key]?.let { return it }
        return try {
            val response = client.post("${ApiConfig.API_VERSION}/word-detective/pronunciations") {
                contentType(ContentType.Application.Json)
                setBody(WordPronunciationRequest(text, language))
                timeout {
                    requestTimeoutMillis = 30_000
                    socketTimeoutMillis = 30_000
                }
            }
            if (!response.status.isSuccess()) return null
            response.body<WordPronunciation>().audioUrl.also { cache[key] = it }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            println("WordDetective: pronunciation unavailable (${e::class.simpleName})")
            null
        }
    }
}
