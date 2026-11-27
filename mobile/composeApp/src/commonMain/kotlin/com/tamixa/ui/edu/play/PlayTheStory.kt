package com.tamixa.ui.edu.play

import com.tamixa.ui.edu.InteractiveChoice
import com.tamixa.ui.edu.InteractiveSegment
import com.tamixa.ui.edu.InteractiveStoryGraph
import com.tamixa.ui.edu.StoryCharacter
import com.tamixa.ui.edu.StoryEnding
import com.tamixa.ui.edu.StoryMoment
import com.tamixa.ui.edu.autoNextSegmentId
import com.tamixa.ui.edu.playableCharacters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/*
 * "Play the story" rules (docs/specs/play-the-story.md). Pure functions, so the player and tests share them.
 *
 * Facts are story-wide: a fact remembered while playing one character is seen in the other characters' stories.
 * A fact that was never set counts as false.
 */

/** What a child has done in one "Play the story" story, across all its characters. */
data class PlayProgress(
    val facts: Map<String, Boolean> = emptyMap(),
    val endingsFound: Set<String> = emptySet(),
    /** Moment id → characters whose view of that moment the child has heard. */
    val momentsSeen: Map<String, Set<String>> = emptyMap(),
)

private fun Map<String, Boolean>.matches(facts: Map<String, Boolean>): Boolean =
    all { (fact, value) -> (facts[fact] ?: false) == value }

/** The choice can be taken with these facts (its `requires` all match). */
fun InteractiveChoice.isAvailable(facts: Map<String, Boolean>): Boolean = requires.matches(facts)

/**
 * The scene's choices for these facts. If the facts rule out every choice (an authoring mistake), all of them are
 * offered rather than leaving the child stuck in front of a picture with nothing to tap.
 */
fun InteractiveSegment.availableChoices(facts: Map<String, Boolean>): List<InteractiveChoice> =
    choices.filter { it.isAvailable(facts) }.ifEmpty { choices }

/**
 * The scene that plays next by itself: the first branch whose facts match, otherwise the scene's own next scene.
 * Null when the scene asks for a choice or ends the story (also when a target scene doesn't exist).
 */
fun InteractiveSegment.nextSceneFor(facts: Map<String, Boolean>, graph: InteractiveStoryGraph): String? {
    if (choices.isNotEmpty()) return null
    branches.firstOrNull { b ->
        b.nextSegmentId.isNotBlank() && graph.segments.containsKey(b.nextSegmentId) && b.whenFacts.matches(facts)
    }?.let { return it.nextSegmentId }
    return autoNextSegmentId?.takeIf { graph.segments.containsKey(it) }
}

/**
 * After tapping [choice]: its facts are remembered. Facts that the other options of the same decision ([alternatives])
 * would have set are forgotten first, so a replay where the child picks differently never keeps the earlier pick
 * (e.g. "packed the kit" from a first listen while "left at once" was chosen this time).
 */
fun PlayProgress.afterChoice(choice: InteractiveChoice, alternatives: List<InteractiveChoice> = emptyList()): PlayProgress {
    val stale = alternatives.filter { it.id != choice.id }.flatMap { it.sets.keys }.toSet() - choice.sets.keys
    if (choice.sets.isEmpty() && stale.none { it in facts }) return this
    return copy(facts = (facts - stale) + choice.sets)
}

/** After hearing [scene] as [characterId]: its moment, ending and facts (if any) are recorded. */
fun PlayProgress.afterScene(characterId: String?, scene: InteractiveSegment): PlayProgress {
    var p = this
    if (scene.sets.isNotEmpty()) p = p.copy(facts = p.facts + scene.sets)
    val moment = scene.moment?.trim()?.takeIf { it.isNotEmpty() }
    if (moment != null && characterId != null) {
        p = p.copy(momentsSeen = p.momentsSeen + (moment to (p.momentsSeen[moment].orEmpty() + characterId)))
    }
    val ending = scene.ending?.trim()?.takeIf { it.isNotEmpty() }
    if (ending != null) p = p.copy(endingsFound = p.endingsFound + ending)
    return p
}

/** All endings of the story: the listed ones, or (none listed) every ending id used by a scene. */
val InteractiveStoryGraph.allEndings: List<StoryEnding>
    get() = endings.ifEmpty {
        segments.values.mapNotNull { it.ending?.trim()?.takeIf(String::isNotEmpty) }.distinct().map { StoryEnding(it, "") }
    }

/** The ending reached at [scene], or null. */
fun InteractiveStoryGraph.endingOf(scene: InteractiveSegment?): StoryEnding? {
    val id = scene?.ending?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return allEndings.firstOrNull { it.id == id } ?: StoryEnding(id, "")
}

/** One shared moment and the characters who see it (each has a scene for it). */
data class MomentViews(val moment: StoryMoment, val characters: List<StoryCharacter>)

/** Shared moments with at least two characters' views, in the order listed (unlisted ones after). */
fun InteractiveStoryGraph.momentViews(): List<MomentViews> {
    val playable = playableCharacters
    val ids = (moments.map { it.id } + segments.values.mapNotNull { it.moment?.trim()?.takeIf(String::isNotEmpty) })
        .distinct()
    return ids.mapNotNull { id ->
        val who = segments.values.filter { it.moment?.trim() == id }.mapNotNull { it.characterId }.toSet()
        val characters = playable.filter { it.id in who }
        if (characters.size < 2) return@mapNotNull null
        MomentViews(moments.firstOrNull { it.id == id } ?: StoryMoment(id, ""), characters)
    }
}

/**
 * Keeps each "Play the story" story's progress while the app runs, so choices made as one character are there when
 * the child plays another. (Saved on the server in phase 2.)
 */
class PlayProgressStore {
    private val state = MutableStateFlow<Map<Long, PlayProgress>>(emptyMap())
    val all: StateFlow<Map<Long, PlayProgress>> = state.asStateFlow()

    fun get(storyId: Long): PlayProgress = state.value[storyId] ?: PlayProgress()

    fun update(storyId: Long, change: (PlayProgress) -> PlayProgress) {
        state.update { it + (storyId to change(it[storyId] ?: PlayProgress())) }
    }

    /** "Start fresh": forget the story's facts, endings and moments. */
    fun reset(storyId: Long) {
        state.update { it - storyId }
    }
}
