package com.tamixa.ui.edu.activity

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.tamixa.ui.edu.FormDrop
import com.tamixa.ui.edu.StoryActivity
import com.tamixa.ui.edu.StoryActivityType
import com.tamixa.ui.theme.TamixaColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A piece the child places: shown as its picture, a drawn [shape] in [color], an [emoji], or its [label]. */
@Serializable
data class BoardPiece(
    val id: String,
    val label: String = "",
    val emoji: String = "",
    val shape: String = "",
    val color: String = "",
    val imageUrl: String = "",
)

/**
 * A place on the board: takes one of the [accepts] pieces. A [given] slot is already filled (part of a pattern).
 * [x] / [y] (0..1) place it on the picture for layouts that use positions.
 */
@Serializable
data class BoardSlot(
    val id: String,
    val label: String = "",
    val emoji: String = "",
    val shape: String = "",
    val accepts: List<String> = emptyList(),
    val given: String? = null,
    val x: Float? = null,
    val y: Float? = null,
)

/** Settings of every drag-to-slot game (drag_and_drop, path_building, shape_matching, logic_puzzle, object_matching). */
@Serializable
data class BoardConfig(
    val pieces: List<BoardPiece> = emptyList(),
    val slots: List<BoardSlot> = emptyList(),
    /** Grid columns (logic puzzle); 0 = automatic. */
    val columns: Int = 0,
    /** True: a piece stays in the tray after it is placed (a pattern can use the same piece twice). */
    val reusablePieces: Boolean = false,
) {
    val openSlots: List<BoardSlot> get() = slots.filter { it.given == null }

    /** What makes this board unplayable; empty when it can be played. */
    fun problems(): List<String> {
        val ids = pieces.map { it.id }.toSet()
        val out = mutableListOf<String>()
        if (pieces.isEmpty()) out += "no pieces"
        if (openSlots.isEmpty()) out += "no empty places to fill"
        if (ids.size != pieces.size) out += "two pieces share an id"
        slots.forEach { s ->
            if (s.given != null && s.given !in ids) out += "place ${s.id}: given piece ${s.given} doesn't exist"
            if (s.given == null && s.accepts.none { it in ids }) out += "place ${s.id}: no right piece"
        }
        if (!reusablePieces && openSlots.size > pieces.size) out += "more places than pieces"
        return out
    }
}

/** Progress of one board: which places are filled. Kept apart from the UI so it can be unit-tested. */
class SlotBoardState(val config: BoardConfig) {
    var filled by mutableStateOf(config.slots.mapNotNull { s -> s.given?.let { s.id to it } }.toMap())
        private set

    val trayPieces: List<BoardPiece>
        get() = if (config.reusablePieces) config.pieces
        else config.pieces.filter { p -> p.id !in config.openSlots.mapNotNull { filled[it.id] } }

    val isComplete: Boolean get() = config.openSlots.all { it.id in filled }

    fun drop(slotId: String, pieceId: String): FormDrop {
        val slot = config.slots.firstOrNull { it.id == slotId } ?: return FormDrop.IGNORED
        if (slot.given != null || slotId in filled || config.pieces.none { it.id == pieceId }) return FormDrop.IGNORED
        if (!config.reusablePieces && pieceId in filled.values) return FormDrop.IGNORED
        return if (pieceId in slot.accepts) {
            filled = filled + (slotId to pieceId)
            FormDrop.CORRECT
        } else FormDrop.WRONG
    }
}

internal enum class BoardLayout { GRID, PATH, RING, CELLS, PAIRS }

/** One drag-to-slot game type: the same board engine with its own layout and instruction. */
internal class SlotBoardGame(
    override val type: String,
    private val layout: BoardLayout,
    private val instruction: () -> String,
) : ActivityGame {
    override fun isPlayable(activity: StoryActivity): Boolean =
        activity.configAs(BoardConfig.serializer())?.problems()?.isEmpty() == true

    override fun defaultInstruction(): String = instruction()

    @Composable
    override fun Play(activity: StoryActivity, apiBaseUrl: String?, callbacks: ActivityCallbacks) {
        val config = remember(activity) { activity.configAs(BoardConfig.serializer()) } ?: return
        val state = remember(activity) { SlotBoardState(config) }
        LaunchedEffect(state.isComplete) {
            if (state.isComplete) {
                delay(700)
                callbacks.onSolved(null)
            }
        }
        val picture = activity.imageUrl?.let { resolveActivityImage(apiBaseUrl, it) }
        SlotBoard(state, layout, picture, apiBaseUrl) { if (it == FormDrop.WRONG) callbacks.onWrongTry() }
    }
}

