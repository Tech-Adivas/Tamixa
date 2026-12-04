package com.tamixa.infrastructure.persistence

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import org.springframework.data.jpa.repository.JpaRepository
import java.time.Instant

/** Admin Activity Library: a reusable activity (game type, settings, Tamixa's lines) to copy into any story. */
@Entity
@Table(name = "activity_templates")
class ActivityTemplateEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "name", nullable = false, length = 200)
    var name: String,

    @Column(name = "activity_type", nullable = false, length = 60)
    var activityType: String,

    @Column(name = "language", length = 10)
    var language: String? = null,

    /** The activity as Admin edits it (StoryActivityEdit in admin/src/lib/interactive-characters.ts). */
    @Column(name = "configuration", nullable = false, columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    var configuration: Map<String, Any?> = emptyMap(),

    @Column(name = "created_by", length = 255)
    val createdBy: String? = null,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
)

interface ActivityTemplateJpaRepository : JpaRepository<ActivityTemplateEntity, Long> {
    fun findAllByOrderByUpdatedAtDesc(): List<ActivityTemplateEntity>
    fun findAllByActivityTypeOrderByUpdatedAtDesc(activityType: String): List<ActivityTemplateEntity>
}
