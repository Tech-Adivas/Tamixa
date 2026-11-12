package com.tamixa.infrastructure.persistence

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import com.tamixa.application.port.DailyContentRepositoryPort
import com.tamixa.application.port.DailyProgressRepositoryPort
import com.tamixa.application.port.DuplicateDailyItemException
import com.tamixa.application.port.ThirukkuralRepositoryPort
import com.tamixa.domain.daily.DailyAudio
import com.tamixa.domain.daily.DailyCategory
import com.tamixa.domain.daily.DailyContentItem
import com.tamixa.domain.daily.DailyContentRun
import com.tamixa.domain.daily.DailyItemStatus
import com.tamixa.domain.daily.DailyProgress
import com.tamixa.domain.daily.DailyReviewStatus
import com.tamixa.domain.daily.KuralVerification
import com.tamixa.domain.daily.RunOutcome
import com.tamixa.domain.daily.Thirukkural
import jakarta.persistence.Column
import jakarta.persistence.Embeddable
import jakarta.persistence.EmbeddedId
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.PageRequest
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Component
import java.io.Serializable
import java.time.Instant
import java.time.LocalDate

// ------------------------------------------------------------------------------------------------ entities

@Entity
@Table(name = "daily_content_item")
class DailyContentItemEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) val id: Long = 0,
    @Column(name = "content_date", nullable = false) val contentDate: LocalDate,
    @Column(nullable = false, length = 40) val category: String,
    @Column(nullable = false, length = 20) val status: String,
    @JdbcTypeCode(SqlTypes.JSON) @Column(nullable = false, columnDefinition = "jsonb") val payload: String,
    @Column(nullable = false, length = 600) val fingerprint: String,
    @Column(length = 80) val topic: String? = null,
    @Column(length = 10) val difficulty: String? = null,
    @Column(name = "age_min", nullable = false) val ageMin: Int = 1,
    @Column(name = "age_max", nullable = false) val ageMax: Int = 15,
    @Column(name = "thirukkural_number") val thirukkuralNumber: Int? = null,
    @Column(name = "kural_cycle") val kuralCycle: Int? = null,
    @Column(name = "proverb_id") val proverbId: Long? = null,
    @Column(name = "source_name", length = 200) val sourceName: String? = null,
    @Column(name = "source_url", length = 600) val sourceUrl: String? = null,
    @Column(name = "verification_status", nullable = false, length = 40) val verificationStatus: String,
    @Column(name = "review_status", nullable = false, length = 20) val reviewStatus: String = "NOT_REVIEWED",
    @Column(name = "reviewed_by", length = 200) val reviewedBy: String? = null,
    @Column(name = "reviewed_at") val reviewedAt: Instant? = null,
    @Column(name = "generated_by", nullable = false, length = 80) val generatedBy: String,
    @Column(name = "generation_attempts", nullable = false) val generationAttempts: Int = 1,
    @Column(name = "validation_notes", columnDefinition = "text") val validationNotes: String? = null,
    @Column(name = "created_at", nullable = false) val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false) val updatedAt: Instant = Instant.now(),
    @Column(name = "published_at") val publishedAt: Instant? = null,
)

@Entity
@Table(name = "daily_content_run")
class DailyContentRunEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) val id: Long = 0,
    @Column(name = "content_date", nullable = false) val contentDate: LocalDate,
    @Column(nullable = false, length = 40) val category: String,
    @Column(nullable = false) val attempt: Int,
    @Column(nullable = false, length = 20) val outcome: String,
    @Column(columnDefinition = "text") val reason: String? = null,
    @Column(name = "item_id") val itemId: Long? = null,
    @Column(name = "triggered_by", nullable = false, length = 80) val triggeredBy: String,
    @Column(name = "created_at", nullable = false) val createdAt: Instant = Instant.now(),
)

