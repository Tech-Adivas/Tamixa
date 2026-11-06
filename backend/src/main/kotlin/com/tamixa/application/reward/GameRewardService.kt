package com.tamixa.application.reward

import com.tamixa.application.port.GameRewardRepositoryPort
import com.tamixa.application.port.RhymeRepositoryPort
import com.tamixa.domain.reward.GameAchievementType
import com.tamixa.domain.reward.GameLevelProgress
import com.tamixa.domain.reward.GameRewardTransaction
import com.tamixa.domain.reward.RewardBalance
import com.tamixa.domain.reward.RewardReason
import com.tamixa.domain.reward.TamixaGame
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/** The level does not exist in that game (or the request is malformed). */
class InvalidGameCompletionException(message: String) : RuntimeException(message)

data class GameCompletionResult(
    val game: String,
    val levelKey: String,
    /** Stars added to the balance by this completion (only improvements count). */
    val starsEarned: Int,
    val coinsEarned: Int,
    val reason: RewardReason,
    val bestStars: Int,
    val firstCompletion: Boolean,
    val balance: RewardBalance,
    val newAchievements: List<GameAchievementType>,
    /** True when this request id was already recorded (a retry): nothing new was paid. */
    val duplicate: Boolean,
)

data class RewardSummary(
    val balance: RewardBalance,
    val levelsCompletedByGame: Map<String, Int>,
    val achievements: List<Pair<GameAchievementType, Instant?>>,
)

/**
 * The single Tamixa reward economy shared by every game.
 *
 * Games report "level finished with N stars"; this service decides what that is worth and records it:
 * - stars: the account's best stars per level (max 3), so the star balance is the sum of best results;
 * - coins: [FIRST_COMPLETION_COINS] the first time a level is finished, plus [COINS_PER_NEW_STAR] for every new best
 *   star; replaying without improving pays nothing, so rewards can't be farmed;
 * - every completion carries a client request id and is recorded once (retries are idempotent);
 * - level keys are validated per game, so only real levels can earn anything.
 */
