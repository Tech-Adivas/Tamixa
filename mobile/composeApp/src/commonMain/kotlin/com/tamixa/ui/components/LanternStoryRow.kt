package com.tamixa.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.baloo_thambi2_variable
import com.tamixa.domain.Story
import com.tamixa.ui.components.book.tamilLetters
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlinx.coroutines.launch
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import org.jetbrains.compose.resources.Font
import kotlin.math.PI
import kotlin.math.sin

private val RopeGold = Color(0xFFC9A46A)
private val LanternPaper = Color(0xFFFFE1A8)
private val LanternInk = Color(0xFF9B2F1F)
private val Glow = Color(0xFFFFCF5A)
private val ListenOrange = Color(0xFFFF9F1C)
private val ListenInk = Color(0xFF3B1D00)

private val CardW = 152.dp
private val Slot = 172.dp
private val PictureH = 150.dp
private val RowH = 312.dp
/** Smallest lantern name size (sp) when a long name is shrunk to fit. */
private const val MinNameSp = 9.5f
private val RopeTop = 10.dp
private const val SwayDegrees = 5f
private const val AutoAdvanceMs = 4_500L

/** Baloo Thambi 2 (Tamil display face, SIL OFL 1.1), bundled as a variable font in composeResources/font. */
@Composable
fun BalooThambiFont(): FontFamily = FontFamily(
    Font(Res.font.baloo_thambi2_variable, FontWeight.Bold),
    Font(Res.font.baloo_thambi2_variable, FontWeight.ExtraBold),
)

