package com.tamixa.discovery

import com.tamixa.game.tangram.FakeTangramPreferences
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val UTC = TimeZone.UTC
private fun t(s: String) = mapOf("en" to s)
private val q = ChoicePrompt(t("Which?"), listOf(PictureChoice("🐙", t("Octopus")), PictureChoice("🐬", t("Dolphin")), PictureChoice("🐢", t("Turtle"))), 0)
private fun ver(withQuestion: Boolean = true) = AgeVersion(t("teaser"), t("short"), t("detail"), t("voice"), if (withQuestion) q else null)

private fun fact(
    id: String,
    category: DiscoveryCategory = DiscoveryCategory.Animals,
    status: ContentStatus = ContentStatus.Published,
    claim: ClaimType = ClaimType.Established,
    asOf: LocalDate? = null,
    reviewAgainBy: LocalDate? = null,
    seasonal: List<String> = emptyList(),
    interaction: InteractionType = InteractionType.Guess,
    activity: String? = null,
) = Discovery(
    id = id, category = category, status = status, interactionType = interaction, age4to6 = ver(), age7to10 = ver(), title = t(id),
    claimType = claim, asOf = asOf, reviewAgainBy = reviewAgainBy, animationTemplate = AnimationTemplate.Animal,
    illustration = Illustration("🐙"), seasonalTags = seasonal, reviewQuestion = q, relatedActivityId = activity,
)

private class FakeSource(var library: List<Discovery>, var online: Boolean = true) : DiscoveryContentSource {
    override suspend fun publishedLibrary(): List<Discovery> {
        if (!online) error("offline")
        return library.filter { it.status == ContentStatus.Published }
    }
}

private class Clock(var date: LocalDate, var hour: Int = 9) {
    fun millis() = date.atStartOfDayIn(UTC).toEpochMilliseconds() + hour * 3_600_000L
    fun nextDay(days: Int = 1) { date = LocalDate.fromEpochDays(date.toEpochDays() + days) }
}

private class Fixture(library: List<Discovery>, startDate: LocalDate = LocalDate(2026, 11, 2)) {
    val prefs = FakeTangramPreferences()
    val source = FakeSource(library)
    val clock = Clock(startDate)
    val events = mutableListOf<String>()
    fun repo() = DoYouKnowRepository(
        prefs, source, profiles = object : DiscoveryProfileProvider { override suspend fun current() = null },
        analytics = { e, _, _ -> events += e }, now = clock::millis, zone = { UTC },
    )
    val anna = DiscoveryProfile("child-1", AgeGroup.Age7to10)
    val ben = DiscoveryProfile("child-2", AgeGroup.Age4to6)
}

private fun TodayState.id() = (this as TodayState.Ready).discovery.id

class DailyAssignmentTest {
    private val mixed = listOf(
        fact("a1", DiscoveryCategory.Animals), fact("s1", DiscoveryCategory.Space), fact("b1", DiscoveryCategory.Body),
        fact("n1", DiscoveryCategory.Nature), fact("i1", DiscoveryCategory.India), fact("x1", DiscoveryCategory.Science),
    )

    @Test
    fun sameFactAllDayAndAcrossAppRestarts() = runTest {
        val f = Fixture(mixed)
        val first = f.repo().today(f.anna).id()
        f.clock.hour = 23
        assertEquals(first, f.repo().today(f.anna).id(), "a fresh repository (app restart) keeps today's fact")
        assertEquals(first, f.repo().today(f.anna).id())
    }

    @Test
    fun nextLocalDayAssignsTheNextNewFact() = runTest {
        val f = Fixture(mixed)
        val r = f.repo()
        val day1 = r.today(f.anna).id()
        f.clock.nextDay()
        val day2 = r.today(f.anna).id()
        assertNotEquals(day1, day2)
    }

    @Test
    fun missedDaysConsumeNothing() = runTest {
        val f = Fixture(mixed)
        val r = f.repo()
        assertEquals("a1", r.today(f.anna).id())
        f.clock.nextDay(3) // Tuesday and Wednesday skipped
        assertEquals("s1", r.today(f.anna).id(), "the very next discovery, not one 3 steps ahead")
    }

    @Test
    fun alreadyShownFactsAreNeverNewAgain() = runTest {
        val f = Fixture(mixed)
        val r = f.repo()
        val seen = mutableSetOf<String>()
        repeat(mixed.size) {
            assertTrue(seen.add(r.today(f.anna).id()), "repeated a shown fact")
            f.clock.nextDay()
        }
        assertIs<TodayState.VolumeExplored>(r.today(f.anna), "no random repeats once the volume is explored")
    }

