package com.tamixa.ui.screen.notes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.notes.Drawing
import com.tamixa.notes.NotesRepository
import com.tamixa.notes.Stroke
import com.tamixa.ui.strings.NotesStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke

/** Crayon colours for the whiteboard (the last one is white, handy for tidying edges). */
internal val BoardColors = listOf(
    Color(0xFF1B1B1B), Color(0xFFE63946), Color(0xFFFF7B00), Color(0xFFFFC300), Color(0xFF2A9D8F),
    Color(0xFF3A86FF), Color(0xFF7B2CBF), Color(0xFFFF70A6), Color(0xFF8D5524), Color(0xFFFFFFFF),
)

/** Brush widths as a fraction of the board width: small, medium, big. */
internal val BoardSizes = listOf(0.012f, 0.028f, 0.06f)
private const val EraserScale = 2f
private val BoardPaper = Color.White

/** Draws [strokes] (points stored as 0..1 fractions) onto this canvas, scaled to its size. */
internal fun DrawScope.drawStrokes(strokes: List<Stroke>) {
    for (s in strokes) drawOneStroke(s.points, s.width, if (s.erase) BoardPaper else Color(s.color.toInt()))
}

private fun DrawScope.drawOneStroke(points: List<Float>, widthFraction: Float, color: Color) {
    if (points.size < 2) return
    val w = size.width
    val h = size.height
    val strokeWidth = widthFraction * w
    if (points.size == 2) {
        drawCircle(color, radius = strokeWidth / 2f, center = Offset(points[0] * w, points[1] * h))
        return
    }
    val path = Path()
    path.moveTo(points[0] * w, points[1] * h)
    var i = 2
    while (i + 1 < points.size) {
        val px = points[i - 2] * w
        val py = points[i - 1] * h
        val x = points[i] * w
        val y = points[i + 1] * h
        path.quadraticTo(px, py, (px + x) / 2f, (py + y) / 2f)
        i += 2
    }
    path.lineTo(points[points.size - 2] * w, points[points.size - 1] * h)
    drawPath(path, color, style = DrawStroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** The child's saved drawings, newest first; + opens a fresh whiteboard. */
@Composable
fun DrawingsScreen(repository: NotesRepository, onBack: () -> Unit, onOpen: (Long) -> Unit, onNew: () -> Unit) {
    val data by repository.data.collectAsState()
    LaunchedEffect(Unit) { repository.load() }
    Box(Modifier.fillMaxSize().notesBackground()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = { NotesTopBar(NotesStrings.draw(), onBack) },
            floatingActionButton = { NotesFab(NotesStrings.newDrawing(), onNew) },
        ) { padding ->
            val drawings = data.drawings.sortedByDescending { it.updatedAt }
            if (drawings.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(NotesStrings.noDrawings(), color = NotesColors.Muted, textAlign = TextAlign.Center, lineHeight = 22.sp)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp, bottom = 100.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(drawings, key = { it.id }) { d ->
                        val shape = RoundedCornerShape(14.dp)
                        Column(
                            Modifier
                                .clip(shape)
                                .background(NotesColors.Card)
                                .border(1.dp, NotesColors.Line, shape)
                                .clickable(role = Role.Button, onClickLabel = NotesStrings.myDrawing()) { onOpen(d.id) }
                                .padding(6.dp),
                        ) {
                            Canvas(
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f / d.aspect.coerceIn(0.5f, 2.5f))
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BoardPaper),
                            ) { drawStrokes(d.strokes) }
                            Text(formatNoteTime(d.updatedAt), fontSize = 11.sp, color = NotesColors.Muted, modifier = Modifier.padding(start = 2.dp, top = 5.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * The whiteboard ([drawingId] 0 = new): draw with a finger in 10 colours and 3 sizes, erase, undo / redo, clear (asks
 * first) and save. It also saves by itself when the child leaves, so a drawing is never lost.
 */
@Composable
fun WhiteboardScreen(repository: NotesRepository, drawingId: Long, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val id = remember { if (drawingId > 0L) drawingId else repository.newId() }
    val exists = drawingId > 0L
    val strokes = remember { mutableStateListOf<Stroke>() }
    val redo = remember { mutableStateListOf<Stroke>() }
    // The stroke being drawn right now (x,y fractions); a state list so the canvas redraws as the finger moves.
    val current = remember { mutableStateListOf<Float>() }
    var color by remember { mutableStateOf(BoardColors[1]) }
    var sizeIndex by remember { mutableStateOf(1) }
    var erasing by remember { mutableStateOf(false) }
    var dirty by remember { mutableStateOf(false) }
    var aspect by remember { mutableStateOf(1.3f) }
    var askClear by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    var savedShown by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        repository.load()
        repository.drawing(id)?.let { strokes.addAll(it.strokes) }
    }
    LaunchedEffect(savedShown) {
        if (savedShown) { delay(1400); savedShown = false }
    }
    fun snapshot() = Drawing(id = id, strokes = strokes.toList(), aspect = aspect)
    val latest by rememberUpdatedState(Pair(dirty, aspect))
    DisposableEffect(Unit) {
        onDispose { if (latest.first) repository.saveDrawingLater(Drawing(id = id, strokes = strokes.toList(), aspect = latest.second)) }
    }
    val penColor by rememberUpdatedState(color)
    val penSize by rememberUpdatedState(BoardSizes[sizeIndex])
    val penErase by rememberUpdatedState(erasing)

    Box(Modifier.fillMaxSize().notesBackground()) {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            NotesTopBar(if (exists) NotesStrings.myDrawing() else NotesStrings.newDrawing(), onBack = {
                scope.launch {
                    if (dirty) { repository.saveDrawing(snapshot()); dirty = false }
                    onBack()
                }
            }) {
                if (exists) {
                    IconButton(onClick = { askDelete = true }) { Icon(Icons.Filled.Delete, NotesStrings.delete(), tint = NotesColors.Text) }
                }
                IconButton(
                    onClick = { scope.launch { repository.saveDrawing(snapshot()); dirty = false; savedShown = true } },
                    modifier = Modifier.padding(end = 4.dp).clip(RoundedCornerShape(12.dp)).background(NotesColors.Gold),
                ) { Icon(Icons.Filled.Check, NotesStrings.save(), tint = NotesColors.Ink) }
            }
            // Tools: brush / eraser, then undo, redo, clear.
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                ToolChip(NotesStrings.brush(), Icons.Filled.Edit, selected = !erasing) { erasing = false }
                Spacer(Modifier.width(8.dp))
                ToolChip(NotesStrings.eraser(), Icons.Outlined.CleaningServices, selected = erasing) { erasing = true }
                Spacer(Modifier.weight(1f))
                ToolIcon(Icons.AutoMirrored.Filled.Undo, NotesStrings.undo(), enabled = strokes.isNotEmpty()) {
                    redo.add(strokes.removeAt(strokes.lastIndex)); dirty = true
                }
                ToolIcon(Icons.AutoMirrored.Filled.Redo, NotesStrings.redo(), enabled = redo.isNotEmpty()) {
                    strokes.add(redo.removeAt(redo.lastIndex)); dirty = true
                }
                ToolIcon(Icons.Filled.DeleteSweep, NotesStrings.clearAll(), enabled = strokes.isNotEmpty()) { askClear = true }
            }
            // The board.
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(BoardPaper),
            ) {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .semantics { contentDescription = NotesStrings.board() }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                aspect = h / w
                                current.clear()
                                current.add(down.position.x / w); current.add(down.position.y / h)
                                down.consume()
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    current.add((change.position.x / w).coerceIn(0f, 1f)); current.add((change.position.y / h).coerceIn(0f, 1f))
                                    change.consume()
                                }
                                val erase = penErase
                                strokes.add(
                                    Stroke(
                                        color = penColor.toArgb().toLong() and 0xFFFFFFFFL,
                                        width = if (erase) penSize * EraserScale else penSize,
                                        erase = erase,
                                        points = current.toList(),
                                    ),
                                )
                                current.clear()
                                redo.clear()
                                dirty = true
                            }
                        },
                ) {
                    drawStrokes(strokes)
                    if (current.isNotEmpty()) {
                        val erase = penErase
                        drawOneStroke(current.toList(), if (erase) penSize * EraserScale else penSize, if (erase) BoardPaper else penColor)
                    }
                }
                if (savedShown) {
                    Text(
                        NotesStrings.saved(),
                        color = Color(0xFF032B27),
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
                            .clip(RoundedCornerShape(50)).background(NotesColors.Teal).padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
            // Colours on one full-width line, brush sizes under them.
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BoardColors.forEachIndexed { i, c ->
                    val on = !erasing && c == color
                    Box(
                        Modifier
                            .size(30.dp)
                            .then(if (on) Modifier.border(3.dp, NotesColors.Gold, CircleShape) else Modifier)
                            .padding(if (on) 4.dp else 1.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                            .clickable(role = Role.Button, onClickLabel = NotesStrings.colour(i + 1)) { color = c; erasing = false },
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                BoardSizes.forEachIndexed { i, _ ->
                    val on = i == sizeIndex
                    Box(
                        Modifier
                            .size(width = 52.dp, height = 34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NotesColors.Card)
                            .border(if (on) 2.dp else 1.dp, if (on) NotesColors.Gold else NotesColors.Line, RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClickLabel = NotesStrings.size(i + 1)) { sizeIndex = i },
                        contentAlignment = Alignment.Center,
                    ) { Box(Modifier.size((5 + i * 5).dp).clip(CircleShape).background(NotesColors.Text)) }
                }
            }
        }
    }
    if (askClear) {
        NotesConfirmDialog(
            title = NotesStrings.clearTitle(),
            text = NotesStrings.clearText(),
            confirm = NotesStrings.clearAll(),
            onConfirm = { askClear = false; strokes.clear(); redo.clear(); dirty = true },
            onDismiss = { askClear = false },
        )
    }
    if (askDelete) {
        NotesConfirmDialog(
            title = NotesStrings.deleteDrawingTitle(),
            text = NotesStrings.cannotUndo(),
            confirm = NotesStrings.delete(),
            onConfirm = {
                askDelete = false
                dirty = false
                scope.launch { repository.deleteDrawing(id); onBack() }
            },
            onDismiss = { askDelete = false },
        )
    }
}

@Composable
private fun ToolChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .clip(shape)
            .background(if (selected) NotesColors.Gold else NotesColors.Card)
            .border(1.dp, if (selected) Color.Transparent else NotesColors.Line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) NotesColors.Ink else NotesColors.Text, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = if (selected) NotesColors.Ink else NotesColors.Text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
private fun ToolIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(icon, label, tint = if (enabled) NotesColors.Text else NotesColors.Text.copy(alpha = 0.3f))
    }
}
