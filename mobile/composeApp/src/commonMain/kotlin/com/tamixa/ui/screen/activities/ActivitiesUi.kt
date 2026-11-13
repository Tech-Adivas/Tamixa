package com.tamixa.ui.screen.activities

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.activities.ActivityMediaRegistry
import com.tamixa.activities.CraftActivity
import com.tamixa.activities.CraftScene
import com.tamixa.activities.GuideMark
import com.tamixa.activities.P
import com.tamixa.activities.SceneShape
import com.tamixa.platform.isReducedMotionRequested
import com.tamixa.ui.components.ThemedPageHeader
import com.tamixa.ui.components.ThemedPrimaryButton
import com.tamixa.ui.components.ThemedScreenBackground
import com.tamixa.ui.components.ThemedSecondaryButton
import com.tamixa.ui.components.ThemedSectionHeader
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.strings.ActivitiesStrings
import com.tamixa.ui.theme.TamixaPastel
import com.tamixa.ui.theme.TamixaTheme
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.painterResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal val Gutter = 16.dp
internal val Gap = 12.dp

/** Screen frame shared by every Activities screen: themed background + themed header + content. */
@Composable
internal fun ActivitiesScreen(
    title: String,
    onBack: (() -> Unit)?,
    subtitle: String? = null,
    closeIcon: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        ThemedScreenBackground(textScrim = true)
        Column(Modifier.fillMaxSize()) {
            ThemedPageHeader(title = title, subtitle = subtitle, onBack = onBack, closeIcon = closeIcon, actions = actions)
            content()
        }
    }
}

/** Card that gives a small, soft scale response while pressed (tactile, not bouncy). */
@Composable
internal fun PressableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(TamixaTheme.shapes.tileRadius),
    description: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "press")
    Box(
        modifier
            .scale(scale)
            .themedCard(shape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
        content = content,
    )
}

/** Card for dialogs: the theme card on an opaque base, so the screen behind never shows through. */
@Composable
internal fun Modifier.dialogCard(): Modifier {
    val shape = RoundedCornerShape(28.dp)
    return this.background(if (TamixaTheme.isAncient) TamixaTheme.colors.cardFillStrong else Color.White, shape).themedCard(shape)
}

/** Activity art: bundled image when there is one, otherwise the activity emoji on its soft tint. */
@Composable
internal fun ActivityArt(activity: CraftActivity, modifier: Modifier, hero: Boolean = false, emojiSize: Int = 48) {
    val key = if (hero) activity.heroImage else activity.thumbnail
    val image = ActivityMediaRegistry.image(key)
    Box(
        modifier.background(Brush.verticalGradient(listOf(Color(activity.tint.first), Color(activity.tint.second)))),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(painterResource(image), contentDescription = null, modifier = Modifier.fillMaxSize())
        } else {
            Text(activity.icon, fontSize = emojiSize.sp)
        }
    }
}

/** Small rounded label with an emoji: "⏱ 15 min", "🎂 Age 6+". */
@Composable
internal fun MetaPill(emoji: String, text: String, modifier: Modifier = Modifier) {
    val c = TamixaTheme.colors
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(c.chipFill)
            .border(1.dp, c.chipBorder, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 12.sp)
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = c.chipText, maxLines = 1)
    }
}

@Composable
internal fun SectionTitle(title: String, emoji: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
    ThemedSectionHeader(
        title = title,
        leading = { Text(emoji, fontSize = 24.sp) },
        modifier = Modifier.padding(horizontal = Gutter).padding(top = 20.dp, bottom = 10.dp),
        actionLabel = actionLabel,
        onAction = onAction,
    )
}

