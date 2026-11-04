package com.tamixa.ui.edu

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

private val graphJson = Json { ignoreUnknownKeys = true; isLenient = true }

@Serializable
data class InteractiveStoryGraph(
    val startSegmentId: String,
    val segments: Map<String, InteractiveSegment> = emptyMap(),
    val overlayStyle: String? = null,
    /** Point-of-view stories: shown before the child chooses a character (written in Admin). */
    val summary: String? = null,
    /** Point-of-view stories: who the child can play as; each has its own scenes (see [forCharacter]). */
    val characters: List<StoryCharacter> = emptyList(),
    /** Learning stories: shown with the stars at the end, e.g. "நீ ஏலியனுக்கு {count} விஷயங்கள் கற்றுக் கொடுத்தாய்!". */
    val reward: StoryReward? = null,
    /** Which Categories tile lists the story ([StoryFormat]); null = point-of-view (பார்வைக் கதைகள்). */
    val format: String? = null,
)

/** Where an interactive story is listed (written in Admin as the graph's `format`). */
object StoryFormat {
    /** பார்வைக் கதைகள்: the child picks a character and plays that character's story (the default). */
    const val POV = "pov"
    /** Tamixa உடன் கற்போம்: a short story where Tamixa teaches one small real-life skill (e.g. a bank slip). */
    const val LEARN_WITH_TAMIXA = "learn_with_tamixa"
}

/** True for a "Learn with Tamixa" story, read straight from the graph JSON (the library lists need no full parse). */
fun isLearnWithTamixaGraph(graph: JsonObject?): Boolean =
    (graph?.get("format") as? JsonPrimitive)?.contentOrNull?.trim() == StoryFormat.LEARN_WITH_TAMIXA

/** End-of-story reward for learning questions; `{count}` / `{total}` are replaced in [message]. */
@Serializable
data class StoryReward(val message: String = "")

/** Helper segments that are not story scenes: the "let's learn" explanation and a character's reply to an answer. */
object InteractiveSegmentKind {
    const val LEARN = "learn"
    const val REPLY = "reply"
    /** Tamixa's doubt after a scene (her voice) and the narrator's explanation of it. */
    const val DOUBT = "doubt"
    const val EXPLAIN = "explain"
    /** Tamixa's hint after the second wrong answer. */
    const val HINT = "hint"
    /** Teaching activity after a scene: Tamixa hands over to the child ("can you teach grandpa?") with an [StoryActivity]. */
    const val ACTIVITY = "activity"
    /** Tamixa's praise when the child has finished the activity. */
    const val PRAISE = "praise"
}

/** [StoryActivity.type] values the app can play; other types are skipped (the story just continues). */
object StoryActivityType {
    /** The child drags (or taps) answer cards into the boxes of a form, e.g. a bank withdrawal slip. */
    const val FILL_FORM = "fill_form"
}

/**
 * A hands-on task the child does to "teach" a story character, e.g. filling grandpa's bank withdrawal slip.
 * Every field has one right card; the other cards are distractors.
 */
@Serializable
data class StoryActivity(
    val type: String = StoryActivityType.FILL_FORM,
    /** Heading on the form, e.g. "பணம் எடுக்கும் படிவம்". */
    val title: String = "",
    val fields: List<ActivityField> = emptyList(),
    val cards: List<ActivityCard> = emptyList(),
    /** Tamixa's praise when every field is filled (an [InteractiveSegmentKind.PRAISE] segment). */
    val doneSegmentId: String? = null,
)

/** One box of the form: its [label] and the id of the card that belongs in it. */
@Serializable
data class ActivityField(
    val id: String,
    val label: String,
    val answer: String,
    /** Shown after the second wrong card dropped on this box. */
    val hint: String = "",
)

@Serializable
data class ActivityCard(val id: String, val label: String)

/** True when every field has a label and its answer is one of the cards (otherwise the activity is skipped). */
val StoryActivity.isPlayable: Boolean
    get() = type == StoryActivityType.FILL_FORM &&
        fields.isNotEmpty() &&
        fields.all { f -> f.label.isNotBlank() && cards.any { it.id == f.answer } }

/**
 * The teaching activity after [scene]: its handoff segment (Tamixa's "can you teach grandpa?" line, which holds the
 * activity), or null when the scene has none or it can't be played.
 */
fun InteractiveStoryGraph.activitySegmentOf(scene: InteractiveSegment?): InteractiveSegment? =
    scene?.activitySegmentId
        ?.let { segments[it] }
        ?.takeIf { it.kind == InteractiveSegmentKind.ACTIVITY && it.activity?.isPlayable == true }

/** Scenes with a playable teaching activity; each of their fields counts as one star. */
private val InteractiveStoryGraph.activityFieldCount: Int
    get() = segments.values.filter { it.kind == null }.sumOf { activitySegmentOf(it)?.activity?.fields?.size ?: 0 }

