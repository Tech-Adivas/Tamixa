package com.tamixa.ui.screen

import androidx.compose.ui.layout.onSizeChanged

import com.tamixa.ui.components.HoloColors
import com.tamixa.ui.components.HelixStoryVisual
import androidx.compose.ui.unit.Constraints
import com.tamixa.ui.components.ThemedPrimaryButton
import com.tamixa.ui.theme.HeritagePalette
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TwilightPalette
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.az_activities
import com.tamixa.composeapp.generated.resources.az_learn_tamixa
import com.tamixa.composeapp.generated.resources.az_pov
import com.tamixa.composeapp.generated.resources.az_rhymes
import com.tamixa.composeapp.generated.resources.az_series
import com.tamixa.composeapp.generated.resources.az_tales
import com.tamixa.composeapp.generated.resources.cat_brain_teasers
import com.tamixa.composeapp.generated.resources.cat_did_you_know
import com.tamixa.composeapp.generated.resources.cat_proverbs
import com.tamixa.composeapp.generated.resources.cat_riddles
import com.tamixa.composeapp.generated.resources.cat_thirukkural
import com.tamixa.composeapp.generated.resources.cat_tongue_twisters
import com.tamixa.composeapp.generated.resources.challenge_trophy
import com.tamixa.composeapp.generated.resources.discovery_octopus
import com.tamixa.composeapp.generated.resources.game_abacus
import com.tamixa.composeapp.generated.resources.game_tangram
import com.tamixa.composeapp.generated.resources.home_avatar_default
import com.tamixa.composeapp.generated.resources.home_gift_box
import com.tamixa.composeapp.generated.resources.home_mascot_pointing
import com.tamixa.composeapp.generated.resources.home_logo_tamixa
import com.tamixa.composeapp.generated.resources.icon_flame
import com.tamixa.composeapp.generated.resources.icon_star
import com.tamixa.domain.Story
import com.tamixa.platform.currentTimeMillis
import com.tamixa.ui.components.ThemedCircleButton
import com.tamixa.ui.components.ThemedSectionHeader
import com.tamixa.ui.components.ThemedScreenBackground
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.components.StoryCoverImage
import com.tamixa.ui.components.TamixaBottomBar
import com.tamixa.ui.components.TamixaTab
import com.tamixa.ui.strings.HomeStrings
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaPastel
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** Everything a Home tile or button can open; the nav host maps each one to a screen (or "Coming soon"). */
enum class HomeDestination {
    Riddles, TongueTwisters, DidYouKnow, BrainTeasers, Proverbs, Thirukkural,
    Tales, Rhymes, Series, Pov, LearnWithTamixa, Activities,
    /** முடிவெடு hub (the child becomes a character and decides by tapping the picture). */
    PlayTheStory,
    /** மாற்றி யோசி hub (Rashomon: one event told by several characters, no choices). */
    Rashomon,
    /** கதை கேளு hub (Tamixa's storyteller stories). */
    KathaiKelu,
    /** Home கதைக்களம் object: a page with two choices, மாற்றி யோசி (Rashomon) and கதையோடு விளையாடு. */
    StoryArena,
    /** All story kinds in one place (Tales, POV, Play the story, Series, Learn with Tamixa, Rhymes): the Stories hub. */
    StoryCategories,
    Tangram, Abacus,
    DailyDiscovery, DailyChallenge, Notifications, ListeningHistory, AllCategories, AllGames,
    /** Home storybook "General Knowledge" page: GK → World (spin the globe, quiz per continent). */
    GeneralKnowledge,
    /** Tamixa Open World (Godot game); a coming-soon screen until the game is in the app. */
    OpenWorld,
    /** Home "Family Circle": the My Family hub (voice, avatar, moral stories, Play the Story). */
    MyFamily,
    /** Home "கற்போம்" tile: school lessons by class (1–5). */
    SchoolClasses,
    /** Twilight header menu. */
    Settings,
}

data class RecentPlaybackItem(
    val story: Story,
    val positionSeconds: Int,
    val storySource: String,
    /** From server enriched playback (0..1); falls back to estimate from reading time when null. */
    val progressFraction: Float? = null
)

/** Today's Thirukkural for the Home banner (from Daily Discovery). */
data class HomeKural(
    val itemId: Long,
    val number: Int,
    val chapter: String,
    val line1: String,
    val line2: String,
    /** Short meaning (English translation in English mode); may be null. */
    val meaning: String?,
    val completed: Boolean,
)

data class RecommendedItem(
    val story: Story?,
    val title: String,
    val theme: String,
    val reason: String,
    val storyId: Long,
    val storySource: String
)

private val ScreenGutter = 16.dp
private val TileGap = 10.dp
private val DailyChallengeStars = 20

private data class HomeTile(
    val label: () -> String,
    /** Composable lookup so Explore art can follow the theme's assets. */
    val image: @Composable () -> DrawableResource,
    val tint: List<Color>,
    val destination: HomeDestination,
)

private val exploreCategoryTiles = listOf(
    HomeTile(HomeStrings::riddles, { Res.drawable.cat_riddles }, TamixaPastel.tintYellow, HomeDestination.Riddles),
    HomeTile(HomeStrings::tongueTwisters, { Res.drawable.cat_tongue_twisters }, TamixaPastel.tintLavender, HomeDestination.TongueTwisters),
    HomeTile(HomeStrings::didYouKnow, { Res.drawable.cat_did_you_know }, TamixaPastel.tintSky, HomeDestination.DidYouKnow),
    HomeTile(HomeStrings::brainTeasers, { Res.drawable.cat_brain_teasers }, TamixaPastel.tintPink, HomeDestination.BrainTeasers),
    HomeTile(HomeStrings::proverbs, { Res.drawable.cat_proverbs }, TamixaPastel.tintPeach, HomeDestination.Proverbs),
    HomeTile(HomeStrings::thirukkural, { Res.drawable.cat_thirukkural }, TamixaPastel.tintMint, HomeDestination.Thirukkural),
)

