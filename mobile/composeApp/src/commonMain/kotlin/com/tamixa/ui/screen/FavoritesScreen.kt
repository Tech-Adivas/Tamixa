package com.tamixa.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tamixa.domain.Story
import com.tamixa.domain.StoryStatus
import com.tamixa.repository.RecentPlaybackHydrated
import com.tamixa.ui.components.StoryCoverImage
import com.tamixa.ui.components.TamixaBottomBar
import com.tamixa.ui.components.TamixaChildrenListeningIllustration
import com.tamixa.ui.components.TamixaTab
import com.tamixa.ui.components.ThemedPageHeader
import com.tamixa.ui.components.ThemedScreenBackground
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TwilightPalette
import com.tamixa.ui.viewmodel.StoryViewModel
import com.tamixa.util.TamixaConstants

/** Colours for the Saved tab: the Twilight gold palette, or the classic theme's own colours. */
private object SavedColors {
    val accent: Color @Composable get() = if (TamixaTheme.isTwilight) TwilightPalette.goldBright else TamixaTheme.colors.brand
    val text: Color @Composable get() = if (TamixaTheme.isTwilight) TwilightPalette.ivory else TamixaTheme.colors.textOnBackground
    val soft: Color @Composable get() = if (TamixaTheme.isTwilight) TwilightPalette.mist else TamixaTheme.colors.textOnBackgroundSoft
    val track: Color @Composable get() = if (TamixaTheme.isTwilight) TwilightPalette.navyMid else TamixaTheme.colors.textOnBackgroundSoft.copy(alpha = 0.25f)
}

private val ContinueCoverWidth = 132.dp
private val ContinueCoverHeight = 176.dp

/**
 * Saved tab (2026-11-29, bottom bar Home · Saved · Tamixa · Stories · Profile): stories the child stopped halfway
 * (resume where they left off) and stories they hearted. Both lists come from existing APIs (playback/recent and
 * favourites); nothing is stored on the device.
 */
