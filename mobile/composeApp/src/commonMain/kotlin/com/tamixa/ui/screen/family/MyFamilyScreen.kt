package com.tamixa.ui.screen.family

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.ui.components.ThemedScreenBackground
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TwilightPalette
import kotlinx.coroutines.delay

/** What a My Family tile opens. [ComingSoon] = a slot reserved for a feature that is not built yet. */
enum class MyFamilyDestination { VoiceCreation, AvatarCreation, MoralStories, PlayTheStory, ComingSoon }

private data class FamilyTile(
    val title: () -> String,
    val subtitle: () -> String,
    val icon: ImageVector,
    val destination: MyFamilyDestination,
)

private val familyTiles = listOf(
    FamilyTile(TwilightStrings::familyVoice, TwilightStrings::familyVoiceSub, Icons.Outlined.Mic, MyFamilyDestination.VoiceCreation),
    FamilyTile(TwilightStrings::familyAvatar, TwilightStrings::familyAvatarSub, Icons.Outlined.Face, MyFamilyDestination.AvatarCreation),
    FamilyTile(TwilightStrings::moralStories, TwilightStrings::familyMoralSub, Icons.AutoMirrored.Outlined.MenuBook, MyFamilyDestination.MoralStories),
    FamilyTile(TwilightStrings::playTheStory, TwilightStrings::familyPlaySub, Icons.Outlined.SportsEsports, MyFamilyDestination.PlayTheStory),
    FamilyTile(TwilightStrings::familyComingTitle, TwilightStrings::familyComingSub, Icons.Outlined.AddCircleOutline, MyFamilyDestination.ComingSoon),
    FamilyTile(TwilightStrings::familyComingTitle, TwilightStrings::familyComingSub, Icons.Outlined.AddCircleOutline, MyFamilyDestination.ComingSoon),
)

private val GoldBrush get() = Brush.verticalGradient(listOf(TwilightPalette.goldBright, TwilightPalette.goldInk, TwilightPalette.goldDeep))

/**
 * My Family (opened from the Home "Family Circle" object): a heading and a 2 × 3 grid of hologram tiles in the Home style
 * (a glowing gold portal ring with the feature's icon floating above it). Two slots are reserved for upcoming features.
 */
@Composable
fun MyFamilyScreen(onBack: () -> Unit, onOpen: (MyFamilyDestination) -> Unit) {
    var comingSoon by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        ThemedScreenBackground()
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, Strings.back(), tint = TwilightPalette.goldBright)
                }
            }
            Text(
                TwilightStrings.myFamily(),
                style = TextStyle(
                    fontFamily = TamixaTheme.fonts.display,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    brush = GoldBrush,
                ),
                modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() },
            )
            Text(
                TwilightStrings.myFamilySub(),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TwilightPalette.ivory.copy(alpha = 0.85f),
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 18.dp),
            )
            familyTiles.chunked(2).forEachIndexed { row, pair ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    pair.forEachIndexed { col, tile ->
                        HologramTile(tile, index = row * 2 + col, modifier = Modifier.weight(1f)) {
                            if (tile.destination == MyFamilyDestination.ComingSoon) comingSoon = true else onOpen(tile.destination)
                        }
                    }
                }
            }
        }
    }
    if (comingSoon) {
        AlertDialog(
            onDismissRequest = { comingSoon = false },
            title = { Text(TwilightStrings.comingSoonTitle()) },
            text = { Text(TwilightStrings.familyComingSub()) },
            confirmButton = { TextButton(onClick = { comingSoon = false }) { Text(Strings.close()) } },
        )
    }
}

/**
 * Hologram tile: a teal glass panel with a thin gold edge; inside, a glowing gold medallion with the feature icon floats
 * over a gold portal ring (pop-up entrance, gentle bob, a light ring spreading out), with the title and subtitle below.
 * Motion is read in the layer / draw phase only and is off with reduced motion.
 */
@Composable
private fun HologramTile(tile: FamilyTile, index: Int, modifier: Modifier, onClick: () -> Unit) {
    val reduceMotion = platformIsReduceMotionEnabled()
    val soon = tile.destination == MyFamilyDestination.ComingSoon
    val appear = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (reduceMotion) return@LaunchedEffect
        delay(90L * index)
        appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 240f))
    }
    val idle = if (reduceMotion) null else rememberInfiniteTransition(label = "familyHolo")
    val bob = idle?.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse, StartOffset(300 * index)), label = "familyBob",
    )
    val ripple = idle?.animateFloat(
        0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart, StartOffset(420 * index)), label = "familyRipple",
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "familyPress")
    val gold = TwilightPalette.goldInk
    val champ = TwilightPalette.goldBright
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .graphicsLayer {
                val a = appear.value
                alpha = a.coerceIn(0f, 1f)
                translationY = (1f - a) * 40.dp.toPx()
            }
            .scale(pressScale)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(TwilightPalette.navyLight.copy(alpha = 0.55f), TwilightPalette.glass.copy(alpha = 0.55f)),
                ),
            )
            .border(1.dp, Brush.verticalGradient(listOf(champ.copy(alpha = 0.7f), gold.copy(alpha = 0.15f))), shape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(top = 12.dp, bottom = 14.dp, start = 10.dp, end = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(118.dp), contentAlignment = Alignment.BottomCenter) {
            // Gold portal ring with a soft glow and a spreading ring of light.
            Box(
                Modifier
                    .width(104.dp)
                    .height(28.dp)
                    .drawBehind {
                        val w = size.width; val h = size.height
                        drawOval(Brush.radialGradient(listOf(champ.copy(alpha = 0.32f), Color.Transparent), center = center, radius = w / 2f))
                        drawOval(gold.copy(alpha = if (soon) 0.25f else 0.55f), style = Stroke(6.dp.toPx()))
                        drawOval(champ.copy(alpha = if (soon) 0.5f else 1f), style = Stroke(1.6.dp.toPx()))
                        val p = ripple?.value
                        if (p != null && !soon) {
                            val s = 0.85f + 0.45f * p
                            drawOval(
                                gold.copy(alpha = 0.6f * (1f - p)),
                                topLeft = Offset(w * (1 - s) / 2f, h * (1 - s) / 2f),
                                size = Size(w * s, h * s),
                                style = Stroke(1.dp.toPx()),
                            )
                        }
                    },
            )
            // Floating gold medallion with the icon (hologram light from the ring below).
            Box(
                Modifier
                    .padding(bottom = 16.dp)
                    .size(72.dp)
                    .graphicsLayer { translationY = -(bob?.value ?: 0f) * 8.dp.toPx() }
                    .drawBehind {
                        // light beam rising from the ring
                        drawRect(
                            Brush.verticalGradient(listOf(Color.Transparent, champ.copy(alpha = if (soon) 0.05f else 0.16f))),
                            topLeft = Offset(size.width * 0.12f, size.height * 0.2f),
                            size = Size(size.width * 0.76f, size.height * 1.05f),
                        )
                    }
                    .shadow(14.dp, CircleShape, ambientColor = gold, spotColor = gold)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(TwilightPalette.navyLight, TwilightPalette.glass)))
                    .border(2.dp, GoldBrush, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(tile.icon, null, tint = if (soon) champ.copy(alpha = 0.6f) else champ, modifier = Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            tile.title(),
            style = TextStyle(
                fontFamily = TamixaTheme.fonts.display,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                brush = GoldBrush,
                textAlign = TextAlign.Center,
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            tile.subtitle(),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
            color = TwilightPalette.ivory.copy(alpha = 0.85f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 3.dp),
        )
    }
}
