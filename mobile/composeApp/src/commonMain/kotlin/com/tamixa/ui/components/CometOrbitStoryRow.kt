package com.tamixa.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.tamixa.domain.Story
import com.tamixa.ui.theme.TwilightPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin

private val OrbitCardW = 184.dp
private val OrbitCardH = 240.dp
private val OrbitRowH = 282.dp
/** Widest the orbit gets; it shrinks on narrow screens. */
private val OrbitMaxRadius = 190.dp
/** Finger travel that moves one story while dragging. */
private val OrbitDragSlot = 145.dp
/** Angle between neighbouring stories on the orbit. */
private const val OrbitStepDeg = 60f
private const val OrbitAutoAdvanceMs = 4_500L
private const val OrbitPerspectiveDp = 1000f

/**
 * Where a card sits on the orbit, `d` cards away from the front: screen offset from the row centre (px), total scale
 * and how lit/visible it is. The orbit is a circle seen slightly from above: the front card is lowest and biggest,
 * cards going round the back rise a little and shrink.
 */
private class OrbitSpot(val x: Float, val y: Float, val scale: Float, val facing: Float)

private fun orbitSpot(d: Float, radiusPx: Float, density: Float): OrbitSpot {
    val a = d * OrbitStepDeg * PI.toFloat() / 180f
    val c = cos(a)
    val z = (c - 1f) * radiusPx
    val persp = OrbitPerspectiveDp * density
    val ps = persp / (persp - z)
    val y = (18f - c * 24f) * density * ps
    return OrbitSpot(sin(a) * radiusPx * ps, y, (0.5f + 0.28f * max(c, 0f)) * ps, c)
}

/**
 * Home "கதையோடு விளையாடு" row as a comet orbit: the stories travel round a tilted golden orbit and leave glowing trails
 * in their own colours while they move (longer the faster it turns); the front story is biggest and brightest. Swipe to
 * turn it (follows the finger, then springs to the nearest story); tap a side card to bring it round, tap the front card
 * or the button to open. Turns by itself when untouched.
 *
 * Position and speed are read inside draw / graphicsLayer lambdas, so turning never recomposes per frame; with reduced
 * motion it moves instantly and leaves no trails.
 */
@Composable
fun CometOrbitStoryRow(
    stories: List<Story>,
    apiBaseUrl: String?,
    playLabel: String,
    onOpen: (Story) -> Unit,
    modifier: Modifier = Modifier,
) {
    val n = stories.size
    if (n == 0) return
    val reduceMotion = platformIsReduceMotionEnabled()
    val font = BalooThambiFont()
    val scope = rememberCoroutineScope()
    val m = n * loopCopies(n)
    val pos = remember(n) { Animatable(0f) }
    val front by remember(n) { derivedStateOf { loopIndex(pos.value, m) } }
    var touchTick by remember { mutableIntStateOf(0) }

    fun settle(target: Float) {
        scope.launch {
            if (reduceMotion) pos.snapTo(target)
            else pos.animateTo(target, spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessLow))
        }
    }

    LaunchedEffect(n, touchTick, reduceMotion) {
        if (reduceMotion || n < 2) return@LaunchedEffect
        while (true) {
            delay(OrbitAutoAdvanceMs)
            settle(kotlin.math.round(pos.value) + 1f)
        }
    }

    Column(modifier.fillMaxWidth()) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(OrbitRowH)
                .pointerInput(n) {
                    val slot = OrbitDragSlot.toPx()
                    detectHorizontalDragGestures(
                        onDragStart = { touchTick++ },
                        onDragEnd = { settle(kotlin.math.round(pos.value)) },
                        onDragCancel = { settle(kotlin.math.round(pos.value)) },
                    ) { change, dx ->
                        change.consume()
                        scope.launch { pos.snapTo(pos.value - dx / slot) }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val density = LocalDensity.current.density
            val radiusPx = with(LocalDensity.current) { min(OrbitMaxRadius.toPx(), maxWidth.toPx() * 0.43f) }
            // The orbit line and the comet trails, behind the cards.
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val orbit = Path()
                var first = true
                var d = -3f
                while (d <= 3.001f) {
                    val s = orbitSpot(d, radiusPx, density)
                    if (first) orbit.moveTo(cx + s.x, cy + s.y) else orbit.lineTo(cx + s.x, cy + s.y)
                    first = false
                    d += 0.05f
                }
                drawPath(orbit, TwilightPalette.goldDeep.copy(alpha = 0.35f), style = Stroke(2.dp.toPx()))
                if (!reduceMotion) {
                    val v = pos.velocity
                    if (abs(v) > 0.05f) {
                        // Each moving card trails back the way it came; longer and brighter the faster the orbit turns.
                        val len = min(abs(v) * 0.45f, 1.1f)
                        val dir = sign(v)
                        val segments = 14
                        for (i in 0 until m) {
                            val head = loopOffset(i, pos.value, m)
                            val headSpot = orbitSpot(head, radiusPx, density)
                            if (headSpot.facing < -0.7f) continue
                            val accent = HomeCardAccents[(i % n) % HomeCardAccents.size]
                            var prev: Offset? = null
                            for (k in 0..segments) {
                                val f = k / segments.toFloat() // 0 = far tail, 1 = at the card
                                val dk = head + dir * len * (1f - f)
                                val s = orbitSpot(dk, radiusPx, density)
                                val p = Offset(cx + s.x, cy + s.y)
                                prev?.let {
                                    drawLine(accent.copy(alpha = 0.8f * f), it, p, strokeWidth = (2f + 10f * f) * density * s.scale, cap = StrokeCap.Round)
                                }
                                prev = p
                            }
                        }
                    }
                }
            }
            for (i in 0 until m) {
                val story = stories[i % n]
                key(i) {
                    OrbitCard(
                        story = story,
                        index = i,
                        ring = m,
                        front = front,
                        accent = HomeCardAccents[(i % n) % HomeCardAccents.size],
                        pos = pos,
                        radiusPx = radiusPx,
                        apiBaseUrl = apiBaseUrl,
                        font = font,
                        playLabel = playLabel,
                        onClick = {
                            touchTick++
                            val off = loopOffset(i, pos.value, m)
                            if (abs(off) < 0.3f) onOpen(story) else settle(kotlin.math.round(pos.value + off))
                        },
                    )
                }
            }
        }
        val selected = front % n
        val story = stories[selected]
        HomeStoryInfo(story, n, selected, font, playLabel, Icons.Filled.PlayArrow, animate = !reduceMotion) { onOpen(story) }
    }
}

