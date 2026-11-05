package com.tamixa.ui.screen.tangram

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tamixa.game.tangram.TangramEngine
import com.tamixa.game.tangram.TangramEvent
import com.tamixa.game.tangram.TangramGameState
import com.tamixa.game.tangram.TangramLevel
import com.tamixa.game.tangram.TangramLevels
import com.tamixa.game.tangram.TangramPieceState
import com.tamixa.game.tangram.TangramPieceType
import com.tamixa.game.tangram.TangramProgressStore
import com.tamixa.ui.strings.TangramStrings
import com.tamixa.ui.theme.TamixaColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Where and how a piece is drawn this frame (animated). */
private data class PieceDisplay(
    val piece: TangramPieceState,
    val center: Offset,
    val unitPx: Float,
    val angleDeg: Float,
    val flipX: Float,
    val lifted: Boolean,
) {
    val polygon: List<Offset> = pieceScreenPolygon(piece.type, center, angleDeg, flipX, unitPx)
}

private const val LIFT_SCALE = 1.06f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TangramGameScreen(
    levelNumber: Int,
    progressStore: TangramProgressStore,
    onBack: () -> Unit,
    onOpenLevel: (Int) -> Unit,
    onShowLevels: () -> Unit,
) {
    val level = remember(levelNumber) { TangramLevels.byNumber(levelNumber) ?: TangramLevels.all.first() }
    var game by remember(level.number) { mutableStateOf(TangramEngine.newGame(level)) }
    var showCompletion by remember(level.number) { mutableStateOf(false) }
    var earnedStars by remember(level.number) { mutableStateOf(0) }
    var message by remember(level.number) { mutableStateOf<String?>(null) }

    LaunchedEffect(level.number) { progressStore.load() }
    LaunchedEffect(game.solved) {
        if (game.solved) {
            earnedStars = progressStore.recordCompletion(level.number, game.moves, game.hintStepsUsed)
            delay(550)
            showCompletion = true
        }
    }
    LaunchedEffect(game.eventSerial) {
        if (game.lastEvent is TangramEvent.Bounced) {
            message = TangramStrings.tryAnotherSpot()
            delay(1600)
            message = null
        }
    }

    val hintText = when {
        game.hint == null -> null
        game.hint?.slotIndex == null -> TangramStrings.hintBlocker()
        game.hint?.step == 1 -> TangramStrings.hintPiece()
        game.hint?.step == 2 -> TangramStrings.hintSpot()
        else -> TangramStrings.hintDirection()
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    val progress by progressStore.progress.collectAsState()
    val banner = hintText ?: message
    val onRotate = { game.selectedId?.let { game = TangramEngine.rotate(game, it) }; Unit }
    val onFlip = { game.selectedId?.let { game = TangramEngine.flip(game, it) }; Unit }
    val onHint = {
        if (game.hintStepsLeft <= 0) message = TangramStrings.noHintsLeft()
        game = TangramEngine.hint(game)
    }
    val onReset = { game = TangramEngine.reset(game) }

    Box(
        Modifier
            .fillMaxSize()
            .focusRequester(focus)
            .focusable()
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val sel = game.selectedId
                when (e.key) {
                    Key.R -> { if (sel != null) game = TangramEngine.rotate(game, sel); true }
                    Key.F -> { if (sel != null) game = TangramEngine.flip(game, sel); true }
                    Key.H -> { game = TangramEngine.hint(game); true }
                    else -> false
                }
            },
    ) {
        StorybookBackground()
        BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // Tablets / desktop: the fox and progress sit beside the board; phones stack them compactly.
            val wide = maxWidth >= 600.dp
            Column(Modifier.fillMaxSize().padding(horizontal = if (wide) 24.dp else 12.dp)) {
                StorybookHeader(level, onBack)
                if (!wide) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                        WizardFox(Modifier.size(68.dp))
                        SpeechBubble(
                            title = TangramStrings.thinkCreatively(),
                            body = banner ?: TangramStrings.gameInstruction(),
                            highlightBody = banner != null,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    ProgressCard(level, game, progress.totalStars, Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().weight(1f)) {
                    BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
                        val density = LocalDensity.current
                        val layout = remember(level.number, constraints.maxWidth, constraints.maxHeight) {
                            with(density) {
                                TangramBoardLayout(
                                    level,
                                    constraints.maxWidth.toFloat(),
                                    constraints.maxHeight.toFloat(),
                                    paddingPx = 22.dp.toPx(),
                                    maxUnitPx = 70.dp.toPx(),
                                )
                            }
                        }
                        PlayArea(
                            layout = layout,
                            game = game,
                            onGame = { game = it },
                        )
                    }
                    if (wide) {
                        Column(
                            Modifier.width(240.dp).padding(start = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            WizardFox(Modifier.size(170.dp))
                            SpeechBubble(
                                title = TangramStrings.thinkCreatively(),
                                body = banner ?: TangramStrings.gameInstruction(),
                                highlightBody = banner != null,
                            )
                            Spacer(Modifier.height(16.dp))
                            ProgressCard(level, game, progress.totalStars, Modifier.fillMaxWidth())
                        }
                    }
                }
                Controls(game = game, onRotate = onRotate, onFlip = onFlip, onHint = onHint, onReset = onReset)
            }
        }
        AnimatedVisibility(visible = showCompletion, enter = fadeIn() + scaleIn(initialScale = 0.9f), exit = fadeOut()) {
            CompletionOverlay(
                level = level,
                stars = earnedStars,
                hasNext = level.number < TangramLevels.count,
                onNext = { onOpenLevel(level.number + 1) },
                onReplay = {
                    showCompletion = false
                    game = TangramEngine.newGame(level)
                },
                onLevels = onShowLevels,
            )
        }
    }
}

