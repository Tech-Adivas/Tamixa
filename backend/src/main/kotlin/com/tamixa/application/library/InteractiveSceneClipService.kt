package com.tamixa.application.library

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import com.tamixa.api.ApiVersion
import com.tamixa.application.port.CoverVideoStoragePort
import com.tamixa.application.port.ProxyStoragePort
import com.tamixa.application.port.SceneClipGenerationPort
import com.tamixa.application.port.StoryLibraryRepositoryPort
import com.tamixa.domain.LibraryStory
import com.tamixa.infrastructure.config.AppProperties
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Service
import kotlin.math.abs

/**
 * Moving clips for picture-book scene pictures: each picture in `segments.{id}.pictures` is animated from itself
 * (image-to-video), stored next to it and saved as that picture's `videoUrl`. The app plays the clip over the still
 * picture; pictures without a clip stay still. Clips are made one at a time (the video API rate-limits parallel calls).
 * Spec: docs/specs/motion-scene-clips.md.
 */
@Service
class InteractiveSceneClipService(
    private val repository: StoryLibraryRepositoryPort,
    private val objectMapper: ObjectMapper,
    private val appProperties: AppProperties,
    @Autowired(required = false) private val clipGeneration: SceneClipGenerationPort? = null,
    @Autowired(required = false) private val clipStorage: CoverVideoStoragePort? = null,
    @Autowired(required = false) private val proxyStorage: ProxyStoragePort? = null,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    data class ClipResult(val picture: String, val videoUrl: String? = null, val status: String, val message: String? = null)

    data class SceneClipsResult(val generated: List<ClipResult>, val failed: List<ClipResult>, val skipped: List<ClipResult>)

    private data class Target(val segmentId: String, val index: Int, val imageUrl: String, val shot: String?) {
        val ref get() = "$segmentId#pic_${index + 1}"
    }

    /**
     * Makes clips for the pictures of [segmentIds] (story-graph scene ids) of story [storyId], in scene and picture
     * order, at most [maxClips] in this request. Pictures that already have a clip are skipped unless [overwrite].
     * [motionNote] is added to every clip's prompt (e.g. "slow and dreamy").
     */
    fun generateSceneClips(
        storyId: Long,
        segmentIds: List<String>,
        maxClips: Int?,
        overwrite: Boolean,
        motionNote: String?,
    ): SceneClipsResult {
        val generator = clipGeneration
            ?: throw IllegalArgumentException("Scene clips are turned off (set SCENE_CLIPS_ENABLED=true)")
        val storage = clipStorage ?: throw IllegalArgumentException("No video storage configured")
        val wanted = segmentIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (wanted.isEmpty()) throw IllegalArgumentException("segmentIds is required")
        val cap = appProperties.sceneClips.maxClipsPerRequest.coerceAtLeast(1)
        val limit = (maxClips ?: DEFAULT_MAX_CLIPS).coerceIn(1, cap)

        val story = repository.findById(storyId) ?: throw IllegalArgumentException("Story not found")
        val root = readGraph(story)
        val segments = root.path("segments")
        val style = root.path(PICTURE_STYLE_FIELD).asText("").trim().takeIf { it.isNotBlank() }
        val skipped = mutableListOf<ClipResult>()
        val targets = wanted.flatMap { segmentId ->
            val seg = segments.path(segmentId)
            if (seg.isMissingNode) throw IllegalArgumentException("Unknown segment: $segmentId")
            val pictures = seg.path(PICTURES_FIELD).takeIf { it.isArray }?.toList().orEmpty()
            if (pictures.isEmpty()) skipped += ClipResult(segmentId, status = "SKIPPED", message = "Scene has no pictures")
            val shots = seg.path(PICTURE_SHOTS_FIELD).takeIf { it.isArray }?.toList().orEmpty()
            pictures.mapIndexedNotNull { i, p ->
                val imageUrl = p.path("imageUrl").asText("").trim().takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
                val target = Target(segmentId, i, imageUrl, shotFor(p, shots))
                if (!overwrite && p.path(VIDEO_URL_FIELD).asText("").isNotBlank()) {
                    skipped += ClipResult(target.ref, p.path(VIDEO_URL_FIELD).asText(), "SKIPPED", "Already has a clip")
                    return@mapIndexedNotNull null
                }
                target
            }
        }
        val batch = targets.take(limit)
        log.info("Scene clips storyId={} scenes={} pictures={} thisRequest={}", storyId, wanted.size, targets.size, batch.size)

        val generated = mutableListOf<ClipResult>()
        val failed = mutableListOf<ClipResult>()
        val made = mutableMapOf<Target, String>()
        for (target in batch) {
            val image = readStored(target.imageUrl)
            if (image == null) {
                failed += ClipResult(target.ref, status = "FAILED", message = "Picture not found in storage")
                continue
            }
            val clip = generator.generateSceneClip(image, motionPrompt(target.shot, style, motionNote))
            val key = clip?.let { storage.storeSceneClip(storyId, "${target.segmentId}__pic_${target.index + 1}", it) }
            if (clip == null || key == null) {
                log.warn("Scene clip failed storyId={} picture={} (generation={})", storyId, target.ref, clip != null)
                failed += ClipResult(target.ref, status = "FAILED", message = if (clip == null) "Video generation failed" else "Video storage failed")
                continue
            }
            val url = "${ApiVersion.V1}/covers/$key"
            made[target] = url
            generated += ClipResult(target.ref, url, "GENERATED")
        }
        if (made.isNotEmpty()) saveClips(storyId, made)
        targets.drop(limit).forEach { skipped += ClipResult(it.ref, status = "SKIPPED", message = "Over this request's limit ($limit)") }
        log.info("Scene clips storyId={} generated={} failed={} skipped={}", storyId, generated.size, failed.size, skipped.size)
        return SceneClipsResult(generated, failed, skipped)
    }

    data class CoverClipResult(val storyId: Long, val coverVideoUrl: String?, val status: String, val message: String? = null)

    /**
     * Animated cover: a short looping clip made from the story's own cover picture (image-to-video), saved as the
     * story's `coverVideoUrl`. The app plays it on the cover card over the still picture. A story that already has a
     * cover clip is skipped unless [overwrite]. [motionNote] is added to the prompt.
     */
    fun generateCoverClip(storyId: Long, overwrite: Boolean, motionNote: String?): CoverClipResult {
        val generator = clipGeneration
            ?: throw IllegalArgumentException("Video clips are turned off (set SCENE_CLIPS_ENABLED=true)")
        val storage = clipStorage ?: throw IllegalArgumentException("No video storage configured")
        val story = repository.findById(storyId) ?: throw IllegalArgumentException("Story not found")
        if (!overwrite && !story.coverVideoUrl.isNullOrBlank()) {
            return CoverClipResult(storyId, story.coverVideoUrl, "SKIPPED", "Already has a cover clip")
        }
        val coverKey = storageKey(story.coverImageUrl)
            ?: throw IllegalArgumentException("Story has no cover picture")
        val image = proxyStorage?.getObject(coverKey)
            ?: return CoverClipResult(storyId, null, "FAILED", "Cover picture not found in storage")
        log.info("Cover clip storyId={} from cover={}", storyId, coverKey)
        val clip = generator.generateSceneClip(image, coverMotionPrompt(motionNote))
            ?: return CoverClipResult(storyId, null, "FAILED", "Video generation failed")
        val key = storage.storeUploadedCoverClip(storyId, clip, "mp4")
            ?: return CoverClipResult(storyId, null, "FAILED", "Video storage failed")
        // Re-read: the clip takes minutes and the story may have been saved meanwhile.
        val latest = repository.findById(storyId) ?: throw IllegalArgumentException("Story not found")
        repository.update(latest.copy(coverVideoUrl = key))
        log.info("Cover clip set storyId={} key={} bytes={} previous={}", storyId, key, clip.size, latest.coverVideoUrl ?: "none")
        return CoverClipResult(storyId, key, "GENERATED")
    }

    internal fun coverMotionPrompt(motionNote: String?): String = buildString {
        append(
            "Turn this children's storybook picture into a magical animated movie-poster shot with a rich 3D feel. " +
                "Slow, smooth camera dolly-in with parallax: foreground, characters and background separate in depth " +
                "like a 3D animated film. The characters come alive: they blink, smile and make small happy gestures. " +
                "Hair, clothes, leaves, flags, lanterns, water and clouds move softly; warm glowing light rays and " +
                "floating golden sparkles drift through the air. Keep the exact characters, faces, clothes, colours and " +
                "art style of the picture; every character keeps its exact species, shape and size. Add no new " +
                "characters, no text, no letters and no scene cuts. End close to how the shot began so it loops " +
                "smoothly. Child-friendly, joyful and wonder-filled, nothing scary or violent.",
        )
        motionNote?.trim()?.takeIf { it.isNotBlank() }?.let { append(" Note: ").append(it.take(NOTE_MAX_CHARS)) }
    }

    /** Storage key for a stored picture: a bare key (`interactive_images/...`) or a `/api/v1/covers/<key>` path. */
    private fun storageKey(url: String?): String? {
        val trimmed = url?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val prefix = "${ApiVersion.V1}/covers/"
        val key = if (trimmed.contains(prefix)) trimmed.substringAfter(prefix) else trimmed.removePrefix("/")
        return key.substringBefore('?').takeIf { it.isNotBlank() && !it.startsWith("http") }
    }

    /**
     * Writes the clips into the latest graph (each clip takes minutes and the story may have been saved meanwhile).
     * A clip is only attached to the picture it was made from: if that picture was replaced meanwhile, it is dropped.
     */
    private fun saveClips(storyId: Long, made: Map<Target, String>) {
        val latest = repository.findById(storyId) ?: throw IllegalArgumentException("Story not found")
        val root = readGraph(latest)
        var attached = 0
        made.forEach { (target, url) ->
            val pictures = root.path("segments").path(target.segmentId).path(PICTURES_FIELD)
            val picture = pictures.takeIf { it.isArray }?.firstOrNull { it.path("imageUrl").asText("").trim() == target.imageUrl } as? ObjectNode
            if (picture == null) {
                log.warn("Scene clip not attached storyId={} picture={}: picture changed while generating", storyId, target.ref)
                return@forEach
            }
            picture.put(VIDEO_URL_FIELD, url)
            attached++
        }
        if (attached > 0) {
            repository.update(latest.copy(interactiveGraphJson = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(root)))
        }
    }

    /** The editor-written shot closest in time to [picture] (pictures are drawn from `pictureShots`), if any. */
    private fun shotFor(picture: JsonNode, shots: List<JsonNode>): String? {
        val at = picture.path("at").asDouble(0.0)
        return shots.minByOrNull { abs(it.path("at").asDouble(0.0) - at) }
            ?.path("prompt")?.asText("")?.trim()?.takeIf { it.isNotBlank() }?.take(SHOT_MAX_CHARS)
    }

    internal fun motionPrompt(shot: String?, style: String?, motionNote: String?): String = buildString {
        append("Bring this children's storybook illustration gently to life as a calm, continuous shot. ")
        if (shot != null) append("The moment: ").append(shot).append(' ')
        append(
            "Keep the exact art style, colours, characters, faces and clothes of the picture; add no new characters, " +
                "objects, text or scene cuts. Every character keeps its exact species, body shape, colours and size " +
                "for the whole shot: a bird stays the same bird with its beak and feathers, never grows ears, never " +
                "changes colour and never turns into another animal, creature or any known cartoon character. " +
                "Small natural movement only: characters breathe, blink and make small " +
                "gestures that fit the moment; leaves, grass, cloth, water, clouds and light move softly. " +
                "The camera stays almost still, at most a very slow push-in. End close to how the shot began. " +
                "Child-friendly, peaceful, nothing scary or violent.",
        )
        if (style != null) append(" Art style: ").append(style.take(STYLE_MAX_CHARS)).append('.')
        motionNote?.trim()?.takeIf { it.isNotBlank() }?.let { append(" Note: ").append(it.take(NOTE_MAX_CHARS)) }
    }

    /** A stored story picture (a `/api/v1/covers/<key>` path) read back from storage. */
    private fun readStored(url: String): ByteArray? {
        val key = url.substringAfter("${ApiVersion.V1}/covers/", "").substringBefore('?').takeIf { it.isNotBlank() }
            ?: return null
        return proxyStorage?.getObject(key)
    }

    private fun readGraph(story: LibraryStory): ObjectNode =
        story.interactiveGraphJson?.trim()?.takeIf { it.isNotBlank() }
            ?.let { runCatching { objectMapper.readTree(it) }.getOrNull() } as? ObjectNode
            ?: throw IllegalArgumentException("Story has no interactive graph")

    companion object {
        const val VIDEO_URL_FIELD = "videoUrl"
        private const val PICTURES_FIELD = "pictures"
        private const val PICTURE_SHOTS_FIELD = "pictureShots"
        private const val PICTURE_STYLE_FIELD = "pictureStyle"
        private const val DEFAULT_MAX_CLIPS = 4
        private const val SHOT_MAX_CHARS = 600
        private const val STYLE_MAX_CHARS = 300
        private const val NOTE_MAX_CHARS = 300
    }
}