/** One card riding the orbit. Its place, size and light are read per frame from the orbit position. */
@Composable
private fun OrbitCard(
    story: Story,
    index: Int,
    ring: Int,
    front: Int,
    accent: Color,
    pos: Animatable<Float, *>,
    radiusPx: Float,
    apiBaseUrl: String?,
    font: androidx.compose.ui.text.font.FontFamily,
    playLabel: String,
    onClick: () -> Unit,
) {
    val outer = RoundedCornerShape(24.dp)
    val inner = RoundedCornerShape(20.dp)
    val isFront = index == front
    Box(
        Modifier
            .zIndex(100f - abs(loopOffset(index, front.toFloat(), ring)) * 10f)
            .width(OrbitCardW)
            .height(OrbitCardH)
            .graphicsLayer {
                val d = loopOffset(index, pos.value, ring)
                val s = orbitSpot(d, radiusPx, density)
                translationX = s.x
                translationY = s.y
                scaleX = s.scale
                scaleY = s.scale
                alpha = ((s.facing + 0.7f) * 2f).coerceIn(0f, 1f) * loopEdgeAlpha(d, ring)
            }
            .drawBehind {
                if (isFront) {
                    val r = size.maxDimension * 0.65f
                    drawCircle(Brush.radialGradient(listOf(TwilightPalette.gold.copy(alpha = 0.45f), Color.Transparent), center, r), r, center)
                }
            }
            .clip(outer)
            .background(Color.White)
            .then(if (isFront) Modifier.border(3.dp, TwilightPalette.gold, outer) else Modifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = (story.title ?: story.theme).substringBefore(" — ").trim() }
            .padding(4.dp)
            .clip(inner)
            .drawWithContent {
                drawContent()
                // Cards round the side and back are dimmer; the front one is fully lit.
                val f = orbitSpot(loopOffset(index, pos.value, ring), radiusPx, density).facing
                val dim = (1f - (0.75f + 0.3f * max(f, 0f))).coerceIn(0f, 0.3f)
                if (dim > 0.01f) drawRect(Color.Black.copy(alpha = dim))
            },
    ) {
        HomeStoryCardContent(story, isFront, accent, apiBaseUrl, font, playLabel, clipPriority = homeClipPriority(index, front, ring))
    }
}