private val azTiles = listOf(
    HomeTile(Strings::categoryTales, { TamixaTheme.assets.exploreTales }, TamixaPastel.tintPink, HomeDestination.Tales),
    HomeTile(Strings::categoryRhymes, { TamixaTheme.assets.exploreRhymes }, TamixaPastel.tintLavender, HomeDestination.Rhymes),
    // தொடர் கதைகள் (Series) tile removed until series stories exist.
    HomeTile(HomeStrings::pov, { TamixaTheme.assets.explorePov }, TamixaPastel.tintMint, HomeDestination.Pov),
    HomeTile(Strings::categoryLearnWithTamixa, { TamixaTheme.assets.exploreLearn }, TamixaPastel.tintSky, HomeDestination.LearnWithTamixa),
    HomeTile(HomeStrings::activities, { TamixaTheme.assets.exploreActivities }, TamixaPastel.tintPeach, HomeDestination.Activities),
)

private data class HomeGame(
    val label: () -> String,
    val image: DrawableResource,
    val tint: List<Color>,
    val destination: HomeDestination,
)

private val homeGames = listOf(
    HomeGame(HomeStrings::tangram, Res.drawable.game_tangram, TamixaPastel.tintSky, HomeDestination.Tangram),
    HomeGame(HomeStrings::abacusSpeedMaths, Res.drawable.game_abacus, TamixaPastel.tintMint, HomeDestination.Abacus),
)

