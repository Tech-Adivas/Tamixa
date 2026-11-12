package com.tamixa.activities

import org.jetbrains.compose.resources.DrawableResource

/**
 * Central map from activity data to bundled media. UI never names a media file directly.
 *
 * Tutorial clips (5–15 s, looping, no baked-in text — instructions come from [TutorialStep] so they translate):
 *   file:   mobile/composeApp/src/commonMain/composeResources/files/activities/<clip>.mp4
 *   clip:   activity_<activity id with '_' for '-'>_step_<NN>   e.g. activity_jumping_frog_step_01
 *   then:   add the clip name to [bundledClips].
 * Until a clip is bundled, the step's animated [CraftScene] (Compose) is shown instead, with the same guide overlays.
 *
 * Thumbnails / hero art (optional): add a WebP to composeResources/drawable as activity_<id>_thumb / activity_<id>_hero
 * and map the key in [images]. Without art, cards show the activity emoji on its tint.
 */
object ActivityMediaRegistry {
    const val CLIP_DIR = "files/activities"

    fun clipName(activityId: String, stepNumber: Int): String =
        "activity_${activityId.replace('-', '_')}_step_${stepNumber.toString().padStart(2, '0')}"

    fun thumbnailKey(activityId: String) = "activity_${activityId.replace('-', '_')}_thumb"
    fun heroKey(activityId: String) = "activity_${activityId.replace('-', '_')}_hero"

    /** Clip names that have an .mp4 in [CLIP_DIR]. Empty: all tutorials use the animated scenes for now. */
    private val bundledClips: Set<String> = emptySet()

    /** Image keys with bundled art. */
    private val images: Map<String, DrawableResource> = emptyMap()

    /** Compose-resources path of the step's video, or null to use the animated scene. */
    fun videoPath(clip: String): String? = if (clip in bundledClips) "$CLIP_DIR/$clip.mp4" else null

    fun image(key: String): DrawableResource? = images[key]
}
