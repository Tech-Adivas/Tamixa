package com.tamixa.infrastructure.persistence

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "story_playback_position")
class StoryPlaybackPositionEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id", nullable = false)
    val parent: ParentEntity,

    @Column(name = "story_id", nullable = false)
    val storyId: Long,

    @Column(name = "story_source", nullable = false, length = 20)
    val storySource: String = "generated",

    @Column(name = "position_seconds", nullable = false)
    var positionSeconds: Int = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "child_id")
    val child: ChildEntity? = null,

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),

    /** Interactive stories: the scene (graph segment id) to resume at. */
    @Column(name = "current_segment_id", length = 120)
    var currentSegmentId: String? = null,

    /** Interactive stories: ids of the activity segments the child has finished. */
    @Column(name = "completed_activities", nullable = false, columnDefinition = "jsonb")
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    var completedActivities: List<String> = emptyList(),

    /** Set when the child reached the end of the story. */
    @Column(name = "completed_at")
    var completedAt: Instant? = null,
)