/**
 * Kid home in the Pastel Sky design: greeting + mascot, streak/stars card, Today's Discovery carousel,
 * Explore Categories and A–Z tile grids, continue story, educational games and the Daily Challenge.
 * Tiles report a [HomeDestination]; the nav host decides where it goes (or shows "Coming soon").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    greeting: String,
    childName: String?,
    onStoryClick: (Story) -> Unit,
    onNewStory: () -> Unit,
    onRefresh: () -> Unit,
    isRefreshing: Boolean,
    onHomeDestination: (HomeDestination) -> Unit = {},
    onNavigateToSearch: () -> Unit = {},
    onNavigateToLibrary: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToShortContent: () -> Unit = {},
    recentPlayback: List<RecentPlaybackItem> = emptyList(),
    apiBaseUrl: String? = null,
    listeningStreakDays: Int? = null,
    /** Shared reward balance (all games); null while unknown. */
    starsCount: Int? = null,
    /** Today's Thirukkural; the banner is hidden while null (loading or unavailable). */
    kural: HomeKural? = null,
    onOpenKural: (Long) -> Unit = {},
    /** "Do You Know?" page of the Today's Discovery carousel (after the Thirukkural); hidden while null. */
    doYouKnow: HomeDoYouKnowSlide? = null,
    /** 🧠 Remember? card under the carousel, only when a Do You Know? review is due. */
    doYouKnowReview: (@Composable () -> Unit)? = null,
    /** Twilight featured row: real library stories shown as poster cards (Learn with Tamixa first); empty = fixed cards. */
    featuredStories: List<Story> = emptyList(),
    /** Home "Tamixa உடன் கற்போம்" arc-fan row: Learn with Tamixa stories; hidden when empty. */
    learnStories: List<Story> = emptyList(),
    /** Home "நீதிக் கதைகள்" row: published plain (non-interactive) library stories. */
    moralStories: List<Story> = emptyList(),
    /** Home எதிர் புதிர் carousel (Emerald home): published Rashomon stories. */
    rashomonStories: List<Story> = emptyList(),
    /** Home சொல்லியடி carousel (Emerald home): published decision stories. */
    decisionStories: List<Story> = emptyList(),
    kathaiKeluStories: List<Story> = emptyList(),
) {
    val twilight = TamixaTheme.isTwilight
    val golden = TamixaTheme.isGolden
    Box(Modifier.fillMaxSize()) {
        ThemedScreenBackground(home = true)
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                TamixaBottomBar(
                    selectedTab = TamixaTab.Home,
                    onHome = { },
                    onLibrary = onNavigateToLibrary,
                    onFunAndLearn = onNavigateToShortContent,
                    onProfile = onNavigateToProfile,
                )
            },
        ) { padding ->
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                // Emerald Heritage draws its hero under the status bar, so only the bottom (nav) padding applies there.
                modifier = Modifier.fillMaxSize().then(
                    if (golden) Modifier.padding(bottom = padding.calculateBottomPadding()) else Modifier.padding(padding),
                ),
            ) {
                // Height of the scrolling area (above the bottom bar): the Emerald wall hero fills exactly one screen.
                val listHeightPx = androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
                val listDensity = androidx.compose.ui.platform.LocalDensity.current
                LazyColumn(
                    modifier = Modifier.fillMaxSize().then(if (golden) Modifier.onSizeChanged { listHeightPx.intValue = it.height } else Modifier),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    if (golden) {
                        // Emerald home = the "Zoom From Wall" hero only (gallery design 106, approved 2026-11-27): a slanted
                        // wall of story covers with the feature posters inside; each feature zooms out of the wall into a
                        // live card and flies back in. It replaces the earlier explorer hero + two floating objects.
                        item(key = "hg_wall") {
                            com.tamixa.ui.screen.home.ZoomWallHero(
                                heroHeight = with(listDensity) { listHeightPx.intValue.toDp() },
                                onSearch = onNavigateToSearch,
                                onOpen = onHomeDestination,
                            )
                        }
                        // Card Stack promo strip under the wall (2026-11-30): one 16:9 card per kind of story, sliding one by one.
                        val promoSlides = buildList {
                            rashomonStories.firstOrNull()?.let { s ->
                                add(com.tamixa.ui.screen.home.PromoSlide(com.tamixa.ui.strings.Strings.categoryRashomon(), TwilightStrings.promoRashomonTitle(), TwilightStrings.promoRashomonLine(), androidx.compose.ui.graphics.Color(0xFFFF8FB1), s, com.tamixa.ui.screen.home.PromoBanners.rashomon) { onHomeDestination(HomeDestination.Rashomon) })
                            }
                            kathaiKeluStories.firstOrNull()?.let { s ->
                                add(com.tamixa.ui.screen.home.PromoSlide(com.tamixa.ui.strings.Strings.categoryKathaiKelu(), TwilightStrings.promoKathaiKeluTitle(), TwilightStrings.promoKathaiKeluLine(), androidx.compose.ui.graphics.Color(0xFFFFE08A), s, com.tamixa.ui.screen.home.PromoBanners.kathaiKelu) { onHomeDestination(HomeDestination.KathaiKelu) })
                            }
                            decisionStories.firstOrNull()?.let { s ->
                                add(com.tamixa.ui.screen.home.PromoSlide(com.tamixa.ui.strings.Strings.categoryPlayTheStory(), TwilightStrings.promoDecisionTitle(), TwilightStrings.promoDecisionLine(), androidx.compose.ui.graphics.Color(0xFF5FE3C8), s, com.tamixa.ui.screen.home.PromoBanners.decision) { onHomeDestination(HomeDestination.PlayTheStory) })
                            }
                            (rashomonStories + kathaiKeluStories + decisionStories + learnStories).maxByOrNull { it.createdAt }?.let { s ->
                                add(com.tamixa.ui.screen.home.PromoSlide(TwilightStrings.promoNewTag(), s.title?.takeIf { it.isNotBlank() } ?: s.theme, TwilightStrings.promoNewLine(), androidx.compose.ui.graphics.Color(0xFFFFB35C), s, com.tamixa.ui.screen.home.PromoBanners.forNewStory(s.id)) { onStoryClick(s) })
                            }
                        }
                        if (promoSlides.isNotEmpty()) item(key = "hg_promo") {
                            com.tamixa.ui.screen.home.PromoCardStack(promoSlides, apiBaseUrl)
                        }
                        // Published stories as 3D cover carousels under the wall (2026-11-27): கதையோடு விளையாடு first, then எதிர் புதிர்.
                        if (learnStories.isNotEmpty()) item(key = "hg_play_row") {
                            com.tamixa.ui.screen.home.StoryCarouselRow(TwilightStrings.playTheStory(), learnStories, apiBaseUrl, onSeeAll = { onHomeDestination(HomeDestination.LearnWithTamixa) }, onOpen = onStoryClick, style = com.tamixa.ui.screen.home.CarouselStyle.PosterRow)
                        }
                        if (rashomonStories.isNotEmpty()) item(key = "hg_rashomon_row") {
                            com.tamixa.ui.screen.home.StoryCarouselRow(com.tamixa.ui.strings.Strings.categoryRashomon(), rashomonStories, apiBaseUrl, onSeeAll = { onHomeDestination(HomeDestination.Rashomon) }, onOpen = onStoryClick, style = com.tamixa.ui.screen.home.CarouselStyle.PosterRow)
                        }
                        if (decisionStories.isNotEmpty()) item(key = "hg_decision_row") {
                            com.tamixa.ui.screen.home.StoryCarouselRow(
                                com.tamixa.ui.strings.Strings.categoryPlayTheStory(), decisionStories, apiBaseUrl,
                                onSeeAll = { onHomeDestination(HomeDestination.PlayTheStory) }, onOpen = onStoryClick,
                                style = com.tamixa.ui.screen.home.CarouselStyle.PosterRow,
                            )
                        }
                        if (kathaiKeluStories.isNotEmpty()) item(key = "hg_kathai_kelu_row") {
                            com.tamixa.ui.screen.home.StoryCarouselRow(
                                com.tamixa.ui.strings.Strings.categoryKathaiKelu(), kathaiKeluStories, apiBaseUrl,
                                onSeeAll = { onHomeDestination(HomeDestination.KathaiKelu) }, onOpen = onStoryClick,
                                style = com.tamixa.ui.screen.home.CarouselStyle.PosterRow,
                            )
                        }
                        return@LazyColumn
                    }
                    if (twilight) {
                        // Marutham home (2026-11-25, matching the website home): the arch hero with the glass top bar
                        // and Enter World, the four feature cards, then the story rows with Marutham headings.
                        item(key = "tw_hero") {
                            MaruthamHomeHero(
                                onSearch = onNavigateToSearch,
                                onNotifications = { onHomeDestination(HomeDestination.Notifications) },
                                onAvatar = onNavigateToProfile,
                                onEnterWorld = { onHomeDestination(HomeDestination.OpenWorld) },
                            )
                        }
                        item(key = "tw_cards") { MaruthamFeatureCards(onHomeDestination) }
                        item(key = "tw_featured") {
                            MaruthamSectionHeader(TwilightStrings.featuredStories(), onSeeAll = { onHomeDestination(HomeDestination.PlayTheStory) })
                            TwilightFeaturedRow(onHomeDestination, featuredStories, apiBaseUrl, onStoryClick)
                        }
                        // Learn with Tamixa stories as a comet orbit of cards; hidden until there are some.
                        if (learnStories.isNotEmpty()) {
                            item(key = "tw_learn") {
                                MaruthamSectionHeader(TwilightStrings.playTheStory(), onSeeAll = { onHomeDestination(HomeDestination.LearnWithTamixa) })
                                com.tamixa.ui.components.CometOrbitStoryRow(
                                    stories = learnStories,
                                    apiBaseUrl = apiBaseUrl,
                                    playLabel = TwilightStrings.play(),
                                    onOpen = onStoryClick,
                                )
                            }
                        }
                        // நீதிக் கதைகள் row removed from Home at the user's request (2026-11-27).
                        return@LazyColumn
                    }
                    item(key = "header") {
                        if (TamixaTheme.isAncient) {
                            HeritageHomeHeader(
                                greeting = greeting,
                                childName = childName,
                                onSearch = onNavigateToSearch,
                                onNotifications = { onHomeDestination(HomeDestination.Notifications) },
                                onAvatar = onNavigateToProfile,
                            )
                        } else {
                            HomeHeader(
                                greeting = greeting,
                                childName = childName,
                                onSearch = onNavigateToSearch,
                                onNotifications = { onHomeDestination(HomeDestination.Notifications) },
                                onAvatar = onNavigateToProfile,
                            )
                        }
                    }
                    item(key = "stats") {
                        HomeStatsCard(streakDays = listeningStreakDays ?: 0, stars = starsCount)
                        if (TamixaTheme.isAncient) HeritageKeepLearningPlaque() else KeepLearningPill()
                    }
                    item(key = "discovery") {
                        DiscoveryCarousel(
                            kural = kural,
                            onOpenKural = onOpenKural,
                            doYouKnow = doYouKnow,
                            onExplore = { onHomeDestination(HomeDestination.DailyDiscovery) },
                            onCreateStory = onNewStory,
                        )
                    }
                    if (doYouKnowReview != null) {
                        item(key = "do_you_know_review") {
                            Box(Modifier.padding(top = 14.dp)) { doYouKnowReview() }
                        }
                    }
                    item(key = "a_to_z") {
                        SectionHeader(
                            title = HomeStrings.exploreSection(),
                            leading = { Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = TamixaTheme.colors.link, modifier = Modifier.size(28.dp)) },
                        )
                        TileGrid(azTiles.filterNot { com.tamixa.ui.FunAndLearnFeature.hides(it.destination) }, onHomeDestination, tileHeight = if (TamixaTheme.isAncient) 76.dp else 66.dp)
                    }
                    // Curiosity Corner is all Fun & Learn content (riddles, proverbs, ...): hidden while the section is off.
                    if (com.tamixa.ui.FunAndLearnFeature.ENABLED) item(key = "explore_categories") {
                        SectionHeader(
                            title = HomeStrings.curiosityCorner(),
                            leading = { Icon(Icons.Filled.Star, null, tint = TamixaTheme.colors.link, modifier = Modifier.size(28.dp)) },
                            actionLabel = HomeStrings.seeAll(),
                            onAction = { onHomeDestination(HomeDestination.AllCategories) },
                        )
                        TileGrid(exploreCategoryTiles, onHomeDestination, tileHeight = if (TamixaTheme.isAncient) 72.dp else 64.dp)
                    }
                    val latest = recentPlayback.firstOrNull()
                    if (latest != null) {
                        item(key = "continue") {
                            SectionHeader(
                                title = HomeStrings.continueYourStory(),
                                leading = { Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = TamixaTheme.colors.link, modifier = Modifier.size(28.dp)) },
                                actionLabel = HomeStrings.viewAll(),
                                onAction = { onHomeDestination(HomeDestination.ListeningHistory) },
                            )
                            ContinueStoryCard(latest, apiBaseUrl, onClick = { onStoryClick(latest.story) })
                        }
                    }
                    item(key = "games") {
                        SectionHeader(
                            title = HomeStrings.skillQuest(),
                            leading = { Icon(Icons.Filled.SportsEsports, null, tint = TamixaTheme.colors.link, modifier = Modifier.size(28.dp)) },
                            actionLabel = HomeStrings.seeAll(),
                            onAction = { onHomeDestination(HomeDestination.AllGames) },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenGutter),
                            horizontalArrangement = Arrangement.spacedBy(TileGap),
                        ) {
                            homeGames.forEach { game ->
                                GameCard(game, Modifier.weight(1f)) { onHomeDestination(game.destination) }
                            }
                        }
                    }
                    if (com.tamixa.ui.FunAndLearnFeature.ENABLED) item(key = "daily_challenge") {
                        DailyChallengeBar(onStart = { onHomeDestination(HomeDestination.DailyChallenge) })
                    }
                }
            }
        }
    }
}

