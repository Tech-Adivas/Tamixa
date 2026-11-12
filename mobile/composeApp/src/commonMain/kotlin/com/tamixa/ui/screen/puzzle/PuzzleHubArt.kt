package com.tamixa.ui.screen.puzzle

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.game.tangram.TangramLevel
import com.tamixa.ui.components.ThemedScreenBackground
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.theme.HeritagePalette
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.game.tangram.TangramLevels
import com.tamixa.ui.screen.memory.MemoryCardBack
import com.tamixa.ui.screen.memory.MemoryCardFace
import com.tamixa.ui.screen.tangram.TangramPieceColors
import com.tamixa.ui.screen.tangram.darken
import com.tamixa.ui.screen.tangram.drawGoldStar
import com.tamixa.ui.screen.tangram.lighten
import com.tamixa.ui.screen.tangram.toPath
import kotlin.math.min

/**
 * Art for the Puzzle hub: themed background and panels, glowing game cards, 3D illustrations, glossy 3D buttons
 * and glowing progress bars. Illustrations are drawn in code (no assets).
 * Continuous animations are read in the draw / layer phase only, so they never recompose the screen.
 */

internal object HubPalette {
    val bgTop = Color(0xFF2A1260)
    val bgMid = Color(0xFF1B0D49)
    val bgBottom = Color(0xFF0D0726)
    val glowPurple = Color(0xFF8B5CF6)
    val glowBlue = Color(0xFF3B82F6)
    val gold = Color(0xFFFFC857)
    val goldLight = Color(0xFFFFE9A8)
    /** Text on a themed card / panel. */
    val text: Color @Composable @ReadOnlyComposable get() = TamixaTheme.colors.textPrimary
    val textSoft: Color @Composable @ReadOnlyComposable get() = TamixaTheme.colors.textSecondary
}

/** Colours that give each game card its own identity within one design language. */
internal data class HubCardStyle(
    val glass: List<Color>,
    val glow: Color,
    val accentText: Color,
    val button: List<Color>,
    val buttonDepth: Color,
    val platform: Color,
    val progress: List<Color>,
)

/** Abacus Speed Maths: warm orange and turquoise glass with a green Play button. */
internal val AbacusHubStyle = HubCardStyle(
    glass = listOf(Color(0xFFFF9F1C).copy(alpha = 0.26f), Color(0xFF2EC4B6).copy(alpha = 0.28f), Color(0xFF14213D).copy(alpha = 0.6f)),
    glow = Color(0xFF4ADE80),
    accentText = Color(0xFFBBF7D0),
    button = listOf(Color(0xFFA7F3B5), Color(0xFF22C55E), Color(0xFF15803D)),
    buttonDepth = Color(0xFF14532D),
    platform = Color(0xFF4ADE80),
    progress = listOf(Color(0xFFBBF7D0), Color(0xFF22C55E)),
)

internal val MemoryHubStyle = HubCardStyle(
    glass = listOf(Color(0xFF22D3EE).copy(alpha = 0.30f), Color(0xFF1D4ED8).copy(alpha = 0.34f), Color(0xFF172554).copy(alpha = 0.55f)),
    glow = Color(0xFF22D3EE),
    accentText = Color(0xFF8AF3FF),
    button = listOf(Color(0xFF6EF0E0), Color(0xFF14C3D6), Color(0xFF0B8FB0)),
    buttonDepth = Color(0xFF075E78),
    platform = Color(0xFF22D3EE),
    progress = listOf(Color(0xFF7DF9FF), Color(0xFF14B8D6)),
)

internal val TangramHubStyle = HubCardStyle(
    glass = listOf(Color(0xFFA855F7).copy(alpha = 0.34f), Color(0xFFDB2777).copy(alpha = 0.30f), Color(0xFFF97316).copy(alpha = 0.30f)),
    glow = Color(0xFFFF8A5B),
    accentText = Color(0xFFFFC38A),
    button = listOf(Color(0xFFFFB86B), Color(0xFFFF7A45), Color(0xFFF0506E)),
    buttonDepth = Color(0xFFA62D46),
    platform = Color(0xFFFF9A3C),
    progress = listOf(Color(0xFFFFC16B), Color(0xFFFF5E7E)),
)

