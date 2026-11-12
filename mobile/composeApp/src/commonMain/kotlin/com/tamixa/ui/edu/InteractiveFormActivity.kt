package com.tamixa.ui.edu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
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

/** Tamixa pops up with a speech cloud and one button (handoff and praise). */
@Composable
internal fun CompanionSays(line: CompanionLine, apiBaseUrl: String?, buttonLabel: String, onButton: () -> Unit) {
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

internal val InkColor = Color(0xFF1E1A17)
internal val PaperColor = Color(0xFFFFF8E7)
internal val WrongColor = Color(0xFFE5533D)

/**
 * `fill_form`: the child drags (or taps) answer cards into the boxes of a form, e.g. grandpa's bank withdrawal slip.
 * Each box filled right on the first try is one star.
 */
internal object FillFormGame : com.tamixa.ui.edu.activity.ActivityGame {
    override val type = StoryActivityType.FILL_FORM

    override fun isPlayable(activity: StoryActivity): Boolean =
        activity.fields.isNotEmpty() && activity.fields.all { f -> f.label.isNotBlank() && activity.cards.any { it.id == f.answer } }

    override fun defaultInstruction(): String = Strings.interactiveTeachInstruction()

    @Composable
    override fun Play(activity: StoryActivity, apiBaseUrl: String?, callbacks: com.tamixa.ui.edu.activity.ActivityCallbacks) {
        val state = remember(activity) { FormActivityState(activity) }
        LaunchedEffect(state.isComplete) {
            if (state.isComplete) {
                delay(700) // let the last card settle in its box
                callbacks.onSolved(state.firstTryFields)
            }
        }
        FormBoard(state = state, onResult = { if (it == FormDrop.WRONG) callbacks.onWrongTry() })
    }
}


/** Premium bank-slip palette: royal blue header, gold trim, warm paper. */
private val SlipBlue = Color(0xFF1E3A8A)
private val SlipBlueLight = Color(0xFF3B6FE0)
private val SlipGold = Color(0xFFE8B931)
private val SlipPaperTop = Color(0xFFFFFBEF)
private val SlipPaperBottom = Color(0xFFFFEFC2)
private val SlipMint = Color(0xFF2FB58E)
private val CardTop = Color(0xFFFFE27A)
private val CardBottom = Color(0xFFFFB347)

/**
 * The form (a premium-looking bank slip) above the tray of answer cards: a royal-blue header with a gold bank badge
 * and progress stars, perforated edge, numbered boxes with dashed "write here" lines, a glow on the box a card is
 * aimed at, a shake on a wrong card, a pop on a right one, and an "approved" stamp when the slip is complete.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormBoard(state: FormActivityState, onResult: (FormDrop) -> Unit) {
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
            onResult(result)
        }
    }
    // Shared pulse for the box(es) a card can go into.
    val pulse by rememberInfiniteTransition(label = "slipPulse").animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 700), RepeatMode.Reverse),
        label = "slipPulseAlpha",
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(listOf(SlipPaperTop, SlipPaperBottom)))
                    .border(BorderStroke(2.dp, SlipGold), RoundedCornerShape(18.dp)),
            ) {
                SlipHeader(title = activity.title, filled = state.filled.size, total = activity.fields.size)
                Perforation()
                Box {
                    // Faint bank watermark behind the boxes, like real security paper.
                    Icon(
                        Icons.Filled.AccountBalance,
                        contentDescription = null,
                        tint = SlipBlue.copy(alpha = 0.05f),
                        modifier = Modifier.align(Alignment.Center).size(130.dp),
                    )
                    Column(
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        activity.fields.forEachIndexed { index, field ->
                            val cardInBox = state.filled[field.id]?.let { id -> activity.cards.firstOrNull { it.id == id } }
                            SlipField(
                                number = index + 1,
                                label = field.label,
                                filledLabel = cardInBox?.label,
                                isWrong = wrongField == field.id,
                                isTarget = cardInBox == null && (hoveredField == field.id || selectedCard != null),
                                isHovered = hoveredField == field.id,
                                pulse = pulse,
                                hint = state.hintFor(field.id)?.takeIf { cardInBox == null },
                                onBounds = { boxBounds[field.id] = it },
                                onTap = if (cardInBox == null && selectedCard != null) {
                                    { selectedCard?.let { place(field.id, it) } }
                                } else null,
                            )
                        }
                    }
                }
            }
            ApprovedStamp(
                visible = state.isComplete,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 8.dp),
            )
        }
        // The tray: cards still to place.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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

/** Royal-blue header band: gold bank badge, the slip's title, and one star per box (lit when filled). */
@Composable
private fun SlipHeader(title: String, filled: Int, total: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(SlipBlue, SlipBlueLight)))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(Brush.radialGradient(listOf(Color(0xFFFFE9A8), SlipGold)), CircleShape)
                .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = SlipBlue, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(total) { i ->
                    val lit = i < filled
                    val scale by animateFloatAsState(
                        targetValue = if (lit) 1.15f else 1f,
                        animationSpec = spring(dampingRatio = 0.4f, stiffness = 400f),
                        label = "slipStar$i",
                    )
                    Icon(
                        if (lit) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = null,
                        tint = if (lit) SlipGold else Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(15.dp).graphicsLayer { scaleX = scale; scaleY = scale },
                    )
                }
            }
        }
    }
}

/** Tear-off perforation under the header: a row of punched holes on a gold dashed line. */
@Composable
private fun Perforation() {
    Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
        val y = size.height / 2
        drawLine(
            color = SlipGold,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 6.dp.toPx())),
        )
        val gap = 22.dp.toPx()
        var x = gap / 2
        while (x < size.width) {
            drawCircle(color = SlipBlue.copy(alpha = 0.18f), radius = 3.dp.toPx(), center = Offset(x, y))
            x += gap
        }
    }
}

