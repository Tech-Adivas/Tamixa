package com.tamixa.application.daily

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.tamixa.application.port.DailyContentRepositoryPort
import com.tamixa.application.port.DailyProgressRepositoryPort
import com.tamixa.application.port.DuplicateDailyItemException
import com.tamixa.application.port.ThirukkuralRepositoryPort
import com.tamixa.domain.daily.DailyAudio
import com.tamixa.domain.daily.DailyCategory
import com.tamixa.domain.daily.DailyContentItem
import com.tamixa.domain.daily.DailyContentRun
import com.tamixa.domain.daily.DailyItemStatus
import com.tamixa.domain.daily.DailyProgress
import com.tamixa.domain.daily.KuralVerification
import com.tamixa.domain.daily.Thirukkural
import java.time.LocalDate

/** Valid payloads per category (real Tamil), and in-memory repositories for the Daily Discovery tests. */
object DailyFixtures {
    val mapper: ObjectMapper = jacksonObjectMapper()

    private val common = """
        "title": {"ta": "இன்றைய விடுகதை", "en": "Today's riddle"},
        "topic": "animals", "difficulty": "EASY", "ageMin": 4, "ageMax": 11,
        "ageNotes": {
          "1-3": {"ta": "அம்மாவுடன் சேர்ந்து யோசி.", "en": "Think about it with Amma."},
          "4-7": {"ta": "இது ஒரு விலங்கு.", "en": "It is an animal."},
          "8-11": {"ta": "அதன் உடல் அமைப்பை யோசித்துப் பார்.", "en": "Think about how its body looks."},
          "12-15": {"ta": "இந்த விலங்கின் சிறப்புகளை ஆராய்ந்து பார்.", "en": "Explore what makes this animal special."}
        }
    """.trimIndent()

    private val choice = """
        {"question": {"ta": "சரியான பதில் எது?", "en": "Which answer is right?"},
         "options": [{"ta": "யானை", "en": "Elephant"}, {"ta": "பூனை", "en": "Cat"}, {"ta": "மீன்", "en": "Fish"}],
         "correctIndex": 0}
    """.trimIndent()