/** Key of one activity field in the stars record (activity fields and questions share it). */
fun activityStarKey(sceneId: String, fieldId: String): String = "$sceneId#$fieldId"

/** The scene that plays next by itself (no question), or null when this scene asks a question or ends the story. */
val InteractiveSegment.autoNextSegmentId: String?
    get() = nextSegmentId?.takeIf { it.isNotBlank() && choices.isEmpty() }

/**
 * A learning question: at least one answer is marked correct. The character replies to every answer; a wrong
 * answer asks again, a correct one continues the story.
 */
val InteractiveSegment.isLearningQuestion: Boolean get() = choices.any { it.correct == true }

/** Number of stars the story can give: learning questions plus teaching-activity fields. */
val InteractiveStoryGraph.learningQuestionCount: Int
    get() = segments.values.count { it.kind == null && it.isLearningQuestion } + activityFieldCount

/** A character the child can play as; its story starts at [startSegmentId] and uses its own scenes. */
@Serializable
data class StoryCharacter(
    val id: String,
    val name: String,
    val about: String = "",
    val imageUrl: String = "",
    val startSegmentId: String = "",
    /** Full-body cut-out (transparent background) for the companion's comic pop-up; falls back to [imageUrl]. */
    val popImageUrl: String = "",
    /** False for a story character the child talks to but can't play as (e.g. the alien who asks questions). */
    val playable: Boolean = true,
    /** Tamixa, the companion who pops up between scenes with doubts and gives hints (never played). */
    val companion: Boolean = false,
)

/** Characters offered on the story intro: playable, named, with a starting scene. */
val InteractiveStoryGraph.playableCharacters: List<StoryCharacter>
    get() = characters.filter {
        it.playable && !it.companion && it.name.isNotBlank() && segments.containsKey(it.startSegmentId)
    }

/** The story's companion (Tamixa), shown with her doubts and hints. */
val InteractiveStoryGraph.companion: StoryCharacter? get() = characters.firstOrNull { it.companion }

/** True when the child chooses a character before the story starts. */
val InteractiveStoryGraph.hasCharacters: Boolean
    get() = playableCharacters.isNotEmpty()

/** The character who asks this scene's question ([InteractiveSegment.askedBy]), shown on the question cards. */
fun InteractiveStoryGraph.askerOf(segment: InteractiveSegment?): StoryCharacter? =
    segment?.askedBy?.let { id -> characters.firstOrNull { it.id == id } }

/**
 * The story as [characterId] plays it: only that character's scenes, starting at its first scene, so the player,
 * choices and progress bar follow that character alone. Unknown or missing id → the first character (e.g. a story
 * opened from Home). Stories without characters are returned unchanged.
 */
fun InteractiveStoryGraph.forCharacter(characterId: String?): InteractiveStoryGraph {
    if (!hasCharacters) return this
    val playable = playableCharacters
    val character = playable.firstOrNull { it.id == characterId } ?: playable.first()
    // Includes the character's learn / reply helper segments (they carry the same characterId).
    val own = segments.filterValues { it.characterId == character.id }
    // Scenes not tagged with a character (hand-edited JSON) stay reachable rather than breaking the story.
    val scenes = if (own.containsKey(character.startSegmentId)) own else segments
    return copy(startSegmentId = character.startSegmentId, segments = scenes)
}

@Serializable
data class InteractiveSegment(
    val audioUrl: String,
    /** Point-of-view stories: the character whose story this scene belongs to. */
    val characterId: String? = null,
    /** [InteractiveSegmentKind.LEARN] / [InteractiveSegmentKind.REPLY] for helper segments; null for story scenes. */
    val kind: String? = null,
    /** "கற்றுக்கொள்ளலாம்" box before the question: a [InteractiveSegmentKind.LEARN] segment (text + narrator audio). */
    val learnSegmentId: String? = null,
    /** Button / line after the explanation, e.g. "இப்போது நீங்கள் ஏலியனுக்குச் சொல்லலாம்". */
    val answerPrompt: String? = null,
    /** Id of the character asking this scene's question (any character, playable or not). */
    val askedBy: String? = null,
    /** Scene without choices: plays [nextSegmentId] next by itself (null / blank = the story ends here). */
    val nextSegmentId: String? = null,
    /** Tamixa's doubt after this scene ([InteractiveSegmentKind.DOUBT]) and the narrator's answer ([InteractiveSegmentKind.EXPLAIN]). */
    val doubtSegmentId: String? = null,
    val explainSegmentId: String? = null,
    /** Learning question: Tamixa's hint after the second wrong answer ([InteractiveSegmentKind.HINT]). */
    val hintSegmentId: String? = null,
    /**
     * Scene that continues by itself: the teaching activity after it (after Tamixa's doubt, if any) — an
     * [InteractiveSegmentKind.ACTIVITY] segment.
     */
    val activitySegmentId: String? = null,
    /** On an [InteractiveSegmentKind.ACTIVITY] segment: the task; its [text] / [audioUrl] are Tamixa's handoff line. */
    val activity: StoryActivity? = null,
    /**
     * Picture-book playback: several pictures that follow the narration, each from [ScenePicture.at] of the clip.
     * Takes the place of the single [imageUrl] while the scene is narrated.
     */
    val pictures: List<ScenePicture> = emptyList(),
    /** Spoken narration for this node; matches segment TTS / what the player should show while audio plays. */
    val text: String = "",
    val choices: List<InteractiveChoice> = emptyList(),
    /** Picture shown with this segment's question (a `/api/v1/covers/interactive_images/...` proxy path). */
    val imageUrl: String? = null,
    /** Question shown in the popup; when absent it is the narration's last question sentence. */
    val question: String? = null,
)

