package com.tamixa.ui.edu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.tamixa.platform.PlayClip
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What happened when a card was put into a box. */
enum class FormDrop { CORRECT, WRONG, IGNORED }

/**
 * Progress of one form activity: which boxes are filled, wrong tries per box, and which boxes were right on the
 * first try (one star each). Kept apart from the UI so it can be unit-tested.
 */
class FormActivityState(val activity: StoryActivity) {
    /** Box id → the card in it (only right cards stay in a box). */
    var filled by mutableStateOf(mapOf<String, String>())
        private set
    private var wrongTries by mutableStateOf(mapOf<String, Int>())

    /** Cards still to place, in the order Admin wrote them. */
    val trayCards: List<ActivityCard> get() = activity.cards.filter { it.id !in filled.values }
    val isComplete: Boolean get() = activity.fields.all { it.id in filled }
    val firstTryFields: Set<String>
        get() = activity.fields.filter { it.id in filled && (wrongTries[it.id] ?: 0) == 0 }.map { it.id }.toSet()

    /** Puts card [cardId] into box [fieldId]; a wrong card bounces back to the tray. */
    fun drop(fieldId: String, cardId: String): FormDrop {
        val field = activity.fields.firstOrNull { it.id == fieldId } ?: return FormDrop.IGNORED
        if (fieldId in filled || cardId in filled.values || activity.cards.none { it.id == cardId }) return FormDrop.IGNORED
        return if (field.answer == cardId) {
            filled = filled + (fieldId to cardId)
            FormDrop.CORRECT
        } else {
            wrongTries = wrongTries + (fieldId to (wrongTries[fieldId] ?: 0) + 1)
            FormDrop.WRONG
        }
    }

    /** The box's hint, once two wrong cards have been put into it. */
    fun hintFor(fieldId: String): String? =
        activity.fields.firstOrNull { it.id == fieldId }?.hint?.trim()
            ?.takeIf { it.isNotBlank() && (wrongTries[fieldId] ?: 0) >= 2 }
}

private enum class TeachStage { HANDOFF, FORM, DONE }

/**
 * Teaching activity between two scenes: Tamixa hands over ("now I understand — can you teach grandpa?"), the child
 * fills the form by dragging cards into its boxes (or tapping a card, then a box), Tamixa praises, and [onDone]
 * continues the story with the boxes filled right on the first try.
 */