@Composable
fun FavoritesScreen(
    storyViewModel: StoryViewModel,
    onBack: () -> Unit,
    onStoryClick: (Story) -> Unit,
    languageCode: String = TamixaConstants.DEFAULT_LANGUAGE,
    apiBaseUrl: String? = null,
    onFavoriteRemoved: (storyId: Long, storySource: String) -> Unit = { _, _ -> },
    onNavigateToLibrary: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
) {
    val favorites by storyViewModel.favorites.collectAsState()
    val favoritesLoading by storyViewModel.favoritesLoading.collectAsState()
    val favoritesError by storyViewModel.favoritesError.collectAsState()
    val recent by storyViewModel.recentPlaybackWithStories.collectAsState()
    val recentLoading by storyViewModel.recentPlaybackLoading.collectAsState()
    LaunchedEffect(languageCode) {
        storyViewModel.loadFavorites(languageCode)
        storyViewModel.loadRecentPlayback(TamixaConstants.RECENT_PLAYBACK_LIMIT, languageCode)
    }
    // Finished stories don't belong under "continue".
    val toContinue = recent.filter { progressOf(it) < 0.97f }

    Box(Modifier.fillMaxSize()) {
        ThemedScreenBackground()
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                ThemedPageHeader(title = TwilightStrings.saved(), subtitle = TwilightStrings.savedSubtitle())
            },
            bottomBar = {
                TamixaBottomBar(
                    selectedTab = TamixaTab.Saved,
                    onHome = onBack,
                    onLibrary = onNavigateToLibrary,
                    onFunAndLearn = {},
                    onProfile = onNavigateToProfile,
                )
            },
        ) { padding ->
            val loading = (favoritesLoading || recentLoading) && favorites.isEmpty() && toContinue.isEmpty()
            when {
                loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SavedColors.accent)
                }
                favoritesError != null && favorites.isEmpty() && toContinue.isEmpty() -> Column(
                    Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(favoritesError!!, style = MaterialTheme.typography.bodyMedium, color = SavedColors.text, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    TextButton(onClick = { storyViewModel.loadFavorites(languageCode) }) {
                        Text(Strings.retry(), color = SavedColors.accent)
                    }
                }
                favorites.isEmpty() && toContinue.isEmpty() -> SavedEmptyState(Modifier.padding(padding))
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (toContinue.isNotEmpty()) {
                        item(key = "continue_title") { SectionTitle(TwilightStrings.savedContinueTitle()) }
                        item(key = "continue_row") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(toContinue, key = { "c_${it.dto.storySource}_${it.story.id}" }) { row ->
                                    ContinueCard(row, apiBaseUrl, onClick = { onStoryClick(row.story) })
                                }
                            }
                        }
                    }
                    item(key = "fav_title") { SectionTitle(TwilightStrings.savedFavouritesTitle()) }
                    if (favorites.isEmpty()) {
                        item(key = "fav_none") {
                            Text(
                                TwilightStrings.savedNoFavourites(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SavedColors.soft,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                    // Two covers per row.
                    items(favorites.chunked(2), key = { pair -> "f_" + pair.joinToString("_") { it.id.toString() } }) { pair ->
                        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { story ->
                                FavouriteCard(
                                    story = story,
                                    apiBaseUrl = apiBaseUrl,
                                    onClick = { if (story.status == StoryStatus.READY) onStoryClick(story) },
                                    onRemove = {
                                        onFavoriteRemoved(story.id, if (story.parentId == 0L) "library" else "generated")
                                        storyViewModel.removeFavorite(story.id)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/** Listened share of the story: the server's figure when it has one, else estimated from the reading time. */
private fun progressOf(row: RecentPlaybackHydrated): Float =
    row.progressFraction?.takeIf { it in 0f..1f }
        ?: if (row.story.readingTimeMinutes > 0) {
            (row.dto.positionSeconds / 60.0 / row.story.readingTimeMinutes).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

private fun titleOf(story: Story): String = story.title?.takeIf { it.isNotBlank() } ?: story.theme

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        fontFamily = TamixaTheme.fonts.display,
        color = SavedColors.accent,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp),
    )
}

/** A half-heard story: cover with a corner play badge and a gold progress bar; tapping resumes it. */
@Composable
private fun ContinueCard(row: RecentPlaybackHydrated, apiBaseUrl: String?, onClick: () -> Unit) {
    val progress = progressOf(row)
    val title = titleOf(row.story)
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .width(ContinueCoverWidth)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "$title, ${TwilightStrings.savedPercentDone((progress * 100).toInt())}" },
    ) {
        Box(
            Modifier
                .width(ContinueCoverWidth)
                .height(ContinueCoverHeight)
                .clip(shape)
                .border(1.dp, SavedColors.accent.copy(alpha = 0.6f), shape),
        ) {
            StoryCoverImage(row.story, Modifier.fillMaxSize(), apiBaseUrl = apiBaseUrl, clipPriority = null)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.7f))),
            )
            com.tamixa.ui.screen.home.CornerPlayBadge(Modifier.align(Alignment.TopEnd).padding(8.dp))
            // Progress bar along the bottom edge.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(SavedColors.track),
            ) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceAtLeast(0.04f)).background(SavedColors.accent))
            }
        }
        Text(
            title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = SavedColors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        Text(
            TwilightStrings.savedPercentDone((progress * 100).toInt()),
            style = MaterialTheme.typography.labelSmall,
            color = SavedColors.soft,
        )
    }
}

/** A hearted story: portrait cover, title below, and a heart button that removes it. */
@Composable
private fun FavouriteCard(story: Story, apiBaseUrl: String?, onClick: () -> Unit, onRemove: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(14.dp)
    val title = titleOf(story)
    Column(modifier.clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = title }) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(shape)
                .border(1.dp, SavedColors.accent.copy(alpha = 0.6f), shape),
        ) {
            StoryCoverImage(story, Modifier.fillMaxSize(), apiBaseUrl = apiBaseUrl, clipPriority = null)
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f)),
            ) {
                Icon(Icons.Filled.Favorite, contentDescription = Strings.removeFromFavorites(), tint = SavedColors.accent)
            }
        }
        Text(
            title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = SavedColors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun SavedEmptyState(modifier: Modifier) {
    Column(
        modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        TamixaChildrenListeningIllustration(size = 160.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            TwilightStrings.savedEmptyTitle(),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            fontFamily = TamixaTheme.fonts.display,
            color = SavedColors.text,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            TwilightStrings.savedEmptyHint(),
            style = MaterialTheme.typography.bodyLarge,
            color = SavedColors.soft,
            textAlign = TextAlign.Center,
        )
    }
}