@Entity
@Table(name = "thirukkural")
class ThirukkuralEntity(
    @Id val number: Int,
    @Column(name = "chapter_number", nullable = false) val chapterNumber: Int,
    @Column(name = "chapter_name_ta", nullable = false) val chapterNameTa: String,
    @Column(name = "chapter_name_en", nullable = false) val chapterNameEn: String,
    @Column(name = "section_number", nullable = false) val sectionNumber: Int,
    @Column(name = "section_name_ta", nullable = false) val sectionNameTa: String,
    @Column(name = "section_name_en", nullable = false) val sectionNameEn: String,
    @Column(name = "iyal_name_ta", nullable = false) val iyalNameTa: String,
    @Column(name = "iyal_name_en", nullable = false) val iyalNameEn: String,
    @Column(columnDefinition = "text") val line1: String? = null,
    @Column(columnDefinition = "text") val line2: String? = null,
    @Column(name = "source_a_line1", nullable = false, columnDefinition = "text") val sourceALine1: String,
    @Column(name = "source_a_line2", nullable = false, columnDefinition = "text") val sourceALine2: String,
    @Column(name = "source_b_line1", nullable = false, columnDefinition = "text") val sourceBLine1: String,
    @Column(name = "source_b_line2", nullable = false, columnDefinition = "text") val sourceBLine2: String,
    @Column(name = "verification_status", nullable = false, length = 20) val verificationStatus: String,
    @Column(name = "verification_note", length = 300) val verificationNote: String? = null,
    @Column(name = "verified_by", length = 200) val verifiedBy: String? = null,
    @Column(name = "verified_at") val verifiedAt: Instant? = null,
) {
    fun toDomain() = Thirukkural(
        number, chapterNumber, chapterNameTa, chapterNameEn, sectionNumber, sectionNameTa, sectionNameEn, iyalNameTa, iyalNameEn,
        line1, line2, sourceALine1, sourceALine2, sourceBLine1, sourceBLine2,
        KuralVerification.valueOf(verificationStatus), verificationNote, verifiedBy, verifiedAt,
    )

    companion object {
        fun from(k: Thirukkural) = ThirukkuralEntity(
            k.number, k.chapterNumber, k.chapterNameTa, k.chapterNameEn, k.sectionNumber, k.sectionNameTa, k.sectionNameEn,
            k.iyalNameTa, k.iyalNameEn, k.line1, k.line2, k.sourceALine1, k.sourceALine2, k.sourceBLine1, k.sourceBLine2,
            k.verificationStatus.name, k.verificationNote, k.verifiedBy, k.verifiedAt,
        )
    }
}

@Entity
@Table(name = "daily_content_progress")
class DailyProgressEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) val id: Long = 0,
    @Column(name = "parent_id", nullable = false) val parentId: Long,
    @Column(name = "item_id", nullable = false) val itemId: Long,
    @Column(name = "content_date", nullable = false) val contentDate: LocalDate,
    @Column(nullable = false, length = 40) val category: String,
    @Column(nullable = false) val completed: Boolean = false,
    @Column val correct: Boolean? = null,
    @Column(nullable = false) val attempts: Int = 0,
    @Column(name = "hints_used", nullable = false) val hintsUsed: Int = 0,
    @Column(length = 10) val language: String? = null,
    @Column(name = "age_band", length = 10) val ageBand: String? = null,
    @Column(name = "completed_at") val completedAt: Instant? = null,
    @Column(name = "updated_at", nullable = false) val updatedAt: Instant = Instant.now(),
) {
    fun toDomain() = DailyProgress(
        id, parentId, itemId, contentDate, DailyCategory.valueOf(category), completed, correct, attempts, hintsUsed, language, ageBand, completedAt, updatedAt,
    )

    companion object {
        fun from(p: DailyProgress) = DailyProgressEntity(
            p.id, p.parentId, p.itemId, p.contentDate, p.category.name, p.completed, p.correct, p.attempts, p.hintsUsed, p.language, p.ageBand,
            p.completedAt, p.updatedAt,
        )
    }
}

class DailyFavoriteId(val parentId: Long = 0, val itemId: Long = 0) : Serializable {
    override fun equals(other: Any?) = other is DailyFavoriteId && other.parentId == parentId && other.itemId == itemId
    override fun hashCode() = 31 * parentId.hashCode() + itemId.hashCode()
}