/** Back button, wooden "Tangram" sign, level pill with difficulty badge. */
@Composable
private fun StorybookHeader(level: TangramLevel, onBack: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(64.dp)) {
        Box(Modifier.align(Alignment.CenterStart)) { StorybookBackButton(onBack, contentDescription = "Back") }
        WoodenSignTitle(TangramStrings.title(), Modifier.align(Alignment.Center))
        Column(Modifier.align(Alignment.CenterEnd), horizontalAlignment = Alignment.End) {
            CreamPill(TangramStrings.level(level.number))
            Spacer(Modifier.height(3.dp))
            Text(
                TangramStrings.difficulty(level.difficulty),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                maxLines = 1,
                modifier = Modifier
                    .background(Brush.linearGradient(level.difficulty.gradient()), RoundedCornerShape(50))
                    .border(1.5.dp, Color.White, RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 2.dp),
            )
        }
    }
}

/** Shape name, placed-piece count with bar, and the child's total stars, all from live state. */
@Composable
private fun ProgressCard(level: TangramLevel, game: TangramGameState, totalStars: Int, modifier: Modifier = Modifier) {
    CreamCard(modifier, corner = 18.dp) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        TangramStrings.shapeName(level.shapeKey, level.number),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = StorybookColors.brown,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        TangramStrings.piecesPlaced(game.placedCount, game.pieces.size),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = StorybookColors.brownSoft,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(5.dp))
                val fraction by animateFloatAsState(game.placedCount / game.pieces.size.toFloat(), tween(300))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .background(StorybookColors.parchmentDeep, RoundedCornerShape(50))
                        .border(1.dp, StorybookColors.gold.copy(alpha = 0.6f), RoundedCornerShape(50)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(fraction.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(Brush.horizontalGradient(listOf(Color(0xFF8BE07A), Color(0xFF3FBF8F))), RoundedCornerShape(50)),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.7f), RoundedCornerShape(50))
                    .border(1.5.dp, StorybookColors.gold, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = StorybookColors.gold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(3.dp))
                Text(
                    "$totalStars",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = StorybookColors.brown,
                )
            }
        }
    }
}

