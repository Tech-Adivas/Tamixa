package com.tamixa.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.marutham_card_family
import com.tamixa.composeapp.generated.resources.marutham_card_immersive
import com.tamixa.composeapp.generated.resources.marutham_card_lens
import com.tamixa.composeapp.generated.resources.marutham_card_stories
import com.tamixa.composeapp.generated.resources.marutham_scene
import com.tamixa.composeapp.generated.resources.marutham_scroll
import com.tamixa.ui.strings.HomeStrings
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TwilightPalette
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/*
 * Marutham home (2026-11-25): the mobile version of the website home (web/src/pages/MaruthamHome.tsx on the
 * web/backend branch). Deep green and amber gold, the glowing stone arch opening onto the Marutham fields, the
 * "Enter a World, Live the Experience" title, the Marutham scroll with Enter World and four feature cards.
 * Artwork: composeResources/drawable/marutham_*.webp, copied from the website (web/public/marutham).
 * Static: no infinite animations (Home is already the heaviest screen).
 */

private val Gutter = 16.dp
private val GoldBrush get() = Brush.verticalGradient(listOf(TwilightPalette.goldBright, TwilightPalette.gold, TwilightPalette.goldDeep))

/** Slight press-down scale for tappable cards (one float animation, no layout change). */
@Composable
private fun Modifier.maruthamPressable(onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "maruthamPress")
    return this.scale(scale).clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
}

/** Heading text style in the theme's display face (Fraunces in Marutham). */
@Composable
private fun displayStyle(size: Int, italic: Boolean = false, weight: FontWeight = FontWeight.Bold): TextStyle =
    TextStyle(
        fontFamily = TamixaTheme.fonts.display,
        fontWeight = weight,
        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
        fontSize = size.sp,
        lineHeight = (size * 1.15f).sp,
    )

// ---------- Hero ----------

/**
 * The arch scene with the glass top bar over it, the two-line title, the intro with a gold rule and the Marutham scroll
 * with Enter World (which opens the Open World coming-soon screen until the game is in the app).
 */
@Composable
internal fun MaruthamHomeHero(
    onSearch: () -> Unit,
    onNotifications: () -> Unit,
    onAvatar: () -> Unit,
    onEnterWorld: () -> Unit,
) {
    Box(Modifier.fillMaxWidth()) {
        // Scene: cropped to a tall phone frame with the arch on the right, then shaded like the website (dark on the
        // left for the text, fading into the page green at the bottom).
        Box(Modifier.matchParentSize()) {
            Image(
                painter = painterResource(Res.drawable.marutham_scene),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignmentArch,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(
                        0f to TwilightPalette.night.copy(alpha = 0.85f),
                        0.5f to TwilightPalette.night.copy(alpha = 0.35f),
                        1f to Color.Transparent,
                    ),
                ),
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to TwilightPalette.night.copy(alpha = 0.55f),
                        0.25f to Color.Transparent,
                        0.8f to TwilightPalette.navy.copy(alpha = 0.6f),
                        1f to TwilightPalette.navy,
                    ),
                ),
            )
        }
        Column(Modifier.fillMaxWidth()) {
            MaruthamTopBar(onSearch, onNotifications, onAvatar)
            Column(Modifier.padding(start = Gutter, end = Gutter, top = 26.dp)) {
                Text(
                    TwilightStrings.maruthamTitleTop(),
                    style = displayStyle(30, italic = true, weight = FontWeight.ExtraBold),
                    color = TwilightPalette.ivory,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    TwilightStrings.maruthamTitleGold(),
                    style = displayStyle(30, italic = true, weight = FontWeight.ExtraBold).copy(brush = GoldBrush),
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier.width(150.dp).height(2.dp).background(
                        Brush.horizontalGradient(listOf(TwilightPalette.gold, TwilightPalette.gold.copy(alpha = 0f))),
                    ),
                )
                Spacer(Modifier.height(14.dp))
                Row(Modifier.heightIn(min = 40.dp)) {
                    Box(Modifier.width(3.dp).height(64.dp).background(TwilightPalette.gold))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        TwilightStrings.maruthamIntro(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TwilightPalette.ivory.copy(alpha = 0.92f),
                        modifier = Modifier.width(280.dp),
                    )
                }
            }
            // Room for the arch and the fields to show between the intro and the scroll.
            Spacer(Modifier.height(96.dp))
            MaruthamSign(onEnterWorld, Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Arch sits right of centre in the artwork; keep it in frame on a narrow phone. */
private val BiasAlignmentArch = androidx.compose.ui.BiasAlignment(horizontalBias = 0.35f, verticalBias = -0.2f)

/** Glass pill top bar like the website's: brand on the left, search, notifications and the avatar on the right. */
@Composable
private fun MaruthamTopBar(onSearch: () -> Unit, onNotifications: () -> Unit, onAvatar: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .statusBarsPadding()
            .padding(start = Gutter, end = Gutter, top = 10.dp)
            .fillMaxWidth()
            .shadow(14.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(TwilightPalette.navyMid.copy(alpha = 0.82f))
            .border(1.dp, TwilightPalette.goldLine, shape)
            .padding(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "TAMIXA",
            style = displayStyle(22, weight = FontWeight.Bold).copy(letterSpacing = 1.sp),
            color = TwilightPalette.ivory,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, Strings.search(), tint = TwilightPalette.ivory) }
        Box {
            IconButton(onClick = onNotifications) { Icon(Icons.Outlined.Notifications, HomeStrings.notifications(), tint = TwilightPalette.ivory) }
            Box(Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 13.dp).size(7.dp).clip(CircleShape).background(Color(0xFFEF4444)))
        }
        Image(
            painter = painterResource(TamixaTheme.assets.avatarDefault),
            contentDescription = Strings.profile(),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .border(2.dp, GoldBrush, CircleShape)
                .clickable(role = Role.Button, onClick = onAvatar),
        )
    }
}

