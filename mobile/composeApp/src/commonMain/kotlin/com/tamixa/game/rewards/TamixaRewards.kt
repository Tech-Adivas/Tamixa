package com.tamixa.game.rewards

import com.tamixa.application.port.PreferencesPort
import com.tamixa.domain.GameCompletionRequest
import com.tamixa.domain.GameCompletionResponse
import com.tamixa.domain.RewardBalance
import com.tamixa.domain.RewardSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.random.Random

/** Game ids of the shared reward economy (must match the server's TamixaGame ids). */
object TamixaGames {
    const val MEMORY_MATCH = "memory-match"
    const val TANGRAM = "tangram"
    const val RHYME_CATCHER = "rhyme-catcher"
    const val WORD_DETECTIVE = "word-detective"
    /** Kindora: Bot's Better World; level key "level-<1..20>". */
    const val KINDORA = "kindora"
    /** Abacus Speed Maths; level key "level-<1..20>". */
    const val ABACUS_SPEED_MATHS = "abacus-speed-maths"
    /** Daily Discovery quizzes; level key "item-<daily item id>". */
    const val DAILY_DISCOVERY = "daily-discovery"
}

/** Server side of the shared rewards (implemented by [com.tamixa.network.RewardsApi]). */
interface RewardsGateway {
    suspend fun reportCompletion(request: GameCompletionRequest): GameCompletionResponse
    suspend fun summary(): RewardSummary
}

/** What a game shows after reporting a finished level. */
sealed interface RewardOutcome {
    /** The server confirmed and recorded the reward. */
    data class Confirmed(val result: GameCompletionResponse) : RewardOutcome

    /** Offline / server busy: kept on the device and sent later; nothing is shown as earned yet. */
    data object Pending : RewardOutcome

    /** The server rejected the completion (not a real level); nothing will be earned. */
    data object Rejected : RewardOutcome
}

/**
 * The one Tamixa reward economy on the app side, used by every game.
 *
 * Games call [reportCompletion] with their level id and the stars they computed for that play; the server decides
 * the actual stars / coins and keeps the single family balance. Every report carries a unique request id; when the
 * network fails it is queued on the device and re-sent later with the same id, so it is never paid twice. Rewards
 * are only shown once the server has confirmed them.
 */
class TamixaRewardRepository(
    private val gateway: RewardsGateway,
    private val preferences: PreferencesPort,
) {
    private val _balance = MutableStateFlow<RewardBalance?>(null)
    /** Confirmed account balance (null until loaded). */
    val balance: StateFlow<RewardBalance?> = _balance.asStateFlow()
    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    /** Loads the balance and re-sends queued completions. Safe to call often. */
    suspend fun refresh() {
        flushPending()
        runCatching { gateway.summary() }
            .onSuccess { _balance.value = it.balance }
            .onFailure { if (it is CancellationException) throw it }
    }

    suspend fun reportCompletion(game: String, levelKey: String, stars: Int): RewardOutcome {
        val request = GameCompletionRequest(game, levelKey, stars.coerceIn(1, 3), newRequestId())
        return send(request, queueOnFailure = true)
    }

    private suspend fun send(request: GameCompletionRequest, queueOnFailure: Boolean): RewardOutcome =
        try {
            val result = gateway.reportCompletion(request)
            _balance.value = result.balance
            RewardOutcome.Confirmed(result)
        } catch (e: CancellationException) {
            // The screen closed mid-request: keep it so it is sent (once) next time.
            if (queueOnFailure) withContext(NonCancellable) { enqueue(request) }
            throw e
        } catch (e: com.tamixa.network.RewardRejectedException) {
            println("TamixaRewards: completion rejected (${e.status}) game=${request.game}")
            RewardOutcome.Rejected
        } catch (e: Exception) {
            println("TamixaRewards: completion queued (${e::class.simpleName}) game=${request.game}")
            if (queueOnFailure) enqueue(request)
            RewardOutcome.Pending
        }

    private suspend fun enqueue(request: GameCompletionRequest) = mutex.withLock {
        val pending = readPending()
        if (pending.none { it.requestId == request.requestId }) writePending((pending + request).takeLast(MAX_PENDING))
    }

    private suspend fun flushPending() {
        val pending = mutex.withLock { readPending() }
        if (pending.isEmpty()) return
        val done = mutableSetOf<String>()
        for (request in pending) {
            when (send(request, queueOnFailure = false)) {
                is RewardOutcome.Confirmed, RewardOutcome.Rejected -> done += request.requestId
                RewardOutcome.Pending -> break // still offline; try again next time
            }
        }
        if (done.isNotEmpty()) mutex.withLock { writePending(readPending().filter { it.requestId !in done }) }
    }

    private suspend fun readPending(): List<GameCompletionRequest> =
        runCatching { preferences.getPendingRewardEvents() }.getOrDefault("").takeIf { it.isNotBlank() }
            ?.let { raw -> runCatching { json.decodeFromString(ListSerializer(GameCompletionRequest.serializer()), raw) }.getOrNull() }
            .orEmpty()

    private suspend fun writePending(list: List<GameCompletionRequest>) {
        runCatching { preferences.setPendingRewardEvents(json.encodeToString(ListSerializer(GameCompletionRequest.serializer()), list)) }
            .onFailure { println("TamixaRewards: could not save pending completions (${it::class.simpleName})") }
    }

    companion object {
        private const val MAX_PENDING = 50

        fun newRequestId(): String {
            val time = com.tamixa.platform.currentTimeMillis().toString(36)
            val rand = (0 until 12).map { ALPHABET[Random.nextInt(ALPHABET.length)] }.joinToString("")
            return "g-$time-$rand"
        }

        private const val ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789"
    }
}
