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
