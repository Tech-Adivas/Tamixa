package com.tamixa.application.daily

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.ObjectNode
import com.tamixa.domain.daily.AgeBand
import com.tamixa.domain.daily.DailyCategory

/**
 * Collects validation problems for one generated payload. Every child-facing text is a bilingual pair
 * {"ta": "...", "en": "..."}; the Tamil side must really be Tamil script and the English side English.
 */
class PayloadCheck(val root: ObjectNode) {
    val problems = mutableListOf<String>()

    fun node(path: String): JsonNode? = walk(root, path)

    companion object {
        /** Walks "a.b.0.c" through objects and arrays (numeric parts index arrays). */
        fun walk(start: JsonNode?, path: String): JsonNode? {
            var n: JsonNode? = start
            for (part in path.split('.')) {
                n = if (n != null && n.isArray) part.toIntOrNull()?.let { n!!.get(it) } else n?.get(part)
            }
            return n?.takeUnless { it.isNull || it.isMissingNode }
        }
    }

    fun text(path: String, maxLen: Int, required: Boolean = true): String? {
        val v = node(path)?.takeIf { it.isTextual }?.asText()?.trim()
        if (v.isNullOrEmpty()) {
            if (required) problems += "missing $path"
            return null
        }
        if (v.length > maxLen) problems += "$path is too long (${v.length} > $maxLen)"
        return v
    }

    /** A bilingual pair; returns (ta, en) or null. */
    fun pair(path: String, maxLen: Int, required: Boolean = true): Pair<String, String>? {
        val n = node(path)
        if (n == null || !n.isObject) {
            if (required) problems += "missing $path"
            return null
        }
        val ta = n.get("ta")?.asText()?.trim().orEmpty()
        val en = n.get("en")?.asText()?.trim().orEmpty()
        if (ta.isEmpty() || en.isEmpty()) {
            problems += "$path needs both ta and en"
            return null
        }
        if (ta.length > maxLen || en.length > maxLen) problems += "$path is too long"
        tamil("$path.ta", ta)
        english("$path.en", en)
        return ta to en
    }

    /** Numbers, symbols and emoji (no letters) are the same in both languages and pass both script checks. */
    private fun hasLetters(value: String) = value.any { it.isLetter() }

    fun tamil(label: String, value: String, minRatio: Double = 0.5) {
        if (hasLetters(value) && DailyContentText.tamilRatio(value) < minRatio) problems += "$label is not in Tamil script"
    }

    fun english(label: String, value: String) {
        if (hasLetters(value) && DailyContentText.latinRatio(value) < 0.85) problems += "$label is not in English"
        DailyContentText.blockedWordIn(value)?.let { problems += "$label uses a word not allowed for children (\"$it\")" }
    }

    /** Multiple-choice block: question pair, 3–4 distinct option pairs, a valid correctIndex. Returns the options. */
    fun choice(path: String, maxLen: Int = 220): List<Pair<String, String>> {
        pair("$path.question", maxLen)
        val options = node("$path.options")
        if (options == null || !options.isArray || options.size() !in 3..4) {
            problems += "$path.options must have 3 or 4 choices"
            return emptyList()
        }
        val pairs = (0 until options.size()).mapNotNull { pair("$path.options.$it", 120) }
        val idx = node("$path.correctIndex")
        if (idx == null || !idx.isInt || idx.asInt() !in 0 until options.size()) problems += "$path.correctIndex is not a valid option"
        val distinctEn = pairs.map { DailyContentText.normalize(it.second) }.toSet()
        val distinctTa = pairs.map { DailyContentText.normalize(it.first) }.toSet()
        if (distinctEn.size != pairs.size || distinctTa.size != pairs.size) problems += "$path.options repeat each other"
        return pairs
    }

