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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.clipPath
import kotlin.math.PI
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.strings.NotesStrings
import com.tamixa.ui.strings.TwilightStrings

/**
 * Twilight-only tabs that the shared [TamixaBottomBar] parameters don't cover. Provided once by the nav host, so the
 * twelve screens that draw the bar don't each need new callbacks.
 */
@Immutable
data class TwilightNavActions(
    val onTamixaAi: () -> Unit = {},
    /** Notes tab (took the place of Explore in the Twilight bar). */
    val onNotes: () -> Unit = {},
)

val LocalTwilightNavActions = staticCompositionLocalOf { TwilightNavActions() }

/** Floating glass dock palette (approved "Design 01 — Floating Dock" reference). */
private object Dock {
    val base = Color(0xFF08243D)
    val glass = Color(0xFF123C60)
    val cyan = Color(0xFF42BFFF)
    val gold = Color(0xFFFFC84A)
    val goldHighlight = Color(0xFFFFE18B)
    /** Neon glow around the Tamixa AI star. */
    val neon = Color(0xFFFFE433)
    val neonCore = Color(0xFFFFF59D)
    val idle = Color(0xFFE7EFF8)
    val shadow = Color(0xFF020C19)
    val height = 70.dp
    val radius = 35.dp
    val mascot = 46.dp
}

private data class DockItem(
    val outline: ImageVector,
    val filled: ImageVector,
    val label: () -> String,
    val onClick: () -> Unit,
)

