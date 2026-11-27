package com.tamixa.school

import androidx.compose.ui.graphics.ImageBitmap
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.util.TamixaLog
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap

/*
 * Class 1 Tamil → உயிரெழுத்துகள் (the 12 vowels): letter + five picture words each.
 * Content is data, not code: composeResources/files/learning/tamil/uyir_eluthukkal/content.json (bundled, offline).
 */

@Serializable
data class VowelWord(
    val word: String,
    val meaning: String = "",
    /** Path relative to the content folder, e.g. "images/a/amma.webp". */
    val image: String,
    /** Image-generation prompt (subject only; the shared style is [VowelLesson.imageStyle]). Not shown in the app. */
    val prompt: String = "",
)

@Serializable
data class Vowel(
    val letter: String,
    val key: String,
    val title: String,
    /** "approved" or "needs_review" (words awaiting content approval). */
    val status: String = "approved",
    val note: String? = null,
    val words: List<VowelWord>,
)

@Serializable
data class VowelLesson(
    val id: String,
    val grade: Int,
    val subject: String,
    val title: String,
    val titleEn: String = "",
    val imageStyle: String = "",
    val vowels: List<Vowel>,
)

object TamilVowelsContent {
    const val FOLDER = "files/learning/tamil/uyir_eluthukkal"
    private const val TAG = "TamilVowels"
    private val json = Json { ignoreUnknownKeys = true }
    private var cached: VowelLesson? = null

    @OptIn(ExperimentalResourceApi::class)
    suspend fun load(): VowelLesson? {
        cached?.let { return it }
        return try {
            json.decodeFromString(VowelLesson.serializer(), Res.readBytes("$FOLDER/content.json").decodeToString())
                .also { cached = it }
        } catch (e: Exception) {
            TamixaLog.e(TAG, "Could not read vowel content: ${e.message}")
            null
        }
    }

    /** The word's picture, or null while its artwork is not in the app yet (the UI shows a placeholder). */
    @OptIn(ExperimentalResourceApi::class)
    suspend fun picture(word: VowelWord): ImageBitmap? = try {
        Res.readBytes("$FOLDER/${word.image}").decodeToImageBitmap()
    } catch (e: Exception) {
        TamixaLog.d(TAG, "No picture yet for ${word.image}")
        null
    }
}