@Composable
private fun PlayArea(layout: TangramBoardLayout, game: TangramGameState, onGame: (TangramGameState) -> Unit) {
    var dragId by remember(game.level.number) { mutableStateOf<Int?>(null) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    var lastTap by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    val sparkle = remember { Animatable(1f) }
    var sparkleAt by remember { mutableStateOf<Offset?>(null) }

    // Waiting pieces in tray order; the tray re-centres them as pieces leave (dragged piece keeps its cell).
    val trayIds = game.pieces.filter { !it.onBoard }.map { it.id }
    val displays: List<PieceDisplay> = game.pieces.map { p ->
        key(p.id) {
            val dragging = dragId == p.id
            val targetCenter = when {
                dragging -> dragPos
                p.center != null -> layout.toScreen(p.center)
                else -> layout.trayCenter(trayIds.indexOf(p.id), trayIds.size)
            }
            val targetScale = when {
                dragging -> LIFT_SCALE
                p.onBoard -> 1f
                else -> layout.trayScale(p.type, trayIds.size)
            }
            val center by animateOffsetAsState(
                targetCenter,
                if (dragging) snap() else spring(dampingRatio = 0.72f, stiffness = 420f),
                label = "pieceCenter",
            )
            val scale by animateFloatAsState(targetScale, spring(dampingRatio = 0.7f, stiffness = 500f), label = "pieceScale")
            val angle by animateFloatAsState(p.spin * 45f, tween(220), label = "pieceAngle")
            val flip by animateFloatAsState(if (p.flipped) -1f else 1f, tween(260), label = "pieceFlip")
            PieceDisplay(p, center, layout.unit * scale, angle, flip, lifted = dragging)
        }
    }
    val displaysRef = rememberUpdatedState(displays)
    val gameRef = rememberUpdatedState(game)

    LaunchedEffect(game.eventSerial) {
        val e = game.lastEvent
        if (e is TangramEvent.Placed && e.exact) {
            // Little "bling" when a piece lands on its correct spot.
            com.tamixa.game.tangram.TangramSound.playCorrectPlacement()
            sparkleAt = game.piece(e.pieceId).center?.let(layout::toScreen)
            sparkle.snapTo(0f)
            sparkle.animateTo(1f, tween(650))
        }
    }

    val pulse by rememberInfiniteTransition(label = "hintPulse").animateFloat(
        0.35f, 1f, infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse), label = "pulse",
    )
    val boardLabel = TangramStrings.piecesPlaced(game.placedCount, game.pieces.size)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .semantics { contentDescription = "${TangramStrings.title()}. $boardLabel" }
            .pointerInput(game.level.number, layout) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val current = gameRef.value
                    if (current.solved) return@awaitEachGesture
                    val hit = hitTest(displaysRef.value, down.position, layout.unit)
                    if (hit == null) {
                        onGame(TangramEngine.select(current, null))
                        return@awaitEachGesture
                    }
                    val d = displaysRef.value[hit]
                    // Keep the grabbed point under the finger as the piece grows to full size.
                    val grab = (d.center - down.position) * (layout.unit * LIFT_SCALE / d.unitPx)
                    var dragging = false
                    var last = down.position
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        last = change.position
                        if (!change.pressed) break
                        if (!dragging && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                            dragging = true
                            dragPos = change.position + grab
                            dragId = hit
                            onGame(TangramEngine.select(gameRef.value, hit))
                        }
                        if (dragging) {
                            dragPos = change.position + grab
                            change.consume()
                        }
                    }
                    if (dragging) {
                        val dropAt = last + grab
                        val target = if (dropAt.y < layout.trayTop) layout.toModel(dropAt) else null
                        onGame(TangramEngine.drop(gameRef.value, hit, target))
                        dragId = null
                    } else {
                        val prev = lastTap
                        val isDouble = prev != null && prev.first == hit && down.uptimeMillis - prev.second < 320
                        onGame(
                            if (isDouble) TangramEngine.rotate(gameRef.value, hit)
                            else TangramEngine.select(gameRef.value, hit),
                        )
                        lastTap = if (isDouble) null else hit to down.uptimeMillis
                    }
                }
            },
    ) {
        // Parchment board and cream tray (visual only; layout and hit areas are unchanged).
        drawStorybookBoard(Rect(0f, 0f, size.width, layout.trayTop - 4f), pulse)
        drawStorybookTray(layout.trayRect)
        drawSilhouette(game.level, layout::toScreen, StorybookColors.silhouette, StorybookColors.silhouetteLine, outlineWidth = 6f)

        val hint = game.hint
        val hintSlot = hint?.slotIndex?.let { game.level.slots[it] }
        if (hint != null && hint.step >= 2 && hintSlot != null) {
            val path = hintSlot.polygon.map(layout::toScreen).toPath()
            drawPath(path, StorybookColors.goldLight.copy(alpha = 0.35f * pulse))
            drawPath(
                path,
                StorybookColors.goldDeep.copy(alpha = pulse),
                style = Stroke(width = 4f, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f))),
            )
        }

        val ordered = displays.sortedBy {
            when {
                it.lifted -> 3
                !it.piece.onBoard -> 2
                it.piece.id == game.selectedId -> 1
                else -> 0
            }
        }
        for (d in ordered) drawPiece(d, selected = d.piece.id == game.selectedId, hinted = hint?.pieceId == d.piece.id, pulse = pulse)

        if (hint != null && hint.step >= 3 && hintSlot != null) {
            val from = displays[hint.pieceId].center
            drawHintArrow(from, layout.toScreen(hintSlot.pose.center), pulse)
        }
        sparkleAt?.let { if (sparkle.value < 1f) drawSparkle(it, sparkle.value, layout.unit) }
    }
}