// ---------- Header ----------

@Composable
private fun HomeHeader(
    greeting: String,
    childName: String?,
    onSearch: () -> Unit,
    onNotifications: () -> Unit,
    onAvatar: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(196.dp),
    ) {
        Image(
            painter = painterResource(Res.drawable.home_mascot_pointing),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 14.dp, y = 40.dp)
                .size(168.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = ScreenGutter, end = ScreenGutter, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(Res.drawable.home_logo_tamixa),
                contentDescription = "Tamixa",
                modifier = Modifier.height(60.dp).aspectRatio(900f / 390f),
            )
            Spacer(Modifier.weight(1f))
            ThemedCircleButton(Icons.Outlined.Search, Strings.search(), onSearch)
            Spacer(Modifier.width(12.dp))
            Box {
                ThemedCircleButton(Icons.Outlined.Notifications, HomeStrings.notifications(), onNotifications)
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-4).dp, y = 4.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF3B5C)),
                )
            }
        }
        // Greeting pill
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = ScreenGutter, bottom = 6.dp)
                .fillMaxWidth(0.66f)
                .themedCard(RoundedCornerShape(48.dp))
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(TamixaTheme.assets.avatarDefault),
                contentDescription = HomeStrings.openProfile(),
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onAvatar),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "$greeting,",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TamixaTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!childName.isNullOrBlank()) {
                    Text(
                        text = "$childName! 👋",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = TamixaTheme.colors.brand,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = HomeStrings.readyForAdventure(),
                    style = MaterialTheme.typography.bodySmall,
                    color = TamixaTheme.colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ---------- Stats ----------

@Composable
private fun HomeStatsCard(streakDays: Int, stars: Int?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenGutter)
            .padding(top = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .themedCard(RoundedCornerShape(36.dp))
                .padding(start = 12.dp, end = 58.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val c = TamixaTheme.colors
            StatItem(Res.drawable.icon_flame, "$streakDays", HomeStrings.dayStreak(), Modifier.weight(1.1f))
            StatDivider()
            StatItem(Res.drawable.icon_star, stars?.toString() ?: "–", HomeStrings.stars(), Modifier.weight(0.95f))
            StatDivider()
            Column(Modifier.weight(1.15f).padding(start = 6.dp)) {
                Text(
                    HomeStrings.thisWeek(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                    color = c.textPrimary,
                    maxLines = 1,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    val filled = streakDays.coerceIn(0, 5)
                    repeat(5) { i ->
                        Box(
                            Modifier
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(if (i < filled) TamixaTheme.colors.brand else TamixaTheme.colors.brandSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (i < filled) Color.White else TamixaTheme.colors.brand.copy(alpha = 0.45f),
                                modifier = Modifier.size(10.dp),
                            )
                        }
                    }
                }
            }
        }
        Image(
            painter = painterResource(TamixaTheme.assets.giftBox),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 4.dp, y = (-10).dp)
                .size(76.dp),
        )
    }
}

@Composable
private fun StatItem(icon: DrawableResource, value: String, label: String, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(4.dp))
        Column {
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = TamixaTheme.colors.textPrimary,
                maxLines = 1,
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.sp),
                color = TamixaTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StatDivider() {
    Box(
        Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(40.dp)
            .background(if (TamixaTheme.isAncient) TamixaTheme.colors.divider else TamixaTheme.colors.textPrimary.copy(alpha = 0.12f)),
    )
}

@Composable
private fun KeepLearningPill() {
    Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier
                .themedCard(RoundedCornerShape(50))
                .padding(horizontal = 18.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(painterResource(Res.drawable.icon_star), contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                HomeStrings.keepLearning(),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TamixaTheme.colors.textPrimary,
            )
        }
    }
}

