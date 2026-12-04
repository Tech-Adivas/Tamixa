package com.tamixa.api.admin.dto

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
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
    /** "Play the story": one cover-style picture per option of each decision (written to the choice's imageUrl). */
    val choiceImages: Boolean = false,
    /**
     * Picture-book pictures that follow the narration: [picturesPerScene] pictures per story scene (null = about one
     * per 9 s of narration, 4..12), each of one moment, written to the scene's `pictures` with the moment's start (`at`).
     */
    val scenePictures: Boolean = false,
    @field:Min(1)
    @field:Max(12)
    val picturesPerScene: Int? = null,
    /**
     * A portrait per character (written to the character's imageUrl); with [segmentIds], only the characters with
     * those ids are drawn.
     */
    val characterImages: Boolean = false,
    /**
     * With [characterImages]: a pose picture instead of the portrait, written to the character's `poses.<pose>`:
     * "thinking" (shown when the story pauses for a decision) or a character-select turntable frame ("turn_0" …
     * "turn_315", "hello_1".."hello_3").
     */
    @field:Size(max = 30)
    val characterPose: String? = null,
)
