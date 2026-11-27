package com.tamixa.school

import androidx.compose.ui.graphics.ImageBitmap
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.util.TamixaLog
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap

/*
 * Class 1 English → Alphabet Learning → Letters and Pictures: one page per letter (uppercase + lowercase, five picture
 * words). Content is data, not code: composeResources/files/learning/english/alphabet/content.json (bundled, offline).
 * The letter NAME ([AlphabetLetter.letterName], A = /eɪ/) and its common SOUND ([AlphabetLetter.phonics], A = /æ/) are
 * kept apart so they are never taught as the same thing. Audio is not wired yet (Phase 2).
 */

@Serializable
data class AlphabetWord(
    val word: String,
    /** Path relative to the content folder, e.g. "images/a/apple.webp". */
    val image: String,
    /** The sound the word starts with (IPA), e.g. "/æ/" for Apple. */
    val initialSound: String = "",
    /** Image-generation prompt (subject only; the shared style is [AlphabetLesson.imageStyle]). Not shown in the app. */
    val prompt: String = "",
)

@Serializable
data class PhonicsSound(
    /** IPA, e.g. "/æ/". */
    val sound: String,
    /** A word that shows the sound, e.g. "Apple". */
    val example: String = "",
)

@Serializable
data class AlphabetLetter(
    val upper: String,
    val lower: String,
    val key: String,
    /** Page heading, e.g. "Let's learn 'A'". */
    val title: String,
    /** The letter's name (IPA), e.g. "/eɪ/" for A. */
    val letterName: String = "",
    /** The letter's common sound, shown/played separately from its name. */
    val phonics: PhonicsSound? = null,
    val words: List<AlphabetWord>,
)

@Serializable
data class AlphabetLesson(
    val id: String,
    val grade: Int,
    val subject: String,
    val title: String,
    val subtitle: String = "",
    val imageStyle: String = "",
    val letters: List<AlphabetLetter>,
)

object EnglishAlphabetContent {
    const val FOLDER = "files/learning/english/alphabet"
    private const val TAG = "EnglishAlphabet"
    private val json = Json { ignoreUnknownKeys = true }
    private var cached: AlphabetLesson? = null

    fun parse(text: String): AlphabetLesson = json.decodeFromString(AlphabetLesson.serializer(), text)

    @OptIn(ExperimentalResourceApi::class)
    suspend fun load(): AlphabetLesson? {
        cached?.let { return it }
        return try {
            parse(Res.readBytes("$FOLDER/content.json").decodeToString()).also { cached = it }
        } catch (e: Exception) {
            TamixaLog.e(TAG, "Could not read alphabet content: ${e.message}")
            null
        }
    }

    /** The word's picture, or null while its artwork is not in the app yet (the UI shows a placeholder). */
    @OptIn(ExperimentalResourceApi::class)
    suspend fun picture(word: AlphabetWord): ImageBitmap? = try {
        Res.readBytes("$FOLDER/${word.image}").decodeToImageBitmap()
    } catch (e: Exception) {
        TamixaLog.d(TAG, "No picture yet for ${word.image}")
        null
    }
}
