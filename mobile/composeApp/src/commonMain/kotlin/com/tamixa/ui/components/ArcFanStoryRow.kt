package com.tamixa.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.tamixa.domain.Story
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val PlayOrange = Color(0xFFFF9F1C)
private val PlayInk = Color(0xFF3B1D00)
private val TagTeal = Color(0xFF2A9D8F)
private val SparkGold = Color(0xFFFFF6C8)

/** Glow colours; each story gets one by its id so it stays the same every time. */
private val Accents = listOf(
    Color(0xFF3A86FF), Color(0xFF57B06A), Color(0xFF2A9D8F), Color(0xFFE76F51), Color(0xFFC8901C), Color(0xFF9B5DE5),
)

private val CardW = 136.dp
private val CardH = 184.dp

/** Card scale: the chosen card is big, its neighbours clearly smaller, the outer ones smaller still. */
private const val ScaleChosen = 1.14f
private const val ScaleNeighbour = 0.8f
private const val ScaleOuter = 0.68f
private const val FanDegrees = 12f
private const val PivotBelow = 3.4f
private const val AutoAdvanceMs = 4_500L

/**
 * Home row for interactive stories as a fan of cards held in a hand: cards sit on an arc around a pivot far below the
 * row; the chosen card stands up straight, grows and glows in its story's colour, and gold sparks burst when it
 * snaps into place. Drag to move through the fan (it follows the finger, then springs to the nearest card); tap a side
 * card to bring it up, tap the chosen card or the button to open. The row's background takes the chosen story's
 * colour. Moves on by itself when untouched. Everything reads the drag/snap position inside graphicsLayer/draw, so the
 * fan never recomposes per frame; still with reduced motion.
 */
@Composable
fun ArcFanStoryRow(
    stories: List<Story>,
    apiBaseUrl: String?,
    tagLabel: String,
    playLabel: String,
    onOpen: (Story) -> Unit,
    modifier: Modifier = Modifier,
) {
    val n = stories.size
    if (n == 0) return
    val reduceMotion = platformIsReduceMotionEnabled()
    val font = BalooThambiFont()
    val scope = rememberCoroutineScope()
    // Endless fan: the stories repeat around a ring of m cards, so neither side is ever empty.
    val m = n * loopCopies(n)
    // Fan position in cards (any real number); fractional while dragging or springing.
    val pos = remember(n) { Animatable(0f) }
    val ring by remember(n) { derivedStateOf { loopIndex(pos.value, m) } }
    var touchTick by remember { mutableIntStateOf(0) }
    // 0..1 progress of the spark burst after a snap (1 = finished / hidden).
    val spark = remember { Animatable(1f) }

    fun settle(target: Float) {
        scope.launch {
            if (reduceMotion) pos.snapTo(target)
            else {
                pos.animateTo(target, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow))
                spark.snapTo(0f)
                spark.animateTo(1f, tween(800, easing = LinearEasing))
            }
        }
    }

    LaunchedEffect(n, touchTick, reduceMotion) {
        if (reduceMotion || n < 2) return@LaunchedEffect
        while (true) {
            delay(AutoAdvanceMs)
            settle(kotlin.math.round(pos.value) + 1f)
        }
    }

    val clock: State<Float> = if (reduceMotion) remember { mutableFloatStateOf(0f) } else {
        rememberInfiniteTransition(label = "arcFan").animateFloat(
            0f, 1f, infiniteRepeatable(tween(1_800, easing = LinearEasing)), label = "arcFanPulse",
        )
    }
    val selected = ring % n
    val story = stories[selected]
    val accent by animateColorAsState(accentFor(story), tween(700), label = "arcFanAccent")
    val density = LocalDensity.current
    val cardWPx = with(density) { CardW.toPx() }

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(CardH + 84.dp)
                .drawBehind {
                    // The row glows softly in the chosen story's colour.
                    drawCircle(
                        Brush.radialGradient(listOf(accent.copy(alpha = 0.38f), Color.Transparent), Offset(size.width / 2f, size.height * 0.45f), size.width * 0.55f),
                        size.width * 0.55f, Offset(size.width / 2f, size.height * 0.45f),
                    )
                }
                .pointerInput(n) {
                    detectHorizontalDragGestures(
                        onDragStart = { touchTick++ },
                        onDragEnd = { settle(kotlin.math.round(pos.value)) },
                        onDragCancel = { settle(kotlin.math.round(pos.value)) },
                    ) { change, dx ->
                        change.consume()
                        scope.launch { pos.snapTo(pos.value - dx / (cardWPx * 0.85f)) }
                    }
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            for (i in 0 until m) {
                val s = stories[i % n]
                key(i) {
                    FanCard(
                        story = s,
                        index = i,
                        ring = m,
                        selected = ring,
                        pos = pos,
                        accent = accentFor(s),
                        apiBaseUrl = apiBaseUrl,
                        onClick = {
                            touchTick++
                            val off = loopOffset(i, pos.value, m)
                            if (abs(off) < 0.2f) onOpen(s) else settle(kotlin.math.round(pos.value + off))
                        },
                    )
                }
            }
            // Gold sparks bursting out of the chosen card after it snaps.
            if (!reduceMotion) {
                Canvas(Modifier.fillMaxWidth().height(CardH + 84.dp)) {
                    val p = spark.value
                    if (p >= 1f) return@Canvas
                    val c = Offset(size.width / 2f, 40.dp.toPx() + CardH.toPx() * 0.42f)
                    val reach = 110.dp.toPx() * p
                    val a = (1f - p)
                    for (k in 0 until 12) {
                        val ang = k / 12f * 2f * PI.toFloat()
                        val q = Offset(c.x + cos(ang) * reach, c.y + sin(ang) * reach * 0.75f + 20.dp.toPx() * p * p)
                        drawStar(q, (3f + 3f * (1f - p)).dp.toPx(), SparkGold.copy(alpha = a))
                    }
                }
            }
        }
        // Tag, title and the play button.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    tagLabel,
                    style = TextStyle(fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = Color.White),
                    modifier = Modifier.background(TagTeal, RoundedCornerShape(6.dp)).padding(horizontal = 7.dp, vertical = 1.dp),
                )
                Text(
                    (story.title ?: story.theme).substringBefore(" — ").removePrefix("[டெமோ]").trim(),
                    style = TextStyle(fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 23.sp, color = com.tamixa.ui.theme.TwilightPalette.ivory),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(contentAlignment = Alignment.Center) {
                // Soft ripple ring pulsing out of the button.
                if (!reduceMotion) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                val t = clock.value
                                scaleX = 1f + 0.35f * t
                                scaleY = 1f + 0.6f * t
                                alpha = 0.6f * (1f - t)
                            }
                            .background(PlayOrange, RoundedCornerShape(50)),
                    )
                }
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(PlayOrange)
                        .clickable(role = Role.Button, onClickLabel = playLabel) { onOpen(story) }
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = PlayInk, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(playLabel, style = TextStyle(fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = PlayInk))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(n) { i ->
                Box(
                    Modifier
                        .height(5.dp)
                        .width(if (i == selected) 18.dp else 5.dp)
                        .background(if (i == selected) accent else com.tamixa.ui.theme.TwilightPalette.mist.copy(alpha = 0.35f), RoundedCornerShape(50)),
                )
            }
        }
    }
}

