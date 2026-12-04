package com.tamixa.application.port

import com.tamixa.domain.daily.DailyAudio
import com.tamixa.domain.daily.DailyCategory
import com.tamixa.domain.daily.DailyContentItem
import com.tamixa.domain.daily.DailyContentRun
import com.tamixa.domain.daily.DailyProgress
import com.tamixa.domain.daily.KuralVerification
import com.tamixa.domain.daily.Thirukkural
import java.time.LocalDate

interface DailyContentRepositoryPort {
    fun findPublished(date: LocalDate): List<DailyContentItem>
    fun findPublished(date: LocalDate, category: DailyCategory): DailyContentItem?
    fun findById(id: Long): DailyContentItem?
    fun findBetween(from: LocalDate, to: LocalDate): List<DailyContentItem>

    /** Most recent items of a category (any status) for duplicate detection and "avoid these" prompts. */
    fun recentFingerprints(category: DailyCategory, limit: Int): List<String>
    fun allFingerprints(category: DailyCategory): List<String>

    /** Latest published item of a category before [date] (fallback when today's generation failed). */
    fun latestPublishedBefore(category: DailyCategory, date: LocalDate): DailyContentItem?

    /** Inserts; throws [DuplicateDailyItemException] when another PUBLISHED item already exists for that date/category. */
    fun save(item: DailyContentItem): DailyContentItem
    fun update(item: DailyContentItem): DailyContentItem

    fun saveRun(run: DailyContentRun): DailyContentRun
    fun runs(date: LocalDate): List<DailyContentRun>
    fun runCount(date: LocalDate, category: DailyCategory): Int

    // Thirukkural rotation
    fun kuralCurrentCycle(): Int
    fun publishedKuralNumbers(cycle: Int): Set<Int>
    fun lastPublishedKuralNumber(): Int?
}

class DuplicateDailyItemException(message: String) : RuntimeException(message)

interface ThirukkuralRepositoryPort {
    fun findByNumber(number: Int): Thirukkural?
    fun findByStatus(status: KuralVerification, page: Int, size: Int): List<Thirukkural>
    fun countByStatus(status: KuralVerification): Long
    fun verifiedNumbers(): List<Int>
    fun save(kural: Thirukkural): Thirukkural
}

interface TamilProverbRepositoryPort {
    fun findById(id: Long): com.tamixa.domain.daily.TamilProverb?
    /** Random proverbs with [status] that were never published. */
    fun randomUnused(status: com.tamixa.domain.daily.ProverbStatus, limit: Int): List<com.tamixa.domain.daily.TamilProverb>
    fun countUnused(status: com.tamixa.domain.daily.ProverbStatus): Long
    fun countByStatus(status: com.tamixa.domain.daily.ProverbStatus): Long
    fun findByStatus(status: com.tamixa.domain.daily.ProverbStatus, page: Int, size: Int): List<com.tamixa.domain.daily.TamilProverb>
    fun save(proverb: com.tamixa.domain.daily.TamilProverb): com.tamixa.domain.daily.TamilProverb
}

interface DailyProgressRepositoryPort {
    fun find(parentId: Long, itemId: Long): DailyProgress?
    fun forDate(parentId: Long, date: LocalDate): List<DailyProgress>
    fun save(progress: DailyProgress): DailyProgress

    /** Distinct dates (newest first) on which the family completed at least one item. */
    fun completedDates(parentId: Long, limit: Int): List<LocalDate>

    fun favoriteItemIds(parentId: Long): List<Long>
    fun isFavorite(parentId: Long, itemId: Long): Boolean
    fun addFavorite(parentId: Long, itemId: Long)
    fun removeFavorite(parentId: Long, itemId: Long)

    fun findAudio(itemId: Long, language: String, part: String): DailyAudio?
    fun saveAudio(audio: DailyAudio): DailyAudio
}