/** The parchment scroll with "Marutham · Water for Every Field" and the gold Enter World button under it. */
@Composable
private fun MaruthamSign(onEnterWorld: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = Gutter), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.width(320.dp).aspectRatio(1000f / 354f), contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(Res.drawable.marutham_scroll),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    TwilightStrings.maruthamSignName(),
                    style = displayStyle(26, weight = FontWeight.ExtraBold),
                    color = Color(0xFF4A2A0C),
                )
                Text(
                    TwilightStrings.maruthamSignSub(),
                    style = displayStyle(14, italic = true, weight = FontWeight.SemiBold),
                    color = Color(0xFF6B3F14),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier
                .heightIn(min = 52.dp)
                .maruthamPressable(onEnterWorld)
                .shadow(14.dp, RoundedCornerShape(50), spotColor = TwilightPalette.gold)
                .clip(RoundedCornerShape(50))
                .background(GoldBrush)
                .border(1.dp, TwilightPalette.goldBright, RoundedCornerShape(50))
                .padding(horizontal = 26.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.PlayArrow, null, tint = TwilightPalette.goldText, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                TwilightStrings.enterWorld(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = TwilightPalette.goldText,
            )
        }
    }
}

// ---------- Feature cards ----------

private data class MaruthamCard(
    val title: () -> String,
    val text: () -> String,
    val icon: ImageVector,
    val art: DrawableResource,
    val amber: Boolean,
    /** Null = Family Circle (coming soon, like the bottom bar's Family button). */
    val destination: HomeDestination?,
)

private val maruthamCards = listOf(
    MaruthamCard(TwilightStrings::cardImmersive, TwilightStrings::cardImmersiveText, Icons.Outlined.Visibility, Res.drawable.marutham_card_immersive, amber = false, HomeDestination.OpenWorld),
    MaruthamCard(TwilightStrings::cardStories, TwilightStrings::cardStoriesText, Icons.AutoMirrored.Outlined.MenuBook, Res.drawable.marutham_card_stories, amber = true, HomeDestination.StoryCategories),
    MaruthamCard(TwilightStrings::cardLens, TwilightStrings::cardLensText, Icons.Outlined.Search, Res.drawable.marutham_card_lens, amber = false, HomeDestination.GeneralKnowledge),
    MaruthamCard(TwilightStrings::cardFamily, TwilightStrings::cardFamilyText, Icons.Outlined.Groups, Res.drawable.marutham_card_family, amber = true, null),
)

/** The website's four feature cards, stacked: green and amber in turn, a gold icon ring, the picture on the right. */
@Composable
internal fun MaruthamFeatureCards(onOpen: (HomeDestination) -> Unit) {
    var familySoon by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        maruthamCards.forEach { card ->
            MaruthamFeatureCard(card) { card.destination?.let(onOpen) ?: run { familySoon = true } }
        }
    }
    if (familySoon) {
        AlertDialog(
            onDismissRequest = { familySoon = false },
            title = { Text(TwilightStrings.comingSoonTitle()) },
            text = { Text(TwilightStrings.familyComingSoon()) },
            confirmButton = { TextButton(onClick = { familySoon = false }) { Text(Strings.close()) } },
        )
    }
}

@Composable
private fun MaruthamFeatureCard(card: MaruthamCard, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val fill = if (card.amber) listOf(TwilightPalette.amber, TwilightPalette.amberLight) else listOf(TwilightPalette.navyMid, TwilightPalette.navyLight)
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 124.dp)
            .maruthamPressable(onClick)
            .shadow(10.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(Brush.horizontalGradient(fill))
            .border(1.dp, TwilightPalette.goldLine, shape),
    ) {
        // Picture on the right half, faded into the card colour. Wrapped in matchParentSize so it gets the card's
        // measured height (a bare fillMaxHeight gets no height inside the lazy list).
        Box(Modifier.matchParentSize()) {
        Box(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(170.dp)) {
            Image(
                painter = painterResource(card.art),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                Modifier.matchParentSize().background(
                    Brush.horizontalGradient(0f to fill.last(), 0.55f to fill.last().copy(alpha = 0.55f), 1f to fill.last().copy(alpha = 0.1f)),
                ),
            )
        }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(TwilightPalette.night.copy(alpha = 0.45f))
                    .border(1.5.dp, GoldBrush, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(card.icon, null, tint = TwilightPalette.goldBright, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(14.dp))
            Box(Modifier.width(1.dp).height(64.dp).background(TwilightPalette.goldLine))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    card.title(),
                    style = displayStyle(19, weight = FontWeight.Bold),
                    color = TwilightPalette.ivory,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    card.text(),
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = TwilightPalette.ivory.copy(alpha = 0.85f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ---------- Section header ----------

/** Section heading in the Marutham style: sprout icon, italic display title, gold "see all". */
@Composable
internal fun MaruthamSectionHeader(title: String, onSeeAll: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = Gutter, end = Gutter, top = 22.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Eco, null, tint = TwilightPalette.gold, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            title,
            style = displayStyle(22, italic = true, weight = FontWeight.ExtraBold),
            color = TwilightPalette.ivory,
            modifier = Modifier.weight(1f).semantics { heading() },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (onSeeAll != null) {
            Row(
                Modifier.clip(RoundedCornerShape(50)).clickable(role = Role.Button, onClick = onSeeAll).padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(HomeStrings.seeAll(), style = MaterialTheme.typography.labelLarge, color = TwilightPalette.goldInk)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TwilightPalette.goldInk, modifier = Modifier.size(16.dp))
            }
        }
    }
}