/**
 * Home "நீதிக் கதைகள்" row as a festival lantern string: each story's cover hangs from a golden rope and sways. Swiping
 * (or tapping a lantern) slides the rope with a spring so the chosen lantern is centred; it swells and glows. Below,
 * the chosen title bounces in letter by letter (lines break only between words) with a கேள் button. Tapping the
 * centred lantern or கேள் opens the story. Advances by itself every few seconds when untouched.
 *
 * Sway and glow read the shared clock inside graphicsLayer / drawBehind, so the swaying never recomposes; everything
 * is still with reduced motion.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanternStoryRow(
    stories: List<Story>,
    apiBaseUrl: String?,
    listenLabel: String,
    onOpen: (Story) -> Unit,
    modifier: Modifier = Modifier,
) {
    val n = stories.size
    if (n == 0) return
    val reduceMotion = platformIsReduceMotionEnabled()
    val font = BalooThambiFont()
    val scope = rememberCoroutineScope()
    // Endless string: the stories repeat around a ring of m lanterns, so there is never an empty end.
    val m = n * loopCopies(n)
    // Which lantern is centred (in lanterns, any real number); follows the finger, then springs to a whole lantern.
    val pos = remember(n) { Animatable(0f) }
    val ring by remember(n) { derivedStateOf { loopIndex(pos.value, m) } }
    var touchTick by remember { mutableIntStateOf(0) }
    val clock: State<Float> = if (reduceMotion) remember { mutableFloatStateOf(0f) } else {
        rememberInfiniteTransition(label = "lanterns").animateFloat(
            0f, 60f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "lanternClock",
        )
    }

    fun settle(target: Float) {
        scope.launch {
            if (reduceMotion) pos.snapTo(target)
            else pos.animateTo(target, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow))
        }
    }

    // Moves on by itself; any touch restarts the wait.
    LaunchedEffect(n, touchTick, reduceMotion) {
        if (reduceMotion || n < 2) return@LaunchedEffect
        while (true) {
            delay(AutoAdvanceMs)
            settle(kotlin.math.round(pos.value) + 1f)
        }
    }

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(RowH)
                .pointerInput(n) {
                    val slot = Slot.toPx()
                    detectHorizontalDragGestures(
                        onDragStart = { touchTick++ },
                        onDragEnd = { settle(kotlin.math.round(pos.value)) },
                        onDragCancel = { settle(kotlin.math.round(pos.value)) },
                    ) { change, dx ->
                        change.consume()
                        scope.launch { pos.snapTo(pos.value - dx / slot) }
                    }
                },
        ) {
            val density = LocalDensity.current
            val slotPx = with(density) { Slot.toPx() }
            val centreShift = with(density) { (maxWidth / 2 - CardW / 2).toPx() }
            // The rope: an endless run of sags between lanterns, scrolling with the position.
            Canvas(Modifier.fillMaxWidth().height(60.dp)) {
                val path = Path()
                val y = RopeTop.toPx()
                val phase = pos.value - kotlin.math.floor(pos.value)
                var x0 = centreShift + CardW.toPx() / 2 - phase * slotPx
                while (x0 > 0f) x0 -= slotPx
                path.moveTo(x0, y)
                while (x0 < size.width) {
                    val x1 = x0 + slotPx
                    path.quadraticTo((x0 + x1) / 2, y + 16.dp.toPx(), x1, y)
                    x0 = x1
                }
                drawPath(path, RopeGold, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            }
            for (i in 0 until m) {
                val story = stories[i % n]
                key(i) {
                    Lantern(
                        story = story,
                        index = i,
                        selected = i == ring,
                        clock = clock,
                        animate = !reduceMotion,
                        apiBaseUrl = apiBaseUrl,
                        font = font,
                        modifier = Modifier
                            .offset(y = RopeTop)
                            .graphicsLayer {
                                val off = loopOffset(i, pos.value, m)
                                translationX = centreShift + off * slotPx
                                alpha = loopEdgeAlpha(off, m)
                            },
                        onClick = {
                            touchTick++
                            val off = loopOffset(i, pos.value, m)
                            if (abs(off) < 0.3f) onOpen(story) else settle(kotlin.math.round(pos.value + off))
                        },
                    )
                }
            }
        }
        // Chosen title (bounces in) and the Listen button.
        val selected = ring % n
        val story = stories[selected]
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            key(story.id) {
                BouncingTitle(
                    title = (story.title ?: story.theme).substringBefore(" — ").trim(),
                    font = font,
                    animate = !reduceMotion,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ListenOrange)
                    .clickable(role = Role.Button, onClickLabel = listenLabel) { onOpen(story) }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Headphones, contentDescription = null, tint = ListenInk, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(listenLabel, style = TextStyle(fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = ListenInk))
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(n) { i ->
                Box(
                    Modifier
                        .height(6.dp)
                        .width(if (i == selected) 16.dp else 6.dp)
                        .background(if (i == selected) Color(0xFFE9C46A) else Color.White.copy(alpha = 0.35f), RoundedCornerShape(50)),
                )
            }
        }
    }
}

/** One lantern: a string from the rope, then the cover card with its label. Sways around the top of its string. */
@Composable
private fun Lantern(
    story: Story,
    index: Int,
    selected: Boolean,
    clock: State<Float>,
    animate: Boolean,
    apiBaseUrl: String?,
    font: FontFamily,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    // Alternate string lengths, like real festival strings.
    val stringLen = if (index % 2 == 0) 22.dp else 36.dp
    val grow by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow), label = "lanternGrow")
    val title = (story.title ?: story.theme).substringBefore(" — ").trim()
    Column(
        modifier
            .width(CardW)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 0f)
                if (animate) {
                    // Each lantern has its own rhythm (periods divide the 60 s clock, so the loop is seamless).
                    val period = 60f / (17 + index % 4)
                    rotationZ = sin(2f * PI.toFloat() * clock.value / period + index * 1.3f) * SwayDegrees
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.width(2.dp).height(stringLen).background(RopeGold))
        Column(
            Modifier
                .graphicsLayer {
                    val s = 0.9f + 0.18f * grow
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .drawBehind {
                    // Warm glow around the chosen lantern, gently pulsing.
                    if (grow > 0.01f) {
                        val pulse = if (animate) 0.85f + 0.15f * sin(2f * PI.toFloat() * clock.value / 2.5f) else 1f
                        val r = size.maxDimension * 0.9f
                        drawCircle(
                            Brush.radialGradient(listOf(Glow.copy(alpha = 0.55f * grow * pulse), Color.Transparent), center, r),
                            r, center,
                        )
                    }
                }
                .clip(RoundedCornerShape(14.dp))
                .background(LanternPaper)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
                .semantics { contentDescription = title },
        ) {
            StoryCoverImage(story, Modifier.width(CardW).height(PictureH), apiBaseUrl = apiBaseUrl)
            // The story's name on the lantern (two lines, same height on every lantern). Long Tamil words shrink the
            // text a step at a time until the whole name fits, so it is never cut off with "…".
            var nameSize by remember(title) { mutableFloatStateOf(13.5f) }
            Text(
                title,
                style = TextStyle(fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = nameSize.sp, lineHeight = (nameSize + 3f).sp, color = LanternInk),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                minLines = 2,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                onTextLayout = { layout -> if (layout.hasVisualOverflow && nameSize > MinNameSp) nameSize -= 0.5f },
            )
        }
    }
}

/**
 * The story title, each Tamil letter popping in after the one before. Words never split across lines (each word is
 * one unbreakable group in a FlowRow); the letters animate from a single progress value read in graphicsLayer.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BouncingTitle(title: String, font: FontFamily, animate: Boolean, modifier: Modifier) {
    val words = remember(title) { title.split(' ').filter { it.isNotBlank() }.map { tamilLetters(it) } }
    val total = remember(words) { words.sumOf { it.size }.coerceAtLeast(1) }
    val progress = remember(title) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(title) { if (animate) progress.animateTo(1f, tween(140 + total * 45, easing = LinearEasing)) }
    val style = TextStyle(fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 24.sp, color = Color.White)
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        var k = 0
        for (word in words) {
            Row {
                for (letter in word) {
                    val idx = k++
                    Text(
                        letter,
                        style = style,
                        modifier = Modifier.graphicsLayer {
                            // This letter's own 0..1 window inside the whole title's progress, with a little overshoot.
                            val p = (progress.value * (total + 3) - idx).coerceIn(0f, 1f)
                            val ease = 1f - (1f - p) * (1f - p)
                            alpha = p
                            translationY = (1f - ease) * -14.dp.toPx()
                            val s = 0.4f + 0.6f * ease + 0.12f * sin(PI.toFloat() * p)
                            scaleX = s
                            scaleY = s
                        },
                    )
                }
            }
        }
    }
}
