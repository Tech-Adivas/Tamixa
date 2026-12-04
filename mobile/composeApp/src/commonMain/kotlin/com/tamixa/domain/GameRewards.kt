package com.tamixa.domain

import kotlinx.serialization.Serializable

/** Shared Tamixa reward economy: one star / coin balance for every game (server decides rewards). */
@Serializable
data class RewardBalance(val stars: Int = 0, val coins: Int = 0)

@Serializable
data class GameAchievement(
    val type: String,
    val title: String,
    val description: String = "",
    val earned: Boolean = false,
    val earnedAt: String? = null,
)

/** POST /api/v1/rewards/game-completions */
@Serializable
data class GameCompletionRequest(val game: String, val levelKey: String, val stars: Int, val requestId: String)

@Serializable
data class GameCompletionResponse(
    val game: String,
    val levelKey: String,
    val starsEarned: Int = 0,
    val coinsEarned: Int = 0,
    /** FIRST_COMPLETION | IMPROVED | REPLAY */
    val reason: String = "REPLAY",
    val bestStars: Int = 0,
    val firstCompletion: Boolean = false,
    val balance: RewardBalance = RewardBalance(),
    val newAchievements: List<GameAchievement> = emptyList(),
    val duplicate: Boolean = false,
)

/** GET /api/v1/rewards/me */
@Serializable
data class RewardSummary(
    val balance: RewardBalance = RewardBalance(),
    val levelsCompletedByGame: Map<String, Int> = emptyMap(),
    val achievements: List<GameAchievement> = emptyList(),
)

/** GET /api/v1/rewards/me/levels?game=… */
@Serializable
data class GameLevelResult(val levelKey: String, val bestStars: Int = 0, val completions: Int = 0, val lastCompletedAt: String? = null)