// ---------- Today's Discovery ----------

private data class DiscoverySlide(
    val title: String,
    val body: String,
    val button: String,
    val background: List<Color>,
    val onClick: () -> Unit,
    val chipEmoji: String = "❓",
    val chipLabel: String = HomeStrings.todaysDiscovery(),
    val art: DrawableResource = Res.drawable.discovery_octopus,
    /** Thirukkural slide: small temple icon, wider text column for the couplet, gold button. */
    val isKural: Boolean = false,
    /** Drawn instead of [art] (e.g. the Do You Know? reveal animation), placed bottom-end. */
    val customArt: (@Composable (Modifier) -> Unit)? = null,
    /** Small 📚 button next to the main one (Do You Know? → My Discoveries). */
    val secondaryLabel: String? = null,
    val onSecondary: (() -> Unit)? = null,
)

/** "Do You Know?" page of the Today's Discovery carousel; built by `rememberDoYouKnowHome`. */
class HomeDoYouKnowSlide(
    val chipLabel: String,
    val title: String,
    val body: String,
    val button: String,
    val onOpen: () -> Unit,
    val myDiscoveriesLabel: String,
    val onMyDiscoveries: (() -> Unit)?,
    val art: @Composable (Modifier) -> Unit,
)

@Composable
private fun DiscoveryCarousel(
    kural: HomeKural?,
    onOpenKural: (Long) -> Unit,
    doYouKnow: HomeDoYouKnowSlide?,
    onExplore: () -> Unit,
    onCreateStory: () -> Unit,
) {
    val kuralArt = TamixaTheme.assets.kuralArt
    val kuralSlide = kural?.let { k ->
        DiscoverySlide(
            title = "${HomeStrings.kuralNumber(k.number)} · ${k.chapter}",
            body = "${k.line1}\n${k.line2}",
            button = if (k.completed) HomeStrings.kuralDone() else HomeStrings.read(),
            background = listOf(Color(0xFFFFF7E0), Color(0xFFFFE2A0)),
            onClick = { onOpenKural(k.itemId) },
            chipEmoji = "📜",
            chipLabel = HomeStrings.kuralOfTheDay(),
            art = kuralArt,
            isKural = true,
        )
    }
    val doYouKnowSlide = doYouKnow?.let { d ->
        DiscoverySlide(
            title = d.title,
            body = d.body,
            button = d.button,
            background = listOf(Color(0xFFEFE7FF), Color(0xFFD9ECFF)),
            onClick = d.onOpen,
            chipEmoji = "✨",
            chipLabel = d.chipLabel,
            customArt = d.art,
            secondaryLabel = d.onMyDiscoveries?.let { d.myDiscoveriesLabel },
            onSecondary = d.onMyDiscoveries,
        )
    }
    val slides = listOfNotNull(
        kuralSlide,
        doYouKnowSlide,
        DiscoverySlide(
            HomeStrings.createStoryTitle(), HomeStrings.createStoryBody(), HomeStrings.create(),
            listOf(Color(0xFFF3EAFF), Color(0xFFDCC8FF)), onCreateStory,
        ),
        // The riddle slide opens Fun & Learn: left out while that section is off.
        if (com.tamixa.ui.FunAndLearnFeature.ENABLED) DiscoverySlide(
            HomeStrings.riddleSlideTitle(), HomeStrings.riddleSlideBody(), HomeStrings.play(),
            listOf(Color(0xFFFFF4DA), Color(0xFFFFDFA8)), onExplore,
        ) else null,
    )
    val pagerState = rememberPagerState(pageCount = { slides.size })
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = ScreenGutter),
            pageSpacing = 12.dp,
        ) { page ->
            DiscoveryCard(slides[page])
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(slides.size) { i ->
                val active = i == pagerState.currentPage
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .height(7.dp)
                        .width(if (active) 22.dp else 18.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            when {
                                TamixaTheme.isAncient && active -> TamixaTheme.colors.link
                                TamixaTheme.isAncient -> TamixaTheme.colors.cardFill.copy(alpha = 0.85f)
                                active -> TamixaTheme.colors.brand
                                else -> TamixaTheme.colors.brand.copy(alpha = 0.25f)
                            },
                        ),
                )
            }
        }
    }
}

