package com.tamixa.game.worddetective

import com.tamixa.application.port.PreferencesPort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One discovered word in the Discovery Album (a learning collection, not a reward wallet). */
@Serializable
data class AlbumEntry(
    val wordId: String,
    val language: String,
    val categoryId: String,
    /** Epoch millis of the first discovery. */
    val firstFoundAt: Long,
    val timesFound: Int = 1,
)

/**
 * Device-local Word Detective state: last chosen language (a convenience), best stars per level and the album.
 * Stars / coins balances live in the shared Tamixa reward service, never here.
 */
@Serializable
data class WordDetectiveProgress(
    val lastLanguage: String? = null,
    /** "lang:category" → level → best stars. */
    val levels: Map<String, Map<Int, Int>> = emptyMap(),
    /** "lang:wordId" → entry. */
    val album: Map<String, AlbumEntry> = emptyMap(),
) {
    fun stars(language: DetectiveLanguage, categoryId: String, level: Int): Int = levels[key(language, categoryId)]?.get(level) ?: 0
    fun completedLevels(language: DetectiveLanguage, categoryId: String): Int = levels[key(language, categoryId)]?.count { it.value > 0 } ?: 0

    /** Level 1 is open; each finished level opens the next. */
    fun isLevelUnlocked(language: DetectiveLanguage, categoryId: String, level: Int): Boolean =
        level == 1 || stars(language, categoryId, level - 1) > 0 || stars(language, categoryId, level) > 0

    /** The first three worlds are open; each further world opens after two levels of the previous one. */
    fun isCategoryUnlocked(language: DetectiveLanguage, index: Int, categories: List<DetectiveCategory>): Boolean =
        index < 3 || completedLevels(language, categories[index - 1].id) >= 2

    fun albumFor(language: DetectiveLanguage): List<AlbumEntry> =
        album.values.filter { it.language == language.code }.sortedByDescending { it.firstFoundAt }

    companion object {
        fun key(language: DetectiveLanguage, categoryId: String) = "${language.code}:$categoryId"
        fun albumKey(language: DetectiveLanguage, wordId: String) = "${language.code}:$wordId"

        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
        fun decode(raw: String): WordDetectiveProgress =
            if (raw.isBlank()) WordDetectiveProgress() else runCatching { json.decodeFromString(serializer(), raw) }.getOrDefault(WordDetectiveProgress())
        fun encode(p: WordDetectiveProgress): String = json.encodeToString(serializer(), p)
    }
}

class WordDetectiveProgressStore(private val preferences: PreferencesPort) {
    private val _progress = MutableStateFlow(WordDetectiveProgress())
    val progress: StateFlow<WordDetectiveProgress> = _progress.asStateFlow()
    private val mutex = Mutex()
    private var loaded = false

    suspend fun load(): WordDetectiveProgress = mutex.withLock {
        if (!loaded) {
            _progress.value = runCatching { WordDetectiveProgress.decode(preferences.getWordDetectiveProgress()) }.getOrDefault(WordDetectiveProgress())
            loaded = true
        }
        _progress.value
    }

    suspend fun setLanguage(language: DetectiveLanguage) = update { it.copy(lastLanguage = language.code) }

    /** A word was discovered: add it to the album (or count another discovery). */
    suspend fun discovered(language: DetectiveLanguage, categoryId: String, wordId: String, now: Long) = update { p ->
        val k = WordDetectiveProgress.albumKey(language, wordId)
        val old = p.album[k]
        p.copy(album = p.album + (k to (old?.copy(timesFound = old.timesFound + 1) ?: AlbumEntry(wordId, language.code, categoryId, now))))
    }

    /** Keeps the best stars of a finished level. */
    suspend fun levelCompleted(language: DetectiveLanguage, categoryId: String, level: Int, stars: Int) = update { p ->
        val k = WordDetectiveProgress.key(language, categoryId)
        val levels = p.levels[k].orEmpty()
        p.copy(levels = p.levels + (k to (levels + (level to maxOf(levels[level] ?: 0, stars)))))
    }

    /** Merges level results the shared reward service knows (other devices of the family). */
    suspend fun mergeServerLevels(levelKeys: Map<String, Int>) = update { p ->
        var levels = p.levels
        for ((key, stars) in levelKeys) {
            val parts = key.split(':')
            val level = parts.getOrNull(2)?.toIntOrNull() ?: continue
            if (parts.size != 3 || stars <= 0) continue
            val k = "${parts[0]}:${parts[1]}"
            val m = levels[k].orEmpty()
            if ((m[level] ?: 0) < stars) levels = levels + (k to (m + (level to stars)))
        }
        p.copy(levels = levels)
    }

    private suspend fun update(change: (WordDetectiveProgress) -> WordDetectiveProgress) {
        load()
        mutex.withLock {
            val updated = change(_progress.value)
            _progress.value = updated
            runCatching { preferences.setWordDetectiveProgress(WordDetectiveProgress.encode(updated)) }
                .onFailure { println("WordDetective: save failed (${it::class.simpleName})") }
        }
    }
}
