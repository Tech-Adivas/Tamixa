package com.tamixa.application.reward

import com.tamixa.application.port.GameRewardRepositoryPort
import com.tamixa.application.port.RhymeRepositoryPort
import com.tamixa.application.worddetective.WordPronunciationService
import com.tamixa.domain.reward.GameAchievementType
import com.tamixa.domain.reward.GameLevelProgress
import com.tamixa.domain.reward.GameRewardTransaction
import com.tamixa.domain.reward.RewardBalance
import com.tamixa.domain.reward.RewardReason
import com.tamixa.domain.rhyme.Rhyme
import com.tamixa.domain.rhyme.RhymeCopyrightStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant

/** In-memory ledger with the same uniqueness rules as the database. */
private class FakeRewards : GameRewardRepositoryPort {
    val progress = mutableMapOf<Triple<Long, String, String>, GameLevelProgress>()
    val txs = mutableListOf<GameRewardTransaction>()
    val achievements = mutableMapOf<Pair<Long, String>, Instant>()

    override fun findProgress(parentId: Long, game: String, levelKey: String) = progress[Triple(parentId, game, levelKey)]
    override fun findProgress(parentId: Long, game: String) = progress.values.filter { it.parentId == parentId && it.game == game }
    override fun saveProgress(progress: GameLevelProgress): GameLevelProgress {
        this.progress[Triple(progress.parentId, progress.game, progress.levelKey)] = progress
        return progress
    }
    override fun findTransaction(parentId: Long, requestId: String) = txs.firstOrNull { it.parentId == parentId && it.requestId == requestId }
    override fun saveTransaction(tx: GameRewardTransaction): GameRewardTransaction {
        check(findTransaction(tx.parentId, tx.requestId) == null) { "duplicate request" }
        txs += tx
        return tx
    }
    override fun balance(parentId: Long) = txs.filter { it.parentId == parentId }.let { l -> RewardBalance(l.sumOf { it.stars }, l.sumOf { it.coins }) }
    override fun completedLevelsByGame(parentId: Long) =
        progress.values.filter { it.parentId == parentId && it.completions > 0 }.groupingBy { it.game }.eachCount()
    override fun achievements(parentId: Long) = achievements.filterKeys { it.first == parentId }.mapKeys { it.key.second }
    override fun addAchievement(parentId: Long, type: String): Boolean {
        if (achievements.containsKey(parentId to type)) return false
        achievements[parentId to type] = Instant.now()
        return true
    }
}

private class Rhymes(vararg published: Long) : RhymeRepositoryPort {
    private val ids = published.toSet()
    override fun save(rhyme: Rhyme) = rhyme
    override fun findById(id: Long) = Rhyme(
        id = id, title = "R", slug = "r$id", lyrics = "a", copyrightStatus = RhymeCopyrightStatus.ORIGINAL, copyrightSource = "x",
        isPublished = id in ids,
    )
    override fun findBySlug(slug: String) = null
    override fun findAll() = emptyList<Rhyme>()
    override fun findPublished() = emptyList<Rhyme>()
    override fun deleteById(id: Long) {}
}

class GameRewardServiceTest {
    private val repo = FakeRewards()
    private val service = GameRewardService(repo, Rhymes(5))
    private var n = 0
    private fun req() = "req-${n++}-abcdef"

    @Test
    fun `first completion pays coins and its stars`() {
        val r = service.recordCompletion(1, "memory-match", "level-1", 2, req())
        assertTrue(r.firstCompletion)
        assertEquals(RewardReason.FIRST_COMPLETION, r.reason)
        assertEquals(2, r.starsEarned)
        assertEquals(GameRewardService.FIRST_COMPLETION_COINS + 2 * GameRewardService.COINS_PER_NEW_STAR, r.coinsEarned)
        assertEquals(RewardBalance(2, r.coinsEarned), r.balance)
    }

    @Test
    fun `replaying without improving pays nothing and improving pays only the new stars`() {
        service.recordCompletion(1, "tangram", "level-3", 2, req())
        val replay = service.recordCompletion(1, "tangram", "level-3", 1, req())
        assertEquals(RewardReason.REPLAY, replay.reason)
        assertEquals(0, replay.starsEarned)
        assertEquals(0, replay.coinsEarned)
        assertEquals(2, replay.bestStars)
        val better = service.recordCompletion(1, "tangram", "level-3", 3, req())
        assertEquals(RewardReason.IMPROVED, better.reason)
        assertEquals(1, better.starsEarned)
        assertEquals(GameRewardService.COINS_PER_NEW_STAR, better.coinsEarned)
        assertEquals(3, better.balance.stars, "star balance = best stars per level")
    }

    @Test
    fun `a retried request is recorded once`() {
        val id = req()
        val first = service.recordCompletion(1, "word-detective", "ta:animals:1", 3, id)
        val retry = service.recordCompletion(1, "word-detective", "ta:animals:1", 3, id)
        assertTrue(retry.duplicate)
        assertEquals(first.coinsEarned, retry.coinsEarned)
        assertEquals(first.balance, retry.balance, "no second payment")
        assertEquals(1, repo.txs.size)
    }