/** Horizontal "Easy to Make" card: art, title, time / age / difficulty, adult-help badge. */
@Composable
internal fun ActivityCard(activity: CraftActivity, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = TamixaTheme.colors
    val title = activity.title.resolve(ActivitiesStrings.lang)
    PressableCard(onClick = onClick, modifier = modifier, description = title) {
        Column {
            Box {
                ActivityArt(activity, Modifier.fillMaxWidth().height(104.dp), emojiSize = 52)
                if (activity.safety.adultHelp != com.tamixa.activities.AdultHelp.None) {
                    Text(
                        "🧑‍🤝‍🧑",
                        fontSize = 14.sp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.9f))
                            .padding(5.dp)
                            .semantics { contentDescription = ActivitiesStrings.adultHelpShort() },
                    )
                }
            }
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = c.textPrimary,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MetaPill("⏱", ActivitiesStrings.minutes(activity.durationMin))
                    MetaPill("🎂", ActivitiesStrings.agePlus(activity.ageBand.min))
                }
                MetaPill("⭐", ActivitiesStrings.difficulty(activity.difficulty))
            }
        }
    }
}

/** Full-width primary CTA with a large tap target. */
@Composable
internal fun BigButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    ThemedPrimaryButton(
        text = text,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        minHeight = 56.dp,
        enabled = enabled,
        textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
    )
}

@Composable
internal fun SoftButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ThemedSecondaryButton(
        text = text,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        minHeight = 52.dp,
        textStyle = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
    )
}

/** Plain card container used for text blocks. */
@Composable
internal fun InfoCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().themedCard(RoundedCornerShape(TamixaTheme.shapes.cardRadius)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/** "Today", "Yesterday" or "Nov 9". */
internal fun creationDateLabel(completedAt: Long, nowMs: Long = Clock.System.now().toEpochMilliseconds()): String {
    val zone = TimeZone.currentSystemDefault()
    val day = Instant.fromEpochMilliseconds(completedAt).toLocalDateTime(zone).date
    val today = Instant.fromEpochMilliseconds(nowMs).toLocalDateTime(zone).date
    return when (today.toEpochDays() - day.toEpochDays()) {
        0 -> ActivitiesStrings.today()
        1 -> ActivitiesStrings.yesterday()
        else -> "${day.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }} ${day.dayOfMonth}"
    }
}

@Composable
internal fun rememberReducedMotion(): Boolean = remember { isReducedMotionRequested() }

// ---------- Animated tutorial scene ----------

private fun smooth(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3 - 2 * t)
}

private fun lerp(a: P, b: P, t: Float) = P(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

/** Where in one loop the motion happens: still → move (20–75%) → hold the result. */
private fun motionOf(t: Float) = smooth((t - 0.2f) / 0.55f)

/**
 * Animated, looping illustration of one tutorial step: the paper moves/folds, a dotted fold line, a drawn arrow, a
 * guiding hand, a soft highlight and a sparkle when the result appears. Loops until the child moves on; never
 * advances anything itself. [replayToken] restarts from the beginning; [paused] freezes the frame.
 * With reduced motion, the finished state is shown still, with the guides.
 */
@Composable
internal fun CraftSceneView(
    scene: CraftScene,
    replayToken: Int,
    paused: Boolean,
    durationMs: Int,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val progress = remember(scene, replayToken) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(progress, paused, reducedMotion) {
        if (paused || reducedMotion) return@LaunchedEffect
        while (true) {
            val remaining = ((1f - progress.value) * durationMs).toInt().coerceAtLeast(1)
            progress.animateTo(1f, tween(remaining, easing = LinearEasing))
            delay(700)
            progress.snapTo(0f)
        }
    }
    val measurer = rememberTextMeasurer()
    val ink = TamixaTheme.colors.textPrimary
    val accent = TamixaTheme.colors.link
    Canvas(modifier) {
        val t = progress.value
        val m = motionOf(t)
        val pad = size.minDimension * 0.04f
        val side = size.minDimension - pad * 2
        val origin = Offset((size.width - side) / 2f, (size.height - side) / 2f)
        fun at(p: P) = Offset(origin.x + p.x * side, origin.y + p.y * side)

        // Table surface
        drawRoundRect(Color(0xFFFFF8EC), cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx()))

        scene.shapes.forEach { shape -> drawSceneShape(shape, m, t, ::at, ink) }
        scene.guides.forEach { guide -> drawGuide(guide, t, m, side, ::at, accent, ink, measurer) }
    }
}

