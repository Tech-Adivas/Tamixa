package com.tamixa.ui.screen.tangram

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Storybook palette for the Tangram screens (bright, warm; never the dark app starfield). */
internal object StorybookColors {
    val cream = Color(0xFFFFF7E6)
    val parchment = Color(0xFFFDEFD3)
    val parchmentDeep = Color(0xFFF6E1B8)
    val gold = Color(0xFFE8B54A)
    val goldDeep = Color(0xFFC48A2C)
    val goldLight = Color(0xFFFFD978)
    val brown = Color(0xFF6B4423)
    val brownSoft = Color(0xFF8A6243)
    val woodLight = Color(0xFFC98B52)
    val woodDark = Color(0xFF8E5631)
    val skyTop = Color(0xFF6CC4F5)
    val skyMid = Color(0xFFA9DEFF)
    val skyLow = Color(0xFFE3F5FF)
    val hillBack = Color(0xFFA6DD8E)
    val hillMid = Color(0xFF7FCB6E)
    val hillFront = Color(0xFF5DB55A)
    val castle = Color(0xFFF3E6FA)
    val castleShade = Color(0xFFDCC8EE)
    val castleRoof = Color(0xFF9B7BE0)
    val silhouette = Color(0xFFCBC0E2)
    val silhouetteLine = Color(0xFF8B79BF)
    val foxOrange = Color(0xFFFF8F3A)
    val foxOrangeDark = Color(0xFFE06A1C)
    val wizardPurple = Color(0xFF7B4FD6)
    val wizardPurpleDark = Color(0xFF5A35A8)
}

/** Bright piece colours, one per piece id (sky, orange, pink, navy, yellow, mint, coral). */
internal val StorybookPieceColors = listOf(
    Color(0xFF4FB3F6), // large 1 — sky blue
    Color(0xFFFF9A3C), // large 2 — orange
    Color(0xFFFF6FA8), // medium — pink
    Color(0xFF3B4FB0), // small 1 — navy
    Color(0xFFFFD23F), // small 2 — yellow
    Color(0xFF4FD1A5), // square — mint
    Color(0xFFFF7B6B), // parallelogram — coral
)

internal fun Color.lighten(f: Float): Color = Color(red + (1 - red) * f, green + (1 - green) * f, blue + (1 - blue) * f, alpha)
/** Greyed, opaque version of a button colour for the disabled state. */
internal fun Color.mutedForDisabled(): Color {
    val grey = red * 0.3f + green * 0.59f + blue * 0.11f
    return Color(grey + (red - grey) * 0.35f, grey + (green - grey) * 0.35f, grey + (blue - grey) * 0.35f, 1f).lighten(0.25f)
}

internal fun Color.darken(f: Float): Color = Color(red * (1 - f), green * (1 - f), blue * (1 - f), alpha)

// ---------------------------------------------------------------------------------------------
// Background: sky, drifting clouds, hills with flowers, a little castle.
// ---------------------------------------------------------------------------------------------

