package com.tamixa.application.daily

import com.tamixa.application.story.ContentModerationException
import com.tamixa.application.story.StoryModerationService
import com.tamixa.domain.daily.DailyCategory
import com.tamixa.domain.daily.DailyItemStatus
import com.tamixa.domain.daily.DailyVerification
import com.tamixa.domain.daily.RunOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.time.LocalDate

class DailyContentServiceTest {
    private val day = LocalDate.of(2026, 11, 5)
    private val items = InMemoryDailyContent()
    private val kurals = InMemoryKurals(1..30)
    private val progress = InMemoryProgress()
    private val moderation = mock<StoryModerationService>()

    /** What the scripted model returns, per category (queue; the last answer repeats). */
    private val scripted = mutableMapOf<DailyCategory, ArrayDeque<String>>()
    private var riddleSolverAnswer = "Elephant"
    private var teaserSolverAnswer = "2"
    var generationCalls = 0

    /** Proverb screening verdicts by position in the batch (default: keep). */
    var screenKeep: (Int) -> Boolean = { true }

    private val model = object : DailyContentModel {
        override val name = "test:model"
        override fun complete(system: String, user: String, maxTokens: Int, json: Boolean): String = when {
            system.startsWith("You solve children's riddles") -> riddleSolverAnswer
            system.startsWith("Solve the puzzle carefully") -> teaserSolverAnswer
            system.startsWith("You are an experienced Tamil teacher") -> {
                val n = user.lines().count { it.isNotBlank() }
                "{\"results\": [" + (1..n).joinToString(",") { "{\"i\": $it, \"keep\": ${screenKeep(it)}, \"reason\": \"test\"}" } + "]}"
            }
            else -> {
                generationCalls++
                val category = DailyCategory.fromCode(user.lines().first().removePrefix("Category: ").trim())!!
                val queue = scripted[category]
                if (queue != null && queue.isNotEmpty()) (if (queue.size > 1) queue.removeFirst() else queue.first())
                else DailyFixtures.json.getValue(category)
            }
        }
    }
    private val models = object : DailyModelProvider {
        override fun active() = model
        override fun byName(name: String) = model
    }

    private val proverbRepo = InMemoryProverbs(items)
    private val proverbService = ProverbService(proverbRepo, models, DailyFixtures.mapper, poolSize = 5)
    private val generator = DailyContentGenerator(models, DailyFixtures.mapper, moderation)
    private val service = DailyContentService(items, progress, generator, ThirukkuralService(kurals, items), proverbService)

    @Test
    fun `builds one published item per category and is idempotent`() {
        val first = service.ensurePackage(day, "test")
        assertEquals(DailyCategory.entries.toSet(), first.published.toSet())
        assertTrue(first.failed.isEmpty())
        val calls = generationCalls

        val second = service.ensurePackage(day, "test")
        assertTrue(second.published.isEmpty())
        assertEquals(DailyCategory.entries.toSet(), second.skipped.toSet())
        assertEquals(calls, generationCalls, "no model calls for a package that already exists")
        assertEquals(DailyCategory.entries.size, items.findPublished(day).size)
    }

    @Test
    fun `an invalid answer is rejected, recorded, and retried`() {
        scripted[DailyCategory.AFFIRMATION] = ArrayDeque(listOf("not json at all", DailyFixtures.json.getValue(DailyCategory.AFFIRMATION)))
        service.ensurePackage(day, "test")
        val runs = items.runs(day).filter { it.category == DailyCategory.AFFIRMATION }
        assertEquals(listOf(RunOutcome.REJECTED, RunOutcome.PUBLISHED), runs.map { it.outcome })
        assertTrue(runs.first().reason!!.contains("JSON"))
        assertEquals(2, items.findPublished(day, DailyCategory.AFFIRMATION)!!.generationAttempts)
    }