/** Activity pictures are stored like covers: relative "/api/v1/covers/…" paths resolve against the API. */
internal fun resolveActivityImage(apiBaseUrl: String?, raw: String): String? =
    raw.trim().takeIf { it.isNotBlank() }?.let { r -> apiBaseUrl?.let { com.tamixa.network.ApiConfig.resolveCoverUrl(it, r) } ?: r }

private val Ink = Color(0xFF1E1A17)
private val Paper = Color(0xFFFFF8E7)
private val Wrong = Color(0xFFE5533D)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SlotBoard(state: SlotBoardState, layout: BoardLayout, picture: String?, apiBaseUrl: String?, onResult: (FormDrop) -> Unit) {
    val config = state.config
    val slotBounds = remember(config) { mutableStateMapOf<String, Rect>() }
    var hovered by remember(config) { mutableStateOf<String?>(null) }
    var selected by remember(config) { mutableStateOf<String?>(null) }
    var wrongSlot by remember(config) { mutableStateOf<String?>(null) }
    LaunchedEffect(wrongSlot) { if (wrongSlot != null) { delay(800); wrongSlot = null } }
    val place: (String, String) -> FormDrop = { slotId, pieceId ->
        state.drop(slotId, pieceId).also { r ->
            if (r == FormDrop.WRONG) wrongSlot = slotId
            if (r != FormDrop.IGNORED) selected = null
            com.tamixa.util.TamixaLog.i("InteractivePlayer", "board drop slot=$slotId piece=$pieceId result=$r")
            onResult(r)
        }
    }
    val slotView: @Composable (BoardSlot, Dp) -> Unit = { slot, size ->
        SlotView(
            slot = slot,
            piece = state.filled[slot.id]?.let { id -> config.pieces.firstOrNull { it.id == id } },
            size = size,
            highlight = when {
                wrongSlot == slot.id -> Wrong
                hovered == slot.id || (selected != null && slot.id !in state.filled) -> TamixaColors.warmOrange
                else -> null
            },
            showShapeOutline = layout == BoardLayout.RING || layout == BoardLayout.CELLS,
            apiBaseUrl = apiBaseUrl,
            onBounds = { slotBounds[slot.id] = it },
            onTap = { selected?.let { place(slot.id, it) } },
        )
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (layout) {
            BoardLayout.GRID -> FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) { config.slots.forEach { key(it.id) { slotView(it, 92.dp) } } }
            BoardLayout.PAIRS -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                config.slots.forEach { slot ->
                    key(slot.id) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PieceFace(BoardPiece(slot.id, slot.label, slot.emoji, slot.shape), 72.dp, apiBaseUrl)
                            Text("➜", color = Color.White, fontSize = 24.sp)
                            slotView(slot.copy(label = "", emoji = "", shape = ""), 72.dp)
                        }
                    }
                }
            }
            BoardLayout.CELLS -> {
                val cols = config.columns.takeIf { it > 0 } ?: sqrt(config.slots.size.toDouble()).toInt().coerceAtLeast(1)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    config.slots.chunked(cols).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { key(it.id) { slotView(it, 72.dp) } } }
                    }
                }
            }
            BoardLayout.PATH, BoardLayout.RING -> PositionedBoard(config, layout, picture, slotView)
        }
        // The tray of pieces.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            val order = remember(config) { config.pieces.map { it.id }.shuffled() }
            val tray = state.trayPieces.associateBy { it.id }
            order.mapNotNull { tray[it] }.forEach { piece ->
                key(piece.id, state.filled.size) {
                    DraggablePiece(
                        piece = piece,
                        selected = selected == piece.id,
                        apiBaseUrl = apiBaseUrl,
                        onTap = { selected = if (selected == piece.id) null else piece.id },
                        slotAt = { p -> slotBounds.entries.firstOrNull { it.value.contains(p) }?.key },
                        onHover = { hovered = it },
                        onDrop = { slotId -> place(slotId, piece.id) },
                    )
                }
            }
        }
    }
}