@Composable
internal fun StorybookBackground(modifier: Modifier = Modifier) {
    val drift by rememberInfiniteTransition(label = "clouds").animateFloat(
        0f, 1f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "cloudDrift",
    )
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(StorybookColors.skyTop, StorybookColors.skyMid, StorybookColors.skyLow)))
        // Soft sun glow.
        drawCircle(
            Brush.radialGradient(listOf(Color(0x66FFF3B0), Color.Transparent), center = Offset(size.width * 0.85f, size.height * 0.08f), radius = size.width * 0.45f),
            radius = size.width * 0.45f,
            center = Offset(size.width * 0.85f, size.height * 0.08f),
        )
        val w = size.width
        listOf(Triple(0.10f, 0.10f, 1.0f), Triple(0.62f, 0.16f, 0.8f), Triple(0.35f, 0.27f, 0.65f), Triple(0.88f, 0.33f, 0.55f)).forEachIndexed { i, (x, y, s) ->
            val dx = ((x + drift * (0.25f + i * 0.08f)) % 1.2f) - 0.1f
            drawCloud(Offset(w * dx, size.height * y), w * 0.13f * s)
        }
        drawCastle(Offset(w * 0.74f, size.height * 0.80f), w * 0.30f)
        drawHill(size.height * 0.80f, size.height * 0.06f, StorybookColors.hillBack, phase = 0.3f)
        drawHill(size.height * 0.87f, size.height * 0.05f, StorybookColors.hillMid, phase = 1.4f)
        drawHill(size.height * 0.93f, size.height * 0.04f, StorybookColors.hillFront, phase = 2.2f)
        // Flowers on the front hills.
        val flowerColors = listOf(Color(0xFFFF6FA8), Color(0xFFFFD23F), Color(0xFFFFFFFF), Color(0xFFB18CFF))
        for (i in 0 until 14) {
            val fx = w * ((i * 0.0731f + 0.02f) % 1f)
            val fy = size.height * (0.89f + ((i * 37) % 9) / 100f)
            drawFlower(Offset(fx, fy), w * 0.012f, flowerColors[i % flowerColors.size])
        }
    }
}

private fun DrawScope.drawCloud(c: Offset, r: Float) {
    val col = Color.White.copy(alpha = 0.92f)
    drawCircle(col, r, c)
    drawCircle(col, r * 0.75f, c + Offset(-r * 0.95f, r * 0.25f))
    drawCircle(col, r * 0.8f, c + Offset(r * 0.95f, r * 0.2f))
    drawRoundRect(col, topLeft = Offset(c.x - r * 1.6f, c.y), size = Size(r * 3.2f, r * 0.9f), cornerRadius = CornerRadius(r * 0.45f))
}

private fun DrawScope.drawHill(top: Float, amp: Float, color: Color, phase: Float) {
    val path = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, top)
        val steps = 24
        for (i in 0..steps) {
            val x = size.width * i / steps
            val y = top - amp * sin(i / steps.toFloat() * 2f * PI.toFloat() + phase)
            lineTo(x, y)
        }
        lineTo(size.width, size.height)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawFlower(c: Offset, r: Float, color: Color) {
    for (k in 0 until 5) {
        val a = k / 5f * 2f * PI.toFloat()
        drawCircle(color, r, c + Offset(cos(a), sin(a)) * r)
    }
    drawCircle(Color(0xFFFFB300), r * 0.7f, c)
}

private fun DrawScope.drawCastle(base: Offset, width: Float) {
    val h = width * 0.8f
    val body = Rect(base.x - width * 0.32f, base.y - h * 0.55f, base.x + width * 0.32f, base.y)
    drawRect(StorybookColors.castle, body.topLeft, body.size)
    // Towers.
    listOf(-0.42f, 0.42f, 0f).forEachIndexed { i, fx ->
        val tw = width * if (i == 2) 0.2f else 0.16f
        val th = h * if (i == 2) 0.95f else 0.75f
        val left = base.x + width * fx - tw / 2
        drawRect(if (i == 2) StorybookColors.castle else StorybookColors.castleShade, Offset(left, base.y - th), Size(tw, th))
        val roof = Path().apply {
            moveTo(left - tw * 0.15f, base.y - th)
            lineTo(left + tw / 2, base.y - th - tw * 1.1f)
            lineTo(left + tw * 1.15f, base.y - th)
            close()
        }
        drawPath(roof, StorybookColors.castleRoof)
        drawRoundRect(StorybookColors.castleRoof.copy(alpha = 0.5f), Offset(left + tw * 0.35f, base.y - th * 0.7f), Size(tw * 0.3f, tw * 0.45f), CornerRadius(tw * 0.15f))
        // Flag.
        val tip = Offset(left + tw / 2, base.y - th - tw * 1.1f)
        drawLine(StorybookColors.brownSoft, tip, tip + Offset(0f, -tw * 0.5f), strokeWidth = 2f)
        drawPath(
            Path().apply { moveTo(tip.x, tip.y - tw * 0.5f); lineTo(tip.x + tw * 0.4f, tip.y - tw * 0.38f); lineTo(tip.x, tip.y - tw * 0.26f); close() },
            Color(0xFFFF6FA8),
        )
    }
    drawRoundRect(StorybookColors.castleRoof.copy(alpha = 0.55f), Offset(base.x - width * 0.06f, base.y - h * 0.25f), Size(width * 0.12f, h * 0.25f), CornerRadius(width * 0.06f, width * 0.06f))
}