private val sentenceEnd = Regex("""(?<=[.!?।])\s+""")

/** Question asked at the end of this segment, or null when the narration has none. */
fun InteractiveSegment.questionText(): String? {
    question?.trim()?.takeIf { it.isNotBlank() }?.let { return it }
    // Only the closing lines: an earlier rhetorical question isn't the one the child answers.
    return text.trim().split(sentenceEnd).takeLast(2).lastOrNull { it.trim().endsWith("?") }?.trim()
}

@Serializable
data class InteractiveChoice(
    val id: String,
    val label: String,
    /** Empty for a wrong answer of a learning question (the question is asked again). */
    val nextSegmentId: String = "",
    val skillDeltas: Map<String, Int>? = null,
    /** Learning questions: true for the right answer(s), false for wrong ones; null for ordinary story choices. */
    val correct: Boolean? = null,
    /** The character's spoken reply to this answer: a [InteractiveSegmentKind.REPLY] segment. */
    val replySegmentId: String? = null,
)

fun parseInteractiveStoryGraph(obj: JsonObject?): InteractiveStoryGraph? =
    obj?.let {
        runCatching {
            graphJson.decodeFromJsonElement(InteractiveStoryGraph.serializer(), it)
        }.getOrNull()
    }

/**
 * One picture of a picture-book scene: shown from [at] (0..1 of the scene's narration) until the next picture, with a
 * slow camera [motion] ([PictureMotion]; null = alternating by position).
 */
@Serializable
data class ScenePicture(
    val imageUrl: String,
    val at: Float = 0f,
    val motion: String? = null,
)

/** Slow camera moves for picture-book pictures (one continuous move per picture, paced by the narration). */
object PictureMotion {
    const val PUSH_IN = "push_in"
    const val PULL_OUT = "pull_out"
    const val DRIFT_LEFT = "drift_left"
    const val DRIFT_RIGHT = "drift_right"
    /** Default order when a picture names no motion, so consecutive pictures never move the same way. */
    val ALTERNATING = listOf(PUSH_IN, DRIFT_RIGHT, PULL_OUT, DRIFT_LEFT)
}

/**
 * Picture-book playback: the scene's pictures in narration order, each "filmed" with one slow, continuous camera move
 * while its part is narrated, crossfading to the next. A scene with only [InteractiveSegment.imageUrl] shows that
 * picture for the whole scene. Null when the scene has no picture (the player keeps the story cover).
 */
fun InteractiveSegment.pictureBookShots(resolveUrl: (String) -> String?): List<com.tamixa.network.NarrativeSceneVisual>? {
    val timed = pictures
        .mapNotNull { p -> p.imageUrl.trim().takeIf { it.isNotBlank() }?.let(resolveUrl)?.let { p to it } }
        .sortedBy { (p, _) -> p.at }
    if (timed.isNotEmpty()) {
        return timed.mapIndexed { i, (p, url) ->
            com.tamixa.network.NarrativeSceneVisual(
                sceneIndex = i,
                // The first picture shows from the start, whatever its "at" says, so the scene never opens on the cover.
                startProgress = if (i == 0) 0f else p.at.coerceIn(0f, 1f),
                illustrationUrl = url,
                movement = p.motion?.takeIf { it.isNotBlank() } ?: PictureMotion.ALTERNATING[i % PictureMotion.ALTERNATING.size],
            )
        }
    }
    val url = imageUrl?.trim()?.takeIf { it.isNotBlank() }?.let(resolveUrl) ?: return null
    return listOf(
        com.tamixa.network.NarrativeSceneVisual(sceneIndex = 0, startProgress = 0f, illustrationUrl = url, movement = PictureMotion.PUSH_IN),
    )
}
