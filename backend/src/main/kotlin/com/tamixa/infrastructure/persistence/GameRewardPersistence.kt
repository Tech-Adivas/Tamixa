package com.tamixa.infrastructure.persistence

import com.tamixa.application.port.GameRewardRepositoryPort
import com.tamixa.domain.reward.GameLevelProgress
import com.tamixa.domain.reward.GameRewardTransaction
import com.tamixa.domain.reward.RewardBalance
import com.tamixa.domain.reward.RewardReason
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Component
import java.time.Instant

@Entity
@Table(name = "game_level_progress")
class GameLevelProgressEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) val id: Long = 0,
    @Column(name = "parent_id", nullable = false) val parentId: Long,
    @Column(nullable = false, length = 40) val game: String,
    @Column(name = "level_key", nullable = false, length = 120) val levelKey: String,
    @Column(name = "best_stars", nullable = false) val bestStars: Int = 0,
    @Column(nullable = false) val completions: Int = 0,
    @Column(name = "first_completed_at") val firstCompletedAt: Instant? = null,
    @Column(name = "last_completed_at") val lastCompletedAt: Instant? = null,
) {
    fun toDomain() = GameLevelProgress(id, parentId, game, levelKey, bestStars, completions, firstCompletedAt, lastCompletedAt)

    companion object {
        fun from(p: GameLevelProgress) =
            GameLevelProgressEntity(p.id, p.parentId, p.game, p.levelKey, p.bestStars, p.completions, p.firstCompletedAt, p.lastCompletedAt)
    }
}

@Entity
@Table(name = "game_reward_transaction")
class GameRewardTransactionEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) val id: Long = 0,
    @Column(name = "parent_id", nullable = false) val parentId: Long,
    @Column(nullable = false, length = 40) val game: String,
    @Column(name = "level_key", nullable = false, length = 120) val levelKey: String,
    @Column(name = "request_id", nullable = false, length = 80) val requestId: String,
    @Column(nullable = false) val stars: Int = 0,
    @Column(nullable = false) val coins: Int = 0,
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) val reason: RewardReason,
    @Column(name = "created_at", nullable = false) val createdAt: Instant = Instant.now(),
) {
    fun toDomain() = GameRewardTransaction(id, parentId, game, levelKey, requestId, stars, coins, reason, createdAt)

    companion object {
        fun from(t: GameRewardTransaction) =
            GameRewardTransactionEntity(t.id, t.parentId, t.game, t.levelKey, t.requestId, t.stars, t.coins, t.reason, t.createdAt)
    }
}

@Entity
@Table(name = "game_achievement")
class GameAchievementEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) val id: Long = 0,
    @Column(name = "parent_id", nullable = false) val parentId: Long,
    @Column(name = "achievement_type", nullable = false, length = 50) val achievementType: String,
    @Column(name = "earned_at", nullable = false) val earnedAt: Instant = Instant.now(),
)

interface GameLevelProgressJpaRepository : JpaRepository<GameLevelProgressEntity, Long> {
    fun findByParentIdAndGameAndLevelKey(parentId: Long, game: String, levelKey: String): GameLevelProgressEntity?
    fun findByParentIdAndGame(parentId: Long, game: String): List<GameLevelProgressEntity>

    @Query("SELECT p.game, COUNT(p) FROM GameLevelProgressEntity p WHERE p.parentId = :parentId AND p.completions > 0 GROUP BY p.game")
    fun countCompletedByGame(@Param("parentId") parentId: Long): List<Array<Any>>
}

interface GameRewardTransactionJpaRepository : JpaRepository<GameRewardTransactionEntity, Long> {
    fun findByParentIdAndRequestId(parentId: Long, requestId: String): GameRewardTransactionEntity?

    @Query("SELECT COALESCE(SUM(t.stars), 0), COALESCE(SUM(t.coins), 0) FROM GameRewardTransactionEntity t WHERE t.parentId = :parentId")
    fun sums(@Param("parentId") parentId: Long): List<Array<Any>>
}

interface GameAchievementJpaRepository : JpaRepository<GameAchievementEntity, Long> {
    fun findByParentId(parentId: Long): List<GameAchievementEntity>
    fun existsByParentIdAndAchievementType(parentId: Long, achievementType: String): Boolean
}

@Component
class GameRewardRepositoryAdapter(
    private val progress: GameLevelProgressJpaRepository,
    private val transactions: GameRewardTransactionJpaRepository,
    private val achievementsJpa: GameAchievementJpaRepository,
) : GameRewardRepositoryPort {
    override fun findProgress(parentId: Long, game: String, levelKey: String): GameLevelProgress? =
        progress.findByParentIdAndGameAndLevelKey(parentId, game, levelKey)?.toDomain()

    override fun findProgress(parentId: Long, game: String): List<GameLevelProgress> =
        progress.findByParentIdAndGame(parentId, game).map { it.toDomain() }

    override fun saveProgress(progress: GameLevelProgress): GameLevelProgress =
        this.progress.save(GameLevelProgressEntity.from(progress)).toDomain()

    override fun findTransaction(parentId: Long, requestId: String): GameRewardTransaction? =
        transactions.findByParentIdAndRequestId(parentId, requestId)?.toDomain()

    override fun saveTransaction(tx: GameRewardTransaction): GameRewardTransaction =
        transactions.saveAndFlush(GameRewardTransactionEntity.from(tx)).toDomain()

    override fun balance(parentId: Long): RewardBalance {
        val row = transactions.sums(parentId).firstOrNull() ?: return RewardBalance(0, 0)
        return RewardBalance((row[0] as Number).toInt(), (row[1] as Number).toInt())
    }

    override fun completedLevelsByGame(parentId: Long): Map<String, Int> =
        progress.countCompletedByGame(parentId).associate { (it[0] as String) to (it[1] as Number).toInt() }

    override fun achievements(parentId: Long): Map<String, Instant> =
        achievementsJpa.findByParentId(parentId).associate { it.achievementType to it.earnedAt }

    override fun addAchievement(parentId: Long, type: String): Boolean {
        if (achievementsJpa.existsByParentIdAndAchievementType(parentId, type)) return false
        return try {
            achievementsJpa.saveAndFlush(GameAchievementEntity(parentId = parentId, achievementType = type))
            true
        } catch (e: DataIntegrityViolationException) {
            false // earned concurrently by another request
        }
    }
}
