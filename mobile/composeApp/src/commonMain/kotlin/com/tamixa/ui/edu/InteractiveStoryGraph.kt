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
    /** Play the story: facts a choice can remember (story-wide, shared by all characters). */
    val facts: List<StoryFact> = emptyList(),
    /** Play the story: events seen by several characters, each from their own side (Rashomon). */
    val moments: List<StoryMoment> = emptyList(),
    /** Play the story: the endings a child can find. */
    val endings: List<StoryEnding> = emptyList(),
    /** Play the story: [StoryStyle.RASHOMON] lists it under மாற்றி யோசி instead of the decision stories. */
    val storyStyle: String? = null,
)

@Serializable
data class StoryFact(val id: String, val label: String = "")

@Serializable
data class StoryMoment(val id: String, val title: String = "")

@Serializable
data class StoryEnding(val id: String, val title: String = "")

/** Where an interactive story is listed (written in Admin as the graph's `format`). */
object StoryFormat {
    /** பார்வைக் கதைகள்: the child picks a character and plays that character's story (the default). */
    const val POV = "pov"
    /** Tamixa உடன் கற்போம்: a short story where Tamixa teaches one small real-life skill (e.g. a bank slip). */
    const val LEARN_WITH_TAMIXA = "learn_with_tamixa"
    /**
     * Play the story: the child becomes a character and decides by tapping things in the scene picture (no question,
     * no hint, no companion); choices are remembered and change other characters' stories too.
     */
    const val PLAY_THE_STORY = "play_the_story"
}

/** Kind of Play the story story (written in the graph as `storyStyle`); absent = decision story. */
object StoryStyle {
    /** மாற்றி யோசி: one event told by several characters, no choices; the truth opens after every version. */
    const val RASHOMON = "rashomon"
    /** திரையாட்டம் stories (a separate கதைக்களம் category; its kind of story is still to be defined). */
    const val THIRAIYATTAM = "thiraiyattam"
    /** கதை கேளு: Tamixa's storyteller stories, told straight through after the sung opening chant. */
    const val KATHAI_KELU = "kathai_kelu"
}

private fun graphFormat(graph: JsonObject?): String? = (graph?.get("format") as? JsonPrimitive)?.contentOrNull?.trim()

/** True for a "Learn with Tamixa" story, read straight from the graph JSON (the library lists need no full parse). */
fun isLearnWithTamixaGraph(graph: JsonObject?): Boolean = graphFormat(graph) == StoryFormat.LEARN_WITH_TAMIXA

/** True for a "Play the story" story, read straight from the graph JSON. */
fun isPlayTheStoryGraph(graph: JsonObject?): Boolean = graphFormat(graph) == StoryFormat.PLAY_THE_STORY

val InteractiveStoryGraph.isPlayTheStory: Boolean get() = format?.trim() == StoryFormat.PLAY_THE_STORY

/** True for a Play the story story told Rashomon-style (several versions of one event, no choices). */
fun isRashomonGraph(graph: JsonObject?): Boolean =
    isPlayTheStoryGraph(graph) && (graph?.get("storyStyle") as? JsonPrimitive)?.contentOrNull?.trim() == StoryStyle.RASHOMON

/** True for a Play the story story listed under திரையாட்டம். */
fun isThiraiyattamGraph(graph: JsonObject?): Boolean =
    isPlayTheStoryGraph(graph) && (graph?.get("storyStyle") as? JsonPrimitive)?.contentOrNull?.trim() == StoryStyle.THIRAIYATTAM

/** True for a Play the story story listed under கதை கேளு (storyteller stories). */
fun isKathaiKeluGraph(graph: JsonObject?): Boolean =
    isPlayTheStoryGraph(graph) && (graph?.get("storyStyle") as? JsonPrimitive)?.contentOrNull?.trim() == StoryStyle.KATHAI_KELU

/** The story's genre key set in Admin (e.g. "magic"), or null; used for கதை கேளு stories (2026-12-01). */
fun storyGenreOf(graph: JsonObject?): String? =
    (graph?.get("genre") as? JsonPrimitive)?.contentOrNull?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

val InteractiveStoryGraph.isRashomon: Boolean get() = isPlayTheStory && storyStyle?.trim() == StoryStyle.RASHOMON

/** Learn with Tamixa lessons start from the first scene every time they are opened, with all activities again. */
val InteractiveStoryGraph.isLearnWithTamixa: Boolean get() = format?.trim() == StoryFormat.LEARN_WITH_TAMIXA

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
    /** Tamixa's encouragement after a wrong try in an activity. */
    const val RETRY = "retry"
    /** Optional closing line after an activity's praise. */
    const val COMPLETION = "completion"
}

/**
 * [StoryActivity.type] values. Each type is one reusable game registered in
 * [com.tamixa.ui.edu.activity.ActivityRegistry]; types the app doesn't know are skipped (the story just continues).
 */
