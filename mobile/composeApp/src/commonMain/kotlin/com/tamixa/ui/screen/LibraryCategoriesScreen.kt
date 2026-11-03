package com.tamixa.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.SportsEsports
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

/** The three story categories of the Stories tab. */
enum class LibraryCategory { Stories, Play, Series }

/**
 * Stories tab landing: three big category cards — கதைகள் (listen), கதையோடு விளையாடு (interactive) and
 * தொடர் கதைகள் (series, coming soon). Tapping a card opens that category's own screen, so Back returns here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryCategoriesScreen(
    /** Stories in each category (after the age filter); null hides the count (e.g. still loading). */
    storiesCount: Int?,
    playCount: Int?,
    onOpenCategory: (LibraryCategory) -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToShortContent: () -> Unit,
    onNavigateToProfile: () -> Unit,
) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TamixaScreenTopBar(
                title = Strings.libraryCategoryStories(),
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
                LibraryCategoryCard(
                    title = Strings.libraryCategoryStories(),
                    subtitle = Strings.libraryCategoryStoriesSubtitle(),
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    gradient = listOf(TamixaColors.purple, TamixaColors.blue),
                    badge = storiesCount?.let { Strings.libraryCategoryStoryCount(it) },
                    onClick = { onOpenCategory(LibraryCategory.Stories) },
                )
                LibraryCategoryCard(
                    title = Strings.libraryCategoryPlay(),
                    subtitle = Strings.libraryCategoryPlaySubtitle(),
                    icon = Icons.Filled.SportsEsports,
                    gradient = listOf(TamixaColors.warmOrange, TamixaColors.terracotta),
                    badge = playCount?.let { Strings.libraryCategoryStoryCount(it) },
                    onClick = { onOpenCategory(LibraryCategory.Play) },
                )
                LibraryCategoryCard(
                    title = Strings.libraryCategorySeries(),
                    subtitle = Strings.libraryCategorySeriesSubtitle(),
                    icon = Icons.Filled.AutoStories,
                    gradient = listOf(TamixaColors.deepTeal, TamixaColors.mintGreen),
                    badge = Strings.libraryCategoryComingSoon(),
                    onClick = { onOpenCategory(LibraryCategory.Series) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryCategoryCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradient: List<Color>,
    badge: String?,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = listOfNotNull(title, subtitle, badge).joinToString(". ") }
            .shadow(elevation = 10.dp, shape = shape, ambientColor = Color.Black.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier
                .background(Brush.linearGradient(gradient.map { it.copy(alpha = 0.92f) }))
                .fillMaxWidth()
                .heightIn(min = 128.dp)
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(Color.White.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                if (badge != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(28.dp),
            )
        }
    }
}