    @Test
    fun `content repeated from an earlier day is never published`() {
        service.ensurePackage(day, "test")
        // The scripted model keeps returning the same riddle the next day.
        val next = service.ensurePackage(day.plusDays(1), "test")
        assertTrue(DailyCategory.RIDDLE in next.failed)
        assertNull(items.findPublished(day.plusDays(1), DailyCategory.RIDDLE))
        val reasons = items.runs(day.plusDays(1)).filter { it.category == DailyCategory.RIDDLE }.map { it.reason!! }
        assertTrue(reasons.all { it.startsWith("repeats earlier content") }, reasons.toString())
        // The Thirukkural moves on to the next kural instead of repeating.
        assertEquals(2, items.findPublished(day.plusDays(1), DailyCategory.THIRUKKURAL)!!.thirukkuralNumber)
    }

    @Test
    fun `a riddle the independent solver cannot answer is rejected as ambiguous`() {
        riddleSolverAnswer = "A giraffe"
        service.ensurePackage(day, "test")
        assertNull(items.findPublished(day, DailyCategory.RIDDLE))
        assertTrue(items.runs(day).filter { it.category == DailyCategory.RIDDLE }.all { it.reason!!.contains("independent solver") })
    }

    @Test
    fun `a brain teaser whose stored answer the solver disagrees with is rejected`() {
        teaserSolverAnswer = "3"
        service.ensurePackage(day, "test")
        assertNull(items.findPublished(day, DailyCategory.BRAIN_TEASER))
    }

    @Test
    fun `content failing moderation is never published`() {
        whenever(moderation.moderateBeforeSave(any(), any())) doThrow ContentModerationException("unsafe")
        val r = service.ensurePackage(day, "test")
        assertEquals(DailyCategory.entries.toSet(), r.failed.toSet())
        assertTrue(items.findPublished(day).isEmpty())
    }

    @Test
    fun `the Thirukkural item points at the verified couplet and is marked as source text`() {
        service.ensurePackage(day, "test")
        val k = items.findPublished(day, DailyCategory.THIRUKKURAL)!!
        assertEquals(1, k.thirukkuralNumber)
        assertEquals(DailyVerification.SOURCE_TEXT, k.verificationStatus)
        assertFalse(k.payload.has("line1"))
        val view = service.packageFor(1L, day).items.first { it.item.category == DailyCategory.THIRUKKURAL }
        assertEquals("அகர முதல எழுத்தெல்லாம் ஆதி", view.kural!!.line1)
    }

    @Test
    fun `regenerating keeps the replaced item as history and restores it if nothing better is produced`() {
        service.ensurePackage(day, "test")
        val old = items.findPublished(day, DailyCategory.AFFIRMATION)!!
        // The model only repeats the same affirmation: regeneration fails, the old item comes back.
        assertNull(service.regenerate(day, DailyCategory.AFFIRMATION, "admin"))
        assertEquals(old.id, items.findPublished(day, DailyCategory.AFFIRMATION)!!.id)

        val fresh = DailyFixtures.json.getValue(DailyCategory.AFFIRMATION)
            .replace("I can learn something new every day.", "I am brave enough to try again tomorrow.")
            .replace("நான் ஒவ்வொரு நாளும் புதிதாகக் கற்றுக்கொள்ள முடியும்.", "நான் நாளை மீண்டும் முயற்சி செய்யும் தைரியம் உள்ளவன்.")
        scripted[DailyCategory.AFFIRMATION] = ArrayDeque(listOf(fresh))
        val created = service.regenerate(day, DailyCategory.AFFIRMATION, "admin")
        assertNotNull(created)
        assertEquals(DailyItemStatus.UNPUBLISHED, items.findById(old.id)!!.status)
        assertEquals(created!!.id, items.findPublished(day, DailyCategory.AFFIRMATION)!!.id)
    }

    @Test
    fun `an admin can choose the day's kural, but not one waiting for review`() {
        kurals.save(DailyFixtures.kural(7, verified = false))
        service.ensurePackage(day, "test")
        assertEquals(12, service.regenerate(day, DailyCategory.THIRUKKURAL, "admin", kuralNumber = 12)!!.thirukkuralNumber)
        org.junit.jupiter.api.assertThrows<KuralNotAvailableException> { service.regenerate(day, DailyCategory.THIRUKKURAL, "admin", kuralNumber = 7) }
        assertEquals(12, items.findPublished(day, DailyCategory.THIRUKKURAL)!!.thirukkuralNumber)
    }