@Composable
private fun DiscoveryCard(slide: DiscoverySlide) {
    val shape = RoundedCornerShape(28.dp)
    val ancient = TamixaTheme.isAncient
    val c = TamixaTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (ancient) 214.dp else 196.dp)
            .then(
                if (ancient) Modifier.themedCard(shape)
                // Twilight: dark glass with a gold rim (the pastel slide colours would hide its ivory text).
                else if (TamixaTheme.isTwilight) Modifier
                    .shadow(10.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(shape)
                    .background(Brush.linearGradient(listOf(TwilightPalette.glassStrong, TwilightPalette.navyMid, Color(0xFF2A1F5C))))
                    .border(1.dp, TwilightPalette.gold.copy(alpha = 0.5f), shape)
                else Modifier
                    .shadow(10.dp, shape, ambientColor = TamixaTheme.colors.cardShadow, spotColor = TamixaTheme.colors.cardShadow)
                    .clip(shape)
                    .background(Brush.linearGradient(slide.background))
                    .border(2.dp, Color.White, shape),
            )
            .clickable(onClick = slide.onClick),
    ) {
        if (slide.isKural && ancient) {
            // Pavilion scene on the right, under the end of the verse lines.
            Image(
                painter = painterResource(slide.art),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomEnd,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 8.dp, bottom = 8.dp)
                    .fillMaxWidth(if (TamixaTheme.assets.kuralArtIsScene) 0.4f else 0.3f)
                    .fillMaxHeight(if (TamixaTheme.assets.kuralArtIsScene) 0.6f else 0.5f),
            )
        } else if (slide.isKural) {
            // Soft glow behind the temple icon.
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 24.dp, y = (-24).dp)
                    .size(140.dp)
                    .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.8f), Color.Transparent)), CircleShape),
            )
            Image(
                painter = painterResource(slide.art),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 14.dp, end = 14.dp)
                    .size(72.dp),
            )
        } else if (slide.customArt != null) {
            slide.customArt.invoke(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .fillMaxWidth(0.42f)
                    .aspectRatio(1f),
            )
        } else {
            Image(
                painter = painterResource(slide.art),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 6.dp, y = 4.dp)
                    .fillMaxWidth(0.5f)
                    .aspectRatio(1.2f),
            )
        }
        Column(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(if (slide.isKural) (if (ancient) 0.96f else 0.78f) else 0.54f)
                .padding(start = if (ancient) 18.dp else 16.dp, top = if (ancient) 16.dp else 14.dp, bottom = if (ancient) 16.dp else 14.dp),
        ) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (ancient) c.panelFill else Color(0xFFFFE7A3))
                    .then(if (ancient) Modifier.border(1.5.dp, c.cardBorder, RoundedCornerShape(50)) else Modifier)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(slide.chipEmoji, fontSize = 13.sp)
                Spacer(Modifier.width(4.dp))
                Text(
                    slide.chipLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = if (ancient) 14.sp else MaterialTheme.typography.labelMedium.fontSize),
                    // The light-yellow chip keeps dark text in Twilight too (its ivory text would vanish).
                    color = if (TamixaTheme.isTwilight) TwilightPalette.goldText else c.textPrimary,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(if (slide.isKural) 6.dp else 8.dp))
            if (slide.isKural) {
                Text(
                    slide.title,
                    style = if (ancient) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    else MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (ancient) c.textPrimary else c.textHighlight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    slide.body,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = if (ancient) 22.sp else 20.sp),
                    color = c.textPrimary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    // Ancient: the verse wraps before the pavilion art instead of running over it.
                    modifier = if (ancient) Modifier.fillMaxWidth(0.64f) else Modifier,
                )
            } else {
                Text(
                    slide.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, lineHeight = 26.sp),
                    color = c.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    slide.body,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium, lineHeight = 19.sp),
                    color = c.textPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
            if (ancient) {
                ThemedPrimaryButton(
                    text = slide.button,
                    onClick = slide.onClick,
                    trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                    textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    contentPadding = 22.dp,
                    minHeight = 44.dp,
                )
            } else Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (slide.isKural) Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFF59E0B)))
                        else TamixaPastel.violetButtonBrush(),
                    )
                    .clickable(onClick = slide.onClick)
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val onButton = if (slide.isKural) TamixaTheme.colors.textPrimary else Color.White
                Text(
                    slide.button,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = onButton,
                )
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = onButton, modifier = Modifier.size(16.dp))
            }
            val onSecondary = slide.onSecondary
            if (onSecondary != null) {
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (ancient) c.panelFill else Color.White.copy(alpha = 0.9f))
                        .border(1.5.dp, if (ancient) c.cardBorder else Color.White, CircleShape)
                        .clickable(onClickLabel = slide.secondaryLabel, onClick = onSecondary)
                        .semantics { contentDescription = slide.secondaryLabel.orEmpty() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("📚", fontSize = 20.sp)
                }
            }
            }
        }
    }
}

