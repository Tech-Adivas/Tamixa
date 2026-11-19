package com.tamixa.school

import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.util.TamixaLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.compose.resources.ExperimentalResourceApi

/*
 * Class 1 English → Match letters and pictures: the Tamil matching game (VowelMatching.kt) with the A–Z alphabet
 * content. Levels pair the letters in order (A B, C D, … Y Z) plus a mixed revision level. Only words whose picture is
 * bundled are used, so a level opens by itself once its pictures are added. Progress is kept for the app session only.
 */

object EnglishMatching {
    /** A B, C D, … Y Z. */
    val PAIRS: List<List<String>> = ('A'..'Z').map { it.toString() }.chunked(2)

    /** 13 pair levels + revision (6 rounds of two random ready letters). */
    val course = MatchingCourse("english_alphabet", PAIRS, revisionRounds = 6)

    /** A letter needs at least this many pictures to be played. */
    const val MIN_PICTURES = 2

    private val mutex = Mutex()
    private var cached: VowelLesson? = null

    /**
     * The alphabet as a matching lesson ([VowelLesson] form): uppercase letter, words with a bundled picture only.
     * Image paths are full composeResources paths (see [picturePath]).
     */
    @OptIn(ExperimentalResourceApi::class)
    suspend fun lesson(): VowelLesson? = mutex.withLock {
        cached?.let { return it }
        val alphabet = EnglishAlphabetContent.load() ?: return null
        val letters = alphabet.letters.map { l ->
            val words = l.words.filter { w ->
                runCatching { Res.readBytes(picturePath(w.image)).isNotEmpty() }.getOrDefault(false)
            }
            Vowel(letter = l.upper, key = l.key, title = l.title, words = words.map { VowelWord(word = it.word, image = it.image) })
        }
        val missing = alphabet.letters.sumOf { it.words.size } - letters.sumOf { it.words.size }
        if (missing > 0) TamixaLog.i(TAG, "Pictures missing for $missing words; letters with fewer than $MIN_PICTURES pictures are not played yet")
        VowelLesson(id = alphabet.id + "_matching", grade = alphabet.grade, subject = alphabet.subject, title = alphabet.title, vowels = letters)
            .also { cached = it }
    }

    fun picturePath(image: String) = "${EnglishAlphabetContent.FOLDER}/$image"

    /** Letters with enough pictures to play. */
    fun readyLetters(lesson: VowelLesson): List<String> = lesson.vowels.filter { it.words.size >= MIN_PICTURES }.map { it.letter }

    /** A fixed level is ready when both its letters are; the revision level when at least one pair of letters is. */
    fun isLevelReady(lesson: VowelLesson, number: Int): Boolean {
        val ready = readyLetters(lesson)
        val pair = course.lettersOf(number) ?: return ready.size >= 2
        return pair.all { it in ready }
    }

    private const val TAG = "EnglishMatching"
}

/** Levels completed in this app session (not saved on the device yet). */
object EnglishMatchingSession {
    private val _completed = MutableStateFlow<Set<Int>>(emptySet())
    val completed: StateFlow<Set<Int>> = _completed

    fun markCompleted(level: Int) {
        _completed.value = _completed.value + level
        TamixaLog.i("EnglishMatching", "Level $level completed")
    }
}