    @Test
    fun expiredAndUnpublishedFactsAreExcluded() = runTest {
        val today = LocalDate(2026, 11, 2)
        val f = Fixture(
            listOf(
                fact("draft", status = ContentStatus.Review),
                fact("old-record", claim = ClaimType.CountOrRecord, asOf = LocalDate(2020, 1, 1), reviewAgainBy = LocalDate(2026, 1, 1)),
                fact("no-dates", claim = ClaimType.CountOrRecord),
                fact("listen", interaction = InteractionType.Listen),
                fact("ok"),
            ),
            today,
        )
        assertEquals("ok", f.repo().today(f.anna).id())
    }

    @Test
    fun clockMovedBackwardsDoesNotAssignAgain() = runTest {
        val f = Fixture(mixed)
        val r = f.repo()
        f.clock.nextDay(2)
        val current = r.today(f.anna).id()
        f.clock.nextDay(-1)
        assertEquals(current, r.today(f.anna).id())
    }

    @Test
    fun siblingsHaveIndependentHistories() = runTest {
        val f = Fixture(mixed)
        val r = f.repo()
        assertEquals("a1", r.today(f.anna).id())
        assertEquals("a1", r.today(f.ben).id(), "Ben's first discovery is new to him even though Anna saw it")
        r.markViewed(f.anna.id, "a1")
        assertTrue(r.myDiscoveries(f.ben.id).isEmpty())
        assertEquals(1, r.myDiscoveries(f.anna.id).size)
    }

    @Test
    fun offlineUsesTheCachedQueue() = runTest {
        val f = Fixture(mixed)
        val r = f.repo()
        r.today(f.anna)
        f.source.online = false
        f.clock.nextDay()
        assertEquals("s1", r.today(f.anna).id(), "next item comes from the downloaded queue")
        assertTrue(f.prefs.discovery.isNotEmpty())
        // A brand-new repository (app restarted offline) still shows today's card.
        assertEquals("s1", f.repo().today(f.anna).id())
    }

    @Test
    fun queueKeepsAboutSevenItems() = runTest {
        val f = Fixture((1..12).map { fact("f$it", DiscoveryCategory.entries[it % DiscoveryCategory.entries.size]) })
        val r = f.repo()
        r.today(f.anna)
        assertEquals(DoYouKnowRepository.QUEUE_SIZE - 1, r.save.value.profile(f.anna.id).queue.size, "7 downloaded, today's taken out")
    }

    @Test
    fun openedTodayStaysTheSameCard() = runTest {
        val f = Fixture(mixed)
        val r = f.repo()
        val id = r.today(f.anna).id()
        r.markViewed(f.anna.id, id)
        val again = assertIs<TodayState.Ready>(r.today(f.anna))
        assertEquals(id, again.discovery.id)
        assertTrue(again.opened)
    }
}

class CategoryVarietyTest {
    private val today = LocalDate(2026, 11, 2)
    private fun profileWith(vararg dailyIds: String) = ProfileDiscoveryState(
        "p", history = dailyIds.mapIndexed { i, id -> id to DiscoveryHistory(id, firstAssignedDate = LocalDate.fromEpochDays(today.toEpochDays() - i - 1)) }.toMap(),
    )

    @Test
    fun prefersADifferentCategoryAndRelaxesWhenItCannot() {
        val cats = mapOf("y" to DiscoveryCategory.Animals, "y2" to DiscoveryCategory.Space, "y3" to DiscoveryCategory.Body)
        val animals = fact("animals2", DiscoveryCategory.Animals)
        val space = fact("space2", DiscoveryCategory.Space)
        val nature = fact("nature1", DiscoveryCategory.Nature)
        val p = profileWith("y", "y2", "y3")
        // Not in the last 3 wins even though it is later in the queue.
        assertEquals("nature1", DailySelector.select(listOf(animals, space, nature), p, today, cats::get, emptySet())?.id)
        // Only last-3 categories left: differ from yesterday (Animals) at least.
        assertEquals("space2", DailySelector.select(listOf(animals, space), p, today, cats::get, emptySet())?.id)
        // Nothing but yesterday's category: still get a discovery.
        assertEquals("animals2", DailySelector.select(listOf(animals), p, today, cats::get, emptySet())?.id)
    }

    @Test
    fun seasonalWinsButNeverOverridesPublishingOrExpiry() {
        val p = profileWith()
        val plain = fact("plain")
        val tiger = fact("tiger", DiscoveryCategory.India, seasonal = listOf("world_tiger_day"))
        val tigerDraft = fact("tiger-draft", seasonal = listOf("world_tiger_day"), status = ContentStatus.Draft)
        assertEquals("tiger", DailySelector.select(listOf(tigerDraft, plain, tiger), p, today, { null }, setOf("world_tiger_day"))?.id)
        assertEquals("plain", DailySelector.select(listOf(tigerDraft, plain), p, today, { null }, setOf("world_tiger_day"))?.id)
        assertTrue("childrens_day" in SeasonalCalendar.activeTags(LocalDate(2026, 11, 13)))
    }

