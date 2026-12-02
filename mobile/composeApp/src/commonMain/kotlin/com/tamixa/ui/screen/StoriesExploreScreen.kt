package com.tamixa.ui.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.domain.Story
import com.tamixa.ui.components.StoryCoverImage
import com.tamixa.ui.components.TamixaBottomBar
import com.tamixa.ui.components.TamixaTab
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.isDecisionStory
import com.tamixa.ui.isKathaiKeluStory
import com.tamixa.ui.isLearnWithTamixaStory
import com.tamixa.ui.isRashomonStory
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TwilightPalette
import kotlin.math.roundToInt

/*
 * "Poster wall" of every published story (Pinterest-style gallery design B, picked 2026-11-30), opened from the Tamixa
 * face since 2026-12-01: two staggered columns in random order. Longer stories get taller cards (6 min → shortest, 16 min → tallest), the title and
 * a coloured kind tag sit on the cover, the length in the corner. Chips filter by kind; cards rise in as they appear.
 */

/** The kinds of story the chips filter by. */
private enum class StoryKind(val label: () -> String, val accent: Color) {
    KathaiKelu({ Strings.categoryKathaiKelu() }, Color(0xFFFFE08A)),
    Rashomon({ Strings.categoryRashomon() }, Color(0xFFFF8FB1)),
    Decision({ Strings.categoryPlayTheStory() }, Color(0xFF5FE3C8)),
    Learn({ TwilightStrings.exploreLearnTag() }, Color(0xFF9FC8FF)),
    Other({ TwilightStrings.exploreOtherTag() }, Color(0xFFFFB35C)),
}

private fun kindOf(story: Story): StoryKind = when {
    isRashomonStory(story) -> StoryKind.Rashomon
    isKathaiKeluStory(story) -> StoryKind.KathaiKelu
    isLearnWithTamixaStory(story) -> StoryKind.Learn
    isDecisionStory(story) -> StoryKind.Decision
    else -> StoryKind.Other
}

/** Chip filters: null kind = all; [newest] = the latest few. */
private data class ExploreFilter(val label: () -> String, val kind: StoryKind? = null, val newest: Boolean = false)

private val FILTERS = listOf(
    ExploreFilter({ TwilightStrings.exploreAll() }),
    ExploreFilter({ Strings.categoryKathaiKelu() }, StoryKind.KathaiKelu),
    ExploreFilter({ Strings.categoryRashomon() }, StoryKind.Rashomon),
    ExploreFilter({ Strings.categoryPlayTheStory() }, StoryKind.Decision),
    ExploreFilter({ TwilightStrings.promoNewTag() }, newest = true),
)

private const val NEWEST_COUNT = 6
private val MIN_CARD = 150.dp
private val MAX_CARD = 260.dp

/** Card height from the story length: 6 minutes or less → [MIN_CARD], 16 minutes or more → [MAX_CARD]. */
internal fun posterHeightFor(minutes: Double): Dp {
    val f = ((minutes.coerceIn(6.0, 16.0) - 6.0) / 10.0).toFloat()
    return MIN_CARD + (MAX_CARD - MIN_CARD) * f
}

