package com.tamixa.application.port

/**
 * Stores cover animation bytes (GIF preferred; path convention uses .gif).
 * Path conventions: curated_cover_videos/{curatedStoryId}.gif, generated_cover_videos/{storyId}.gif
 * (served via same /api/v1/covers/ proxy).
 */
interface CoverVideoStoragePort {

    /**
     * Upload curated story cover animation (GIF). Returns path (e.g. curated_cover_videos/{id}.gif), or null if disabled.
     */
    fun storeCuratedCoverVideo(curatedStoryId: Long, animationBytes: ByteArray): String?

    /**
     * Upload generated story cover animation (GIF). Returns path (e.g. generated_cover_videos/{id}.gif), or null if disabled.
     */
    fun storeGeneratedCoverVideo(storyId: Long, animationBytes: ByteArray): String?

    /**
     * Upload an admin-made cover clip (MP4 or GIF) for a library story under a new, unique key
     * (`curated_cover_videos/{id}_{random}.{ext}`), so it never overwrites another environment's file in a shared
     * bucket. [extension] is `mp4` or `gif`. Returns the key, or null if storage failed.
     */
    fun storeUploadedCoverClip(curatedStoryId: Long, clipBytes: ByteArray, extension: String): String?

    /**
     * Upload a scene picture's moving clip (MP4) next to the story's pictures under a new, unique key
     * (`interactive_images/{storyId}/{name}_clip_{random}.mp4`, served by the covers proxy). Returns the key, or null
     * when storage failed or this storage can't.
     */
    fun storeSceneClip(libraryStoryId: Long, name: String, clipBytes: ByteArray): String? = null

    /**
     * Delete curated cover video at the given storage key (e.g. curated_cover_videos/33.gif or .mp4). No-op if key is null/blank.
     */
    fun deleteCuratedCoverVideo(storageKey: String?)

    /**
     * Delete generated cover video at the given storage key (e.g. generated_cover_videos/42.gif). No-op if key is null/blank.
     */
    fun deleteGeneratedCoverVideo(storageKey: String?)
}