    fun stringList(path: String, min: Int, max: Int, maxLen: Int): List<String> {
        val n = node(path)
        if (n == null || !n.isArray || n.size() !in min..max) {
            problems += "$path must list $min–$max items"
            return emptyList()
        }
        return n.mapNotNull { it.asText()?.trim()?.takeIf { s -> s.isNotEmpty() && s.length <= maxLen } }
    }
}

/** Everything category-specific about generating and checking one daily item. */
abstract class DailyCategorySpec(val category: DailyCategory) {
    /** Rotated by date so consecutive days cover different themes. */
    abstract val topics: List<String>

    /** JSON fields this category adds to the common ones (described for the model). */
    abstract val schema: String

    /** Category rules for the model. */
    abstract val rules: String

    open val maxTokens: Int = 2200
    open val maxAttempts: Int = 3

    /** Word of the Day compares the word exactly; other categories also catch slightly reworded repeats. */
    open val exactDuplicateOnly: Boolean = false

    abstract fun validate(c: PayloadCheck)

    /** The texts that identify this item for duplicate detection: (English key, Tamil key). */
    abstract fun keys(p: ObjectNode): Pair<String?, String?>

    protected fun ObjectNode.pairText(path: String, lang: String): String? = PayloadCheck.walk(this, path)?.get(lang)?.asText()
}

object DailyCategorySpecs {
    private val specs: Map<DailyCategory, DailyCategorySpec> = listOf(
        Riddle, TongueTwister, WordOfTheDay, Affirmation, BrainTeaser, Proverb, ThirukkuralSpec,
    ).associateBy { it.category }

    fun of(category: DailyCategory): DailyCategorySpec = specs.getValue(category)

    /** Fields every category returns (title, topic, difficulty, ages and an explanation per age band). */
    val COMMON_SCHEMA = """
        "title": {"ta": "...", "en": "..."},
        "topic": "one of the suggested topics (English, lower case)",
        "difficulty": "EASY" | "MEDIUM" | "HARD",
        "ageMin": number (1-15), "ageMax": number (1-15),
        "ageNotes": {
          "1-3": {"ta": "...", "en": "..."},    // one very short sentence a parent can say to a toddler
          "4-7": {"ta": "...", "en": "..."},    // simple and playful
          "8-11": {"ta": "...", "en": "..."},   // a little more detail
          "12-15": {"ta": "...", "en": "..."}   // deeper thinking
        }
    """.trimIndent()

    fun validateCommon(c: PayloadCheck) {
        c.pair("title", 90)
        c.text("topic", 60)
        val difficulty = c.text("difficulty", 10)
        if (difficulty != null && difficulty !in setOf("EASY", "MEDIUM", "HARD")) c.problems += "difficulty must be EASY, MEDIUM or HARD"
        val min = c.node("ageMin")?.asInt(-1) ?: -1
        val max = c.node("ageMax")?.asInt(-1) ?: -1
        if (min !in 1..15 || max !in 1..15 || min > max) c.problems += "ageMin/ageMax must be within 1-15"
        AgeBand.entries.forEach { c.pair("ageNotes.${it.code}", 400) }
    }

    // ------------------------------------------------------------------------------------------------ categories

    object Riddle : DailyCategorySpec(DailyCategory.RIDDLE) {
        override val topics = listOf("animals", "birds", "fruits", "vegetables", "nature", "objects", "everyday life", "colours", "numbers", "science", "logical thinking")
        override val schema = """
            "question": {"ta": "...", "en": "..."},       // the riddle; must NOT contain the answer word
            "hint": {"ta": "...", "en": "..."},
            "answer": {"ta": "...", "en": "..."},         // one to three words
            "acceptedAnswers": {"ta": ["..."], "en": ["..."]},  // the answer and common equivalent spellings / synonyms
            "explanation": {"ta": "...", "en": "..."}     // why that is the answer
        """.trimIndent()
        override val rules = "Exactly one sensible answer. The Tamil riddle should read like a real Tamil விடுகதை, not a word-for-word translation, but must have the same answer."