@Composable
fun StoriesExploreScreen(
    stories: List<Story>,
    loading: Boolean,
    apiBaseUrl: String?,
    onOpen: (Story) -> Unit,
    onSearch: () -> Unit,
    onNavigateToStories: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToProfile: () -> Unit,
) {
    var filterIndex by rememberSaveable { mutableStateOf(0) }
    val newestFirst = remember(stories) { stories.sortedByDescending { it.id } }
    // Random order each time the wall opens (user, 2026-12-01); the புதுசு chip still shows the newest.
    val shuffled = remember(stories) { stories.shuffled() }
    val filter = FILTERS[filterIndex]
    val shown = remember(newestFirst, filterIndex) {
        when {
            filter.newest -> newestFirst.take(NEWEST_COUNT)
            filter.kind != null -> shuffled.filter { kindOf(it) == filter.kind }
            else -> shuffled
        }
    }

    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(TwilightPalette.navy, TwilightPalette.night))),
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Column(Modifier.statusBarsPadding().padding(top = 12.dp, bottom = 6.dp)) {
                    Text(
                        Strings.stories(),
                        style = TextStyle(color = TwilightPalette.goldBright, fontSize = 22.sp, fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 16.dp).semantics { heading() },
                    )
                    // Search pill: opens the app's search screen.
                    Row(
                        Modifier.padding(horizontal = 14.dp).padding(top = 10.dp).fillMaxWidth().height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, TwilightPalette.goldLine.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .semantics { role = Role.Button }
                            .clickable(onClick = onSearch)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = TwilightPalette.mist, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(TwilightStrings.exploreSearchHint(), style = TextStyle(color = TwilightPalette.mist, fontSize = 13.sp))
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 10.dp),
                    ) {
                        items(FILTERS.size) { i -> ExploreChip(FILTERS[i].label(), i == filterIndex) { filterIndex = i } }
                    }
                }
            },
            bottomBar = {
                TamixaBottomBar(
                    selectedTab = TamixaTab.Explore,
                    onHome = onNavigateToHome,
                    onLibrary = onNavigateToStories,
                    onFunAndLearn = {},
                    onProfile = onNavigateToProfile,
                )
            },
        ) { padding ->
            when {
                loading && stories.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TwilightPalette.goldBright)
                }
                shown.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text(TwilightStrings.exploreEmpty(), style = TextStyle(color = TwilightPalette.mist, fontSize = 14.sp))
                }
                else -> LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = padding.calculateTopPadding() + 4.dp, bottom = padding.calculateBottomPadding() + 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalItemSpacing = 10.dp,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(shown, key = { "${filterIndex}_${it.id}" }) { story ->
                        PosterCard(story, apiBaseUrl, shown.indexOf(story)) { onOpen(story) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Text(
        label,
        style = TextStyle(
            color = if (selected) TwilightPalette.goldInk else TwilightPalette.ivory,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        ),
        modifier = Modifier.clip(shape)
            .then(
                if (selected) Modifier.background(Brush.horizontalGradient(listOf(Color(0xFFFFE08A), TwilightPalette.goldBright)))
                else Modifier.border(1.dp, TwilightPalette.goldLine.copy(alpha = 0.4f), shape),
            )
            .semantics { this.selected = selected; role = Role.Tab }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

@Composable
private fun PosterCard(story: Story, apiBaseUrl: String?, index: Int, onClick: () -> Unit) {
    val kind = kindOf(story)
    // கதை கேளு posters show their genre (மந்திரம், சாகசம், …) instead of "கதை கேளு" when Admin has set one.
    val genre = com.tamixa.ui.kathaiKeluGenreOf(story)
    val tagLabel = genre?.label?.invoke() ?: kind.label()
    val tagColour = genre?.accent ?: kind.accent
    val title = story.title?.takeIf { it.isNotBlank() } ?: story.theme
    val minutes = story.readingTimeMinutes.roundToInt().coerceAtLeast(1)
    val shape = RoundedCornerShape(16.dp)
    // Rise in once when the card first appears (a short stagger for the first screenful).
    val reduceMotion = platformIsReduceMotionEnabled()
    val rise = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (rise.value < 1f) {
            kotlinx.coroutines.delay((index.coerceAtMost(8) * 45).toLong())
            rise.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
    }
    Box(
        Modifier.fillMaxWidth().height(posterHeightFor(story.readingTimeMinutes))
            .graphicsLayer {
                alpha = rise.value
                translationY = (1f - rise.value) * 18.dp.toPx()
                val s = 0.97f + 0.03f * rise.value
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .border(1.dp, TwilightPalette.goldLine.copy(alpha = 0.22f), shape)
            .background(TwilightPalette.navyMid)
            .semantics { contentDescription = title; role = Role.Button }
            .clickable(onClick = onClick),
    ) {
        StoryCoverImage(story, Modifier.fillMaxSize(), apiBaseUrl = apiBaseUrl, clipPriority = null)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xD9000000))))
        Text(
            TwilightStrings.exploreMinutes(minutes),
            style = TextStyle(color = Color.White, fontSize = 10.sp),
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                .clip(RoundedCornerShape(50)).background(Color(0x8C000000))
                .padding(horizontal = 7.dp, vertical = 2.dp),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 10.dp, vertical = 9.dp)) {
            Text(
                tagLabel,
                style = TextStyle(color = tagColour, fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                modifier = Modifier.clip(RoundedCornerShape(50))
                    .background(tagColour.copy(alpha = 0.14f))
                    .border(1.dp, tagColour.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                title,
                style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 17.sp),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
