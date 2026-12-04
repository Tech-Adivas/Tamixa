package com.tamixa.ui.screen

import com.tamixa.ui.components.HeritageHeaderStyle
import com.tamixa.ui.theme.TamixaTheme
import androidx.compose.ui.graphics.compositeOver
import com.tamixa.ui.theme.TwilightPalette
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.az_learn_tamixa
import com.tamixa.composeapp.generated.resources.az_pov
import com.tamixa.composeapp.generated.resources.az_rhymes
import com.tamixa.composeapp.generated.resources.az_series
import com.tamixa.composeapp.generated.resources.az_tales
import com.tamixa.ui.components.ThemedChip
import com.tamixa.ui.components.ThemedPageHeader
import com.tamixa.ui.components.ThemedScreenBackground
import com.tamixa.ui.components.TamixaBottomBar
import com.tamixa.ui.components.TamixaTab
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaDesignTokens
import com.tamixa.ui.theme.TamixaPastel
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** Category screens inside the library (used by [LibraryScreen]). */
enum class LibraryCategory { Stories, Play, LearnWithTamixa, PlayTheStory, Rashomon, Thiraiyattam, KathaiKelu, Series }

/** The story categories shown in the Categories tab grid (2 columns), in display order. Games live in Fun & Learn. */
enum class StoryCategory { Moral, Pov, Series, LearnWithTamixa, Rhymes }

/** Story category tiles shown in the Stories hub. தொடர் கதைகள் (Series) is hidden until series stories exist. */
private val VisibleStoryCategories = StoryCategory.entries.filter {
    it != StoryCategory.Series && (com.tamixa.ui.FunAndLearnFeature.ENABLED || it != StoryCategory.Rhymes)
}

private data class CategoryTileStyle(
    val title: () -> String,
    val art: DrawableResource,
    val tint: List<Color>,
)

private fun StoryCategory.style(): CategoryTileStyle = when (this) {
    StoryCategory.Moral -> CategoryTileStyle(Strings::categoryTales, Res.drawable.az_tales, TamixaPastel.tintPink)
    StoryCategory.Pov -> CategoryTileStyle(Strings::categoryPovStories, Res.drawable.az_pov, TamixaPastel.tintMint)
    StoryCategory.Series -> CategoryTileStyle(Strings::categorySeriesStories, Res.drawable.az_series, TamixaPastel.tintYellow)
    StoryCategory.LearnWithTamixa -> CategoryTileStyle(Strings::categoryLearnWithTamixa, Res.drawable.az_learn_tamixa, TamixaPastel.tintLavender)
    StoryCategory.Rhymes -> CategoryTileStyle(Strings::categoryRhymes, Res.drawable.az_rhymes, TamixaPastel.tintSky)
}

/**
 * Categories tab landing (Pastel Sky): an optional featured "Play the story" tile, then a 2-column grid of pastel
 * category tiles (Tales, POV, Series, Learn with Tamixa, Rhymes). Tales opens the regular (non-interactive) story
 * list, POV the point-of-view interactive ones, Learn with Tamixa the short teach-a-skill ones and Rhymes the rhymes
 * library; empty or unwired tiles show "Coming soon" (see [onOpenCategory]).
 */