private fun DrawScope.drawSceneShape(shape: SceneShape, m: Float, t: Float, at: (P) -> Offset, ink: Color) {
    val alpha = if (shape.appears) smooth((t - 0.6f) / 0.15f) else 1f
    if (alpha <= 0f) return
    val pts = shape.to?.let { to -> shape.points.zip(to) { a, b -> lerp(a, b, m) } } ?: shape.points
    val color = Color(shape.color).copy(alpha = alpha)
    val outline = ink.copy(alpha = 0.28f * alpha)
    if (shape.oval) {
        val a = at(P(pts.minOf { it.x }, pts.minOf { it.y }))
        val b = at(P(pts.maxOf { it.x }, pts.maxOf { it.y }))
        val pop = if (shape.appears) 0.7f + 0.3f * alpha else 1f
        val center = Offset((a.x + b.x) / 2, (a.y + b.y) / 2)
        val sz = Size((b.x - a.x) * pop, (b.y - a.y) * pop)
        val topLeft = Offset(center.x - sz.width / 2, center.y - sz.height / 2)
        drawOval(color, topLeft, sz)
        if (shape.outline) drawOval(outline, topLeft, sz, style = Stroke(1.5.dp.toPx()))
    } else {
        val path = Path().apply {
            pts.forEachIndexed { i, p -> val o = at(p); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }
            close()
        }
        drawPath(path, color)
        if (shape.outline) drawPath(path, outline, style = Stroke(1.5.dp.toPx()))
    }
}

private fun DrawScope.drawGuide(
    guide: GuideMark,
    t: Float,
    m: Float,
    side: Float,
    at: (P) -> Offset,
    accent: Color,
    ink: Color,
    measurer: androidx.compose.ui.text.TextMeasurer,
) {
    when (guide) {
        is GuideMark.FoldLine -> {
            val alpha = smooth(t / 0.15f) * (1f - 0.6f * smooth((t - 0.8f) / 0.2f))
            drawLine(
                ink.copy(alpha = 0.7f * alpha), at(guide.from), at(guide.to),
                strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx()), phase = -t * 60.dp.toPx()),
            )
        }
        is GuideMark.Arrow -> {
            val a = at(guide.from)
            val b = at(guide.to)
            val mid = Offset((a.x + b.x) / 2, (a.y + b.y) / 2)
            val normal = Offset(-(b.y - a.y), b.x - a.x)
            val ctrl = Offset(mid.x + normal.x * guide.bend, mid.y + normal.y * guide.bend)
            val full = Path().apply { moveTo(a.x, a.y); quadraticTo(ctrl.x, ctrl.y, b.x, b.y) }
            val measure = PathMeasure().apply { setPath(full, false) }
            val drawn = smooth((t - 0.1f) / 0.45f)
            if (drawn <= 0f) return
            val part = Path()
            measure.getSegment(0f, measure.length * drawn, part, true)
            val stroke = 4.dp.toPx()
            drawPath(part, accent.copy(alpha = 0.85f), style = Stroke(stroke, cap = StrokeCap.Round))
            if (drawn >= 0.98f) {
                val tip = measure.getPosition(measure.length)
                val tan = measure.getTangent(measure.length)
                val len = 12.dp.toPx()
                val left = Offset(tip.x - len * (tan.x * 0.8f - tan.y * 0.6f), tip.y - len * (tan.y * 0.8f + tan.x * 0.6f))
                val right = Offset(tip.x - len * (tan.x * 0.8f + tan.y * 0.6f), tip.y - len * (tan.y * 0.8f - tan.x * 0.6f))
                drawLine(accent, tip, left, stroke, StrokeCap.Round)
                drawLine(accent, tip, right, stroke, StrokeCap.Round)
            }
        }
        is GuideMark.Highlight -> {
            val pulse = 1f + 0.08f * sin(t * 2 * PI.toFloat() * 2)
            drawCircle(Color(0xFFFFD43B).copy(alpha = 0.22f), radius = guide.radius * side * pulse, center = at(guide.center))
            drawCircle(Color(0xFFF5B400).copy(alpha = 0.55f), radius = guide.radius * side * pulse, center = at(guide.center), style = Stroke(2.5.dp.toPx()))
        }
        is GuideMark.Hand -> {
            val visible = 1f - smooth((t - 0.85f) / 0.1f)
            if (visible <= 0f) return
            val p = at(lerp(guide.from, guide.to, m))
            val pressing = m > 0f && m < 1f
            drawCircle(ink.copy(alpha = 0.12f * visible), radius = (if (pressing) 14 else 18).dp.toPx(), center = p)
            val layout = measurer.measure("👆", TextStyle(fontSize = 34.sp))
            drawText(layout, topLeft = Offset(p.x - layout.size.width * 0.35f, p.y - layout.size.height * 0.12f), alpha = visible)
        }
        is GuideMark.Sparkle -> {
            val k = smooth((t - 0.72f) / 0.12f)
            if (k <= 0f) return
            val c = at(guide.at)
            val r = 14.dp.toPx() * k
            rotate(45f * t, pivot = c) {
                val star = Path().apply {
                    for (i in 0 until 8) {
                        val ang = i * PI / 4
                        val rad = if (i % 2 == 0) r else r * 0.35f
                        val x = c.x + (rad * cos(ang)).toFloat()
                        val y = c.y + (rad * sin(ang)).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(star, Color(0xFFFFC107))
            }
        }
    }
}

