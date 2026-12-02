package com.tamixa.application.library

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ArrayNode
import com.fasterxml.jackson.databind.node.ObjectNode
import com.tamixa.application.port.StoryLibraryRepositoryPort
import com.tamixa.application.port.narration.NarrationLLMPort
import com.tamixa.application.story.ContentModerationException
import com.tamixa.application.story.ModerationContext
import com.tamixa.application.story.StoryModerationService
import com.tamixa.application.story.StorySafetyMiddleware
import com.tamixa.infrastructure.config.AppProperties
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

/**
 * AI suggestions for simple activities inside an interactive story (admin "🎮 Activities", 2026-12-01).
 *
 * Reads the story's scenes and asks the LLM for a few activities, each tied to one scene: a question with answers
 * ("choice"), counting things ("counting") or finding pairs ("memory_game"). Only these existing game types, and only
 * emoji, so nothing needs a picture or new app code. Every line goes through the child-safety blocklist and story
 * moderation. Returns `{ "activities": [...] }` for the editor to review; nothing is saved here.
 */
@Service
class StoryActivitySuggestService(
    private val repository: StoryLibraryRepositoryPort,
    private val narrationLLM: NarrationLLMPort,
    private val objectMapper: ObjectMapper,
    private val appProperties: AppProperties,
    private val moderation: StoryModerationService,
    private val safety: StorySafetyMiddleware,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * [sceneId] set: make exactly one activity for that scene from the editor's [instruction] (the "+ Add activity"
     * prompt box); the rest of the story is context only. Not set: suggest [count] activities across the story.
     */
    data class Request(val instruction: String? = null, val count: Int = 3, val age: Int? = null, val sceneId: String? = null)

    /** A scene an activity can follow. */
    data class Scene(val id: String, val text: String)

    fun suggest(storyId: Long, request: Request): String {
        val story = repository.findById(storyId) ?: throw IllegalArgumentException("Story not found")
        val graph = story.interactiveGraphJson?.takeIf { it.isNotBlank() }
            ?.let { runCatching { objectMapper.readTree(it) }.getOrNull() }
        val allScenes = graph?.let { scenesOf(it, includeWithActivity = true) }.orEmpty()
        val target = request.sceneId?.takeIf { it.isNotBlank() }?.let { id ->
            allScenes.firstOrNull { it.id == id } ?: throw IllegalArgumentException("That scene can't have an activity.")
        }
        val scenes = if (target != null) listOf(target) else graph?.let { scenesOf(it) }.orEmpty()
        if (scenes.isEmpty()) throw IllegalArgumentException("This story has no scenes to add activities to.")
        val instruction = request.instruction?.takeIf { it.isNotBlank() }?.let {
            safety.sanitizeParentCustomPrompt(it)
                ?: throw IllegalArgumentException("Please write the instruction in a few simple words (it can't be used as written).")
        }
        val count = if (target != null) 1 else request.count.coerceIn(1, MAX_ACTIVITIES).coerceAtMost(scenes.size)
        val lang = story.language.trim().lowercase().ifBlank { "ta" }
        val age = (request.age ?: story.age).coerceIn(3, 12)
        log.info("Activity suggestions storyId={} scenes={} count={} age={} scene={}", storyId, scenes.size, count, age, target?.id)

        // One scene: the whole story goes in as context so the activity fits it; many: only the scenes on offer.
        val input = scenesInput(if (target != null) allScenes else scenes)
        val prompt = prompt(LANGUAGE_NAMES[lang] ?: lang, age, count, instruction, target?.id)
        var result = request(input, prompt)
        var problems = problems(result, scenes.map { it.id }.toSet(), count)
        if (problems.isNotEmpty()) {
            log.warn("Activity suggestions storyId={} retry: {}", storyId, problems.joinToString("; "))
            result = request(
                input,
                prompt + "\n\nYour previous answer was rejected because:\n" + problems.joinToString("\n") { "- $it" } +
                    "\nReturn a complete new JSON that fixes all of these.",
            )
            problems = problems(result, scenes.map { it.id }.toSet(), count)
            if (problems.isNotEmpty()) {
                throw IllegalArgumentException("The AI suggestions were incomplete (${problems.take(3).joinToString("; ")}). Please try again.")
            }
        }
        checkSafety(result, lang, age, storyId)
        return objectMapper.writeValueAsString(result)
    }

    /**
     * Story scenes in authoring order: narrated scenes without choices that are not activity lines. Scenes that already
     * have an activity are left out unless [includeWithActivity] (making a new one for that scene replaces it).
     */
    internal fun scenesOf(graph: JsonNode, includeWithActivity: Boolean = false): List<Scene> {
        val segments = graph.path("segments").takeIf { it.isObject } ?: return emptyList()
        val activityIds = segments.fields().asSequence()
            .mapNotNull { (_, s) -> s.path("activitySegmentId").asText("").ifBlank { null } }
            .toSet()
        return segments.fields().asSequence()
            .filter { (id, s) ->
                id !in activityIds &&
                    s.path("kind").asText("").uppercase() !in ACTIVITY_KINDS &&
                    !s.has("activity") &&
                    (includeWithActivity || s.path("activitySegmentId").asText("").isBlank()) &&
                    s.path("text").asText("").isNotBlank() &&
                    s.path("choices").size() == 0 // activities play after a scene that continues by itself
            }
            .map { (id, s) -> Scene(id, s.path("text").asText("").trim()) }
            .toList()
    }

    private fun scenesInput(scenes: List<Scene>): String =
        scenes.joinToString("\n\n") { "[${it.id}] ${it.text.take(SCENE_CHARS)}" }.take(INPUT_CHARS)

    private fun prompt(langName: String, age: Int, count: Int, instruction: String?, sceneId: String? = null) = """
${if (sceneId != null) "Make exactly 1 simple activity" else "Suggest $count simple activities"} for a children's interactive story, in STRICT JSON only. No markdown, no code fences.
The input is the story's scenes, each starting with its id in [brackets]. The child is $age years old.
${if (sceneId != null) {
        "The activity plays right after scene [$sceneId] while the story is narrated. It must be about what happens in scene [$sceneId] " +
            "(the other scenes are only context) and must do what the editor asks below. Pick the type that fits the request best. " +
            "Its afterSceneId must be \"$sceneId\"."
    } else {
        "Each activity plays right after one scene, while the story is being narrated, and must be about what happens in THAT\n" +
            "scene (its people, things, numbers, places), so it feels like part of the story. Use $count DIFFERENT scenes, spread\n" +
            "through the story, and mix the activity types."
    }}
Keep it easy and quick (under a minute).
${instruction?.let { "The editor asks: \"$it\"\n" } ?: ""}
Allowed types and their "config" (use ONLY these):
- "choice": a question with 2 to 4 answers, exactly one right.
  config = { "question": "<in $langName>", "options": [ { "id": "a", "label": "<1-4 words in $langName>", "emoji": "<one emoji>", "correct": true }, ... ] }
- "counting": count things from the scene.
  config = { "emoji": "<ONE emoji of the thing to count>", "count": <2 to 10>, "question": "<in $langName: how many ...?>" }
- "memory_game": match pairs of things from the story.
  config = { "pairs": [ { "id": "p1", "emoji": "<one emoji>", "label": "<1-2 words in $langName>" }, ... 3 or 4 pairs ] }

Schema:
{ "activities": [ {
  "afterSceneId": "<a scene id from the input>",
  "type": "<choice | counting | memory_game>",
  "title": "<2-4 words in $langName>",
  "intro": "<Tamixa, the friendly guide, invites the child in one warm spoken sentence in $langName>",
  "success": "<one short praise line in $langName that also repeats the lesson>",
  "retry": "<one short gentle encouragement in $langName after a wrong try>",
  "config": { ... }
} ] }

Language rules: natural, warm, SPOKEN $langName (for Tamil: everyday spoken Tamil such as "தொட்டுக் காட்டுங்க", "சூப்பர்!",
"இன்னொரு தடவை பாருங்க"), respectful to the child ("நீங்க"), never "குட்டீஸ்", no lectures. Nothing scary or unsafe.
""".trimIndent()

    private fun request(input: String, prompt: String): ObjectNode {
        val out = narrationLLM.transformWithCustomPrompt(input, prompt, maxTokens()).formattedText.trim()
        val node = runCatching { objectMapper.readTree(jsonBlock(out)) }.getOrNull()
        if (node !is ObjectNode) {
            // Short excerpt only (no secrets in it: it is the model's reply about the story).
            log.warn("Activity suggestions: unreadable AI reply ({} chars): {}", out.length, out.take(300).replace('\n', ' '))
            throw IllegalArgumentException("The AI did not return valid suggestions. Please try again.")
        }
        return node
    }

    /** The JSON object inside the reply: models sometimes add a sentence or code fences around it. */
    internal fun jsonBlock(raw: String): String {
        val text = stripCodeFence(raw)
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start >= 0 && end > start) text.substring(start, end + 1) else text
    }

    /** Reasons the suggestions break the rules (empty = usable). Same checks as the admin's activity registry. */
    internal fun problems(result: JsonNode, sceneIds: Set<String>, count: Int): List<String> {
        val list = result.path("activities").takeIf { it.isArray } as? ArrayNode ?: return listOf("\"activities\" is missing")
        val out = mutableListOf<String>()
        if (list.size() == 0) out += "no activities"
        if (list.size() > count) out += "return at most $count activities"
        val used = mutableSetOf<String>()
        list.forEachIndexed { i, a ->
            val at = "activity ${i + 1}"
            val scene = a.path("afterSceneId").asText("")
            if (scene !in sceneIds) out += "$at: afterSceneId \"$scene\" is not one of the scene ids"
            else if (!used.add(scene)) out += "$at: scene $scene already has an activity; use a different scene"
            for (f in listOf("title", "intro", "success", "retry")) if (a.path(f).asText("").isBlank()) out += "$at: \"$f\" is empty"
            val c = a.path("config")
            when (a.path("type").asText("")) {
                "choice" -> {
                    val opts = c.path("options").toList()
                    if (c.path("question").asText("").isBlank()) out += "$at: choice needs a question"
                    if (opts.size !in 2..4) out += "$at: choice needs 2 to 4 answers"
                    if (opts.count { it.path("correct").asBoolean(false) } != 1) out += "$at: exactly one answer must be correct"
                    if (opts.any { it.path("label").asText("").isBlank() && it.path("emoji").asText("").isBlank() }) out += "$at: every answer needs text or an emoji"
                    if (opts.map { it.path("id").asText("") }.let { ids -> ids.any(String::isBlank) || ids.toSet().size != ids.size }) out += "$at: answers need different ids"
                }
                "counting" -> {
                    val n = c.path("count").asInt(0)
                    if (n !in 2..10) out += "$at: count must be 2 to 10"
                    if (c.path("emoji").asText("").isBlank()) out += "$at: counting needs an emoji"
                    if (c.path("question").asText("").isBlank()) out += "$at: counting needs a question"
                }
                "memory_game" -> {
                    val pairs = c.path("pairs").toList()
                    if (pairs.size !in 3..4) out += "$at: memory needs 3 or 4 pairs"
                    if (pairs.any { it.path("emoji").asText("").isBlank() }) out += "$at: every pair needs an emoji"
                    if (pairs.map { it.path("id").asText("") }.let { ids -> ids.any(String::isBlank) || ids.toSet().size != ids.size }) out += "$at: pairs need different ids"
                }
                else -> out += "$at: type must be choice, counting or memory_game"
            }
        }
        return out
    }

    /** All child-facing text through the child-safety blocklist and story moderation. */
    private fun checkSafety(result: JsonNode, lang: String, age: Int, storyId: Long) {
        val text = buildList {
            result.path("activities").forEach { a ->
                listOf("title", "intro", "success", "retry").forEach { add(a.path(it).asText("")) }
                val c = a.path("config")
                add(c.path("question").asText(""))
                c.path("options").forEach { add(it.path("label").asText("")) }
                c.path("pairs").forEach { add(it.path("label").asText("")) }
            }
        }.filter { it.isNotBlank() }.joinToString("\n")
        if (!safety.isGeneratedContentChildSafe(text)) {
            log.warn("Activity suggestions storyId={} blocked by child-safety blocklist", storyId)
            throw ContentModerationException("The suggestions didn't pass the child-safety check. Please try again.")
        }
        moderation.moderateBeforeSave(text, ModerationContext(promptId = "story_activities_$storyId", language = lang, age = age))
    }

    private fun maxTokens(): Int = appProperties.interactiveEpisode.llmMaxOutputTokens.coerceIn(4_000, 16_000)

    private fun stripCodeFence(raw: String): String =
        raw.trim().removePrefix("```json").removePrefix("```JSON").removePrefix("```").removeSuffix("```").trim()

    companion object {
        const val MAX_ACTIVITIES = 5
        private const val SCENE_CHARS = 700
        private const val INPUT_CHARS = 14_000
        /** Segments that are an activity's own lines, not story scenes. */
        private val ACTIVITY_KINDS = setOf("ACTIVITY", "PRAISE", "RETRY", "COMPLETION")
        private val LANGUAGE_NAMES = mapOf(
            "ta" to "Tamil", "en" to "English", "hi" to "Hindi", "te" to "Telugu", "kn" to "Kannada", "ml" to "Malayalam",
        )
    }
}