@Composable
fun LibraryCategoriesScreen(
    /** Regular (non-interactive) stories after the age filter; null hides the count (e.g. still loading). */
    moralStoriesCount: Int?,
    /** Interactive (point-of-view) stories after the age filter; null hides the count. */
    povStoriesCount: Int?,
    /** Short "Learn with Tamixa" stories after the age filter; null hides the count. */
    learnWithTamixaCount: Int?,
    onOpenCategory: (StoryCategory) -> Unit,
    /** "Play the story" stories after the age filter; null hides the count. */
    playTheStoryCount: Int? = null,
    /** Opens முடிவெடு (decision stories); null hides its featured tile. */
    onOpenPlayTheStory: (() -> Unit)? = null,
    /** மாற்றி யோசி (Rashomon) stories after the age filter; null hides the count. */
    rashomonCount: Int? = null,
    /** Opens மாற்றி யோசி; null hides its featured tile. */
    onOpenRashomon: (() -> Unit)? = null,
    onNavigateToHome: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToShortContent: () -> Unit,
    onNavigateToProfile: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        ThemedScreenBackground()
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                ThemedPageHeader(
                    title = Strings.categoriesTab(),
                    subtitle = Strings.libraryCategoriesPrompt(),
                    onBack = onNavigateToHome,
                    heritageStyle = HeritageHeaderStyle.Banner,
                )
            },
            bottomBar = {
                TamixaBottomBar(
                    selectedTab = TamixaTab.Library,
                    onHome = onNavigateToHome,
                    onLibrary = onNavigateToLibrary,
                    onFunAndLearn = onNavigateToShortContent,
                    onProfile = onNavigateToProfile,
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = TamixaDesignTokens.smallSpacing),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (onOpenPlayTheStory != null) {
                    PlayTheStoryTile(
                        title = Strings.categoryPlayTheStory(),
                        subtitle = Strings.playTheStoryTileSubtitle(),
                        icon = Icons.Filled.TheaterComedy,
                        badge = playTheStoryCount?.let { Strings.libraryCategoryStoryCount(it) },
                        onClick = onOpenPlayTheStory,
                    )
                }
                if (onOpenRashomon != null) {
                    PlayTheStoryTile(
                        title = Strings.categoryRashomon(),
                        subtitle = Strings.rashomonTileSubtitle(),
                        icon = Icons.Filled.Groups,
                        badge = rashomonCount?.let { Strings.libraryCategoryStoryCount(it) },
                        onClick = onOpenRashomon,
                    )
                }
                // A category with stories shows its count; one known to be empty (or not wired yet) is "Coming soon".
                fun countFor(category: StoryCategory): Int? = when (category) {
                    StoryCategory.Moral -> moralStoriesCount
                    StoryCategory.Pov -> povStoriesCount
                    StoryCategory.LearnWithTamixa -> learnWithTamixaCount
                    else -> null
                }
                fun lockedFor(category: StoryCategory): Boolean = when (category) {
                    StoryCategory.Moral, StoryCategory.Rhymes -> false
                    StoryCategory.Pov, StoryCategory.LearnWithTamixa -> countFor(category) == 0
                    else -> true
                }
                fun badgeFor(category: StoryCategory): String? = when {
                    category == StoryCategory.Rhymes -> null
                    lockedFor(category) -> Strings.libraryCategoryComingSoon()
                    else -> countFor(category)?.let { Strings.libraryCategoryStoryCount(it) }
                }
                if (TamixaTheme.isAncient) {
                    val assets = TamixaTheme.assets
                    HeritageCategoryGrid(
                        cards = VisibleStoryCategories.map { category ->
                            HeritageCategoryCard(
                                title = category.style().title(),
                                badge = badgeFor(category),
                                locked = lockedFor(category),
                                scene = when (category) {
                                    StoryCategory.Moral -> assets.categoryTalesScene
                                    StoryCategory.Pov -> assets.categoryPovScene
                                    StoryCategory.Series -> assets.categorySeriesScene
                                    StoryCategory.LearnWithTamixa -> assets.categoryLearnScene
                                    StoryCategory.Rhymes -> assets.categoryRhymesScene
                                },
                                placeholderIcon = category.style().art,
                                onClick = { onOpenCategory(category) },
                            )
                        },
                    )
                    return@Column
                }
                VisibleStoryCategories.chunked(2).forEach { rowCategories ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        rowCategories.forEach { category ->
                            CategoryTile(
                                category = category,
                                badge = badgeFor(category),
                                onClick = { onOpenCategory(category) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        // Odd count: keep the last tile the same size as the others.
                        if (rowCategories.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** Full-width featured tile above the grid: முடிவெடு (you decide) or மாற்றி யோசி (one event, many versions). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayTheStoryTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badge: String?,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(2.dp, Color.White),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = listOfNotNull(title, subtitle, badge).joinToString(". ") }
            .shadow(8.dp, shape, ambientColor = TamixaTheme.colors.cardShadow, spotColor = TamixaTheme.colors.cardShadow),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        if (TamixaTheme.isTwilight) listOf(Color(0xFF4C2F9E), TwilightPalette.navyLight)
                        else listOf(TamixaTheme.colors.brand, TamixaTheme.colors.secondaryButtonText),
                    ),
                )
                .padding(horizontal = 18.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(64.dp).background(Color.White.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
            }
            Spacer(Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (badge != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}
@Composable
private fun CategoryTile(
    category: StoryCategory,
    badge: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = category.style()
    val title = style.title()
    val shape = RoundedCornerShape(28.dp)
    val twilight = TamixaTheme.isTwilight
    Column(
        modifier = modifier
            .aspectRatio(0.82f)
            .shadow(8.dp, shape, ambientColor = TamixaTheme.colors.cardShadow, spotColor = TamixaTheme.colors.cardShadow)
            .clip(shape)
            .then(
                // Twilight: dark glass tinted with the category colour (the pastel tile would hide its white title).
                if (twilight) Modifier
                    .background(Brush.verticalGradient(listOf(style.tint.last().copy(alpha = 0.28f).compositeOver(TwilightPalette.glassStrong), TwilightPalette.glass)))
                    .border(1.dp, style.tint.last().copy(alpha = 0.6f), shape)
                else Modifier
                    .background(Brush.verticalGradient(style.tint))
                    .border(2.dp, Color.White, shape),
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = listOfNotNull(title, badge).joinToString(". ") }
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (twilight) 0.12f else 0.7f)),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(style.art), contentDescription = null, modifier = Modifier.size(60.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, lineHeight = 21.sp),
            color = TamixaTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (badge != null) {
            Spacer(Modifier.height(8.dp))
            ThemedChip(badge)
        }
    }
}
