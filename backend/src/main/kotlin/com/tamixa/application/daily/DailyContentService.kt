package com.tamixa.application.daily

import com.fasterxml.jackson.databind.node.ObjectNode
import com.tamixa.application.port.DailyContentRepositoryPort
import com.tamixa.application.port.DailyProgressRepositoryPort
import com.tamixa.application.port.DuplicateDailyItemException
import com.tamixa.domain.daily.DailyCategory
import com.tamixa.domain.daily.DailyContentItem
import com.tamixa.domain.daily.DailyContentRun
import com.tamixa.domain.daily.DailyItemStatus
import com.tamixa.domain.daily.DailyProgress
import com.tamixa.domain.daily.DailyReviewStatus
import com.tamixa.domain.daily.DailyVerification
import com.tamixa.domain.daily.RunOutcome
import com.tamixa.domain.daily.Thirukkural
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap

class DailyItemNotFoundException(message: String) : RuntimeException(message)

/** A published item as the app sees it (with its verified kural, and whether it is a fallback from an earlier day). */
data class DailyItemView(
    val item: DailyContentItem,
    val kural: Thirukkural?,
    /** PROVERB: the sourced proverb (never AI-written). */
    val proverb: com.tamixa.domain.daily.TamilProverb? = null,
    /** Today's generation is missing, so the latest earlier item of this category is shown instead. */
    val fromEarlierDay: Boolean,
    val progress: DailyProgress?,
    val favorite: Boolean,
)

data class DailyPackageView(
    val date: LocalDate,
    val timezone: String,
    val items: List<DailyItemView>,
    /** Categories with nothing to show (no item today and none before). */
    val missing: List<DailyCategory>,
    val completedToday: Int,
    val streakDays: Int,
    val total: Int = DailyCategory.entries.size,
)

data class EnsureResult(val date: LocalDate, val published: List<DailyCategory>, val failed: List<DailyCategory>, val skipped: List<DailyCategory>)

/**
 * Daily Discovery: one package of seven items (one per category) per calendar day (app timezone, default Asia/Kolkata), generated once and
 * reused all day by everyone. Generation is idempotent: a category that already has a published item for the date is
 * never generated again (the database also allows only one published item per date and category). Replaced or
 * unpublished items are kept as history. Items are auto-published after passing every automated check.
 */
