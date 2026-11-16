package com.tamixa.infrastructure.cdn

import com.tamixa.application.port.CoverVideoStoragePort
import com.tamixa.infrastructure.config.AppProperties
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component
import software.amazon.awssdk.core.sync.RequestBody
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest
import software.amazon.awssdk.services.s3.model.PutObjectRequest

/**
 * Stores cover animations (GIF) in S3. Paths: curated_cover_videos/{curatedStoryId}.gif, generated_cover_videos/{storyId}.gif
 */
@Component
@ConditionalOnProperty(name = ["app.storage.type"], havingValue = "s3")
class S3CoverVideoStorageAdapter(
    private val s3Client: S3Client,
    private val appProperties: AppProperties
) : CoverVideoStoragePort {

    private val log = LoggerFactory.getLogger(javaClass)
    private val bucket get() = appProperties.storage.effectiveS3Bucket

    override fun storeCuratedCoverVideo(curatedStoryId: Long, animationBytes: ByteArray): String? {
        val key = "curated_cover_videos/$curatedStoryId.gif"
        return try {
            s3Client.putObject(
                PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType("image/gif")
                    .build(),
                RequestBody.fromBytes(animationBytes)
            )
            log.info("Stored curated cover GIF for story {} at {} ({} bytes)", curatedStoryId, key, animationBytes.size)
            key
        } catch (e: Exception) {
            log.warn("Failed to store curated cover GIF for story {}: {}", curatedStoryId, e.message)
            null
        }
    }

    override fun storeGeneratedCoverVideo(storyId: Long, animationBytes: ByteArray): String? {
        val key = "generated_cover_videos/$storyId.gif"
        return try {
            s3Client.putObject(
                PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType("image/gif")
                    .build(),
                RequestBody.fromBytes(animationBytes)
            )
            log.info("Stored generated cover GIF for story {} at {} ({} bytes)", storyId, key, animationBytes.size)
            key
        } catch (e: Exception) {
            log.warn("Failed to store generated cover GIF for story {}: {}", storyId, e.message)
            null
        }
    }

    override fun storeUploadedCoverClip(curatedStoryId: Long, clipBytes: ByteArray, extension: String): String? {
        val ext = extension.lowercase()
        val contentType = when (ext) {
            "mp4" -> "video/mp4"
            "gif" -> "image/gif"
            else -> throw IllegalArgumentException("Unsupported cover clip extension: $extension")
        }
        val suffix = java.util.UUID.randomUUID().toString().replace("-", "").take(12)
        val key = "curated_cover_videos/${curatedStoryId}_$suffix.$ext"
        return try {
            s3Client.putObject(
                PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType(contentType)
                    .build(),
                RequestBody.fromBytes(clipBytes)
            )
            log.info("Stored uploaded cover clip for story {} at {} ({} bytes)", curatedStoryId, key, clipBytes.size)
            key
        } catch (e: Exception) {
            log.warn("Failed to store uploaded cover clip for story {}: {}", curatedStoryId, e.message)
            null
        }
    }

    override fun storeSceneClip(libraryStoryId: Long, name: String, clipBytes: ByteArray): String? {
        val safeName = name.replace(Regex("[^A-Za-z0-9_-]"), "_").take(80)
        val suffix = java.util.UUID.randomUUID().toString().replace("-", "").take(12)
        val key = "interactive_images/$libraryStoryId/${safeName}_clip_$suffix.mp4"
        return try {
            s3Client.putObject(
                PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .contentType("video/mp4")
                    .build(),
                RequestBody.fromBytes(clipBytes)
            )
            log.info("Stored scene clip for story {} at {} ({} bytes)", libraryStoryId, key, clipBytes.size)
            key
        } catch (e: Exception) {
            log.warn("Failed to store scene clip for story {}: {}", libraryStoryId, e.message)
            null
        }
    }

    override fun deleteCuratedCoverVideo(storageKey: String?) {
        if (storageKey.isNullOrBlank()) return
        val key = storageKey.trim()
        if (!key.startsWith("curated_cover_videos/")) return
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build())
            log.info("Deleted curated cover video from S3: {}", key)
        } catch (e: Exception) {
            log.warn("Failed to delete curated cover video {}: {}", key, e.message)
        }
    }

    override fun deleteGeneratedCoverVideo(storageKey: String?) {
        if (storageKey.isNullOrBlank()) return
        val key = storageKey.trim()
        if (!key.startsWith("generated_cover_videos/")) return
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build())
            log.info("Deleted generated cover video from S3: {}", key)
        } catch (e: Exception) {
            log.warn("Failed to delete generated cover video {}: {}", key, e.message)
        }
    }
}