/** 0 → 1 forever when [animate]; a fixed value otherwise (reduced motion). */
@Composable
internal fun rememberLoop(animate: Boolean, durationMs: Int, reverse: Boolean = false, still: Float = 0.5f): State<Float> {
    if (!animate) return remember { mutableFloatStateOf(still) }
    return rememberInfiniteTransition(label = "hubLoop").animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(durationMs, easing = LinearEasing), if (reverse) RepeatMode.Reverse else RepeatMode.Restart),
        label = "hubLoopValue",
    )
}

// ---------------------------------------------------------------------------------------------
// Background
// ---------------------------------------------------------------------------------------------

/**
 * Screen background for the game / Daily screens. It used to be a midnight fantasy sky; it now draws the active
 * theme's background (Pastel Sky or the Ancient scene) so these screens match the rest of the app.
 * [animate] and [lowEnd] are kept for the call sites; the themed background is static.
 */
@Composable
internal fun FantasyBackground(
    @Suppress("UNUSED_PARAMETER") animate: Boolean,
    @Suppress("UNUSED_PARAMETER") lowEnd: Boolean,
    modifier: Modifier = Modifier,
) {
    ThemedScreenBackground(modifier.fillMaxSize(), textScrim = true)
}

/** Themed card for the game / Daily screens (replaces the dark glass panel). Modern adds a soft [glow] rim. */
@Composable
internal fun HubPanel(
    modifier: Modifier = Modifier,
    glow: Color = HubPalette.glowPurple,
    corner: Dp = 24.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier
            .themedCard(shape)
            .then(
                if (TamixaTheme.isAncient) Modifier
                else Modifier.border(2.dp, Brush.linearGradient(listOf(glow.copy(alpha = 0.7f), Color.White, glow.copy(alpha = 0.45f))), shape),
            ),
        content = content,
    )
}

/**
 * Game card surface. Modern: frosted white tinted with the game's own colours, with a breathing neon edge when
 * [pulse] is given. Ancient: the ivory, gold-rimmed heritage card.
 */
@Composable
internal fun Modifier.hubCard(style: HubCardStyle, corner: Dp, pulse: State<Float>? = null): Modifier {
    val shape = RoundedCornerShape(corner)
    if (TamixaTheme.isAncient) return themedCard(shape)
    return this
        .then(if (pulse != null) Modifier.drawBehind { drawNeonBorder(style.glow, corner.toPx(), pulse.value) } else Modifier)
        .clip(shape)
        .background(Color.White.copy(alpha = 0.86f))
        .background(Brush.linearGradient(listOf(style.glow.copy(alpha = 0.20f), Color.White.copy(alpha = 0.3f), style.platform.copy(alpha = 0.16f))))
        .border(1.5.dp, Brush.linearGradient(listOf(style.glow, style.glow.copy(alpha = 0.35f), style.glow)), shape)
}

/** Pulsing placeholder in the theme's card colour. */
@Composable
internal fun HubSkeleton(modifier: Modifier, corner: Dp = 22.dp) {
    val fill = TamixaTheme.colors.cardFill
    val a by rememberInfiniteTransition(label = "hubSkeleton").animateFloat(
        0.45f, 0.9f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "hubSkeletonAlpha",
    )
    Box(modifier.graphicsLayer { alpha = a }.background(fill, RoundedCornerShape(corner)))
}

internal fun DrawScope.drawSparkle(c: Offset, r: Float, color: Color) {
    val stroke = r * 0.28f
    drawLine(color, c - Offset(r, 0f), c + Offset(r, 0f), strokeWidth = stroke)
    drawLine(color, c - Offset(0f, r), c + Offset(0f, r), strokeWidth = stroke)
    drawCircle(color.copy(alpha = color.alpha * 0.35f), r * 0.6f, c)
}

// ---------------------------------------------------------------------------------------------
// Header star
// ---------------------------------------------------------------------------------------------

/** Golden star that gently pulses, with two little sparkles around it. */
@Composable
internal fun SparklingStar(animate: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val pulse = rememberLoop(animate, durationMs = 1_400, reverse = true)
    Canvas(modifier.size(size)) {
        val p = pulse.value
        val r = this.size.minDimension * 0.36f * (0.94f + 0.08f * p)
        drawCircle(
            Brush.radialGradient(listOf(HubPalette.gold.copy(alpha = 0.45f), Color.Transparent), center, this.size.minDimension * 0.6f),
            radius = this.size.minDimension * 0.6f,
        )
        rotate(-8f + 8f * p) { drawGoldStar(center, r) }
        drawSparkle(Offset(this.size.width * 0.9f, this.size.height * 0.12f), this.size.minDimension * 0.1f, Color.White.copy(alpha = 0.4f + 0.6f * p))
        drawSparkle(Offset(this.size.width * 0.08f, this.size.height * 0.85f), this.size.minDimension * 0.07f, HubPalette.goldLight.copy(alpha = 1f - 0.6f * p))
    }
}

