package com.tamixa.application.daily

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import com.tamixa.application.story.ContentModerationException
import com.tamixa.application.story.ModerationContext
import com.tamixa.application.story.StoryModerationService
import com.tamixa.domain.daily.DailyCategory
import com.tamixa.domain.daily.Thirukkural
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.time.LocalDate

sealed interface GenerationOutcome {
    data class Accepted(val payload: ObjectNode, val fingerprint: String, val notes: String) : GenerationOutcome
    data class Rejected(val reason: String) : GenerationOutcome
}

/**
 * One generation attempt for one category: prompt → model → JSON → checks. Every check is real; anything that fails is
 * rejected with the reason (stored in the run history) and never published.
 *
 * Checks: structure and both languages (Tamil script / English) per category, a children's word block-list, the
 * existing content moderation, duplicates against all earlier items of the category (exact, normalised and
 * near-identical) and an independent re-solve for riddles and brain teasers (rejects ambiguous or wrong answers).
 */
@Component
class DailyContentGenerator(
    private val models: DailyModelProvider,
    private val objectMapper: ObjectMapper,
    private val moderation: StoryModerationService,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /** The configured Daily Discovery model (app.daily-content.provider / model). */
    fun activeModel(): DailyContentModel = models.active()

    fun model(name: String): DailyContentModel = models.byName(name)

    fun generate(
        category: DailyCategory,
        date: LocalDate,
        history: List<String>,
        kural: Thirukkural? = null,
        model: DailyContentModel = models.active(),
        proverb: com.tamixa.domain.daily.TamilProverb? = null,
    ): GenerationOutcome {
        val spec = DailyCategorySpecs.of(category)
        val raw = try {
            model.complete(SYSTEM_PROMPT, userPrompt(spec, date, history, kural, proverb), spec.maxTokens, json = true)
        } catch (e: Exception) {
            return GenerationOutcome.Rejected("model call failed: ${e.message?.take(200)}")
        }
        val payload = parse(raw) ?: return GenerationOutcome.Rejected("the model did not return a JSON object")
        return check(spec, payload, history, kural, model = model, proverb = proverb)
    }

    /** All checks on a payload (also used when an admin edits an item, with [checkDuplicates] off). */
    fun check(
        spec: DailyCategorySpec,
        payload: ObjectNode,
        history: List<String>,
        kural: Thirukkural? = null,
        checkDuplicates: Boolean = true,
        solve: Boolean = true,
        model: DailyContentModel? = null,
        proverb: com.tamixa.domain.daily.TamilProverb? = null,
    ): GenerationOutcome {
        val c = PayloadCheck(payload)
        DailyCategorySpecs.validateCommon(c)
        spec.validate(c)
        if (c.problems.isNotEmpty()) return GenerationOutcome.Rejected(c.problems.distinct().joinToString("; "))

        try {
            moderation.moderateBeforeSave(allText(payload), ModerationContext("daily-${spec.category.code}", "en", age = 7))
        } catch (e: ContentModerationException) {
            return GenerationOutcome.Rejected("content moderation: ${e.message?.take(200)}")
        }

        val (enKey, taKey) = when {
            kural != null -> "thirukkural ${kural.number}" to null
            proverb != null -> "proverb ${proverb.id}" to proverb.text
            else -> spec.keys(payload)
        }
        val fingerprint = DailyContentText.fingerprint(enKey, taKey)
        // Kurals and proverbs come from fixed lists; their rotation (not text similarity) prevents repeats.
        if (checkDuplicates && kural == null && proverb == null) {
            DailyContentText.findDuplicate(fingerprint, history, exactOnly = spec.exactDuplicateOnly)?.let {
                return GenerationOutcome.Rejected("repeats earlier content (${DailyContentText.fingerprintParts(it).first.take(80)})")
            }
        }

        val notes = mutableListOf("structure, languages, moderation and duplicate checks passed")
        if (solve) {
            val solver = model ?: models.active()
            when (spec.category) {
                DailyCategory.RIDDLE -> solveRiddle(payload, solver)?.let { return GenerationOutcome.Rejected(it) } ?: notes.add("independent solver agreed")
                DailyCategory.BRAIN_TEASER -> solveTeaser(payload, solver)?.let { return GenerationOutcome.Rejected(it) } ?: notes.add("independent solver agreed")
                DailyCategory.PROVERB -> notes.add("proverb text from the sourced list; explanation AI-written")
                else -> Unit
            }
        }
        return GenerationOutcome.Accepted(payload, fingerprint, notes.joinToString("; "))
    }

    private fun userPrompt(
        spec: DailyCategorySpec, date: LocalDate, history: List<String>, kural: Thirukkural?, proverb: com.tamixa.domain.daily.TamilProverb?,
    ): String {
        val day = date.toEpochDay()
        val topic = spec.topics[Math.floorMod(day * 7 + spec.category.ordinal * 3, spec.topics.size.toLong()).toInt()]
        val difficulty = DIFFICULTY_ROTATION[Math.floorMod(day, DIFFICULTY_ROTATION.size.toLong()).toInt()]
        val avoid = history.take(AVOID_IN_PROMPT).map { DailyContentText.fingerprintParts(it).first }.filter { it.isNotBlank() }
        return buildString {
            appendLine("Category: ${spec.category.code}")
            if (kural != null) {
                appendLine("Explain this Thirukkural (verified text, shown to the child separately):")
                appendLine("Kural ${kural.number} — chapter ${kural.chapterNumber} \"${kural.chapterNameTa}\" (${kural.chapterNameEn}), ${kural.iyalNameTa} / ${kural.sectionNameTa} (${kural.sectionNameEn})")
                appendLine(kural.line1)
                appendLine(kural.line2)
            } else if (proverb != null) {
                appendLine("Explain this traditional Tamil proverb (from a sourced list, shown to the child separately):")
                appendLine(proverb.text)
                proverb.note?.let { appendLine("Glossary: $it") }
            } else {
                appendLine("Today's topic: $topic")
                appendLine("Difficulty: $difficulty")
            }
            appendLine("Main audience: children aged 4-11; ageNotes adapt the same item for every age band (the item itself stays the same).")
            appendLine("Rules: ${spec.rules}")
            appendLine("Return exactly this JSON object:")
            appendLine("{")
            appendLine(DailyCategorySpecs.COMMON_SCHEMA + ",")
            appendLine(spec.schema)
            appendLine("}")
            if (avoid.isNotEmpty()) {
                appendLine("Already used before — do NOT repeat or closely resemble any of these:")
                avoid.forEach { appendLine("- $it") }
            }
        }
    }

    private fun parse(raw: String): ObjectNode? {
        val text = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return try {
            objectMapper.readTree(text.substring(start, end + 1)) as? ObjectNode
        } catch (e: Exception) {
            log.info("Daily content JSON parse failed: {}", e.message?.take(120))
            null
        }
    }

    /** Ask the model to solve the riddle without seeing the answer; it must arrive at one of the accepted answers. */
    private fun solveRiddle(p: ObjectNode, model: DailyContentModel): String? {
        val question = p.path("question").path("en").asText()
        val accepted = p.path("acceptedAnswers").path("en").map { it.asText() } + p.path("answer").path("en").asText()
        val guess = try {
            model.complete(
                "You solve children's riddles. Reply with only the answer in one to three English words.",
                question, 300, json = false,
            ).trim().trim('.', '"')
        } catch (e: Exception) {
            return "solver unavailable: ${e.message?.take(120)}"
        }
        return if (DailyContentText.answerMatches(guess, accepted)) null
        else "an independent solver answered \"${guess.take(40)}\" — the riddle may be ambiguous or its answer wrong"
    }

    /** Ask the model to solve the teaser from the options alone; it must pick the stored correct option. */
    private fun solveTeaser(p: ObjectNode, model: DailyContentModel): String? {
        val options = p.path("options").mapIndexed { i, o -> "${i + 1}. ${o.path("en").asText()}" }
        val correct = p.path("correctIndex").asInt(-1)
        val reply = try {
            model.complete(
                "Solve the puzzle carefully, checking every step. Reply with only the number of the correct option.",
                p.path("question").path("en").asText() + "\n" + options.joinToString("\n"), 400, json = false,
            ).trim()
        } catch (e: Exception) {
            return "solver unavailable: ${e.message?.take(120)}"
        }
        val picked = Regex("\\d").find(reply)?.value?.toIntOrNull()?.minus(1)
        return if (picked == correct) null else "an independent solver chose option ${picked?.plus(1) ?: "?"}, not ${correct + 1} — the teaser may be ambiguous"
    }

    private fun allText(node: JsonNode): String = buildString {
        fun walk(n: JsonNode) {
            when {
                n.isTextual -> append(n.asText()).append('\n')
                n.isContainerNode -> n.forEach(::walk)
            }
        }
        walk(node)
    }

    companion object {
        const val AVOID_IN_PROMPT = 40
        private val DIFFICULTY_ROTATION = listOf("EASY", "MEDIUM", "EASY", "MEDIUM", "HARD", "EASY", "MEDIUM")

        val SYSTEM_PROMPT = """
            You write the daily learning content of Tamixa, a children's app (ages 1-15) used by Tamil families in India.
            Output ONLY one JSON object: no markdown, no code fences, no comments.
            Every child-facing text is a pair {"ta": "...", "en": "..."}:
            - "ta": natural, correct Tamil in Tamil script (simple written Tamil a parent can read aloud), not a word-for-word translation.
            - "en": simple, correct English.
            Everything must be safe and kind for children: no violence, danger, fear, adult themes, insults, stereotypes,
            religious or political opinions, brands, or real living people. Be accurate; never invent facts.
        """.trimIndent()
    }
}
