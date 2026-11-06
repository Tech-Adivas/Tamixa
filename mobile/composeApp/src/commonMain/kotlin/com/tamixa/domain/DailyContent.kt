package com.tamixa.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

/** Fun & Learn → Today (GET /api/v1/daily-content): the day's items, one per enabled category. */
@Serializable
data class DailyPackage(
    val date: String,
    val timezone: String = "Asia/Kolkata",
    val total: Int = 0,
    val completed: Int = 0,
    val streakDays: Int = 0,
    val items: List<DailyItem> = emptyList(),
    val missing: List<String> = emptyList(),
)

/** The verified original couplet (never AI-generated). */
@Serializable
data class DailyKural(
    val number: Int,
    val chapterNumber: Int,
    val chapterNameTa: String,
    val chapterNameEn: String,
    val sectionNameTa: String,
    val sectionNameEn: String,
    val iyalNameTa: String = "",
    val iyalNameEn: String = "",
    val line1: String,
    val line2: String,
    val textSource: String = "",
)

/** A sourced traditional Tamil proverb (never AI-generated). */
@Serializable
data class DailyProverb(val id: Long, val text: String, val note: String? = null, val source: String = "")

@Serializable
data class DailySource(val name: String? = null, val url: String? = null)

@Serializable
data class DailyItemProgress(val completed: Boolean = false, val correct: Boolean? = null, val attempts: Int = 0, val hintsUsed: Int = 0)

@Serializable
data class DailyItem(
    val id: Long,
    val category: String,
    val contentDate: String,
    val fromEarlierDay: Boolean = false,
    val topic: String? = null,
    val difficulty: String? = null,
    val ageMin: Int = 1,
    val ageMax: Int = 15,
    /** Category fields; child-facing texts are {"ta": …, "en": …}. */
    val payload: JsonObject = JsonObject(emptyMap()),
    val kural: DailyKural? = null,
    val proverb: DailyProverb? = null,
    val source: DailySource? = null,
    val humanReviewed: Boolean = false,
    val progress: DailyItemProgress? = null,
    val favorite: Boolean = false,
) {
    val completed: Boolean get() = progress?.completed == true

    /** A bilingual text at [path] ("meaning", "quiz.question", "ageNotes.4-7") in [lang], falling back to the other language. */
    fun text(path: String, lang: String): String? {
        val pair = DailyJson.at(payload, path) as? JsonObject ?: return null
        return pair.str(lang) ?: pair.str(if (lang == "ta") "en" else "ta")
    }

    fun plain(path: String): String? = (DailyJson.at(payload, path) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

    /** Multiple-choice block at [path] (question, options, correctIndex), or null. An empty [path] reads the payload root. */
    fun choice(path: String, lang: String): DailyChoice? {
        val block = (if (path.isEmpty()) payload else DailyJson.at(payload, path)) as? JsonObject ?: return null
        val options = (block["options"] as? JsonArray)?.mapNotNull { (it as? JsonObject)?.let { o -> o.str(lang) ?: o.str("en") } } ?: return null
        val correct = (block["correctIndex"] as? JsonPrimitive)?.intOrNull ?: return null
        val question = text(if (path.isEmpty()) "question" else "$path.question", lang) ?: return null
        if (options.size < 2 || correct !in options.indices) return null
        return DailyChoice(question, options, correct)
    }

    /** Every accepted riddle answer in both languages: the answer pair plus "acceptedAnswers" ta/en lists. */
    fun acceptedAnswers(): List<String> {
        val lists = listOf("ta", "en").flatMap { lang ->
            (DailyJson.at(payload, "acceptedAnswers.$lang") as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()
        }
        val answer = listOf("ta", "en").mapNotNull { text("answer", it) }
        return (answer + lists).filter { it.isNotBlank() }.distinct()
    }

    /** Bilingual texts of the array at [path] (e.g. brain-teaser "steps"), in [lang] with fallback. */
    fun texts(path: String, lang: String): List<String> =
        (DailyJson.at(payload, path) as? JsonArray)?.mapNotNull { (it as? JsonObject)?.let { o -> o.str(lang) ?: o.str(if (lang == "ta") "en" else "ta") } }.orEmpty()

    private fun JsonObject.str(key: String) = (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
}

data class DailyChoice(val question: String, val options: List<String>, val correctIndex: Int)

/** Lenient matching of a child's typed answer (case, punctuation, spaces and English articles are ignored). */
object DailyAnswer {
    private val articles = setOf("a", "an", "the")

    fun normalize(value: String): String =
        value.lowercase()
            .map { if (it.isLetterOrDigit() || it.isWhitespace() || it.category == CharCategory.NON_SPACING_MARK || it.category == CharCategory.COMBINING_SPACING_MARK) it else ' ' }
            .joinToString("")
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() && it !in articles }
            .joinToString(" ")

    /** True when [input] equals an accepted answer, or contains one as whole words ("it is the sun" → "sun"). */
    fun matches(input: String, accepted: List<String>): Boolean {
        val given = normalize(input)
        if (given.isEmpty()) return false
        return accepted.map { normalize(it) }.filter { it.isNotEmpty() }.any { a -> given == a || " $given ".contains(" $a ") }
    }
}

object DailyJson {
    fun at(root: JsonElement, path: String): JsonElement? {
        var n: JsonElement? = root
        for (part in path.split('.')) {
            n = when (val cur = n) {
                is JsonObject -> cur[part]
                is JsonArray -> part.toIntOrNull()?.let { cur.getOrNull(it) }
                else -> null
            }
        }
        return n
    }
}

/** Daily Discovery categories (codes from the server), in display order. */
object DailyCategories {
    const val RIDDLE = "RIDDLE"
    const val TONGUE_TWISTER = "TONGUE_TWISTER"
    const val WORD_OF_THE_DAY = "WORD_OF_THE_DAY"
    const val AFFIRMATION = "AFFIRMATION"
    const val BRAIN_TEASER = "BRAIN_TEASER"
    const val PROVERB = "PROVERB"
    const val THIRUKKURAL = "THIRUKKURAL"
}

/** Age bands of the age-adapted explanations ("ageNotes" keys). */
enum class DailyAgeBand(val key: String) {
    TODDLER("1-3"), EARLY("4-7"), MIDDLE("8-11"), TEEN("12-15");

    companion object {
        /** Closest band to the story age band the family picked (stories target 5–10). */
        fun fromStoryBand(band: AgeBand?): DailyAgeBand = when (band) {
            AgeBand.AGES_5_6 -> EARLY
            AgeBand.AGES_7_8 -> EARLY
            AgeBand.AGES_9_10 -> MIDDLE
            null -> EARLY
        }
    }
}

@Serializable
data class DailyProgressRequest(
    val completed: Boolean = false,
    val correct: Boolean? = null,
    val attempts: Int? = null,
    val hintsUsed: Int? = null,
    val language: String? = null,
    val ageBand: String? = null,
)

@Serializable
data class DailyFavoriteRequest(val favorite: Boolean)

@Serializable
data class DailyAudio(val audioUrl: String, val durationSeconds: Int = 0, val cached: Boolean = false)
