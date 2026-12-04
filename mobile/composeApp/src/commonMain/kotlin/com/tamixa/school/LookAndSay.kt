package com.tamixa.school

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/*
 * Class 1 English → Look and Say: an illustrated scene with native word labels; tapping a label (or its speaker)
 * says the word. Scenes are data — a background picture plus items positioned in normalized coordinates — so more
 * scenes can be added without new UI. Phase 1: one playground scene, six words, pronunciation.
 */

/** A point in the scene picture, 0..1 from the left / top edge. */
data class NormalizedPoint(val x: Float, val y: Float)

/** A rectangle in the scene picture, 0..1 (for highlighting the object). */
data class NormalizedRect(val left: Float, val top: Float, val right: Float, val bottom: Float)

/** How the object moves when its word is played (used from Phase 2). */
enum class VocabularyAnimation { Glow, Sway, Rustle, Swing }

data class VocabularyItem(
    val id: String,
    val word: String,
    /** Centre of the word label in the picture. */
    val labelPosition: NormalizedPoint,
    /** The object's area in the picture. */
    val highlightRegion: NormalizedRect,
    val animation: VocabularyAnimation,
    /** Reserved for a recorded pronunciation file (composeResources path). Not played yet: all words use text-to-speech of [spokenText]. */
    val audioAsset: String? = null,
    val spokenText: String = word,
)

data class VocabularyScene(
    val sceneId: String,
    val title: String,
    val subtitle: String,
    /** Picture path inside composeResources. */
    val backgroundAsset: String,
    /** Width / height of the picture (kept exactly; never stretched). */
    val aspectRatio: Float,
    val items: List<VocabularyItem>,
)

object VocabularyScenes {
    private const val FOLDER = "files/learning/english/look_and_say"

    /** Playground: Sky, Kite, Tree, Swing, Bench, Tank (positions measured on playground.webp). */
    val playground = VocabularyScene(
        sceneId = "playground",
        title = "Look and Say",
        subtitle = "Explore and learn English words",
        backgroundAsset = "$FOLDER/playground.webp",
        aspectRatio = 1f,
        items = listOf(
            VocabularyItem("sky", "Sky", NormalizedPoint(0.60f, 0.07f), NormalizedRect(0.42f, 0f, 1f, 0.36f), VocabularyAnimation.Glow),
            VocabularyItem("kite", "Kite", NormalizedPoint(0.41f, 0.19f), NormalizedRect(0.14f, 0.06f, 0.31f, 0.25f), VocabularyAnimation.Sway),
            VocabularyItem("tree", "Tree", NormalizedPoint(0.17f, 0.47f), NormalizedRect(0f, 0.05f, 0.45f, 0.86f), VocabularyAnimation.Rustle),
            VocabularyItem("swing", "Swing", NormalizedPoint(0.47f, 0.51f), NormalizedRect(0.29f, 0.55f, 0.63f, 0.87f), VocabularyAnimation.Swing),
            VocabularyItem("tank", "Tank", NormalizedPoint(0.87f, 0.33f), NormalizedRect(0.77f, 0.37f, 0.96f, 0.72f), VocabularyAnimation.Glow),
            VocabularyItem("bench", "Bench", NormalizedPoint(0.81f, 0.72f), NormalizedRect(0.63f, 0.75f, 0.98f, 0.97f), VocabularyAnimation.Glow),
        ),
    )

    val all: List<VocabularyScene> = listOf(playground)
}

/**
 * Plays one word at a time: a new word stops the one playing (no overlapping audio) and the same word can be replayed.
 * Uses the platform [SpeechServices] narration (Android: TextToSpeech, en-IN when installed); with no speech service it
 * does nothing. No microphone is used.
 */
class VocabularyAudioPlayer(
    private val speech: SpeechServices?,
    private val scope: CoroutineScope,
    private val log: (String) -> Unit = {},
) {
    private val _playing = MutableStateFlow<String?>(null)
    /** Id of the item being pronounced now, or null. */
    val playing: StateFlow<String?> = _playing

    private var job: Job? = null

    val available: Boolean get() = speech != null

    fun play(item: VocabularyItem) {
        stop()
        val speech = speech ?: return log("Look and Say: no speech service for '${item.id}'")
        _playing.value = item.id
        job = scope.launch {
            try {
                val ok = speech.speak(item.spokenText)
                if (!ok) log("Look and Say: could not pronounce '${item.id}'")
            } finally {
                if (_playing.value == item.id) _playing.value = null
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        speech?.stopAll()
        _playing.value = null
    }
}
