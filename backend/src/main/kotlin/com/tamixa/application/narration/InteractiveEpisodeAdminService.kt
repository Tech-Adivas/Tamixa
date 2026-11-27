package com.tamixa.application.narration

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import com.tamixa.application.narration.EmotionToToneMapper
import com.tamixa.application.port.StoryLibraryRepositoryPort
import com.tamixa.application.port.narration.NarrationLLMPort
import com.tamixa.application.storylibrary.StoryLibraryValidation
import com.tamixa.infrastructure.config.AppProperties
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class InteractiveEpisodeAdminService(
    private val storyLibraryRepository: StoryLibraryRepositoryPort,
    private val ttsService: TTSService,
    private val ssmlBuilder: SSMLBuilderService,
    private val audioStorageService: AudioStorageService,
    private val narrationLLMPort: NarrationLLMPort,
    private val objectMapper: ObjectMapper,
    private val appProperties: AppProperties,
    private val audioProxyCache: com.tamixa.application.stream.AudioProxyCache =
        com.tamixa.application.stream.AudioProxyCache(appProperties),
) {
    private val log = LoggerFactory.getLogger(javaClass)

    private fun interactiveCfg() = appProperties.interactiveEpisode

    private fun cappedLlmTokens(): Int = interactiveCfg().llmMaxOutputTokens.coerceIn(256, 32_768)

    private fun requireGraphSizeForLlm(json: String, label: String) {
        val max = interactiveCfg().maxInteractiveGraphCharsForLlm.coerceAtLeast(4_000)
        if (json.length > max) {
            throw IllegalArgumentException("$label is too large for LLM processing (max $max characters)")
        }
    }

    private fun requireStoryTextForLlm(text: String) {
        val max = interactiveCfg().maxStoryCharsForInteractiveLlm.coerceAtLeast(2_000)
        if (text.length > max) {
            throw IllegalArgumentException("Story text is too large for interactive LLM (max $max characters)")
        }
    }

    private fun defaultInteractiveLang(requested: String, storyFallback: String): String {
        val fb = interactiveCfg().defaultLanguageFallback.trim().lowercase().take(10).ifBlank { "ta" }
        return requested.trim().lowercase().take(10).ifBlank {
            storyFallback.trim().lowercase().take(10).ifBlank { fb }
        }.ifBlank { fb }
    }

    data class SegmentAudioInput(
        val segmentId: String,
        val text: String,
        val overwriteExisting: Boolean = false,
    )

    data class SegmentAudioResult(
        val segmentId: String,
        val audioUrl: String? = null,
        val status: String,
        val message: String? = null,
    )

    data class SegmentAudioBatchResult(
        val updatedGraphJson: String,
        val generated: List<SegmentAudioResult>,
        val skipped: List<SegmentAudioResult>,
        val failed: List<SegmentAudioResult>,
    )

    data class SegmentScriptsFillResult(
        val interactiveGraph: String,
        val filledSegmentIds: List<String>,
    )

    fun generateSegmentAudio(
        storyId: Long,
        language: String,
        voiceProfile: String,
        interactiveGraphJson: String,
        segments: List<SegmentAudioInput>,
    ): SegmentAudioBatchResult {
        val story = storyLibraryRepository.findById(storyId)
            ?: throw IllegalArgumentException("Story not found")
        val normalizedGraph = StoryLibraryValidation.normalizeInteractiveGraphJson(interactiveGraphJson)
            ?: throw IllegalArgumentException("Interactive graph is required")
        requireGraphSizeForLlm(normalizedGraph, "Interactive graph")
        StoryLibraryValidation.validateInteractiveGraphThemeAlignment(story.theme, story.category, normalizedGraph)
        val root = objectMapper.readTree(normalizedGraph) as? ObjectNode
            ?: throw IllegalArgumentException("Interactive graph must be a JSON object")
        val segmentsNode = root.path("segments")
        if (!segmentsNode.isObject) {
            throw IllegalArgumentException("Interactive graph must include a non-empty 'segments' object")
        }
        val toneMode = EmotionToToneMapper.toToneMode(story.emotionMode)
        val safeLang = defaultInteractiveLang(language, story.language)
        val safeVoiceProfile = voiceProfile.trim().take(120).ifBlank { "default" }
        val maxBatch = interactiveCfg().maxSegmentBatchSize.coerceIn(1, 200)
        if (segments.size > maxBatch) {
            throw IllegalArgumentException("Too many segments in one request (max $maxBatch)")
        }
        if (segments.isEmpty()) {
            throw IllegalArgumentException("At least one segment is required for audio generation")
        }
        val audioTag = audioKeyTag(root)
        // A story may name its own narrator (graph root "narratorVoice", a prebuilt Gemini voice such as "Leda"):
        // the default narration of this story then uses it, other stories keep the configured narrator.
        val storyVoice = root.path(NARRATOR_VOICE_FIELD).asText("").trim()
            .takeIf { safeVoiceProfile == "default" && STORY_VOICE_NAME.matches(it) }
        val ttsVoiceProfile = storyVoice?.let { "voice:$it" } ?: safeVoiceProfile
        log.info("Interactive segment audio batch storyId={} lang={} segmentCount={} tag={} storyVoice={}", storyId, safeLang, segments.size, audioTag, storyVoice)
        val generated = mutableListOf<SegmentAudioResult>()
        val skipped = mutableListOf<SegmentAudioResult>()
        val failed = mutableListOf<SegmentAudioResult>()

        for (input in segments) {
            val sid = input.segmentId.trim()
            if (sid.isBlank()) {
                failed += SegmentAudioResult(segmentId = "", status = "FAILED", message = "segmentId is required")
                continue
            }
            val segmentNode = segmentsNode.path(sid)
            if (!segmentNode.isObject) {
                failed += SegmentAudioResult(segmentId = sid, status = "FAILED", message = "Segment not found in graph")
                continue
            }
            val existingAudioUrl = segmentNode.path("audioUrl").asText("").trim()
            if (existingAudioUrl.isNotBlank() && !input.overwriteExisting) {
                skipped += SegmentAudioResult(segmentId = sid, audioUrl = existingAudioUrl, status = "SKIPPED", message = "audioUrl already present")
                continue
            }
            val rawText = input.text.trim()
            if (rawText.isBlank()) {
                failed += SegmentAudioResult(segmentId = sid, status = "FAILED", message = "Segment script is empty")
                continue
            }
            try {
                val ssml = ssmlBuilder.buildSSML(rawText, safeLang, story.age.coerceIn(1, 21), toneMode)
                val bytes = ttsService.synthesize(ssml, safeLang, ttsVoiceProfile)
                    ?: throw IllegalStateException("TTS provider returned empty audio")
                val key = audioStorageService.uploadNarrationAudio(
                    storyId,
                    safeLang,
                    "interactive_${slug(sid)}_${slug(safeVoiceProfile)}_$audioTag",
                    bytes
                )
                // Store the full CDN URL (e.g. https://d1ga398w5nxxhc.cloudfront.net/stories/...)
                // when INTERACTIVE_AUDIO_CDN_BASE_URL is configured, otherwise fall back to the
                // backend audio proxy URL. CloudFront URLs don't expire so they are safe to store in DB.
                // Re-recording reuses the key, so the URL carries a new ?v=: phones, the CDN and the /audio disk
                // cache then never play the old take, and may keep this one for good.
                val version = com.tamixa.application.stream.AudioProxyCache.newVersion()
                audioProxyCache.put(key, version, bytes)
                val publicUrl = resolvePublicAudioUrl(key) + "?v=" + version
                (segmentNode as ObjectNode).put("audioUrl", publicUrl)
                generated += SegmentAudioResult(segmentId = sid, audioUrl = publicUrl, status = "GENERATED")
            } catch (e: Exception) {
                log.warn("Interactive segment audio generation failed storyId={} segmentId={} lang={} err={}", storyId, sid, safeLang, e.message)
                failed += SegmentAudioResult(segmentId = sid, status = "FAILED", message = e.message ?: "Failed")
            }
        }
        return SegmentAudioBatchResult(
            updatedGraphJson = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(root),
            generated = generated,
            skipped = skipped,
            failed = failed,
        )
    }

    /**
     * Builds the public audio URL for a segment storage key.
     * Uses CloudFront CDN base URL when [AppProperties.CdnStreamProperties.interactiveAudioCdnBaseUrl] is set
     * (e.g. https://d1ga398w5nxxhc.cloudfront.net/stories/...).
     * Falls back to the backend audio proxy URL (AUDIO_PUBLIC_BASE_URL/audio/...) for dev/local.
     */
    private fun resolvePublicAudioUrl(storageKey: String): String {
        val cdnBase = appProperties.cdn.interactiveAudioCdnBaseUrl.trim().trimEnd('/')
        return if (cdnBase.isNotBlank()) {
            "$cdnBase/$storageKey"
        } else {
            val base = appProperties.audio.publicBaseUrl.trimEnd('/')
            "$base/audio/$storageKey"
        }
    }

    /**
     * Writes spoken narration into each segment's `text` when it is missing or blank, using the story as context.
     * Does not change graph structure or choice wiring.
     */
    fun fillMissingSegmentNarrationScripts(
        storyId: Long,
        language: String,
        interactiveGraphJson: String,
        storyText: String?,
    ): SegmentScriptsFillResult {
        val story = storyLibraryRepository.findById(storyId)
            ?: throw IllegalArgumentException("Story not found")
        val normalized = StoryLibraryValidation.normalizeInteractiveGraphJson(interactiveGraphJson)
            ?: throw IllegalArgumentException("Interactive graph is required")
        requireGraphSizeForLlm(normalized, "Interactive graph")
        StoryLibraryValidation.validateInteractiveGraphThemeAlignment(story.theme, story.category, normalized)
        validateGraphConnectivity(normalized)
        val sourceText = storyText?.trim().takeUnless { it.isNullOrBlank() } ?: story.content.trim()
        if (sourceText.isBlank()) throw IllegalArgumentException("Story content is empty")
        requireStoryTextForLlm(sourceText)
        val lang = defaultInteractiveLang(language, story.language)
        log.info("Interactive segment script fill storyId={} lang={}", storyId, lang)
        val pretty = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(objectMapper.readTree(normalized))
        val (graph, filled) = fillMissingSegmentNarrationScriptsInternal(
            pretty,
            sourceText,
            story.age.coerceIn(1, 21),
            lang,
        )
        return SegmentScriptsFillResult(interactiveGraph = graph, filledSegmentIds = filled)
    }

    fun generateInteractiveGraphFromStory(
        storyId: Long,
        language: String,
        storyText: String?,
    ): String {
        val story = storyLibraryRepository.findById(storyId)
            ?: throw IllegalArgumentException("Story not found")
        val sourceText = storyText?.trim().takeUnless { it.isNullOrBlank() } ?: story.content.trim()
        if (sourceText.isBlank()) throw IllegalArgumentException("Story content is empty")
        requireStoryTextForLlm(sourceText)
        val lang = defaultInteractiveLang(language, story.language)
        val langName = INTERACTIVE_LANGUAGE_NAMES[lang] ?: lang
        log.info("Interactive graph from story LLM storyId={} lang={}", storyId, lang)
        val age = story.age.coerceIn(1, 21)
        // Step 1: plan the branching structure (short outlines). A single answer that also wrote every scene in full
        // came back far too short in Tamil, so the narration is written per scene in step 2.
        val planPrompt = """
Plan an interactive episode graph in STRICT JSON only. No markdown, no commentary, no code fences.
Placeholders in <angle brackets> show WHAT to write; never copy them literally.

Schema (shape only):
{
  "startSegmentId": "<first_scene_id>",
  "segments": {
    "<first_scene_id>": {
      "outline": "<2-3 sentences, in English: what happens in this scene>",
      "question": "<closing question to the child, in $langName>",
      "audioUrl": "",
      "choices": [
        { "id": "c1", "label": "<short $langName answer>", "nextSegmentId": "<scene_id>", "skillDeltas": { "wisdom": 1 } },
        { "id": "c2", "label": "<different short $langName answer>", "nextSegmentId": "<scene_id>", "skillDeltas": { "wisdom": -1 } }
      ]
    },
    "<scene_id>": { "outline": "<what happens>", "audioUrl": "", "choices": [] }
  }
}

Story structure:
- The input story is the MAIN PATH. Its scenes, followed in order, must cover ALL of the story's events, characters
  and setting from beginning to end. Only the alternative branches are new, and they must fit the same world.
- Put choices at real decision moments where the child can learn something (safety, kindness, honesty, money, focus),
  not at trivial moments. Use 2-3 choice points in total, each with 2 or 3 choices.
- Every branch must reach an ending (a segment with "choices": []). Include at least two different endings; a less wise
  choice leads to a gentle, safe consequence and a lesson, never to harm, fear or punishment.
- Every ending RESOLVES the story's main problem (e.g. what was lost is found, the conflict is settled) and makes its
  lesson clear. No ending may stop in the middle of the problem.

What counts as wise (for young children):
- The wiser choice is the one a caring parent would want: staying safe, asking or telling a trusted adult, being honest,
  kind, patient or careful with money. Going somewhere unsafe alone (forest, river, road, strangers) is NEVER the wiser
  choice, even if it sounds brave or exciting.

Questions and choices:
- Every segment that has choices MUST have a "question": ONE simple question to the child about what the character
  should do next, written in $langName for age $age. Make each question specific to that moment (mention the actual
  situation, e.g. "<character> heard a noise near the river — what should she do?"); no two questions may be the same.
- Each choice "label" is a short answer to that question (2-5 words) in $langName; labels of one question must be clearly different.
- Give every choice "skillDeltas" with one or two of these keys: wisdom, social, money, balance. Use +1 for the wiser
  choice and 0 or -1 for the less wise one.
- Endings (no choices) have no "question".

Format:
- 5-9 segments total, exactly one start segment; segment ids are short snake_case English words.
- Every choice.nextSegmentId must exist in segments. Set every audioUrl to an empty string.
""".trimIndent()
        var plan = requestInteractiveGraph(sourceText, planPrompt)
        val problems = interactiveGraphQualityProblems(plan, lang, checkNarration = false)
        if (problems.isNotEmpty()) {
            // One corrective pass: models sometimes return too few segments or copy the example's language.
            log.warn("Interactive graph storyId={} plan needs a retry: {}", storyId, problems.joinToString("; "))
            val retryPrompt = planPrompt + "\n\nYour previous answer was rejected because:\n" +
                problems.joinToString("\n") { "- $it" } + "\nReturn a complete new graph that fixes all of these."
            plan = requestInteractiveGraph(sourceText, retryPrompt)
            val remaining = interactiveGraphQualityProblems(plan, lang, checkNarration = false)
            if (remaining.isNotEmpty()) {
                log.warn("Interactive graph storyId={} plan still has issues after retry: {}", storyId, remaining.joinToString("; "))
            }
        }
        // Step 2: write each scene's narration from its outline (parallel; failures fall back to the batch fill).
        val written = writeSegmentNarrations(plan, sourceText, age, langName, storyId)
        val (withScripts, _) = fillMissingSegmentNarrationScriptsInternal(written, sourceText, age, lang)
        val result = ensureChoiceQuestions(withScripts, storyId)
        val finalIssues = interactiveGraphQualityProblems(result, lang, checkNarration = true)
        if (finalIssues.isNotEmpty()) {
            log.warn("Interactive graph storyId={} generated with issues: {}", storyId, finalIssues.joinToString("; "))
        }
        return result
    }

    /**
     * Writes each planned segment's spoken narration ("text") from its outline, one focused LLM call per segment, and
     * drops the planning-only "outline" field. Segments whose call fails are left blank for the batch fill to cover.
     */
    private fun writeSegmentNarrations(planJson: String, sourceText: String, age: Int, langName: String, storyId: Long): String {
        val root = objectMapper.readTree(planJson) as ObjectNode
        val segments = root.path("segments") as ObjectNode
        val planOverview = segments.fields().asSequence().joinToString("\n") { (id, seg) ->
            val next = seg.path("choices").joinToString(", ") { "\"${it.path("label").asText()}\" -> ${it.path("nextSegmentId").asText()}" }
            "- $id: ${seg.path("outline").asText("")}" + if (next.isNotBlank()) " | choices: $next" else " | ENDING"
        }
        val previous = mutableMapOf<String, String>()
        segments.fields().forEach { (id, seg) ->
            seg.path("choices").forEach { previous.putIfAbsent(it.path("nextSegmentId").asText(), id) }
        }
        val ids = segments.fieldNames().asSequence().toList()
        val pool = java.util.concurrent.Executors.newFixedThreadPool(minOf(4, ids.size.coerceAtLeast(1)))
        try {
            val futures = ids.associateWith { id ->
                val seg = segments.get(id)
                val question = seg.path("question").asText("").trim()
                val cameFrom = previous[id]?.let { "It follows scene \"$it\" (${segments.path(it).path("outline").asText("")})." }
                    ?: "It is the opening scene."
                val ending = if (question.isNotBlank()) {
                    "End the narration with exactly this question, as the very last sentence: $question"
                } else {
                    "This is an ending: it must RESOLVE the story's main problem the way the original story does " +
                        "(e.g. what was lost is found, everyone is safe), then close calmly with a gentle lesson. " +
                        "Do not ask a question."
                }
                val prompt = """
Write the spoken narration for ONE scene of a child-safe interactive story, in $langName, for a child of about $age.
The input text is the full original story; keep its characters, names, setting and facts, and reuse its events and
dialogue when this scene covers them.

All scenes of the episode:
$planOverview

Write scene "$id": ${seg.path("outline").asText("")}
$cameFrom
$ending

Rules: 100-150 words (8-12 sentences) of warm, vivid narration a storyteller reads aloud, continuing smoothly from the
previous scene. Plain $langName text only: no title, no scene id, no markdown, no speaker labels, no stage directions.
""".trimIndent()
                pool.submit<String> {
                    narrationLLMPort.transformWithCustomPrompt(sourceText, prompt, SEGMENT_NARRATION_MAX_TOKENS).formattedText.trim()
                }
            }
            futures.forEach { (id, future) ->
                val seg = segments.get(id) as ObjectNode
                val text = runCatching { future.get(3, java.util.concurrent.TimeUnit.MINUTES) }
                    .onFailure { log.warn("Interactive graph storyId={}: writing segment {} failed: {}", storyId, id, it.message) }
                    .getOrNull().orEmpty()
                seg.put("text", stripCodeFence(text))
                seg.remove("outline")
            }
        } finally {
            pool.shutdownNow()
        }
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(root)
    }

    private fun requestInteractiveGraph(sourceText: String, prompt: String): String {
        val modelOut = narrationLLMPort.transformWithCustomPrompt(sourceText, prompt, cappedLlmTokens()).formattedText.trim()
        val normalized = StoryLibraryValidation.normalizeInteractiveGraphJson(stripCodeFence(modelOut))
            ?: throw IllegalArgumentException("Model did not return valid interactive graph JSON")
        requireGraphSizeForLlm(normalized, "Model interactive graph")
        validateGraphConnectivity(normalized)
        return normalized
    }

    /** Human-readable reasons a generated graph falls short of the prompt's rules (empty = good enough). */
    internal fun interactiveGraphQualityProblems(graphJson: String, lang: String, checkNarration: Boolean): List<String> {
        val segments = objectMapper.readTree(graphJson).path("segments")
        if (!segments.isObject) return listOf("the graph has no segments object")
        val problems = mutableListOf<String>()
        if (segments.size() < 5) problems.add("it has only ${segments.size()} segments; write 5-9")
        val choiceSegments = segments.fields().asSequence().filter { it.value.path("choices").size() > 0 }.toList()
        if (choiceSegments.isEmpty()) problems.add("no segment has choices")
        if (checkNarration) {
            val short = segments.fields().asSequence()
                .filter { it.value.path("text").asText("").trim().split(Regex("\\s+")).count { w -> w.isNotBlank() } < MIN_SEGMENT_WORDS }
                .map { it.key }.toList()
            if (short.isNotEmpty()) problems.add("segments ${short.joinToString(", ")} have under $MIN_SEGMENT_WORDS words")
        }
        val noQuestion = choiceSegments.filter { it.value.path("question").asText("").isBlank() }.map { it.key }
        if (noQuestion.isNotEmpty()) problems.add("segments ${noQuestion.joinToString(", ")} have choices but no \"question\"")
        val repeated = choiceSegments.map { it.value.path("question").asText("").trim() }.filter { it.isNotBlank() }
            .groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        if (repeated.isNotEmpty()) problems.add("these questions are repeated; make each specific to its moment: ${repeated.joinToString(" | ")}")
        val sameTarget = choiceSegments.filter { (_, seg) ->
            val targets = seg.path("choices").map { it.path("nextSegmentId").asText() }
            targets.size != targets.toSet().size
        }.map { it.key }
        if (sameTarget.isNotEmpty()) {
            problems.add("in ${sameTarget.joinToString(", ")} several choices lead to the same segment; each choice must lead somewhere different")
        }
        if (lang != "en") {
            // Latin letters in a question/label mean English (or a name spelt in English) leaked into the story language.
            val asciiOnly = choiceSegments.filter { (_, seg) ->
                val texts = listOf(seg.path("question").asText("")) + seg.path("choices").map { it.path("label").asText("") }
                texts.any { t -> t.any { c -> c in 'a'..'z' || c in 'A'..'Z' } }
            }.map { it.key }
            if (asciiOnly.isNotEmpty()) {
                val name = INTERACTIVE_LANGUAGE_NAMES[lang] ?: lang
                problems.add("questions or choice labels in ${asciiOnly.joinToString(", ")} are not written in $name")
            }
        }
        return problems
    }

    /**
     * Every segment with choices should carry a `question` (shown in the app's answer popup). When the model left it
     * out, take the closing question sentence of the narration — the same rule the mobile player uses.
     */
    private fun ensureChoiceQuestions(graphJson: String, storyId: Long): String {
        val root = objectMapper.readTree(graphJson) as? ObjectNode ?: return graphJson
        val segments = root.path("segments") as? ObjectNode ?: return graphJson
        val noQuestion = mutableListOf<String>()
        segments.fields().forEach { (id, node) ->
            val seg = node as? ObjectNode ?: return@forEach
            if (seg.path("choices").size() == 0 || seg.path("question").asText("").isNotBlank()) return@forEach
            val derived = seg.path("text").asText("").trim().split(SENTENCE_END).takeLast(2)
                .lastOrNull { it.trim().endsWith("?") }?.trim()
            if (derived.isNullOrBlank()) noQuestion.add(id) else seg.put("question", derived)
        }
        if (noQuestion.isNotEmpty()) {
            log.warn("Interactive graph storyId={}: choice segments without a question: {}", storyId, noQuestion.joinToString(", "))
        }
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(root)
    }


    /**
     * The story's audio file tag (graph root `audioKeyTag`), made once and kept in the graph. The shared bucket holds
     * several databases' stories under the same numeric ids (`stories/78/...` can be another team's story 78), so a
     * plain `interactive_{segment}_{voice}` key could overwrite someone else's narration; the tag keeps keys unique.
     * It is the same for every segment and language, so a language's audio is still found by swapping the language
     * folder ([com.tamixa.application.storylibrary.InteractiveGraphPlaybackPathRewrite]).
     */
    internal fun audioKeyTag(root: ObjectNode): String {
        root.path(AUDIO_KEY_TAG_FIELD).asText("").trim().takeIf { AUDIO_KEY_TAG.matches(it) }?.let { return it }
        val tag = java.util.UUID.randomUUID().toString().replace("-", "").take(10)
        root.put(AUDIO_KEY_TAG_FIELD, tag)
        return tag
    }

    private fun slug(value: String): String =
        value.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(50).ifBlank { "segment" }

    private fun stripCodeFence(raw: String): String {
        var out = raw.trim()
        out = out.removePrefix("```json").removePrefix("```JSON").trim()
        out = out.removePrefix("```").trim()
        out = out.removeSuffix("```").trim()
        return out
    }

    private fun fillMissingSegmentNarrationScriptsInternal(
        graphJson: String,
        sourceText: String,
        age: Int,
        lang: String,
    ): Pair<String, List<String>> {
        val root = objectMapper.readTree(graphJson) as? ObjectNode
            ?: throw IllegalArgumentException("Interactive graph must be a JSON object")
        val segments = root.path("segments") as? ObjectNode
            ?: throw IllegalArgumentException("Interactive graph must include a segments object")
        val missing = mutableListOf<String>()
        segments.fields().forEach { (id, node) ->
            if (node.isObject && node.path("text").asText("").isBlank()) {
                missing.add(id)
            }
        }
        if (missing.isEmpty()) {
            return graphJson to emptyList()
        }
        log.info("Interactive segment scripts: LLM fill for {} segment id(s)", missing.joinToString(", "))
        val graphSnapshot = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(root)
        val prompt = """
You write spoken narration for a child-safe interactive learning episode.

Master story (context for tone and facts):
---
$sourceText
---

Current interactive graph JSON (do not change structure, ids, or choices—only supply missing narration):
$graphSnapshot

These segment ids have blank or missing "text" and need spoken lines for text-to-speech. Audience age about $age. Language/locale code: $lang.

Return STRICT JSON only—no markdown, no code fences. Return one JSON object whose keys are exactly these segment ids:
${missing.joinToString(", ")}

Each value must be a single string: 8-12 sentences (100-150 words) that a narrator would read aloud. Use rich, engaging language with vivid descriptions, dialogue, and sensory details. Make the narration immersive and detailed while remaining child-safe and age-appropriate. No bullet lists, no speaker labels, no *italics*.

If a segment has choices, its narration MUST end with exactly its "question" text (or, when it has none, with one clear question asking the child what the character should do next, answered by its choice labels). Endings (no choices) close with a calm final line and no question.

Example shape: { "intro": "First line. Second line. Third line...", "outcome_a": "..." }
""".trimIndent()
        val modelOut = narrationLLMPort.transformWithCustomPrompt(sourceText, prompt, cappedLlmTokens()).formattedText.trim()
        val jsonOnly = stripCodeFence(modelOut)
        val mapNode = runCatching { objectMapper.readTree(jsonOnly) }.getOrElse {
            throw IllegalArgumentException("Model did not return valid JSON for segment scripts")
        }
        if (!mapNode.isObject) {
            throw IllegalArgumentException("Segment scripts response must be a JSON object")
        }
        val filled = mutableListOf<String>()
        for (sid in missing) {
            var narration = mapNode.path(sid).asText("").trim()
            if (narration.isBlank()) {
                narration = mapNode.path("segments").path(sid).asText("").trim()
            }
            if (narration.isBlank()) {
                throw IllegalArgumentException("Model returned empty narration for segment: $sid")
            }
            val seg = segments.get(sid) as? ObjectNode
                ?: throw IllegalArgumentException("Segment not found in graph: $sid")
            seg.put("text", narration)
            filled.add(sid)
        }
        val out = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(root)
        return out to filled
    }

    private fun validateGraphConnectivity(graphJson: String) {
        val root = objectMapper.readTree(graphJson)
        val startSegmentId = root.path("startSegmentId").asText("").trim()
        val segments = root.path("segments")
        if (startSegmentId.isBlank() || !segments.isObject || segments.size() == 0) {
            throw IllegalArgumentException("Interactive graph must include startSegmentId and segments")
        }
        if (!segments.has(startSegmentId)) {
            throw IllegalArgumentException("startSegmentId is not present inside segments")
        }
        val ids = segments.fieldNames().asSequence().toSet()
        val missingTargets = mutableListOf<String>()
        segments.fields().forEach { (id, node) ->
            val choices = node.path("choices")
            if (!choices.isArray) return@forEach
            choices.forEach { c: JsonNode ->
                val next = c.path("nextSegmentId").asText("").trim()
                if (next.isNotBlank() && !ids.contains(next)) {
                    missingTargets += "$id->$next"
                }
            }
        }
        if (missingTargets.isNotEmpty()) {
            throw IllegalArgumentException("Invalid graph links: ${missingTargets.joinToString(", ")}")
        }
    }
}

