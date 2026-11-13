package com.tamixa.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.tw_star_dock
import org.jetbrains.compose.resources.painterResource
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.strings.TwilightStrings

/**
 * Twilight-only tabs that the shared [TamixaBottomBar] parameters don't cover. Provided once by the nav host, so the
 * twelve screens that draw the bar don't each need new callbacks.
 */
@Immutable
data class TwilightNavActions(
    val onTamixaAi: () -> Unit = {},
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
 * Twilight bottom bar: a floating navy glass dock with a cyan edge. Five tabs — Home, Explore, Tamixa AI (the glowing
 * star, raised in the centre), Library, Profile. The Open World game is entered from the Home hero. The active tab is gold with a
 * gold underline that slides between tabs. Explore = Fun & Learn, Library = the story library.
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
        DockItem(Icons.Outlined.Explore, Icons.Filled.Explore, TwilightStrings::navExplore, onFunAndLearn),
        null,
        DockItem(Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Filled.MenuBook, TwilightStrings::navLibrary, onLibrary),
        DockItem(Icons.Outlined.Person, Icons.Filled.Person, Strings::profile, onProfile),
    )
    val selectedIndex = when (selectedTab) {
        TamixaTab.Home -> 0
        TamixaTab.FunAndLearn -> 1
        TamixaTab.Library -> 3
        TamixaTab.Profile, TamixaTab.MyVoiceAndAvatar, TamixaTab.Settings -> 4
    }
    val reduceMotion = platformIsReduceMotionEnabled()
    val underline by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (reduceMotion) tween(0) else spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "dockUnderline",
    )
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
        // Warm light under the active icon and the gold underline that slides between tabs.
        Canvas(Modifier.fillMaxSize()) {
            val cx = slot.toPx() * (underline + 0.5f)
            val glowCenter = Offset(cx, size.height * 0.4f)
            drawCircle(
                Brush.radialGradient(listOf(Dock.gold.copy(alpha = 0.22f), Color.Transparent), center = glowCenter, radius = 30.dp.toPx()),
                radius = 30.dp.toPx(),
                center = glowCenter,
            )
            val w = 22.dp.toPx()
            val h = 3.dp.toPx()
            val top = size.height - 9.dp.toPx()
            drawRoundRect(
                Dock.gold.copy(alpha = 0.25f),
                topLeft = Offset(cx - w / 2 - 3.dp.toPx(), top - 2.dp.toPx()),
                size = Size(w + 6.dp.toPx(), h + 4.dp.toPx()),
                cornerRadius = CornerRadius(h),
            )
            drawRoundRect(
                Brush.horizontalGradient(listOf(Dock.goldHighlight, Dock.gold), startX = cx - w / 2, endX = cx + w / 2),
                topLeft = Offset(cx - w / 2, top),
                size = Size(w, h),
                cornerRadius = CornerRadius(h / 2),
            )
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
    val pulse by rememberInfiniteTransition(label = "aiGlow").animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "aiGlowAlpha",
    )
    val glow = if (reduceMotion) 0.85f else pulse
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
        Box(Modifier.offset(y = (-14).dp).size(Dock.mascot), contentAlignment = Alignment.Center) {
            val star = painterResource(Res.drawable.tw_star_dock)
            // Neon yellow glow: a wide soft halo, then blurred yellow copies of the star shape behind the star itself.
            // (Blur needs Android 12+; older phones still get the tinted halo and the radial glow.)
            Canvas(Modifier.size(Dock.mascot + 44.dp)) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(Dock.neon.copy(alpha = 0.75f * glow), Dock.neon.copy(alpha = 0.35f * glow), Dock.gold.copy(alpha = 0.12f * glow), Color.Transparent),
                    ),
                )
            }
            Image(
                star,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(Dock.neon),
                modifier = Modifier.fillMaxSize().scale(1.45f).blur(14.dp, BlurredEdgeTreatment.Unbounded).alpha(glow),
            )
            Image(
                star,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(Dock.neonCore),
                modifier = Modifier.fillMaxSize().scale(1.14f).blur(5.dp, BlurredEdgeTreatment.Unbounded).alpha(glow),
            )
            Image(star, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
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