/** Slots placed on a picture: along a winding path (path building) or in a ring around it (shape matching). */
@Composable
private fun PositionedBoard(config: BoardConfig, layout: BoardLayout, picture: String?, slotView: @Composable (BoardSlot, Dp) -> Unit) {
    val n = config.slots.size
    val positions = config.slots.mapIndexed { i, s ->
        if (s.x != null && s.y != null) Offset(s.x.coerceIn(0f, 1f), s.y.coerceIn(0f, 1f))
        else if (layout == BoardLayout.PATH) {
            val t = if (n <= 1) 0.5f else i / (n - 1f)
            Offset(0.12f + 0.76f * t, 0.5f + 0.22f * sin(t * 2.6f * PI.toFloat()))
        } else {
            val a = -PI / 2 + i * 2 * PI / n.coerceAtLeast(1)
            Offset(0.5f + (0.36f * cos(a)).toFloat(), 0.5f + (0.36f * sin(a)).toFloat())
        }
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(if (layout == BoardLayout.PATH) 4f / 3f else 1f)
            .background(Paper.copy(alpha = 0.1f), RoundedCornerShape(16.dp)),
    ) {
        val slotSize = if (layout == BoardLayout.PATH) 64.dp else 70.dp
        if (picture != null) {
            coil3.compose.SubcomposeAsyncImage(
                model = picture,
                contentDescription = null,
                contentScale = if (layout == BoardLayout.PATH) ContentScale.Crop else ContentScale.Fit,
                modifier = if (layout == BoardLayout.PATH) Modifier.fillMaxSize() else Modifier.align(Alignment.Center).fillMaxSize(0.42f),
            )
        }
        if (layout == BoardLayout.PATH && positions.size > 1) {
            Canvas(Modifier.fillMaxSize()) {
                for (i in 0 until positions.size - 1) {
                    drawLine(
                        Color.White.copy(alpha = 0.85f),
                        Offset(positions[i].x * size.width, positions[i].y * size.height),
                        Offset(positions[i + 1].x * size.width, positions[i + 1].y * size.height),
                        strokeWidth = 6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f)),
                    )
                }
            }
        }
        config.slots.forEachIndexed { i, slot ->
            key(slot.id) {
                Box(Modifier.offset(maxWidth * positions[i].x - slotSize / 2, maxHeight * positions[i].y - slotSize / 2)) {
                    slotView(slot, slotSize)
                }
            }
        }
    }
}

@Composable
private fun SlotView(
    slot: BoardSlot,
    piece: BoardPiece?,
    size: Dp,
    highlight: Color?,
    showShapeOutline: Boolean,
    apiBaseUrl: String?,
    onBounds: (Rect) -> Unit,
    onTap: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(size)
                .onGloballyPositioned { onBounds(it.boundsInRoot()) }
                .background(if (piece != null) TamixaColors.mintGreen.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.9f), RoundedCornerShape(14.dp))
                .border(BorderStroke(2.5.dp, highlight ?: if (piece != null) TamixaColors.mintGreen else Ink.copy(alpha = 0.4f)), RoundedCornerShape(14.dp))
                .clickable(enabled = piece == null, onClick = onTap)
                .semantics { contentDescription = slot.label.ifBlank { slot.id } },
            contentAlignment = Alignment.Center,
        ) {
            when {
                piece != null -> PieceFace(piece, size * 0.86f, apiBaseUrl, framed = false)
                showShapeOutline && slot.shape.isNotBlank() -> ShapeIcon(slot.shape, Color.Transparent, Modifier.size(size * 0.8f), outlineOnly = true)
                slot.emoji.isNotBlank() -> Text(slot.emoji, fontSize = (size.value * 0.42f).sp, modifier = Modifier.graphicsLayer { alpha = 0.45f })
                else -> {}
            }
        }
        if (slot.label.isNotBlank()) {
            Text(slot.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.White, textAlign = TextAlign.Center)
        }
    }
}

