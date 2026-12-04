package com.tamixa.api.reward

import com.tamixa.api.ApiVersion
import com.tamixa.application.port.ParentRepositoryPort
import com.tamixa.application.reward.GameCompletionResult
import com.tamixa.application.reward.GameRewardService
import com.tamixa.domain.reward.RewardBalance
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.Instant

data class GameCompletionRequest(
    /** memory-match | tangram | rhyme-catcher | word-detective */
    val game: String = "",
    /** The game's level id, e.g. "level-4", "rhyme-12", "ta:animals:3". */
    val levelKey: String = "",
    /** The game's own result for this play, 1–3. */
    val stars: Int = 0,
    /** Client-generated id of this completion; retries reuse it so rewards are never paid twice. */
    val requestId: String = "",
)

data class RewardBalanceResponse(val stars: Int, val coins: Int)

data class GameAchievementResponse(
    val type: String,
    val title: String,
    val description: String,
    val earned: Boolean,
    val earnedAt: Instant?,
)

data class GameCompletionResponse(
    val game: String,
    val levelKey: String,
    val starsEarned: Int,
    val coinsEarned: Int,
    /** FIRST_COMPLETION | IMPROVED | REPLAY */
    val reason: String,
    val bestStars: Int,
    val firstCompletion: Boolean,
    val balance: RewardBalanceResponse,
    val newAchievements: List<GameAchievementResponse>,
    val duplicate: Boolean,
)

data class RewardSummaryResponse(
    val balance: RewardBalanceResponse,
    val levelsCompletedByGame: Map<String, Int>,
    val achievements: List<GameAchievementResponse>,
)

data class GameLevelResponse(val levelKey: String, val bestStars: Int, val completions: Int, val lastCompletedAt: Instant?)

private fun RewardBalance.toResponse() = RewardBalanceResponse(stars, coins)

/**
 * Shared Tamixa rewards for all games. Games report completions; the server decides stars / coins and keeps one
 * balance per family account (see [GameRewardService]).
 */
@RestController
@RequestMapping("${ApiVersion.V1}/rewards")
@PreAuthorize("hasRole('PARENT')")
class GameRewardController(
    private val rewardService: GameRewardService,
    private val parentRepository: ParentRepositoryPort,
) {
    @PostMapping("/game-completions")
    fun complete(@RequestBody body: GameCompletionRequest): GameCompletionResponse {
        val parentId = currentParentId()
        val result = try {
            rewardService.recordCompletion(parentId, body.game, body.levelKey, body.stars, body.requestId)
        } catch (e: DataIntegrityViolationException) {
            // Two identical requests raced; the other one recorded it — answer with that record.
            rewardService.recordCompletion(parentId, body.game, body.levelKey, body.stars, body.requestId)
        }
        return result.toResponse()
    }

    @GetMapping("/me")
    fun me(): RewardSummaryResponse {
        val s = rewardService.summary(currentParentId())
        return RewardSummaryResponse(
            balance = s.balance.toResponse(),
            levelsCompletedByGame = s.levelsCompletedByGame,
            achievements = s.achievements.map { (type, at) -> GameAchievementResponse(type.name, type.title, type.description, at != null, at) },
        )
    }

    /** Best result per level of one game (lets a game unlock levels on any of the family's devices). */
    @GetMapping("/me/levels")
    fun levels(@RequestParam game: String): List<GameLevelResponse> =
        rewardService.levels(currentParentId(), game).map { GameLevelResponse(it.levelKey, it.bestStars, it.completions, it.lastCompletedAt) }

    private fun currentParentId(): Long {
        val email = SecurityContextHolder.getContext().authentication?.name
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not signed in")
        return parentRepository.findByEmail(email)?.id
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not signed in")
    }

    private fun GameCompletionResult.toResponse() = GameCompletionResponse(
        game, levelKey, starsEarned, coinsEarned, reason.name, bestStars, firstCompletion, balance.toResponse(),
        newAchievements.map { GameAchievementResponse(it.name, it.title, it.description, true, Instant.now()) },
        duplicate,
    )
}
