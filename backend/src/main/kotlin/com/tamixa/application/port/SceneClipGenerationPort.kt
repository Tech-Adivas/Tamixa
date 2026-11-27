package com.tamixa.application.port

/**
 * Turns one story picture into a short moving clip (image-to-video) for the narration player.
 * Implemented by [com.tamixa.infrastructure.gemini.VeoLiteCoverVideoClient] when `app.scene-clips.enabled=true`.
 */
interface SceneClipGenerationPort {

    /**
     * Animate [imageBytes] (the clip's first frame) as described by [motionPrompt]. The whole picture stays in view of
     * a square player. Returns MP4 bytes, or null when generation fails.
     */
    fun generateSceneClip(imageBytes: ByteArray, motionPrompt: String): ByteArray?
}