    @Test
    fun `all games share one balance per account`() {
        service.recordCompletion(1, "memory-match", "level-1", 1, req())
        service.recordCompletion(1, "tangram", "level-1", 1, req())
        service.recordCompletion(1, "rhyme-catcher", "rhyme-5", 1, req())
        service.recordCompletion(1, "kindora", "level-1", 1, req())
        service.recordCompletion(1, "abacus-speed-maths", "level-1", 1, req())
        val last = service.recordCompletion(1, "word-detective", "en:fruits:2", 1, req())
        assertEquals(6, last.balance.stars)
        assertEquals(6 * (GameRewardService.FIRST_COMPLETION_COINS + GameRewardService.COINS_PER_NEW_STAR), last.balance.coins)
        assertTrue(GameAchievementType.ALL_GAMES in last.newAchievements)
        assertEquals(RewardBalance(0, 0), service.summary(2).balance, "other accounts are separate")
    }

    @Test
    fun `kindora pays once per level for levels 1 to 20`() {
        val first = service.recordCompletion(1, "kindora", "level-20", 3, req())
        assertTrue(first.firstCompletion)
        val replay = service.recordCompletion(1, "kindora", "level-20", 3, req())
        assertEquals(RewardReason.REPLAY, replay.reason)
        assertEquals(0, replay.coinsEarned)
        assertEquals(3, replay.balance.stars)
    }

    @Test
    fun `abacus speed maths pays once per level for levels 1 to 20`() {
        val first = service.recordCompletion(1, "abacus-speed-maths", "level-20", 2, req())
        assertTrue(first.firstCompletion)
        val replay = service.recordCompletion(1, "abacus-speed-maths", "level-20", 2, req())
        assertEquals(RewardReason.REPLAY, replay.reason)
        assertEquals(0, replay.coinsEarned)
        assertEquals(2, replay.balance.stars)
    }

    @Test
    fun `only real levels can earn rewards`() {
        for ((game, key) in listOf(
            "memory-match" to "level-21", "memory-match" to "level-0", "tangram" to "level-61", "tangram" to "bonus",
            "rhyme-catcher" to "rhyme-6", "rhyme-catcher" to "rhyme-x", "word-detective" to "fr:animals:1",
            "word-detective" to "en:dragons:1", "word-detective" to "en:animals:13", "chess" to "level-1",
            "kindora" to "level-0", "kindora" to "level-21", "kindora" to "world-1",
            "abacus-speed-maths" to "level-0", "abacus-speed-maths" to "level-21", "abacus-speed-maths" to "daily",
        )) {
            assertThrows<InvalidGameCompletionException>("$game $key") { service.recordCompletion(1, game, key, 2, req()) }
        }
        assertThrows<InvalidGameCompletionException> { service.recordCompletion(1, "tangram", "level-1", 4, req()) }
        assertThrows<InvalidGameCompletionException> { service.recordCompletion(1, "tangram", "level-1", 0, req()) }
        assertThrows<InvalidGameCompletionException> { service.recordCompletion(1, "tangram", "level-1", 2, "short") }
        assertTrue(repo.txs.isEmpty())
    }

    @Test
    fun `achievements unlock once`() {
        val first = service.recordCompletion(1, "memory-match", "level-1", 3, req())
        assertTrue(GameAchievementType.FIRST_GAME_WIN in first.newAchievements)
        val second = service.recordCompletion(1, "memory-match", "level-2", 3, req())
        assertFalse(GameAchievementType.FIRST_GAME_WIN in second.newAchievements)
        (3..4).forEach { service.recordCompletion(1, "memory-match", "level-$it", 3, req()) }
        val summary = service.summary(1)
        assertEquals(12, summary.balance.stars)
        assertTrue(summary.achievements.first { it.first == GameAchievementType.STAR_COLLECTOR_10 }.second != null)
        assertEquals(4, summary.levelsCompletedByGame["memory-match"])
    }

    @Test
    fun `pronunciation accepts only one short word in the chosen script`() {
        assertEquals("cat", WordPronunciationService.normalizeWord(" CAT ", "en"))
        assertEquals("பூனை", WordPronunciationService.normalizeWord("பூனை", "ta"))
        assertEquals("I have four legs and bark. Who am I?", WordPronunciationService.normalizeWord("I have four legs and bark.  Who am I?", "en"))
        assertEquals("நான் யார்?", WordPronunciationService.normalizeWord("நான் யார்?", "ta"))
        assertThrows<IllegalArgumentException> { WordPronunciationService.normalizeWord("cat <b>dog</b>", "en") }
        assertThrows<IllegalArgumentException> { WordPronunciationService.normalizeWord("நான் cat", "ta") }
        assertThrows<IllegalArgumentException> { WordPronunciationService.normalizeWord("a ".repeat(80), "en") }
        assertThrows<IllegalArgumentException> { WordPronunciationService.normalizeWord("பூனை", "en") }
        assertThrows<IllegalArgumentException> { WordPronunciationService.normalizeWord("cat", "ta") }
        assertThrows<IllegalArgumentException> { WordPronunciationService.normalizeWord("<speak>", "en") }
        assertThrows<IllegalArgumentException> { WordPronunciationService.normalizeWord("x".repeat(30), "en") }
    }
}
