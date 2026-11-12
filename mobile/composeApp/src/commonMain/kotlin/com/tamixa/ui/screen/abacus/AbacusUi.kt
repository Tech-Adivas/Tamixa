package com.tamixa.ui.screen.abacus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.game.abacus.AbacusMotion
import com.tamixa.game.abacus.AbacusOp
import com.tamixa.game.abacus.AbacusSettings
import com.tamixa.game.memory.MemorySound
import com.tamixa.game.memory.MemoryTone
import com.tamixa.ui.components.ThemedScreenBackground
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.theme.TamixaTheme
import kotlinx.coroutines.delay
import com.tamixa.ui.strings.AbacusStrings

/** True inside an [AbacusCard]: text there sits on a card, not directly on the screen background. */
internal val LocalAbacusOnCard = staticCompositionLocalOf { false }

/** The bright, friendly palette of Abacus Speed Maths. Text roles follow the active theme. */
internal object AbacusColors {
    /** Main text: card ink inside an [AbacusCard], the theme's on-background colour elsewhere. */
    val navy: Color @Composable @ReadOnlyComposable get() =
        if (LocalAbacusOnCard.current) TamixaTheme.colors.textPrimary else TamixaTheme.colors.textOnBackground
    /** Secondary text, same rule as [navy]. */
    val muted: Color @Composable @ReadOnlyComposable get() =
        if (LocalAbacusOnCard.current) TamixaTheme.colors.textSecondary else TamixaTheme.colors.textOnBackgroundSoft
    val turquoise = Color(0xFF2EC4B6)
    val sky = Color(0xFF4CC9F0)
    val purple = Color(0xFF7B61FF)
    val yellow = Color(0xFFFFD166)
    val orange = Color(0xFFFF9F1C)
    val orangeDeep = Color(0xFFE2711D)
    val green = Color(0xFF0E9F6E)
    val red = Color(0xFFE5484D)
    val card = Color.White
    val frameTop = Color(0xFF4B3A8C)
    val frameBottom = Color(0xFF2E2463)
    val rod = Color(0xFFB89B6A)
    val locked = Color(0xFFB7C0D1)
}

internal fun opColor(op: AbacusOp): Color = when (op) {
    AbacusOp.ADD -> AbacusColors.turquoise
    AbacusOp.SUB -> AbacusColors.sky
    AbacusOp.MUL -> AbacusColors.purple
    AbacusOp.DIV -> AbacusColors.orange
}

@Composable
internal fun abacusAnimate(settings: AbacusSettings): Boolean = settings.motion != AbacusMotion.OFF && !platformIsReduceMotionEnabled()

/** Big celebrations only in Full motion; Gentle keeps bead movement but calms the effects. */
@Composable
internal fun abacusCelebrate(settings: AbacusSettings): Boolean = settings.motion == AbacusMotion.FULL && !platformIsReduceMotionEnabled()

internal fun abacusSfx(settings: AbacusSettings, tone: MemoryTone) { if (settings.soundEffects) MemorySound.play(tone) }

internal fun formatClock(ms: Long): String {
    val total = ((ms + 999) / 1000).coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return "${if (m < 10) "0" else ""}$m:${if (s < 10) "0" else ""}$s"
}

internal fun formatDuration(ms: Long): String {
    val total = ms / 1000
    val h = total / 3600
    val m = total % 3600 / 60
    val s = total % 60
    return when {
        h > 0 -> AbacusStrings.durationHoursMinutes(h, m)
        m > 0 -> AbacusStrings.durationMinutesSeconds(m, s)
        else -> AbacusStrings.durationSeconds(s)
    }
}

/** The app's themed background (Pastel Sky or the Ancient scene) with safe areas. */
@Composable
internal fun AbacusFrame(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        ThemedScreenBackground(textScrim = true)
        Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), content = content)
    }
}

/** A scrolling, centred page column (max 560 dp, 16 dp gutters). */
@Composable
internal fun AbacusPage(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
internal fun AbacusTopBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        CircleIconButton(Icons.AutoMirrored.Filled.ArrowBack, AbacusStrings.back(), onBack)
        Text(
            title, Modifier.weight(1f).padding(horizontal = 12.dp),
            color = AbacusColors.navy, fontSize = 20.sp, fontWeight = FontWeight.Black, maxLines = 1,
        )
        actions()
    }
}

@Composable
internal fun CircleIconButton(icon: ImageVector, description: String, onClick: () -> Unit, tint: Color = TamixaTheme.colors.iconButtonIcon) {
    val c = TamixaTheme.colors
    Box(
        Modifier
            .size(48.dp)
            .shadow(6.dp, CircleShape, ambientColor = c.cardShadow, spotColor = c.cardShadow)
            .clip(CircleShape)
            .background(c.iconButtonFill)
            .border(if (TamixaTheme.isAncient) 2.dp else 1.dp, c.iconButtonBorder, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp)) }
}

/** A rounded card: white with a soft coloured shadow (Modern) or the ivory, gold-rimmed heritage card (Ancient). */
@Composable
internal fun AbacusCard(
    modifier: Modifier = Modifier,
    accent: Color = AbacusColors.sky,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    val surface = if (TamixaTheme.isAncient) {
        Modifier.themedCard(shape)
    } else {
        Modifier
            .shadow(10.dp, shape, ambientColor = accent.copy(alpha = 0.5f), spotColor = accent.copy(alpha = 0.5f))
            .clip(shape)
            .background(AbacusColors.card)
            .border(BorderStroke(1.5.dp, accent.copy(alpha = 0.25f)), shape)
    }
    Column(
        modifier
            .then(surface)
            .let { if (onClick != null) it.clickable(role = Role.Button, onClick = onClick) else it }
            .padding(padding),
    ) {
        CompositionLocalProvider(LocalAbacusOnCard provides true) { content() }
    }
}

