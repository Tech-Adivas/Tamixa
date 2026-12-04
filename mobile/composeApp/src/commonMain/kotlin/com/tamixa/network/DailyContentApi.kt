package com.tamixa.network

import com.tamixa.domain.DailyAudio
import com.tamixa.domain.DailyFavoriteRequest
import com.tamixa.domain.DailyItem
import com.tamixa.domain.DailyItemProgress
import com.tamixa.domain.DailyPackage
import com.tamixa.domain.DailyProgressRequest
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

/** Narrating a daily item the first time takes a few seconds (later requests are cached). */
internal const val DAILY_AUDIO_TIMEOUT_MS = 60_000L

/** Fun & Learn → Today. All content comes from the server, generated once per day. */
class DailyContentApi(private val client: HttpClient) {

    suspend fun today(): DailyPackage = client.get("${ApiConfig.API_VERSION}/daily-content").requireBodyOrThrow()

    suspend fun item(id: Long): DailyItem = client.get("${ApiConfig.API_VERSION}/daily-content/items/$id").requireBodyOrThrow()

    suspend fun progress(id: Long, request: DailyProgressRequest): DailyItemProgress =
        client.post("${ApiConfig.API_VERSION}/daily-content/items/$id/progress") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.requireBodyOrThrow()

    suspend fun favorite(id: Long, favorite: Boolean) {
        val response = client.put("${ApiConfig.API_VERSION}/daily-content/items/$id/favorite") {
            contentType(ContentType.Application.Json)
            setBody(DailyFavoriteRequest(favorite))
        }
        if (response.status.value !in 200..299) response.requireBodyOrThrow<Unit>()
    }

    /** part = main | couplet | explanation; language = ta | en. */
    suspend fun audio(id: Long, language: String, part: String = "main"): DailyAudio =
        client.post("${ApiConfig.API_VERSION}/daily-content/items/$id/audio") {
            parameter("language", language)
            parameter("part", part)
            timeout {
                requestTimeoutMillis = DAILY_AUDIO_TIMEOUT_MS
                socketTimeoutMillis = DAILY_AUDIO_TIMEOUT_MS
            }
        }.requireBodyOrThrow()
}
