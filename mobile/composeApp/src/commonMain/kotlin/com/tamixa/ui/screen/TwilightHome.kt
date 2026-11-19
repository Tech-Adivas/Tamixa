package com.tamixa.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.tamixa.ui.components.book.BookPageSpec
import com.tamixa.ui.components.book.StoryBook
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.tw_featured_chola_king
import com.tamixa.composeapp.generated.resources.tw_featured_clever_elephant
import com.tamixa.composeapp.generated.resources.tw_featured_magic_book
import com.tamixa.composeapp.generated.resources.tw_featured_solar_system
import com.tamixa.composeapp.generated.resources.tw_hero_mascot
import com.tamixa.composeapp.generated.resources.tw_hero_open_world
import com.tamixa.composeapp.generated.resources.tw_hero_poster
import com.tamixa.composeapp.generated.resources.tw_theme_folktales
import com.tamixa.composeapp.generated.resources.tw_theme_life_skills
import com.tamixa.composeapp.generated.resources.tw_theme_nature
import com.tamixa.composeapp.generated.resources.tw_theme_science
import com.tamixa.composeapp.generated.resources.tw_theme_tamil_heritage
import com.tamixa.ui.components.TwilightBackground
import com.tamixa.ui.strings.HomeStrings
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TwilightPalette
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/*
 * Twilight (Open World) home. Artwork: composeResources/drawable/tw_*.jpg, cropped from the approved reference so no
 * baked-in labels remain; every label, button and progress bar here is a real UI element (and translated).
 */

private val Gutter = 16.dp
private val GoldBrush get() = Brush.verticalGradient(listOf(TwilightPalette.goldBright, TwilightPalette.gold, TwilightPalette.goldDeep))

/**
 * Demo value for the Open World hero HUD until the Godot game reports real progress (kept apart from real user data).
 */
private fun Modifier.twilightGlass(shape: RoundedCornerShape = RoundedCornerShape(22.dp), glow: Boolean = false): Modifier =
    this
        .shadow(if (glow) 18.dp else 8.dp, shape, ambientColor = Color.Black, spotColor = if (glow) TwilightPalette.gold else Color.Black)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(TwilightPalette.glassStrong, TwilightPalette.glass)))
        .border(1.dp, Brush.verticalGradient(listOf(TwilightPalette.goldBright.copy(alpha = 0.65f), TwilightPalette.gold.copy(alpha = 0.15f))), shape)

/** Slight press-down scale for tappable cards (cheap: one float animation, no layout change). */
@Composable
private fun Modifier.pressable(onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")
    return this.scale(scale).clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

// ---------- Header ----------

@Composable
internal fun TwilightHomeHeader(
    onMenu: () -> Unit,
    onSearch: () -> Unit,
    onNotifications: () -> Unit,
    onAvatar: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = Gutter, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMenu) { Icon(Icons.Outlined.Menu, Strings.settings(), tint = TwilightPalette.ivory) }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Tamixa",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic),
                    color = TwilightPalette.ivory,
                )
                Icon(Icons.Filled.Star, null, tint = TwilightPalette.gold, modifier = Modifier.padding(start = 2.dp).size(22.dp))
            }
            Text(
                TwilightStrings.tagline(),
                style = MaterialTheme.typography.labelSmall,
                color = TwilightPalette.mist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, Strings.search(), tint = TwilightPalette.ivory) }
        Box {
            IconButton(onClick = onNotifications) { Icon(Icons.Outlined.Notifications, HomeStrings.notifications(), tint = TwilightPalette.ivory) }
            Box(Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 12.dp).size(8.dp).clip(CircleShape).background(Color(0xFFEF4444)))
        }
        Image(
            painter = painterResource(TamixaTheme.assets.avatarDefault),
            contentDescription = Strings.profile(),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .border(2.dp, GoldBrush, CircleShape)
                .clickable(onClick = onAvatar),
        )
    }
}

// ---------- Open World hero ----------

/**
 * Cinematic Open World promotion: the game art with a light HUD over it; tapping it enters the Open World.
 */
@Composable
private fun Badge(text: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(TwilightPalette.night.copy(alpha = 0.7f))
            .border(1.dp, TwilightPalette.gold.copy(alpha = 0.7f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = TwilightPalette.gold, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = TwilightPalette.goldBright)
    }
}

/** Gold pill call-to-action (Enter Open World, Resume, coming-soon fallback). */
@Composable
internal fun GoldButton(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, compact: Boolean = false) {
    Row(
        modifier
            .heightIn(min = if (compact) 40.dp else 52.dp)
            .pressable(onClick)
            .shadow(10.dp, RoundedCornerShape(50), spotColor = TwilightPalette.gold)
            .clip(RoundedCornerShape(50))
            .background(GoldBrush)
            .padding(horizontal = if (compact) 14.dp else 20.dp, vertical = if (compact) 8.dp else 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = TwilightPalette.goldText, modifier = Modifier.size(if (compact) 18.dp else 24.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            style = (if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium).copy(fontWeight = FontWeight.Bold),
            color = TwilightPalette.goldText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!compact) {
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TwilightPalette.goldText, modifier = Modifier.size(20.dp))
        }
    }
}

