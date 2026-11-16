package com.tamixa.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.domain.Story
import kotlin.math.PI
import kotlin.math.sin

/**
 * How a cover's title is dressed: colours of the title's gradient fill, its outline, an ornament above it and whether
 * it sits on a wooden plaque. Picked from the story's theme ([coverTitleThemeFor]), so new stories get a fitting look
 * without per-story code.
 */
data class CoverTitleTheme(
    val fill: List<Color>,
    val outline: Color,
    val ornament: String,
    val plaque: Boolean = false,
    /** Floating motes over the picture (e.g. dust in a library, pollen over a field). */
    val mote: Color = Color(0xFFFFF1CC),
)

private val GoldPlaque = CoverTitleTheme(listOf(Color(0xFFFFF0B3), Color(0xFFF5C24C), Color(0xFFC98A1E)), Color(0xFF3B2410), "✦", plaque = true)
private val LibraryRed = CoverTitleTheme(listOf(Color(0xFFFFE08A), Color(0xFFF5B83C), Color(0xFFE0502E)), Color(0xFF3A0E0A), "📖")
private val FarmGreen = CoverTitleTheme(listOf(Color(0xFFF7F3A0), Color(0xFFB9E05A), Color(0xFF3FA34D)), Color(0xFF13321A), "🌾", mote = Color(0xFFFFF6B0))
private val CityColour = CoverTitleTheme(listOf(Color(0xFFFFE066), Color(0xFFFF8A3D), Color(0xFFE94F8A)), Color(0xFF1B1F4A), "🚦", mote = Color(0xFFBFE8FF))
private val Mystery = CoverTitleTheme(listOf(Color(0xFFFFF3C4), Color(0xFFF2C14E), Color(0xFFB57A1A)), Color(0xFF1A1033), "🔔", mote = Color(0xFFFFE9A8))

/** The title look for [story], from words in its theme / category (falls back to the gold plaque). */
fun coverTitleThemeFor(story: Story): CoverTitleTheme {
    val t = (story.theme + " " + story.category.orEmpty()).lowercase()
    return when {
        "library" in t -> LibraryRed
        "farm" in t -> FarmGreen
        "city" in t || "safety" in t -> CityColour
        "play the story" in t -> Mystery
        else -> GoldPlaque
    }
}

/**
 * A story cover as a living movie poster: the cover (or its looping cover clip) fills the card and drifts slowly
 * (zoom 1.00–1.04 with a little parallax), a soft beam of light sweeps across and a few motes float; the Tamil title
 * sits large on the lower part, outlined and shaded, and settles in once when the card first shows. Motion runs only
 * while the card is on screen, and never with reduced motion. The caller handles taps (and the press effect).
 */
@Composable
fun CinematicStoryCover(
    story: Story,
    title: String,
    footerIcon: ImageVector,
    footer: String,
    apiBaseUrl: String?,
    modifier: Modifier = Modifier,
    width: Dp = 168.dp,
    height: Dp = 232.dp,
    theme: CoverTitleTheme = coverTitleThemeFor(story),
    /** 0 = still, 1 = full gentle motion. */
    motion: Float = 1f,
) {
    val reduceMotion = platformIsReduceMotionEnabled()
    var onScreen by remember { mutableStateOf(false) }
    val animate = onScreen && !reduceMotion && motion > 0f
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .width(width)
            .height(height)
            .onGloballyPositioned { onScreen = it.boundsInWindow().width > 1f }
            .shadow(10.dp, shape)
            .clip(shape)
            .background(Color(0xFF1A2238))
            .border(1.dp, Color(0xFFF5C24C).copy(alpha = 0.5f), shape),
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
            // Only an on-screen card may play its cover clip; offscreen ones show the still picture.
            StoryCoverImage(
                story = if (animate) story else story.copy(coverVideoUrl = null),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                apiBaseUrl = apiBaseUrl,
            )
        }
        if (animate) LightAndMotes(theme.mote, motion)
        // Fade so the title reads on any picture, without a separate panel.
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.40f to Color.Transparent,
                    0.72f to Color.Black.copy(alpha = 0.45f),
                    1f to Color.Black.copy(alpha = 0.85f),
                ),
            ),
        )
        PosterTitle(title, theme, footerIcon, footer, entrance = onScreen, still = reduceMotion)
    }
}

/** A sweeping beam of sunlight and a few floating motes; cheap canvas drawing, no blur. */
@Composable
private fun LightAndMotes(mote: Color, motion: Float) {
    val t by rememberInfiniteTransition(label = "coverLight").animateFloat(
        0f, 1f, infiniteRepeatable(tween(9_000, easing = LinearEasing)), label = "coverLightValue",
    )
    Canvas(Modifier.fillMaxSize()) {
        // Beam: a soft diagonal band moving across.
        val x = -size.width + t * size.width * 3f
        drawRect(
            Brush.linearGradient(
                0f to Color.Transparent,
                0.5f to Color.White.copy(alpha = 0.13f * motion),
                1f to Color.Transparent,
                start = Offset(x, 0f),
                end = Offset(x + size.width * 0.6f, size.height),
            ),
        )
        repeat(6) { i ->
            val seed = i * 0.6180339f
            val px = (seed % 1f)
            val py = ((seed * 1.7f + 0.2f) % 1f) - t * (0.25f + 0.1f * i)
            val y = ((py % 1f) + 1f) % 1f
            val sway = sin(2f * PI.toFloat() * (t * 2f + seed)) * 0.03f
            val fade = (minOf(y, 1f - y) * 5f).coerceIn(0f, 1f)
            drawCircle(
                mote.copy(alpha = 0.35f * fade * motion),
                radius = size.minDimension * (0.006f + 0.004f * (i % 3)),
                center = Offset((px + sway) * size.width, y * size.height * 0.75f),
            )
        }
    }
}

/** Large Tamil title: outline + gradient fill + shadow, an ornament above, the footer (category • time) below. */
@Composable
private fun PosterTitle(title: String, theme: CoverTitleTheme, footerIcon: ImageVector, footer: String, entrance: Boolean, still: Boolean) {
    val shown = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(entrance) { if (entrance && shown.value < 1f) shown.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    val size = when {
        title.length > 22 -> 19.sp
        title.length > 14 -> 21.sp
        else -> 24.sp
    }
    val base = TextStyle(fontSize = size, lineHeight = size * 1.25f, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp).graphicsLayer {
            alpha = shown.value
            val s = 0.9f + 0.1f * shown.value
            scaleX = s
            scaleY = s
            translationY = (1f - shown.value) * 24f
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "${theme.ornament}  ━━  ${theme.ornament}",
            color = theme.fill[1].copy(alpha = 0.9f), fontSize = 11.sp,
            style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 2f), 4f)),
        )
        Spacer(Modifier.height(2.dp))
        Box(
            Modifier
                .then(
                    if (theme.plaque) Modifier
                        .background(Brush.verticalGradient(listOf(Color(0xCC6B4423), Color(0xCC3E2614))), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFFE8C98E).copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                    else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Outline (drawn as a stroke) under the gradient-filled, shadowed letters: readable on any picture.
            Text(
                title, maxLines = 3,
                style = base.copy(color = theme.outline, drawStyle = Stroke(width = 7f, join = StrokeJoin.Round)),
            )
            Text(
                title, maxLines = 3,
                style = base.copy(
                    brush = Brush.verticalGradient(theme.fill),
                    shadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 3f), 6f),
                ),
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(footerIcon, null, tint = Color(0xFFF5C24C), modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(footer, color = Color(0xFFE8EAF2), fontSize = 11.sp, maxLines = 1)
        }
    }
}