/** Short golden underline that glows under the header. */
@Composable
internal fun GoldUnderline(modifier: Modifier = Modifier) {
    Canvas(modifier.height(10.dp)) {
        val y = size.height / 2
        val fade = Brush.horizontalGradient(listOf(Color.Transparent, HubPalette.gold, HubPalette.goldLight, HubPalette.gold, Color.Transparent))
        drawLine(Brush.horizontalGradient(listOf(Color.Transparent, HubPalette.gold.copy(alpha = 0.35f), Color.Transparent)), Offset(0f, y), Offset(size.width, y), strokeWidth = size.height)
        drawLine(fade, Offset(0f, y), Offset(size.width, y), strokeWidth = size.height * 0.32f)
    }
}

// ---------------------------------------------------------------------------------------------
// Card glow, progress, button
// ---------------------------------------------------------------------------------------------

/** Neon border: a crisp line plus softer halos outside the card; [pulse] 0..1 breathes the halo. */
internal fun DrawScope.drawNeonBorder(glow: Color, corner: Float, pulse: Float) {
    // Soft drop shadow for depth.
    for (k in 1..3) {
        drawRoundRect(
            Color.Black.copy(alpha = 0.10f),
            topLeft = Offset(-k * 2f, k * 6f),
            size = Size(size.width + k * 4f, size.height),
            cornerRadius = CornerRadius(corner + k * 2f),
        )
    }
    for (k in 1..4) {
        val grow = k * 4f
        drawRoundRect(
            glow.copy(alpha = (0.16f - k * 0.03f) * (0.55f + 0.45f * pulse)),
            topLeft = Offset(-grow, -grow),
            size = Size(size.width + grow * 2, size.height + grow * 2),
            cornerRadius = CornerRadius(corner + grow),
            style = Stroke(width = 5f),
        )
    }
}

/** Glowing progress bar; [fraction] animates smoothly whenever it changes. */
@Composable
internal fun GlowProgressBar(fraction: Float, colors: List<Color>, glow: Color, modifier: Modifier = Modifier) {
    val shown by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(900), label = "hubProgress")
    val track = TamixaTheme.colors.progressTrack
    val trackBorder = TamixaTheme.colors.divider
    Canvas(modifier.fillMaxWidth().height(14.dp)) {
        val h = size.height * 0.7f
        val top = (size.height - h) / 2
        val corner = CornerRadius(h / 2)
        drawRoundRect(track, Offset(0f, top), Size(size.width, h), corner)
        drawRoundRect(trackBorder, Offset(0f, top), Size(size.width, h), corner, style = Stroke(width = 1.5f))
        val fill = size.width * shown
        if (fill > 0f) {
            val wFill = fill.coerceAtLeast(h)
            drawRoundRect(glow.copy(alpha = 0.30f), Offset(-3f, top - 3f), Size(wFill + 6f, h + 6f), CornerRadius(h))
            drawRoundRect(Brush.horizontalGradient(colors, 0f, wFill), Offset(0f, top), Size(wFill, h), corner)
            drawRoundRect(Color.White.copy(alpha = 0.45f), Offset(h * 0.4f, top + h * 0.18f), Size((wFill - h * 0.8f).coerceAtLeast(0f), h * 0.22f), CornerRadius(h))
            drawCircle(Color.White.copy(alpha = 0.9f), h * 0.32f, Offset(wFill - h * 0.5f, top + h / 2))
        }
    }
}

