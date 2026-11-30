package com.tamixa.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.domain.AgeBand
import com.tamixa.domain.Story
import com.tamixa.ui.components.TamixaBottomBar
import com.tamixa.ui.components.TamixaTab
import com.tamixa.ui.isFunStory
import com.tamixa.ui.isInteractivePracticeLibraryStory
import com.tamixa.ui.isLearnWithTamixaStory
import com.tamixa.ui.isDecisionStory
import com.tamixa.ui.isPlayTheStoryStory
import com.tamixa.ui.isRashomonStory
import com.tamixa.ui.isThiraiyattamStory
import com.tamixa.ui.isKathaiKeluStory
import com.tamixa.ui.isLearnOrDigitalSafetyStory
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.components.ThemedSecondaryButton
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.theme.TamixaDesignTokens
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.verticalBrush

/**
 * One Stories-tab category screen: [Browse] / [FunCorner] / [LearnSafety] are the filters of கதைகள் (stories without
 * questions), [Interactive] is கதையோடு விளையாடு and [Series] is தொடர் கதைகள் (no stories assigned yet).
 */
enum class LibraryHubTab {
    Browse,
    FunCorner,
    LearnSafety,
    /** பார்வைக் கதைகள்: interactive point-of-view stories. */
    Interactive,
    /** Tamixa உடன் கற்போம்: short interactive stories where Tamixa teaches one small skill. */
    LearnWithTamixa,
    /** முடிவெடு: become a character and decide by tapping the picture. */
    PlayTheStory,
    /** மாற்றி யோசி: one event told by several characters (Rashomon), no choices. */
    Rashomon,
    /** திரையாட்டம்: its own கதைக்களம் category. */
    Thiraiyattam,
    /** கதை கேளு: Tamixa's storyteller stories. */
    KathaiKelu,
    Series,
}

fun LibraryHubTab.toAnalyticsHubKey(): String = when (this) {
    LibraryHubTab.Browse -> "browse"
    LibraryHubTab.FunCorner -> "fun"
    LibraryHubTab.LearnSafety -> "learn"
    LibraryHubTab.Interactive -> "simulator"
    LibraryHubTab.LearnWithTamixa -> "tamixa"
    LibraryHubTab.PlayTheStory -> "play_story"
    LibraryHubTab.Rashomon -> "rashomon"
    LibraryHubTab.Thiraiyattam -> "thiraiyattam"
    LibraryHubTab.KathaiKelu -> "kathai_kelu"
    LibraryHubTab.Series -> "series"
}

/** The category a hub tab belongs to (its screen title). */
fun LibraryHubTab.category(): LibraryCategory = when (this) {
    LibraryHubTab.Browse, LibraryHubTab.FunCorner, LibraryHubTab.LearnSafety -> LibraryCategory.Stories
    LibraryHubTab.Interactive -> LibraryCategory.Play
    LibraryHubTab.LearnWithTamixa -> LibraryCategory.LearnWithTamixa
    LibraryHubTab.PlayTheStory -> LibraryCategory.PlayTheStory
    LibraryHubTab.Rashomon -> LibraryCategory.Rashomon
    LibraryHubTab.Thiraiyattam -> LibraryCategory.Thiraiyattam
    LibraryHubTab.KathaiKelu -> LibraryCategory.KathaiKelu
    LibraryHubTab.Series -> LibraryCategory.Series
}

/** Story counts for the Categories tiles; series has none yet. */
data class LibraryCategoryCounts(
    val moral: Int,
    val pov: Int,
    val learnWithTamixa: Int,
    /** முடிவெடு (decision) stories only. */
    val playTheStory: Int = 0,
    /** மாற்றி யோசி (Rashomon) stories. */
    val rashomon: Int = 0,
)

fun libraryCategoryCounts(stories: List<Story>): LibraryCategoryCounts {
    val interactive = stories.filter { isInteractivePracticeLibraryStory(it) }
    val learnWithTamixa = interactive.count { isLearnWithTamixaStory(it) }
    val playTheStory = interactive.count { isDecisionStory(it) }
    val rashomon = interactive.count { isRashomonStory(it) }
    return LibraryCategoryCounts(
        moral = stories.size - interactive.size,
        pov = interactive.size - learnWithTamixa - playTheStory - rashomon,
        learnWithTamixa = learnWithTamixa,
        playTheStory = playTheStory,
        rashomon = rashomon,
    )
}