private fun hitTest(displays: List<PieceDisplay>, p: Offset, unit: Float): Int? {
    // Topmost first: tray pieces are drawn above board pieces.
    val order = displays.filter { !it.piece.locked }.sortedByDescending { if (it.piece.onBoard) 0 else 1 }
    order.firstOrNull { pointInScreenPolygon(p, it.polygon) }?.let { return it.piece.id }
    // Small fingers, small pieces: accept a near miss.
    return order.minByOrNull { (it.center - p).getDistance() }
        ?.takeIf { (it.center - p).getDistance() < unit * 0.55f }?.piece?.id
}

private fun DrawScope.drawPiece(d: PieceDisplay, selected: Boolean, hinted: Boolean, pulse: Float) {
    val path = d.polygon.toPath()
    val color = StorybookPieceColors[d.piece.id]
    val minX = d.polygon.minOf { it.x }
    val minY = d.polygon.minOf { it.y }
    val maxX = d.polygon.maxOf { it.x }
    val maxY = d.polygon.maxOf { it.y }
    // Soft shadow (bigger when lifted).
    val lift = if (d.lifted) Offset(7f, 12f) else Offset(3f, 5f)
    drawPath(d.polygon.map { it + lift }.toPath(), Color(0xFF4A2E17).copy(alpha = if (d.lifted) 0.28f else 0.16f))
    drawPath(
        path,
        Brush.linearGradient(listOf(color.lighten(0.28f), color, color.darken(0.12f)), Offset(minX, minY), Offset(maxX, maxY)),
    )
    // Top-left shine.
    drawPath(
        path,
        Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.35f), Color.Transparent),
            Offset(minX + (maxX - minX) * 0.3f, minY + (maxY - minY) * 0.3f),
            (maxX - minX).coerceAtLeast(1f) * 0.6f,
        ),
    )
    drawPath(path, color.darken(0.3f).copy(alpha = 0.55f), style = Stroke(width = 2.5f, join = StrokeJoin.Round))
    if (selected || d.lifted) {
        drawPath(path, Color.White, style = Stroke(width = 6f, join = StrokeJoin.Round))
        drawPath(path, StorybookColors.gold, style = Stroke(width = 2.5f, join = StrokeJoin.Round))
    }
    if (hinted) {
        drawPath(path, StorybookColors.goldLight.copy(alpha = pulse), style = Stroke(width = 9f, join = StrokeJoin.Round))
    }
}