@Service
class DailyContentService(
    private val items: DailyContentRepositoryPort,
    private val progress: DailyProgressRepositoryPort,
    private val generator: DailyContentGenerator,
    private val kurals: ThirukkuralService,
    private val proverbs: ProverbService,
    @Value("\${app.daily-content.timezone:Asia/Kolkata}") private val timezone: String = "Asia/Kolkata",
    @Value("\${app.daily-content.max-runs-per-day:10}") private val maxRunsPerDay: Int = 10,
    /** Categories switched on (comma-separated codes; empty = all). Others are neither generated nor shown. */
    @Value("\${app.daily-content.categories:}") private val enabledCategoryCodes: String = "",
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val dateLocks = ConcurrentHashMap<LocalDate, Any>()

    /** The categories in use, in display order. */
    val categories: List<DailyCategory> = enabledCategoryCodes.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        .map { DailyCategory.fromCode(it) ?: throw IllegalArgumentException("Unknown daily content category '$it'") }
        .toSet().let { chosen -> if (chosen.isEmpty()) DailyCategory.entries else DailyCategory.entries.filter { it in chosen } }

    val zone: ZoneId get() = ZoneId.of(timezone)

    fun today(): LocalDate = LocalDate.now(zone)

    // ------------------------------------------------------------------------------------------------ generation

    /** Generates whatever is missing for [date]; safe to call any number of times. */
    fun ensurePackage(date: LocalDate, triggeredBy: String): EnsureResult {
        val lock = dateLocks.computeIfAbsent(date) { Any() }
        synchronized(lock) {
            val published = mutableListOf<DailyCategory>()
            val failed = mutableListOf<DailyCategory>()
            val skipped = mutableListOf<DailyCategory>()
            for (category in categories) {
                if (items.findPublished(date, category) != null) { skipped += category; continue }
                if (items.runCount(date, category) >= maxRunsPerDay) {
                    log.warn("Daily content run limit reached date={} category={}", date, category)
                    failed += category
                    continue
                }
                if (generate(date, category, triggeredBy, forcedKural = null) != null) published += category else failed += category
            }
            if (failed.isNotEmpty()) log.warn("Daily content incomplete date={} failed={}", date, failed)
            else log.info("Daily content ready date={} newlyPublished={}", date, published.size)
            return EnsureResult(date, published, failed, skipped)
        }
    }

    /** Admin: replace the published item of a category (the old one is kept as UNPUBLISHED history). */
    fun regenerate(date: LocalDate, category: DailyCategory, triggeredBy: String, kuralNumber: Int? = null): DailyContentItem? {
        val lock = dateLocks.computeIfAbsent(date) { Any() }
        synchronized(lock) {
            // Validate the kural choice before taking the current item down.
            val forced = kuralNumber?.let { kurals.pick(it) }
            val current = items.findPublished(date, category)
            if (current != null) items.update(current.copy(status = DailyItemStatus.UNPUBLISHED, updatedAt = Instant.now()))
            val created = generate(date, category, triggeredBy, forced)
            if (created == null && current != null) {
                // Nothing better was produced: put the previous item back rather than leave the day empty.
                items.update(current.copy(status = DailyItemStatus.PUBLISHED, updatedAt = Instant.now()))
            }
            return created
        }
    }

    private fun generate(date: LocalDate, category: DailyCategory, triggeredBy: String, forcedKural: KuralPick?): DailyContentItem? {
        val spec = DailyCategorySpecs.of(category)
        val history = if (category == DailyCategory.THIRUKKURAL) emptyList() else items.allFingerprints(category)
        val previousRuns = items.runCount(date, category)
        for (attempt in 1..spec.maxAttempts) {
            val pick = if (category == DailyCategory.THIRUKKURAL) {
                forcedKural ?: try {
                    kurals.next()
                } catch (e: KuralNotAvailableException) {
                    record(date, category, previousRuns + attempt, RunOutcome.ERROR, e.message, null, triggeredBy)
                    return null
                }
            } else null
            val proverb = if (category == DailyCategory.PROVERB) {
                try {
                    proverbs.next()
                } catch (e: ProverbNotAvailableException) {
                    record(date, category, previousRuns + attempt, RunOutcome.ERROR, e.message, null, triggeredBy)
                    return null
                }
            } else null
            val outcome = try {
                generator.generate(category, date, history, pick?.kural, proverb = proverb)
            } catch (e: Exception) {
                log.warn("Daily content generation error date={} category={}: {}", date, category, e.message)
                GenerationOutcome.Rejected("error: ${e.message?.take(200)}")
            }
            when (outcome) {
                is GenerationOutcome.Rejected -> {
                    log.info("Daily content rejected date={} category={} attempt={} reason={}", date, category, attempt, outcome.reason.take(200))
                    record(date, category, previousRuns + attempt, RunOutcome.REJECTED, outcome.reason, null, triggeredBy)
                }
                is GenerationOutcome.Accepted -> {
                    val saved = try {
                        items.save(newItem(date, category, outcome, pick, attempt, proverb?.id))
                    } catch (e: DuplicateDailyItemException) {
                        // Another instance published this category meanwhile: keep theirs.
                        record(date, category, previousRuns + attempt, RunOutcome.REJECTED, "already published by another run", null, triggeredBy)
                        return items.findPublished(date, category)
                    }
                    record(date, category, previousRuns + attempt, RunOutcome.PUBLISHED, outcome.notes, saved.id, triggeredBy)
                    log.info("Daily content published date={} category={} itemId={} attempt={}", date, category, saved.id, attempt)
                    return saved
                }
            }
        }
        return null
    }

    private fun newItem(
        date: LocalDate, category: DailyCategory, outcome: GenerationOutcome.Accepted, pick: KuralPick?, attempt: Int, proverbId: Long?,
    ): DailyContentItem {
        val p = outcome.payload
        val now = Instant.now()
        return DailyContentItem(
            contentDate = date,
            category = category,
            status = DailyItemStatus.PUBLISHED,
            payload = p,
            fingerprint = outcome.fingerprint,
            topic = p.path("topic").asText(null),
            difficulty = p.path("difficulty").asText(null),
            ageMin = p.path("ageMin").asInt(1).coerceIn(1, 15),
            ageMax = p.path("ageMax").asInt(15).coerceIn(1, 15),
            thirukkuralNumber = pick?.kural?.number,
            kuralCycle = pick?.cycle,
            proverbId = proverbId,
            sourceName = if (proverbId != null) PROVERB_SOURCE else null,
            sourceUrl = if (proverbId != null) PROVERB_SOURCE_URL else null,
            verificationStatus = if (pick != null || proverbId != null) DailyVerification.SOURCE_TEXT else DailyVerification.AUTOMATED,
            generatedBy = generator.activeModel().name,
            generationAttempts = attempt,
            validationNotes = outcome.notes,
            createdAt = now,
            updatedAt = now,
            publishedAt = now,
        )
    }

    private fun record(date: LocalDate, category: DailyCategory, attempt: Int, outcome: RunOutcome, reason: String?, itemId: Long?, by: String) {
        try {
            items.saveRun(DailyContentRun(contentDate = date, category = category, attempt = attempt, outcome = outcome, reason = reason, itemId = itemId, triggeredBy = by))
        } catch (e: Exception) {
            log.warn("Daily content run not recorded date={} category={}: {}", date, category, e.message)
        }
    }

    // ------------------------------------------------------------------------------------------------ reading

    fun packageFor(parentId: Long, date: LocalDate): DailyPackageView {
        val today = today()
        val day = if (date.isAfter(today)) today else date
        val published = items.findPublished(day).associateBy { it.category }
        val done = progress.forDate(parentId, day).associateBy { it.itemId }
        val views = mutableListOf<DailyItemView>()
        val missing = mutableListOf<DailyCategory>()
        for (category in categories) {
            val own = published[category]
            val item = own ?: items.latestPublishedBefore(category, day)
            if (item == null) { missing += category; continue }
            views += view(parentId, item, fromEarlierDay = own == null, progress = done[item.id] ?: progress.find(parentId, item.id))
        }
        return DailyPackageView(
            date = day,
            timezone = timezone,
            items = views,
            missing = missing,
            completedToday = views.count { it.progress?.completed == true },
            total = categories.size,
            streakDays = streak(parentId, today),
        )
    }

    fun itemView(parentId: Long, itemId: Long): DailyItemView {
        val item = publishedItem(itemId)
        return view(parentId, item, fromEarlierDay = item.contentDate != today(), progress = progress.find(parentId, itemId))
    }

    private fun view(parentId: Long, item: DailyContentItem, fromEarlierDay: Boolean, progress: DailyProgress?) = DailyItemView(
        item = item,
        kural = item.thirukkuralNumber?.let { kurals.find(it) },
        proverb = item.proverbId?.let { proverbs.find(it) },
        fromEarlierDay = fromEarlierDay,
        progress = progress,
        favorite = this.progress.isFavorite(parentId, item.id),
    )

    /** Consecutive days (ending today, or yesterday when today is not started yet) with at least one item completed. */
    fun streak(parentId: Long, today: LocalDate = today()): Int {
        val dates = progress.completedDates(parentId, 400).toSet()
        var day = if (today in dates) today else today.minusDays(1)
        var count = 0
        while (day in dates) { count++; day = day.minusDays(1) }
        return count
    }

    fun recordProgress(
        parentId: Long, itemId: Long, completed: Boolean, correct: Boolean?, attempts: Int?, hintsUsed: Int?, language: String?, ageBand: String?,
    ): DailyProgress {
        val item = publishedItem(itemId)
        val old = progress.find(parentId, itemId)
        val now = Instant.now()
        val wasDone = old?.completed == true
        val saved = progress.save(
            DailyProgress(
                id = old?.id ?: 0,
                parentId = parentId,
                itemId = itemId,
                contentDate = item.contentDate,
                category = item.category,
                completed = wasDone || completed,
                // Keep the first verdict: a later "correct" after the answer was revealed does not overwrite it.
                correct = old?.correct ?: correct,
                attempts = maxOf(old?.attempts ?: 0, (attempts ?: 0).coerceIn(0, 50)),
                hintsUsed = maxOf(old?.hintsUsed ?: 0, (hintsUsed ?: 0).coerceIn(0, 10)),
                language = language?.take(10) ?: old?.language,
                ageBand = ageBand?.take(10) ?: old?.ageBand,
                completedAt = old?.completedAt ?: if (completed) now else null,
                updatedAt = now,
            ),
        )
        if (!wasDone && saved.completed) log.info("Daily content completed category={} itemId={}", item.category, itemId)
        return saved
    }

    fun setFavorite(parentId: Long, itemId: Long, favorite: Boolean) {
        publishedItem(itemId)
        if (favorite) progress.addFavorite(parentId, itemId) else progress.removeFavorite(parentId, itemId)
    }

    fun favorites(parentId: Long): List<DailyItemView> =
        progress.favoriteItemIds(parentId).mapNotNull { id -> items.findById(id) }.map { view(parentId, it, it.contentDate != today(), progress.find(parentId, it.id)) }

    /** A published item that can be shown today (not a future date). */
    fun publishedItem(itemId: Long): DailyContentItem {
        val item = items.findById(itemId) ?: throw DailyItemNotFoundException("Item not found")
        if (item.status != DailyItemStatus.PUBLISHED || item.contentDate.isAfter(today())) throw DailyItemNotFoundException("Item not found")
        return item
    }

    // ------------------------------------------------------------------------------------------------ admin

    data class ModelTrial(
        val model: String,
        val category: DailyCategory,
        val accepted: Boolean,
        val reason: String?,
        val payload: ObjectNode?,
        val kuralNumber: Int?,
        val millis: Long,
    )

    /**
     * Admin model comparison: generates [categories] with every model in [modelNames] through exactly the same prompt and
     * checks. Nothing is saved or published (history is read only for the duplicate check).
     */
    fun compareModels(modelNames: List<String>, categories: List<DailyCategory>, date: LocalDate = today()): List<ModelTrial> {
        val kuralPick = if (DailyCategory.THIRUKKURAL in categories) runCatching { kurals.next() }.getOrNull() else null
        val proverb = if (DailyCategory.PROVERB in categories) runCatching { proverbs.next() }.getOrNull() else null
        return modelNames.flatMap { name ->
            val model = generator.model(name)
            categories.map { category ->
                val started = System.nanoTime()
                val history = if (category == DailyCategory.THIRUKKURAL) emptyList() else items.allFingerprints(category)
                val outcome = generator.generate(
                    category, date, history, kuralPick?.kural?.takeIf { category == DailyCategory.THIRUKKURAL }, model,
                    proverb = proverb?.takeIf { category == DailyCategory.PROVERB },
                )
                val ms = (System.nanoTime() - started) / 1_000_000
                when (outcome) {
                    is GenerationOutcome.Accepted -> ModelTrial(model.name, category, true, outcome.notes, outcome.payload, kuralPick?.kural?.number, ms)
                    is GenerationOutcome.Rejected -> ModelTrial(model.name, category, false, outcome.reason, null, null, ms)
                }
            }
        }
    }

    fun adminItems(from: LocalDate, to: LocalDate) = items.findBetween(from, to)

    fun adminRuns(date: LocalDate) = items.runs(date)

    fun adminFind(itemId: Long) = items.findById(itemId) ?: throw DailyItemNotFoundException("Item not found")

    fun setStatus(itemId: Long, status: DailyItemStatus?, review: DailyReviewStatus?, admin: String): DailyContentItem {
        val item = adminFind(itemId)
        val now = Instant.now()
        return items.update(
            item.copy(
                status = status ?: item.status,
                publishedAt = if (status == DailyItemStatus.PUBLISHED) (item.publishedAt ?: now) else item.publishedAt,
                reviewStatus = review ?: item.reviewStatus,
                reviewedBy = if (review != null) admin else item.reviewedBy,
                reviewedAt = if (review != null) now else item.reviewedAt,
                updatedAt = now,
            ),
        )
    }

    /** Admin edits the texts (e.g. a translation). Re-checked for structure, language and safety before saving. */
    fun updatePayload(itemId: Long, payload: ObjectNode, admin: String): DailyContentItem {
        val item = adminFind(itemId)
        val spec = DailyCategorySpecs.of(item.category)
        val kural = item.thirukkuralNumber?.let { kurals.find(it) }
        val proverb = item.proverbId?.let { proverbs.find(it) }
        when (val result = generator.check(spec, payload, emptyList(), kural, checkDuplicates = false, solve = false, proverb = proverb)) {
            is GenerationOutcome.Rejected -> throw IllegalArgumentException(result.reason)
            is GenerationOutcome.Accepted -> {
                val now = Instant.now()
                return items.update(
                    item.copy(
                        payload = payload,
                        fingerprint = if (kural == null && proverb == null) result.fingerprint else item.fingerprint,
                        verificationStatus = if (kural != null || proverb != null) DailyVerification.SOURCE_TEXT else DailyVerification.ADMIN_EDITED,
                        reviewedBy = admin, reviewedAt = now, updatedAt = now,
                        validationNotes = "edited by admin; " + result.notes,
                    ),
                )
            }
        }
    }

    companion object {
        const val PROVERB_SOURCE = "Tamil Wikiquote — தமிழ்ப் பழமொழிகளும் சொலவடைகளும் (CC BY-SA 4.0)"
        const val PROVERB_SOURCE_URL = "https://ta.wikiquote.org/wiki/தமிழ்ப்_பழமொழிகளும்_சொலவடைகளும்"
    }
}