@Service
class GameRewardService(
    private val repository: GameRewardRepositoryPort,
    private val rhymes: RhymeRepositoryPort,
    /** Daily Discovery quizzes (riddle, brain teaser, word and proverb quiz) earn rewards in the same wallet. */
    private val dailyItems: com.tamixa.application.port.DailyContentRepositoryPort? = null,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun recordCompletion(parentId: Long, gameId: String, levelKey: String, stars: Int, requestId: String): GameCompletionResult {
        val game = TamixaGame.fromId(gameId) ?: throw InvalidGameCompletionException("Unknown game")
        val key = levelKey.trim().lowercase()
        val request = requestId.trim()
        if (!REQUEST_ID.matches(request)) throw InvalidGameCompletionException("Invalid request id")
        if (stars !in 1..3) throw InvalidGameCompletionException("Stars must be 1 to 3")
        validateLevel(game, key)

        repository.findTransaction(parentId, request)?.let { previous ->
            val progress = repository.findProgress(parentId, game.id, key)
            return GameCompletionResult(
                game.id, key, previous.stars, previous.coins, previous.reason, progress?.bestStars ?: stars,
                firstCompletion = previous.reason == RewardReason.FIRST_COMPLETION,
                balance = repository.balance(parentId), newAchievements = emptyList(), duplicate = true,
            )
        }

        val now = Instant.now()
        val old = repository.findProgress(parentId, game.id, key)
        val first = old == null || old.completions == 0
        val previousBest = old?.bestStars ?: 0
        val newBest = maxOf(previousBest, stars)
        val starsEarned = newBest - previousBest
        val coins = (if (first) FIRST_COMPLETION_COINS else 0) + starsEarned * COINS_PER_NEW_STAR
        val reason = when {
            first -> RewardReason.FIRST_COMPLETION
            starsEarned > 0 -> RewardReason.IMPROVED
            else -> RewardReason.REPLAY
        }
        repository.saveTransaction(
            GameRewardTransaction(parentId = parentId, game = game.id, levelKey = key, requestId = request, stars = starsEarned, coins = coins, reason = reason, createdAt = now),
        )
        repository.saveProgress(
            (old ?: GameLevelProgress(parentId = parentId, game = game.id, levelKey = key)).copy(
                bestStars = newBest,
                completions = (old?.completions ?: 0) + 1,
                firstCompletedAt = old?.firstCompletedAt ?: now,
                lastCompletedAt = now,
            ),
        )
        val balance = repository.balance(parentId)
        val newAchievements = awardAchievements(parentId, balance)
        log.info(
            "Game completion parentId={} game={} level={} stars={} best={} earnedStars={} coins={} reason={} newAchievements={}",
            parentId, game.id, key, stars, newBest, starsEarned, coins, reason, newAchievements.size,
        )
        return GameCompletionResult(game.id, key, starsEarned, coins, reason, newBest, first, balance, newAchievements, duplicate = false)
    }

    @Transactional(readOnly = true)
    fun summary(parentId: Long): RewardSummary {
        val earned = repository.achievements(parentId)
        return RewardSummary(
            balance = repository.balance(parentId),
            levelsCompletedByGame = repository.completedLevelsByGame(parentId),
            achievements = GameAchievementType.entries.map { it to earned[it.name] },
        )
    }

    @Transactional(readOnly = true)
    fun levels(parentId: Long, gameId: String): List<GameLevelProgress> {
        val game = TamixaGame.fromId(gameId) ?: throw InvalidGameCompletionException("Unknown game")
        return repository.findProgress(parentId, game.id)
    }

    private fun awardAchievements(parentId: Long, balance: RewardBalance): List<GameAchievementType> {
        val levelsByGame = repository.completedLevelsByGame(parentId)
        val levels = levelsByGame.values.sum()
        val due = buildList {
            if (levels >= 1) add(GameAchievementType.FIRST_GAME_WIN)
            if (balance.stars >= 10) add(GameAchievementType.STAR_COLLECTOR_10)
            if (balance.stars >= 50) add(GameAchievementType.STAR_COLLECTOR_50)
            if (balance.stars >= 150) add(GameAchievementType.STAR_COLLECTOR_150)
            if (levels >= 25) add(GameAchievementType.LEVELS_25)
            if (levels >= 100) add(GameAchievementType.LEVELS_100)
            // "Every game" means the puzzle games; Daily Discovery is a daily activity, not a game to finish.
            if (TamixaGame.entries.filter { it != TamixaGame.DAILY_DISCOVERY }.all { (levelsByGame[it.id] ?: 0) > 0 }) add(GameAchievementType.ALL_GAMES)
        }
        return due.filter { repository.addAchievement(parentId, it.name) }
    }

    /** Only real levels earn rewards. */
    private fun validateLevel(game: TamixaGame, key: String) {
        val ok = when (game) {
            TamixaGame.MEMORY_MATCH -> levelNumber(key)?.let { it in 1..MEMORY_MATCH_LEVELS } == true
            TamixaGame.TANGRAM -> levelNumber(key)?.let { it in 1..TANGRAM_LEVELS } == true
            TamixaGame.KINDORA -> levelNumber(key)?.let { it in 1..KINDORA_LEVELS } == true
            TamixaGame.ABACUS_SPEED_MATHS -> levelNumber(key)?.let { it in 1..ABACUS_LEVELS } == true
            TamixaGame.RHYME_CATCHER -> key.removePrefix("rhyme-").toLongOrNull()
                ?.takeIf { key.startsWith("rhyme-") }
                ?.let { id -> rhymes.findById(id)?.isPublished == true } == true
            TamixaGame.DAILY_DISCOVERY -> key.removePrefix("item-").toLongOrNull()
                ?.takeIf { key.startsWith("item-") }
                ?.let { id -> dailyItems?.findById(id) }
                ?.let { it.status == com.tamixa.domain.daily.DailyItemStatus.PUBLISHED && it.category in DAILY_REWARD_CATEGORIES } == true
            TamixaGame.WORD_DETECTIVE -> {
                val parts = key.split(':')
                parts.size == 3 && parts[0] in WORD_DETECTIVE_LANGUAGES && parts[1] in WORD_DETECTIVE_CATEGORIES &&
                    parts[2].toIntOrNull()?.let { it in 1..WORD_DETECTIVE_LEVELS } == true
            }
        }
        if (!ok) throw InvalidGameCompletionException("Unknown level")
    }

    private fun levelNumber(key: String): Int? = if (key.startsWith("level-")) key.removePrefix("level-").toIntOrNull() else null

    companion object {
        const val FIRST_COMPLETION_COINS = 10
        const val COINS_PER_NEW_STAR = 5

        /** Level catalogues of the games (kept in sync with the app; see each game's level data). */
        val DAILY_REWARD_CATEGORIES = setOf(
            com.tamixa.domain.daily.DailyCategory.RIDDLE,
            com.tamixa.domain.daily.DailyCategory.BRAIN_TEASER,
            com.tamixa.domain.daily.DailyCategory.WORD_OF_THE_DAY,
            com.tamixa.domain.daily.DailyCategory.PROVERB,
        )
        const val MEMORY_MATCH_LEVELS = 20
        const val TANGRAM_LEVELS = 60
        /** Kindora: Bot's Better World — 5 worlds × 4 levels. */
        const val KINDORA_LEVELS = 20
        /** Abacus Speed Maths — 4 operations × 5 levels. */
        const val ABACUS_LEVELS = 20
        const val WORD_DETECTIVE_LEVELS = 12
        val WORD_DETECTIVE_LANGUAGES = setOf("en", "ta")
        val WORD_DETECTIVE_CATEGORIES = setOf(
            "animals", "fruits", "birds", "ocean", "vehicles", "food", "nature", "body", "objects", "space",
        )

        private val REQUEST_ID = Regex("^[A-Za-z0-9_-]{8,80}$")
    }
}
