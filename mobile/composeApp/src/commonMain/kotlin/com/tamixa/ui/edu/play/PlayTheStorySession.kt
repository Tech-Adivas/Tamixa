package com.tamixa.ui.edu.play

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.tamixa.ui.edu.InteractiveChoice
import com.tamixa.ui.edu.InteractiveSegment
import com.tamixa.ui.edu.InteractiveStoryGraph
import com.tamixa.ui.edu.StoryCharacter
import com.tamixa.ui.edu.autoNextSegmentId
import com.tamixa.ui.edu.isPlayTheStory
import com.tamixa.ui.edu.learningQuestionCount
import com.tamixa.ui.edu.parseInteractiveStoryGraph
import com.tamixa.ui.edu.playableCharacters
import com.tamixa.util.TamixaLog
import com.tamixa.player.AudioPrefetcher
import com.tamixa.player.GaplessQueuePlayback
import com.tamixa.player.NoAudioPrefetcher
import kotlinx.serialization.json.JsonObject
import org.koin.compose.getKoin
import org.koin.compose.koinInject

/**
 * The player's "Play the story" state for one run as one character: the transformation, the remembered facts (in
 * [PlayProgressStore], shared with the story's other characters) and the ending card. For other stories [isPlay] is
 * false and every call behaves like the regular interactive player.
 */
@Stable
class PlayTheStorySession internal constructor(
    private val storyId: Long?,
    /** The whole story (all characters), for endings, moments and "play as …". */
    val fullGraph: InteractiveStoryGraph?,
    /** The story as the chosen character plays it. */
    private val graph: InteractiveStoryGraph?,
    val character: StoryCharacter?,
    private val store: PlayProgressStore,
    /** "Play as me": the child's cartoon of [character], used instead of its pictures. */
    val myCartoon: PlayAsMeCartoon? = null,
    private val prefetcher: AudioPrefetcher = NoAudioPrefetcher,
    /** The platform player can play several scenes as one gapless queue (see [straightRun]). */
    val gaplessQueue: Boolean = false,
) {
    val isPlay: Boolean = graph?.isPlayTheStory == true

    /** Picture of the character (an image model for Coil): the child's cartoon, or null = the character's own. */
    val portraitOverride: Any? get() = myCartoon?.portrait

    /** The character thinking at a decision: the child's cartoon (thinking, else portrait), or null = their own. */
    val thinkingOverride: Any? get() = myCartoon?.let { it.thinking ?: it.portrait }

    /**
     * The "now you are …" transformation plays: always in "Play the story", and in point-of-view stories when the
     * child plays as their own cartoon ("Play as me").
     */
    val showsTransformation: Boolean = isPlay || myCartoon != null

    /** True until the "now you are …" transformation has finished; the scene audio waits for it. */
    var transformPending by mutableStateOf(true)
    var endingVisible by mutableStateOf(false)
    private var endingShownFor: String? = null

    val progress: PlayProgress get() = storyId?.let { store.all.value[it] } ?: PlayProgress()

    /** Holds the scene audio back while the transformation plays. */
    val holdsPlayback: Boolean get() = showsTransformation && transformPending

    /** Shows the doubt / companion pop-ups (never in "Play the story"). */
    val allowsCompanion: Boolean get() = !isPlay

    /** The scene that plays next by itself; "Play the story" scenes may branch on the remembered facts. */
    fun nextSceneOf(seg: InteractiveSegment): String? {
        val g = graph ?: return null
        return if (isPlay) seg.nextSceneFor(progress.facts, g) else seg.autoNextSegmentId?.takeIf { g.segments.containsKey(it) }
    }

    /**
     * Scenes that can play after [segmentId], nearest first: its choice and branch targets and its next scene, then
     * theirs, at most [max]. Used to download their audio while [segmentId] plays.
     */
    fun upcomingScenes(segmentId: String, max: Int = 3): List<String> {
        val g = graph ?: return emptyList()
        val found = LinkedHashSet<String>()
        var frontier = listOf(segmentId)
        while (frontier.isNotEmpty() && found.size < max) {
            val next = mutableListOf<String>()
            for (id in frontier) {
                val seg = g.segments[id] ?: continue
                val targets = seg.choices.map { it.nextSegmentId } + seg.branches.map { it.nextSegmentId } +
                    listOfNotNull(seg.autoNextSegmentId)
                for (t in targets) if (t != segmentId && g.segments.containsKey(t) && found.add(t)) next += t
            }
            frontier = next
        }
        return found.take(max)
    }

    /**
     * The scenes from [segmentId] to the story's end when they simply play one after another (a narrated story: no
     * choices, branches, pop-ups, activities or learning questions, and every scene has its audio), so the player can
     * take them as one queue and the narration flows on without a break. Null when the story is not like that, the
     * platform can't, or there is only one scene.
     */
    fun straightRun(segmentId: String): List<String>? {
        val g = graph ?: return null
        if (!gaplessQueue || g.learningQuestionCount > 0) return null
        val run = mutableListOf<String>()
        var id: String? = segmentId
        while (id != null) {
            if (id in run) return null
            val seg = g.segments[id] ?: return null
            val plain = seg.choices.isEmpty() && seg.branches.isEmpty() && seg.doubtSegmentId == null &&
                seg.activitySegmentId == null && seg.activity == null && seg.learnSegmentId == null && seg.audioUrl.isNotBlank()
            if (!plain) return null
            run += id
            id = seg.autoNextSegmentId?.takeIf { g.segments.containsKey(it) }
        }
        return run.takeIf { it.size > 1 }
    }

    /** Starts downloading the audio of the scenes after [segmentId]; [resolveUrl] makes a stored URL playable. */
    fun prefetchAfter(segmentId: String, resolveUrl: (String) -> String) {
        val g = graph ?: return
        val urls = upcomingScenes(segmentId).mapNotNull { id -> g.segments[id]?.audioUrl?.trim()?.takeIf { it.isNotEmpty() } }
            .map(resolveUrl)
        if (urls.isNotEmpty()) prefetcher.prefetch(urls)
    }

    /** The choices the remembered facts allow (all choices for other stories). */
    fun choicesOf(seg: InteractiveSegment?): List<InteractiveChoice>? =
        if (isPlay) seg?.availableChoices(progress.facts) else seg?.choices

    /** The scene was heard: remember its shared moment and ending. */
    fun sceneHeard(seg: InteractiveSegment?) {
        val id = storyId ?: return
        if (!isPlay || seg == null) return
        store.update(id) { it.afterScene(character?.id, seg) }
    }

    /** The child tapped [choice] after [seg]: the scene is heard and the choice's facts are remembered. */
    fun choiceMade(seg: InteractiveSegment?, segmentId: String, choice: InteractiveChoice) {
        val id = storyId ?: return
        if (!isPlay) return
        sceneHeard(seg)
        store.update(id) { it.afterChoice(choice, seg?.choices.orEmpty()) }
        TamixaLog.i("PlayTheStory", "choice seg=$segmentId choice=${choice.id} sets=${choice.sets.keys}")
    }

    /**
     * At the end of [segmentId] with nothing to play next: opens the ending card (once per scene). Returns true when
     * it did, so the player pauses.
     */
    fun reachedEnd(segmentId: String, seg: InteractiveSegment): Boolean {
        if (!isPlay || endingShownFor == segmentId || nextSceneOf(seg) != null) return false
        endingShownFor = segmentId
        sceneHeard(seg)
        endingVisible = true
        return true
    }
}