// ---------- Celebration ----------

private data class Particle(val x: Float, val vx: Float, val vy: Float, val color: Color, val size: Float, val spin: Float)

/** One-shot confetti burst (~1.6 s). Nothing with reduced motion. */
@Composable
internal fun ConfettiBurst(modifier: Modifier = Modifier, reducedMotion: Boolean) {
    if (reducedMotion) return
    val colors = listOf(Color(0xFFFF6B6B), Color(0xFFFFD43B), Color(0xFF6CC56B), Color(0xFF4DABF7), Color(0xFF9775FA), Color(0xFFF783AC))
    val particles = remember {
        List(70) {
            Particle(
                x = 0.5f + (Random.nextFloat() - 0.5f) * 0.2f,
                vx = (Random.nextFloat() - 0.5f) * 1.4f,
                vy = -0.9f - Random.nextFloat() * 0.8f,
                color = colors[it % colors.size],
                size = 6f + Random.nextFloat() * 6f,
                spin = Random.nextFloat() * 720f,
            )
        }
    }
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(1600, easing = LinearEasing)) }
    Canvas(modifier) {
        val k = t.value
        if (k >= 1f) return@Canvas
        particles.forEach { p ->
            val x = (p.x + p.vx * k) * size.width
            val y = size.height * 0.45f + (p.vy * k + 1.6f * k * k) * size.height * 0.5f
            val alpha = 1f - smooth((k - 0.7f) / 0.3f)
            rotate(p.spin * k, pivot = Offset(x, y)) {
                drawRect(p.color.copy(alpha = alpha), topLeft = Offset(x, y), size = Size(p.size.dp.toPx(), p.size.dp.toPx() * 0.6f))
            }
        }
    }
}

/** Big round badge medallion. */
@Composable
internal fun BadgeMedal(icon: String, size: Dp = 96.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFFFFF3BF), Color(0xFFFFC94D))))
            .border(4.dp, Color(0xFFF5B400), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(icon, fontSize = (size.value * 0.45f).sp, textAlign = TextAlign.Center)
    }
}

/** Emoji tile used on large picture cards (materials, gallery placeholders). */
@Composable
internal fun EmojiTile(emoji: String, tint: Pair<Long, Long>, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(tint.first), Color(tint.second)))),
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, fontSize = (size.value * 0.5f).sp)
    }
}