    val json: Map<DailyCategory, String> = mapOf(
        DailyCategory.RIDDLE to """{ $common,
            "question": {"ta": "நீண்ட மூக்கு உண்டு, பெரிய காது உண்டு, நான் யார்?", "en": "I have a long nose and big ears. Who am I?"},
            "hint": {"ta": "காட்டில் வாழும் பெரிய விலங்கு.", "en": "A big animal that lives in the forest."},
            "answer": {"ta": "யானை", "en": "Elephant"},
            "acceptedAnswers": {"ta": ["யானை"], "en": ["elephant", "an elephant"]},
            "explanation": {"ta": "யானைக்கு நீண்ட தும்பிக்கையும் பெரிய காதுகளும் உண்டு.", "en": "An elephant has a long trunk and big ears."} }""",
        DailyCategory.TONGUE_TWISTER to """{ $common,
            "twister": {"ta": "வாழைப்பழம் வழுக்கி விழுந்தது", "en": "Six slippery snails slid slowly seaward"},
            "pronunciation": {"ta": "ழ என்ற எழுத்தை நாக்கை மடித்துச் சொல்.", "en": "Say every s clearly and slowly."},
            "practice": {"ta": "மெதுவாக, பிறகு சாதாரணமாக, பிறகு வேகமாகச் சொல்.", "en": "Say it slowly, then normally, then fast."},
            "narrationText": {"ta": "வாழைப்பழம் வழுக்கி விழுந்தது", "en": "Six slippery snails slid slowly seaward"} }""",
        DailyCategory.WORD_OF_THE_DAY to """{ $common,
            "word": {"en": "Curious", "ta": "ஆர்வமுள்ள"},
            "pronunciation": {"en": "KYOOR-ee-us", "ta": "aarvamulla"},
            "partOfSpeech": {"ta": "பெயரடை", "en": "adjective"},
            "meaning": {"ta": "தெரிந்துகொள்ள அதிக ஆர்வம் கொண்ட.", "en": "Wanting to learn or know something."},
            "example": {"ta": "ஆர்வமுள்ள குழந்தை நிறைய கேள்விகள் கேட்டது.", "en": "The curious child asked many questions."},
            "emoji": "🔍",
            "quiz": $choice,
            "fillBlank": {"sentence": {"ta": "___ குழந்தை கேள்வி கேட்டது.", "en": "The ___ child asked a question."}, "answer": {"ta": "ஆர்வமுள்ள", "en": "curious"}} }""",
        DailyCategory.AFFIRMATION to """{ $common,
            "affirmation": {"ta": "நான் ஒவ்வொரு நாளும் புதிதாகக் கற்றுக்கொள்ள முடியும்.", "en": "I can learn something new every day."},
            "explanation": {"ta": "முயற்சி செய்தால் நாம் வளர்கிறோம்.", "en": "When we try, we grow."},
            "theme": "learning", "timeOfDay": "MORNING",
            "narrationText": {"ta": "நான் ஒவ்வொரு நாளும் புதிதாகக் கற்றுக்கொள்ள முடியும்.", "en": "I can learn something new every day."} }""",
        DailyCategory.BRAIN_TEASER to """{ $common,
            "question": {"ta": "2, 4, 6, 8 — அடுத்த எண் எது?", "en": "2, 4, 6, 8 — what comes next?"},
            "options": [{"ta": "9", "en": "9"}, {"ta": "10", "en": "10"}, {"ta": "12", "en": "12"}],
            "correctIndex": 1,
            "hint": {"ta": "ஒவ்வொரு முறையும் இரண்டு கூடுகிறது.", "en": "It grows by two each time."},
            "steps": [{"ta": "ஒவ்வொரு எண்ணும் இரண்டு அதிகம்.", "en": "Each number is two more."}, {"ta": "எட்டு கூட்டல் இரண்டு பத்து.", "en": "Eight plus two is ten."}],
            "puzzleType": "number puzzles", "emoji": "🔢" }""",
        DailyCategory.PROVERB to """{ $common,
            "transliteration": "Siru thuli peru vellam",
            "englishEquivalent": "Little drops of water make the mighty ocean",
            "literal": {"ta": "சிறிய துளிகள் பெரிய வெள்ளம் ஆகும்.", "en": "Small drops become a big flood."},
            "meaning": {"ta": "சிறிய முயற்சிகள் சேர்ந்தால் பெரிய பலன்.", "en": "Small efforts add up to big results."},
            "moral": {"ta": "தினமும் கொஞ்சம் சேமி.", "en": "Save a little every day."},
            "example": {"ta": "தினமும் ஒரு நாணயம் சேமித்தால் பெரிய தொகை ஆகும்.", "en": "Saving one coin a day becomes a lot."},
            "culturalContext": {"ta": "தமிழ் வீடுகளில் அடிக்கடி சொல்லப்படும் பழமொழி.", "en": "A saying often heard in Tamil homes."},
            "quiz": $choice }""",
        DailyCategory.THIRUKKURAL to """{ $common,
            "translationEn": "As the letter A is the first of all letters,\nso the eternal God is first in the world.",
            "transliteration": "Akara mudhala ezhuththellaam aadhi\nbhagavan mudhatre ulagu.",
            "meaning": {"ta": "எழுத்துகளுக்கு அகரம் முதல்; உலகுக்கு இறைவன் முதல்.", "en": "As A is first among letters, God is first for the world."},
            "explanation": {"ta": "எல்லாவற்றுக்கும் ஒரு தொடக்கம் உண்டு என்று வள்ளுவர் சொல்கிறார்.", "en": "Valluvar says everything has a beginning."},
            "moral": {"ta": "அடிப்படைகளை மதிப்போம்.", "en": "Respect the foundations of learning."},
            "example": {"ta": "அ என்ற எழுத்தில் தான் நாம் படிக்கத் தொடங்கினோம்.", "en": "We began reading with the letter A."},
            "activity": {"ta": "இன்று கற்ற ஒன்றை அம்மாவிடம் சொல்.", "en": "Tell your parents one thing you learned today."} }""",
    )