/** Parchment board: shadow, double golden border, corner stars that twinkle softly. */
private fun DrawScope.drawStorybookBoard(r: Rect, twinkle: Float) {
    val corner = CornerRadius(34f)
    drawRoundRect(Color(0xFF4A2E17).copy(alpha = 0.18f), r.topLeft + Offset(0f, 8f), r.size, corner)
    drawRoundRect(
        Brush.radialGradient(listOf(StorybookColors.cream, StorybookColors.parchment, StorybookColors.parchmentDeep), r.center, r.maxDimension * 0.7f),
        r.topLeft, r.size, corner,
    )
    drawRoundRect(StorybookColors.gold, r.topLeft, r.size, corner, style = Stroke(width = 7f))
    val inset = 13f
    drawRoundRect(
        StorybookColors.goldDeep.copy(alpha = 0.7f),
        r.topLeft + Offset(inset, inset),
        Size(r.width - 2 * inset, r.height - 2 * inset),
        CornerRadius(24f),
        style = Stroke(width = 2.5f),
    )
    // Top highlight.
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), Color.Transparent), r.top, r.top + r.height * 0.25f),
        r.topLeft + Offset(inset, inset), Size(r.width - 2 * inset, r.height * 0.22f), CornerRadius(24f),
    )
    val sr = r.width * 0.022f
    drawGoldStar(Offset(r.left + 40f, r.top + 40f), sr, alpha = 0.55f + 0.45f * twinkle)
    drawGoldStar(Offset(r.right - 40f, r.top + 40f), sr * 0.8f, alpha = 1f - 0.4f * twinkle)
    drawGoldStar(Offset(r.left + 40f, r.bottom - 40f), sr * 0.7f, alpha = 1f - 0.4f * twinkle)
    drawGoldStar(Offset(r.right - 40f, r.bottom - 40f), sr, alpha = 0.55f + 0.45f * twinkle)
}

/** Cream tray with golden outline and a dashed inner line. */
private fun DrawScope.drawStorybookTray(r: Rect) {
    val corner = CornerRadius(30f)
    drawRoundRect(Color(0xFF4A2E17).copy(alpha = 0.15f), r.topLeft + Offset(0f, 6f), r.size, corner)
    drawRoundRect(Brush.verticalGradient(listOf(StorybookColors.cream, StorybookColors.parchment), r.top, r.bottom), r.topLeft, r.size, corner)
    drawRoundRect(StorybookColors.gold, r.topLeft, r.size, corner, style = Stroke(width = 5f))
    drawRoundRect(
        StorybookColors.gold.copy(alpha = 0.6f),
        r.topLeft + Offset(11f, 11f),
        Size(r.width - 22f, r.height - 22f),
        CornerRadius(22f),
        style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))),
    )
}

private fun DrawScope.drawHintArrow(from: Offset, to: Offset, pulse: Float) {
    val dir = to - from
    val len = dir.getDistance()
    if (len < 20f) return
    val unit = dir / len
    val start = from + unit * 28f
    val end = to - unit * 18f
    val color = StorybookColors.goldDeep.copy(alpha = 0.55f + 0.45f * pulse)
    drawLine(color, start, end, strokeWidth = 6f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f)))
    val normal = Offset(-unit.y, unit.x)
    val head = listOf(end + unit * 14f, end - unit * 10f + normal * 14f, end - unit * 10f - normal * 14f).toPath()
    drawPath(head, color)
}

private fun DrawScope.drawSparkle(center: Offset, t: Float, unit: Float) {
    val alpha = 1f - t
    val radius = unit * (0.4f + 0.9f * t)
    for (i in 0 until 8) {
        val a = (i / 8f) * 2f * PI.toFloat()
        val p = center + Offset(cos(a), sin(a)) * radius
        val r = unit * 0.09f * (1f - 0.5f * t)
        if (i % 2 == 0) drawGoldStar(p, r * 1.6f, alpha) else drawCircle(Color.White.copy(alpha = alpha), r, p)
    }
}