@Entity
@IdClass(DailyFavoriteId::class)
@Table(name = "daily_content_favorite")
class DailyFavoriteEntity(
    @Id @Column(name = "parent_id") val parentId: Long = 0,
    @Id @Column(name = "item_id") val itemId: Long = 0,
    @Column(name = "created_at", nullable = false) val createdAt: Instant = Instant.now(),
)

@Embeddable
class DailyAudioId(
    @Column(name = "item_id") val itemId: Long = 0,
    @Column(length = 10) val language: String = "",
    @Column(length = 30) val part: String = "",
) : Serializable {
    override fun equals(other: Any?) = other is DailyAudioId && other.itemId == itemId && other.language == language && other.part == part
    override fun hashCode() = listOf(itemId, language, part).hashCode()
}

@Entity
@Table(name = "daily_content_audio")
class DailyAudioEntity(
    @EmbeddedId val id: DailyAudioId,
    @Column(name = "text_hash", nullable = false, length = 64) val textHash: String,
    @Column(name = "storage_path", nullable = false, length = 512) val storagePath: String,
    @Column(name = "duration_seconds", nullable = false) val durationSeconds: Int = 0,
    @Column(name = "created_at", nullable = false) val createdAt: Instant = Instant.now(),
)

@Entity
@Table(name = "tamil_proverb")
class TamilProverbEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) val id: Long = 0,
    @Column(nullable = false, length = 300) val text: String,
    @Column(length = 300) val note: String? = null,
    @Column(nullable = false, length = 20) val status: String,
    @Column(name = "status_reason", length = 400) val statusReason: String? = null,
    @Column(name = "screened_by", length = 200) val screenedBy: String? = null,
    @Column(name = "screened_at") val screenedAt: Instant? = null,
) {
    fun toDomain() = com.tamixa.domain.daily.TamilProverb(id, text, note, com.tamixa.domain.daily.ProverbStatus.valueOf(status), statusReason, screenedBy, screenedAt)
}

// ------------------------------------------------------------------------------------------------ repositories

interface DailyContentItemJpaRepository : JpaRepository<DailyContentItemEntity, Long> {
    fun findByContentDateAndStatus(date: LocalDate, status: String): List<DailyContentItemEntity>
    fun findFirstByContentDateAndCategoryAndStatus(date: LocalDate, category: String, status: String): DailyContentItemEntity?
    fun findByContentDateBetweenOrderByContentDateAscCategoryAscCreatedAtDesc(from: LocalDate, to: LocalDate): List<DailyContentItemEntity>
    fun findFirstByCategoryAndStatusAndContentDateLessThanOrderByContentDateDesc(category: String, status: String, date: LocalDate): DailyContentItemEntity?

    @Query("SELECT i.fingerprint FROM DailyContentItemEntity i WHERE i.category = :category ORDER BY i.createdAt DESC")
    fun fingerprints(@Param("category") category: String, page: org.springframework.data.domain.Pageable): List<String>

    @Query("SELECT i.fingerprint FROM DailyContentItemEntity i WHERE i.category = :category")
    fun allFingerprints(@Param("category") category: String): List<String>

    @Query("SELECT MAX(i.kuralCycle) FROM DailyContentItemEntity i WHERE i.thirukkuralNumber IS NOT NULL AND i.status = 'PUBLISHED'")
    fun maxKuralCycle(): Int?

    @Query("SELECT i.thirukkuralNumber FROM DailyContentItemEntity i WHERE i.kuralCycle = :cycle AND i.status = 'PUBLISHED' AND i.thirukkuralNumber IS NOT NULL")
    fun kuralNumbersInCycle(@Param("cycle") cycle: Int): List<Int>

    fun findFirstByThirukkuralNumberIsNotNullAndStatusOrderByContentDateDescCreatedAtDesc(status: String): DailyContentItemEntity?
}