// ---------- Sections & tiles ----------

@Composable
private fun SectionHeader(
    title: String,
    leading: @Composable () -> Unit,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    ThemedSectionHeader(
        title = title,
        leading = leading,
        actionLabel = actionLabel,
        onAction = onAction,
        modifier = Modifier.padding(start = ScreenGutter, end = ScreenGutter, top = 20.dp, bottom = 10.dp),
    )
}

@Composable
private fun TileGrid(tiles: List<HomeTile>, onOpen: (HomeDestination) -> Unit, tileHeight: Dp = 64.dp) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = ScreenGutter),
        verticalArrangement = Arrangement.spacedBy(TileGap),
    ) {
        tiles.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                row.forEach { tile ->
                    CategoryTile(tile, Modifier.weight(1f).height(tileHeight)) { onOpen(tile.destination) }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun CategoryTile(tile: HomeTile, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(TamixaTheme.shapes.tileRadius)
    val ancient = TamixaTheme.isAncient
    Row(
        modifier = modifier
            .then(
                if (ancient) Modifier.themedCard(shape)
                else Modifier
                    .shadow(4.dp, shape, ambientColor = TamixaTheme.colors.cardShadow, spotColor = TamixaTheme.colors.cardShadow)
                    .clip(shape)
                    .background(Brush.verticalGradient(tile.tint))
                    .border(1.5.dp, Color.White, shape),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = if (ancient) 8.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(tile.image()), contentDescription = null, modifier = Modifier.size(if (ancient) 40.dp else 34.dp))
        Spacer(Modifier.width(5.dp))
        FittedTileLabel(tile.label(), Modifier.weight(1f))
    }
}

/**
 * Tile label that never breaks inside a word: shrinks from 13sp (down to 10sp) until its longest word fits the width.
 */
@Composable
private fun FittedTileLabel(text: String, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val base = MaterialTheme.typography.labelLarge.copy(
        fontWeight = FontWeight.Bold,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
        color = TamixaTheme.colors.textPrimary,
    )
    BoxWithConstraints(modifier) {
        val maxPx = constraints.maxWidth
        val longestWord = remember(text) { text.split(' ').maxByOrNull { it.length } ?: text }
        val fontSize = remember(text, maxPx) {
            // Shrink until the longest word fits on one line and the whole label fits in two lines.
            fun fits(size: Float): Boolean {
                val style = base.copy(fontSize = size.sp, lineHeight = (size + 3f).sp)
                if (measurer.measure(longestWord, style).size.width > maxPx) return false
                val all = measurer.measure(text, style, maxLines = 2, constraints = Constraints(maxWidth = maxPx))
                return !all.hasVisualOverflow
            }
            var size = 13f
            while (size > 10f && !fits(size)) size -= 0.5f
            size.sp
        }
        Text(
            text,
            style = base.copy(fontSize = fontSize, lineHeight = (fontSize.value + 3f).sp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------- Continue story ----------

@Composable
private fun ContinueStoryCard(item: RecentPlaybackItem, apiBaseUrl: String?, onClick: () -> Unit) {
    val progress = item.progressFraction?.takeIf { it in 0f..1f }
        ?: if (item.story.readingTimeMinutes > 0) {
            (item.positionSeconds / 60.0 / item.story.readingTimeMinutes).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
    if (TamixaTheme.isTwilight) {
        OceanContinueCard(
            title = item.story.title?.takeIf { it.isNotBlank() } ?: item.story.theme,
            subtitle = HomeStrings.percentCompleted((progress * 100).toInt()),
            progress = progress,
            onClick = onClick,
        )
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenGutter)
            .themedCard(RoundedCornerShape(28.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StoryCoverImage(
            story = item.story,
            modifier = Modifier.width(118.dp).height(68.dp).clip(RoundedCornerShape(18.dp)),
            contentScale = ContentScale.Crop,
            apiBaseUrl = apiBaseUrl,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.story.title?.takeIf { it.isNotBlank() } ?: item.story.theme,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TamixaTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                HomeStrings.percentCompleted((progress * 100).toInt()),
                style = MaterialTheme.typography.labelSmall,
                color = TamixaTheme.colors.textSecondary,
            )
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                color = TamixaTheme.colors.progressFill,
                trackColor = TamixaTheme.colors.progressTrack,
                drawStopIndicator = {},
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier
                .size(52.dp)
                .shadow(6.dp, CircleShape, spotColor = TamixaTheme.colors.brand)
                .clip(CircleShape)
                .background(if (TamixaTheme.isAncient || TamixaTheme.isTwilight) Brush.verticalGradient(TamixaTheme.colors.primaryButton) else TamixaPastel.violetButtonBrush()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
        }
    }
}

/** Pictures of the story itself for the helix: its scene pictures (interactive stories), else its cover. */
private fun continuePictureUrls(story: Story, apiBaseUrl: String?): List<String> {
    val scenes = com.tamixa.ui.edu.parseInteractiveStoryGraph(story.interactiveGraph)
        ?.segments?.values?.flatMap { seg -> seg.pictures.map { it.imageUrl } }
        .orEmpty().filter { it.isNotBlank() }.distinct().take(9)
    val raw = scenes.ifEmpty { listOfNotNull(story.coverImageUrl?.takeIf { it.isNotBlank() }) }
    return raw.mapNotNull { url ->
        when {
            url.startsWith("http://") || url.startsWith("https://") -> url
            apiBaseUrl != null -> com.tamixa.network.ApiConfig.resolveCoverUrl(apiBaseUrl, url)
            else -> null
        }
    }
}

/**
 * Twilight Home "continue" card as a hologram: the story's own pictures spin up a glowing helix on the left; title,
 * progress and a glowing play button on the right.
 */
@Composable
private fun HoloContinueCard(item: RecentPlaybackItem, progress: Float, apiBaseUrl: String?, onClick: () -> Unit) {
    val story = item.story
    val urls = remember(story.id, story.interactiveGraph, story.coverImageUrl, apiBaseUrl) { continuePictureUrls(story, apiBaseUrl) }
    val shape = RoundedCornerShape(26.dp)
    val title = story.title?.takeIf { it.isNotBlank() } ?: story.theme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenGutter)
            .clip(shape)
            .background(
                Brush.linearGradient(listOf(HoloColors.CardTop, HoloColors.CardBottom)),
            )
            .border(1.dp, HoloColors.Gold.copy(alpha = 0.55f), shape)
            .clickable(onClickLabel = title, onClick = onClick)
            .padding(end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HelixStoryVisual(urls, Modifier.width(150.dp).height(156.dp))
        Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 22.sp,
                    shadow = null,
                ),
                color = TwilightPalette.ivory,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                HomeStrings.percentCompleted((progress * 100).toInt()),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TwilightPalette.goldInk,
            )
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(HoloColors.Gold.copy(alpha = 0.25f)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progress.coerceAtLeast(0.04f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(Color(0xFFF4A261), Color(0xFFFFD166)))),
                )
            }
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .size(48.dp)
                    .shadow(10.dp, CircleShape, ambientColor = HoloColors.Gold, spotColor = HoloColors.Gold)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFFFFE08A), Color(0xFFF4B400), Color(0xFFD48C00)))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }
    }
}