@Composable
private fun LibrarySearchBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TamixaTheme.colors
    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = {
            Text(
                text = Strings.searchStories(),
                style = MaterialTheme.typography.bodyMedium,
                color = c.inputLabel,
            )
        },
        leadingIcon = {
            Icon(
                Icons.Default.Search,
                contentDescription = Strings.search(),
                tint = c.brand,
                modifier = Modifier.size(20.dp),
            )
        },
        trailingIcon = {
            if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchQueryChange("") }) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = Strings.clear(),
                        tint = c.inputLabel,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(TamixaDesignTokens.inputRadius),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = c.inputText,
            unfocusedTextColor = c.inputText,
            focusedBorderColor = c.brand,
            unfocusedBorderColor = c.inputBorder,
            cursorColor = c.brand,
            focusedContainerColor = c.inputFill,
            unfocusedContainerColor = c.inputFill,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
    )
}

/** Filters inside கதைகள்: All / Fun / Be Smart. (The categories themselves are on [LibraryCategoriesScreen].) */
@Composable
private fun LibraryStoriesFilterPicker(
    selected: LibraryHubTab,
    onSelect: (LibraryHubTab) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            LibraryHubTab.Browse to Strings.libraryBrowseTab(),
            LibraryHubTab.FunCorner to Strings.libraryFunCornerTab(),
            LibraryHubTab.LearnSafety to Strings.libraryLearnSafetyTab(),
        ).forEach { (tab, label) ->
            LibraryHubSegment(
                label = label,
                selected = selected == tab,
                onClick = { onSelect(tab) },
                modifier = Modifier.weight(1f),
                compact = true,
            )
        }
    }
}