interface DailyContentRunJpaRepository : JpaRepository<DailyContentRunEntity, Long> {
    fun findByContentDateOrderByCreatedAtDesc(date: LocalDate): List<DailyContentRunEntity>
    fun countByContentDateAndCategory(date: LocalDate, category: String): Int
}

interface ThirukkuralJpaRepository : JpaRepository<ThirukkuralEntity, Int> {
    fun findByVerificationStatusOrderByNumber(status: String, page: org.springframework.data.domain.Pageable): List<ThirukkuralEntity>
    fun countByVerificationStatus(status: String): Long

    @Query("SELECT k.number FROM ThirukkuralEntity k WHERE k.verificationStatus = 'VERIFIED' AND k.line1 IS NOT NULL AND k.line2 IS NOT NULL ORDER BY k.number")
    fun verifiedNumbers(): List<Int>
}

interface DailyProgressJpaRepository : JpaRepository<DailyProgressEntity, Long> {
    fun findByParentIdAndItemId(parentId: Long, itemId: Long): DailyProgressEntity?
    fun findByParentIdAndContentDate(parentId: Long, date: LocalDate): List<DailyProgressEntity>

    @Query("SELECT DISTINCT p.contentDate FROM DailyProgressEntity p WHERE p.parentId = :parentId AND p.completed = true ORDER BY p.contentDate DESC")
    fun completedDates(@Param("parentId") parentId: Long, page: org.springframework.data.domain.Pageable): List<LocalDate>
}

interface DailyFavoriteJpaRepository : JpaRepository<DailyFavoriteEntity, DailyFavoriteId> {
    fun findByParentIdOrderByCreatedAtDesc(parentId: Long): List<DailyFavoriteEntity>
}

interface DailyAudioJpaRepository : JpaRepository<DailyAudioEntity, DailyAudioId>

interface TamilProverbJpaRepository : JpaRepository<TamilProverbEntity, Long> {
    @Query(
        value = "SELECT * FROM tamil_proverb p WHERE p.status = :status AND NOT EXISTS " +
            "(SELECT 1 FROM daily_content_item i WHERE i.proverb_id = p.id AND i.status = 'PUBLISHED') ORDER BY random() LIMIT :limit",
        nativeQuery = true,
    )
    fun randomUnused(@Param("status") status: String, @Param("limit") limit: Int): List<TamilProverbEntity>

    @Query(
        value = "SELECT COUNT(*) FROM tamil_proverb p WHERE p.status = :status AND NOT EXISTS " +
            "(SELECT 1 FROM daily_content_item i WHERE i.proverb_id = p.id AND i.status = 'PUBLISHED')",
        nativeQuery = true,
    )
    fun countUnused(@Param("status") status: String): Long

    fun countByStatus(status: String): Long
    fun findByStatusOrderByScreenedAtDescIdAsc(status: String, page: org.springframework.data.domain.Pageable): List<TamilProverbEntity>
}

// ------------------------------------------------------------------------------------------------ adapters

