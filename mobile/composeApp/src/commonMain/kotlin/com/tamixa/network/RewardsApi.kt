package com.tamixa.network

import com.tamixa.domain.GameCompletionRequest
import com.tamixa.domain.GameCompletionResponse
import com.tamixa.domain.GameLevelResult
import com.tamixa.domain.RewardSummary
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess

/** The server refused a completion (unknown game / level): retrying will not help. */
class RewardRejectedException(val status: Int, message: String) : Exception(message)

/** Shared Tamixa rewards (stars, coins, achievements) for all games. */
class RewardsApi(private val client: HttpClient) : com.tamixa.game.rewards.RewardsGateway {

    /** Records a finished level; the server decides and returns the confirmed reward and new balance. */
    override suspend fun reportCompletion(request: GameCompletionRequest): GameCompletionResponse {
        val response = client.post("${ApiConfig.API_VERSION}/rewards/game-completions") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (response.status.value in 400..499 && response.status.value != 401 && response.status.value != 429) {
            val message = runCatching { response.body<ApiErrorResponse>().message }.getOrNull()
            throw RewardRejectedException(response.status.value, message ?: "Rejected (${response.status.value})")
        }
        if (!response.status.isSuccess()) throw IllegalStateException("Rewards unavailable (${response.status.value})")
        return response.body()
    }

    override suspend fun summary(): RewardSummary = client.get("${ApiConfig.API_VERSION}/rewards/me").requireBodyOrThrow()

    suspend fun levels(game: String): List<GameLevelResult> =
        client.get("${ApiConfig.API_VERSION}/rewards/me/levels") { parameter("game", game) }.requireBodyOrThrow()
}