        override fun validate(c: PayloadCheck) {
            val q = c.pair("question", 320)
            c.pair("hint", 200)
            val a = c.pair("answer", 60)
            c.pair("explanation", 400)
            val accEn = c.stringList("acceptedAnswers.en", 1, 6, 60)
            c.stringList("acceptedAnswers.ta", 1, 6, 60)
            if (q != null && a != null) {
                val qn = " ${DailyContentText.normalize(q.second)} "
                if (qn.contains(" ${DailyContentText.normalize(a.second)} ")) c.problems += "the riddle gives away its answer"
                if (accEn.none { DailyContentText.normalize(it) == DailyContentText.normalize(a.second) }) {
                    c.problems += "acceptedAnswers.en must include the answer"
                }
            }
        }

        override fun keys(p: ObjectNode) = p.pairText("question", "en") to p.pairText("question", "ta")
    }

    object TongueTwister : DailyCategorySpec(DailyCategory.TONGUE_TWISTER) {
        override val topics = listOf("animals", "fruits", "nature", "names", "repeated consonants", "similar-sounding words", "rhythm")
        override val schema = """
            "twister": {"ta": "a Tamil tongue twister (its own, not a translation)", "en": "an English tongue twister (its own)"},
            "pronunciation": {"ta": "how to say the tricky Tamil sounds", "en": "how to say the tricky English sounds"},
            "practice": {"ta": "...", "en": "..."},       // say it slowly, then normally, then fast
            "narrationText": {"ta": "...", "en": "..."}   // the twister written for reading aloud
        """.trimIndent()
        override val rules = "The Tamil and English twisters are two separate twisters, each playing with sounds of its own language (for Tamil e.g. ள/ழ/ல or ற/ர). Fun to say, short (one or two lines)."

        override fun validate(c: PayloadCheck) {
            c.pair("twister", 220)
            c.pair("pronunciation", 300)
            c.pair("practice", 300)
            c.pair("narrationText", 260)
        }

        override fun keys(p: ObjectNode) = p.pairText("twister", "en") to p.pairText("twister", "ta")
    }

    object WordOfTheDay : DailyCategorySpec(DailyCategory.WORD_OF_THE_DAY) {
        override val topics = listOf("feelings", "nature", "school", "home", "kindness", "science", "food", "travel", "sounds", "time", "colours", "body")
        override val exactDuplicateOnly = true
        override val schema = """
            "word": {"en": "the English word", "ta": "its Tamil equivalent"},
            "pronunciation": {"en": "e.g. KYOOR-ee-us", "ta": "Tamil word in English letters, e.g. aarvamulla"},
            "partOfSpeech": {"ta": "...", "en": "noun | verb | adjective | adverb"},
            "meaning": {"ta": "...", "en": "..."},
            "example": {"ta": "an example sentence", "en": "an example sentence"},
            "emoji": "one emoji that pictures the word",
            "quiz": {"question": {"ta": "...", "en": "What does ... mean?"}, "options": [{"ta": "...", "en": "..."}, ... 3 or 4], "correctIndex": 0-3},
            "fillBlank": {"sentence": {"ta": "a sentence with ___ where the word goes", "en": "a sentence with ___ where the word goes"}, "answer": {"ta": "...", "en": "..."}}
        """.trimIndent()
        override val rules = "A useful, positive everyday word a child can actually use. The Tamil equivalent is the natural Tamil word, not a transliteration. The quiz has exactly one correct meaning."