    @Test
    fun selectionDependsOnlyOnContentHistoryAndCalendar() {
        // Same inputs → same output, whatever happened in the UI (no click / dwell / preference inputs exist).
        val list = listOf(fact("a"), fact("b", DiscoveryCategory.Space))
        val p = profileWith()
        repeat(5) { assertEquals("a", DailySelector.select(list, p, today, { null }, emptySet())?.id) }
    }
}

class RememberReviewTest {
    @Test
    fun day2AndDay7ReviewsAreScheduledFromTheFirstView() = runTest {
        val f = Fixture(listOf(fact("octo"), fact("venus", DiscoveryCategory.Space)))
        val r = f.repo()
        r.today(f.anna)
        r.markViewed(f.anna.id, "octo")
        val h = r.save.value.profile(f.anna.id).history.getValue("octo")
        val day = 86_400_000L
        val start = LocalDate(2026, 11, 2).atStartOfDayIn(UTC).toEpochMilliseconds()
        assertEquals(start + 2 * day, h.review2Day?.dueAt)
        assertEquals(start + 7 * day, h.review7Day?.dueAt)
        assertTrue(h.savedToDiscoveries)

        assertNull(r.dueReview(f.anna.id), "not due yet")
        f.clock.nextDay(2)
        val due = assertNotNull(r.dueReview(f.anna.id))
        assertEquals(ReviewKind.Day2, due.first.kind)
        r.completeReview(f.anna.id, due.first, correct = true)
        assertNull(r.dueReview(f.anna.id), "one Remember? a day")

        f.clock.nextDay(5)
        val week = assertNotNull(r.dueReview(f.anna.id))
        assertEquals(ReviewKind.Day7, week.first.kind)
        r.completeReview(f.anna.id, week.first, correct = false)
        assertEquals(false, r.save.value.profile(f.anna.id).history.getValue("octo").review7Day?.correct)
        assertTrue("remember_review_answered" in f.events && "remember_completed" in f.events)
    }

    @Test
    fun overdueReviewsAppearLaterAndNeverStack() = runTest {
        val f = Fixture(listOf(fact("a"), fact("b", DiscoveryCategory.Space), fact("c", DiscoveryCategory.Body)))
        val r = f.repo()
        for (id in listOf("a", "b", "c")) {
            assertEquals(id, r.today(f.anna).id())
            r.markViewed(f.anna.id, id)
            f.clock.nextDay()
        }
        f.clock.nextDay(10) // away for a while: everything overdue
        val first = assertNotNull(r.dueReview(f.anna.id))
        assertEquals("a" to ReviewKind.Day2, first.first.discoveryId to first.first.kind, "earliest first, day-2 before day-7")
        r.completeReview(f.anna.id, first.first, true)
        assertNull(r.dueReview(f.anna.id), "no second card the same day")
        f.clock.nextDay()
        assertNotNull(r.dueReview(f.anna.id), "the next one waits for the next visit")
    }

    @Test
    fun reviewsWorkOfflineFromCachedContent() = runTest {
        val f = Fixture(listOf(fact("a"), fact("b", DiscoveryCategory.Space)))
        val r = f.repo()
        r.today(f.anna)
        r.markViewed(f.anna.id, "a")
        f.source.online = false
        f.clock.nextDay(2)
        assertEquals("a", f.repo().dueReview(f.anna.id)?.second?.id ?: r.dueReview(f.anna.id)?.second?.id)
    }
}

class DiscoveryFlowTest {
    @Test
    fun youngChildrenAreToldFirstOlderChildrenGuessFirst() {
        val young = DiscoveryFlow.stages(AgeGroup.Age4to6, InteractionType.SpotIt, hasQuestion = true)
        assertEquals(DiscoveryStage.Tell, young.first(), "4–6: the fact is shown before any question")
        assertTrue(young.indexOf(DiscoveryStage.Tell) < young.indexOf(DiscoveryStage.Choose))
        assertFalse(DiscoveryStage.Teaser in young)

        val older = DiscoveryFlow.stages(AgeGroup.Age7to10, InteractionType.Guess, hasQuestion = true)
        assertEquals(listOf(DiscoveryStage.Teaser, DiscoveryStage.Choose, DiscoveryStage.Reveal, DiscoveryStage.Explain, DiscoveryStage.GoFurther), older)

        assertFalse(DiscoveryStage.Choose in DiscoveryFlow.stages(AgeGroup.Age7to10, InteractionType.Fact, hasQuestion = true))
        assertEquals(AgeGroup.Age4to6, AgeGroup.forAge(6))
        assertEquals(AgeGroup.Age7to10, AgeGroup.forAge(7))
    }

    @Test
    fun relatedActivityPointsAtARealActivity() {
        val d = fact("rainbow", activity = "torn-paper-rainbow")
        assertNotNull(com.tamixa.activities.ActivityCatalog.find(d.relatedActivityId!!))
        assertEquals(ExploreLink.LearnWithTamixa, ExploreLink.fromKey("learn"))
        assertNull(ExploreLink.fromKey("ocean-animals-page-that-does-not-exist"))
    }
}
