package com.tamixa.api.admin.dto

import jakarta.validation.constraints.Size

/**
 * Pictures for an interactive story; [segmentIds] empty or null means every question — or, with [allScenes], every
 * story scene (picture-book playback: each scene shows its own picture while it is narrated).
 */
data class InteractiveQuestionImagesRequest(
    @field:Size(max = 50)
    val segmentIds: List<@Size(max = 100) String>? = null,
    @field:Size(max = 2000)
    val customPrompt: String? = null,
    val allScenes: Boolean = false,
)