        override fun validate(c: PayloadCheck) {
            val word = c.node("word")
            val en = word?.get("en")?.asText()?.trim().orEmpty()
            val ta = word?.get("ta")?.asText()?.trim().orEmpty()
            if (en.isEmpty() || ta.isEmpty()) c.problems += "word needs en and ta" else {
                if (en.split(' ').size > 2 || en.length > 24) c.problems += "word.en must be a single word"
                c.english("word.en", en)
                c.tamil("word.ta", ta)
            }
            val pron = c.node("pronunciation")
            if (pron?.get("en")?.asText().isNullOrBlank() || pron?.get("ta")?.asText().isNullOrBlank()) c.problems += "missing pronunciation"
            c.pair("partOfSpeech", 30)
            c.pair("meaning", 300)
            c.pair("example", 260)
            c.text("emoji", 16)
            c.choice("quiz")
            val sentence = c.pair("fillBlank.sentence", 260)
            c.pair("fillBlank.answer", 40)
            if (sentence != null && (!sentence.first.contains("___") || !sentence.second.contains("___"))) c.problems += "fillBlank.sentence needs ___"
        }

        override fun keys(p: ObjectNode) = p.pairText("word", "en") to p.pairText("word", "ta")
    }

    object Affirmation : DailyCategorySpec(DailyCategory.AFFIRMATION) {
        override val topics = listOf("self-confidence", "kindness", "courage", "friendship", "gratitude", "learning", "patience", "creativity", "helping others", "emotional awareness")
        override val schema = """
            "affirmation": {"ta": "first person, e.g. நான் ...", "en": "first person, e.g. I can ..."},
            "explanation": {"ta": "...", "en": "..."},
            "theme": "one of the topics",
            "timeOfDay": "MORNING" | "BEDTIME" | "ANYTIME",
            "narrationText": {"ta": "...", "en": "..."}
        """.trimIndent()
        override val rules = "Positive and realistic: praise effort, not perfection. No promises (\"I will always win\"), no pressure or fear, never compare the child with others. The Tamil should be gender-neutral where possible (e.g. using நான் ... முடியும்)."

        override fun validate(c: PayloadCheck) {
            c.pair("affirmation", 200)
            c.pair("explanation", 300)
            c.text("theme", 40)
            val time = c.text("timeOfDay", 10)
            if (time != null && time !in setOf("MORNING", "BEDTIME", "ANYTIME")) c.problems += "timeOfDay must be MORNING, BEDTIME or ANYTIME"
            c.pair("narrationText", 260)
        }

        override fun keys(p: ObjectNode) = p.pairText("affirmation", "en") to p.pairText("affirmation", "ta")
    }

    object BrainTeaser : DailyCategorySpec(DailyCategory.BRAIN_TEASER) {
        override val topics = listOf("logical reasoning", "number puzzles", "simple mathematics", "pattern recognition", "odd one out", "counting", "sequencing", "spatial reasoning", "deduction")
        override val schema = """
            "question": {"ta": "...", "en": "..."},
            "options": [{"ta": "...", "en": "..."}, ... 3 or 4],
            "correctIndex": 0-3,
            "hint": {"ta": "...", "en": "..."},
            "steps": [{"ta": "...", "en": "..."}, ...],   // 2-5 steps explaining the solution
            "puzzleType": "one of the topics",
            "emoji": "one emoji"
        """.trimIndent()
        override val rules = "Exactly one option is correct and the others are clearly wrong; no trick wording, no ambiguity. Check the arithmetic and the logic step by step before answering. Purely text-based (no picture needed)."

        override fun validate(c: PayloadCheck) {
            c.pair("question", 400)
            c.pair("hint", 240)
            val opts = c.node("options")
            if (opts == null || !opts.isArray || opts.size() !in 3..4) c.problems += "options must have 3 or 4 choices" else {
                val pairs = (0 until opts.size()).mapNotNull { c.pair("options.$it", 120) }
                if (pairs.map { DailyContentText.normalize(it.second) }.toSet().size != pairs.size) c.problems += "options repeat each other"
                val idx = c.node("correctIndex")
                if (idx == null || !idx.isInt || idx.asInt() !in 0 until opts.size()) c.problems += "correctIndex is not a valid option"
            }
            val steps = c.node("steps")
            if (steps == null || !steps.isArray || steps.size() !in 2..5) c.problems += "steps must have 2-5 entries"
            else (0 until steps.size()).forEach { c.pair("steps.$it", 300) }
            c.text("puzzleType", 40)
        }