    fun payload(category: DailyCategory): ObjectNode = mapper.readTree(json.getValue(category)) as ObjectNode

    fun kural(number: Int, verified: Boolean = true) = Thirukkural(
        number = number, chapterNumber = (number - 1) / 10 + 1, chapterNameTa = "கடவுள் வாழ்த்து", chapterNameEn = "The Praise of God",
        sectionNumber = 1, sectionNameTa = "அறத்துப்பால்", sectionNameEn = "Virtue", iyalNameTa = "பாயிரவியல்", iyalNameEn = "Prologue",
        line1 = if (verified) "அகர முதல எழுத்தெல்லாம் ஆதி" else null, line2 = if (verified) "பகவன் முதற்றே உலகு." else null,
        sourceALine1 = "அகர முதல எழுத்தெல்லாம் ஆதி", sourceALine2 = "பகவன் முதற்றே உலகு.",
        sourceBLine1 = "அகர முதல எழுத்தெல்லாம்", sourceBLine2 = "ஆதி பகவன் முதற்றே உலகு.",
        verificationStatus = if (verified) KuralVerification.VERIFIED else KuralVerification.NEEDS_REVIEW,
        verificationNote = null, verifiedBy = null, verifiedAt = null,
    )
}

class InMemoryDailyContent : DailyContentRepositoryPort {
    val items = mutableListOf<DailyContentItem>()
    val runs = mutableListOf<DailyContentRun>()
    private var nextId = 1L

    override fun findPublished(date: LocalDate) = items.filter { it.contentDate == date && it.status == DailyItemStatus.PUBLISHED }
    override fun findPublished(date: LocalDate, category: DailyCategory) = findPublished(date).firstOrNull { it.category == category }
    override fun findById(id: Long) = items.firstOrNull { it.id == id }
    override fun findBetween(from: LocalDate, to: LocalDate) = items.filter { !it.contentDate.isBefore(from) && !it.contentDate.isAfter(to) }
    override fun recentFingerprints(category: DailyCategory, limit: Int) = allFingerprints(category).take(limit)
    override fun allFingerprints(category: DailyCategory) = items.filter { it.category == category }.reversed().map { it.fingerprint }
    override fun latestPublishedBefore(category: DailyCategory, date: LocalDate) =
        items.filter { it.category == category && it.status == DailyItemStatus.PUBLISHED && it.contentDate.isBefore(date) }.maxByOrNull { it.contentDate }

    private fun checkUnique(item: DailyContentItem) {
        if (item.status != DailyItemStatus.PUBLISHED) return
        val clash = items.any { it.id != item.id && it.status == DailyItemStatus.PUBLISHED && it.contentDate == item.contentDate && it.category == item.category }
        val kuralClash = item.thirukkuralNumber != null && items.any {
            it.id != item.id && it.status == DailyItemStatus.PUBLISHED && it.thirukkuralNumber == item.thirukkuralNumber && it.kuralCycle == item.kuralCycle
        }
        if (clash || kuralClash) throw DuplicateDailyItemException("duplicate")
    }

    override fun save(item: DailyContentItem): DailyContentItem {
        checkUnique(item)
        return item.copy(id = nextId++).also { items += it }
    }

    override fun update(item: DailyContentItem): DailyContentItem {
        checkUnique(item)
        items.replaceAll { if (it.id == item.id) item else it }
        return item
    }

    override fun saveRun(run: DailyContentRun) = run.also { runs += it }
    override fun runs(date: LocalDate) = runs.filter { it.contentDate == date }
    override fun runCount(date: LocalDate, category: DailyCategory) = runs.count { it.contentDate == date && it.category == category }
    override fun kuralCurrentCycle() = items.filter { it.status == DailyItemStatus.PUBLISHED }.mapNotNull { it.kuralCycle }.maxOrNull() ?: 1
    override fun publishedKuralNumbers(cycle: Int) =
        items.filter { it.status == DailyItemStatus.PUBLISHED && it.kuralCycle == cycle }.mapNotNull { it.thirukkuralNumber }.toSet()
    override fun lastPublishedKuralNumber() =
        items.filter { it.status == DailyItemStatus.PUBLISHED && it.thirukkuralNumber != null }.maxByOrNull { it.contentDate }?.thirukkuralNumber
}