@Component
class DailyContentRepositoryAdapter(
    private val items: DailyContentItemJpaRepository,
    private val runs: DailyContentRunJpaRepository,
    private val objectMapper: ObjectMapper,
) : DailyContentRepositoryPort {

    override fun findPublished(date: LocalDate) = items.findByContentDateAndStatus(date, PUBLISHED).map { it.toDomain() }

    override fun findPublished(date: LocalDate, category: DailyCategory) =
        items.findFirstByContentDateAndCategoryAndStatus(date, category.name, PUBLISHED)?.toDomain()

    override fun findById(id: Long) = items.findById(id).orElse(null)?.toDomain()

    override fun findBetween(from: LocalDate, to: LocalDate) =
        items.findByContentDateBetweenOrderByContentDateAscCategoryAscCreatedAtDesc(from, to).map { it.toDomain() }

    override fun recentFingerprints(category: DailyCategory, limit: Int) = items.fingerprints(category.name, PageRequest.of(0, limit))

    override fun allFingerprints(category: DailyCategory) = items.allFingerprints(category.name)

    override fun latestPublishedBefore(category: DailyCategory, date: LocalDate) =
        items.findFirstByCategoryAndStatusAndContentDateLessThanOrderByContentDateDesc(category.name, PUBLISHED, date)?.toDomain()

    override fun save(item: DailyContentItem): DailyContentItem = try {
        items.saveAndFlush(item.toEntity()).toDomain()
    } catch (e: DataIntegrityViolationException) {
        throw DuplicateDailyItemException("A published ${item.category} item already exists for ${item.contentDate}")
    }

    override fun update(item: DailyContentItem): DailyContentItem = try {
        items.saveAndFlush(item.toEntity()).toDomain()
    } catch (e: DataIntegrityViolationException) {
        throw DuplicateDailyItemException("A published ${item.category} item already exists for ${item.contentDate}")
    }

    override fun saveRun(run: DailyContentRun): DailyContentRun = runs.save(
        DailyContentRunEntity(run.id, run.contentDate, run.category.name, run.attempt, run.outcome.name, run.reason?.take(2000), run.itemId, run.triggeredBy, run.createdAt),
    ).let { it.toRunDomain() }

    override fun runs(date: LocalDate) = runs.findByContentDateOrderByCreatedAtDesc(date).map { it.toRunDomain() }

    override fun runCount(date: LocalDate, category: DailyCategory) = runs.countByContentDateAndCategory(date, category.name)

    override fun kuralCurrentCycle(): Int = items.maxKuralCycle() ?: 1

    override fun publishedKuralNumbers(cycle: Int): Set<Int> = items.kuralNumbersInCycle(cycle).toSet()

    override fun lastPublishedKuralNumber(): Int? =
        items.findFirstByThirukkuralNumberIsNotNullAndStatusOrderByContentDateDescCreatedAtDesc(PUBLISHED)?.thirukkuralNumber

    private fun DailyContentRunEntity.toRunDomain() =
        DailyContentRun(id, contentDate, DailyCategory.valueOf(category), attempt, RunOutcome.valueOf(outcome), reason, itemId, triggeredBy, createdAt)

    private fun DailyContentItemEntity.toDomain() = DailyContentItem(
        id = id,
        contentDate = contentDate,
        category = DailyCategory.valueOf(category),
        status = DailyItemStatus.valueOf(status),
        payload = objectMapper.readTree(payload) as ObjectNode,
        fingerprint = fingerprint,
        topic = topic,
        difficulty = difficulty,
        ageMin = ageMin,
        ageMax = ageMax,
        thirukkuralNumber = thirukkuralNumber,
        kuralCycle = kuralCycle,
        proverbId = proverbId,
        sourceName = sourceName,
        sourceUrl = sourceUrl,
        verificationStatus = verificationStatus,
        reviewStatus = DailyReviewStatus.valueOf(reviewStatus),
        reviewedBy = reviewedBy,
        reviewedAt = reviewedAt,
        generatedBy = generatedBy,
        generationAttempts = generationAttempts,
        validationNotes = validationNotes,
        createdAt = createdAt,
        updatedAt = updatedAt,
        publishedAt = publishedAt,
    )

    private fun DailyContentItem.toEntity() = DailyContentItemEntity(
        id = id,
        contentDate = contentDate,
        category = category.name,
        status = status.name,
        payload = objectMapper.writeValueAsString(payload),
        fingerprint = fingerprint.take(600),
        topic = topic?.take(80),
        difficulty = difficulty?.take(10),
        ageMin = ageMin,
        ageMax = ageMax,
        thirukkuralNumber = thirukkuralNumber,
        kuralCycle = kuralCycle,
        proverbId = proverbId,
        sourceName = sourceName?.take(200),
        sourceUrl = sourceUrl?.take(600),
        verificationStatus = verificationStatus,
        reviewStatus = reviewStatus.name,
        reviewedBy = reviewedBy,
        reviewedAt = reviewedAt,
        generatedBy = generatedBy,
        generationAttempts = generationAttempts,
        validationNotes = validationNotes,
        createdAt = createdAt,
        updatedAt = updatedAt,
        publishedAt = publishedAt,
    )

    private companion object {
        const val PUBLISHED = "PUBLISHED"
    }
}

