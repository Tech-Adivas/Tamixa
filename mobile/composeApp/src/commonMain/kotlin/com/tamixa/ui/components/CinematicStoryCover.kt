package com.tamixa.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.domain.Story

/**
 * How a cover's title is dressed: see-through glass letters with a tinted 3D edge. [tint] colours the glass and its
 * edge; picked from the story's theme ([coverTitleThemeFor]), so new stories get a fitting look without per-story code.
 * No board behind the title: the picture (or clip) shows around and through the letters.
 */
data class CoverTitleTheme(
    val tint: Color,
    /** The deepest colour of the extruded 3D edge. */
    val depth: Color,
)

private val GoldGlass = CoverTitleTheme(tint = Color(0xFFFFC94A), depth = Color(0xFF5A3200))
private val SkyGlass = CoverTitleTheme(tint = Color(0xFF7FD4FF), depth = Color(0xFF0E3A6B))

/** The title look for [story], from words in its theme / category: royal and history stories get gold glass. */
fun coverTitleThemeFor(story: Story): CoverTitleTheme {
    val t = (story.theme + " " + story.category.orEmpty()).lowercase()
    return when {
        "library" in t || "farm" in t || "city" in t || "safety" in t || "play the story" in t -> SkyGlass
        "festival" in t || "village" in t || "forest" in t || "nature" in t -> SkyGlass
        else -> GoldGlass
    }
}

// Painted wood and paper colours shared by the plaque, the button and the time badge.
private val WoodLight = Color(0xFFA9672C)
private val WoodMid = Color(0xFF85491B)
private val WoodDark = Color(0xFF5E3110)
private val WoodEdge = Color(0xFF3A1C07)
private val WoodGrain = Color(0xFF3A1C07)
private val Cream = Color(0xFFFFF4D8)

/**
 * A story cover as an illustrated storybook poster: the cover (or its looping cover clip) fills the card and drifts
 * very slowly; the Tamil title sits on a parchment scroll or a wooden sign, with a wooden "play" button below and a
 * wooden time badge in the corner. The title settles in once when the card first shows. Motion runs only while the
 * card is on screen, and never with reduced motion. The caller handles taps (and the press effect).
 */