/** The main gradient button; Ancient uses the heritage emerald button with a gold rim. */
@Composable
internal fun AbacusButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(AbacusColors.orange, AbacusColors.orangeDeep),
    enabled: Boolean = true,
    textColor: Color = Color.White,
) {
    val shape = RoundedCornerShape(20.dp)
    val ancient = TamixaTheme.isAncient
    val face = if (ancient) TamixaTheme.colors.primaryButton else colors
    Box(
        modifier
            .heightIn(min = 54.dp)
            .shadow(if (enabled) 8.dp else 0.dp, shape, ambientColor = face.last(), spotColor = face.last())
            .clip(shape)
            .background(if (enabled) Brush.verticalGradient(face) else Brush.verticalGradient(listOf(AbacusColors.locked, AbacusColors.locked)))
            .then(if (ancient && enabled) Modifier.border(2.dp, TamixaTheme.colors.primaryButtonBorder, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (ancient) TamixaTheme.colors.primaryButtonText else textColor, fontSize = 17.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
    }
}

/** An outlined button for secondary actions (theme secondary button; Modern keeps the accent [color]). */
@Composable
internal fun AbacusGhostButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = AbacusColors.purple, enabled: Boolean = true) {
    val shape = RoundedCornerShape(20.dp)
    // Accent on the light Modern button; the heritage ivory button uses its own ink so it reads in any context.
    val ink = if (TamixaTheme.isAncient) TamixaTheme.colors.secondaryButtonText else color
    Box(
        modifier
            .heightIn(min = 50.dp)
            .clip(shape)
            .background(TamixaTheme.colors.secondaryButtonFill)
            .border(BorderStroke(2.dp, if (!enabled) AbacusColors.locked else if (TamixaTheme.isAncient) TamixaTheme.colors.secondaryButtonBorder else color), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (enabled) ink else AbacusColors.locked, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun StatBox(value: String, label: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(accent.copy(alpha = 0.12f)).padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = AbacusColors.navy, fontSize = if (value.length > 9) 16.sp else 20.sp, fontWeight = FontWeight.Black, maxLines = 2, textAlign = TextAlign.Center, lineHeight = 20.sp)
        Text(label, color = AbacusColors.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2)
    }
}

/** Two stat boxes per row. */
@Composable
internal fun StatGrid(items: List<Triple<String, String, Color>>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (row in items.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for ((v, l, c) in row) StatBox(v, l, c, Modifier.weight(1f))
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Stars that pop in one by one when [celebrate] is on. */
@Composable
internal fun StarRow(stars: Int, size: Dp = 22.dp, celebrate: Boolean = false, max: Int = 3) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.semantics { contentDescription = AbacusStrings.starsOfMax(stars, max) }) {
        for (i in 0 until max) {
            val scale = remember { Animatable(if (celebrate && i < stars) 0f else 1f) }
            LaunchedEffect(stars, celebrate) {
                if (celebrate && i < stars) {
                    delay(250L + i * 280L)
                    scale.animateTo(1.25f, tween(220, easing = FastOutSlowInEasing))
                    scale.animateTo(1f, tween(160))
                }
            }
            Text(
                if (i < stars) "★" else "☆",
                Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value },
                color = if (i < stars) AbacusColors.yellow else AbacusColors.locked,
                fontSize = (size.value).sp, fontWeight = FontWeight.Black,
            )
        }
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(text, color = AbacusColors.navy, fontFamily = TamixaTheme.fonts.display, fontSize = 18.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 6.dp))
}

@Composable
internal fun BodyText(text: String, modifier: Modifier = Modifier, color: Color = AbacusColors.muted, size: Int = 15) {
    Text(text, modifier, color = color, fontSize = size.sp, lineHeight = (size * 1.4f).sp)
}

/** A round coloured badge with an operation symbol. */
@Composable
internal fun OpBadge(op: AbacusOp, size: Dp = 44.dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(Brush.verticalGradient(listOf(opColor(op).copy(alpha = 0.85f), opColor(op)))),
        contentAlignment = Alignment.Center,
    ) { Text(op.symbol, color = Color.White, fontSize = (size.value * 0.55f).sp, fontWeight = FontWeight.Black) }
}

/** A thin rounded progress bar. */
@Composable
internal fun ThinProgress(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 2.dp).height(8.dp).clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.15f))) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(8.dp).clip(RoundedCornerShape(50)).background(color))
    }
}

/** A selectable pill (difficulty, motion). */
@Composable
internal fun ChoicePill(label: String, selected: Boolean, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) color else TamixaTheme.colors.chipFill)
            .border(BorderStroke(2.dp, color), RoundedCornerShape(50))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = if (selected) Color.White else color, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) }
}

@Composable
internal fun Gap(h: Dp) = Spacer(Modifier.size(width = 1.dp, height = h))

@Composable
internal fun HGap(w: Dp) = Spacer(Modifier.width(w))
