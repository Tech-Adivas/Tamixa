package com.tamixa.ui

import com.tamixa.domain.Story
import com.tamixa.util.TamixaConstants
import kotlinx.serialization.json.JsonObject

private val funStoryLabels = setOf("fun stories", "funny stories")

/** Lighter / classic lane — match admin categories "Fun stories" or "Funny Stories". */
fun isFunStory(theme: String, category: String?): Boolean {
    val c = category?.trim()?.lowercase().orEmpty()
    val t = theme.trim().lowercase()
    return c in funStoryLabels || t in funStoryLabels
}

fun isFunStory(story: Story): Boolean = isFunStory(story.theme, story.category)

/** Legacy "Learn ·" hub rows; prefer [isFunStory] for badges. */
private val learnPrefix = Regex("^learn\\b", RegexOption.IGNORE_CASE)

fun isLearnStory(theme: String, category: String?): Boolean {
    val c = category?.trim().orEmpty()
    val t = theme.trim()
    return learnPrefix.containsMatchIn(c) || learnPrefix.containsMatchIn(t)
}

fun isLearnStory(story: Story): Boolean = isLearnStory(story.theme, story.category)

/** Edu & safety lane: Learn-prefixed metadata or explicit Digital Safety series. */
fun isLearnOrDigitalSafetyStory(story: Story): Boolean {
    if (isLearnStory(story)) return true
    val needle = "digital safety"
    if (story.theme.contains(needle, ignoreCase = true)) return true
    if (story.category?.contains(needle, ignoreCase = true) == true) return true
    val title = story.title?.trim().orEmpty()
    if (title.contains("[dsg]", ignoreCase = true)) return true
    return isInteractivePracticeLibraryStory(story)
}

/** Interactive life-simulator series (branching); theme/category starts with "Learn · Simulator". */
private val simulatorPrefix = Regex("^learn\\s*·\\s*simulator\\b", RegexOption.IGNORE_CASE)

fun isSimulatorStory(theme: String, category: String?): Boolean {
    val c = category?.trim().orEmpty()
    val t = theme.trim()
    return simulatorPrefix.containsMatchIn(c) || simulatorPrefix.containsMatchIn(t)
}

fun isSimulatorStory(story: Story): Boolean = isSimulatorStory(story.theme, story.category)

/**
 * Library “Interactive stories” section: the story has questions the child answers while listening, i.e. the API sent
 * an interactive graph with segments for this language. The API drops graphs that aren't in the playback language,
 * so names like "Learn · Simulator" or "[DSG]" alone don't make a story interactive.
 */
fun isInteractivePracticeLibraryStory(story: Story): Boolean {
    val segments = story.interactiveGraph?.get("segments") as? JsonObject
    return !segments.isNullOrEmpty()
}

/** Any "Play the story" story: decision ones and Rashomon ones (marked in Admin). */
fun isPlayTheStoryStory(story: Story): Boolean =
    isInteractivePracticeLibraryStory(story) && com.tamixa.ui.edu.isPlayTheStoryGraph(story.interactiveGraph)

/** முடிவெடு: the child becomes a character and decides by tapping the scene picture. */
fun isDecisionStory(story: Story): Boolean =
    isPlayTheStoryStory(story) && !isRashomonStory(story) && !isThiraiyattamStory(story) && !isKathaiKeluStory(story)

/** கதை கேளு: Tamixa's storyteller stories (marked storyStyle "kathai_kelu"), its own கதைக்களம் category. */
fun isKathaiKeluStory(story: Story): Boolean =
    isInteractivePracticeLibraryStory(story) && com.tamixa.ui.edu.isKathaiKeluGraph(story.interactiveGraph)

/**
 * Genres of கதை கேளு stories (2026-12-01), stored as "genre" in the story graph by Admin. The key is what Admin
 * saves; [accent] colours the small tag on the story poster.
 */
enum class KathaiKeluGenre(val key: String, val label: () -> String, val accent: androidx.compose.ui.graphics.Color) {
    Magic("magic", { com.tamixa.ui.strings.TwilightStrings.genreMagic() }, androidx.compose.ui.graphics.Color(0xFFD8B4FE)),
    Adventure("adventure", { com.tamixa.ui.strings.TwilightStrings.genreAdventure() }, androidx.compose.ui.graphics.Color(0xFFFF9E7A)),
    Mystery("mystery", { com.tamixa.ui.strings.TwilightStrings.genreMystery() }, androidx.compose.ui.graphics.Color(0xFF8FD3FF)),
    Nature("nature", { com.tamixa.ui.strings.TwilightStrings.genreNature() }, androidx.compose.ui.graphics.Color(0xFF9BE38A)),
    Funny("funny", { com.tamixa.ui.strings.TwilightStrings.genreFunny() }, androidx.compose.ui.graphics.Color(0xFFFFE08A)),
    Science("science", { com.tamixa.ui.strings.TwilightStrings.genreScience() }, androidx.compose.ui.graphics.Color(0xFF7FE0E0)),
    ;

    companion object {
        fun of(key: String?): KathaiKeluGenre? = entries.firstOrNull { it.key == key }
    }
}

/** The genre of a கதை கேளு story, or null when it has none (or is another kind of story). */
fun kathaiKeluGenreOf(story: Story): KathaiKeluGenre? =
    if (isKathaiKeluStory(story)) KathaiKeluGenre.of(com.tamixa.ui.edu.storyGenreOf(story.interactiveGraph)) else null

/** திரையாட்டம்: its own கதைக்களம் category (stories marked storyStyle "thiraiyattam"). */
fun isThiraiyattamStory(story: Story): Boolean =
    isInteractivePracticeLibraryStory(story) && com.tamixa.ui.edu.isThiraiyattamGraph(story.interactiveGraph)

/** மாற்றி யோசி: one event told by several characters, no choices. */
fun isRashomonStory(story: Story): Boolean =
    isInteractivePracticeLibraryStory(story) && com.tamixa.ui.edu.isRashomonGraph(story.interactiveGraph)

/**
 * Tamixa உடன் கற்போம்: a short interactive story where Tamixa teaches one small skill (e.g. filling a bank slip),
 * marked in Admin. Other interactive stories are பார்வைக் கதைகள் (point of view), or "Play the story" ones.
 */
fun isLearnWithTamixaStory(story: Story): Boolean =
    isInteractivePracticeLibraryStory(story) && com.tamixa.ui.edu.isLearnWithTamixaGraph(story.interactiveGraph)

private const val MAX_CONTEXT = 120

private fun truncate(s: String): String =
    if (s.length > MAX_CONTEXT) s.take(MAX_CONTEXT) + "…" else s

/** Optional subtitle under the player title while listening. */
fun listenerPlaybackSubtitle(story: Story, storySource: String): String? {
    val theme = story.theme.trim()
    val category = story.category?.trim().orEmpty()
    val title = story.title?.trim().orEmpty()
    return when (storySource) {
        TamixaConstants.STORY_SOURCE_LIBRARY -> {
            if (isFunStory(story)) {
                val focus = category.takeIf { it.isNotBlank() } ?: theme.takeIf { it.isNotBlank() } ?: "Just for fun"
                truncate(focus)
            } else if (theme.isNotBlank() && title.isNotBlank() && theme != title) {
                truncate(theme)
            } else if (category.isNotBlank()) {
                truncate(category)
            } else {
                null
            }
        }
        else -> {
            if (theme.isBlank()) null
            else if (title.isNotBlank() && theme == title) null
            else truncate(theme)
        }
    }
}