/**
 * Twilight bottom bar: a floating navy glass dock with a cyan edge. Five tabs — Home, Notes, Tamixa AI (a full moon,
 * raised in the centre), Library, Profile. The Open World game is entered from the Home hero. The active tab is gold and a
 * small 3D moon rolls along the top of the dock to it. Library = the story library. Fun & Learn (the old Explore tab)
 * is reached from Home; the bar keeps its onFunAndLearn parameter for the classic bar.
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
    // Slot 2 (the centre) is the Tamixa AI star, drawn separately; null keeps the slot indices.
    val items: List<DockItem?> = listOf(
        DockItem(Icons.Outlined.Home, Icons.Filled.Home, Strings::home, onHome),
        DockItem(Icons.AutoMirrored.Outlined.Notes, Icons.AutoMirrored.Filled.Notes, NotesStrings::tab, actions.onNotes),
        null,
        DockItem(Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Filled.MenuBook, TwilightStrings::navLibrary, onLibrary),
        DockItem(Icons.Outlined.Person, Icons.Filled.Person, Strings::profile, onProfile),
    )
    // -1 = no tab lit (Fun & Learn lost its tab to Notes; it is still reached from Home).
    val selectedIndex = when (selectedTab) {
        TamixaTab.Home -> 0
        TamixaTab.Notes -> 1
        TamixaTab.FunAndLearn -> -1
        TamixaTab.Library -> 3
        TamixaTab.Profile, TamixaTab.MyVoiceAndAvatar, TamixaTab.Settings -> 4
    }
    val reduceMotion = platformIsReduceMotionEnabled()
    // Each screen draws its own bar, so the moon starts where the previous screen's bar left it and rolls from there.
    val moonPos = remember { Animatable(DockMoonMemory.lastIndex?.toFloat() ?: selectedIndex.coerceAtLeast(0).toFloat()) }
    LaunchedEffect(selectedIndex, reduceMotion) {
        if (selectedIndex < 0) return@LaunchedEffect
        DockMoonMemory.lastIndex = selectedIndex
        if (reduceMotion) moonPos.snapTo(selectedIndex.toFloat())
        else moonPos.animateTo(
            selectedIndex.toFloat(),
            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        )
    }
    val underline by moonPos.asState()
    val shape = RoundedCornerShape(Dock.radius)

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 8.dp)
            .height(Dock.height),
    ) {
        val slot = maxWidth / items.size
        // Glass body: navy gradient, soft inner highlight on top, cyan rim, deep ambient shadow.
        Box(
            Modifier
                .fillMaxSize()
                .shadow(18.dp, shape, ambientColor = Dock.shadow, spotColor = Dock.cyan.copy(alpha = 0.35f))
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Dock.glass.copy(alpha = 0.96f), Dock.base.copy(alpha = 0.97f))))
                .background(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.10f), 0.35f to Color.Transparent))
                .border(
                    1.2.dp,
                    Brush.verticalGradient(listOf(Dock.cyan.copy(alpha = 0.95f), Dock.cyan.copy(alpha = 0.45f), Dock.cyan.copy(alpha = 0.8f))),
                    shape,
                ),
        )
        // The rolling moon: sits on the top edge of the dock above the active tab and rolls there when the tab changes
        // (craters turn with the roll, a small hop over each tab it passes, then the spring's bounce). It casts a soft
        // shadow on the dock and a pool of moonlight into it. Drawn only in the draw phase, so nothing recomposes.
        if (selectedIndex >= 0) Canvas(Modifier.fillMaxSize()) {
            val slotPx = slot.toPx()
            val r = RollingMoonRadius.toPx()
            val cx = slotPx * (underline + 0.5f)
            val between = underline - kotlin.math.floor(underline)
            val hop = if (reduceMotion) 0f else kotlin.math.sin(PI.toFloat() * between) * 7.dp.toPx()
            val cy = -r + 1.dp.toPx() - hop
            // Moonlight pooled inside the dock under the moon.
            val pool = Offset(cx, size.height * 0.42f)
            drawCircle(
                Brush.radialGradient(listOf(Moon.light.copy(alpha = 0.20f), Color.Transparent), center = pool, radius = 34.dp.toPx()),
                radius = 34.dp.toPx(),
                center = pool,
            )
            // Contact shadow on the dock's top edge (fades as the moon hops).
            val shadowAlpha = 0.38f * (1f - hop / 10.dp.toPx())
            drawOval(
                Color.Black.copy(alpha = shadowAlpha),
                topLeft = Offset(cx - r * 0.9f, 1.dp.toPx()),
                size = Size(r * 1.8f, 4.dp.toPx()),
            )
            drawMoon(Offset(cx, cy), r, warm = 0.2f, spin = cx / r * 0.16f, haloAlpha = 0.8f)
        }
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            items.forEachIndexed { index, item ->
                if (item == null) {
                    TamixaAiSlot(actions.onTamixaAi, reduceMotion, Modifier.width(slot).fillMaxHeight())
                } else {
                    DockSlot(item, selected = index == selectedIndex, Modifier.width(slot).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun DockSlot(item: DockItem, selected: Boolean, modifier: Modifier) {
    val tint by animateColorAsState(if (selected) Dock.gold else Dock.idle, label = "dockTint")
    val scale by animateFloatAsState(if (selected) 1.12f else 1f, label = "dockScale")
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
 * Centre slot: the Tamixa AI star on its own (transparent art, no circle or frame), raised a little above the other
 * icons, with only a soft gold glow hugging the star and the label centred underneath.
 */
@Composable
private fun TamixaAiSlot(onClick: () -> Unit, reduceMotion: Boolean, modifier: Modifier) {
    val pulse = rememberInfiniteTransition(label = "aiGlow").animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "aiGlowAlpha",
    )
    Box(
        modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = TwilightStrings.navTamixaAi() },
        contentAlignment = Alignment.TopCenter,
    ) {
        // Full moon with a small gold star; the halo breathes (read only while drawing).
        Canvas(Modifier.offset(y = (-14).dp).size(Dock.mascot)) {
            val g = if (reduceMotion) 0.85f else pulse.value
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.46f
            drawMoon(c, r, warm = 0.25f, spin = 0f, haloAlpha = 0.55f + 0.45f * g)
            val sc = Offset(c.x + r * 0.95f, c.y - r * 0.9f)
            drawCircle(
                Brush.radialGradient(listOf(Moon.starGold.copy(alpha = 0.7f * g), Color.Transparent), center = sc, radius = 9.dp.toPx()),
                radius = 9.dp.toPx(),
                center = sc,
            )
            drawPath(starPath(sc, 5.dp.toPx(), 2.2.dp.toPx()), Moon.starGold)
        }
        Text(
            TwilightStrings.navTamixaAi(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
            color = Color.White,
            maxLines = 1,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
        )
    }
}

