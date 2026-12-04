package com.tamixa.domain.daily

import com.fasterxml.jackson.databind.node.ObjectNode
import java.time.Instant
import java.time.LocalDate

/** The seven Daily Discovery categories, in the order the app shows them. */
enum class DailyCategory(val code: String) {
    RIDDLE("RIDDLE"),
    TONGUE_TWISTER("TONGUE_TWISTER"),
    WORD_OF_THE_DAY("WORD_OF_THE_DAY"),
    AFFIRMATION("AFFIRMATION"),
    BRAIN_TEASER("BRAIN_TEASER"),
    PROVERB("PROVERB"),
    THIRUKKURAL("THIRUKKURAL");

    companion object {
        fun fromCode(code: String?): DailyCategory? = entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) }
    }
}

enum class DailyItemStatus { PUBLISHED, UNPUBLISHED }

enum class DailyReviewStatus { NOT_REVIEWED, APPROVED, REJECTED }

object DailyVerification {
    /** Passed every automated check (structure, language, safety, duplicates, logic, source link). Not human-reviewed. */
    const val AUTOMATED = "AUTOMATED_CHECKS_PASSED"

    /** Thirukkural: the couplet is the verified source text; only the explanations are AI-written. */
    const val SOURCE_TEXT = "SOURCE_TEXT_VERIFIED"

    /** An admin edited the text. */
    const val ADMIN_EDITED = "ADMIN_EDITED"
}

/**
 * One generated daily item. [payload] holds the category's fields with every child-facing text as {"ta": …, "en": …}.
 * For THIRUKKURAL the couplet is NOT in the payload: it is always read from [Thirukkural] by [thirukkuralNumber].
 */
data class DailyContentItem(
    val id: Long = 0,
    val contentDate: LocalDate,
    val category: DailyCategory,
    val status: DailyItemStatus,
    val payload: ObjectNode,
    val fingerprint: String,
    val topic: String? = null,
    val difficulty: String? = null,
    val ageMin: Int = 1,
    val ageMax: Int = 15,
    val thirukkuralNumber: Int? = null,
    val kuralCycle: Int? = null,
    /** PROVERB: the sourced proverb this item explains (the text is never in the payload). */
    val proverbId: Long? = null,
    val sourceName: String? = null,
    val sourceUrl: String? = null,
    val verificationStatus: String,
    val reviewStatus: DailyReviewStatus = DailyReviewStatus.NOT_REVIEWED,
    val reviewedBy: String? = null,
    val reviewedAt: Instant? = null,
    val generatedBy: String,
    val generationAttempts: Int = 1,
    val validationNotes: String? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
    val publishedAt: Instant? = null,
)

enum class RunOutcome { PUBLISHED, REJECTED, ERROR }

/** One generation attempt (kept as history, including rejections and their reasons). */
data class DailyContentRun(
    val id: Long = 0,
    val contentDate: LocalDate,
    val category: DailyCategory,
    val attempt: Int,
    val outcome: RunOutcome,
    val reason: String?,
    val itemId: Long?,
    val triggeredBy: String,
    val createdAt: Instant = Instant.now(),
)

enum class KuralVerification { VERIFIED, NEEDS_REVIEW }

/** One authentic Thirukkural couplet. [line1]/[line2] are null until the text is verified. */
data class Thirukkural(
    val number: Int,
    val chapterNumber: Int,
    val chapterNameTa: String,
    val chapterNameEn: String,
    val sectionNumber: Int,
    val sectionNameTa: String,
    val sectionNameEn: String,
    val iyalNameTa: String,
    val iyalNameEn: String,
    val line1: String?,
    val line2: String?,
    val sourceALine1: String,
    val sourceALine2: String,
    val sourceBLine1: String,
    val sourceBLine2: String,
    val verificationStatus: KuralVerification,
    val verificationNote: String?,
    val verifiedBy: String?,
    val verifiedAt: Instant?,
) {
    val verified: Boolean get() = verificationStatus == KuralVerification.VERIFIED && line1 != null && line2 != null
}

enum class ProverbStatus { CANDIDATE, APPROVED, EXCLUDED }

/** A genuine Tamil proverb from the sourced list; [text] is exactly as in the source. */
data class TamilProverb(
    val id: Long,
    val text: String,
    val note: String?,
    val status: ProverbStatus,
    val statusReason: String?,
    val screenedBy: String?,
    val screenedAt: Instant?,
)

/** A family's progress on one item. */
data class DailyProgress(
    val id: Long = 0,
    val parentId: Long,
    val itemId: Long,
    val contentDate: LocalDate,
    val category: DailyCategory,
    val completed: Boolean = false,
    val correct: Boolean? = null,
    val attempts: Int = 0,
    val hintsUsed: Int = 0,
    val language: String? = null,
    val ageBand: String? = null,
    val completedAt: Instant? = null,
    val updatedAt: Instant = Instant.now(),
)

data class DailyAudio(
    val itemId: Long,
    val language: String,
    val part: String,
    val textHash: String,
    val storagePath: String,
    val durationSeconds: Int,
)

/** Age bands for age-adapted explanations (the same item for everyone, explained for each band). */
enum class AgeBand(val code: String, val min: Int, val max: Int) {
    TODDLER("1-3", 1, 3),
    EARLY("4-7", 4, 7),
    MIDDLE("8-11", 8, 11),
    TEEN("12-15", 12, 15);

    companion object {
        fun fromCode(code: String?): AgeBand? = entries.firstOrNull { it.code == code?.trim() }
        fun forAge(age: Int): AgeBand = entries.firstOrNull { age in it.min..it.max } ?: if (age < 1) TODDLER else TEEN
    }
}