object StoryActivityType {
    /** The child drags (or taps) answer cards into the boxes of a form, e.g. a bank withdrawal slip. */
    const val FILL_FORM = "fill_form"
    const val HIDDEN_OBJECT = "hidden_object"
    const val DRAG_AND_DROP = "drag_and_drop"
    const val PATH_BUILDING = "path_building"
    const val MAZE = "maze"
    const val COLOR_MATCHING = "color_matching"
    const val SHAPE_MATCHING = "shape_matching"
    const val JIGSAW_PUZZLE = "jigsaw_puzzle"
    const val MEMORY_GAME = "memory_game"
    const val OBJECT_MATCHING = "object_matching"
    const val COUNTING = "counting"
    const val LOGIC_PUZZLE = "logic_puzzle"
    const val CHOICE = "choice"
    /** Type a word into a (pretend) library catalogue and pick the right book from the results. */
    const val CATALOGUE_SEARCH = "catalogue_search"
    /** Tap the right area on a room plan seen from above (e.g. a library shelf). */
    const val FLOOR_PLAN = "floor_plan"
    /** Tap the right day on one month of a calendar (e.g. a return date). */
    const val CALENDAR_DATE = "calendar_date"
}

/**
 * An activity (game) the child plays to help a story character, between two narration segments: Tamixa introduces
 * it (the activity segment's text and audio), the game of [type] runs with its own [config], and Tamixa reacts.
 * The story player knows nothing about individual games: it only opens the activity and waits for it to finish.
 *
 * `fill_form` keeps its settings in [fields] / [cards] (the first activity type); every other type reads [config].
 */
@Serializable
data class StoryActivity(
    val type: String = StoryActivityType.FILL_FORM,
    /** Heading shown with the game, e.g. "பணம் எடுக்கும் படிவம்". */
    val title: String = "",
    val fields: List<ActivityField> = emptyList(),
    val cards: List<ActivityCard> = emptyList(),
    /** Tamixa's praise when the activity is solved (an [InteractiveSegmentKind.PRAISE] segment). */
    val doneSegmentId: String? = null,
    /** What to do, shown above the game (e.g. "தங்கச் சாவியைத் தொடு"); empty = the game's default line. */
    val instructions: String = "",
    /** Label of the button that starts the game after Tamixa's introduction; empty = default. */
    val startLabel: String = "",
    /** False = the child may skip it (a skip button appears once [maxTries] wrong tries are reached). */
    val required: Boolean = true,
    /** Wrong tries before the skip button (optional activities) shows; 0 = never. */
    val maxTries: Int = 0,
    /** The game's main picture (hidden object scene, jigsaw picture, coloring backdrop…), when its type uses one. */
    val imageUrl: String? = null,
    /** Settings of this game type (see each game in the activity registry). */
    val config: kotlinx.serialization.json.JsonObject? = null,
    /** Tamixa's encouragement after a wrong try (an [InteractiveSegmentKind.RETRY] segment, her voice). */
    val retrySegmentId: String? = null,
    /** Optional line after the praise, before the story continues (an [InteractiveSegmentKind.COMPLETION] segment). */
    val completionSegmentId: String? = null,
    /** False hides Tamixa's pop-up (her lines still play). */
    val showTamixa: Boolean = true,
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

/** True when a registered game can play this activity with its settings (otherwise the story skips it). */
val StoryActivity.isPlayable: Boolean
    get() = com.tamixa.ui.edu.activity.ActivityRegistry.isPlayable(this)

/** Stars the activity can give: one per form box for `fill_form`, otherwise one. */
val StoryActivity.starCount: Int
    get() = if (type == StoryActivityType.FILL_FORM) fields.size else 1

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
    get() = segments.values.filter { it.kind == null }.sumOf { activitySegmentOf(it)?.activity?.starCount ?: 0 }

/**
 * The scene to start at when the story is opened again: the saved [savedSegmentId] when it is a story scene of this
 * (character's) graph and the story wasn't finished; otherwise the start.
 */
fun InteractiveStoryGraph.resumeSegmentId(savedSegmentId: String?, completed: Boolean): String {
    val saved = savedSegmentId?.takeIf { !completed && it.isNotBlank() } ?: return startSegmentId
    return saved.takeIf { segments[it]?.kind == null && segments.containsKey(it) } ?: startSegmentId
}

/**
 * Scenes heard before [segmentId] when the story was resumed there: the path from the start through scenes that
 * continue by themselves or by answers, stopping at [segmentId] (empty when it can't be found).
 */
fun InteractiveStoryGraph.scenesBefore(segmentId: String): List<String> {
    if (segmentId == startSegmentId) return emptyList()
    // Breadth-first from the start; first path found is used (a resumed story shows close-enough progress).
    val previous = HashMap<String, String>()
    val queue = ArrayDeque(listOf(startSegmentId))
    val seen = HashSet<String>(listOf(startSegmentId))
    while (queue.isNotEmpty()) {
        val id = queue.removeFirst()
        val seg = segments[id] ?: continue
        val next = seg.choices.map { it.nextSegmentId } + seg.branches.map { it.nextSegmentId } +
            listOfNotNull(seg.autoNextSegmentId)
        for (n in next) {
            if (n.isBlank() || !seen.add(n) || !segments.containsKey(n)) continue
            previous[n] = id
            if (n == segmentId) {
                val path = ArrayList<String>()
                var at: String? = id
                while (at != null) { path.add(0, at); at = previous[at] }
                return path
            }
            queue.addLast(n)
        }
    }
    return emptyList()
}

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
    /**
     * Companion poses for living-character scenes: pose name → picture (see
     * [com.tamixa.ui.edu.companion.CompanionPose]). Empty = the pop-up picture for every pose.
     */
    val poses: Map<String, String> = emptyMap(),
    /** Play the story: the narrator's "now you are …" line while the child turns into this character. */
    val transformText: String = "",
    val transformAudioUrl: String = "",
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
    /**
     * Play the story, scene that continues by itself: the first branch whose facts match picks the next scene;
     * none matches → [nextSegmentId].
     */
    val branches: List<SceneBranch> = emptyList(),
    /** Play the story: this scene is this character's view of a shared [StoryMoment] (its id). */
    val moment: String? = null,
    /** Play the story: this scene is an ending ([StoryEnding] id). */
    val ending: String? = null,
    /**
     * Play the story: facts remembered once this scene is heard (no tap needed). Rashomon stories use it to mark a
     * character's version as heard, so a later scene's [branches] can open the truth only after every version.
     */
    val sets: Map<String, Boolean> = emptyMap(),
    /**
     * Play the story, decision scene: the character's inner thought in their own words ("shall I go and search for
     * the rain bell?"), shown in a thought bubble with the options. Falls back to [question].
     */
    val thought: String? = null,
)