@Composable
private fun Controls(
    game: TangramGameState,
    onRotate: () -> Unit,
    onFlip: () -> Unit,
    onHint: () -> Unit,
    onReset: () -> Unit,
) {
    val selected = game.selectedId?.let { game.piece(it) }?.takeIf { !it.locked }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        GradientActionButton(
            Icons.Filled.RotateRight, TangramStrings.rotate(), StorybookGradients.rotate,
            enabled = selected != null && !game.solved, onClick = onRotate, modifier = Modifier.weight(1f),
        )
        // Flipping only changes the parallelogram's shape, but every piece may be flipped.
        GradientActionButton(
            Icons.Filled.Flip, TangramStrings.flip(), StorybookGradients.flip,
            enabled = selected != null && !game.solved, onClick = onFlip, modifier = Modifier.weight(1f),
            highlight = selected?.type == TangramPieceType.Parallelogram,
        )
        GradientActionButton(
            Icons.Filled.Lightbulb, TangramStrings.hint(), StorybookGradients.hint,
            enabled = !game.solved, onClick = onHint, modifier = Modifier.weight(1f),
            glow = true, badge = game.hintStepsLeft.toString(),
        )
        GradientActionButton(
            Icons.Filled.Refresh, TangramStrings.reset(), StorybookGradients.reset,
            enabled = !game.solved, onClick = onReset, modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CompletionOverlay(
    level: TangramLevel,
    stars: Int,
    hasNext: Boolean,
    onNext: () -> Unit,
    onReplay: () -> Unit,
    onLevels: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(StorybookColors.wizardPurpleDark.copy(alpha = 0.45f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center,
    ) {
        Confetti(Modifier.fillMaxSize())
        CreamCard(Modifier.padding(24.dp).widthIn(max = 420.dp), corner = 30.dp) {
            Column(
                Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    TangramStrings.celebration(level.number),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = StorybookColors.brown,
                    textAlign = TextAlign.Center,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WizardFox(Modifier.size(84.dp))
                    Canvas(Modifier.size(140.dp)) {
                        drawLevelThumbnail(level, Rect(0f, 0f, size.width, size.height), Color.White, pieces = true)
                    }
                }
                Text(
                    TangramStrings.shapeName(level.shapeKey, level.number),
                    style = MaterialTheme.typography.titleMedium,
                    color = StorybookColors.brownSoft,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) { i -> AnimatedStar(earned = i < stars, delayMs = 200L * i) }
                }
                if (hasNext) {
                    GradientActionButton(
                        Icons.Filled.PlayArrow, TangramStrings.nextLevel(), StorybookGradients.next,
                        enabled = true, onClick = onNext, modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onReplay, modifier = Modifier.weight(1f), border = BorderStroke(2.dp, StorybookColors.gold), colors = ButtonDefaults.outlinedButtonColors(contentColor = StorybookColors.brown)) {
                        Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(TangramStrings.replay(), maxLines = 1)
                    }
                    OutlinedButton(onClick = onLevels, modifier = Modifier.weight(1f), border = BorderStroke(2.dp, StorybookColors.gold), colors = ButtonDefaults.outlinedButtonColors(contentColor = StorybookColors.brown)) {
                        Icon(Icons.Filled.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(TangramStrings.allLevels(), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedStar(earned: Boolean, delayMs: Long) {
    val scale = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs)
        scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f))
    }
    Icon(
        if (earned) Icons.Filled.Star else Icons.Outlined.StarOutline,
        contentDescription = null,
        tint = if (earned) StorybookColors.gold else StorybookColors.brownSoft.copy(alpha = 0.35f),
        modifier = Modifier.size(52.dp).scale(scale.value),
    )
}

@Composable
private fun Confetti(modifier: Modifier) {
    val t by rememberInfiniteTransition(label = "confetti").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "confettiT",
    )
    Canvas(modifier) {
        for (i in 0 until 36) {
            val seed = (i * 7919) % 1000 / 1000f
            val x = size.width * ((i * 0.137f + seed) % 1f)
            val y = size.height * ((t + seed) % 1f)
            val wobble = sin((t * 6f + seed * 10f)) * 12f
            drawRoundRect(
                StorybookPieceColors[i % StorybookPieceColors.size],
                topLeft = Offset(x + wobble, y),
                size = Size(14f, 9f),
                cornerRadius = CornerRadius(3f),
            )
        }
    }
}
