package com.tamixa.school

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tamixa.application.port.PreferencesPort
import com.tamixa.util.TamixaLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random

/*
 * Class 1 Tamil → உயிரெழுத்துகள் → Topic 2 "எழுத்தையும் படத்தையும் இணைப்போம்": drag a line from a letter to each
 * picture whose word starts with it. Levels are data (letter pairs); words and pictures come from Topic 1's content.
 */

/** A level: one or more rounds, each round two letters. Level 7 is a mixed revision of all 12 vowels. */
data class MatchingLevel(val number: Int, val rounds: List<List<String>>, val isRevision: Boolean = false) {
    val letters: List<String> get() = rounds.flatten().distinct()

    companion object {
        const val PICTURES_PER_LETTER = 3
        const val REVISION_LEVEL = 7

        /** Levels 1–6 pair the vowels in order; the revision level is rebuilt (reshuffled) on every play. */
        val FIXED_PAIRS: List<List<String>> = listOf(
            listOf("அ", "ஆ"), listOf("இ", "ஈ"), listOf("உ", "ஊ"),
            listOf("எ", "ஏ"), listOf("ஐ", "ஒ"), listOf("ஓ", "ஔ"),
        )
        val COUNT = FIXED_PAIRS.size + 1

        /** Tamil vowel levels ([MatchingCourse.TamilVowels]). */
        fun forNumber(number: Int, random: Random = Random.Default): MatchingLevel = MatchingCourse.TamilVowels.level(number, random)
    }
}

/**
 * A set of matching levels: fixed letter pairs in order, then one mixed revision level (reshuffled on every play)
 * of up to [revisionRounds] rounds. Tamil vowels and the English alphabet are two courses on the same game.
 */
data class MatchingCourse(val id: String, val pairs: List<List<String>>, val revisionRounds: Int) {
    val count: Int get() = pairs.size + 1
    val revisionLevel: Int get() = count

    /** The letters of a fixed level, or null for the revision level. */
    fun lettersOf(number: Int): List<String>? = pairs.getOrNull(number - 1)

    /** [revisionLetters]: letters the revision may use (default all; English passes only letters with pictures). */
    fun level(number: Int, random: Random = Random.Default, revisionLetters: List<String> = pairs.flatten()): MatchingLevel =
        if (number in 1..pairs.size) {
            MatchingLevel(number, listOf(pairs[number - 1]))
        } else {
            val rounds = revisionLetters.shuffled(random).take(revisionRounds * 2).chunked(2).filter { it.size == 2 }
            MatchingLevel(revisionLevel, rounds, isRevision = true)
        }

    companion object {
        /** Tamil: six vowel pairs, then all 12 vowels shuffled into six rounds of two. */
        val TamilVowels = MatchingCourse("tamil_vowels", MatchingLevel.FIXED_PAIRS, revisionRounds = 6)
    }
}

/** One picture target on the board. [letter] is the vowel its word starts with. */
data class MatchPicture(val id: String, val letter: String, val word: VowelWord)

/** One round on the board: letters plus their pictures, shuffled. */
data class MatchingRound(val letters: List<Vowel>, val pictures: List<MatchPicture>)

/**
 * Builds a round from the lesson: up to [MatchingLevel.PICTURES_PER_LETTER] words per letter (ஔ has only two real
 * words, so its round has five pictures), picked and shuffled at random so replays differ.
 */
fun buildRound(lesson: VowelLesson, letters: List<String>, random: Random = Random.Default): MatchingRound {
    val vowels = letters.mapNotNull { l -> lesson.vowels.firstOrNull { it.letter == l } }
    val pictures = vowels.flatMap { v ->
        v.words.shuffled(random).take(MatchingLevel.PICTURES_PER_LETTER).map { w -> MatchPicture("${v.key}/${w.image}", v.letter, w) }
    }.shuffled(random)
    return MatchingRound(vowels, pictures)
}

enum class ConnectResult { Correct, Wrong, AlreadyMatched, Unknown }

