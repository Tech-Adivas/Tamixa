package com.tamixa.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import com.tamixa.ui.theme.GoldenColors
import com.tamixa.ui.theme.TwilightPalette
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.draw.drawBehind
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.strings.SchoolStrings
import com.tamixa.ui.strings.TwilightStrings
import androidx.compose.foundation.Image
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.tamixa_face
import org.jetbrains.compose.resources.painterResource

/**
 * Twilight-only tabs that the shared [TamixaBottomBar] parameters don't cover. Provided once by the nav host, so the
 * twelve screens that draw the bar don't each need new callbacks.
 */
@Immutable
data class TwilightNavActions(
    val onTamixaAi: () -> Unit = {},
    /** Classes tab (school Class 1–5, graduation cap); took the place of Notes on 2026-11-24. */
    val onClasses: () -> Unit = {},
    /** Centre family button: the My Family hub (Family Circle and the family features); null = coming-soon note. */
    val onFamily: (() -> Unit)? = null,
    /** கதைக்களம் (Story Arena); the centre face opened it until 2026-11-30. */
    val onStoryArena: () -> Unit = {},
    /** Saved tab (2026-11-29): favourites and stories to continue. */
    val onSaved: () -> Unit = {},
    /** Centre Tamixa face (2026-11-30): make your own story. */
    val onCreateStory: () -> Unit = {},
)

val LocalTwilightNavActions = staticCompositionLocalOf { TwilightNavActions() }

/** Floating glass dock palette (approved "Design 01 — Floating Dock" reference). */
private object Dock {
    // Twilight-family dock, coloured from the active palette (Marutham green or Golden bronze): dark glass, a gold
    // hairline rim and an active pill (maroon-amber or bronze) with a gold edge.
    val base: Color get() = TwilightPalette.navy
    val glass: Color get() = TwilightPalette.navyMid
    val cyan: Color get() = TwilightPalette.gold
    val gold: Color get() = TwilightPalette.gold
    val active: Color get() = TwilightPalette.maroon
    val activeEnd: Color get() = TwilightPalette.amberLight
    val goldHighlight: Color get() = TwilightPalette.goldBright
    val idle: Color get() = TwilightPalette.mist
    val shadow: Color = Color.Black
    /** Text and icons on the active pill and the centre button. */
    val onActive: Color get() = TwilightPalette.ivory
    val height = 70.dp
    val radius = 35.dp
    /** Centre Tamixa face (the cut-out head, no circle). */
    val centre = 68.dp
    /** Floating Context Lens button above the dock's right corner. */
    val lensFab = 46.dp
}

private data class DockItem(
    val outline: ImageVector,
    val filled: ImageVector,
    val label: () -> String,
    val onClick: () -> Unit,
)

/**
 * Twilight / Emerald bottom bar: a floating dark glass dock with a gold edge and five slots (2026-11-29, the user's
 * layout): Home, Saved (favourites and stories to continue), the Tamixa character's face in the centre (raised, opens
 * கதைக்களம்), Stories (the story categories) and Profile. The active tab gets a gold bar (Emerald) or a maroon-amber
 * pill (Marutham). The bar keeps its onFunAndLearn parameter for the classic bar and the shared call sites.
 */
