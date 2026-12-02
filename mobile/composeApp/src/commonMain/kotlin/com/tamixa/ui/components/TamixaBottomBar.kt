package com.tamixa.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaTheme

enum class TamixaTab {
    Home,
    Library,
    FunAndLearn,
    Profile,
    /** Voice/Avatar hub; show Profile tab as selected. */
    MyVoiceAndAvatar,
    /** Settings; show Profile tab as selected. */
    Settings,
    /** Notes (Twilight bar only; the classic bar has no Notes tab and shows Home). */
    Notes,
    /** Saved: favourites and stories to continue (Twilight bar only; the classic bar has no Saved tab and shows Home). */
    Saved,
    /** Poster wall of every story, opened from the Tamixa face (2026-12-01); no side tab is highlighted. */
    Explore,
}

/** Bar geometry (approved reference: curved notch that slides to the selected tab). */
private val BarHeight = 66.dp
private val BarCorner = 24.dp
private val BubbleSize = 50.dp
/** How far the bubble rises above the bar's top edge. */
private val BubbleRise = 6.dp
/** Gap between the bubble and the notch wall. */
private val NotchGap = 7.dp
/** Half-width of the notch where it meets the bar's top edge. */
private val NotchHalfWidth = 46.dp
private val RowInset = 10.dp

/**
 * Each tab screen draws its own bar, so the last selected index is remembered here; a new bar starts from it
 * and slides the notch to the new tab (the hand-off animation in the reference).
 */
private object BottomBarMemory {
    var lastIndex by mutableIntStateOf(0)
}

private data class NavItem(val icon: ImageVector, val label: () -> String, val onClick: () -> Unit)

/** Whether screens show the bottom navigation bar (back on 2026-11-28: Home · Tamixa face · Stories). */
const val BOTTOM_BAR_ENABLED = true

/**
 * Floating notched nav: a rounded bar with a curved cut-out under the selected tab, which sits in a raised
 * circle. Colours come from [TamixaTheme]: Modern = white/blue (black/lavender at night); Ancient = ivory bar with a
 * gold outline and an emerald circle with a gold ring.
 */
@Composable
fun TamixaBottomBar(
    selectedTab: TamixaTab,
    onHome: () -> Unit,
    onLibrary: () -> Unit,
    onFunAndLearn: () -> Unit,
    onProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Switched off 2026-11-27 and back on 2026-11-28 with the user's new layout (see TwilightBottomBar).
    if (!BOTTOM_BAR_ENABLED) return
    if (TamixaTheme.isTwilight) {
        TwilightBottomBar(selectedTab, onHome, onLibrary, onFunAndLearn, onProfile, modifier)
        return
    }
    val colors = TamixaTheme.colors
    val barColor = colors.navBar
    val bubbleColor = colors.navBubble
    val bubbleIcon = colors.navBubbleIcon
    val idleIcon = colors.navIcon
    val barBorder = colors.navBarBorder
    val bubbleBorder = colors.navBubbleBorder

    // The Fun & Learn tab is left out while that section is off (see FunAndLearnFeature).
    val showFunAndLearn = com.tamixa.ui.FunAndLearnFeature.ENABLED
    val items = listOfNotNull(
        NavItem(Icons.Filled.Home, Strings::home, onHome),
        // No library tab: stories open from Home (கதைக்களம்) and the family circle (நீதிக் கதைகள்).
        if (showFunAndLearn) NavItem(Icons.Filled.AutoAwesome, Strings::funAndLearn, onFunAndLearn) else null,
        NavItem(Icons.Filled.Person, Strings::profile, onProfile),
    )
    val profileIndex = items.lastIndex
    val selectedIndex = when (selectedTab) {
        TamixaTab.Home -> 0
        TamixaTab.Library -> 0
        TamixaTab.FunAndLearn -> if (showFunAndLearn) 1 else 0
        TamixaTab.Profile, TamixaTab.MyVoiceAndAvatar, TamixaTab.Settings -> profileIndex
        TamixaTab.Notes, TamixaTab.Saved, TamixaTab.Explore -> 0
    }
    val position = remember { Animatable(BottomBarMemory.lastIndex.toFloat()) }
    LaunchedEffect(selectedIndex) {
        BottomBarMemory.lastIndex = selectedIndex
        position.animateTo(
            selectedIndex.toFloat(),
            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(BarHeight + BubbleRise),
    ) {
        val density = LocalDensity.current
        val widthDp = maxWidth
        val slot = (widthDp - RowInset * 2) / items.size
        val centerX: Dp = RowInset + slot * (position.value + 0.5f)

        Canvas(Modifier.fillMaxSize()) {
            val top = BubbleRise.toPx()
            val bar = Path().apply {
                addRoundRect(
                    RoundRect(0f, top, size.width, size.height, CornerRadius(BarCorner.toPx())),
                )
            }
            val cx = with(density) { centerX.toPx() }
            val half = NotchHalfWidth.toPx()
            val depth = (BubbleSize - BubbleRise + NotchGap).toPx()
            val bottomRound = (BubbleSize / 2 + NotchGap).toPx()
            val notch = Path().apply {
                moveTo(cx - half, 0f)
                lineTo(cx - half, top)
                cubicTo(cx - half * 0.55f, top, cx - bottomRound, top + depth, cx, top + depth)
                cubicTo(cx + bottomRound, top + depth, cx + half * 0.55f, top, cx + half, top)
                lineTo(cx + half, 0f)
                close()
            }
            val shape = Path.combine(PathOperation.Difference, bar, notch)
            // Soft drop shadow, then the bar.
            translate(top = 1.5.dp.toPx()) {
                drawPath(shape, colors.navShadow)
            }
            drawPath(shape, barColor)
            if (barBorder != Color.Transparent) {
                drawPath(shape, barBorder, style = Stroke(width = 2.dp.toPx()))
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .height(BarHeight)
                .align(Alignment.BottomStart)
                .padding(horizontal = RowInset),
        ) {
            items.forEachIndexed { index, item ->
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Tab,
                            onClick = { if (index != selectedIndex) item.onClick() },
                        )
                        .semantics {
                            contentDescription = item.label()
                            selected = index == selectedIndex
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // The selected icon lives in the bubble; hide it in the row while the notch is on it.
                    val distance = kotlin.math.abs(position.value - index)
                    Icon(
                        item.icon,
                        contentDescription = null,
                        tint = idleIcon.copy(alpha = idleIcon.alpha * distance.coerceIn(0f, 1f)),
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }

        Surface(
            shape = CircleShape,
            color = bubbleColor,
            shadowElevation = 6.dp,
            border = if (bubbleBorder != Color.Transparent) BorderStroke(3.dp, bubbleBorder) else null,
            modifier = Modifier
                .offset(x = centerX - BubbleSize / 2)
                .size(BubbleSize),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    items[selectedIndex].icon,
                    contentDescription = null,
                    tint = bubbleIcon,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}
