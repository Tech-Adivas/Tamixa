package com.tamixa.ui.screen.abacus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.game.abacus.BeadPart
import com.tamixa.game.abacus.Soroban
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.tamixa.ui.strings.AbacusStrings

/** Bead geometry of the board, shared by drawing and touch handling. */
private class BoardGeometry(width: Float, height: Float, val rods: Int, frame: Float) {
    val left = frame
    val top = frame
    val innerW = width - 2 * frame
    val innerH = height - 2 * frame
    val colW = innerW / rods
    /** Bead height: the heaven zone holds 1 bead + 1 space, the beam 0.5, the earth zone 4 beads + 1 space. */
    val bead = innerH / 7.5f
    val beamTop = top + 2 * bead
    val beamBottom = beamTop + 0.5f * bead
    val beadW = minOf(colW * 0.86f, bead * 2.3f)

    /** Column (0 = leftmost) of a place-value rod. */
    fun colOf(rod: Int) = rods - 1 - rod
    fun centerX(rod: Int) = left + colW * (colOf(rod) + 0.5f)
    fun rodAt(x: Float): Int? {
        val col = ((x - left) / colW).toInt()
        return if (x < left || col !in 0 until rods) null else rods - 1 - col
    }

    /** Centre of the heaven bead, [p] = 0 away from the beam, 1 touching it. */
    fun heavenY(p: Float) = top + bead * (0.5f + p)

    /** Centre of earth bead [i] (0 nearest the beam). */
    fun earthY(i: Int, p: Float) = beamBottom + bead * (i + 1.5f - p)
}

private const val SLOTS = 5

/**
 * The interactive Soroban. Players tap a bead to move it (with the beads it pushes), or drag it towards or away
 * from the beam. The number shown is always read from the bead positions ([Soroban.value]).
 *
 * [onChange] null makes a display-only board (tutorial demos, decoration). [highlightRods] and [highlightPart]
 * point at beads in tutorials.
 */
@Composable
internal fun SorobanBoard(
    state: Soroban,
    onChange: ((Soroban) -> Unit)?,
    animate: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 250.dp,
    highlightRods: Set<Int> = emptySet(),
    highlightPart: BeadPart = BeadPart.None,
    showLabels: Boolean = true,
    showDigits: Boolean = false,
    enabled: Boolean = true,
) {
    val rods = state.rods
    val beads = remember(rods) { List(rods * SLOTS) { Animatable(0f) } }
    val latest by rememberUpdatedState(state)
    val change by rememberUpdatedState(onChange)
    val isEnabled by rememberUpdatedState(enabled)

    LaunchedEffect(state, animate) {
        coroutineScope {
            for (rod in 0 until rods) for (slot in 0 until SLOTS) {
                val target = if (slot == 0) (if (state.heaven[rod]) 1f else 0f) else (if (slot - 1 < state.earth[rod]) 1f else 0f)
                val anim: Animatable<Float, AnimationVector1D> = beads[rod * SLOTS + slot]
                if (anim.targetValue == target && anim.value == target) continue
                if (animate) launch { anim.animateTo(target, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)) }
                else anim.snapTo(target)
            }
        }
    }

    val pulse = if (highlightRods.isNotEmpty() && animate) {
        rememberInfiniteTransition(label = "beadPulse").animateFloat(
            0.35f, 1f, infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "beadPulseValue",
        ).value
    } else 0.8f

    Column(modifier.widthIn(max = 460.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(height)
                .semantics { contentDescription = AbacusStrings.abacusShowing(state.value) }
                .pointerInput(rods) {
                    val frame = 14.dp.toPx()
                    val slop = 10.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val handler = change
                        if (handler == null || !isEnabled) return@awaitEachGesture
                        val g = BoardGeometry(size.width.toFloat(), size.height.toFloat(), rods, frame)
                        val rod = g.rodAt(down.position.x) ?: return@awaitEachGesture
                        val y = down.position.y
                        val heaven = y < g.beamTop
                        if (!heaven && y < g.beamBottom) return@awaitEachGesture
                        val bead = if (heaven) 0 else (0..3).minBy { i ->
                            val p = if (i < latest.earth[rod]) 1f else 0f
                            abs(g.earthY(i, p) - y)
                        }
                        down.consume()
                        var travel = 0f
                        var moved = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val c = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!c.pressed) break
                            travel += c.positionChange().y
                            c.consume()
                            if (abs(travel) > slop) {
                                // Heaven: down is towards the beam. Earth: up is towards the beam.
                                val toward = if (heaven) travel > 0 else travel < 0
                                val next = if (heaven) latest.dragHeaven(rod, toward) else latest.dragEarth(rod, bead, toward)
                                if (next != latest) handler(next)
                                moved = true
                                travel = 0f
                            }
                        }
                        if (!moved) {
                            val next = if (heaven) latest.tapHeaven(rod) else latest.tapEarth(rod, bead)
                            if (next != latest) handler(next)
                        }
                    }
                },
        ) {
            val g = BoardGeometry(size.width, size.height, rods, 14.dp.toPx())
            drawFrame(g)
            for (rod in 0 until rods) {
                if (rod in highlightRods) {
                    drawRoundRect(
                        AbacusColors.yellow.copy(alpha = 0.28f + 0.3f * pulse),
                        topLeft = Offset(g.centerX(rod) - g.colW / 2 + 3f, g.top + 2f),
                        size = Size(g.colW - 6f, g.innerH - 4f),
                        cornerRadius = CornerRadius(14f),
                    )
                }
                val x = g.centerX(rod)
                drawLine(AbacusColors.rod, Offset(x, g.top + 4f), Offset(x, g.top + g.innerH - 4f), strokeWidth = g.bead * 0.14f)
            }
            drawBeam(g)
            for (rod in 0 until rods) {
                val x = g.centerX(rod)
                val glow = rod in highlightRods
                drawBead(
                    Offset(x, g.heavenY(beads[rod * SLOTS].value)), g, heaven = true, active = state.heaven[rod],
                    ring = glow && (highlightPart == BeadPart.Heaven || highlightPart == BeadPart.Both), pulse = pulse,
                )
                for (i in 0..3) {
                    drawBead(
                        Offset(x, g.earthY(i, beads[rod * SLOTS + 1 + i].value)), g, heaven = false, active = i < state.earth[rod],
                        ring = glow && (highlightPart == BeadPart.Earth || highlightPart == BeadPart.Both), pulse = pulse,
                    )
                }
            }
        }
        if (showLabels) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                for (rod in rods - 1 downTo 0) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (showDigits) {
                            Text(
                                "${state.digit(rod)}",
                                color = if (rod in highlightRods) AbacusColors.orangeDeep else AbacusColors.navy,
                                fontSize = 20.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
                            )
                        }
                        Text(
                            Soroban.placeShort(rod),
                            color = if (rod in highlightRods) AbacusColors.orangeDeep else AbacusColors.muted,
                            fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawFrame(g: BoardGeometry) {
    drawRoundRect(
        Brush.verticalGradient(listOf(AbacusColors.frameTop, AbacusColors.frameBottom)),
        cornerRadius = CornerRadius(26f),
    )
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFFFFFBF2), Color(0xFFFFF1D6))),
        topLeft = Offset(g.left, g.top),
        size = Size(g.innerW, g.innerH),
        cornerRadius = CornerRadius(16f),
    )
}