@Composable
internal fun TwilightBottomBar(
    selectedTab: TamixaTab,
    onHome: () -> Unit,
    onLibrary: () -> Unit,
    onFunAndLearn: () -> Unit,
    onProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actions = LocalTwilightNavActions.current
    // Home · Saved · Tamixa face · Stories · Profile. Slot 2 is the face button, drawn separately; null keeps the slot indices.
    val items: List<DockItem?> = listOf(
        DockItem(Icons.Outlined.Home, Icons.Filled.Home, Strings::home, onHome),
        DockItem(Icons.Outlined.FavoriteBorder, Icons.Filled.Favorite, TwilightStrings::saved, actions.onSaved),
        null,
        DockItem(Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Filled.MenuBook, Strings::stories, onLibrary),
        DockItem(Icons.Outlined.Person, Icons.Filled.Person, Strings::profile, onProfile),
    )
    // -1 = no tab lit (notes and the other screens that draw the bar).
    val selectedIndex = when (selectedTab) {
        TamixaTab.Home -> 0
        TamixaTab.Saved -> 1
        TamixaTab.Library -> 3
        TamixaTab.Profile, TamixaTab.MyVoiceAndAvatar, TamixaTab.Settings -> 4
        TamixaTab.Notes, TamixaTab.FunAndLearn -> -1
    }
    val reduceMotion = platformIsReduceMotionEnabled()
    // Each screen draws its own bar, so the pill starts where the previous screen's bar left it and rolls from there.
    val sunPos = remember { Animatable(DockSunMemory.lastIndex?.toFloat() ?: selectedIndex.coerceAtLeast(0).toFloat()) }
    LaunchedEffect(selectedIndex, reduceMotion) {
        if (selectedIndex < 0) return@LaunchedEffect
        DockSunMemory.lastIndex = selectedIndex
        if (reduceMotion) sunPos.snapTo(selectedIndex.toFloat())
        else sunPos.animateTo(
            selectedIndex.toFloat(),
            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        )
    }
    val underline by sunPos.asState()
    val shape = RoundedCornerShape(Dock.radius)

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 8.dp)
            .height(Dock.height),
    ) {
        val slot = maxWidth / items.size
        // Glass body: dark green gradient, faint gold highlight on top, gold rim, deep shadow.
        Box(
            Modifier
                .fillMaxSize()
                .shadow(18.dp, shape, ambientColor = Dock.shadow, spotColor = Dock.cyan.copy(alpha = 0.35f))
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Dock.glass.copy(alpha = 0.96f), Dock.base.copy(alpha = 0.97f))))
                .background(Brush.verticalGradient(0f to Dock.goldHighlight.copy(alpha = 0.08f), 0.35f to Color.Transparent))
                .border(
                    1.2.dp,
                    Brush.verticalGradient(listOf(Dock.cyan.copy(alpha = 0.6f), Dock.cyan.copy(alpha = 0.25f), Dock.cyan.copy(alpha = 0.5f))),
                    shape,
                ),
        )
        // The rolling sun: sits on the top edge of the dock above the active tab and rolls there when the tab changes
        // (rays turn with the roll, a small hop over each tab it passes, then the spring's bounce). It casts a soft
        // shadow on the dock and a pool of sunlight into it. Drawn only in the draw phase, so nothing recomposes.
        // Marutham (2026-11-25): a maroon-to-amber pill with a gold edge slides (with a soft spring) to the active tab.
        val emerald = TwilightPalette.current === GoldenColors
        if (selectedIndex >= 0 && emerald) Canvas(Modifier.fillMaxSize()) {
            // Emerald Heritage: a short gold bar with a soft glow slides under the active tab.
            val slotPx = slot.toPx()
            val w = 22.dp.toPx()
            val x = slotPx * underline + (slotPx - w) / 2f
            val y = size.height - 9.dp.toPx()
            drawRoundRect(Dock.gold.copy(alpha = 0.35f), topLeft = Offset(x - 3.dp.toPx(), y - 2.dp.toPx()), size = Size(w + 6.dp.toPx(), 8.dp.toPx()), cornerRadius = CornerRadius(4.dp.toPx()))
            drawRoundRect(Dock.goldHighlight, topLeft = Offset(x, y), size = Size(w, 4.dp.toPx()), cornerRadius = CornerRadius(2.dp.toPx()))
        }
        if (selectedIndex >= 0 && !emerald) Canvas(Modifier.fillMaxSize()) {
            val slotPx = slot.toPx()
            val inset = 7.dp.toPx()
            val h = 54.dp.toPx()
            val x = slotPx * underline + inset
            drawRoundRect(
                Brush.linearGradient(listOf(Dock.active, Dock.activeEnd), start = Offset(x, 0f), end = Offset(x + slotPx, h)),
                topLeft = Offset(x, (size.height - h) / 2f),
                size = Size(slotPx - inset * 2, h),
                cornerRadius = CornerRadius(h / 2f, h / 2f),
            )
            // Gold edge on the pill, as on the website's active top-bar link.
            drawRoundRect(
                Dock.gold.copy(alpha = 0.85f),
                topLeft = Offset(x, (size.height - h) / 2f),
                size = Size(slotPx - inset * 2, h),
                cornerRadius = CornerRadius(h / 2f, h / 2f),
                style = Stroke(1.2.dp.toPx()),
            )
        }
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            items.forEachIndexed { index, item ->
                if (item == null) {
                    TamixaFaceSlot(onClick = actions.onCreateStory, reduceMotion = reduceMotion, Modifier.width(slot).fillMaxHeight())
                } else {
                    DockSlot(item, selected = index == selectedIndex, Modifier.width(slot).fillMaxHeight())
                }
            }
        }
        // The Context Lens button stays off (removed at the user's request, 2026-11-27).
    }
}