/**
 * The player's "Play the story" layers: the decision picture (while choices are open), the ending card and the
 * transformation. Returns true when the decision picture shows the choices, so the player must not show its own
 * choice cards. With no usable tap areas (not drawn in Admin yet, or the picture failed) it returns false and the
 * regular choice cards are shown, so the child is never stuck.
 */
@Composable
fun PlayTheStoryOverlays(
    session: PlayTheStorySession,
    segmentId: String?,
    currentSegment: InteractiveSegment?,
    choicesOpen: Boolean,
    choices: List<InteractiveChoice>?,
    pictureUrl: String?,
    apiBaseUrl: String?,
    onChoice: (InteractiveChoice) -> Unit,
    /** Play again as [characterId] (null = the same character). */
    onPlayAs: (characterId: String?) -> Unit,
    onDone: () -> Unit,
): Boolean {
    if (!session.isPlay) {
        // Point-of-view story played "as me": only the transformation into the child's cartoon of the character.
        val character = session.character
        if (session.showsTransformation && session.transformPending && character != null) {
            TransformationOverlay(
                character = character,
                apiBaseUrl = apiBaseUrl,
                pictureOverride = session.portraitOverride,
                onDone = { session.transformPending = false },
            )
        }
        return false
    }
    // Option pictures are fetched while the scene is narrated, so the cards open with their pictures.
    LaunchedEffect(segmentId, apiBaseUrl) {
        val thinking = listOfNotNull(session.character?.poses?.get("thinking"), session.character?.imageUrl)
        (thinking + currentSegment?.choices?.mapNotNull { it.imageUrl }.orEmpty())
            .mapNotNull { it.trim().takeIf(String::isNotEmpty) }.forEach { raw ->
            com.tamixa.ui.components.prefetchStoryCover(apiBaseUrl?.let { com.tamixa.network.ApiConfig.resolveCoverUrl(it, raw) } ?: raw)
        }
    }
    var pictureFailed by remember(segmentId) { mutableStateOf(false) }
    val thought = currentSegment?.thought?.takeIf { it.isNotBlank() } ?: currentSegment?.question
    // Tap areas drawn in the scene picture (and no option pictures): the child taps the object in the picture.
    // Everything else uses the decision dialog (option pictures, or illustrated placeholders until they're made).
    val tapInPicture = choicesOpen && !choices.isNullOrEmpty() && !choices.allHaveImages() && pictureUrl != null &&
        !pictureFailed && choices.allHaveTapAreas()
    val optionCards = choicesOpen && !choices.isNullOrEmpty() && !tapInPicture
    if (optionCards) {
        DecisionCards(
            choices = choices!!,
            onChoice = onChoice,
            thought = thought,
            thinker = session.character,
            thinkerOverride = session.thinkingOverride,
            apiBaseUrl = apiBaseUrl,
        )
    } else if (tapInPicture) {
        DecisionPicture(
            imageUrl = pictureUrl!!,
            choices = choices!!,
            onChoice = onChoice,
            thought = thought,
            thinker = session.character,
            thinkerOverride = session.portraitOverride,
            apiBaseUrl = apiBaseUrl,
            onImageFailed = {
                TamixaLog.w("PlayTheStory", "decision picture failed seg=$segmentId")
                pictureFailed = true
            },
        )
    }
    val full = session.fullGraph
    if (session.endingVisible && full != null) {
        val endings = full.allEndings
        val progress = session.progress
        PlayEndingCard(
            ending = full.endingOf(currentSegment),
            endingsFound = progress.endingsFound.count { found -> endings.any { it.id == found } },
            endingsTotal = endings.size,
            moments = full.momentViews(),
            progress = progress,
            currentCharacterId = session.character?.id,
            otherCharacters = full.playableCharacters.filter { it.id != session.character?.id },
            onPlayAs = { session.endingVisible = false; onPlayAs(it) },
            onPlayAgain = { session.endingVisible = false; onPlayAs(session.character?.id) },
            onDone = { session.endingVisible = false; onDone() },
        )
    }
    val character = session.character
    if (session.transformPending && character != null) {
        TransformationOverlay(
            character = character,
            apiBaseUrl = apiBaseUrl,
            pictureOverride = session.portraitOverride,
            onDone = { session.transformPending = false },
        )
    } else if (session.transformPending) {
        // No character to turn into (e.g. a story without characters): don't hold the narration back.
        LaunchedEffect(Unit) { session.transformPending = false }
    }
    return optionCards || tapInPicture
}

