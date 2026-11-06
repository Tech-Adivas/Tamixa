package com.tamixa.domain.reward

import java.time.Instant

/** Games that report to the shared Tamixa reward economy. Ids are stable API values. */
enum class TamixaGame(val id: String) {
    MEMORY_MATCH("memory-match"),
    TANGRAM("tangram"),
    RHYME_CATCHER("rhyme-catcher"),
    WORD_DETECTIVE("word-detective"),
    DAILY_DISCOVERY("daily-discovery"),
    KINDORA("kindora"),
    ABACUS_SPEED_MATHS("abacus-speed-maths");

    companion object {
        fun fromId(id: String): TamixaGame? = entries.firstOrNull { it.id == id.trim().lowercase() }
    }
}

enum class RewardReason { FIRST_COMPLETION, IMPROVED, REPLAY }

/** Best result of one level for one account. */
data class GameLevelProgress(
    val id: Long = 0,
    val parentId: Long,
    val game: String,
    val levelKey: String,
    val bestStars: Int = 0,
    val completions: Int = 0,
    val firstCompletedAt: Instant? = null,
    val lastCompletedAt: Instant? = null,
)

/** One ledger row. Balances are the sums of [stars] and [coins]. */
data class GameRewardTransaction(
    val id: Long = 0,
    val parentId: Long,
    val game: String,
    val levelKey: String,
    val requestId: String,
    val stars: Int,
    val coins: Int,
    val reason: RewardReason,
    val createdAt: Instant = Instant.now(),
)

/** Game achievements (separate from per-child story achievements). */
enum class GameAchievementType(val title: String, val description: String) {
    FIRST_GAME_WIN("First win", "Finished a level in any Tamixa game"),
    STAR_COLLECTOR_10("Star collector", "Collected 10 stars"),
    STAR_COLLECTOR_50("Star hunter", "Collected 50 stars"),
    STAR_COLLECTOR_150("Superstar", "Collected 150 stars"),
    LEVELS_25("Level climber", "Finished 25 levels"),
    LEVELS_100("Level champion", "Finished 100 levels"),
    ALL_GAMES("Game explorer", "Finished a level in every Tamixa game"),
}

data class RewardBalance(val stars: Int, val coins: Int)
