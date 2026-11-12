package com.tamixa.discovery

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Picks today's new discovery. Rule-based and deterministic: the inputs are content metadata, what this profile has
 * already been shown, and the calendar — never clicks, dwell time or "favourite" categories.
 *
 * A candidate must be assignable (published, reviewed sensitivity, enabled interaction, not expired) and never shown
 * to this profile before. Among those, in queue order, the first one meeting the strongest tier wins:
 *   1. seasonal for today AND category not in the last 3 Daily Discoveries (so also not yesterday's)
 *   2. category not in the last 3
 *   3. category different from yesterday
 *   4. anything left
 * Variety is a soft rule: if the library is small, the tiers relax rather than leaving the child without a discovery.
 */
object DailySelector {
    fun select(
        candidatesInQueueOrder: List<Discovery>,
        profile: ProfileDiscoveryState,
        today: LocalDate,
        categoryOf: (String) -> DiscoveryCategory?,
        seasonalToday: Set<String> = SeasonalCalendar.activeTags(today),
    ): Discovery? {
        val shown = profile.history.values.filter { it.firstAssignedDate != null }.map { it.discoveryId }.toSet()
        val pool = candidatesInQueueOrder.filter { it.isAssignable(today) && it.id !in shown }
        if (pool.isEmpty()) return null
        val recent = profile.recentDailyIds().take(3).mapNotNull(categoryOf)
        val yesterday = recent.firstOrNull()
        val tiers: List<(Discovery) -> Boolean> = listOf(
            { d -> d.seasonalTags.any { it in seasonalToday } && d.category !in recent },
            { d -> d.category !in recent },
            { d -> d.category != yesterday },
            { _ -> true },
        )
        for (tier in tiers) pool.firstOrNull(tier)?.let { return it }
        return null
    }
}

/** Fixed calendar for seasonal tags. A tag is "active" from 3 days before its date until 1 day after. */
object SeasonalCalendar {
    private val fixed = mapOf(
        "childrens_day" to (11 to 14),
        "world_tiger_day" to (7 to 29),
        "republic_day" to (1 to 26),
        "independence_day" to (8 to 15),
        "national_science_day" to (2 to 28),
        "world_environment_day" to (6 to 5),
        "space_week" to (10 to 4),
    )

    /** Festivals that move each year (add new years here as the editorial calendar is set). */
    private val movable = mapOf(
        "diwali" to listOf(LocalDate(2025, 10, 20), LocalDate(2026, 11, 8), LocalDate(2027, 10, 29)),
    )

    fun activeTags(today: LocalDate): Set<String> {
        fun near(date: LocalDate) = today >= date.minus(DatePeriod(days = 3)) && today <= date.plus(DatePeriod(days = 1))
        val tags = fixed.filter { (_, md) -> near(LocalDate(today.year, md.first, md.second)) }.keys +
            movable.filter { (_, dates) -> dates.any(::near) }.keys
        // World Space Week runs 4–10 October.
        return if (today.monthNumber == 10 && today.dayOfMonth in 4..10) tags + "space_week" else tags
    }
}

enum class ReviewKind { Day2, Day7 }

data class DueReview(val discoveryId: String, val kind: ReviewKind)

/**
 * Spaced "Remember?" reviews: 2 and 7 days after the first view (from the start of that local day, so a child who
 * looked at 8 pm is not made to wait until 8 pm). Overdue reviews show on the next visit; at most one Remember? card
 * a day, so they never pile up.
 */
object ReviewScheduler {
    fun startOfDay(date: LocalDate, zone: TimeZone): Long = date.atStartOfDayIn(zone).toEpochMilliseconds()

    fun schedule(history: DiscoveryHistory, viewedAt: Long, viewedDate: LocalDate, zone: TimeZone): DiscoveryHistory {
        if (history.firstViewedAt != null) return history.copy(lastViewedAt = viewedAt, savedToDiscoveries = true)
        return history.copy(
            firstViewedAt = viewedAt,
            lastViewedAt = viewedAt,
            savedToDiscoveries = true,
            review2Day = ReviewSlot(dueAt = startOfDay(viewedDate.plus(DatePeriod(days = 2)), zone)),
            review7Day = ReviewSlot(dueAt = startOfDay(viewedDate.plus(DatePeriod(days = 7)), zone)),
        )
    }

    fun due(profile: ProfileDiscoveryState, now: Long, today: LocalDate): DueReview? {
        if (profile.lastReviewDate == today) return null
        return profile.history.values
            .flatMap { h ->
                listOfNotNull(
                    h.review2Day?.takeIf { !it.done && it.dueAt <= now }?.let { Triple(h.discoveryId, ReviewKind.Day2, it.dueAt) },
                    // The day-7 review waits for the day-2 one, so one discovery never asks twice on the same visit.
                    h.review7Day?.takeIf { !it.done && it.dueAt <= now && h.review2Day?.done != false }?.let { Triple(h.discoveryId, ReviewKind.Day7, it.dueAt) },
                )
            }
            .minByOrNull { it.third }
            ?.let { DueReview(it.first, it.second) }
    }

    fun complete(history: DiscoveryHistory, kind: ReviewKind, correct: Boolean, at: Long): DiscoveryHistory = when (kind) {
        ReviewKind.Day2 -> history.copy(review2Day = history.review2Day?.copy(completedAt = at, correct = correct))
        ReviewKind.Day7 -> history.copy(review7Day = history.review7Day?.copy(completedAt = at, correct = correct))
    }
}

/** How the discovery screen unfolds for an age group (pure, so the order is testable). */
enum class DiscoveryStage { Teaser, Tell, Choose, Reveal, Explain, GoFurther }

object DiscoveryFlow {
    fun stages(age: AgeGroup, type: InteractionType, hasQuestion: Boolean): List<DiscoveryStage> {
        val choose = hasQuestion && type != InteractionType.Fact
        return when {
            // 4–6: never asked to guess something unfamiliar — tell and show first, then find / choose.
            age == AgeGroup.Age4to6 && choose -> listOf(DiscoveryStage.Tell, DiscoveryStage.Choose, DiscoveryStage.Explain, DiscoveryStage.GoFurther)
            age == AgeGroup.Age4to6 -> listOf(DiscoveryStage.Tell, DiscoveryStage.Explain, DiscoveryStage.GoFurther)
            // 7–10: what do you think? → choices → reveal → why.
            choose -> listOf(DiscoveryStage.Teaser, DiscoveryStage.Choose, DiscoveryStage.Reveal, DiscoveryStage.Explain, DiscoveryStage.GoFurther)
            else -> listOf(DiscoveryStage.Teaser, DiscoveryStage.Reveal, DiscoveryStage.Explain, DiscoveryStage.GoFurther)
        }
    }
}