/** One numbered box of the slip. */
@Composable
private fun SlipField(
    number: Int,
    label: String,
    filledLabel: String?,
    isWrong: Boolean,
    isTarget: Boolean,
    isHovered: Boolean,
    pulse: Float,
    hint: String?,
    onBounds: (Rect) -> Unit,
    onTap: (() -> Unit)?,
) {
    val filled = filledLabel != null
    // Wrong card: a quick side-to-side shake.
    val shake = remember { Animatable(0f) }
    LaunchedEffect(isWrong) {
        if (isWrong) {
            for (dx in listOf(14f, -12f, 9f, -6f, 3f, 0f)) shake.animateTo(dx, tween(durationMillis = 45))
        }
    }
    // Right card: the answer pops into the box.
    val pop by animateFloatAsState(
        targetValue = if (filled) 1f else 0.6f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 380f),
        label = "slipPop$number",
    )
    val outline = when {
        filled -> SlipMint
        isWrong -> WrongColor
        isTarget -> TamixaColors.warmOrange.copy(alpha = if (isHovered) 1f else pulse)
        else -> SlipBlue.copy(alpha = 0.45f)
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(if (filled) SlipMint else SlipBlue, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (filled) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                } else {
                    Text(
                        text = number.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = SlipBlue,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        val shape = RoundedCornerShape(12.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .onGloballyPositioned { onBounds(it.boundsInRoot()) }
                .graphicsLayer { translationX = shake.value.dp.toPx() }
                .then(if (isTarget) Modifier.shadow(10.dp, shape, ambientColor = TamixaColors.warmOrange, spotColor = TamixaColors.warmOrange) else Modifier)
                .background(
                    if (filled) Brush.horizontalGradient(listOf(Color(0xFFDDF7EC), Color(0xFFC3F0DF)))
                    else Brush.verticalGradient(listOf(Color.White, Color(0xFFFFFDF6))),
                    shape,
                )
                .then(
                    if (filled || isWrong || isTarget) Modifier.border(BorderStroke(2.5.dp, outline), shape)
                    else Modifier.dashedBorder(outline, 12.dp)
                )
                .clip(shape)
                .then(if (onTap != null) Modifier.clickable(onClick = onTap) else Modifier)
                .semantics { contentDescription = label }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            when {
                filled -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.graphicsLayer { scaleX = pop; scaleY = pop; alpha = pop },
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SlipMint, modifier = Modifier.size(20.dp))
                    Text(
                        text = filledLabel.orEmpty(),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkColor,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                isWrong -> Text(
                    text = Strings.interactiveTeachWrong(),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = WrongColor,
                )
                // Empty: a faint handwriting line, like the line you write on in a real slip.
                else -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .align(Alignment.BottomStart)
                        .background(SlipBlue.copy(alpha = 0.12f)),
                )
            }
        }
        if (hint != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(Color(0xFFFFF0B8), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = TamixaColors.warmOrange, modifier = Modifier.size(20.dp))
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

/** A rounded dashed outline (the "write here" look of an empty box). */
private fun Modifier.dashedBorder(color: Color, corner: androidx.compose.ui.unit.Dp): Modifier = drawBehind {
    val stroke = 2.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(corner.toPx()),
        style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 7.dp.toPx()))),
    )
}

/** Green "approved" bank stamp that thumps onto the slip when every box is filled. */
@Composable
private fun ApprovedStamp(visible: Boolean, modifier: Modifier = Modifier) {
    if (!visible) return
    val land = remember { Animatable(2.2f) }
    LaunchedEffect(Unit) { land.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 300f)) }
    Box(
        modifier = modifier
            .size(78.dp)
            .graphicsLayer {
                scaleX = land.value
                scaleY = land.value
                rotationZ = -14f
                alpha = (2.2f - land.value).coerceIn(0f, 1f) * 0.92f + 0.08f
            }
            .border(4.dp, SlipMint, CircleShape)
            .padding(6.dp)
            .border(2.dp, SlipMint.copy(alpha = 0.7f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SlipMint, modifier = Modifier.size(32.dp))
            Row {
                repeat(3) { Icon(Icons.Filled.Star, contentDescription = null, tint = SlipMint, modifier = Modifier.size(12.dp)) }
            }
        }
    }
}

/**
 * An answer card the child drags onto a box (or taps to pick up): a shiny gold chip with a grip mark. A card that
 * isn't dropped on the right box springs back to the tray.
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
    val shape = RoundedCornerShape(16.dp)
    val lift by animateFloatAsState(
        targetValue = when {
            dragging -> 1.1f
            selected -> 1.06f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 500f),
        label = "cardLift",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .onGloballyPositioned { home = it.boundsInRoot() }
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer {
                translationX = drag.value.x
                translationY = drag.value.y
                scaleX = lift
                scaleY = lift
            }
            .shadow(if (dragging) 14.dp else if (selected) 8.dp else 4.dp, shape)
            .background(Brush.verticalGradient(listOf(CardTop, CardBottom)), shape)
            .border(
                BorderStroke(if (selected || dragging) 3.dp else 2.dp, if (selected || dragging) SlipBlue else Color.White),
                shape,
            )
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
            .clip(shape)
            .clickable(onClick = onTap)
            .padding(start = 6.dp, end = 14.dp, top = 9.dp, bottom = 9.dp),
    ) {
        Icon(Icons.Filled.DragIndicator, contentDescription = null, tint = InkColor.copy(alpha = 0.35f), modifier = Modifier.size(17.dp))
        Text(
            text = card.label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = InkColor,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}
