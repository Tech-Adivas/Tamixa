package com.tamixa.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.ui.components.AppScreenBackground
import com.tamixa.ui.components.TamixaBottomBar
import com.tamixa.ui.components.TamixaScreenTopBar
import com.tamixa.ui.components.TamixaTab
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaColors
import com.tamixa.ui.theme.TamixaDesignTokens

/** Category screens inside the library (used by [LibraryScreen]). */
enum class LibraryCategory { Stories, Play, LearnWithTamixa, Series }

/** The six story categories shown in the Categories tab grid (3 rows × 2 columns), in display order. */
enum class StoryCategory { Moral, Pov, Series, LearnWithTamixa, Rhymes, Puzzle }

private data class CategoryTileStyle(
    val title: () -> String,
    val icon: ImageVector,
    val gradient: List<Color>,
)

private fun StoryCategory.style(): CategoryTileStyle = when (this) {
    StoryCategory.Moral -> CategoryTileStyle(
        Strings::categoryMoralStories, Icons.Filled.VolunteerActivism, listOf(TamixaColors.terracotta, TamixaColors.warmOrange),
    )
    StoryCategory.Pov -> CategoryTileStyle(
        Strings::categoryPovStories, Icons.Filled.Visibility, listOf(TamixaColors.purple, TamixaColors.blue),
    )
    StoryCategory.Series -> CategoryTileStyle(
        Strings::categorySeriesStories, Icons.Filled.AutoStories, listOf(TamixaColors.deepTeal, TamixaColors.mintGreen),
    )
    StoryCategory.LearnWithTamixa -> CategoryTileStyle(
        Strings::categoryLearnWithTamixa, Icons.Filled.School, listOf(TamixaColors.blue, TamixaColors.deepTeal),
    )
    StoryCategory.Rhymes -> CategoryTileStyle(
        Strings::categoryRhymes, Icons.Filled.MusicNote, listOf(TamixaColors.purple, TamixaColors.terracotta),
    )
    StoryCategory.Puzzle -> CategoryTileStyle(
        Strings::categoryPuzzle, Icons.Filled.Extension, listOf(TamixaColors.warmOrange, TamixaColors.mintGreen),
    )
}

/**
 * Categories tab landing: a 3 × 2 grid of category tiles (Moral, POV, Series, Learn with Tamixa, Rhymes, Puzzle).
 * Moral Stories opens the regular (non-interactive) story list, POV Stories the point-of-view interactive ones and
 * Learn with Tamixa the short teach-a-skill ones; the other tiles show "Coming soon" until their screens are wired
 * in [onOpenCategory].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryCategoriesScreen(
    /** Regular (non-interactive) stories after the age filter; null hides the count (e.g. still loading). */
    moralStoriesCount: Int?,
    /** Interactive (point-of-view) stories after the age filter; null hides the count. */
    povStoriesCount: Int?,
    /** Short "Learn with Tamixa" stories after the age filter; null hides the count. */
    learnWithTamixaCount: Int?,
    onOpenCategory: (StoryCategory) -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToShortContent: () -> Unit,
    onNavigateToProfile: () -> Unit,
) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TamixaScreenTopBar(
                title = Strings.categoriesTab(),
                onBack = onNavigateToHome,
                useTransparentBackground = true,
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
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            AppScreenBackground(showStars = true, showClouds = true, animateStars = false)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = TamixaDesignTokens.screenPadding,
                        end = TamixaDesignTokens.screenPadding,
                        top = TamixaDesignTokens.smallSpacing,
                        bottom = TamixaDesignTokens.screenPaddingBottomWithNav,
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = Strings.libraryCategoriesPrompt(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, lineHeight = 26.sp),
                    color = TamixaColors.cream,
                )
                StoryCategory.entries.chunked(2).forEach { rowCategories ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        rowCategories.forEach { category ->
                            CategoryTile(
                                category = category,
                                badge = when (category) {
                                    StoryCategory.Moral -> moralStoriesCount?.let { Strings.libraryCategoryStoryCount(it) }
                                    StoryCategory.Pov -> povStoriesCount?.let { Strings.libraryCategoryStoryCount(it) }
                                    StoryCategory.LearnWithTamixa ->
                                        learnWithTamixaCount?.let { Strings.libraryCategoryStoryCount(it) }
                                    else -> Strings.libraryCategoryComingSoon()
                                },
                                onClick = { onOpenCategory(category) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryTile(
    category: StoryCategory,
    badge: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = category.style()
    val title = style.title()
    val shape = RoundedCornerShape(24.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        modifier = modifier
            .aspectRatio(0.92f)
            .semantics { contentDescription = listOfNotNull(title, badge).joinToString(". ") }
            .shadow(elevation = 10.dp, shape = shape, ambientColor = Color.Black.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(style.gradient.map { it.copy(alpha = 0.92f) }))
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(Color.White.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(style.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, lineHeight = 22.sp),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (badge != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
    }
}
