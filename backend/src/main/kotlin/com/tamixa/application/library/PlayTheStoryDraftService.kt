package com.tamixa.application.library

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import com.tamixa.application.port.StoryLibraryRepositoryPort
import com.tamixa.application.port.narration.NarrationLLMPort
import com.tamixa.application.story.ContentModerationException
import com.tamixa.application.story.ModerationContext
import com.tamixa.application.story.StoryModerationService
import com.tamixa.application.story.StorySafetyMiddleware
import com.tamixa.application.storylibrary.StoryLibraryValidation
import com.tamixa.infrastructure.config.AppProperties
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * AI draft of a "Play the story" story (docs/specs/play-the-story.md) from a short idea: characters (with how they
 * look), each character's own scenes told from their side, decisions with a thought bubble and drawable options,
 * remembered facts that cross between characters, shared moments and endings.
 *
 * Two steps, like the interactive draft from a story: a strict-JSON plan (checked, one corrective retry), then each
 * scene's narration written separately. All text goes through story moderation and the child-safety blocklist. The
 * draft is returned for the editor to review — nothing is saved here.
 */
@Service
class PlayTheStoryDraftService(
    private val repository: StoryLibraryRepositoryPort,
    private val narrationLLM: NarrationLLMPort,
    private val objectMapper: ObjectMapper,
    private val appProperties: AppProperties,
    private val moderation: StoryModerationService,
    private val safety: StorySafetyMiddleware,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    data class DraftRequest(
        val idea: String,
        val characterCount: Int = 2,
        val decisionsPerCharacter: Int = 2,
        val age: Int? = null,
        val language: String? = null,
    )

    /** Draft graph JSON for library story [storyId]. @throws IllegalArgumentException, ContentModerationException */
    fun draft(storyId: Long, request: DraftRequest): String {
        val story = repository.findById(storyId) ?: throw IllegalArgumentException("Story not found")
        val idea = safety.sanitizeParentCustomPrompt(request.idea)
            ?: throw IllegalArgumentException("Please describe the story idea in a few simple words (it can't be used as written).")
        val lang = (request.language ?: story.language).trim().lowercase().ifBlank { "ta" }
        val langName = LANGUAGE_NAMES[lang] ?: lang
        val age = (request.age ?: story.age).coerceIn(3, 12)
        val characters = request.characterCount.coerceIn(2, 3)
        val decisions = request.decisionsPerCharacter.coerceIn(1, 3)
        log.info("Play-the-story draft storyId={} lang={} age={} characters={} decisions={}", storyId, lang, age, characters, decisions)

        val planPrompt = planPrompt(langName, age, characters, decisions)
        var plan = requestPlan(idea, planPrompt)
        var problems = planProblems(plan, characters)
        if (problems.isNotEmpty()) {
            log.warn("Play-the-story draft storyId={} plan retry: {}", storyId, problems.joinToString("; "))
            plan = requestPlan(
                idea,
                planPrompt + "\n\nYour previous answer was rejected because:\n" + problems.joinToString("\n") { "- $it" } +
                    "\nReturn a complete new JSON that fixes all of these.",
            )
            problems = planProblems(plan, characters)
            if (problems.isNotEmpty()) {
                throw IllegalArgumentException("The AI draft was incomplete (${problems.take(3).joinToString("; ")}). Please try again.")
            }
        }
        normalize(plan)
        writeNarrations(plan, idea, langName, age, storyId)
        checkSafety(plan, lang, age, storyId)
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(plan)
    }

    private fun planPrompt(langName: String, age: Int, characters: Int, decisions: Int) = """
Plan a "Play the story" interactive story in STRICT JSON only. No markdown, no commentary, no code fences.
The input text is the editor's idea for the story. Placeholders in <angle brackets> show WHAT to write; never copy them.

How the story works: the child picks ONE of $characters characters and plays the story as that character. The
narrator tells that character's own side. At decision moments the story pauses, the character thinks a question to
themself (a thought bubble) and the child taps one of 2 picture cards (options). Each character sees the SAME main
events from their own side, like the Rashomon effect: the same moment looks different to each of them. Choices are
remembered (facts) and change what OTHER characters can do or what happens to them later.

Schema (shape only):
{
  "summary": "<2 short sentences in $langName for the child before choosing a character>",
  "characters": [
    { "id": "<snake_case>", "name": "<name in $langName>", "about": "<6-10 words in $langName: who they are>",
      "appearance": "<in ENGLISH: species, age, skin or fur colour, hair, clothes and colours, one special item — enough to draw the same character every time>",
      "transformText": "<one short excited line in $langName: now you are <name>!>",
      "startSegmentId": "<this character's first scene id>" }
  ],
  "facts": [ { "id": "<snake_case>", "label": "<English, e.g. king_took_the_safe_road>" } ],
  "moments": [ { "id": "<snake_case>", "title": "<2-4 words in $langName>" } ],
  "endings": [ { "id": "<snake_case>", "title": "<2-5 words in $langName>" } ],
  "segments": {
    "<scene_id>": {
      "characterId": "<character id>",
      "outline": "<in ENGLISH, 2-3 sentences: what happens in this scene, from this character's side>",
      "moment": "<a moment id, only when this scene is this character's view of that shared moment>",
      "thought": "<decision scenes only: the character's inner question in $langName, first person, e.g. 'Shall I ... or ...?'>",
      "choices": [
        { "id": "c1", "label": "<2-6 words in $langName: a concrete action that can be drawn>", "nextSegmentId": "<scene id>",
          "sets": { "<fact id>": true } },
        { "id": "c2", "label": "<a clearly different drawable action>", "nextSegmentId": "<scene id>",
          "requires": { "<fact id>": false } }
      ]
    },
    "<scene_id_that_continues_by_itself>": { "characterId": "…", "outline": "…", "choices": [],
      "branches": [ { "when": { "<fact id>": true }, "nextSegmentId": "<scene id>" } ], "nextSegmentId": "<default next scene id>" },
    "<ending_scene_id>": { "characterId": "…", "outline": "…", "ending": "<ending id>", "choices": [] }
  }
}

Rules:
- Exactly $characters characters, all playable. Each has its OWN scenes (characterId) and its own start scene; scene
  ids start with the character id (e.g. "king_1", "king_2a"). A choice or branch only leads to the same character's scenes.
- Each character: exactly $decisions decision scenes on every path (scenes with 2 choices), 4-8 scenes in all, and every
  path ends in an ending scene ("ending" set, "choices": []). Use 3-5 endings in the story; endings may be shared.
- At least 2 moments, each seen by at least 2 characters (each has a scene with that "moment"), told differently.
- At least 1 fact set by one character's choice ("sets") that changes ANOTHER character's story: a "requires" on one
  of their choices (the other option must stay available), or a "branches" entry on one of their scenes. A fact that
  was never set counts as false. Every fact used must be listed in "facts".
- Options are concrete things a child can see and tap (a road vs a forest path, asking a guard vs crossing a bridge),
  never yes/no. Two options of one decision must be clearly different. The "thought" names the dilemma without
  telling which option is right.
- Child safety for age $age: warm and gentle; no violence, injury, fear, weapons or scary danger. A less wise choice
  leads to a gentle, safe consequence and a lesson. Going somewhere unsafe alone or with strangers is never the wise
  choice. Every ending resolves the story's problem kindly.
- Every nextSegmentId and branch target must exist in "segments". Do not write narration yet (only "outline").
""".trimIndent()

    private fun requestPlan(idea: String, prompt: String): ObjectNode {
        val out = narrationLLM.transformWithCustomPrompt(idea, prompt, maxTokens()).formattedText.trim()
        val json = StoryLibraryValidation.normalizeInteractiveGraphJson(stripCodeFence(out))
            ?: throw IllegalArgumentException("The AI did not return a valid story plan. Please try again.")
        return objectMapper.readTree(json) as? ObjectNode
            ?: throw IllegalArgumentException("The AI did not return a valid story plan. Please try again.")
    }

    /** Human-readable reasons the plan doesn't follow the rules (empty = good enough). */
    internal fun planProblems(plan: ObjectNode, expectedCharacters: Int): List<String> {
        val problems = mutableListOf<String>()
        val segments = plan.path("segments").takeIf { it.isObject } ?: return listOf("\"segments\" is missing")
        val chars = plan.path("characters").takeIf { it.isArray }?.toList().orEmpty()
        if (chars.size != expectedCharacters) problems += "there must be exactly $expectedCharacters characters (found ${chars.size})"
        val facts = plan.path("facts").mapNotNull { it.path("id").asText("").ifBlank { null } }.toSet()
        val endings = plan.path("endings").mapNotNull { it.path("id").asText("").ifBlank { null } }.toSet()
        for (c in chars) {
            val id = c.path("id").asText("")
            val start = c.path("startSegmentId").asText("")
            if (id.isBlank()) problems += "a character has no id"
            if (c.path("appearance").asText("").isBlank()) problems += "character $id has no appearance"
            if (!segments.has(start)) problems += "character $id: startSegmentId \"$start\" is not a scene"
            else if (!reachesEnding(segments, start)) problems += "character $id: a path never reaches an ending"
        }
        segments.fields().forEach { (id, s) ->
            val owner = s.path("characterId").asText("")
            val targets = s.path("choices").map { it.path("nextSegmentId").asText("") } +
                s.path("branches").map { it.path("nextSegmentId").asText("") } +
                listOfNotNull(s.path("nextSegmentId").asText("").ifBlank { null })
            targets.forEach { t ->
                if (!segments.has(t)) problems += "scene $id points to missing scene \"$t\""
                else if (segments.path(t).path("characterId").asText("") != owner) problems += "scene $id leads into another character's scene \"$t\""
            }
            val choices = s.path("choices")
            if (choices.size() > 0) {
                if (choices.size() < 2) problems += "decision scene $id needs 2 options"
                if (s.path("thought").asText("").isBlank()) problems += "decision scene $id has no thought"
                if (choices.any { it.path("label").asText("").isBlank() }) problems += "decision scene $id has an empty option"
            }
            (choices.flatMap { listOf(it.path("sets"), it.path("requires")) } + s.path("branches").map { it.path("when") })
                .flatMap { it.fieldNames().asSequence().toList() }
                .filter { it !in facts }
                .forEach { problems += "scene $id uses fact \"$it\" that is not in \"facts\"" }
            s.path("ending").asText("").takeIf { it.isNotBlank() && it !in endings }
                ?.let { problems += "scene $id uses ending \"$it\" that is not in \"endings\"" }
        }
        val momentOwners = segments.fields().asSequence()
            .mapNotNull { (_, s) -> s.path("moment").asText("").ifBlank { null }?.let { it to s.path("characterId").asText("") } }
            .groupBy({ it.first }, { it.second })
        if (momentOwners.count { it.value.toSet().size >= 2 } < 1) problems += "no moment is seen by 2 characters"
        val setFacts = segments.flatMap { s -> s.path("choices").flatMap { it.path("sets").fieldNames().asSequence().toList() } }.toSet()
        if (setFacts.isEmpty()) problems += "no choice remembers a fact (\"sets\")"
        return problems.distinct()
    }

    private fun reachesEnding(segments: JsonNode, start: String): Boolean {
        val seen = HashSet<String>()
        val queue = ArrayDeque(listOf(start))
        while (queue.isNotEmpty()) {
            val id = queue.removeFirst()
            if (!seen.add(id)) continue
            val s = segments.path(id)
            val next = s.path("choices").map { it.path("nextSegmentId").asText("") } +
                s.path("branches").map { it.path("nextSegmentId").asText("") } +
                listOfNotNull(s.path("nextSegmentId").asText("").ifBlank { null })
            if (next.isEmpty()) return true
            next.filter { segments.has(it) }.forEach { queue.addLast(it) }
        }
        return false
    }

    /** App fields: format, default start, empty audio, ending scenes without a next scene. */
    private fun normalize(plan: ObjectNode) {
        plan.put("format", PLAY_THE_STORY_FORMAT)
        val first = plan.path("characters").firstOrNull()?.path("startSegmentId")?.asText("").orEmpty()
        plan.put("startSegmentId", first)
        plan.path("segments").fields().forEach { (_, s) ->
            val seg = s as? ObjectNode ?: return@forEach
            seg.put("audioUrl", "")
            if (seg.path("choices").size() > 0) seg.remove("nextSegmentId")
            if (!seg.has("choices")) seg.putArray("choices")
        }
    }

    /** Each scene's spoken narration, from its outline (4 at a time); drops the planning-only outlines. */
    private fun writeNarrations(plan: ObjectNode, idea: String, langName: String, age: Int, storyId: Long) {
        val segments = plan.path("segments") as ObjectNode
        val names = plan.path("characters").associate { it.path("id").asText("") to it.path("name").asText("") }
        val overview = segments.fields().asSequence().joinToString("\n") { (id, s) ->
            "- $id (${names[s.path("characterId").asText("")] ?: "?"}): ${s.path("outline").asText("")}"
        }
        val pool = Executors.newFixedThreadPool(4)
        try {
            val futures = segments.fieldNames().asSequence().toList().associateWith { id ->
                val s = segments.path(id)
                val who = names[s.path("characterId").asText("")].orEmpty()
                val thought = s.path("thought").asText("").trim()
                val close = when {
                    thought.isNotBlank() ->
                        "This is a decision moment. Describe the situation so the two options are clear as things $who can " +
                            "see (${s.path("choices").joinToString(" / ") { it.path("label").asText("") }}), without saying " +
                            "which is right. End with $who thinking to themself, as the last sentence: \"$thought\" (e.g. " +
                            "'… என்று $who மனதுக்குள் நினைத்தான்' in Tamil, or the same in $langName)."
                    s.path("ending").asText("").isNotBlank() ->
                        "This is an ending: resolve the story's problem kindly from $who's side and close with a gentle lesson. No question."
                    else -> "The story continues by itself after this scene. No question."
                }
                val prompt = """
Write the spoken narration for ONE scene of a child-safe interactive story in $langName, for a child of about $age.
The child plays as $who: tell it from $who's side (what $who sees, feels and wonders), warm and vivid.
The input text is the editor's story idea.

All scenes of the story (each character has their own side of the same events):
$overview

Write scene "$id": ${s.path("outline").asText("")}
$close

Rules: 80-130 words read aloud by a storyteller. Plain $langName text only: no title, no scene id, no markdown,
no speaker labels, no stage directions. Gentle and safe: no violence, injury, weapons or frightening danger.
""".trimIndent()
                pool.submit<String> { narrationLLM.transformWithCustomPrompt(idea, prompt, SCENE_MAX_TOKENS).formattedText.trim() }
            }
            futures.forEach { (id, f) ->
                val seg = segments.get(id) as ObjectNode
                val text = runCatching { f.get(3, TimeUnit.MINUTES) }
                    .onFailure { log.warn("Play-the-story draft storyId={} narration failed for {}: {}", storyId, id, it.message) }
                    .getOrNull()?.let(::stripCodeFence).orEmpty()
                seg.put("text", text.ifBlank { seg.path("outline").asText("") })
                seg.remove("outline")
            }
        } finally {
            pool.shutdownNow()
        }
    }

    /** All child-facing text through story moderation and the child-safety blocklist. */
    private fun checkSafety(plan: ObjectNode, lang: String, age: Int, storyId: Long) {
        val text = buildList {
            add(plan.path("summary").asText(""))
            plan.path("characters").forEach { add(it.path("name").asText("")); add(it.path("about").asText("")); add(it.path("transformText").asText("")) }
            plan.path("moments").forEach { add(it.path("title").asText("")) }
            plan.path("endings").forEach { add(it.path("title").asText("")) }
            plan.path("segments").forEach { s ->
                add(s.path("text").asText("")); add(s.path("thought").asText(""))
                s.path("choices").forEach { add(it.path("label").asText("")) }
            }
        }.filter { it.isNotBlank() }.joinToString("\n")
        if (!safety.isGeneratedContentChildSafe(text)) {
            log.warn("Play-the-story draft storyId={} blocked by child-safety blocklist", storyId)
            throw ContentModerationException("The draft didn't pass the child-safety check. Please try again or change the idea.")
        }
        moderation.moderateBeforeSave(text, ModerationContext(promptId = "play_the_story_draft_$storyId", language = lang, age = age))
    }

    private fun maxTokens(): Int = appProperties.interactiveEpisode.llmMaxOutputTokens.coerceIn(4_000, 32_768)

    private fun stripCodeFence(raw: String): String =
        raw.trim().removePrefix("```json").removePrefix("```JSON").removePrefix("```").removeSuffix("```").trim()

    companion object {
        const val PLAY_THE_STORY_FORMAT = "play_the_story"
        private const val SCENE_MAX_TOKENS = 2_500
        private val LANGUAGE_NAMES = mapOf(
            "ta" to "Tamil", "en" to "English", "hi" to "Hindi", "te" to "Telugu", "kn" to "Kannada", "ml" to "Malayalam",
        )
    }
}
