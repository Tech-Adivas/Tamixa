package com.tamixa.api.playback.dto

data class PositionResponse(
    val positionSeconds: Int,
    /** Interactive stories: scene to resume at (null = from the start). */
    val currentSegmentId: String? = null,
    val completedActivities: List<String> = emptyList(),
    val completed: Boolean = false,
)
