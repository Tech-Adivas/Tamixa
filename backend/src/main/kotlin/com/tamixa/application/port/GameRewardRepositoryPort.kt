package com.tamixa.application.port

import com.tamixa.domain.reward.GameLevelProgress
import com.tamixa.domain.reward.GameRewardTransaction
import com.tamixa.domain.reward.RewardBalance
import java.time.Instant

interface GameRewardRepositoryPort {
    fun findProgress(parentId: Long, game: String, levelKey: String): GameLevelProgress?
    fun findProgress(parentId: Long, game: String): List<GameLevelProgress>
    fun saveProgress(progress: GameLevelProgress): GameLevelProgress

    fun findTransaction(parentId: Long, requestId: String): GameRewardTransaction?
    /** Throws [org.springframework.dao.DataIntegrityViolationException] when [GameRewardTransaction.requestId] was already used. */
    fun saveTransaction(tx: GameRewardTransaction): GameRewardTransaction
    fun balance(parentId: Long): RewardBalance

    /** Levels finished at least once, per game id. */
    fun completedLevelsByGame(parentId: Long): Map<String, Int>

    fun achievements(parentId: Long): Map<String, Instant>
    /** Inserts when missing; true when it was new. */
    fun addAchievement(parentId: Long, type: String): Boolean
}