/** Child's age filter: All ages | 5–6 | 7–8 | 9–10. Shared by Library and Home. */
@Composable
internal fun AgeBandPicker(
    selected: AgeBand?,
    onSelect: (AgeBand?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = Strings.childAgeFilterLabel(),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TamixaTheme.colors.textOnBackgroundSoft,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            (listOf<AgeBand?>(null) + AgeBand.entries).forEach { band ->
                LibraryHubSegment(
                    // Header already says "Child's age", so short labels keep every chip on one line.
                    label = if (band == null) Strings.libraryBrowseTab() else "${band.minAge}–${band.maxAge}",
                    selected = selected == band,
                    onClick = { onSelect(band) },
                    modifier = Modifier.weight(1f),
                    compact = true,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryHubSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Smaller filter chip (used under "Stories"). */
    compact: Boolean = false,
) {
    val c = TamixaTheme.colors
    val ancient = TamixaTheme.isAncient
    val shape = RoundedCornerShape(if (compact) 14.dp else 18.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            if (ancient) 1.5.dp else 1.dp,
            if (selected) c.chipSelectedBorder else c.chipBorder,
        ),
        modifier = modifier.shadow(
            elevation = if (selected) 6.dp else 2.dp,
            shape = shape,
            ambientColor = c.cardShadow,
            spotColor = c.cardShadow,
        ),
    ) {
        val brush = when {
            selected && ancient -> c.primaryButton.verticalBrush()
            selected -> Brush.horizontalGradient(if (c.tabSelected.size > 1) c.tabSelected else listOf(c.chipSelectedFill, c.chipSelectedFill))
            else -> Brush.horizontalGradient(listOf(c.chipFill, c.chipFill))
        }
        Box(
            modifier = Modifier
                .background(brush)
                .fillMaxWidth()
                .padding(vertical = if (compact) 8.dp else 12.dp, horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                modifier = Modifier.fillMaxWidth(),
                style = (if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge)
                    .copy(fontWeight = FontWeight.Bold),
                color = if (selected) c.chipSelectedText else c.chipText,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}

/**
 * One category of the Stories tab (opened from [LibraryCategoriesScreen]): **கதைகள்** (no questions; All / Fun /
 * Be Smart filters), **கதையோடு விளையாடு** (the child answers questions while listening) or **தொடர் கதைகள்**
 * (series; empty until series stories are added).
 */
@Composable
fun LibraryScreen(
    /** Initial hub tab from deep link / dashboard shortcuts. */
    initialHubTab: LibraryHubTab = LibraryHubTab.Browse,
    cachedStories: List<Story>,
    loading: Boolean = false,
    loadError: String? = null,
    onRetry: () -> Unit = {},
    onGenerateStory: () -> Unit,
    onStoryClick: (Story) -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToShortContent: () -> Unit,
    onNavigateToProfile: () -> Unit,
    /** API origin for cover URLs in the poster grid. */
    apiBaseUrl: String? = null,
    /** Fires when the visible library lane changes (incl. initial deep link). No PII. */
    onHubTabChange: (LibraryHubTab) -> Unit = {},
    /** When true (e.g. Koin `tamixaBuildEnvironment` == dev), show a one-shot DSG E2E seed control. */
    showDevDigitalSurvivalPrepare: Boolean = false,
    devDigitalSurvivalPrepareBusy: Boolean = false,
    onPrepareDevDigitalSurvivalSeed: (() -> Unit)? = null,
    onNavigateToCrisisHelp: (() -> Unit)? = null,
    /** Child's age filter; the caller passes stories already narrowed to it. */
    ageBand: AgeBand? = null,
    onAgeBandChange: (AgeBand?) -> Unit = {},
    /** Back arrow: to the category picker. Defaults to Home (e.g. opened from a Home shortcut). */
    onBack: () -> Unit = onNavigateToHome,
) {
    var hubTab by rememberSaveable(initialHubTab) { mutableStateOf(initialHubTab) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val category = hubTab.category()

    LaunchedEffect(hubTab) {
        onHubTabChange(hubTab)
    }

    val (interactiveStories, plainStories) = cachedStories.partition { isInteractivePracticeLibraryStory(it) }
    val filteredByHub = when (hubTab) {
        LibraryHubTab.Browse -> plainStories
        LibraryHubTab.FunCorner -> plainStories.filter { isFunStory(it) }
        LibraryHubTab.LearnSafety -> plainStories.filter { isLearnOrDigitalSafetyStory(it) }
        LibraryHubTab.Interactive -> interactiveStories.filterNot { isLearnWithTamixaStory(it) || isPlayTheStoryStory(it) }
        LibraryHubTab.PlayTheStory -> interactiveStories.filter { isDecisionStory(it) }
        LibraryHubTab.Rashomon -> interactiveStories.filter { isRashomonStory(it) }
        LibraryHubTab.Thiraiyattam -> interactiveStories.filter { isThiraiyattamStory(it) }
        LibraryHubTab.KathaiKelu -> interactiveStories.filter { isKathaiKeluStory(it) }
        LibraryHubTab.LearnWithTamixa -> interactiveStories.filter { isLearnWithTamixaStory(it) }
        // No story is marked as part of a series yet; the category shows its coming-soon state.
        LibraryHubTab.Series -> emptyList()
    }
    
    val displayStories = if (searchQuery.isNotBlank()) {
        filteredByHub.filter { story ->
            val title = story.title?.lowercase() ?: ""
            val theme = story.theme.lowercase()
            val category = story.category?.lowercase() ?: ""
            val query = searchQuery.lowercase()
            title.contains(query) || theme.contains(query) || category.contains(query)
        }
    } else {
        filteredByHub
    }
    
    StorySelectionScreen(
        cachedStories = displayStories,
        onGenerateStory = onGenerateStory,
        onStoryClick = onStoryClick,
        onBack = onBack,
        title = when (category) {
            // Opened from the "Tales" tile of the Categories grid.
            LibraryCategory.Stories -> Strings.categoryTales()
            // Opened from the "POV Stories" tile: the interactive stories.
            LibraryCategory.Play -> Strings.categoryPovStories()
            LibraryCategory.LearnWithTamixa -> Strings.categoryLearnWithTamixa()
            LibraryCategory.PlayTheStory -> Strings.categoryPlayTheStory()
            LibraryCategory.Rashomon -> Strings.categoryRashomon()
            LibraryCategory.Thiraiyattam -> Strings.categoryThiraiyattam()
            LibraryCategory.KathaiKelu -> Strings.categoryKathaiKelu()
            LibraryCategory.Series -> Strings.libraryCategorySeries()
        },
        // தொடர் கதைகள் loads nothing yet: show its coming-soon state, never loading placeholders or a load error.
        loading = loading && category != LibraryCategory.Series,
        loadError = loadError.takeIf { category != LibraryCategory.Series },
        loadErrorHint = if (loadError != null && category != LibraryCategory.Series) Strings.libraryCatalogUnavailableHint() else null,
        onRetry = if (loadError != null && category != LibraryCategory.Series) ({ onRetry() }) else null,
        emptyStateSubtitle = when {
            searchQuery.isNotBlank() -> Strings.noSearchResults()
            hubTab == LibraryHubTab.Browse -> Strings.generateFirstStoryPrompt()
            hubTab == LibraryHubTab.FunCorner -> Strings.funCornerEmptyHint()
            hubTab == LibraryHubTab.LearnSafety -> Strings.learnSafetyEmptyHint()
            hubTab == LibraryHubTab.Interactive -> Strings.simulatorHubEmptyHint()
            hubTab == LibraryHubTab.LearnWithTamixa -> Strings.learnWithTamixaEmptyHint()
            hubTab == LibraryHubTab.PlayTheStory -> Strings.playTheStoryEmptyHint()
            hubTab == LibraryHubTab.Rashomon -> Strings.rashomonEmptyHint()
            hubTab == LibraryHubTab.Thiraiyattam -> Strings.thiraiyattamEmptyHint()
            hubTab == LibraryHubTab.KathaiKelu -> Strings.kathaiKeluEmptyHint()
            hubTab == LibraryHubTab.Series -> Strings.librarySeriesEmptyHint()
            else -> Strings.generateFirstStoryPrompt()
        },
        // The "Generate story" button goes with the generate-first prompt (All stories, no search).
        emptyStateShowsGenerate = searchQuery.isBlank() && hubTab == LibraryHubTab.Browse,
        listLayout = StorySelectionListLayout.LibraryPosterGrid,
        apiBaseUrl = apiBaseUrl,
        filterRow = {
            val c = TamixaTheme.colors
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (category == LibraryCategory.Series) {
                    // Nothing to search or filter yet: just say what this category will hold.
                    Text(
                        text = Strings.libraryCategorySeriesSubtitle(),
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        color = c.textOnBackground,
                    )
                    return@Column
                }
                LibrarySearchBar(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    onSearch = { /* Search is reactive, no action needed */ },
                )
                AgeBandPicker(
                    selected = ageBand,
                    onSelect = onAgeBandChange,
                )
                if (category == LibraryCategory.Stories) {
                    LibraryStoriesFilterPicker(
                        selected = hubTab,
                        onSelect = { hubTab = it },
                    )
                }
                if (hubTab == LibraryHubTab.Interactive) {
                    onNavigateToCrisisHelp?.let { go ->
                        val bannerShape = RoundedCornerShape(TamixaTheme.shapes.tileRadius)
                        Surface(
                            onClick = go,
                            shape = bannerShape,
                            color = Color.Transparent,
                            modifier = Modifier.fillMaxWidth().themedCard(bannerShape),
                        ) {
                            // Stacked so long Tamil titles and the button never squeeze each other on narrow phones.
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = Strings.crisisHelpLibraryBannerTitle(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.textPrimary,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = Strings.crisisHelpLibraryBannerSubtitle(),
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                    color = c.textSecondary,
                                )
                                Spacer(Modifier.height(10.dp))
                                ThemedSecondaryButton(
                                    text = Strings.crisisHelpOpenDirectory(),
                                    onClick = go,
                                    minHeight = 44.dp,
                                )
                            }
                        }
                    }
                }
                if (showDevDigitalSurvivalPrepare) {
                    val seedHandler = onPrepareDevDigitalSurvivalSeed
                    if (seedHandler != null) {
                        TextButton(
                            onClick = seedHandler,
                            enabled = !devDigitalSurvivalPrepareBusy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text =
                                    if (devDigitalSurvivalPrepareBusy) {
                                        "Preparing Digital Survival seed…"
                                    } else {
                                        "Dev: prepare Digital Survival E2E seed"
                                    },
                                style = MaterialTheme.typography.labelLarge,
                                color = c.link,
                            )
                        }
                    }
                }
                if (searchQuery.isBlank()) {
                    Text(
                        text = Strings.dashboardSpotlightSubtitle(),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = c.textOnBackgroundSoft,
                    )
                }
            }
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
    )
}