/** Play the story: go to [nextSegmentId] when every fact in [whenFacts] has the given value. */
@Serializable
data class SceneBranch(
    @kotlinx.serialization.SerialName("when")
    val whenFacts: Map<String, Boolean> = emptyMap(),
    val nextSegmentId: String = "",
)

/** Play the story: where a choice's object is in the decision picture, as fractions (0..1) of its size. */
@Serializable
data class TapArea(val x: Float = 0f, val y: Float = 0f, val w: Float = 0f, val h: Float = 0f) {
    val isValid: Boolean get() = w > 0f && h > 0f && x >= 0f && y >= 0f && x + w <= 1.001f && y + h <= 1.001f
}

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
    /** Play the story: the object to tap in the scene picture ([label] is then only read by screen readers). */
    val area: TapArea? = null,
    /** Play the story: this option's own picture (a small cover card the child taps); see `DecisionCards`. */
    val imageUrl: String? = null,
    /** Play the story: facts this choice remembers (true / false), for this and the other characters' stories. */
    val sets: Map<String, Boolean> = emptyMap(),
    /** Play the story: shown only when these facts have these values. */
    val requires: Map<String, Boolean> = emptyMap(),
)

fun parseInteractiveStoryGraph(obj: JsonObject?): InteractiveStoryGraph? =
    obj?.let {
        runCatching {
            graphJson.decodeFromJsonElement(InteractiveStoryGraph.serializer(), it).withoutRashomonChoices()
        }.getOrNull()
    }

/**
 * எதிர் புதிர் (Rashomon) stories never ask the child to decide: decisions belong to சொல்லியடி. Any choices left in
 * a Rashomon graph (an authoring mistake) are dropped, so its scenes simply play on.
 */
internal fun InteractiveStoryGraph.withoutRashomonChoices(): InteractiveStoryGraph =
    if (!isRashomon || segments.values.none { it.choices.isNotEmpty() }) this
    else copy(segments = segments.mapValues { (_, s) -> if (s.choices.isEmpty()) s else s.copy(choices = emptyList()) })

/**
 * One picture of a picture-book scene: shown from [at] (0..1 of the scene's narration) until the next picture, with a
 * slow camera [motion] ([PictureMotion]; null = alternating by position). [videoUrl]: optional moving clip made from the
 * picture, played over it.
 */
@Serializable
data class ScenePicture(
    val imageUrl: String,
    val at: Float = 0f,
    val motion: String? = null,
    val videoUrl: String? = null,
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
                videoUrl = p.videoUrl?.trim()?.takeIf { it.isNotBlank() }?.let(resolveUrl),
            )
        }
    }
    val url = imageUrl?.trim()?.takeIf { it.isNotBlank() }?.let(resolveUrl) ?: return null
    return listOf(
        com.tamixa.network.NarrativeSceneVisual(sceneIndex = 0, startProgress = 0f, illustrationUrl = url, movement = PictureMotion.PUSH_IN),
    )
}