/** Board state for one level: rounds, which pictures are matched to which letter, and the tap-to-connect selection. */
class MatchingGameState(
    val level: MatchingLevel,
    private val lesson: VowelLesson,
    private val random: Random = Random.Default,
) {
    var roundIndex by mutableIntStateOf(0)
        private set
    var round by mutableStateOf(buildRound(lesson, level.rounds[0], random))
        private set

    /** pictureId → letter it was (correctly) connected to. */
    val matches = mutableStateMapOf<String, String>()

    /** Tap-to-connect fallback: the letter tapped first, waiting for a picture tap. */
    var selectedLetter by mutableStateOf<String?>(null)

    val roundCount: Int get() = level.rounds.size
    val isRoundComplete: Boolean get() = round.pictures.isNotEmpty() && round.pictures.all { it.id in matches }
    val isLastRound: Boolean get() = roundIndex >= roundCount - 1
    val isLevelComplete: Boolean get() = isRoundComplete && isLastRound

    /** Validates a letter → picture connection; only a correct one is kept. Wrong tries are never counted. */
    fun connect(letter: String, pictureId: String): ConnectResult {
        val picture = round.pictures.firstOrNull { it.id == pictureId } ?: return ConnectResult.Unknown
        if (picture.id in matches) return ConnectResult.AlreadyMatched
        if (picture.letter != letter) return ConnectResult.Wrong
        matches[picture.id] = letter
        return ConnectResult.Correct
    }

    /** Clears this round's lines (same pictures). */
    fun resetRound() {
        matches.clear()
        selectedLetter = null
    }

    fun nextRound() {
        if (isLastRound) return
        roundIndex += 1
        round = buildRound(lesson, level.rounds[roundIndex], random)
        resetRound()
    }
}

/** Saved progress: the highest unlocked level and which levels were completed. */
data class VowelMatchingProgress(val highestUnlocked: Int = 1, val completed: Set<Int> = emptySet()) {
    fun isUnlocked(level: Int) = level in 1..highestUnlocked
    fun isCompleted(level: Int) = level in completed

    fun withCompleted(level: Int) = VowelMatchingProgress(
        highestUnlocked = maxOf(highestUnlocked, (level + 1).coerceAtMost(MatchingLevel.COUNT)),
        completed = completed + level,
    )

    /** "v1|<highestUnlocked>|<completed,comma,separated>" */
    fun encode(): String = "v1|$highestUnlocked|${completed.sorted().joinToString(",")}"

    companion object {
        fun decode(raw: String): VowelMatchingProgress {
            val parts = raw.split("|")
            if (parts.size != 3 || parts[0] != "v1") return VowelMatchingProgress()
            val unlocked = parts[1].toIntOrNull()?.coerceIn(1, MatchingLevel.COUNT) ?: 1
            val done = parts[2].split(",").mapNotNull { it.toIntOrNull() }.filter { it in 1..MatchingLevel.COUNT }.toSet()
            return VowelMatchingProgress(unlocked, done)
        }
    }
}

/** Loads and saves [VowelMatchingProgress] on the device (DataStore / NSUserDefaults). */
class MatchingProgressRepository(private val preferences: PreferencesPort) {
    private val mutex = Mutex()
    private val _progress = MutableStateFlow(VowelMatchingProgress())
    val progress: StateFlow<VowelMatchingProgress> = _progress.asStateFlow()
    private var loaded = false

    suspend fun load(): VowelMatchingProgress = mutex.withLock {
        if (!loaded) {
            _progress.value = runCatching { VowelMatchingProgress.decode(preferences.getVowelMatchingProgress()) }
                .onFailure { TamixaLog.w(TAG, "Could not read progress: ${it::class.simpleName}") }
                .getOrDefault(VowelMatchingProgress())
            loaded = true
        }
        _progress.value
    }

    suspend fun markCompleted(level: Int) {
        load()
        mutex.withLock {
            val next = _progress.value.withCompleted(level)
            _progress.value = next
            runCatching { preferences.setVowelMatchingProgress(next.encode()) }
                .onFailure { TamixaLog.w(TAG, "Could not save progress: ${it::class.simpleName}") }
        }
        TamixaLog.i(TAG, "Level $level completed")
    }

    private companion object {
        const val TAG = "VowelMatching"
    }
}