/** How a piece looks: its picture, drawn shape, emoji or label. */
@Composable
internal fun PieceFace(piece: BoardPiece, size: Dp, apiBaseUrl: String?, framed: Boolean = true) {
    val content: @Composable () -> Unit = {
        when {
            piece.imageUrl.isNotBlank() -> coil3.compose.SubcomposeAsyncImage(
                model = resolveActivityImage(apiBaseUrl, piece.imageUrl),
                contentDescription = piece.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size * 0.9f),
            )
            piece.shape.isNotBlank() -> ShapeIcon(piece.shape, parseHexColor(piece.color) ?: TamixaColors.yellow, Modifier.size(size * 0.82f))
            piece.emoji.isNotBlank() -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(piece.emoji, fontSize = (size.value * (if (piece.label.isBlank()) 0.55f else 0.42f)).sp)
                if (piece.label.isNotBlank()) Text(piece.label, fontSize = 11.sp, color = Ink, maxLines = 1)
            }
            else -> Text(piece.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Ink, textAlign = TextAlign.Center)
        }
    }
    if (!framed) { Box(Modifier.size(size), contentAlignment = Alignment.Center) { content() }; return }
    Surface(shape = RoundedCornerShape(14.dp), color = Color.White, border = BorderStroke(2.dp, Ink), modifier = Modifier.size(size)) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

/** A piece in the tray: drag it onto a place, or tap it and then a place. A wrong place makes it spring back. */
@Composable
private fun DraggablePiece(
    piece: BoardPiece,
    selected: Boolean,
    apiBaseUrl: String?,
    onTap: () -> Unit,
    slotAt: (Offset) -> String?,
    onHover: (String?) -> Unit,
    onDrop: (String) -> FormDrop,
) {
    val scope = rememberCoroutineScope()
    val drag = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var dragging by remember { mutableStateOf(false) }
    var home by remember { mutableStateOf(Rect.Zero) }
    val center = { home.center + drag.value }
    Box(
        modifier = Modifier
            .onGloballyPositioned { home = it.boundsInRoot() }
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer {
                translationX = drag.value.x
                translationY = drag.value.y
                val s = if (dragging) 1.1f else if (selected) 1.06f else 1f
                scaleX = s; scaleY = s
            }
            .border(BorderStroke(3.dp, if (selected) TamixaColors.warmOrange else Color.Transparent), RoundedCornerShape(16.dp))
            .pointerInput(piece.id) {
                detectDragGestures(
                    onDragStart = { dragging = true },
                    onDrag = { change, amount ->
                        change.consume()
                        scope.launch { drag.snapTo(drag.value + amount) }
                        onHover(slotAt(center()))
                    },
                    onDragEnd = {
                        dragging = false
                        onHover(null)
                        val r = slotAt(center())?.let(onDrop)
                        if (r != FormDrop.CORRECT) scope.launch { drag.animateTo(Offset.Zero, spring(dampingRatio = 0.55f, stiffness = 500f)) }
                    },
                    onDragCancel = { dragging = false; onHover(null); scope.launch { drag.animateTo(Offset.Zero) } },
                )
            }
            .clickable(onClick = onTap)
            .padding(2.dp),
    ) { PieceFace(piece, 76.dp, apiBaseUrl) }
}

/** The five drag-to-slot game types (same engine, different layouts). */
internal val slotBoardGames: List<ActivityGame> = listOf(
    SlotBoardGame(StoryActivityType.DRAG_AND_DROP, BoardLayout.GRID, ActivityStrings::dragAndDrop),
    SlotBoardGame(StoryActivityType.PATH_BUILDING, BoardLayout.PATH, ActivityStrings::pathBuilding),
    SlotBoardGame(StoryActivityType.SHAPE_MATCHING, BoardLayout.RING, ActivityStrings::shapeMatching),
    SlotBoardGame(StoryActivityType.LOGIC_PUZZLE, BoardLayout.CELLS, ActivityStrings::logicPuzzle),
    SlotBoardGame(StoryActivityType.OBJECT_MATCHING, BoardLayout.PAIRS, ActivityStrings::objectMatching),
)
