package com.tamixa.ui.screen

import com.tamixa.ui.components.HeritageHeaderStyle
import com.tamixa.ui.theme.TamixaTheme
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
enum class LibraryCategory { Stories, Play, Series }

/** The story categories shown in the Categories tab grid (2 columns), in display order. Games live in Fun & Learn. */
enum class StoryCategory { Moral, Pov, Series, LearnWithTamixa, Rhymes }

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
 * Categories tab landing (Pastel Sky): a 2-column grid of pastel category tiles (Tales, POV, Series, Learn with Tamixa,
 * Rhymes). Tales opens the regular (non-interactive) story list; Rhymes opens the rhymes library; the other tiles show
 * "Coming soon" until their screens are wired in [onOpenCategory].
 */
@Composable
fun LibraryCategoriesScreen(
    /** Regular (non-interactive) stories after the age filter; null hides the count (e.g. still loading). */
    moralStoriesCount: Int?,
    onOpenCategory: (StoryCategory) -> Unit,
    /** Learn & digital-safety stories; > 0 unlocks "Learn with Tamixa", null while unknown. */
    learnStoriesCount: Int? = null,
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
                val learnOpen = (learnStoriesCount ?: 0) > 0
                fun badgeFor(category: StoryCategory): String? = when (category) {
                    StoryCategory.Moral -> moralStoriesCount?.let { Strings.libraryCategoryStoryCount(it) }
                    StoryCategory.Rhymes -> null
                    StoryCategory.LearnWithTamixa ->
                        if (learnOpen) Strings.libraryCategoryStoryCount(learnStoriesCount!!) else Strings.libraryCategoryComingSoon()
                    else -> Strings.libraryCategoryComingSoon()
                }
                fun lockedFor(category: StoryCategory): Boolean = when (category) {
                    StoryCategory.Moral, StoryCategory.Rhymes -> false
                    StoryCategory.LearnWithTamixa -> !learnOpen
                    else -> true
                }
                if (TamixaTheme.isAncient) {
                    val assets = TamixaTheme.assets
                    HeritageCategoryGrid(
                        cards = StoryCategory.entries.map { category ->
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
                StoryCategory.entries.chunked(2).forEach { rowCategories ->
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
    Column(
        modifier = modifier
            .aspectRatio(0.82f)
            .shadow(8.dp, shape, ambientColor = TamixaPastel.cardShadow, spotColor = TamixaPastel.cardShadow)
            .clip(shape)
            .background(Brush.verticalGradient(style.tint))
            .border(2.dp, Color.White, shape)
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
                .background(Color.White.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(style.art), contentDescription = null, modifier = Modifier.size(60.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, lineHeight = 21.sp),
            color = TamixaPastel.ink,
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