@Composable
fun rememberPlayTheStorySession(
    storyId: Long?,
    storyGraphJson: JsonObject?,
    characterGraph: InteractiveStoryGraph?,
    characterId: String?,
    /** "Play as me": use the child's cartoon of the character (when one was made in this app run). */
    asMe: Boolean = false,
): PlayTheStorySession {
    val store: PlayProgressStore = koinInject()
    val myCartoons: PlayAsMeStore = koinInject()
    // Bound on Android only (ExoPlayer disk cache); other platforms skip pre-loading.
    val koin = getKoin()
    val prefetcher = remember(koin) { koin.getOrNull<AudioPrefetcher>() ?: NoAudioPrefetcher }
    val gaplessQueue = remember(koin) { koin.getOrNull<GaplessQueuePlayback>() != null }
    return remember(storyId, storyGraphJson, characterGraph, characterId, asMe) {
        val full = parseInteractiveStoryGraph(storyGraphJson)
        val character = full?.playableCharacters?.let { all -> all.firstOrNull { it.id == characterId } ?: all.firstOrNull() }
        val cartoon = if (asMe && storyId != null && character != null) myCartoons.get(storyId, character.id) else null
        PlayTheStorySession(storyId, full, characterGraph, character, store, cartoon, prefetcher, gaplessQueue)
    }
}