/** Glossy 3D game button: coloured depth layer under a gradient face that sinks and shrinks when pressed. */
@Composable
internal fun Play3DButton(
    label: String,
    style: HubCardStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = label,
    /** The ▶ icon; off for buttons that are not "play" actions (hint, replay, menus). */
    showIcon: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 700f), label = "playPress")
    val shape = RoundedCornerShape(22.dp)
    val depth = 6.dp
    // Modern keeps each game's own colours; Ancient uses the heritage emerald face with a bright gold rim.
    val ancient = TamixaTheme.isAncient
    val face = if (ancient) TamixaTheme.colors.primaryButton else style.button
    val side = if (ancient) HeritagePalette.emeraldDeep else style.buttonDepth
    val rim = if (ancient) TamixaTheme.colors.primaryButtonBorder else Color.White.copy(alpha = 0.45f)
    val labelColor = if (ancient) TamixaTheme.colors.primaryButtonText else Color.White
    Box(
        modifier
            .fillMaxWidth()
            .height(62.dp)
            .graphicsLayer {
                val s = 1f - 0.04f * press
                scaleX = s
                scaleY = s
            }
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        // Glow + depth (the "side" of the button).
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = depth)
                .background(side, shape),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(62.dp - depth)
                .graphicsLayer { translationY = depth.toPx() * press }
                .background(Brush.verticalGradient(face), shape)
                .border(if (ancient) 2.dp else 1.5.dp, rim, shape),
            contentAlignment = Alignment.Center,
        ) {
            // Gloss on the upper half.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.48f)
                    .padding(start = 10.dp, end = 10.dp, top = 3.dp)
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.06f))), RoundedCornerShape(50)),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (showIcon) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = labelColor, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.size(6.dp))
                }
                Text(
                    label,
                    style = TextStyle(
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        shadow = Shadow(side.copy(alpha = 0.8f), Offset(0f, 3f), 4f),
                    ),
                    color = labelColor,
                    maxLines = 1,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Illustrations
// ---------------------------------------------------------------------------------------------

/** Glowing disc the illustrations hover above. */
@Composable
internal fun GlowPlatform(color: Color, pulse: State<Float>, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val p = pulse.value
        val cx = size.width / 2
        val cy = size.height * 0.80f
        val rx = size.width * 0.44f
        val ry = size.height * 0.11f
        drawOval(
            Brush.radialGradient(listOf(color.copy(alpha = 0.55f + 0.2f * p), Color.Transparent), Offset(cx, cy), rx * 1.25f),
            topLeft = Offset(cx - rx * 1.3f, cy - ry * 2.6f), size = Size(rx * 2.6f, ry * 5.2f),
        )
        drawOval(
            Brush.verticalGradient(listOf(color.lighten(0.25f), color.darken(0.45f)), cy - ry, cy + ry),
            topLeft = Offset(cx - rx, cy - ry), size = Size(rx * 2, ry * 2),
        )
        drawOval(Color.White.copy(alpha = 0.55f), topLeft = Offset(cx - rx, cy - ry), size = Size(rx * 2, ry * 2), style = Stroke(width = 2.5f))
        drawOval(
            color.lighten(0.5f).copy(alpha = 0.6f),
            topLeft = Offset(cx - rx * 0.7f, cy - ry * 0.65f), size = Size(rx * 1.4f, ry * 1.3f), style = Stroke(width = 1.5f),
        )
    }
}

/** Three tilted memory cards (one face down, a matching duck pair) floating above a cyan platform. */
@Composable
internal fun MemoryMatchHubArt(float: State<Float>, pulse: State<Float>, size: Dp) {
    val card = size * 0.40f
    val duck = "🐥"
    val tint = Color(0xFFFFF4C2)
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        GlowPlatform(MemoryHubStyle.platform, pulse, Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = (-6f + 12f * float.value) * density - size.toPx() * 0.08f },
            contentAlignment = Alignment.Center,
        ) {
            MemoryCardBack(
                card,
                Modifier.graphicsLayer {
                    translationX = -card.toPx() * 0.62f; translationY = card.toPx() * 0.1f
                    rotationZ = -16f; rotationY = 18f; cameraDistance = 10f * density
                },
            )
            MemoryCardFace(
                duck, tint, card, matched = true,
                modifier = Modifier.graphicsLayer {
                    translationX = card.toPx() * 0.62f; translationY = card.toPx() * 0.1f
                    rotationZ = 16f; rotationY = -18f; cameraDistance = 10f * density
                },
            )
            MemoryCardFace(
                duck, tint, card * 1.12f, matched = true,
                modifier = Modifier.graphicsLayer { translationY = -card.toPx() * 0.12f; rotationX = 8f; cameraDistance = 10f * density },
            )
        }
    }
}

/** A seven-piece tangram square with raised, bevelled pieces floating above an orange platform. */
@Composable
internal fun TangramHubArt(float: State<Float>, pulse: State<Float>, size: Dp) {
    val level = remember { TangramLevels.all.firstOrNull { it.shapeKey == "square" } ?: TangramLevels.all.first() }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        GlowPlatform(TangramHubStyle.platform, pulse, Modifier.fillMaxSize())
        Canvas(
            Modifier
                .fillMaxSize()
                .padding(start = size * 0.2f, end = size * 0.2f, top = size * 0.1f, bottom = size * 0.32f)
                .graphicsLayer { translationY = (-6f + 12f * float.value) * density },
        ) {
            drawRaisedTangram(level, Rect(0f, 0f, this.size.width, this.size.height))
        }
    }
}