/** Sentence boundary for picking a segment's closing question (matches mobile InteractiveStoryGraph.questionText). */
private val SENTENCE_END = Regex("""(?<=[.!?।])\s+""")

/** Language names for prompts: models follow "Tamil" far more reliably than the code "ta". */
private val INTERACTIVE_LANGUAGE_NAMES = mapOf(
    "ta" to "Tamil", "en" to "English", "hi" to "Hindi", "te" to "Telugu", "kn" to "Kannada", "ml" to "Malayalam",
)

/** Below this many words a generated scene is reported as too short (Tamil words are long; 100-150 is the target). */
private const val MIN_SEGMENT_WORDS = 60

/** Output cap for one scene's narration (~150 Tamil words fit comfortably). */
private const val SEGMENT_NARRATION_MAX_TOKENS = 3_000

/** Graph root field holding the story's audio file tag (see InteractiveEpisodeAdminService.audioKeyTag). */
private const val AUDIO_KEY_TAG_FIELD = "audioKeyTag"
private val AUDIO_KEY_TAG = Regex("[a-z0-9]{6,32}")

/** Graph root field naming the story's own narrator voice (a prebuilt Gemini voice name, e.g. "Leda"). */
private const val NARRATOR_VOICE_FIELD = "narratorVoice"
private val STORY_VOICE_NAME = Regex("[A-Za-z]{2,30}")