class InMemoryKurals(numbers: IntRange = 1..20, unverified: Set<Int> = emptySet()) : ThirukkuralRepositoryPort {
    val kurals = numbers.associateWith { DailyFixtures.kural(it, verified = it !in unverified) }.toMutableMap()
    override fun findByNumber(number: Int) = kurals[number]
    override fun findByStatus(status: KuralVerification, page: Int, size: Int) =
        kurals.values.filter { it.verificationStatus == status }.sortedBy { it.number }.drop(page * size).take(size)
    override fun countByStatus(status: KuralVerification) = kurals.values.count { it.verificationStatus == status }.toLong()
    override fun verifiedNumbers() = kurals.values.filter { it.verified }.map { it.number }.sorted()
    override fun save(kural: Thirukkural) = kural.also { kurals[it.number] = it }
}

class InMemoryProverbs(private val items: InMemoryDailyContent, count: Int = 100) : com.tamixa.application.port.TamilProverbRepositoryPort {
    val proverbs = (1..count).associate { i ->
        i.toLong() to com.tamixa.domain.daily.TamilProverb(i.toLong(), "பழமொழி எண் $i", null, com.tamixa.domain.daily.ProverbStatus.CANDIDATE, null, null, null)
    }.toMutableMap()
    private fun used() = items.items.filter { it.status == DailyItemStatus.PUBLISHED }.mapNotNull { it.proverbId }.toSet()
    override fun findById(id: Long) = proverbs[id]
    override fun randomUnused(status: com.tamixa.domain.daily.ProverbStatus, limit: Int) =
        proverbs.values.filter { it.status == status && it.id !in used() }.sortedBy { it.id }.take(limit)
    override fun countUnused(status: com.tamixa.domain.daily.ProverbStatus) = proverbs.values.count { it.status == status && it.id !in used() }.toLong()
    override fun countByStatus(status: com.tamixa.domain.daily.ProverbStatus) = proverbs.values.count { it.status == status }.toLong()
    override fun findByStatus(status: com.tamixa.domain.daily.ProverbStatus, page: Int, size: Int) =
        proverbs.values.filter { it.status == status }.drop(page * size).take(size)
    override fun save(proverb: com.tamixa.domain.daily.TamilProverb) = proverb.also { proverbs[it.id] = it }
}

class InMemoryProgress : DailyProgressRepositoryPort {
    val progress = mutableListOf<DailyProgress>()
    val favorites = mutableSetOf<Pair<Long, Long>>()
    val audio = mutableMapOf<Triple<Long, String, String>, DailyAudio>()
    private var nextId = 1L

    override fun find(parentId: Long, itemId: Long) = progress.firstOrNull { it.parentId == parentId && it.itemId == itemId }
    override fun forDate(parentId: Long, date: LocalDate) = progress.filter { it.parentId == parentId && it.contentDate == date }
    override fun save(progress: DailyProgress): DailyProgress {
        val saved = if (progress.id == 0L) progress.copy(id = nextId++) else progress
        this.progress.removeIf { it.id == saved.id }
        this.progress += saved
        return saved
    }
    override fun completedDates(parentId: Long, limit: Int) =
        progress.filter { it.parentId == parentId && it.completed }.map { it.contentDate }.distinct().sortedDescending().take(limit)
    override fun favoriteItemIds(parentId: Long) = favorites.filter { it.first == parentId }.map { it.second }
    override fun isFavorite(parentId: Long, itemId: Long) = (parentId to itemId) in favorites
    override fun addFavorite(parentId: Long, itemId: Long) { favorites += parentId to itemId }
    override fun removeFavorite(parentId: Long, itemId: Long) { favorites -= parentId to itemId }
    override fun findAudio(itemId: Long, language: String, part: String) = audio[Triple(itemId, language, part)]
    override fun saveAudio(audio: DailyAudio) = audio.also { this.audio[Triple(it.itemId, it.language, it.part)] = it }
}