private fun DrawScope.drawRaisedTangram(level: TangramLevel, rect: Rect) {
    val unit = min(rect.width / level.width.toFloat(), rect.height / level.height.toFloat())
    val ox = rect.left + (rect.width - level.width.toFloat() * unit) / 2f
    val oy = rect.top + (rect.height - level.height.toFloat() * unit) / 2f
    val polys = level.slots.map { slot ->
        slot.polygon.map { v -> Offset(ox + v.x.toFloat() * unit, oy + (level.height.toFloat() - v.y.toFloat()) * unit) }
    }
    val depth = unit * 0.12f
    // Shadow, then the sides (extruded copy), then the top faces.
    polys.forEach { poly -> drawPath(poly.map { it + Offset(depth * 0.6f, depth * 2.2f) }.toPath(), Color.Black.copy(alpha = 0.28f)) }
    polys.forEachIndexed { i, poly ->
        val color = TangramPieceColors[i % TangramPieceColors.size]
        drawPath(poly.map { it + Offset(0f, depth) }.toPath(), color.darken(0.38f))
    }
    polys.forEachIndexed { i, poly ->
        val color = TangramPieceColors[i % TangramPieceColors.size]
        val minX = poly.minOf { it.x }
        val minY = poly.minOf { it.y }
        val maxX = poly.maxOf { it.x }
        val maxY = poly.maxOf { it.y }
        val path = poly.toPath()
        drawPath(path, Brush.linearGradient(listOf(color.lighten(0.3f), color, color.darken(0.12f)), Offset(minX, minY), Offset(maxX, maxY)))
        drawPath(path, Color.White.copy(alpha = 0.6f), style = Stroke(width = 1.6f, join = StrokeJoin.Round))
        drawPath(path, color.darken(0.4f).copy(alpha = 0.35f), style = Stroke(width = 0.8f, join = StrokeJoin.Round))
    }
}

internal val WordDetectiveHubStyle = HubCardStyle(
    glass = listOf(Color(0xFF6366F1).copy(alpha = 0.32f), Color(0xFF4338CA).copy(alpha = 0.34f), Color(0xFF1E1B4B).copy(alpha = 0.55f)),
    glow = Color(0xFF818CF8),
    accentText = Color(0xFFC7D2FE),
    button = listOf(Color(0xFFA5B4FC), Color(0xFF6366F1), Color(0xFF4338CA)),
    buttonDepth = Color(0xFF312E81),
    platform = Color(0xFF818CF8),
    progress = listOf(Color(0xFFC7D2FE), Color(0xFF6366F1)),
)

/** A small glowing letter grid (English + Tamil tiles) with a found word and a magnifying glass. */
@Composable
internal fun WordDetectiveHubArt(float: State<Float>, pulse: State<Float>, size: Dp) {
    val tiles = listOf("C", "A", "T", "பூ", "னை", "D", "O", "G", "யா")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        GlowPlatform(WordDetectiveHubStyle.platform, pulse, Modifier.fillMaxSize())
        Box(
            Modifier.fillMaxSize().graphicsLayer { translationY = (-6f + 12f * float.value) * density - size.toPx() * 0.08f },
            contentAlignment = Alignment.Center,
        ) {
            val cell = size * 0.2f
            androidx.compose.foundation.layout.Column {
                for (r in 0 until 3) Row {
                    for (c in 0 until 3) {
                        val found = r == 0
                        Box(
                            Modifier
                                .size(cell)
                                .padding(cell * 0.06f)
                                .background(
                                    if (found) Brush.verticalGradient(listOf(Color(0xFFFFE08A), Color(0xFFFFB347)))
                                    else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.9f), Color(0xFFC7D2FE))),
                                    RoundedCornerShape(cell * 0.22f),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(tiles[r * 3 + c], color = Color(0xFF1E1B4B), style = TextStyle(fontSize = (cell.value * 0.4f).sp, fontWeight = FontWeight.ExtraBold), maxLines = 1)
                        }
                    }
                }
            }
            Text("🔍", fontSize = (size.value * 0.3f).sp, modifier = Modifier.align(Alignment.BottomEnd).graphicsLayer { rotationZ = -15f + 20f * pulse.value })
        }
    }
}