    @Test
    fun `a missing category falls back to the latest earlier item`() {
        service.ensurePackage(day, "test")
        val tomorrow = day.plusDays(1)
        val view = service.packageFor(1L, tomorrow.coerceAtMost(service.today()))
        assertTrue(view.items.isNotEmpty())
        // Only categories with nothing at all are missing.
        assertTrue(view.missing.isEmpty() || view.items.all { it.fromEarlierDay })
    }

    @Test
    fun `progress keeps the first verdict, counts completion once, and builds a streak`() {
        val today = service.today()
        service.ensurePackage(today, "test")
        val riddle = items.findPublished(today, DailyCategory.RIDDLE)!!
        service.recordProgress(1L, riddle.id, completed = true, correct = false, attempts = 2, hintsUsed = 1, language = "ta", ageBand = "4-7")
        val again = service.recordProgress(1L, riddle.id, completed = true, correct = true, attempts = 3, hintsUsed = 0, language = "en", ageBand = null)
        assertEquals(false, again.correct)
        assertEquals(3, again.attempts)
        assertEquals(1, again.hintsUsed)
        val pkg = service.packageFor(1L, today)
        assertEquals(1, pkg.completedToday)
        assertEquals(1, pkg.streakDays)
    }

    @Test
    fun `favourites are per family`() {
        val today = service.today()
        service.ensurePackage(today, "test")
        val word = items.findPublished(today, DailyCategory.WORD_OF_THE_DAY)!!
        service.setFavorite(1L, word.id, true)
        assertEquals(listOf(word.id), service.favorites(1L).map { it.item.id })
        assertTrue(service.favorites(2L).isEmpty())
        service.setFavorite(1L, word.id, false)
        assertTrue(service.favorites(1L).isEmpty())
    }

    @Test
    fun `proverbs come from the sourced list, are screened first, and never repeat`() {
        // Every second candidate is judged unsuitable for children.
        screenKeep = { it % 2 == 1 }
        service.ensurePackage(day, "test")
        service.ensurePackage(day.plusDays(1), "test")
        val used = listOf(day, day.plusDays(1)).map { items.findPublished(it, DailyCategory.PROVERB)!! }
        val ids = used.map { it.proverbId!! }
        assertEquals(2, ids.toSet().size, "a proverb is never published twice")
        ids.forEach { assertEquals(com.tamixa.domain.daily.ProverbStatus.APPROVED, proverbRepo.findById(it)!!.status) }
        assertTrue(proverbRepo.proverbs.values.any { it.status == com.tamixa.domain.daily.ProverbStatus.EXCLUDED })
        assertEquals(DailyVerification.SOURCE_TEXT, used.first().verificationStatus)
        assertFalse(used.first().payload.has("proverb"))
        val view = service.packageFor(1L, day).items.first { it.item.category == DailyCategory.PROVERB }
        assertEquals(proverbRepo.findById(ids.first())!!.text, view.proverb!!.text)
    }

    @Test
    fun `only the enabled categories are generated and shown`() {
        val limited = DailyContentService(
            items, progress, generator, ThirukkuralService(kurals, items), proverbService, enabledCategoryCodes = "THIRUKKURAL, PROVERB",
        )
        assertEquals(listOf(DailyCategory.PROVERB, DailyCategory.THIRUKKURAL), limited.categories)
        val r = limited.ensurePackage(day, "test")
        assertEquals(setOf(DailyCategory.PROVERB, DailyCategory.THIRUKKURAL), r.published.toSet())
        assertNull(items.findPublished(day, DailyCategory.RIDDLE))
        val pkg = limited.packageFor(1L, limited.today())
        assertEquals(2, pkg.total)
        assertTrue(pkg.items.all { it.item.category in limited.categories })
    }

    private fun LocalDate.coerceAtMost(other: LocalDate) = if (isAfter(other)) other else this
}