// ---------- Category book ----------

/**
 * The home book: one spread per category, in the old quick tiles' place. Each button opens an existing section
 * (the first two and last two are the former tiles' destinations).
 */
@Composable
internal fun TwilightCategoryBook(onOpen: (HomeDestination) -> Unit) {
    val categories = listOf(
        BookPageSpec(TwilightStrings.bookEducation(), TwilightStrings.bookEducationSub(), TwilightStrings.bookEducationAction(), Res.drawable.tw_featured_magic_book, tabIcon = Icons.Filled.School, tabColor = Color(0xFF2E5AA8)) to HomeDestination.SchoolClasses,
        BookPageSpec(TwilightStrings.bookKnowledge(), TwilightStrings.bookKnowledgeSub(), TwilightStrings.bookKnowledgeAction(), Res.drawable.tw_featured_solar_system, tabIcon = Icons.Filled.Public, tabColor = Color(0xFF1F7A6D)) to HomeDestination.DailyDiscovery,
        BookPageSpec(TwilightStrings.bookStories(), TwilightStrings.bookStoriesSub(), TwilightStrings.bookStoriesAction(), Res.drawable.tw_theme_folktales, tabIcon = Icons.Filled.AutoStories, tabColor = Color(0xFFB8641E)) to HomeDestination.StoryCategories,
        BookPageSpec(TwilightStrings.bookPlay(), TwilightStrings.bookPlaySub(), TwilightStrings.bookPlayAction(), Res.drawable.tw_hero_open_world, tabIcon = Icons.Filled.SportsEsports, tabColor = Color(0xFF6A3FA0)) to HomeDestination.PlayTheStory,
        BookPageSpec(TwilightStrings.bookQuiz(), TwilightStrings.bookQuizSub(), TwilightStrings.bookQuizAction(), Res.drawable.tw_featured_clever_elephant, tabIcon = Icons.Filled.Quiz, tabColor = Color(0xFF3C7A2E)) to HomeDestination.DailyChallenge,
        BookPageSpec(TwilightStrings.bookSongs(), TwilightStrings.bookSongsSub(), TwilightStrings.bookSongsAction(), Res.drawable.tw_theme_nature, tabIcon = Icons.Filled.MusicNote, tabColor = Color(0xFFB03A6B)) to HomeDestination.Rhymes,
    )
    StoryBook(
        pages = categories.map { it.first },
        onOpen = { onOpen(categories[it].second) },
        modifier = Modifier.padding(top = 6.dp, bottom = 10.dp),
    )
}

// ---------- Sections ----------

@Composable
internal fun TwilightSectionHeader(title: String, icon: ImageVector, onSeeAll: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = Gutter, end = Gutter, top = 18.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = TwilightPalette.gold, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, lineHeight = 22.sp),
            color = TwilightPalette.ivory,
            modifier = Modifier.weight(1f).semantics { heading() },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (onSeeAll != null) {
            Row(
                Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onSeeAll).padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(HomeStrings.seeAll(), style = MaterialTheme.typography.labelLarge, color = TwilightPalette.gold)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TwilightPalette.gold, modifier = Modifier.size(16.dp))
            }
        }
    }
}

private data class FeatureCard(
    val title: () -> String,
    val tag: () -> String,
    val tagIcon: ImageVector,
    val minutes: Int,
    val art: DrawableResource,
    val destination: HomeDestination,
)

/** Featured experiences from the approved design; each opens the closest existing section of the app. */
private val featureCards = listOf(
    FeatureCard(TwilightStrings::cholaKing, TwilightStrings::tagHistory, Icons.Filled.AccountBalance, 15, Res.drawable.tw_featured_chola_king, HomeDestination.Tales),
    FeatureCard(TwilightStrings::cleverElephant, TwilightStrings::tagNature, Icons.Filled.Eco, 12, Res.drawable.tw_featured_clever_elephant, HomeDestination.Tales),
    FeatureCard(TwilightStrings::solarSystem, TwilightStrings::tagScience, Icons.Filled.Science, 10, Res.drawable.tw_featured_solar_system, HomeDestination.DailyDiscovery),
    FeatureCard(TwilightStrings::magicBook, TwilightStrings::themeLifeSkills, Icons.Filled.AutoStories, 10, Res.drawable.tw_featured_magic_book, HomeDestination.LearnWithTamixa),
)