// ---------- Games ----------

@Composable
private fun GameCard(game: HomeGame, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(TamixaTheme.shapes.tileRadius)
    Column(
        modifier = modifier
            .then(
                if (TamixaTheme.isAncient) Modifier.themedCard(shape)
                else Modifier
                    .shadow(4.dp, shape, ambientColor = TamixaTheme.colors.cardShadow, spotColor = TamixaTheme.colors.cardShadow)
                    .clip(shape)
                    .background(Brush.verticalGradient(game.tint))
                    .border(1.5.dp, Color.White, shape),
            )
            .clickable(onClick = onClick),
    ) {
        Image(
            painter = painterResource(game.image),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            alignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().height(96.dp).padding(vertical = 6.dp),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .background(TamixaTheme.colors.cardFillStrong)
                .height(38.dp)
                .padding(start = 8.dp, end = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FittedTileLabel(game.label(), Modifier.weight(1f))
            Box(
                Modifier.size(22.dp).clip(CircleShape).background(TamixaTheme.colors.brand),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(15.dp))
            }
        }
    }
}

// ---------- Daily Challenge ----------

@Composable
private fun DailyChallengeBar(onStart: () -> Unit) {
    val shape = RoundedCornerShape(30.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenGutter)
            .padding(top = 18.dp)
            .shadow(10.dp, shape, spotColor = TamixaTheme.colors.brand, ambientColor = TamixaTheme.colors.brand)
            .clip(shape)
            .background(
                if (TamixaTheme.isAncient) Brush.horizontalGradient(listOf(HeritagePalette.emeraldDeep, HeritagePalette.green, HeritagePalette.greenLight))
                else TamixaPastel.challengeBrush(),
            )
            .then(if (TamixaTheme.isAncient) Modifier.border(2.dp, HeritagePalette.goldBright, shape) else Modifier)
            .clickable(onClick = onStart)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(Res.drawable.challenge_trophy), contentDescription = null, modifier = Modifier.size(44.dp))
        Spacer(Modifier.width(4.dp))
        Column(Modifier.weight(1f)) {
            Text(
                HomeStrings.dailyChallenge(),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, letterSpacing = 0.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                HomeStrings.dailyChallengeHint(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp, letterSpacing = 0.sp),
                color = Color.White.copy(alpha = 0.9f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 4.dp)) {
            Image(painterResource(Res.drawable.icon_star), contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                HomeStrings.starsReward(DailyChallengeStars),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = Color.White,
                maxLines = 1,
            )
        }
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(TamixaPastel.sunshineBrush())
                .clickable(onClick = onStart)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                HomeStrings.startChallenge(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, letterSpacing = 0.sp),
                color = TamixaTheme.colors.textPrimary,
                maxLines = 1,
            )
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TamixaTheme.colors.textPrimary, modifier = Modifier.size(14.dp))
        }
    }
}

// ---------- Shared ----------

@Composable
fun DashboardScreenPreview() {
    com.tamixa.ui.theme.TamixaTheme {
        DashboardScreen(
            greeting = Strings.goodMorning(),
            childName = "Arjun",
            onStoryClick = {},
            onNewStory = {},
            onRefresh = {},
            isRefreshing = false,
            listeningStreakDays = 5,
            starsCount = 120,
        )
    }
}