// ---------------------------------------------------------------------------------------------
// Stars, cards, signboard
// ---------------------------------------------------------------------------------------------

internal fun starPath(center: Offset, outer: Float, inner: Float = outer * 0.45f, points: Int = 5): Path = Path().apply {
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outer else inner
        val a = -PI.toFloat() / 2 + i * PI.toFloat() / points
        val p = center + Offset(cos(a), sin(a)) * r
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

internal fun DrawScope.drawGoldStar(center: Offset, r: Float, alpha: Float = 1f) {
    drawPath(starPath(center, r), Brush.radialGradient(listOf(StorybookColors.goldLight, StorybookColors.gold), center, r), alpha = alpha)
    drawPath(starPath(center, r), StorybookColors.goldDeep.copy(alpha = alpha), style = Stroke(width = r * 0.12f))
}

/** Cream card with a golden border and soft shadow. */
@Composable
internal fun CreamCard(
    modifier: Modifier = Modifier,
    corner: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier
            .shadow(6.dp, shape, ambientColor = StorybookColors.brown.copy(alpha = 0.3f), spotColor = StorybookColors.brown.copy(alpha = 0.3f))
            .background(Brush.verticalGradient(listOf(StorybookColors.cream, StorybookColors.parchment)), shape)
            .border(2.dp, StorybookColors.gold, shape),
        content = content,
    )
}

/** Circular cream back button with a brown arrow. */
@Composable
internal fun StorybookBackButton(onClick: () -> Unit, contentDescription: String) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = StorybookColors.cream,
        border = BorderStroke(2.dp, StorybookColors.gold),
        shadowElevation = 4.dp,
        modifier = Modifier.size(48.dp).semantics { this.contentDescription = contentDescription },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = StorybookColors.brown, modifier = Modifier.size(26.dp))
        }
    }
}

/** Wooden signboard title with little stars and leaves around it. */
@Composable
internal fun WoodenSignTitle(text: String, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            // Leaves on both ends.
            val leaf = Color(0xFF5DB55A)
            for ((x, flip) in listOf(0.06f to -1f, 0.94f to 1f)) {
                val c = Offset(size.width * x, size.height * 0.62f)
                rotate(35f * flip, c) {
                    drawOval(leaf, topLeft = c + Offset(-size.height * 0.12f, -size.height * 0.26f), size = Size(size.height * 0.24f, size.height * 0.52f))
                }
                rotate(-25f * flip, c) {
                    drawOval(leaf.darken(0.15f), topLeft = c + Offset(-size.height * 0.1f, -size.height * 0.22f), size = Size(size.height * 0.2f, size.height * 0.44f))
                }
            }
            drawGoldStar(Offset(size.width * 0.12f, size.height * 0.16f), size.height * 0.13f)
            drawGoldStar(Offset(size.width * 0.88f, size.height * 0.14f), size.height * 0.1f)
            drawGoldStar(Offset(size.width * 0.80f, size.height * 0.92f), size.height * 0.07f)
        }
        val shape = RoundedCornerShape(14.dp)
        Box(
            Modifier
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .shadow(5.dp, shape)
                .background(Brush.verticalGradient(listOf(StorybookColors.woodLight, StorybookColors.woodDark)), shape)
                .border(2.dp, StorybookColors.woodDark.darken(0.25f), shape)
                .padding(horizontal = 18.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Wood grain + nails.
            Canvas(Modifier.matchParentSize()) {
                for (k in 1..2) {
                    val y = size.height * k / 3f
                    drawLine(Color.Black.copy(alpha = 0.08f), Offset(size.width * 0.08f, y), Offset(size.width * 0.92f, y + 2f), strokeWidth = 2f)
                }
                drawCircle(StorybookColors.goldLight, 3.5f, Offset(10f, size.height / 2))
                drawCircle(StorybookColors.goldLight, 3.5f, Offset(size.width - 10f, size.height / 2))
            }
            Text(
                text,
                style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp),
                color = StorybookColors.cream,
                maxLines = 1,
            )
        }
    }
}

