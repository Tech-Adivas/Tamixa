package com.tamixa.school

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.util.TamixaLog
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.ExperimentalResourceApi

/*
 * Class 1 Tamil → உயிரெழுத்துகள் → Topic 4 "விடுபட்ட எழுத்தை நிரப்புவோம்": complete a word by choosing its first vowel.
 * Data: composeResources/files/learning/tamil/uyir_eluthukkal/missing_vowel.json. Pictures come from Topic 1.
 * A word is stored as [MissingVowelItem.vowel] + [MissingVowelItem.rest]; the app never cuts Tamil text itself.
 */

@Serializable
data class MissingVowelItem(
    val word: String,
    /** The independent vowel (உயிரெழுத்து) that is hidden. */
    val vowel: String,
    /** The rest of the word, shown after the blank. */
    val rest: String,
    val meaning: String = "",
    /** Picture path relative to the vowels content folder (shared with Topic 1), e.g. "images/aa/aadu.webp". */
    val image: String,
) {
    /** Data check: the stored parts must make up the word exactly, and the hidden part is one of the 12 vowels. */
    val isConsistent: Boolean get() = vowel + rest == word && vowel in TamilTracingLessons.LETTERS
}

@Serializable
data class MissingVowelLevel(
    val level: Int,
    /** The two vowels of this level (shown as the two circles). */
    val vowels: List<String>,
    /** The answer tiles, in order. */
    val choices: List<String>,
    /** Pictures in screen order (10: four on top, one each side of the vowel circles, four below). */
    val items: List<MissingVowelItem>,
    /** Words that can be played now, in play order (empty = all items). */
    val playable: List<String> = emptyList(),
) {
    val questions: List<MissingVowelItem>
        get() = if (playable.isEmpty()) items else playable.mapNotNull { w -> items.firstOrNull { it.word == w } }
}

@Serializable
data class MissingVowelLesson(
    val id: String,
    val title: String,
    val titleEn: String = "",
    val levels: List<MissingVowelLevel>,
)

object MissingVowelContent {
    private const val TAG = "MissingVowel"
    private val json = Json { ignoreUnknownKeys = true }
    private var cached: MissingVowelLesson? = null

    fun parse(text: String): MissingVowelLesson = json.decodeFromString(MissingVowelLesson.serializer(), text)

    @OptIn(ExperimentalResourceApi::class)
    suspend fun load(): MissingVowelLesson? {
        cached?.let { return it }
        return try {
            parse(Res.readBytes("${TamilVowelsContent.FOLDER}/missing_vowel.json").decodeToString())
                .also { lesson ->
                    lesson.levels.flatMap { it.items }.filterNot { it.isConsistent }
                        .forEach { TamixaLog.w(TAG, "Inconsistent item: ${it.image}") }
                    cached = lesson
                }
        } catch (e: Exception) {
            TamixaLog.e(TAG, "Could not read missing-vowel content: ${e.message}")
            null
        }
    }
}

enum class AnswerState { Idle, Wrong, Correct }

/**
 * Game logic for one level (no UI): which question is active, which picture is selected, the chosen tile, and
 * checking. Wrong answers are never counted.
 */
class MissingVowelGame(val level: MissingVowelLevel) {
    private val questions = level.questions

    var questionIndex by mutableStateOf(0)
        private set

    /** The picture the child is working on (index into [MissingVowelLevel.items]), or null before one is chosen. */
    var selected by mutableStateOf<Int?>(level.items.indexOf(questions.firstOrNull()).takeIf { it >= 0 })
        private set

    /** The tile the child put in the slot (can be changed until checked correct). */
    var chosen by mutableStateOf<String?>(null)
        private set

    var answer by mutableStateOf(AnswerState.Idle)
        private set

    /** Words answered correctly (index into items). */
    val completed = mutableStateListOf<Int>()

    val current: MissingVowelItem? get() = questions.getOrNull(questionIndex)
    val selectedItem: MissingVowelItem? get() = selected?.let { level.items.getOrNull(it) }
    val total: Int get() = level.items.size
    val hasNext: Boolean get() = questionIndex < questions.size - 1
    val questionCount: Int get() = questions.size

    /** Every question answered correctly. */
    val isFinished: Boolean get() = questions.isNotEmpty() && questions.all { level.items.indexOf(it) in completed }

    /** True when the picture is the active question (others are not playable yet). */
    fun isPlayable(index: Int): Boolean = level.items.getOrNull(index) == current

    fun select(index: Int): Boolean {
        if (!isPlayable(index) || index in completed) return false
        if (selected != index) {
            selected = index
            chosen = null
            answer = AnswerState.Idle
        }
        return true
    }

    fun choose(letter: String) {
        if (answer == AnswerState.Correct || selectedItem == null) return
        chosen = letter
        answer = AnswerState.Idle
    }

    /** Checks the chosen tile; the completed word is validated as vowel + rest == word. */
    fun check(): AnswerState {
        val item = selectedItem ?: return AnswerState.Idle
        val letter = chosen ?: return AnswerState.Idle
        answer = if (letter == item.vowel && letter + item.rest == item.word) {
            selected?.let { if (it !in completed) completed += it }
            AnswerState.Correct
        } else {
            AnswerState.Wrong
        }
        return answer
    }

    /** Moves to the next playable question. Returns false when there is none. */
    fun next(): Boolean {
        if (answer != AnswerState.Correct || !hasNext) return false
        questionIndex += 1
        selected = level.items.indexOf(current).takeIf { it >= 0 }
        chosen = null
        answer = AnswerState.Idle
        return true
    }

    fun restart() {
        questionIndex = 0
        selected = level.items.indexOf(current).takeIf { it >= 0 }
        chosen = null
        answer = AnswerState.Idle
        completed.clear()
    }
}