        override fun keys(p: ObjectNode) = p.pairText("question", "en") to p.pairText("question", "ta")
    }

    /** The proverb comes from the sourced list (shown separately); the model only explains it. */
    object Proverb : DailyCategorySpec(DailyCategory.PROVERB) {
        override val topics = listOf("proverb")
        override val schema = """
            "transliteration": "the given proverb in English letters",
            "englishEquivalent": "a real, existing English proverb with the same idea, or null if there is none",
            "literal": {"ta": "...", "en": "word-for-word meaning"},
            "meaning": {"ta": "...", "en": "..."},
            "moral": {"ta": "...", "en": "..."},
            "example": {"ta": "a short real-life example for a child", "en": "..."},
            "culturalContext": {"ta": "...", "en": "..."},
            "quiz": {"question": {"ta": "a simple situation question", "en": "..."}, "options": [{"ta": "...", "en": "..."}, ... 3 or 4], "correctIndex": 0-3}
        """.trimIndent()
        override val rules = "Explain ONLY the given proverb, faithfully to how Tamil speakers use it. Do not rewrite it or add another proverb. If there is no true English equivalent, use null rather than making one up."

        override fun validate(c: PayloadCheck) {
            c.text("transliteration", 300)
            c.node("englishEquivalent")?.takeIf { it.isTextual }?.asText()?.let { if (it.isNotBlank()) c.english("englishEquivalent", it) }
            c.pair("literal", 300)
            c.pair("meaning", 400)
            c.pair("moral", 260)
            c.pair("example", 400)
            c.pair("culturalContext", 400, required = false)
            c.choice("quiz")
            if (c.root.has("proverb")) c.problems += "the explanation must not contain the proverb text"
        }

        override fun keys(p: ObjectNode) = null to null
    }

    /** The couplet is never generated: the model only explains the verified kural it is given. */
    object ThirukkuralSpec : DailyCategorySpec(DailyCategory.THIRUKKURAL) {
        override val topics = listOf("thirukkural")
        override val schema = """
            "translationEn": "a faithful English translation of the couplet itself, two short lines separated by a newline",
            "transliteration": "the couplet in English letters (romanised Tamil), two lines separated by a newline",
            "meaning": {"ta": "simple Tamil meaning (பொருள்)", "en": "English meaning"},
            "explanation": {"ta": "detailed explanation in simple Tamil", "en": "explanation in simple English"},
            "moral": {"ta": "...", "en": "..."},
            "example": {"ta": "a real-life example for children", "en": "..."},
            "activity": {"ta": "a small thing to do today", "en": "..."}
        """.trimIndent()
        override val rules = "Explain ONLY the given couplet, faithfully to its traditional meaning (as in the classical commentaries), in warm, natural Tamil a parent would use — not translated English. Do NOT rewrite, quote differently or invent any couplet, and do not repeat the Tamil couplet text in your answer — it is shown separately from the verified source. translationEn translates exactly this couplet line by line, close to the original words (not a loose paraphrase, no added ideas). Families have different beliefs: explain religious ideas respectfully as what Valluvar teaches, and make the activity a practical, everyday thing any child can do (never an instruction to pray or worship)."

        override fun validate(c: PayloadCheck) {
            c.text("translationEn", 320)?.let { c.english("translationEn", it) }
            c.text("transliteration", 320)?.let { if (DailyContentText.latinRatio(it) < 0.85) c.problems += "transliteration must be in English letters" }
            c.pair("meaning", 500)
            c.pair("explanation", 900)
            c.pair("moral", 300)
            c.pair("example", 500)
            c.pair("activity", 300)
            listOf("couplet", "line1", "line2", "kural").forEach { if (c.root.has(it)) c.problems += "the explanation must not contain the couplet ($it)" }
        }

        override fun keys(p: ObjectNode) = null to null
    }
}