/**
 * Centre slot: just the Tamixa character's face, looking straight at the child (the red-hood character from the launch
 * intro, cut out on a transparent background; no circle or ring, at the user's request on 2026-11-28), peeking up out of
 * the dock and gently bobbing (still with reduced motion). Tapping opens கதைக்களம்; TalkBack reads its name.
 */
@Composable
private fun TamixaFaceSlot(onClick: () -> Unit, reduceMotion: Boolean, modifier: Modifier) {
    val label = TwilightStrings.createTitle()
    val bob = rememberInfiniteTransition(label = "faceBob").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "faceBobProgress",
    )
    Box(
        modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        // Just the face (cut out on a transparent background, looking at the child): no circle, no ring.
        Image(
            painterResource(Res.drawable.tamixa_face),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .offset(y = (-14).dp)
                .graphicsLayer { if (!reduceMotion) translationY = -3.dp.toPx() * bob.value }
                .size(Dock.centre),
        )
    }
}

@Composable
private fun DockSlot(item: DockItem, selected: Boolean, modifier: Modifier) {
    val tint by animateColorAsState(if (selected) (if (TwilightPalette.current === GoldenColors) Dock.goldHighlight else Dock.onActive) else Dock.idle, label = "dockTint")
    val scale by animateFloatAsState(if (selected) 1.08f else 1f, label = "dockScale")
    Column(
        modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = { if (!selected) item.onClick() },
            )
            .semantics {
                contentDescription = item.label()
                this.selected = selected
            }
            .padding(bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            if (selected) item.filled else item.outline,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp).scale(scale),
        )
        Text(
            item.label(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                letterSpacing = 0.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 3.dp, start = 2.dp, end = 2.dp),
        )
    }
}

/**
 * Centre slot: the Family button. A raised blue-to-aqua circle (the active-tab colours) with a white rim and the
 * family-home mark in white. No label under it (TalkBack reads "Family").
 */
@Composable
private fun FamilySlot(onClick: () -> Unit, modifier: Modifier) {
    val label = TwilightStrings.family()
    Box(
        modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .offset(y = (-14).dp)
                .size(Dock.centre)
                .shadow(10.dp, CircleShape, spotColor = Dock.active)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Dock.active, Dock.activeEnd)))
                .border(3.dp, Dock.gold, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(34.dp)) { drawFamilyHomeMark(Dock.onActive) }
        }
    }
}

/**
 * Context Lens as a small floating button above the dock's right corner: white circle, blue-to-aqua lens mark, a
 * soft ring rippling out now and then (still with reduced motion). TalkBack reads "Context Lens".
 */
@Composable
private fun ContextLensFab(onClick: () -> Unit, reduceMotion: Boolean, modifier: Modifier) {
    val ripple = rememberInfiniteTransition(label = "lensRipple").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Restart),
        label = "lensRippleProgress",
    )
    val label = TwilightStrings.contextLens()
    val markBrush = Brush.linearGradient(listOf(Dock.goldHighlight, Dock.gold))
    Box(
        modifier
            .size(Dock.lensFab)
            .drawBehind {
                if (!reduceMotion) {
                    // Ring grows out of the button and fades (read in the draw phase only).
                    val p = ripple.value
                    val r = size.minDimension / 2f * (1.05f + 0.35f * p)
                    drawCircle(Dock.gold.copy(alpha = 0.55f * (1f - p)), radius = r, style = Stroke(2.dp.toPx()))
                }
            }
            .shadow(8.dp, CircleShape, spotColor = Dock.active)
            .clip(CircleShape)
            .background(Dock.glass)
            .border(1.5.dp, Dock.cyan, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(26.dp)) { drawLensMark(markBrush) }
    }
}

