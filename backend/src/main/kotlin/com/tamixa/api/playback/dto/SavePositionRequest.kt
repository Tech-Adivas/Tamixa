package com.tamixa.api.playback.dto

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class SavePositionRequest(
    @field:NotNull val storyId: Long,
    @field:NotNull val storySource: String,
    @field:Min(0) @field:Max(86400) val positionSeconds: Int,
    val childId: Long? = null,
    /** Interactive stories: the scene to resume at; null leaves the saved one unchanged. */
    @field:Size(max = 120) @field:Pattern(regexp = SEGMENT_ID_PATTERN)
    val currentSegmentId: String? = null,
    /**
     * Interactive stories: finished activity segment ids; null leaves the saved list unchanged. Each id is checked
     * against [SEGMENT_ID_PATTERN] in the service (invalid ids are dropped).
     */
    @field:Size(max = 100)
    val completedActivities: List<String>? = null,
    /** True once the child reached the end of the story. */
    val completed: Boolean? = null,
)

/** Graph segment ids: letters, digits, underscore and dash (as written by Admin). */
const val SEGMENT_ID_PATTERN = "^[A-Za-z0-9_\\-]+$"