@Composable
fun CinematicStoryCover(
    story: Story,
    title: String,
    footerIcon: ImageVector,
    footer: String,
    apiBaseUrl: String?,
    modifier: Modifier = Modifier,
    /** Small badge in the top-right corner (e.g. "10 நிமி"), shown with a clock icon; none when null. */
    cornerLabel: String? = null,
    width: Dp = 200.dp,
    height: Dp = 280.dp,
    theme: CoverTitleTheme = coverTitleThemeFor(story),
    /** 0 = still, 1 = full gentle motion. */
    motion: Float = 1f,
    /**
     * This card is the one in focus (e.g. centred in a carousel). Only the active card plays its cover clip, so at
     * most one video player runs; side cards show the still picture.
     */
    active: Boolean = true,
) {
    val reduceMotion = platformIsReduceMotionEnabled()
    var onScreen by remember { mutableStateOf(false) }
    val animate = onScreen && !reduceMotion && motion > 0f
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .width(width)
            .height(height)
            .onGloballyPositioned { onScreen = it.boundsInWindow().width > 1f }
            .shadow(10.dp, shape)
            .clip(shape)
            .background(Color(0xFF1A2238))
            .border(1.5.dp, Color(0xFFE9C987).copy(alpha = 0.8f), shape),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Living background: slow zoom and drift (offscreen / reduced motion = still).
        val drift = if (animate) {
            rememberInfiniteTransition(label = "coverDrift").animateFloat(
                0f, 1f, infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Reverse), label = "coverDriftValue",
            ).value
        } else 0f
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val s = 1f + 0.04f * drift * motion
                scaleX = s
                scaleY = s
                translationX = (drift - 0.5f) * 10f * motion
                translationY = (0.5f - drift) * 6f * motion
            },
        ) {
            // Only the on-screen, active card plays its cover clip (looping, muted); others show the still picture.
            StoryCoverImage(
                story = if (animate && active) story else story.copy(coverVideoUrl = null),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                apiBaseUrl = apiBaseUrl,
            )
        }
        // A soft shade under the lower part so the glass title and the button read on any picture.
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.45f to Color.Transparent,
                    0.75f to Color.Black.copy(alpha = 0.3f),
                    1f to Color.Black.copy(alpha = 0.55f),
                ),
            ),
        )
        PosterTitle(title, theme, footerIcon, footer, entrance = onScreen, still = reduceMotion)
        cornerLabel?.let { label ->
            Row(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .background(
                        Brush.verticalGradient(listOf(WoodDark.copy(alpha = 0.92f), WoodEdge.copy(alpha = 0.92f))),
                        RoundedCornerShape(50),
                    )
                    .border(1.dp, Color(0xFFD9A866).copy(alpha = 0.8f), RoundedCornerShape(50))
                    .padding(start = 6.dp, end = 9.dp, top = 3.dp, bottom = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Schedule, null, tint = Cream, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(label, color = Cream, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

/**
 * Large Tamil title in see-through 3D glass: a soft drop shadow on the picture, a tinted extruded edge stepping down
 * behind the letters, a translucent face, a crisp white rim and a gloss on the top half of every line. No board: the
 * cover shows around and through it. The wooden play button sits below. Settles in once; no shine sweep, no glow.
 */
@Composable
private fun PosterTitle(
    title: String,
    theme: CoverTitleTheme,
    footerIcon: ImageVector,
    footer: String,
    entrance: Boolean,
    still: Boolean,
) {
    val shown = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(entrance) { if (entrance && shown.value < 1f) shown.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
    // Sized so the longest word fits on a line: Tamil words never break in the middle.
    val longest = title.split(' ').maxOfOrNull { it.length } ?: 0
    val size = when {
        longest > 13 -> 17.sp
        longest > 10 || title.length > 26 -> 19.sp
        title.length > 18 -> 21.sp
        else -> 24.sp
    }
    val lineHeight = size * 1.22f
    val linePx = with(LocalDensity.current) { lineHeight.toPx() }
    val base = TextStyle(fontSize = size, lineHeight = lineHeight, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
    // Gradients repeat every line, so each line gets its own face shading and gloss.
    val face = Brush.verticalGradient(
        0f to Color.White.copy(alpha = 0.62f),
        0.55f to theme.tint.copy(alpha = 0.28f),
        1f to Color.White.copy(alpha = 0.42f),
        startY = 0f, endY = linePx, tileMode = TileMode.Repeated,
    )
    val gloss = Brush.verticalGradient(
        0f to Color.White.copy(alpha = 0.9f),
        0.42f to Color.White.copy(alpha = 0.15f),
        0.5f to Color.Transparent,
        1f to Color.Transparent,
        startY = 0f, endY = linePx, tileMode = TileMode.Repeated,
    )
    Column(
        Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 12.dp).graphicsLayer {
            alpha = shown.value
            val s = 0.9f + 0.1f * shown.value
            scaleX = s
            scaleY = s
            translationY = (1f - shown.value) * 24f
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), contentAlignment = Alignment.Center) {
            // 1. Soft drop shadow on the picture.
            Text(
                title, maxLines = 3, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer { translationY = 9f; translationX = 2f },
                style = base.copy(
                    color = Color.Black.copy(alpha = 0.35f),
                    shadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset.Zero, 10f),
                ),
            )
            // 2. Extruded edge: copies stepping down and right, from the tint into the deep colour (back to front).
            for (step in ExtrudeSteps downTo 1) {
                val k = step / ExtrudeSteps.toFloat()
                Text(
                    title, maxLines = 3, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer { translationY = step * 1.4f; translationX = step * 0.5f },
                    style = base.copy(color = lerp(theme.tint, theme.depth, 0.35f + 0.65f * k).copy(alpha = 0.9f)),
                )
            }
            // 3a. Thin dark edge round each letter, so see-through letters still read on bright pictures.
            Text(
                title, maxLines = 3, overflow = TextOverflow.Ellipsis,
                style = base.copy(color = theme.depth.copy(alpha = 0.85f), drawStyle = Stroke(width = 7f, join = StrokeJoin.Round)),
            )
            // 3. Translucent glass face.
            Text(title, maxLines = 3, overflow = TextOverflow.Ellipsis, style = base.copy(brush = face))
            // 4. Crisp white rim.
            Text(
                title, maxLines = 3, overflow = TextOverflow.Ellipsis,
                style = base.copy(color = Color.White.copy(alpha = 0.95f), drawStyle = Stroke(width = 2.6f, join = StrokeJoin.Round)),
            )
            // 5. Gloss over the top half of each line.
            Text(title, maxLines = 3, overflow = TextOverflow.Ellipsis, style = base.copy(brush = gloss))
        }
        Spacer(Modifier.height(10.dp))
        WoodenPlayButton(footerIcon, footer)
    }
}

/** How many layers make the 3D edge (each ~1.4 px deeper). */
private const val ExtrudeSteps = 5

/** Rounded wooden button: icon, label and a ▶; purely visual (the whole card is the tap target). */
@Composable
private fun WoodenPlayButton(icon: ImageVector, label: String) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .fillMaxWidth(0.92f)
            .height(38.dp)
            .shadow(4.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(WoodLight, WoodMid, WoodDark)))
            .drawBehind {
                // Wood grain and a soft top highlight, so it reads as carved wood rather than a flat pill.
                grainLines(count = 3, alpha = 0.18f)
                drawRect(Color.White.copy(alpha = 0.14f), size = Size(size.width, size.height * 0.35f))
            }
            .border(2.dp, WoodEdge, shape)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Cream, modifier = Modifier.size(19.dp))
        Text(
            label,
            color = Cream,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            softWrap = false,
            maxLines = 1,
            textAlign = TextAlign.Center,
            style = TextStyle(shadow = Shadow(WoodEdge, Offset(0f, 2f), 2f)),
            modifier = Modifier.weight(1f),
        )
        Icon(Icons.Filled.PlayArrow, null, tint = Cream, modifier = Modifier.size(19.dp))
    }
}

/** Gently wavy horizontal grain lines across the current draw area. */
private fun DrawScope.grainLines(count: Int, alpha: Float) {
    repeat(count) { i ->
        val y = size.height * (i + 1) / (count + 1)
        val wobble = size.height * 0.05f * if (i % 2 == 0) 1f else -1f
        val path = Path().apply {
            moveTo(0f, y)
            quadraticTo(size.width * 0.3f, y + wobble, size.width * 0.55f, y)
            quadraticTo(size.width * 0.8f, y - wobble, size.width, y + wobble * 0.5f)
        }
        drawPath(path, WoodGrain.copy(alpha = alpha), style = Stroke(1.dp.toPx()))
    }
}