/**
 * Family-home mark on a 48-unit grid: a house outline with a heart under the roof and a family inside (two grown-ups
 * holding a child's hands).
 */
private fun DrawScope.drawFamilyHomeMark(colour: Color) {
    val u = size.minDimension / 48f
    fun p(x: Float, y: Float) = Offset(x * u, y * u)
    val line = Stroke(width = 3.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    // Roof and walls.
    drawPath(Path().apply { moveTo(5f * u, 22f * u); lineTo(24f * u, 6f * u); lineTo(43f * u, 22f * u) }, colour, style = line)
    drawPath(Path().apply { moveTo(10f * u, 18f * u); lineTo(10f * u, 42f * u); lineTo(38f * u, 42f * u); lineTo(38f * u, 18f * u) }, colour, style = line)
    // Heart under the roof peak.
    drawCircle(colour, 2.3f * u, p(22.2f, 13.8f))
    drawCircle(colour, 2.3f * u, p(25.8f, 13.8f))
    drawPath(Path().apply { moveTo(20f * u, 14.8f * u); lineTo(28f * u, 14.8f * u); lineTo(24f * u, 19.2f * u); close() }, colour)
    val limb = Stroke(width = 2f * u, cap = StrokeCap.Round)
    // Grown-up on the left.
    drawCircle(colour, 2.7f * u, p(16.5f, 24.8f))
    drawRoundRect(colour, topLeft = p(14f, 28.4f), size = Size(5f * u, 7.2f * u), cornerRadius = CornerRadius(2.4f * u))
    drawLine(colour, p(15.3f, 35f), p(15.3f, 40.4f), strokeWidth = limb.width, cap = StrokeCap.Round)
    drawLine(colour, p(17.7f, 35f), p(17.7f, 40.4f), strokeWidth = limb.width, cap = StrokeCap.Round)
    // Grown-up on the right (dress).
    drawCircle(colour, 2.7f * u, p(31.5f, 24.8f))
    drawPath(Path().apply { moveTo(28.2f * u, 37f * u); lineTo(31.5f * u, 28.2f * u); lineTo(34.8f * u, 37f * u); close() }, colour, style = Fill)
    drawPath(Path().apply { moveTo(28.2f * u, 37f * u); lineTo(31.5f * u, 28.2f * u); lineTo(34.8f * u, 37f * u); close() }, colour, style = Stroke(width = 1.6f * u, join = StrokeJoin.Round))
    drawLine(colour, p(30.4f, 37f), p(30.4f, 40.4f), strokeWidth = limb.width, cap = StrokeCap.Round)
    drawLine(colour, p(32.6f, 37f), p(32.6f, 40.4f), strokeWidth = limb.width, cap = StrokeCap.Round)
    // Child in the middle.
    drawCircle(colour, 2.1f * u, p(24f, 30.4f))
    drawRoundRect(colour, topLeft = p(22.4f, 33f), size = Size(3.2f * u, 4.6f * u), cornerRadius = CornerRadius(1.6f * u))
    drawLine(colour, p(23.2f, 37.4f), p(23.2f, 40.4f), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
    drawLine(colour, p(24.8f, 37.4f), p(24.8f, 40.4f), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
    // Hands joined.
    drawLine(colour, p(19f, 31f), p(22.4f, 34.6f), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
    drawLine(colour, p(29f, 31f), p(25.6f, 34.6f), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
}

/** Lens mark on a 48-unit grid: four rounded corner brackets and a centre dot. */
private fun DrawScope.drawLensMark(brush: Brush) {
    val u = size.minDimension / 48f
    val corner = Path().apply {
        moveTo(4f * u, 15f * u)
        lineTo(4f * u, 8f * u)
        cubicTo(4f * u, 5.8f * u, 5.8f * u, 4f * u, 8f * u, 4f * u)
        lineTo(15f * u, 4f * u)
    }
    val stroke = Stroke(width = 4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    for (k in 0 until 4) {
        rotate(90f * k, pivot = center) { drawPath(corner, brush, style = stroke) }
    }
    drawCircle(brush, radius = 5.5f * u, center = center)
}


/** Last tab the rolling sun rested on (shared across screens' bars, UI-only). */
private object DockSunMemory {
    var lastIndex: Int? = null
}