/** Rounded cream pill (e.g. "Level 3"). */
@Composable
internal fun CreamPill(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
        color = StorybookColors.brown,
        maxLines = 1,
        modifier = modifier
            .shadow(3.dp, RoundedCornerShape(50))
            .background(StorybookColors.cream, RoundedCornerShape(50))
            .border(2.dp, StorybookColors.gold, RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

// ---------------------------------------------------------------------------------------------
// Gradient action button
// ---------------------------------------------------------------------------------------------

internal object StorybookGradients {
    val rotate = listOf(Color(0xFFB18CFF), Color(0xFF7B4FD6))
    val flip = listOf(Color(0xFF6FE3F5), Color(0xFF1FA8D6))
    val hint = listOf(Color(0xFFC6F05A), Color(0xFF6CC02E))
    val reset = listOf(Color(0xFFFF9C9C), Color(0xFFFF5F7E))
    val next = listOf(Color(0xFFFFB347), Color(0xFFFF7A1A))
}

@Composable
internal fun GradientActionButton(
    icon: ImageVector,
    label: String,
    gradient: List<Color>,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glow: Boolean = false,
    badge: String? = null,
    highlight: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        when {
            pressed -> 0.92f
            hovered || highlight -> 1.04f
            else -> 1f
        },
        spring(dampingRatio = 0.5f, stiffness = 600f),
        label = "buttonScale",
    )
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .scale(scale)
            .semantics {
                role = Role.Button
                contentDescription = if (badge != null) "$label, $badge" else label
            },
        contentAlignment = Alignment.TopEnd,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .shadow(if (pressed) 2.dp else 7.dp, shape, spotColor = gradient.last())
                // Disabled: solid, muted colours (not see-through, so the background never shows through).
                .background(Brush.verticalGradient(if (enabled) gradient else gradient.map { it.mutedForDisabled() }), shape)
                .border(2.dp, Color.White.copy(alpha = if (highlight) 0.95f else 0.55f), shape)
                .hoverable(interaction, enabled)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                if (glow && enabled) {
                    // Glow is drawn past the icon box so every button keeps the same height.
                    Canvas(Modifier.size(30.dp)) {
                        drawCircle(Brush.radialGradient(listOf(Color(0xCCFFF6A8), Color.Transparent), radius = size.width * 0.75f), radius = size.width * 0.75f)
                    }
                }
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(2.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
        if (badge != null) {
            Text(
                badge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = StorybookColors.brown,
                modifier = Modifier
                    .padding(top = 0.dp, end = 0.dp)
                    .shadow(2.dp, CircleShape)
                    .background(StorybookColors.goldLight, CircleShape)
                    .border(1.5.dp, Color.White, CircleShape)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Wizard fox mascot (pure vector drawing, no image assets)
// ---------------------------------------------------------------------------------------------

@Composable
internal fun WizardFox(modifier: Modifier = Modifier) {
    val bob by rememberInfiniteTransition(label = "fox").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "foxBob",
    )
    Canvas(modifier) {
        val s = size.minDimension
        translate(top = -s * 0.025f * bob) { drawFox(Offset(size.width / 2, size.height / 2), s) }
    }
}

private fun DrawScope.drawFox(c: Offset, s: Float) {
    val orange = StorybookColors.foxOrange
    val orangeDark = StorybookColors.foxOrangeDark
    val white = Color(0xFFFFF8EE)
    val dark = Color(0xFF3A2A20)
    val purple = StorybookColors.wizardPurple
    val purpleDark = StorybookColors.wizardPurpleDark

    // Tail (behind).
    val tail = Path().apply {
        moveTo(c.x + s * 0.12f, c.y + s * 0.38f)
        cubicTo(c.x + s * 0.48f, c.y + s * 0.42f, c.x + s * 0.50f, c.y + s * 0.05f, c.x + s * 0.36f, c.y - s * 0.02f)
        cubicTo(c.x + s * 0.40f, c.y + s * 0.18f, c.x + s * 0.28f, c.y + s * 0.30f, c.x + s * 0.10f, c.y + s * 0.28f)
        close()
    }
    drawPath(tail, orange)
    drawCircle(white, s * 0.06f, Offset(c.x + s * 0.37f, c.y + s * 0.02f))

    // Cape.
    val cape = Path().apply {
        moveTo(c.x - s * 0.16f, c.y + s * 0.02f)
        lineTo(c.x + s * 0.16f, c.y + s * 0.02f)
        lineTo(c.x + s * 0.28f, c.y + s * 0.46f)
        quadraticTo(c.x, c.y + s * 0.52f, c.x - s * 0.28f, c.y + s * 0.46f)
        close()
    }
    drawPath(cape, Brush.verticalGradient(listOf(purple, purpleDark), c.y, c.y + s * 0.5f))
    drawGoldStar(Offset(c.x - s * 0.13f, c.y + s * 0.36f), s * 0.045f)

    // Body + belly + paws.
    drawOval(orange, Offset(c.x - s * 0.15f, c.y + s * 0.05f), Size(s * 0.30f, s * 0.38f))
    drawOval(white, Offset(c.x - s * 0.08f, c.y + s * 0.13f), Size(s * 0.16f, s * 0.26f))
    drawOval(orangeDark, Offset(c.x - s * 0.14f, c.y + s * 0.39f), Size(s * 0.11f, s * 0.07f))
    drawOval(orangeDark, Offset(c.x + s * 0.03f, c.y + s * 0.39f), Size(s * 0.11f, s * 0.07f))

    // Ears.
    for (dir in listOf(-1f, 1f)) {
        val ear = Path().apply {
            moveTo(c.x + dir * s * 0.08f, c.y - s * 0.20f)
            lineTo(c.x + dir * s * 0.24f, c.y - s * 0.36f)
            lineTo(c.x + dir * s * 0.22f, c.y - s * 0.12f)
            close()
        }
        drawPath(ear, orange)
        val inner = Path().apply {
            moveTo(c.x + dir * s * 0.12f, c.y - s * 0.19f)
            lineTo(c.x + dir * s * 0.215f, c.y - s * 0.30f)
            lineTo(c.x + dir * s * 0.20f, c.y - s * 0.15f)
            close()
        }
        drawPath(inner, dark.copy(alpha = 0.75f))
    }

    // Head.
    drawOval(orange, Offset(c.x - s * 0.24f, c.y - s * 0.24f), Size(s * 0.48f, s * 0.34f))
    // Cheeks / muzzle.
    val muzzle = Path().apply {
        moveTo(c.x - s * 0.24f, c.y - s * 0.05f)
        quadraticTo(c.x - s * 0.10f, c.y - s * 0.12f, c.x, c.y - s * 0.03f)
        quadraticTo(c.x + s * 0.10f, c.y - s * 0.12f, c.x + s * 0.24f, c.y - s * 0.05f)
        quadraticTo(c.x + s * 0.12f, c.y + s * 0.12f, c.x, c.y + s * 0.10f)
        quadraticTo(c.x - s * 0.12f, c.y + s * 0.12f, c.x - s * 0.24f, c.y - s * 0.05f)
        close()
    }
    drawPath(muzzle, white)
    // Eyes.
    for (dir in listOf(-1f, 1f)) {
        val e = Offset(c.x + dir * s * 0.095f, c.y - s * 0.09f)
        drawOval(Color.White, e - Offset(s * 0.05f, s * 0.06f), Size(s * 0.10f, s * 0.12f))
        drawOval(dark, e - Offset(s * 0.035f, s * 0.045f), Size(s * 0.07f, s * 0.09f))
        drawCircle(Color.White, s * 0.016f, e + Offset(s * 0.012f, -s * 0.022f))
    }
    // Nose, smile, blush.
    drawOval(dark, Offset(c.x - s * 0.025f, c.y - s * 0.015f), Size(s * 0.05f, s * 0.035f))
    drawArc(dark, 20f, 140f, false, Offset(c.x - s * 0.05f, c.y - s * 0.01f), Size(s * 0.10f, s * 0.07f), style = Stroke(width = s * 0.012f))
    drawCircle(Color(0x66FF6FA8), s * 0.03f, Offset(c.x - s * 0.17f, c.y - s * 0.01f))
    drawCircle(Color(0x66FF6FA8), s * 0.03f, Offset(c.x + s * 0.17f, c.y - s * 0.01f))

    // Wizard hat.
    drawOval(purpleDark, Offset(c.x - s * 0.22f, c.y - s * 0.28f), Size(s * 0.44f, s * 0.09f))
    val hat = Path().apply {
        moveTo(c.x - s * 0.16f, c.y - s * 0.25f)
        quadraticTo(c.x - s * 0.04f, c.y - s * 0.45f, c.x + s * 0.02f, c.y - s * 0.56f)
        quadraticTo(c.x + s * 0.14f, c.y - s * 0.56f, c.x + s * 0.20f, c.y - s * 0.47f)
        quadraticTo(c.x + s * 0.10f, c.y - s * 0.46f, c.x + s * 0.08f, c.y - s * 0.40f)
        lineTo(c.x + s * 0.16f, c.y - s * 0.25f)
        close()
    }
    drawPath(hat, Brush.verticalGradient(listOf(purple.lighten(0.15f), purple), c.y - s * 0.56f, c.y - s * 0.25f))
    drawRect(StorybookColors.gold, Offset(c.x - s * 0.155f, c.y - s * 0.29f), Size(s * 0.31f, s * 0.035f))
    drawGoldStar(Offset(c.x - s * 0.01f, c.y - s * 0.37f), s * 0.05f)
    drawCircle(StorybookColors.goldLight, s * 0.018f, Offset(c.x + s * 0.20f, c.y - s * 0.47f))
}

/** Cream speech bubble with a tail pointing left (towards the fox). */
@Composable
internal fun SpeechBubble(title: String, body: String, highlightBody: Boolean, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.width(12.dp).height(20.dp)) {
            val p = Path().apply {
                moveTo(size.width + 2f, 0f)
                lineTo(0f, size.height / 2)
                lineTo(size.width + 2f, size.height)
                close()
            }
            drawPath(p, StorybookColors.cream)
            drawLine(StorybookColors.gold, Offset(size.width, 0f), Offset(0f, size.height / 2), strokeWidth = 4f)
            drawLine(StorybookColors.gold, Offset(0f, size.height / 2), Offset(size.width, size.height), strokeWidth = 4f)
        }
        CreamCard(Modifier.weight(1f), corner = 18.dp) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = StorybookColors.wizardPurpleDark,
                    maxLines = 1,
                )
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (highlightBody) StorybookColors.foxOrangeDark else StorybookColors.brown,
                    maxLines = 2,
                )
            }
        }
    }
}