private fun DrawScope.drawBeam(g: BoardGeometry) {
    drawRoundRect(
        Brush.verticalGradient(listOf(AbacusColors.frameTop, AbacusColors.frameBottom)),
        topLeft = Offset(g.left - 2f, g.beamTop),
        size = Size(g.innerW + 4f, g.beamBottom - g.beamTop),
        cornerRadius = CornerRadius(6f),
    )
    // Unit dots on the ones and thousands rods, like a real Soroban.
    for (rod in listOf(0, 3)) if (rod < g.rods) {
        drawCircle(Color.White.copy(alpha = 0.9f), radius = (g.beamBottom - g.beamTop) * 0.22f, center = Offset(g.centerX(rod), (g.beamTop + g.beamBottom) / 2))
    }
}

/** A Soroban bead: the classic double cone, seen from the front. */
private fun DrawScope.drawBead(center: Offset, g: BoardGeometry, heaven: Boolean, active: Boolean, ring: Boolean, pulse: Float) {
    val w = g.beadW
    val h = g.bead * 0.92f
    val path = Path().apply {
        moveTo(center.x - w / 2, center.y)
        lineTo(center.x - w * 0.22f, center.y - h / 2)
        lineTo(center.x + w * 0.22f, center.y - h / 2)
        lineTo(center.x + w / 2, center.y)
        lineTo(center.x + w * 0.22f, center.y + h / 2)
        lineTo(center.x - w * 0.22f, center.y + h / 2)
        close()
    }
    val colors = when {
        heaven && active -> listOf(Color(0xFFFFC15E), AbacusColors.orange, AbacusColors.orangeDeep)
        heaven -> listOf(Color(0xFFFFE2B0), Color(0xFFF5C27A), Color(0xFFD9A35C))
        active -> listOf(Color(0xFF7BE3D9), AbacusColors.turquoise, Color(0xFF138A80))
        else -> listOf(Color(0xFFCDEFEA), Color(0xFF9FD6CF), Color(0xFF7DBDB5))
    }
    drawPath(path, Brush.verticalGradient(colors, startY = center.y - h / 2, endY = center.y + h / 2))
    // Shine along the upper slope.
    drawLine(Color.White.copy(alpha = if (active) 0.55f else 0.35f), Offset(center.x - w * 0.18f, center.y - h * 0.3f), Offset(center.x + w * 0.14f, center.y - h * 0.3f), strokeWidth = h * 0.09f)
    drawPath(path, Color.Black.copy(alpha = 0.12f), style = Stroke(width = 1.5f))
    if (ring) drawPath(path, AbacusColors.purple.copy(alpha = 0.5f + 0.5f * pulse), style = Stroke(width = 4f + 3f * pulse))
}
