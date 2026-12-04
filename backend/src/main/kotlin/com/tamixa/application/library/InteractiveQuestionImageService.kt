package com.tamixa.application.library

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import com.tamixa.api.ApiVersion
import com.tamixa.application.narration.NarrationTextUtils
import com.tamixa.application.port.ImageGenerationPort
import com.tamixa.application.port.ImageStoragePort
import com.tamixa.application.port.ProxyStoragePort
import com.tamixa.application.port.StoryLibraryRepositoryPort
import com.tamixa.application.storylibrary.InteractiveGraphImages
import com.tamixa.domain.LibraryStory
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Service

/**
 * Makes the picture shown with each question of an interactive library story: one image per segment that ends in a
 * choice, drawn from that segment's narration, stored in S3 and written to the master graph as `imageUrl`
 * (a `/api/v1/covers/interactive_images/...` proxy path). Only the graph changes — status, narration and translations
 * are left alone, like [LibraryStoryIllustrationService.generateCoverForStory].
 */
@Service
class InteractiveQuestionImageService(
    private val repository: StoryLibraryRepositoryPort,
    private val imageGeneration: ImageGenerationPort,
    private val imageStorage: ImageStoragePort,
    private val objectMapper: ObjectMapper,
    /** Reads stored character portraits back, to send them as references (same look in every picture). */
    @Autowired(required = false) private val proxyStorage: ProxyStoragePort? = null,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    data class SegmentImageResult(
        val segmentId: String,
        val imageUrl: String? = null,
        val status: String,
        val message: String? = null,
    )

    data class QuestionImagesResult(
        val interactiveGraph: String,
        val generated: List<SegmentImageResult>,
        val failed: List<SegmentImageResult>,
    )

    private data class QuestionScene(val segmentId: String, val narration: String, val choiceLabels: List<String>)

    /**
     * "Play the story" option pictures: one cover-style picture per choice of the decision scenes of story [storyId]
     * (all, or only [segmentIds]), written to each choice as `imageUrl`. The child picks an option by tapping its
     * picture. Stored as `interactive_images/{storyId}/{segment}__opt_{choice}.png`.
     */
    fun generateChoiceImages(storyId: Long, segmentIds: List<String>?, customPrompt: String?): QuestionImagesResult {
        val story = repository.findById(storyId) ?: throw IllegalArgumentException("Story not found")
        val root = readGraph(story)
        val wanted = segmentIds?.map { it.trim() }?.filter { it.isNotBlank() }?.toSet()
        // [picture]: the editor's own description of this option's picture (`imagePrompt`, best in English), drawn for this
        // option only; else the picture is drawn from the label.
        data class Option(
            val segmentId: String, val index: Int, val choiceId: String, val label: String, val narration: String, val picture: String,
            /** Ids of the characters in this option's picture (`cast`); null = every playable character. */
            val cast: Set<String>? = null,
        )
        val options = root.path("segments").fields().asSequence().flatMap { (segId, seg) ->
            if (wanted != null && wanted.isNotEmpty() && segId !in wanted) return@flatMap emptySequence()
            val narration = seg.path("text").asText("").trim()
            seg.path("choices").takeIf { it.isArray }?.mapIndexedNotNull { i, c ->
                val label = c.path("label").asText("").trim().takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
                Option(segId, i, c.path("id").asText("c$i").ifBlank { "c$i" }, label, narration, c.path(CHOICE_IMAGE_PROMPT_FIELD).asText("").trim(), castIds(c))
            }.orEmpty().asSequence()
        }.toList()
        if (options.isEmpty()) throw IllegalArgumentException("No choices to draw in this story")
        if (options.size > MAX_IMAGES_PER_REQUEST * 2) {
            throw IllegalArgumentException("Too many options in one request (max ${MAX_IMAGES_PER_REQUEST * 2}); pass segmentIds")
        }
        val cast = castDescription(story)
        val title = story.title?.takeIf { it.isNotBlank() } ?: story.theme
        val editorNotes = customPrompt?.trim()?.take(CUSTOM_PROMPT_MAX_CHARS)?.takeIf { it.isNotBlank() }
        // The characters' portraits go with every option picture, so the characters look the same everywhere.
        val references = characterReferences(story)
        log.info("Play-the-story option images storyId={} options={} references={}", storyId, options.size, references.size)

        val generated = mutableListOf<SegmentImageResult>()
        val failed = mutableListOf<SegmentImageResult>()
        val urls = mutableMapOf<Pair<String, Int>, String>()
        for (o in options) {
            val ref = "${o.segmentId}#${o.choiceId}"
            val optionCast = if (o.cast != null) castDescription(story, o.cast) else cast
            val optionReferences = if (o.cast != null) characterReferences(story, o.cast) else references
            val bytes = generateWithRetry(buildOptionPrompt(title, o.narration, o.label, optionCast, editorNotes, o.picture), optionReferences)
            if (bytes == null) {
                log.warn("Option image generation failed storyId={} option={}", storyId, ref)
                failed += SegmentImageResult(ref, status = "FAILED", message = "Image generation failed (provider policy, API key or quota)")
                continue
            }
            val key = storeImage(storyId, "${o.segmentId}__opt_${o.choiceId}", bytes)
            if (key == null) {
                failed += SegmentImageResult(ref, status = "FAILED", message = "Image storage failed (check S3 configuration)")
                continue
            }
            val url = "${ApiVersion.V1}/covers/$key?v=${System.currentTimeMillis()}"
            urls[o.segmentId to o.index] = url
            generated += SegmentImageResult(ref, imageUrl = url, status = "GENERATED")
        }
        val latest = repository.findById(storyId) ?: throw IllegalArgumentException("Story not found")
        val latestRoot = readGraph(latest)
        val segments = latestRoot.get("segments") as? ObjectNode
        urls.forEach { (at, url) ->
            ((segments?.get(at.first) as? ObjectNode)?.get("choices")?.get(at.second) as? ObjectNode)
                ?.put(InteractiveGraphImages.IMAGE_URL_FIELD, url)
        }
        val graph = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(latestRoot)
        if (generated.isNotEmpty()) repository.update(latest.copy(interactiveGraphJson = graph))
        log.info("Play-the-story option images storyId={} generated={} failed={}", storyId, generated.size, failed.size)
        return QuestionImagesResult(interactiveGraph = graph, generated = generated, failed = failed)
    }

    /**
     * Picture-book pictures that follow the narration like one continuous film: each story scene of [storyId] (all, or
     * only [segmentIds]) is split into moments by sentence — [perScene] of them, or with null about one per
     * [WORDS_PER_PICTURE] words (a new picture every ~9 s of narration) — and one picture is drawn per moment. Each
     * picture is drawn from the one before it (the previous moment of the scene, or for a scene's first picture the
     * last picture of the scene that leads to it), so place, light and characters carry on and only what the moment
     * changes is new. The scene gets `pictures: [{imageUrl, at}]`, where `at` is the moment's start as a fraction of the
     * spoken narration — the app crossfades to each picture at that point of the scene's audio. Choices, tap areas and
     * the scene's single `imageUrl` are left alone. Stored as `interactive_images/{storyId}/{segment}__pic_{n}.jpg`.
     */
    fun generateScenePictures(storyId: Long, segmentIds: List<String>?, perScene: Int?, customPrompt: String?): QuestionImagesResult {
        val story = repository.findById(storyId) ?: throw IllegalArgumentException("Story not found")
        val wanted = segmentIds?.map { it.trim() }?.filter { it.isNotBlank() }?.toSet()
        val storyGraph = readGraph(story)
        val allScenes = storyScenes(story)
        val previousScene = previousSceneOf(storyGraph, allScenes.map { it.segmentId }.toSet())
        // Reading order, so a scene's lead-in scene is drawn (in this request) before it.
        val scenes = readingOrder(storyGraph, allScenes).filter { wanted.isNullOrEmpty() || it.segmentId in wanted }
        if (scenes.isEmpty()) throw IllegalArgumentException("No story scenes with narration to draw")
        // Scenes with editor-written shots (`pictureShots`) are drawn from those; the rest from their narration.
        val shotScenes = scenes.filter { pictureShots(storyGraph, it.segmentId).isNotEmpty() }.map { it.segmentId }.toSet()
        val beatsByScene = scenes.associate { s ->
            val shots = pictureShots(storyGraph, s.segmentId)
            if (shots.isNotEmpty()) return@associate s.segmentId to shots
            val spoken = NarrationTextUtils.stripRemainingMarkers(s.narration)
            val count = (perScene ?: autoPictureCount(spoken)).coerceIn(1, MAX_PICTURES_PER_SCENE)
            s.segmentId to narrationBeats(spoken, count)
        }
        val total = beatsByScene.values.sumOf { it.size }
        if (total > MAX_IMAGES_PER_REQUEST) {
            throw IllegalArgumentException("Too many pictures in one request ($total, max $MAX_IMAGES_PER_REQUEST); pass fewer segmentIds")
        }
        val cast = castDescription(story)
        val title = story.title?.takeIf { it.isNotBlank() } ?: story.theme
        val editorNotes = customPrompt?.trim()?.take(CUSTOM_PROMPT_MAX_CHARS)?.takeIf { it.isNotBlank() }
        val references = characterReferences(story)
        val style = storyGraph.path(PICTURE_STYLE_FIELD).asText("").let(::clean).takeIf { it.isNotBlank() }
        log.info("Scene pictures storyId={} scenes={} pictures={} references={}", storyId, scenes.size, total, references.size)

        val generated = mutableListOf<SegmentImageResult>()
        val failed = mutableListOf<SegmentImageResult>()
        // Per scene: picture index → (url, at). A picture that fails keeps the scene's earlier picture at that place.
        val pictures = mutableMapOf<String, MutableMap<Int, Pair<String, Double>>>()
        // Last picture (small JPEG) drawn per scene in this request: the lead-in for the scenes that follow it.
        val lastFrame = mutableMapOf<String, Frame>()
        val castReferences = mutableMapOf<Set<String>, List<ByteArray>>()
        for (scene in scenes) {
            val beats = beatsByScene[scene.segmentId].orEmpty()
            val leadIn = previousScene[scene.segmentId]
            // What the picture before this scene's first one shows: drawn in this request, else the stored one.
            var previous: Frame? = leadIn?.let { id ->
                lastFrame[id] ?: lastStoredPicture(storyGraph, id)?.let { picture ->
                    val text = allScenes.firstOrNull { it.segmentId == id }?.narration
                        ?.let { NarrationTextUtils.stripRemainingMarkers(it).takeLast(PREVIOUS_MOMENT_CHARS) }.orEmpty()
                    Frame(picture, text)
                }
            }
            val shot = scene.segmentId in shotScenes
            beats.forEachIndexed { i, beat ->
                val ref = "${scene.segmentId}#pic_${i + 1}"
                // A shot that names its cast gets only those characters' portraits and looks, so the model does not
                // draw characters who are not in this moment (it tends to draw everyone it is shown).
                val beatCast = if (beat.cast != null) castDescription(story, beat.cast) else cast
                val beatReferences = if (beat.cast != null) castReferences.getOrPut(beat.cast) { characterReferences(story, beat.cast) } else references
                // A written shot says the place, weather and feelings itself; the picture before is not sent, so its
                // background (and the wrong weather or mood) is not copied into every following picture.
                val prompt = if (shot) {
                    buildShotPrompt(title, scene.narration, beat.text, i, beats.size, beatCast, editorNotes, heroOf(storyGraph, scene.segmentId), style)
                } else {
                    buildBeatPrompt(
                        title, scene.narration, beat.text, i, beats.size, cast, editorNotes, previous?.moment, heroOf(storyGraph, scene.segmentId), style,
                    )
                }
                val continuity = if (shot) null else previous
                val bytes = generateWithRetry(
                    prompt,
                    listOfNotNull(continuity?.picture) + beatReferences,
                    if (continuity != null) CONTINUITY_NOTE else REFERENCE_NOTE,
                )
                val key = bytes?.let { storeImage(storyId, "${scene.segmentId}__pic_${i + 1}", it) }
                if (bytes == null || key == null) {
                    log.warn("Scene picture failed storyId={} picture={} (generation={})", storyId, ref, bytes != null)
                    failed += SegmentImageResult(ref, status = "FAILED", message = if (bytes == null) "Image generation failed" else "Image storage failed")
                    // The next picture continues from the last one that exists.
                    return@forEachIndexed
                }
                val url = "${ApiVersion.V1}/covers/$key?v=${System.currentTimeMillis()}"
                pictures.getOrPut(scene.segmentId) { mutableMapOf() }[i] = url to beat.at
                generated += SegmentImageResult(ref, imageUrl = url, status = "GENERATED")
                val small = StoryImageCompression.toJpeg(bytes, maxSide = CONTINUITY_REFERENCE_MAX_SIDE) ?: bytes
                previous = Frame(small, beat.text).also { lastFrame[scene.segmentId] = it }
            }
        }
        // Re-read: generating takes ~20 s per picture and the story may have been saved meanwhile.
        val latest = repository.findById(storyId) ?: throw IllegalArgumentException("Story not found")
        val root = readGraph(latest)
        val segments = root.get("segments") as? ObjectNode
        pictures.forEach { (segmentId, made) ->
            val seg = segments?.get(segmentId) as? ObjectNode ?: return@forEach
            val earlier = seg.path(PICTURES_FIELD).takeIf { it.isArray }?.toList().orEmpty()
            val beats = beatsByScene[segmentId].orEmpty()
            // A redrawn picture loses its moving clip (it showed the old picture); a kept picture keeps its clip.
            val merged = beats.indices.mapNotNull { i ->
                made[i]?.let { (url, at) -> Triple(url, at, null) }
                    ?: earlier.getOrNull(i)?.let { old ->
                        old.path("imageUrl").asText("").takeIf { it.isNotBlank() }
                            ?.let { Triple(it, beats[i].at, old.path(InteractiveSceneClipService.VIDEO_URL_FIELD).asText("").takeIf { v -> v.isNotBlank() }) }
                    }
            }
            val array = seg.putArray(PICTURES_FIELD)
            merged.sortedBy { it.second }.forEach { (url, at, video) ->
                array.addObject().put("imageUrl", url).put("at", at).also { p -> video?.let { p.put(InteractiveSceneClipService.VIDEO_URL_FIELD, it) } }
            }
        }
        val graph = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(root)
        if (generated.isNotEmpty()) repository.update(latest.copy(interactiveGraphJson = graph))
        log.info("Scene pictures storyId={} generated={} failed={}", storyId, generated.size, failed.size)
        return QuestionImagesResult(interactiveGraph = graph, generated = generated, failed = failed)
    }

    /** Name of the playable character scene [segmentId] belongs to (its `characterId`), not the companion. */
    private fun heroOf(root: JsonNode, segmentId: String): String? {
        val id = root.path("segments").path(segmentId).path("characterId").asText("").takeIf { it.isNotBlank() } ?: return null
        return root.path("characters").firstOrNull { it.path("id").asText("") == id && !it.path("companion").asBoolean(false) }
            ?.path("name")?.asText("")?.takeIf { it.isNotBlank() }
    }

    /** A picture already drawn and the narration it shows: the reference the next picture continues from. */
    private class Frame(val picture: ByteArray, val moment: String)

    /**
     * For each story scene, the scene that leads to it (a choice's, `nextSegmentId`'s or branch's target), found by
     * walking each character's path from its first scene — so the first scene reached from wins when several lead in.
     */
    private fun previousSceneOf(root: JsonNode, sceneIds: Set<String>): Map<String, String> {
        val previous = mutableMapOf<String, String>()
        val seen = mutableSetOf<String>()
        val queue = ArrayDeque(startScenes(root).filter { it in sceneIds })
        seen += queue
        while (queue.isNotEmpty()) {
            val id = queue.removeFirst()
            nextScenes(root.path("segments").path(id)).filter { it in sceneIds && seen.add(it) }.forEach {
                previous[it] = id
                queue.addLast(it)
            }
        }
        return previous
    }

    /** [scenes] in the order a child hears them (each character's path, breadth first); unreachable ones last. */
    private fun readingOrder(root: JsonNode, scenes: List<QuestionScene>): List<QuestionScene> {
        val byId = scenes.associateBy { it.segmentId }
        val order = mutableListOf<String>()
        val queue = ArrayDeque(startScenes(root).filter { it in byId }.distinct())
        val seen = queue.toMutableSet()
        while (queue.isNotEmpty()) {
            val id = queue.removeFirst()
            order += id
            nextScenes(root.path("segments").path(id)).filter { it in byId && seen.add(it) }.forEach { queue.addLast(it) }
        }
        return order.mapNotNull { byId[it] } + scenes.filter { it.segmentId !in seen }
    }

    private fun startScenes(root: JsonNode): List<String> =
        listOf(root.path("startSegmentId").asText("")) +
            root.path("characters").mapNotNull { it.path("startSegmentId").asText("").takeIf { s -> s.isNotBlank() } }

    private fun nextScenes(segment: JsonNode): List<String> =
        (segment.path("choices").map { it.path("nextSegmentId").asText("") } +
            segment.path("nextSegmentId").asText("") +
            segment.path("branches").map { it.path("nextSegmentId").asText("") })
            .filter { it.isNotBlank() }
            .distinct()

    /** The last stored picture of scene [segmentId] (its `pictures`, else its single `imageUrl`), small. */
    private fun lastStoredPicture(root: JsonNode, segmentId: String): ByteArray? {
        val seg = root.path("segments").path(segmentId)
        val last = seg.path(PICTURES_FIELD).takeIf { it.isArray }?.toList()
            ?.maxByOrNull { it.path("at").asDouble(0.0) }?.path("imageUrl")?.asText("")
            ?.takeIf { it.isNotBlank() }
            ?: seg.path(InteractiveGraphImages.IMAGE_URL_FIELD).asText("").takeIf { it.isNotBlank() }
            ?: return null
        return readStoredImage(last, CONTINUITY_REFERENCE_MAX_SIDE)
    }

    /**
     * Editor-written shots of scene [segmentId] (`pictureShots: [{at, prompt}]`, prompt best in English): one picture
     * per shot, shown from `at` (fraction of the narration). Empty when the scene has none or none is valid.
     */
    private fun pictureShots(root: JsonNode, segmentId: String): List<NarrationBeat> =
        root.path("segments").path(segmentId).path(PICTURE_SHOTS_FIELD).takeIf { it.isArray }
            ?.mapNotNull { s ->
                val prompt = s.path("prompt").asText("").trim().takeIf { it.isNotBlank() } ?: return@mapNotNull null
                NarrationBeat(prompt.take(SHOT_PROMPT_MAX_CHARS), s.path("at").asDouble(0.0).coerceIn(0.0, 1.0), castIds(s))
            }
            ?.sortedBy { it.at }
            ?.take(MAX_PICTURES_PER_SCENE)
            .orEmpty()

    /**
     * One editor-written shot ([pictureShots]): who is in the frame, what they do, how each one feels and where. The
     * shot is followed exactly; the narration is only context.
     */
    private fun buildShotPrompt(
        title: String,
        narration: String,
        shot: String,
        index: Int,
        count: Int,
        cast: String?,
        editorNotes: String?,
        hero: String? = null,
        style: String? = null,
    ): String {
        val base =
            "Children's picture-book illustration for one moment of a narrated story in the Tamixa app (ages 4-10, " +
                "South Indian Tamil setting). This is picture ${index + 1} of $count for this scene. " +
                (style?.let { "Art style for every picture of this story: $it. " }
                    ?: "Consistent soft 3D animated storybook style; palette suited to a dark app UI. ") +
                "No text, words, letters, numbers, signs or speech bubbles in the image. " +
                "A normal rectangular full-bleed scene edge to edge: no circle, vignette, border, frame, tree-branch " +
                "arch or rounded corners. " +
                (cast?.let { "Characters (draw them the same way in every picture of this story): $it. " } ?: "") +
                ONE_OF_EACH_RULE + EMOTION_RULE +
                (hero?.let { "The child listening plays ${clean(it)}; when ${clean(it)} is in the shot, show them clearly. " } ?: "") +
                "Story title: ${clean(title)}. Scene narration, for context only: " +
                "${clean(NarrationTextUtils.stripRemainingMarkers(narration).take(SCENE_EXCERPT_CHARS))}. " +
                "DRAW EXACTLY THIS SHOT (who is in it, what they do, how each one feels, the place, weather and light): " +
                clean(shot)
        return appendNotes(base, editorNotes)
    }

    /** One moment of a scene's narration ([narrationBeats]) shown as a single picture while that part is narrated. */
    private fun buildBeatPrompt(
        title: String,
        narration: String,
        beat: String,
        index: Int,
        count: Int,
        cast: String?,
        editorNotes: String?,
        /** Narration of the picture this one continues from (sent as the first reference), if any. */
        previousMoment: String? = null,
        /** Name of the character whose point of view this scene is told from (the child plays them), if any. */
        hero: String? = null,
        /** The story's own art style (graph `pictureStyle`); null = the default soft 3D storybook look. */
        style: String? = null,
    ): String {
        val base =
            "Children's picture-book illustration for one moment of a narrated story in the Tamixa app (ages 4-10, " +
                "South Indian Tamil setting). This is picture ${index + 1} of $count for this scene; draw ONLY what " +
                "happens in this moment, so a young child listening understands it at a glance: who is there, where " +
                "they are and what they are doing. Do not show later events of the scene. " +
                ONE_OF_EACH_RULE + EMOTION_RULE +
                (style?.let { "Art style for every picture of this story: $it. " }
                    ?: "Consistent soft 3D animated storybook style; palette suited to a dark app UI. ") +
                "No text, words, letters, numbers, signs or speech bubbles in the image. " +
                "A normal rectangular full-bleed scene edge to edge: no circle, vignette, border, frame or rounded corners. " +
                (cast?.let { "Characters (draw them the same way in every picture of this story): $it. " } ?: "") +
                "Story title: ${clean(title)}. Whole scene for context: " +
                "${clean(NarrationTextUtils.stripRemainingMarkers(narration).take(SCENE_EXCERPT_CHARS))}. " +
                (hero?.let {
                    "This scene is told from ${clean(it)}'s point of view and the child listening plays ${clean(it)}: " +
                        "whenever ${clean(it)} is in the moment, show them large, clear and near the front, never as a tiny " +
                        "figure in the background. "
                } ?: "") +
                (previousMoment?.takeIf { it.isNotBlank() }?.let {
                    "THE MOMENT JUST BEFORE (already drawn): ${clean(it).trimEnd('.', '!', '?')}. If this moment changes little from it (someone " +
                        "thinking, listening or talking), still make the picture move on: a closer view of the face that " +
                        "matters, or the same place from another angle. "
                } ?: "") +
                "THIS MOMENT TO DRAW: ${clean(beat)}"
        return appendNotes(base, editorNotes)
    }

    /**
     * Portrait of each playable character of story [storyId] (not the companion), written to the character as
     * `imageUrl`: shown on the story intro, the transformation and the thought bubble. Stored as
     * `interactive_images/{storyId}/character_{id}.png`.
     */
    fun generateCharacterImages(
        storyId: Long,
        customPrompt: String?,
        pose: String? = null,
        /** Only these characters (by id); null / empty = every character. */
        characterIds: List<String>? = null,
    ): QuestionImagesResult {
        val poseName = pose?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        if (poseName != null && poseName !in CHARACTER_POSES) {
            throw IllegalArgumentException("Unknown character pose: $poseName (supported: ${CHARACTER_POSES.joinToString()})")
        }
        val story = repository.findById(storyId) ?: throw IllegalArgumentException("Story not found")
        val characters = readGraph(story).path("characters").takeIf { it.isArray }
            ?.filter { !it.path("companion").asBoolean(false) && it.path("id").asText("").isNotBlank() }
            ?.filter { c -> characterIds.isNullOrEmpty() || c.path("id").asText("") in characterIds }
            .orEmpty()
        if (characters.isEmpty()) throw IllegalArgumentException("This story has no characters")
        val title = story.title?.takeIf { it.isNotBlank() } ?: story.theme
        val editorNotes = customPrompt?.trim()?.take(CUSTOM_PROMPT_MAX_CHARS)?.takeIf { it.isNotBlank() }
        val generated = mutableListOf<SegmentImageResult>()
        val failed = mutableListOf<SegmentImageResult>()
        val urls = mutableMapOf<String, String>()
        for (c in characters) {
            val id = c.path("id").asText("")
            val name = clean(c.path("name").asText(""))
            val about = lookOf(c)
            val prompt = if (poseName != null) buildPosePrompt(title, name, about, poseName, editorNotes)
            else buildCharacterPrompt(title, name, about, editorNotes)
            // A pose is drawn from the character's own portrait, so it is the same character; turntable angles and
            // greeting frames also copy the front full-body view (same clothes, size and place in the picture).
            val ownPortrait = if (poseName != null) {
                val front = if (poseName != TURNTABLE_FRONT && isTurntablePose(poseName)) {
                    readStoredImage(c.path("poses").path(TURNTABLE_FRONT).asText(""))
                } else null
                listOfNotNull(front, readStoredImage(c.path("imageUrl").asText("")))
            } else emptyList()
            val bytes = generateWithRetry(prompt, ownPortrait)
            if (bytes == null) {
                failed += SegmentImageResult(id, status = "FAILED", message = "Image generation failed (provider policy, API key or quota)")
                continue
            }
            val fileName = if (poseName != null) "character_${id}_$poseName" else "character_$id"
            // Character select frames: the green screen is cut out (transparent PNG), so the character stands alone.
            val cutOut = if (poseName != null && isTurntablePose(poseName)) StoryImageCompression.cutOutGreenScreen(bytes) else null
            if (poseName != null && isTurntablePose(poseName) && cutOut == null) {
                log.warn("Character select frame without a removable green screen storyId={} character={} pose={}", storyId, id, poseName)
            }
            val key = if (cutOut != null) imageStorage.storeInteractiveSegmentImage(storyId, fileName, cutOut)
            else storeImage(storyId, fileName, bytes)
            if (key == null) {
                failed += SegmentImageResult(id, status = "FAILED", message = "Image storage failed (check S3 configuration)")
                continue
            }
            val url = "${ApiVersion.V1}/covers/$key?v=${System.currentTimeMillis()}"
            urls[id] = url
            generated += SegmentImageResult(id, imageUrl = url, status = "GENERATED")
        }
        val latest = repository.findById(storyId) ?: throw IllegalArgumentException("Story not found")
        val latestRoot = readGraph(latest)
        latestRoot.path("characters").takeIf { it.isArray }?.forEach { c ->
            val url = urls[c.path("id").asText("")] ?: return@forEach
            val node = c as? ObjectNode ?: return@forEach
            if (poseName != null) {
                val poses = node.get("poses") as? ObjectNode ?: node.putObject("poses")
                poses.put(poseName, url)
            } else {
                node.put(InteractiveGraphImages.IMAGE_URL_FIELD, url)
            }
        }
        val graph = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(latestRoot)
        if (generated.isNotEmpty()) repository.update(latest.copy(interactiveGraphJson = graph))
        log.info("Character images storyId={} pose={} generated={} failed={}", storyId, poseName ?: "portrait", generated.size, failed.size)
        return QuestionImagesResult(interactiveGraph = graph, generated = generated, failed = failed)
    }

    /**
     * The image provider allows only a few pictures a minute (HTTP 429 when they come back to back), so a failed
     * picture is retried after a pause (15 s, then 30 s) before it is reported as failed.
     */
    private fun generateWithRetry(
        prompt: String,
        references: List<ByteArray> = emptyList(),
        referenceNote: String = REFERENCE_NOTE,
    ): ByteArray? {
        RETRY_PAUSES_MS.forEachIndexed { attempt, pauseMs ->
            val bytes = if (references.isEmpty()) {
                imageGeneration.generateImage(prompt)
            } else {
                // Providers without reference images return null here; then draw from the text alone.
                imageGeneration.generateStoryScene("$prompt $referenceNote", references)
                    ?: imageGeneration.generateImage(prompt)
            }
            bytes?.let { return it }
            if (pauseMs > 0) {
                log.info("Image generation retry {} after {} ms", attempt + 1, pauseMs)
                Thread.sleep(pauseMs)
            }
        }
        return null
    }

    /**
     * Stores a picture as a compressed JPEG (~10x smaller than the model's PNG); falls back to the PNG. A frame the
     * model drew around the scene (circle / rounded corners on black or white) is cut off first.
     */
    private fun storeImage(storyId: Long, name: String, bytes: ByteArray): String? {
        val jpeg = StoryImageCompression.toJpeg(bytes, trimFrame = true)
        return jpeg?.let { imageStorage.storeInteractiveSegmentJpeg(storyId, name, it) }
            ?: imageStorage.storeInteractiveSegmentImage(storyId, name, bytes)
    }

    /** A stored story picture (a `/api/v1/covers/<key>` path) read back from storage, made small for a reference. */
    private fun readStoredImage(url: String, maxSide: Int = REFERENCE_MAX_SIDE): ByteArray? {
        val key = url.substringAfter("${ApiVersion.V1}/covers/", "").substringBefore('?').takeIf { it.isNotBlank() }
            ?: return null
        val bytes = proxyStorage?.getObject(key) ?: return null
        return StoryImageCompression.toJpeg(bytes, maxSide = maxSide) ?: bytes
    }

    /**
     * Pictures of the playable characters (in order), sent with every picture so they always look the same: the
     * portrait, else a pose picture (front turntable view, then the thinking pose) for stories drawn only in poses.
     */
    private fun characterReferences(story: LibraryStory, only: Set<String>? = null): List<ByteArray> =
        readGraph(story).path("characters").takeIf { it.isArray }
            ?.filter { !it.path("companion").asBoolean(false) }
            ?.filter { only == null || it.path("id").asText("").trim().lowercase() in only }
            ?.mapNotNull { c ->
                sequenceOf(
                    c.path("imageUrl").asText(""),
                    c.path("poses").path(TURNTABLE_FRONT).asText(""),
                    c.path("poses").path("thinking").asText(""),
                ).filter { it.isNotBlank() }.firstNotNullOfOrNull { readStoredImage(it) }
            }
            .orEmpty()
            .take(MAX_REFERENCES)

    /** How a character looks: the editor's `appearance` (best in English), else the short `about`. */
    private fun lookOf(character: com.fasterxml.jackson.databind.JsonNode): String =
        clean(character.path("appearance").asText("")).ifBlank { clean(character.path("about").asText("")) }

    private fun readGraph(story: LibraryStory): ObjectNode =
        story.interactiveGraphJson?.trim()?.takeIf { it.isNotBlank() }
            ?.let { runCatching { objectMapper.readTree(it) }.getOrNull() } as? ObjectNode
            ?: throw IllegalArgumentException("Story has no interactive graph")

    /**
     * Generates pictures for the question segments of story [storyId] — all of them, or only [segmentIds] — and saves
     * them to the master graph. With [allScenes], every story scene gets a picture (picture-book playback), not only
     * questions; helper segments (explanations, replies, Tamixa's lines) never do. [customPrompt] is appended to every
     * prompt.
     */
    fun generateQuestionImages(
        storyId: Long,
        segmentIds: List<String>?,
        customPrompt: String?,
        allScenes: Boolean = false,
    ): QuestionImagesResult {
        val story = repository.findById(storyId) ?: throw IllegalArgumentException("Story not found")
        val scenes = if (allScenes) storyScenes(story) else questionScenes(story)
        if (scenes.isEmpty()) {
            throw IllegalArgumentException(
                if (allScenes) "This story's interactive graph has no scenes with narration"
                else "This story's interactive graph has no questions (segments with choices)"
            )
        }
        val cast = castDescription(story)
        val playTheStory = isPlayTheStory(story)
        val references = if (playTheStory) characterReferences(story) else emptyList()
        val wanted = segmentIds?.map { it.trim() }?.filter { it.isNotBlank() }?.toSet()
        val selected = if (wanted.isNullOrEmpty()) scenes else scenes.filter { it.segmentId in wanted }
        if (selected.size > MAX_IMAGES_PER_REQUEST) {
            throw IllegalArgumentException("Too many questions in one request (max $MAX_IMAGES_PER_REQUEST)")
        }
        if (selected.isEmpty()) {
            throw IllegalArgumentException("None of the requested segments is a question in this story")
        }
        val editorNotes = customPrompt?.trim()?.take(CUSTOM_PROMPT_MAX_CHARS)?.takeIf { it.isNotBlank() }
        val title = story.title?.takeIf { it.isNotBlank() } ?: story.theme
        log.info(
            "Interactive question images storyId={} questions={} customPromptChars={}",
            storyId, selected.joinToString(",") { it.segmentId }, editorNotes?.length ?: 0
        )

        val generated = mutableListOf<SegmentImageResult>()
        val failed = mutableListOf<SegmentImageResult>()
        for (scene in selected) {
            // Picture-book mode draws every scene (questions too) in one style; question-only mode keeps its prompt.
            val prompt = when {
                // "Play the story": the child taps an object in the picture, so the choices are drawn in it.
                playTheStory && scene.choiceLabels.isNotEmpty() -> buildDecisionPrompt(title, scene, cast, editorNotes)
                allScenes -> buildScenePrompt(title, scene, cast, editorNotes)
                else -> buildPrompt(title, scene, editorNotes, cast)
            }
            val bytes = generateWithRetry(prompt, if (playTheStory) references else emptyList())
                ?: imageGeneration.generateImage(buildFallbackPrompt(title, story.theme, editorNotes))
            if (bytes == null) {
                log.warn("Interactive question image generation failed storyId={} segmentId={}", storyId, scene.segmentId)
                failed += SegmentImageResult(scene.segmentId, status = "FAILED", message = "Image generation failed (provider policy, API key or quota)")
                continue
            }
            val key = if (playTheStory) storeImage(storyId, scene.segmentId, bytes)
            else imageStorage.storeInteractiveSegmentImage(storyId, scene.segmentId, bytes)
            if (key == null) {
                failed += SegmentImageResult(scene.segmentId, status = "FAILED", message = "Image storage failed (check S3 configuration)")
                continue
            }
            // Same key on regenerate, so a version makes clients drop their cached copy.
            val url = "${ApiVersion.V1}/covers/$key?v=${System.currentTimeMillis()}"
            generated += SegmentImageResult(scene.segmentId, imageUrl = url, status = "GENERATED")
        }

        // Re-read: generating takes ~20 s per picture and the story may have been saved meanwhile.
        val latest = repository.findById(storyId) ?: throw IllegalArgumentException("Story not found")
        // "Play the story": a new decision picture has a new layout, so its tap areas are reset to the drawn zones.
        val decisionScenes = if (playTheStory) {
            selected.filter { it.choiceLabels.isNotEmpty() }.map { it.segmentId }.toSet().intersect(generated.map { it.segmentId }.toSet())
        } else {
            emptySet()
        }
        val graph = writeImageUrls(latest.interactiveGraphJson, generated.associate { it.segmentId to it.imageUrl!! }, decisionScenes)
        if (generated.isNotEmpty()) {
            repository.update(latest.copy(interactiveGraphJson = graph))
        }
        log.info("Interactive question images storyId={} generated={} failed={}", storyId, generated.size, failed.size)
        return QuestionImagesResult(interactiveGraph = graph, generated = generated, failed = failed)
    }

    private fun questionScenes(story: LibraryStory): List<QuestionScene> {
        val raw = story.interactiveGraphJson?.trim()?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("Story has no interactive graph")
        val segments = runCatching { objectMapper.readTree(raw) }.getOrNull()?.path("segments")
            ?.takeIf { it.isObject }
            ?: throw IllegalArgumentException("Interactive graph must include a segments object")
        return segments.fields().asSequence().mapNotNull { (id, seg) ->
            val labels = seg.path("choices").takeIf { it.isArray }?.mapNotNull { c ->
                c.path("label").asText("").trim().takeIf { it.isNotBlank() }
            }.orEmpty()
            if (labels.isEmpty()) null else QuestionScene(id, seg.path("text").asText("").trim(), labels)
        }.toList()
    }

    /** Every story scene with narration (segments without a helper `kind`), with its choices when it asks one. */
    private fun storyScenes(story: LibraryStory): List<QuestionScene> {
        val raw = story.interactiveGraphJson?.trim()?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("Story has no interactive graph")
        val segments = runCatching { objectMapper.readTree(raw) }.getOrNull()?.path("segments")
            ?.takeIf { it.isObject }
            ?: throw IllegalArgumentException("Interactive graph must include a segments object")
        return segments.fields().asSequence().mapNotNull { (id, seg) ->
            if (seg.path("kind").asText("").isNotBlank()) return@mapNotNull null
            val narration = seg.path("text").asText("").trim()
            if (narration.isBlank()) return@mapNotNull null
            val labels = seg.path("choices").takeIf { it.isArray }?.mapNotNull { c ->
                c.path("label").asText("").trim().takeIf { it.isNotBlank() }
            }.orEmpty()
            QuestionScene(id, narration, labels)
        }.toList()
    }

    /**
     * The story's characters ("name: about"), so every picture draws them the same way. The companion (Tamixa) is left
     * out: she appears on top of the pictures in the app, not inside them.
     */
    /**
     * A picture's `cast`: the ids of the characters in it (lower case). Null when the field is missing, so the picture
     * gets every playable character as before; an empty list means no main character is in the picture.
     */
    private fun castIds(node: com.fasterxml.jackson.databind.JsonNode): Set<String>? =
        node.path(CAST_FIELD).takeIf { it.isArray }
            ?.mapNotNull { it.asText("").trim().lowercase().takeIf { id -> id.isNotEmpty() } }
            ?.toSet()

    private fun castDescription(story: LibraryStory, only: Set<String>? = null): String? {
        val raw = story.interactiveGraphJson ?: return null
        val characters = runCatching { objectMapper.readTree(raw) }.getOrNull()?.path("characters")
            ?.takeIf { it.isArray } ?: return null
        return characters.mapNotNull { c ->
            if (c.path("companion").asBoolean(false)) return@mapNotNull null
            if (only != null && c.path("id").asText("").trim().lowercase() !in only) return@mapNotNull null
            val name = clean(c.path("name").asText("")).takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val look = lookOf(c)
            if (look.isBlank()) name else "$name: $look"
        }.joinToString("; ").takeIf { it.isNotBlank() }
    }

    private fun isPlayTheStory(story: LibraryStory): Boolean =
        story.interactiveGraphJson?.let { runCatching { objectMapper.readTree(it) }.getOrNull() }
            ?.path("format")?.asText("")?.trim() == PLAY_THE_STORY_FORMAT

    private fun writeImageUrls(graphJson: String?, urls: Map<String, String>, decisionScenes: Set<String> = emptySet()): String {
        val root = graphJson?.let { runCatching { objectMapper.readTree(it) }.getOrNull() } as? ObjectNode
            ?: throw IllegalArgumentException("Story has no interactive graph")
        val segments = root.get("segments") as? ObjectNode
        urls.forEach { (segmentId, url) ->
            (segments?.get(segmentId) as? ObjectNode)?.put(InteractiveGraphImages.IMAGE_URL_FIELD, url)
        }
        decisionScenes.forEach { segmentId ->
            val choices = (segments?.get(segmentId) as? ObjectNode)?.get("choices") ?: return@forEach
            if (!choices.isArray) return@forEach
            defaultTapAreas(choices.size()).forEachIndexed { i, area ->
                val choice = choices.get(i) as? ObjectNode ?: return@forEachIndexed
                choice.putObject("area").put("x", area[0]).put("y", area[1]).put("w", area[2]).put("h", area[3])
            }
        }
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(root)
    }

    /** Picture-book illustration of a narration scene (no question), shown while it is narrated. */
    private fun buildScenePrompt(title: String, scene: QuestionScene, cast: String?, editorNotes: String?): String {
        val moment = clean(scene.narration.take(SCENE_EXCERPT_CHARS))
        val base =
            "Children's picture-book illustration for one scene of a narrated story in the Tamixa app (ages 4-10, " +
                "South Indian Tamil family setting). Show exactly what this scene describes: who is there, where they " +
                "are and what is happening, with clear readable expressions. Warm, friendly, emotionally safe; even a " +
                "tense moment stays gentle (no fear, injury or violence). " +
                "Consistent soft 3D animated storybook style; palette suited to a dark app UI. " +
                "No text, words, letters, numbers or speech bubbles in the image, including on phone screens and signs. " +
                "Full-bleed illustration edge to edge: no border, frame, margin or rounded corners. " +
                "Single cohesive scene, high-definition. " +
                (cast?.let { "Characters (draw them the same way in every scene of this story): $it. " } ?: "") +
                "Story title: ${clean(title)}. Scene: $moment"
        return appendNotes(base, editorNotes)
    }

    private fun buildPrompt(title: String, scene: QuestionScene, editorNotes: String?, cast: String? = null): String {
        // The moment the question is asked: the end of the narration leads into it.
        val moment = clean(scene.narration.takeLast(SCENE_EXCERPT_CHARS))
        val options = scene.choiceLabels.joinToString(" / ") { clean(it) }
        val base =
            "Children's storybook illustration for a question moment in the Tamixa interactive story app. " +
                "Show the scene right before the child decides what happens next: the main character, the setting and " +
                "the situation described below, with a curious, hopeful mood. " +
                "Do not depict the options themselves or any outcome. " +
                "Refined, calm, emotionally safe style; not cartoonish and not photoreal; palette suited to a dark app UI. " +
                "No text, words, letters, numbers or speech bubbles in the image, including on screens and signs. " +
                "Full-bleed illustration edge to edge: no border, frame, margin or rounded corners. " +
                "Single cohesive scene, high-definition. " +
                (cast?.let { "Characters (draw them the same way in every scene of this story): $it. " } ?: "") +
                "Story title: ${clean(title)}. Scene: $moment. The child will choose between: $options."
        return appendNotes(base, editorNotes)
    }

    /**
     * "Play the story" decision picture: the child decides by tapping an object in the picture, so (unlike
     * [buildPrompt]) the options ARE drawn — each as one clear object in its own vertical zone, left to right in
     * choice order, so [defaultTapAreas] lines up with them.
     */
    private fun buildDecisionPrompt(title: String, scene: QuestionScene, cast: String?, editorNotes: String?): String {
        val moment = clean(scene.narration.takeLast(SCENE_EXCERPT_CHARS))
        val count = scene.choiceLabels.size
        val zones = zoneNames(count)
        val layout = scene.choiceLabels.mapIndexed { i, label -> "${zones[i]}: ${clean(label)}" }.joinToString("; ")
        val placement = if (count == 1) {
            "The one thing to tap is large and clearly visible in the centre of the scene: $layout."
        } else {
            "The $count choices stand side by side across the scene, each one large, easy to recognise and clearly " +
                "different from the others, with open space between them, in this order from left to right: $layout."
        }
        val base =
            "Children's picture-book illustration for a decision moment in the Tamixa interactive story app (ages 4-10, " +
                "South Indian Tamil setting). The story pauses here and the child decides what the main character does " +
                "next by tapping one of the things shown in the picture, so the choices are drawn as real objects or " +
                "places inside ONE single continuous scene (for example a road and a forest path starting from the same " +
                "spot, or three doors in one wall). Never split the image into panels, frames, cards, a grid or " +
                "side-by-side pictures. $placement The main character is small, in the lower foreground, seen from " +
                "behind or the side, looking at the choices and not covering them. Show the situation only, never the " +
                "outcome of any choice. Warm, emotionally safe (no fear, injury or violence). Consistent soft 3D animated " +
                "storybook style; palette suited to a dark app UI. The descriptions above are only for the artist: never " +
                "write them, or any other text, words, letters, numbers, signs, labels, captions, arrows or speech " +
                "bubbles in the image, in any language. Full-bleed illustration filling the whole canvas edge to edge: " +
                "no border, frame, white or dark margin, or rounded corners. " +
                (cast?.let { "Characters (draw them the same way in every scene of this story): $it. " } ?: "") +
                "Story title: ${clean(title)}. Scene: $moment"
        return appendNotes(base, editorNotes)
    }

    /** One option of a "Play the story" decision, drawn like a small story cover (what this choice means). */
    private fun buildOptionPrompt(
        title: String,
        narration: String,
        option: String,
        cast: String?,
        editorNotes: String?,
        /** This option's own picture description (`imagePrompt`); blank = draw from [option]. */
        picture: String = "",
    ): String {
        val what = if (picture.isNotBlank()) "${clean(picture)} (the option, in the child's language: ${clean(option)})" else clean(option)
        val moment = clean(narration.takeLast(SCENE_EXCERPT_CHARS))
        val base =
            "Children's picture-book illustration in the style of a small story cover card, for one option the child " +
                "can choose in the Tamixa interactive story app (ages 4-10, South Indian Tamil setting). Show clearly and " +
                "simply what this option is, so a young child understands it at a glance: $what. Draw exactly " +
                "what the option names (for example if it says horse, draw a horse, not another animal). One clear " +
                "subject in the centre, simple uncluttered background, the main character taking this option. Show the " +
                "choice itself, not what happens after it. Warm, inviting and emotionally safe (no fear, injury or " +
                "violence), even for the less wise option. Consistent soft 3D animated storybook style, rich colours " +
                "that stand out on a dark app UI. Never write the option or any other text, words, letters, numbers, " +
                "signs, labels or speech bubbles in the image, in any language. Full-bleed square illustration filling " +
                "the canvas: no border, frame, margin or rounded corners. " +
                (cast?.let { "Characters (draw them the same way in every picture of this story): $it. " } ?: "") +
                "Story title: ${clean(title)}. Story so far: $moment"
        return appendNotes(base, editorNotes)
    }

    /** Portrait of a story character for the app's character cards and thought bubble. */
    private fun buildCharacterPrompt(title: String, name: String, about: String, editorNotes: String?): String {
        val base =
            "Children's picture-book character portrait for the Tamixa story app (ages 4-10, South Indian Tamil setting): " +
                "$name${if (about.isNotBlank()) ", $about" else ""}. Head and shoulders, facing the viewer with a warm " +
                "friendly expression, centred, plain soft gradient background so it works as a round profile picture. " +
                "Consistent soft 3D animated storybook style; rich colours that stand out on a dark app UI. No text, " +
                "letters or words in the image. Full-bleed square, no border or frame. Story title: ${clean(title)}."
        return appendNotes(base, editorNotes)
    }

    /**
     * A character in a pose, shown over the paused story ("thinking": when the story stops for a decision). Drawn
     * on a plain dark background so it sits well on the dimmed scene.
     */
    private fun buildPosePrompt(title: String, name: String, about: String, pose: String, editorNotes: String?): String {
        if (isTurntablePose(pose)) return buildTurntablePrompt(title, name, about, pose, editorNotes)
        val action = when (pose) {
            "thinking" -> "deep in thought, trying to decide what to do: one hand on the chin, eyes looking up and to " +
                "the side, a gentle curious wondering expression, a small soft glow of ideas near the head"
            else -> pose
        }
        val base =
            "Children's picture-book character illustration for the Tamixa story app (ages 4-10, South Indian Tamil " +
                "setting): $name${if (about.isNotBlank()) ", $about" else ""}, $action. Upper body to knees, centred, " +
                "facing slightly towards the viewer, friendly and warm, not worried or scared. Plain dark navy-purple " +
                "background with a soft light behind the character, nothing else in the picture. Consistent soft 3D " +
                "animated storybook style, rich colours. No text, letters, words or thought bubbles in the image. " +
                "Full-bleed square, no border or frame. Story title: ${clean(title)}."
        return appendNotes(base, editorNotes)
    }

    /**
     * Character select turntable: the character full body, standing, from one angle ("turn_0" front, "turn_45" …
     * "turn_315", turned to the viewer's right in 45° steps) or a frame of the greeting ("hello_1".."hello_3").
     * Every frame uses the same background, size and place, so the app can flip through them like a 3D spin.
     */
    private fun buildTurntablePrompt(title: String, name: String, about: String, pose: String, editorNotes: String?): String {
        val view = when {
            pose.startsWith("turn_") -> when (val deg = pose.removePrefix("turn_").toInt()) {
                0 -> "seen from the front, facing the viewer, relaxed standing pose with arms (or wings) down at the sides"
                180 -> "seen from directly behind: we see the character's back, the face is not visible; same relaxed " +
                    "standing pose with arms (or wings) down"
                90 -> "seen exactly from the side in profile, turned 90 degrees to the viewer's right; same relaxed " +
                    "standing pose with arms (or wings) down"
                270 -> "seen exactly from the other side in profile, turned 90 degrees to the viewer's left; same relaxed " +
                    "standing pose with arms (or wings) down"
                else -> "turned $deg degrees clockwise as seen from above (a turntable view at $deg°), same relaxed " +
                    "standing pose with arms (or wings) down"
            }
            else -> {
                val frame = pose.removePrefix("hello_").toIntOrNull() ?: 1
                val step = when (frame) {
                    1 -> "starting to say hi: one hand raised to shoulder height (a bird or animal: wings lifting, " +
                        "feathers starting to fluff)"
                    2 -> "waving hi happily: the raised hand high above the head, palm open (a bird or animal: wings " +
                        "spread wide, shaking its feathers)"
                    else -> "still waving hi: the raised hand tilted the other way, big happy smile (a bird or animal: " +
                        "feathers fluffed up and shaking, a few little feather wisps)"
                }
                "seen from the front, facing the viewer, $step; frame $frame of a short greeting animation"
            }
        }
        val base =
            "Children's video-game character select art for the Tamixa story app (ages 4-10, South Indian Tamil " +
                "setting): $name${if (about.isNotBlank()) ", $about" else ""}, $view. The WHOLE body from head to feet " +
                "is visible, standing on the ground, centred, filling about 80% of the picture height with the feet " +
                "near the bottom edge (same size and place in every frame). Background: one solid flat pure bright " +
                "green (#00FF00) everywhere around the character, like a film green screen — no floor, no ground " +
                "shadow, no light, no gradient, no scenery, nothing else (the background is cut out afterwards). " +
                "Consistent soft 3D animated video-game character style, rich colours. No text, letters or words. " +
                "Square, no border or frame. Story title: ${clean(title)}."
        return appendNotes(base, editorNotes)
    }

    private fun zoneNames(count: Int): List<String> = when (count) {
        1 -> listOf("centre")
        2 -> listOf("on the left", "on the right")
        3 -> listOf("on the left", "in the middle", "on the right")
        else -> (1..count).map { "position $it of $count from the left" }
    }

    private fun buildFallbackPrompt(title: String, theme: String, editorNotes: String?): String =
        appendNotes(
            "Gentle children's storybook illustration, suitable for ages 3-12, of a character pausing to think about " +
                "what to do next. Calm, safe, friendly scene; no fear, danger or conflict. " +
                "No text or letters. Title inspiration: ${clean(title)}. Theme: ${clean(theme)}.",
            editorNotes,
        )

    private fun appendNotes(base: String, editorNotes: String?): String =
        if (editorNotes == null) base else "$base\n\nAdditional instructions from the editor (child safety wins on any conflict):\n$editorNotes"

    /** Keeps letters of every script, including Tamil/Hindi vowel signs (\p{M}). */
    private fun clean(text: String): String =
        text.replace(Regex("[^\\p{L}\\p{M}\\p{N}\\s.,?!'-]"), " ").replace(Regex("\\s+"), " ").trim()

    companion object {
        private const val PLAY_THE_STORY_FORMAT = "play_the_story"

        /** Added to prompts sent with character portraits as reference images. */
        private const val REFERENCE_NOTE =
            "The reference pictures are the story's characters: whenever a character appears, draw them exactly like " +
                "their reference (same face, hair, age, skin tone, clothes, crown and colours). Do not copy the " +
                "reference's background or pose."
        /**
         * Picture-book pictures: the first reference is the picture just before, the rest are the characters. The new
         * picture is the next frame of the same film, not a new illustration.
         */
        private const val CONTINUITY_NOTE =
            "The FIRST reference picture is the moment just before this one in the same story: continue directly from " +
                "it, like the next frame of one animated film. Keep the same place, time of day, light, colours, art " +
                "style and the characters' looks, clothes and size, and keep the camera close to that view (a small " +
                "move closer, further or to the side is fine); change only what this moment changes, and move to a new " +
                "place only when this moment says the characters went somewhere else. The other reference pictures " +
                "are the story's characters: draw them exactly like their reference (same face, hair, age, skin tone, " +
                "clothes, crown and colours), without copying those pictures' background, pose or drawing style: draw " +
                "everything in this story's art style."
        private const val REFERENCE_MAX_SIDE = 512
        /** The picture before is sent larger than the character references: its whole scene carries on. */
        private const val CONTINUITY_REFERENCE_MAX_SIDE = 768
        private const val MAX_REFERENCES = 3
        /** How much of the lead-in scene's narration (its end) the first picture of a scene is told about. */
        private const val PREVIOUS_MOMENT_CHARS = 300

        /** Front full-body view of the turntable: drawn first, the reference for the other angles and frames. */
        const val TURNTABLE_FRONT = "turn_0"

        /**
         * Character select turntable (draw in this order): 8 angles, 45° apart, then 3 greeting frames. The app spins
         * through `poses.turn_*` while the child drags and plays `poses.hello_*` as the idle greeting.
         */
        val TURNTABLE_POSES: List<String> = (0 until 360 step 45).map { "turn_$it" } + (1..3).map { "hello_$it" }

        fun isTurntablePose(pose: String): Boolean = pose in TURNTABLE_POSES

        /** Character poses the generator can draw (see buildPosePrompt); the app reads `poses.thinking` at decisions. */
        val CHARACTER_POSES = setOf("thinking") + TURNTABLE_POSES

        /** Pause after each failed try (the last 0 = give up): 3 tries in all. */
        private val RETRY_PAUSES_MS = longArrayOf(15_000, 30_000, 0)

        /**
         * Tap areas matching [buildDecisionPrompt]'s layout: [count] equal columns, left to right, as
         * [x, y, w, h] fractions of the picture (a small gap between columns; editors can adjust them in Admin).
         */
        fun defaultTapAreas(count: Int): List<DoubleArray> {
            if (count <= 0) return emptyList()
            val gap = 0.02
            val width = 1.0 / count
            return (0 until count).map { i ->
                doubleArrayOf(round3(i * width + gap), 0.10, round3(width - 2 * gap), 0.80)
            }
        }

        private fun round3(v: Double): Double = kotlin.math.round(v * 1000) / 1000

        private const val SCENE_EXCERPT_CHARS = 600
        private const val CUSTOM_PROMPT_MAX_CHARS = 2000
        private const val MAX_IMAGES_PER_REQUEST = 12

        /**
         * Optional story-wide art style for picture-book pictures (graph root `pictureStyle`, best in English), so
         * every picture of a story is drawn the same way; without it the default soft 3D storybook look is used.
         */
        private const val PICTURE_STYLE_FIELD = "pictureStyle"

        /** Optional editor-written shots per scene (`segments.{id}.pictureShots: [{at, prompt}]`), see pictureShots. */
        private const val PICTURE_SHOTS_FIELD = "pictureShots"
        /** On a written shot or a choice: ids of the characters in that picture (only their portraits are sent). */
        private const val CAST_FIELD = "cast"
        private const val SHOT_PROMPT_MAX_CHARS = 1000

        /** Every story character is one individual: the model otherwise sometimes draws the bird (or a person) twice. */
        private const val ONE_OF_EACH_RULE =
            "Each named character is one single individual: draw each one AT MOST ONCE in the picture (never two " +
                "copies of the same bird, animal or person, no look-alikes), and draw only the characters this " +
                "moment is about. "

        /** Faces follow the narration, not a default smile. */
        private const val EMOTION_RULE =
            "Show each character's feeling in this moment clearly on the face and in the body, as the story says: sad " +
                "(drooping eyes and shoulders), worried (raised brows, hand on chin), angry or frustrated (frown, " +
                "clenched fists), surprised (wide eyes, open mouth), tired, determined, relieved or joyful. Do not give " +
                "everyone the same smile. The weather and place match the story (for example a drought shows dry cracked earth, " +
                "brown grass and empty riverbeds, not green meadows and flowing water). Child-safe: feelings can be " +
                "strong but nothing scary, no injury or violence. "

        /** Graph field read by the app's picture-book playback (`segments.{id}.pictures`). */
        private const val PICTURES_FIELD = "pictures"

        /** Optional per-choice picture description read by [generateChoiceImages] (`segments.{id}.choices[i].imagePrompt`). */
        private const val CHOICE_IMAGE_PROMPT_FIELD = "imagePrompt"
        private const val MIN_AUTO_PICTURES_PER_SCENE = 4
        const val MAX_PICTURES_PER_SCENE = 12

        /** About this many spoken words per picture (~9 s of Tamil narration) when no count is asked for. */
        private const val WORDS_PER_PICTURE = 15

        /** Pictures for a scene whose spoken narration is [spoken]: one per [WORDS_PER_PICTURE] words, 4..12. */
        fun autoPictureCount(spoken: String): Int {
            val words = spoken.split(Regex("\\s+")).count { it.isNotBlank() }
            return Math.round(words.toDouble() / WORDS_PER_PICTURE).toInt()
                .coerceIn(MIN_AUTO_PICTURES_PER_SCENE, MAX_PICTURES_PER_SCENE)
        }

        private val SENTENCE_END = Regex("(?<=[.!?।])\\s+")

        /** A moment of a scene: its text and where it starts, as a fraction (0..1) of the narration. */
        /** [cast]: ids of the characters in this picture (a written shot's `cast`); null = every playable character. */
        data class NarrationBeat(val text: String, val at: Double, val cast: Set<String>? = null)

        /**
         * Splits [narration] into at most [count] moments of whole sentences with about the same length, so each
         * picture is on screen for about the same time. `at` is the moment's first character as a fraction of the
         * text (narration speed is about even, so this matches the audio closely enough for a crossfade).
         */
        fun narrationBeats(narration: String, count: Int): List<NarrationBeat> {
            val text = narration.trim()
            if (text.isEmpty() || count <= 0) return emptyList()
            val sentences = text.split(SENTENCE_END).map { it.trim() }.filter { it.isNotEmpty() }
            val n = count.coerceAtMost(sentences.size)
            val target = text.length.toDouble() / n
            val beats = mutableListOf<NarrationBeat>()
            val current = StringBuilder()
            var start = 0
            var consumed = 0
            sentences.forEachIndexed { i, s ->
                if (current.isEmpty()) start = consumed
                if (current.isNotEmpty()) current.append(' ')
                current.append(s)
                consumed += s.length + 1
                val remainingSentences = sentences.size - i - 1
                val remainingBeats = n - beats.size - 1
                val full = consumed >= target * (beats.size + 1)
                if (remainingBeats > 0 && (full || remainingSentences == remainingBeats)) {
                    beats += NarrationBeat(current.toString(), round3(start.toDouble() / text.length))
                    current.clear()
                }
            }
            if (current.isNotEmpty()) beats += NarrationBeat(current.toString(), round3(start.toDouble() / text.length))
            return beats
        }
    }
}
