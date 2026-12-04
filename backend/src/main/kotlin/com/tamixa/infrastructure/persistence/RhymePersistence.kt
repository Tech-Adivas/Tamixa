package com.tamixa.infrastructure.persistence

import com.tamixa.application.port.RhymeAudioRepositoryPort
import com.tamixa.application.port.RhymeRepositoryPort
import com.tamixa.domain.rhyme.Rhyme
import com.tamixa.domain.rhyme.RhymeAudio
import com.tamixa.domain.rhyme.RhymeAudioStatus
import com.tamixa.domain.rhyme.RhymeCopyrightStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component
import java.time.Instant

@Entity
@Table(name = "rhymes")
class RhymeEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) val id: Long = 0,
    @Column(nullable = false, length = 200) val title: String,
    @Column(nullable = false, length = 220, unique = true) val slug: String,
    @Column(nullable = false, columnDefinition = "TEXT") val lyrics: String,
    @Column(name = "lyrics_version", nullable = false) val lyricsVersion: Int = 1,
    @Column(nullable = false, length = 10) val language: String = "en",
    @Column(nullable = false, length = 40) val category: String = "classic",
    @Column(length = 500) val description: String? = null,
    @Column(name = "cover_image", length = 512) val coverImage: String? = null,
    @Column(name = "age_min", nullable = false) val ageMin: Int = 2,
    @Column(name = "age_max", nullable = false) val ageMax: Int = 8,
    @Enumerated(EnumType.STRING) @Column(name = "copyright_status", nullable = false, length = 20)
    val copyrightStatus: RhymeCopyrightStatus,
    @Column(name = "copyright_source", nullable = false, length = 500) val copyrightSource: String,
    @Column(name = "is_published", nullable = false) val isPublished: Boolean = false,
    @Column(name = "sort_order", nullable = false) val sortOrder: Int = 0,
    @Column(name = "created_at", nullable = false) val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false) val updatedAt: Instant = Instant.now(),
) {
    fun toDomain() = Rhyme(
        id, title, slug, lyrics, lyricsVersion, language, category, description, coverImage, ageMin, ageMax,
        copyrightStatus, copyrightSource, isPublished, sortOrder, createdAt, updatedAt,
    )

    companion object {
        fun from(r: Rhyme) = RhymeEntity(
            r.id, r.title, r.slug, r.lyrics, r.lyricsVersion, r.language, r.category, r.description, r.coverImage,
            r.ageMin, r.ageMax, r.copyrightStatus, r.copyrightSource, r.isPublished, r.sortOrder, r.createdAt, r.updatedAt,
        )
    }
}

@Entity
@Table(name = "rhyme_audio")
class RhymeAudioEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) val id: Long = 0,
    @Column(name = "rhyme_id", nullable = false) val rhymeId: Long,
    @Column(name = "voice_profile_id") val voiceProfileId: Long? = null,
    @Column(name = "voice_key", nullable = false, length = 100) val voiceKey: String,
    @Column(name = "lyrics_version", nullable = false) val lyricsVersion: Int,
    @Column(name = "narration_config", nullable = false, length = 60) val narrationConfig: String,
    @Column(nullable = false, length = 40) val provider: String,
    @Column(nullable = false, length = 80) val model: String,
    @Column(name = "storage_path", nullable = false, length = 512) val storagePath: String,
    @Column(name = "duration_seconds", nullable = false) val durationSeconds: Int = 0,
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) val status: RhymeAudioStatus = RhymeAudioStatus.READY,
    @Column(name = "created_at", nullable = false) val createdAt: Instant = Instant.now(),
) {
    fun toDomain() = RhymeAudio(
        id, rhymeId, voiceProfileId, voiceKey, lyricsVersion, narrationConfig, provider, model, storagePath,
        durationSeconds, status, createdAt,
    )

    companion object {
        fun from(a: RhymeAudio) = RhymeAudioEntity(
            a.id, a.rhymeId, a.voiceProfileId, a.voiceKey, a.lyricsVersion, a.narrationConfig, a.provider, a.model,
            a.storagePath, a.durationSeconds, a.status, a.createdAt,
        )
    }
}

interface RhymeJpaRepository : JpaRepository<RhymeEntity, Long> {
    fun findBySlug(slug: String): RhymeEntity?
    fun findAllByOrderBySortOrderAscTitleAsc(): List<RhymeEntity>
    fun findByIsPublishedTrueOrderBySortOrderAscTitleAsc(): List<RhymeEntity>
}

interface RhymeAudioJpaRepository : JpaRepository<RhymeAudioEntity, Long> {
    fun findFirstByRhymeIdAndVoiceKeyAndLyricsVersionAndNarrationConfigAndProviderAndModel(
        rhymeId: Long,
        voiceKey: String,
        lyricsVersion: Int,
        narrationConfig: String,
        provider: String,
        model: String,
    ): RhymeAudioEntity?

    fun findByRhymeId(rhymeId: Long): List<RhymeAudioEntity>
}

@Component
class RhymeRepositoryAdapter(private val jpa: RhymeJpaRepository) : RhymeRepositoryPort {
    override fun save(rhyme: Rhyme): Rhyme = jpa.save(RhymeEntity.from(rhyme)).toDomain()
    override fun findById(id: Long): Rhyme? = jpa.findById(id).orElse(null)?.toDomain()
    override fun findBySlug(slug: String): Rhyme? = jpa.findBySlug(slug)?.toDomain()
    override fun findAll(): List<Rhyme> = jpa.findAllByOrderBySortOrderAscTitleAsc().map { it.toDomain() }
    override fun findPublished(): List<Rhyme> = jpa.findByIsPublishedTrueOrderBySortOrderAscTitleAsc().map { it.toDomain() }
    override fun deleteById(id: Long) = jpa.deleteById(id)
}

@Component
class RhymeAudioRepositoryAdapter(private val jpa: RhymeAudioJpaRepository) : RhymeAudioRepositoryPort {
    override fun find(
        rhymeId: Long,
        voiceKey: String,
        lyricsVersion: Int,
        narrationConfig: String,
        provider: String,
        model: String,
    ): RhymeAudio? = jpa.findFirstByRhymeIdAndVoiceKeyAndLyricsVersionAndNarrationConfigAndProviderAndModel(
        rhymeId, voiceKey, lyricsVersion, narrationConfig, provider, model,
    )?.toDomain()

    override fun save(audio: RhymeAudio): RhymeAudio = jpa.save(RhymeAudioEntity.from(audio)).toDomain()
    override fun findByRhymeId(rhymeId: Long): List<RhymeAudio> = jpa.findByRhymeId(rhymeId).map { it.toDomain() }
    override fun deleteByIds(ids: Collection<Long>) = jpa.deleteAllById(ids)
}