@Component
class ThirukkuralRepositoryAdapter(private val repo: ThirukkuralJpaRepository) : ThirukkuralRepositoryPort {
    override fun findByNumber(number: Int) = repo.findById(number).orElse(null)?.toDomain()
    override fun findByStatus(status: KuralVerification, page: Int, size: Int) =
        repo.findByVerificationStatusOrderByNumber(status.name, PageRequest.of(page, size)).map { it.toDomain() }
    override fun countByStatus(status: KuralVerification) = repo.countByVerificationStatus(status.name)
    override fun verifiedNumbers() = repo.verifiedNumbers()
    override fun save(kural: Thirukkural) = repo.saveAndFlush(ThirukkuralEntity.from(kural)).toDomain()
}

@Component
class TamilProverbRepositoryAdapter(private val repo: TamilProverbJpaRepository) : com.tamixa.application.port.TamilProverbRepositoryPort {
    override fun findById(id: Long) = repo.findById(id).orElse(null)?.toDomain()
    override fun randomUnused(status: com.tamixa.domain.daily.ProverbStatus, limit: Int) = repo.randomUnused(status.name, limit).map { it.toDomain() }
    override fun countUnused(status: com.tamixa.domain.daily.ProverbStatus) = repo.countUnused(status.name)
    override fun countByStatus(status: com.tamixa.domain.daily.ProverbStatus) = repo.countByStatus(status.name)
    override fun findByStatus(status: com.tamixa.domain.daily.ProverbStatus, page: Int, size: Int) =
        repo.findByStatusOrderByScreenedAtDescIdAsc(status.name, PageRequest.of(page, size)).map { it.toDomain() }
    override fun save(proverb: com.tamixa.domain.daily.TamilProverb) = repo.saveAndFlush(
        TamilProverbEntity(proverb.id, proverb.text, proverb.note, proverb.status.name, proverb.statusReason?.take(400), proverb.screenedBy?.take(200), proverb.screenedAt),
    ).toDomain()
}

@Component
class DailyProgressRepositoryAdapter(
    private val progress: DailyProgressJpaRepository,
    private val favorites: DailyFavoriteJpaRepository,
    private val audio: DailyAudioJpaRepository,
) : DailyProgressRepositoryPort {
    override fun find(parentId: Long, itemId: Long) = progress.findByParentIdAndItemId(parentId, itemId)?.toDomain()
    override fun forDate(parentId: Long, date: LocalDate) = progress.findByParentIdAndContentDate(parentId, date).map { it.toDomain() }
    override fun save(progress: DailyProgress) = this.progress.saveAndFlush(DailyProgressEntity.from(progress)).toDomain()
    override fun completedDates(parentId: Long, limit: Int) = progress.completedDates(parentId, PageRequest.of(0, limit))

    override fun favoriteItemIds(parentId: Long) = favorites.findByParentIdOrderByCreatedAtDesc(parentId).map { it.itemId }
    override fun isFavorite(parentId: Long, itemId: Long) = favorites.existsById(DailyFavoriteId(parentId, itemId))
    override fun addFavorite(parentId: Long, itemId: Long) {
        if (!isFavorite(parentId, itemId)) favorites.save(DailyFavoriteEntity(parentId, itemId))
    }
    override fun removeFavorite(parentId: Long, itemId: Long) {
        if (isFavorite(parentId, itemId)) favorites.deleteById(DailyFavoriteId(parentId, itemId))
    }

    override fun findAudio(itemId: Long, language: String, part: String) =
        audio.findById(DailyAudioId(itemId, language, part)).orElse(null)?.let {
            DailyAudio(it.id.itemId, it.id.language, it.id.part, it.textHash, it.storagePath, it.durationSeconds)
        }

    override fun saveAudio(audio: DailyAudio): DailyAudio {
        this.audio.save(DailyAudioEntity(DailyAudioId(audio.itemId, audio.language, audio.part), audio.textHash, audio.storagePath, audio.durationSeconds))
        return audio
    }
}
