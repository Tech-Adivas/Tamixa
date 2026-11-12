package com.tamixa.game.rewards

import com.tamixa.domain.GameCompletionRequest
import com.tamixa.domain.GameCompletionResponse
import com.tamixa.domain.RewardBalance
import com.tamixa.domain.RewardSummary
import com.tamixa.game.tangram.FakeTangramPreferences
import com.tamixa.network.RewardRejectedException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Fake server: pays once per request id, like the real ledger. */
private class FakeGateway : RewardsGateway {
    var online = true
    var reject = false
    val seen = mutableListOf<GameCompletionRequest>()
    var balance = RewardBalance(0, 0)
    private val paid = mutableSetOf<String>()

    override suspend fun reportCompletion(request: GameCompletionRequest): GameCompletionResponse {
        if (!online) throw IllegalStateException("offline")
        if (reject) throw RewardRejectedException(400, "Unknown level")
        seen += request
        val first = paid.add(request.requestId)
        if (first) balance = RewardBalance(balance.stars + request.stars, balance.coins + 10)
        return GameCompletionResponse(
            game = request.game, levelKey = request.levelKey, starsEarned = if (first) request.stars else 0,
            coinsEarned = if (first) 10 else 0, balance = balance, duplicate = !first,
        )
    }

    override suspend fun summary() = RewardSummary(balance = balance)
}

class TamixaRewardRepositoryTest {
    @Test
    fun confirmedRewardsUpdateTheSharedBalance() = runTest {
        val gateway = FakeGateway()
        val repo = TamixaRewardRepository(gateway, FakeTangramPreferences())
        val outcome = repo.reportCompletion(TamixaGames.WORD_DETECTIVE, "ta:animals:1", 3)
        val confirmed = assertIs<RewardOutcome.Confirmed>(outcome)
        assertEquals(3, confirmed.result.starsEarned)
        assertEquals(RewardBalance(3, 10), repo.balance.value)
        repo.reportCompletion(TamixaGames.MEMORY_MATCH, "level-1", 2)
        assertEquals(RewardBalance(5, 20), repo.balance.value, "every game adds to the same balance")
    }

    @Test
    fun offlineCompletionsAreQueuedAndSentOnceLater() = runTest {
        val gateway = FakeGateway().apply { online = false }
        val prefs = FakeTangramPreferences()
        val repo = TamixaRewardRepository(gateway, prefs)
        assertIs<RewardOutcome.Pending>(repo.reportCompletion(TamixaGames.TANGRAM, "level-4", 2))
        assertTrue(prefs.pendingRewards.contains("level-4"))
        assertEquals(null, repo.balance.value, "nothing shown as earned before the server confirms")
        gateway.online = true
        repo.refresh()
        repo.refresh()
        assertEquals(1, gateway.seen.size, "sent exactly once")
        assertEquals(RewardBalance(2, 10), repo.balance.value)
        assertEquals("[]", prefs.pendingRewards)
    }

    @Test
    fun rejectedCompletionsAreNotRetried() = runTest {
        val gateway = FakeGateway().apply { reject = true }
        val prefs = FakeTangramPreferences()
        val repo = TamixaRewardRepository(gateway, prefs)
        assertIs<RewardOutcome.Rejected>(repo.reportCompletion(TamixaGames.TANGRAM, "level-99", 2))
        assertEquals("", prefs.pendingRewards)
    }

    @Test
    fun requestIdsAreUniqueAndServerSafe() {
        val ids = (1..200).map { TamixaRewardRepository.newRequestId() }.toSet()
        assertEquals(200, ids.size)
        assertTrue(ids.all { Regex("^[A-Za-z0-9_-]{8,80}$").matches(it) })
    }
}