/** One card in the fan. Its angle, size and glow come from its distance to the fan position (read per frame). */
@Composable
private fun FanCard(story: Story, index: Int, ring: Int, selected: Int, pos: Animatable<Float, *>, accent: Color, apiBaseUrl: String?, onClick: () -> Unit) {
    val title = (story.title ?: story.theme).substringBefore(" — ").trim()
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .padding(top = 40.dp)
            .zIndex(10f - abs(loopOffset(index, selected.toFloat(), ring)))
            .width(CardW)
            .height(CardH)
            // 1) Swing around a pivot far below the row: the fan.
            .graphicsLayer {
                val off = loopOffset(index, pos.value, ring)
                val near = 1f - min(abs(off), 1f)
                transformOrigin = TransformOrigin(0.5f, PivotBelow)
                rotationZ = off * FanDegrees
                translationY = -8.dp.toPx() * near
                alpha = (1f - abs(off) * 0.22f).coerceIn(0f, 1f) * loopEdgeAlpha(off, ring)
            }
            // 2) Grow around the card's own centre (scaling around the far pivot would shove it up and down).
            .graphicsLayer {
                val d = abs(loopOffset(index, pos.value, ring))
                val s = if (d <= 1f) ScaleChosen + (ScaleNeighbour - ScaleChosen) * d
                else ScaleNeighbour + (ScaleOuter - ScaleNeighbour) * min(d - 1f, 1f)
                scaleX = s
                scaleY = s
            }
            .drawBehind {
                // Glow in the story's colour behind the card that is up. It stays at full strength until the card is
                // almost halfway to the next one, so the neon does not fade out while a finger drags the fan.
                val near = ((1f - min(abs(loopOffset(index, pos.value, ring)), 1f)) * 1.8f).coerceAtMost(1f)
                if (near > 0.05f) {
                    val r = size.maxDimension * 0.75f
                    drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.55f * near), Color.Transparent), center, r), r, center)
                }
            }
            .clip(shape)
            .border(3.dp, Color(0xFFFFF6C8), shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = title },
    ) {
        // Only the card that is up plays its moving cover clip: Android allows just a few clips at once, and the side
        // cards would otherwise take those turns and leave the chosen card on its still picture.
        val active = index == selected
        StoryCoverImage(if (active) story else story.copy(coverVideoUrl = null), Modifier.fillMaxSize(), apiBaseUrl = apiBaseUrl)
    }
}

private fun accentFor(story: Story): Color = Accents[((story.id % Accents.size).toInt() + Accents.size) % Accents.size]

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStar(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r); lineTo(c.x + r * 0.25f, c.y - r * 0.25f); lineTo(c.x + r, c.y); lineTo(c.x + r * 0.25f, c.y + r * 0.25f)
        lineTo(c.x, c.y + r); lineTo(c.x - r * 0.25f, c.y + r * 0.25f); lineTo(c.x - r, c.y); lineTo(c.x - r * 0.25f, c.y - r * 0.25f); close()
    }
    drawPath(p, color)
}