@Composable
fun InteractiveTeachActivity(
    handoff: CompanionLine,
    activity: StoryActivity,
    praise: CompanionLine?,
    apiBaseUrl: String?,
    onDone: (firstTryFields: Set<String>) -> Unit,
) {
    val state = remember(activity) { FormActivityState(activity) }
    var stage by remember(activity) { mutableStateOf(TeachStage.HANDOFF) }
    LaunchedEffect(state.isComplete) {
        if (state.isComplete && stage == TeachStage.FORM) {
            delay(700) // let the last card settle in its box
            stage = TeachStage.DONE
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
    ) {
        when (stage) {
            TeachStage.HANDOFF -> {
                PlayClip(handoff.audioUrl)
                CompanionSays(
                    line = handoff,
                    apiBaseUrl = apiBaseUrl,
                    buttonLabel = Strings.interactiveTeachStart(),
                    onButton = { stage = TeachStage.FORM },
                )
            }
            TeachStage.FORM -> FormBoard(state = state, companion = handoff.speaker, apiBaseUrl = apiBaseUrl)
            TeachStage.DONE -> {
                val line = praise ?: CompanionLine(Strings.interactiveTeachDefaultPraise(), null, handoff.speaker)
                PlayClip(line.audioUrl)
                CompanionSays(
                    line = line,
                    apiBaseUrl = apiBaseUrl,
                    buttonLabel = Strings.interactiveDoubtContinue(),
                    onButton = { onDone(state.firstTryFields) },
                )
            }
        }
    }
}

/** Tamixa pops up with a speech cloud and one button (handoff and praise). */
@Composable
private fun CompanionSays(line: CompanionLine, apiBaseUrl: String?, buttonLabel: String, onButton: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
    ) {
        ComicSpeechCloud(text = line.text, speaker = line.speaker?.name)
        Row(verticalAlignment = Alignment.Bottom) {
            val popUrl = remember(line.speaker, apiBaseUrl) { line.speaker?.popUrl(apiBaseUrl) }
            if (popUrl != null) {
                var failed by remember(popUrl) { mutableStateOf(false) }
                if (!failed) {
                    coil3.compose.SubcomposeAsyncImage(
                        model = popUrl,
                        contentDescription = line.speaker?.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth(0.42f).aspectRatio(0.69f),
                        onError = { failed = true },
                    )
                }
            }
            Box(modifier = Modifier.weight(1f).padding(start = 8.dp, bottom = 8.dp)) {
                Button(
                    onClick = onButton,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TamixaColors.yellow, contentColor = InkColor),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) {
                    Text(
                        text = buttonLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

private val InkColor = Color(0xFF1E1A17)
private val PaperColor = Color(0xFFFFF8E7)
private val WrongColor = Color(0xFFE5533D)

/** The form (boxes to fill) above the tray of answer cards. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormBoard(state: FormActivityState, companion: StoryCharacter?, apiBaseUrl: String?) {
    val activity = state.activity
    /** Where each box is on screen, so a dropped card can find the box under it. */
    val boxBounds = remember(activity) { mutableStateMapOf<String, Rect>() }
    var hoveredField by remember(activity) { mutableStateOf<String?>(null) }
    /** Tap-to-place: the card picked up by a tap (the next tapped box gets it). */
    var selectedCard by remember(activity) { mutableStateOf<String?>(null) }
    var wrongField by remember(activity) { mutableStateOf<String?>(null) }
    LaunchedEffect(wrongField) {
        if (wrongField != null) {
            delay(900)
            wrongField = null
        }
    }
    // A new order each time, so the child reads the cards instead of remembering positions.
    val trayOrder = remember(activity) { activity.cards.map { it.id }.shuffled() }
    val place: (String, String) -> FormDrop = { fieldId, cardId ->
        state.drop(fieldId, cardId).also { result ->
            if (result == FormDrop.WRONG) wrongField = fieldId
            if (result != FormDrop.IGNORED) selectedCard = null
            com.tamixa.util.TamixaLog.i("InteractivePlayer", "activity drop field=$fieldId card=$cardId result=$result")
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        companion?.let { CharacterBadge(it, apiBaseUrl) }
        Text(
            text = Strings.interactiveTeachInstruction(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
        )
        // The paper form.
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = PaperColor,
            border = BorderStroke(3.dp, InkColor),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (activity.title.isNotBlank()) {
                    Text(
                        text = activity.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                activity.fields.forEach { field ->
                    val cardInBox = state.filled[field.id]?.let { id -> activity.cards.firstOrNull { it.id == id } }
                    val borderColor = when {
                        cardInBox != null -> TamixaColors.mintGreen
                        wrongField == field.id -> WrongColor
                        hoveredField == field.id || selectedCard != null -> TamixaColors.warmOrange
                        else -> InkColor.copy(alpha = 0.45f)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = field.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = InkColor,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .onGloballyPositioned { boxBounds[field.id] = it.boundsInRoot() }
                                .background(
                                    if (cardInBox != null) TamixaColors.mintGreen.copy(alpha = 0.18f) else Color.White,
                                    RoundedCornerShape(12.dp),
                                )
                                .border(BorderStroke(2.5.dp, borderColor), RoundedCornerShape(12.dp))
                                .clickable(enabled = cardInBox == null && selectedCard != null) {
                                    selectedCard?.let { place(field.id, it) }
                                }
                                .semantics { contentDescription = field.label }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (cardInBox != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = TamixaColors.mintGreen,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Text(
                                        text = cardInBox.label,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = InkColor,
                                        modifier = Modifier.padding(start = 8.dp),
                                    )
                                }
                            } else if (wrongField == field.id) {
                                Text(
                                    text = Strings.interactiveTeachWrong(),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = WrongColor,
                                )
                            }
                        }
                        state.hintFor(field.id)?.takeIf { cardInBox == null }?.let { hint ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.Lightbulb,
                                    contentDescription = null,
                                    tint = TamixaColors.warmOrange,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = hint,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = InkColor,
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        // The tray: cards still to place.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            val tray = state.trayCards.associateBy { it.id }
            trayOrder.mapNotNull { tray[it] }.forEach { card ->
                key(card.id) {
                    DraggableCard(
                        card = card,
                        selected = selectedCard == card.id,
                        onTap = { selectedCard = if (selectedCard == card.id) null else card.id },
                        fieldAt = { point -> boxBounds.entries.firstOrNull { it.value.contains(point) }?.key },
                        onHover = { hoveredField = it },
                        onDrop = { fieldId -> place(fieldId, card.id) },
                    )
                }
            }
        }
    }
}

/**
 * An answer card the child drags onto a box (or taps to pick up). A card that isn't dropped on the right box springs
 * back to the tray.
 */
@Composable
private fun DraggableCard(
    card: ActivityCard,
    selected: Boolean,
    onTap: () -> Unit,
    fieldAt: (Offset) -> String?,
    onHover: (String?) -> Unit,
    onDrop: (String) -> FormDrop,
) {
    val scope = rememberCoroutineScope()
    val drag = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var dragging by remember { mutableStateOf(false) }
    /** The card's place in the tray (before it is moved), to work out where its centre is while dragged. */
    var home by remember { mutableStateOf(Rect.Zero) }
    val center = { home.center + drag.value }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) TamixaColors.yellow else Color.White,
        border = BorderStroke(2.dp, if (selected || dragging) TamixaColors.warmOrange else InkColor),
        shadowElevation = if (dragging) 10.dp else 2.dp,
        modifier = Modifier
            .onGloballyPositioned { home = it.boundsInRoot() }
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer {
                translationX = drag.value.x
                translationY = drag.value.y
                val scale = if (dragging) 1.08f else 1f
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(card.id) {
                detectDragGestures(
                    onDragStart = { dragging = true },
                    onDrag = { change, amount ->
                        change.consume()
                        scope.launch { drag.snapTo(drag.value + amount) }
                        onHover(fieldAt(center()))
                    },
                    onDragEnd = {
                        dragging = false
                        onHover(null)
                        val result = fieldAt(center())?.let(onDrop)
                        // A right card leaves the tray (and this composable); anything else springs back.
                        if (result != FormDrop.CORRECT) {
                            scope.launch { drag.animateTo(Offset.Zero, spring(dampingRatio = 0.55f, stiffness = 500f)) }
                        }
                    },
                    onDragCancel = {
                        dragging = false
                        onHover(null)
                        scope.launch { drag.animateTo(Offset.Zero) }
                    },
                )
            }
            .clickable(onClick = onTap),
    ) {
        Text(
            text = card.label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = InkColor,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
        )
    }
}
