package com.tamixa.ui.edu.activity

import androidx.compose.runtime.Composable
import com.tamixa.ui.edu.FillFormGame
import com.tamixa.ui.edu.StoryActivity
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json

/**
 * One reusable activity (game) type. A story never knows which game it runs: it hands the activity to the registry
 * and waits for [ActivityCallbacks.onSolved]. Adding a game = implement this once and add it to [ActivityRegistry];
 * Admin can then use it in any story.
 */
interface ActivityGame {
    /** The [StoryActivity.type] this game plays, e.g. "hidden_object". */
    val type: String

    /** True when [activity] has everything this game needs; otherwise the story skips the activity. */
    fun isPlayable(activity: StoryActivity): Boolean

    /** Instruction shown above the game when Admin wrote none. */
    fun defaultInstruction(): String

    /**
     * The game itself, filling the space it is given. Calls [ActivityCallbacks.onWrongTry] for every wrong try (Tamixa
     * encourages) and [ActivityCallbacks.onSolved] exactly once when the child has solved it.
     */
    @Composable
    fun Play(activity: StoryActivity, apiBaseUrl: String?, callbacks: ActivityCallbacks)
}

/**
 * What a game reports back. [onSolved]'s stars: the game's own first-try items (e.g. form boxes), or null to let the
 * activity give one star when it was solved without a wrong try.
 */
class ActivityCallbacks(
    val onWrongTry: () -> Unit,
    val onSolved: (stars: Set<String>?) -> Unit,
)

object ActivityRegistry {
    private val games: Map<String, ActivityGame> by lazy {
        listOf<ActivityGame>(
            FillFormGame,
        ).associateBy { it.type }
    }

    /** The game for [type], or null when this app version doesn't have it. */
    fun game(type: String): ActivityGame? = games[type.trim()]

    /** Activity types this app can play (Admin offers the same list). */
    val types: Set<String> get() = games.keys

    fun isPlayable(activity: StoryActivity): Boolean =
        game(activity.type)?.let { runCatching { it.isPlayable(activity) }.getOrDefault(false) } == true
}

private val configJson = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }

/** This activity's [StoryActivity.config] read as [strategy]'s type; null when missing or malformed. */
fun <T> StoryActivity.configAs(strategy: DeserializationStrategy<T>): T? =
    config?.let { runCatching { configJson.decodeFromJsonElement(strategy, it) }.getOrNull() }