@Composable
internal fun TwilightFeaturedRow(
    onOpen: (HomeDestination) -> Unit,
    stories: List<com.tamixa.domain.Story> = emptyList(),
    apiBaseUrl: String? = null,
    onStory: (com.tamixa.domain.Story) -> Unit = {},
) {
    // Real stories ride the 3D orbit (their own covers); the fixed cards only when none are loaded (e.g. offline).
    if (stories.isNotEmpty()) {
        com.tamixa.ui.components.StoryOrbitCarousel(
            items = stories,
            onOpen = onStory,
        ) { story, isCentre, onTap -> FeaturedStoryPoster(story, apiBaseUrl, active = isCentre, onClick = onTap) }
        return
    }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Gutter),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        featureCards.forEach { card ->
            val shape = RoundedCornerShape(18.dp)
            // Poster card: the picture fills the whole card and the title sits on it, over a soft fade at the bottom.
            Box(
                Modifier
                    .width(168.dp)
                    .height(232.dp)
                    .pressable { onOpen(card.destination) }
                    .shadow(10.dp, shape)
                    .clip(shape)
                    .background(TwilightPalette.glass)
                    .border(1.dp, TwilightPalette.gold.copy(alpha = 0.45f), shape),
                contentAlignment = Alignment.BottomStart,
            ) {
                Image(painterResource(card.art), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.45f to Color.Transparent,
                            0.75f to Color.Black.copy(alpha = 0.55f),
                            1f to Color.Black.copy(alpha = 0.88f),
                        ),
                    ),
                )
                Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                    Text(
                        card.title(),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, lineHeight = 19.sp),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.heightIn(min = 38.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(card.tagIcon, null, tint = TwilightPalette.gold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "${card.tag()} • ${TwilightStrings.minutes(card.minutes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TwilightPalette.mist,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** A library story as a poster card: its cover fills the card, the title and length sit on a soft fade at the bottom. */
@Composable
private fun FeaturedStoryPoster(story: com.tamixa.domain.Story, apiBaseUrl: String?, active: Boolean = true, onClick: () -> Unit) {
    val title = (story.title ?: story.theme).substringBefore(" — ").removePrefix("[டெமோ]").trim()
    val playStory = com.tamixa.ui.isPlayTheStoryStory(story)
    com.tamixa.ui.components.CinematicStoryCover(
        story = story,
        title = title,
        // Play the Story cards say "Play", Learn with Tamixa ones say "Learn".
        footerIcon = if (playStory) Icons.Filled.SportsEsports else Icons.Filled.School,
        footer = if (playStory) TwilightStrings.play() else TwilightStrings.learn(),
        cornerLabel = TwilightStrings.minutes(kotlin.math.max(1, story.readingTimeMinutes.toInt())),
        apiBaseUrl = apiBaseUrl,
        modifier = Modifier.pressable(onClick),
        active = active,
    )
}

private data class ThemeCard(val title: () -> String, val art: DrawableResource, val destination: HomeDestination)

private val themeCards = listOf(
    ThemeCard(TwilightStrings::themeHeritage, Res.drawable.tw_theme_tamil_heritage, HomeDestination.Thirukkural),
    ThemeCard(TwilightStrings::themeNature, Res.drawable.tw_theme_nature, HomeDestination.DailyDiscovery),
    ThemeCard(TwilightStrings::themeScience, Res.drawable.tw_theme_science, HomeDestination.DailyDiscovery),
    ThemeCard(TwilightStrings::themeLifeSkills, Res.drawable.tw_theme_life_skills, HomeDestination.LearnWithTamixa),
    ThemeCard(TwilightStrings::themeFolktales, Res.drawable.tw_theme_folktales, HomeDestination.Tales),
)

@Composable
internal fun TwilightThemeRow(onOpen: (HomeDestination) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Gutter),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        themeCards.forEach { card ->
            ArtTile(card.title(), card.art, width = 140.dp, height = 104.dp) { onOpen(card.destination) }
        }
    }
}

@Composable
private fun ArtTile(title: String, art: DrawableResource, width: Dp, height: Dp, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier
            .width(width)
            .height(height)
            .pressable(onClick)
            .shadow(8.dp, shape)
            .clip(shape)
            .background(TwilightPalette.glass)
            .border(1.dp, TwilightPalette.gold.copy(alpha = 0.45f), shape),
    ) {
        Image(painterResource(art), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))))
        Text(
            title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, lineHeight = 18.sp),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 8.dp, vertical = 8.dp),
        )
    }
}

// ---------- Open World coming soon ----------

/** Shown by "Enter Open World", "Watch Trailer" and "Resume" until the Godot game is in the app. */
@Composable
fun OpenWorldComingSoonScreen(onBack: () -> Unit, onPlayStory: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        TwilightBackground()
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = 32.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.padding(4.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, TwilightStrings.back(), tint = TwilightPalette.ivory)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Gutter)
                    .aspectRatio(660f / 405f)
                    .twilightGlass(RoundedCornerShape(26.dp), glow = true),
            ) {
                Image(painterResource(Res.drawable.tw_hero_poster), TwilightStrings.openWorldTitle(), contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Column(Modifier.padding(horizontal = 24.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Badge(TwilightStrings.openWorldBadge(), Icons.Filled.Explore)
                Spacer(Modifier.height(12.dp))
                Text(
                    TwilightStrings.comingSoonTitle(),
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = TamixaTheme.fonts.display, fontWeight = FontWeight.Bold),
                    color = TwilightPalette.gold,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(10.dp))
                Text(TwilightStrings.comingSoonBody(), style = MaterialTheme.typography.bodyLarge, color = TwilightPalette.ivory, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                GoldButton(TwilightStrings.meanwhile(), Icons.AutoMirrored.Filled.MenuBook, onPlayStory, Modifier.fillMaxWidth())
            }
        }
    }
}