private val RollingMoonRadius = 13.dp

/** Last tab the rolling moon rested on (shared across screens' bars, UI-only). */
private object DockMoonMemory {
    var lastIndex: Int? = null
}

/** Moon colours (shared by the rolling moon and the centre Tamixa AI moon). */
private object Moon {
    val light = Color(0xFFFFFCEC)
    val lightWarm = Color(0xFFFFECAA)
    val edge = Color(0xFFD6CEB6)
    val edgeWarm = Color(0xFFE6B45A)
    val crater = Color(0xFFBEB6A0)
    val halo = Color(0xFFFFEEBE)
    val starGold = Color(0xFFFFD76A)
}

/** Crater layout as fractions of the radius: x, y, crater radius. */
private val MoonCraters = floatArrayOf(
    -0.35f, -0.25f, 0.20f,
    0.30f, 0.10f, 0.16f,
    -0.05f, 0.40f, 0.13f,
    0.20f, -0.45f, 0.10f,
    -0.50f, 0.25f, 0.09f,
    0.50f, -0.15f, 0.08f,
)

/**
 * A shaded moon with craters. [spin] slides the craters sideways (wrapping round), which reads as the moon turning;
 * craters squeeze towards the edge like on a sphere. [warm] 0..1 tints it towards gold.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMoon(center: Offset, r: Float, warm: Float, spin: Float, haloAlpha: Float) {
    drawCircle(
        Brush.radialGradient(listOf(Moon.halo.copy(alpha = 0.32f * haloAlpha), Color.Transparent), center = center, radius = r * 2.6f),
        radius = r * 2.6f,
        center = center,
    )
    drawCircle(
        Brush.radialGradient(
            listOf(lerpColor(Moon.light, Moon.lightWarm, warm), lerpColor(Moon.edge, Moon.edgeWarm, warm)),
            center = Offset(center.x - r * 0.35f, center.y - r * 0.35f),
            radius = r * 1.25f,
        ),
        radius = r,
        center = center,
    )
    val clip = androidx.compose.ui.graphics.Path().apply { addOval(androidx.compose.ui.geometry.Rect(center, r)) }
    clipPath(clip) {
        var i = 0
        while (i < MoonCraters.size) {
            val raw = MoonCraters[i] + spin
            val px = (((raw + 1f) % 2f) + 2f) % 2f - 1f
            val py = MoonCraters[i + 1]
            val cr = MoonCraters[i + 2] * r
            val squeeze = kotlin.math.sqrt((1f - px * px).coerceAtLeast(0f))
            val w = cr * squeeze
            if (w > 0.3f) {
                drawOval(
                    Moon.crater.copy(alpha = 0.55f),
                    topLeft = Offset(center.x + px * r - w, center.y + py * r - cr),
                    size = Size(w * 2f, cr * 2f),
                )
            }
            i += 3
        }
        // Soft shading towards the lower right so it reads as a sphere.
        drawCircle(
            Brush.radialGradient(
                0.6f to Color.Transparent, 1f to Color(0x47000020),
                center = Offset(center.x - r * 0.3f, center.y - r * 0.3f),
                radius = r * 1.35f,
            ),
            radius = r,
            center = center,
        )
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color = androidx.compose.ui.graphics.lerp(a, b, t.coerceIn(0f, 1f))

private fun starPath(c: Offset, outer: Float, inner: Float): androidx.compose.ui.graphics.Path = androidx.compose.ui.graphics.Path().apply {
    for (k in 0 until 10) {
        val a = -PI.toFloat() / 2f + k * PI.toFloat() / 5f
        val rad = if (k % 2 == 0) outer else inner
        val x = c.x + kotlin.math.cos(a) * rad
        val y = c.y + kotlin.math.sin(a) * rad
        if (k == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
