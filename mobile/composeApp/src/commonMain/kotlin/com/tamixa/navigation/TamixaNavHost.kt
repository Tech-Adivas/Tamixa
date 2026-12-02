package com.tamixa.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.tamixa.ui.edu.questionText
import com.tamixa.ui.edu.forCharacter
import com.tamixa.ui.edu.hasCharacters
import com.tamixa.ui.edu.playableCharacters
import com.tamixa.ui.edu.autoNextSegmentId
import com.tamixa.ui.edu.pictureBookShots
import com.tamixa.ui.edu.isLearningQuestion
import com.tamixa.ui.edu.isPlayTheStory
import com.tamixa.ui.edu.isLearnWithTamixa
import com.tamixa.ui.edu.play.allEndings
import com.tamixa.ui.edu.activitySegmentOf
import com.tamixa.ui.edu.resumeSegmentId
import com.tamixa.ui.edu.scenesBefore
import com.tamixa.ui.edu.learningQuestionCount
import com.tamixa.ui.theme.TamixaDesignTokens
import com.tamixa.ui.theme.TamixaDialogDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.setValue
import com.tamixa.platform.rememberAvatarVideoController
import com.tamixa.platform.rememberLocalFileController
import com.tamixa.platform.rememberStreamingController
import com.tamixa.platform.rememberImagePickerLauncher
import com.tamixa.platform.synthesizeStoryToFile
import com.tamixa.network.ApiConfig
import com.tamixa.network.AuthApi
import com.tamixa.network.StoryApi
import com.tamixa.ui.data.SampleData
import com.tamixa.ui.isInteractivePracticeLibraryStory
import com.tamixa.ui.isLearnOrDigitalSafetyStory
import com.tamixa.ui.state.UiState
import com.tamixa.domain.CurrentUser
import org.koin.compose.koinInject
import org.koin.core.qualifier.named
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tamixa.ui.components.TamixaTab
import com.tamixa.ui.navigation.Screen
import com.tamixa.application.port.PreferencesPort
import com.tamixa.util.NarrationTextUtils
import com.tamixa.util.TamixaConstants
import com.tamixa.util.TamixaLog
import com.tamixa.ui.screen.*
import com.tamixa.ui.strings.Strings
import com.tamixa.analytics.AppAnalytics
import com.tamixa.ui.viewmodel.EducationViewModel
import com.tamixa.ui.viewmodel.AuthViewModel
import com.tamixa.ui.viewmodel.SettingsViewModel
import com.tamixa.ui.viewmodel.StoryViewModel
import com.tamixa.ui.viewmodel.SubscriptionViewModel
import com.tamixa.ui.viewmodel.AvatarViewModel
import com.tamixa.ui.viewmodel.VoiceViewModel
import com.tamixa.ui.AppMessageNotifier
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import androidx.compose.ui.Alignment

/** Interactive story: a scene's clip counts as finished (its question or mission shows) from this progress on. */
private const val SCENE_END_PROGRESS = 0.995f

/** Interactive story: a clip stopped from this progress on for over a second also counts as finished. */
private const val SCENE_NEAR_END_PROGRESS = 0.97f

private val onboardingRoutes = setOf(
    Screen.OnboardingHook.route,
    Screen.OnboardingDemo.route,
    Screen.OnboardingInteractivePreview.route,
    Screen.OnboardingVoiceInvitation.route,
    Screen.OnboardingAvatarInvitation.route,
)

private fun isOnboardingRoute(route: String?): Boolean = route != null && onboardingRoutes.contains(route)

@Composable
fun TamixaNavHost(
    authViewModel: AuthViewModel,
    storyViewModel: StoryViewModel,
    voiceViewModel: VoiceViewModel,
    avatarViewModel: AvatarViewModel,
    subscriptionViewModel: SubscriptionViewModel,
    settingsViewModel: SettingsViewModel,
    shortContentViewModel: com.tamixa.ui.viewmodel.ShortContentViewModel,
    educationViewModel: EducationViewModel,
    onSensitiveScreen: ((Boolean) -> Unit)? = null
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    LaunchedEffect(Unit) {
        LaunchUriBus.events.collect { uri ->
            handleExternalLaunchUri(uri, navController, authViewModel)
        }
    }
    LaunchedEffect(currentRoute) {
        val sensitive = currentRoute == Screen.Login.route || currentRoute == Screen.Register.route
        onSensitiveScreen?.invoke(sensitive)
    }
    val loginState by authViewModel.loginState.collectAsState()
    val otpSentToPhone by authViewModel.otpSentToPhone.collectAsState()
    val otpDevCode by authViewModel.otpDevCode.collectAsState()
    val passwordlessCodeSentToEmail by authViewModel.passwordlessCodeSentToEmail.collectAsState()
    val pendingPasswordlessMagicLinkToken by authViewModel.pendingPasswordlessMagicLinkToken.collectAsState()
    val registerState by authViewModel.registerState.collectAsState()
    val currentUser by authViewModel.currentUser.collectAsState()
    val generateState by storyViewModel.generateState.collectAsState()
    val uploadState by voiceViewModel.uploadState.collectAsState()
    val profilesState by voiceViewModel.profiles.collectAsState()
    val avatarUploadState by avatarViewModel.uploadState.collectAsState()
    val avatarUrl by avatarViewModel.avatarUrl.collectAsState()
    val subscription by subscriptionViewModel.subscription.collectAsState()
    val usage by subscriptionViewModel.usage.collectAsState()
    val subscriptionLoading by subscriptionViewModel.loading.collectAsState()
    val subscriptionLoadError by subscriptionViewModel.loadError.collectAsState()
    val subscriptionCanceling by subscriptionViewModel.canceling.collectAsState()
    val appliedReferral by subscriptionViewModel.appliedReferral.collectAsState()
    val referralError by subscriptionViewModel.referralError.collectAsState()
    val settingsState by settingsViewModel.state.collectAsState()

    val effectiveLanguage = settingsState.languageCode.ifEmpty { TamixaConstants.DEFAULT_LANGUAGE }
    LaunchedEffect(effectiveLanguage) {
        Strings.setLanguage(effectiveLanguage)
    }

    // Load current user when logged in so nickname/displayName is available across the app
    LaunchedEffect(authViewModel.isLoggedIn()) {
        if (authViewModel.isLoggedIn()) {
            authViewModel.loadCurrentUser()
        }
    }

    val currentUserState by authViewModel.currentUser.collectAsState()
    LaunchedEffect(currentUserState) {
        val u = when (val s = currentUserState) {
            is UiState.Success<*> -> s.data as? com.tamixa.domain.CurrentUser
            else -> null
        } ?: return@LaunchedEffect
        settingsViewModel.applyServerStoryArtOptIn(u.storyArtPersonalizationOptIn)
    }

    // After login/register: home once device language is chosen (same gate as pre-login first run).
    val postAuthHomeDestination = when {
        !settingsState.settingsLoaded -> null
        !settingsState.hasCompletedLanguageSelection -> null
        else -> Screen.Dashboard.route
    }

    /** Splash is always the graph root so branding matches before language, onboarding, or login. */
    val startDestination = Screen.Splash.route

    val snackbarHostState = remember { SnackbarHostState() }
    val appMessageNotifier: AppMessageNotifier = koinInject()
    val sessionExpired by authViewModel.sessionExpired.collectAsState()
    LaunchedEffect(sessionExpired) {
        if (sessionExpired) {
            appMessageNotifier.clear()
            authViewModel.logout()
            authViewModel.clearSessionExpired()
            navController.navigate(Screen.Login.route) {
                val root =
                    navController.graph.startDestinationRoute ?: Screen.Splash.route
                popUpTo(root) { inclusive = true }
                launchSingleTop = true
            }
        }
    }
    val appMessage by appMessageNotifier.message.collectAsState()
    LaunchedEffect(appMessage) {
        appMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg.text)
            appMessageNotifier.clear()
        }
    }

    val showErrorDialog by appMessageNotifier.showErrorDialog.collectAsState()
    if (showErrorDialog) {
        AlertDialog(
            onDismissRequest = { appMessageNotifier.dismissErrorDialog() },
            shape = TamixaDialogDefaults.shape,
            containerColor = MaterialTheme.colorScheme.surface,
            text = { Text(Strings.somethingWentWrong(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface) },
            confirmButton = {
                Button(
                    onClick = { appMessageNotifier.dismissErrorDialog() },
                    shape = RoundedCornerShape(TamixaDesignTokens.buttonRadius)
                ) { Text(Strings.close()) }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
    // Twilight bottom bar: the centre Tamixa AI star offers two things — make a story, or learn with Tamixa.
    var tamixaAiChooserOpen by remember { mutableStateOf(false) }
    if (tamixaAiChooserOpen) {
        com.tamixa.ui.components.TamixaAiChooserSheet(
            onDismiss = { tamixaAiChooserOpen = false },
            onMakeStory = {
                tamixaAiChooserOpen = false
                navController.navigate(Screen.StoryGeneration.route) { launchSingleTop = true }
            },
            onLearnWithTamixa = {
                tamixaAiChooserOpen = false
                navController.navigate(Screen.Library.withHub(Screen.Library.HUB_LEARN_WITH_TAMIXA)) { launchSingleTop = true }
            },
        )
    }
    androidx.compose.runtime.CompositionLocalProvider(
        com.tamixa.ui.components.LocalTwilightNavActions provides remember(navController) {
            com.tamixa.ui.components.TwilightNavActions(
                onTamixaAi = { tamixaAiChooserOpen = true },
                onClasses = { navController.navigate(Screen.SchoolClasses.route) { launchSingleTop = true } },
                onFamily = { navController.navigate(Screen.MyFamily.route) { launchSingleTop = true } },
                onStoryArena = { navController.navigate(Screen.StoryArena.route) { launchSingleTop = true } },
                onSaved = { navController.navigate(Screen.Favorites.route) { launchSingleTop = true } },
                onCreateStory = { navController.navigate(Screen.StoriesExplore.route) { launchSingleTop = true } },
            )
        },
    ) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = {
            val from = initialState.destination.route
            val to = targetState.destination.route
            if (isOnboardingRoute(from) && isOnboardingRoute(to)) {
                slideInHorizontally(
                    animationSpec = tween(340),
                    initialOffsetX = { fullWidth -> fullWidth }
                ) + fadeIn(animationSpec = tween(240))
            } else {
                fadeIn(animationSpec = tween(140))
            }
        },
        exitTransition = {
            val from = initialState.destination.route
            val to = targetState.destination.route
            if (isOnboardingRoute(from) && isOnboardingRoute(to)) {
                slideOutHorizontally(
                    animationSpec = tween(300),
                    targetOffsetX = { fullWidth -> -fullWidth }
                ) + fadeOut(animationSpec = tween(210))
            } else {
                fadeOut(animationSpec = tween(120))
            }
        },
        popEnterTransition = {
            val from = initialState.destination.route
            val to = targetState.destination.route
            if (isOnboardingRoute(from) && isOnboardingRoute(to)) {
                slideInHorizontally(
                    animationSpec = tween(320),
                    initialOffsetX = { fullWidth -> -fullWidth }
                ) + fadeIn(animationSpec = tween(230))
            } else {
                fadeIn(animationSpec = tween(140))
            }
        },
        popExitTransition = {
            val from = initialState.destination.route
            val to = targetState.destination.route
            if (isOnboardingRoute(from) && isOnboardingRoute(to)) {
                slideOutHorizontally(
                    animationSpec = tween(280),
                    targetOffsetX = { fullWidth -> fullWidth }
                ) + fadeOut(animationSpec = tween(200))
            } else {
                fadeOut(animationSpec = tween(120))
            }
        }
    ) {
        composable(Screen.Splash.route) {
            LaunchedEffect(
                settingsState.settingsLoaded,
                settingsState.hasCompletedLanguageSelection,
                authViewModel.isLoggedIn()
            ) {
                if (!settingsState.settingsLoaded) return@LaunchedEffect
                // Let the splash animation play for a moment before navigating
                kotlinx.coroutines.delay(3000L)
                if (!settingsState.hasCompletedLanguageSelection) {
                    navController.navigate(Screen.LanguageSelection.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                    return@LaunchedEffect
                }
                if (authViewModel.isLoggedIn()) {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            }
            SplashScreen(
                isLoggedIn = authViewModel.isLoggedIn(),
                hasCompletedOnboarding = settingsState.hasCompletedOnboarding,
                needsLanguageSelection = settingsState.settingsLoaded && !settingsState.hasCompletedLanguageSelection,
                onNavigateToLanguage = {
                    navController.navigate(Screen.LanguageSelection.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToHook = {
                    navController.navigate(Screen.OnboardingHook.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.OnboardingHook.route) {
            val scope = rememberCoroutineScope()
            OnboardingHookScreen(
                onStartStoryMagic = { navController.navigate(Screen.OnboardingDemo.route) },
                onSkip = {
                    scope.launch {
                        withContext(Dispatchers.Default) { settingsViewModel.completeOnboarding() }
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.OnboardingHook.route) { inclusive = true }
                        }
                    }
                },
                onSwipeToNext = { navController.navigate(Screen.OnboardingDemo.route) }
            )
        }
        composable(Screen.OnboardingDemo.route) {
            OnboardingDemoScreen(
                onContinue = { navController.navigate(Screen.OnboardingInteractivePreview.route) },
                onSkip = { navController.navigate(Screen.OnboardingInteractivePreview.route) },
                onSwipeToNext = { navController.navigate(Screen.OnboardingInteractivePreview.route) },
                onSwipeToPrevious = { navController.popBackStack() }
            )
        }
        composable(Screen.OnboardingInteractivePreview.route) {
            OnboardingInteractivePreviewScreen(
                onContinue = { navController.navigate(Screen.OnboardingVoiceInvitation.route) },
                onSkip = { navController.navigate(Screen.OnboardingVoiceInvitation.route) },
                onSwipeToNext = { navController.navigate(Screen.OnboardingVoiceInvitation.route) },
                onSwipeToPrevious = { navController.popBackStack() }
            )
        }
        composable(Screen.OnboardingVoiceInvitation.route) {
            val scope = rememberCoroutineScope()
            OnboardingVoiceInvitationScreen(
                onRecordVoice = { navController.navigate(Screen.OnboardingAvatarInvitation.route) },
                onSkip = {
                    scope.launch {
                        withContext(Dispatchers.Default) { settingsViewModel.completeOnboarding() }
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.OnboardingHook.route) { inclusive = true }
                        }
                    }
                },
                onSwipeToNext = { navController.navigate(Screen.OnboardingAvatarInvitation.route) },
                onSwipeToPrevious = { navController.popBackStack() }
            )
        }
        composable(Screen.OnboardingAvatarInvitation.route) {
            val scope = rememberCoroutineScope()
            OnboardingAvatarInvitationScreen(
                onUploadPhoto = {
                    scope.launch {
                        withContext(Dispatchers.Default) { settingsViewModel.completeOnboarding() }
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.OnboardingHook.route) { inclusive = true }
                        }
                    }
                },
                onSkip = {
                    scope.launch {
                        withContext(Dispatchers.Default) { settingsViewModel.completeOnboarding() }
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.OnboardingHook.route) { inclusive = true }
                        }
                    }
                },
                onSwipeToNext = null,
                onSwipeToPrevious = { navController.popBackStack() }
            )
        }
        composable(Screen.Login.route) {
            LaunchedEffect(loginState, settingsState.settingsLoaded, settingsState.hasCompletedLanguageSelection, currentRoute) {
                if (currentRoute == Screen.Login.route &&
                    authViewModel.isLoggedIn() &&
                    loginState is UiState.Success<*> &&
                    postAuthHomeDestination != null
                ) {
                    navController.navigate(postAuthHomeDestination) { popUpTo(Screen.Login.route) { inclusive = true } }
                }
            }
            LoginScreen(
                loginState = loginState,
                otpSentToPhone = otpSentToPhone,
                otpDevCode = otpDevCode,
                passwordlessCodeSentToEmail = passwordlessCodeSentToEmail,
                passwordlessMagicLinkToken = pendingPasswordlessMagicLinkToken,
                onRequestPasswordlessCode = { authViewModel.requestPasswordlessCode(it) },
                onVerifyPasswordlessCode = { email, code, terms, privacy, parentalAttestation -> authViewModel.verifyPasswordlessCode(email, code, terms, privacy, parentalAttestation) },
                onVerifyPasswordlessMagicLink = { token, terms, privacy, parental ->
                    authViewModel.verifyPasswordlessMagicLink(token, terms, privacy, parental)
                },
                onDismissPasswordlessMagicLink = { authViewModel.clearPendingPasswordlessMagicLinkToken() },
                onClearPasswordlessState = { authViewModel.clearPasswordlessState() },
                onSendOtp = { authViewModel.sendOtp(it) },
                onVerifyOtp = { phone, code -> authViewModel.loginWithOtp(phone, code) },
                onClearOtpState = { authViewModel.clearOtpState() },
                onNavigateToRegister = { navController.navigate(Screen.Register.route) }
            )
        }
        composable(Screen.Register.route) {
            LaunchedEffect(registerState, settingsState.settingsLoaded, settingsState.hasCompletedLanguageSelection, currentRoute) {
                if (currentRoute == Screen.Register.route &&
                    authViewModel.isLoggedIn() &&
                    registerState is UiState.Success<*> &&
                    postAuthHomeDestination != null
                ) {
                    navController.navigate(postAuthHomeDestination) { popUpTo(Screen.Register.route) { inclusive = true } }
                }
            }
            RegisterScreen(
                registerState = registerState,
                onRegister = { email, password, terms, privacy, parentalAttestation -> authViewModel.register(email, password, terms, privacy, parentalAttestation) },
                onNavigateToLogin = { navController.popBackStack() }
            )
        }
        composable(Screen.LanguageSelection.route) {
            val scope = rememberCoroutineScope()
            LanguageSelectionScreen(
                onLanguageSelected = { code ->
                    scope.launch {
                        withContext(Dispatchers.Default) {
                            settingsViewModel.persistLanguageSelection(code)
                        }
                        Strings.setLanguage(code)
                        val nextRoute = when {
                            authViewModel.isLoggedIn() -> Screen.Dashboard.route
                            !settingsState.hasCompletedOnboarding -> Screen.OnboardingHook.route
                            else -> Screen.Login.route
                        }
                        navController.navigate(nextRoute) {
                            popUpTo(Screen.LanguageSelection.route) { inclusive = true }
                        }
                    }
                }
            )
        }
        composable(Screen.Dashboard.route) {
            val apiBaseUrl: String = koinInject(named("apiBaseUrl"))
            val appAnalytics: AppAnalytics = koinInject()
            LaunchedEffect(Unit) { appAnalytics.trackScreenView("dashboard") }
            val recentPlaybackWithStories by storyViewModel.recentPlaybackWithStories.collectAsState()
            val dashboardRefreshing by storyViewModel.dashboardRefreshing.collectAsState()
            // Home "Play the Story" row: Play the Story stories first, then Learn with Tamixa ones (both are played, not just heard).
            // All ages: there are only a few of these stories, so the age band would leave the row nearly empty.
            val homeLibraryStories by storyViewModel.allAgesLibraryStories.collectAsState()
            val homeFeaturedStories = remember(homeLibraryStories) {
                homeLibraryStories.filter { com.tamixa.ui.isPlayTheStoryStory(it) }
            }
            // Home "Tamixa உடன் கற்போம்" arc-fan row: the Learn with Tamixa stories (own row since 2026-11-19).
            val homeLearnStories = remember(homeLibraryStories) {
                homeLibraryStories.filter { com.tamixa.ui.isLearnWithTamixaStory(it) }
            }
            // Home "நீதிக் கதைகள்" row: plain library stories (no interactive graph), newest first.
            // Home எதிர் புதிர் carousel: published Rashomon stories, newest first.
            val homeRashomonStories = remember(homeLibraryStories) {
                homeLibraryStories.filter { com.tamixa.ui.isRashomonStory(it) }.sortedByDescending { it.id }
            }
            // Home சொல்லியடி carousel: published decision stories, newest first.
            val homeDecisionStories = remember(homeLibraryStories) {
                homeLibraryStories.filter { com.tamixa.ui.isDecisionStory(it) }.sortedByDescending { it.id }
            }
            // Home கதை கேளு carousel: Tamixa's storyteller stories, newest first.
            val homeKathaiKeluStories = remember(homeLibraryStories) {
                homeLibraryStories.filter { com.tamixa.ui.isKathaiKeluStory(it) }.sortedByDescending { it.id }
            }
            val homeMoralStories = remember(homeLibraryStories) {
                homeLibraryStories.filterNot { com.tamixa.ui.isInteractivePracticeLibraryStory(it) }.sortedByDescending { it.id }
            }
            val prefLang = settingsState.languageCode.ifEmpty { TamixaConstants.DEFAULT_LANGUAGE }
            LaunchedEffect(prefLang) {
                storyViewModel.loadLibraryStories(prefLang)
                storyViewModel.loadRecentPlayback(TamixaConstants.RECENT_PLAYBACK_LIMIT, prefLang)
                storyViewModel.loadFavorites(prefLang)
                storyViewModel.loadRecommended(null, prefLang, TamixaConstants.RECOMMENDED_LIMIT)
            }
            LaunchedEffect(Unit) { storyViewModel.loadMyStories() }
            val recentPlayback = recentPlaybackWithStories.map { row ->
                com.tamixa.ui.screen.RecentPlaybackItem(
                    story = row.story,
                    positionSeconds = row.dto.positionSeconds,
                    storySource = row.dto.storySource,
                    progressFraction = row.progressFraction
                )
            }
            LaunchedEffect(Screen.Dashboard.route) {
                authViewModel.loadCurrentUser()
                subscriptionViewModel.loadSubscription()
                settingsViewModel.loadListeningStreak()
            }
            val timeBasedGreeting = remember {
                val hour = with(kotlinx.datetime.TimeZone.currentSystemDefault()) {
                    kotlinx.datetime.Clock.System.now().toLocalDateTime().hour
                }
                when { hour < 12 -> Strings.goodMorning(); hour < 17 -> Strings.goodAfternoon(); else -> Strings.goodEvening() }
            }
            val dashboardChildName = when (val u = currentUser) {
                is UiState.Success -> (u.data as? CurrentUser)?.displayNameOrFallback("")
                else -> null
            }?.takeIf { it.isNotBlank() }
            val rewardRepository: com.tamixa.game.rewards.TamixaRewardRepository = koinInject()
            val rewardBalance by rewardRepository.balance.collectAsState()
            LaunchedEffect(Unit) { rewardRepository.refresh() }
            // Thirukkural banner: today's kural from Daily Discovery, in the Today tab's Tamil / English choice.
            val dailyApi: com.tamixa.network.DailyContentApi = koinInject()
            val dailySettingsHome: com.tamixa.ui.screen.daily.DailyDiscoverySettings = koinInject()
            val dailyLangSetting by dailySettingsHome.language.collectAsState()
            val dailyVersion by dailySettingsHome.version.collectAsState()
            val kuralLang = dailyLangSetting ?: com.tamixa.ui.screen.daily.DailyDiscoverySettings.defaultLanguage(prefLang)
            var kuralItem by remember { mutableStateOf<com.tamixa.domain.DailyItem?>(null) }
            LaunchedEffect(dailyVersion) {
                // Fun & Learn off: no Thirukkural banner, so skip the network call on every Home visit.
                if (!com.tamixa.ui.FunAndLearnFeature.ENABLED) return@LaunchedEffect
                kuralItem = runCatching { dailyApi.today() }
                    .onFailure { println("Home: Thirukkural banner load failed (${it::class.simpleName})") }
                    .getOrNull()
                    ?.items
                    ?.firstOrNull { it.category == com.tamixa.domain.DailyCategories.THIRUKKURAL }
            }
            val homeKural = kuralItem?.let { item ->
                item.kural?.let { k ->
                    com.tamixa.ui.screen.HomeKural(
                        itemId = item.id,
                        number = k.number,
                        chapter = if (kuralLang == "ta") k.chapterNameTa else k.chapterNameEn,
                        line1 = k.line1,
                        line2 = k.line2,
                        meaning = if (kuralLang == "en") item.plain("translationEn") ?: item.text("meaning", "en")
                        else item.text("meaning", "ta"),
                        completed = item.completed,
                    )
                }
            }
            // Full library stories, so a slim home-row story can be swapped for its full copy (see openHomeStory).
            val curated by storyViewModel.libraryStories.collectAsState()
            val openFunAndLearn = { navController.navigate(Screen.ShortContent.route) }
            val showComingSoon = { appMessageNotifier.show(Strings.comingSoon(), tag = "home_coming_soon") }
            // "Do you know?" is Fun & Learn content: when the section is off, don't load it at all.
            val doYouKnowHome = if (com.tamixa.ui.FunAndLearnFeature.ENABLED) {
                com.tamixa.ui.screen.discovery.rememberDoYouKnowHome(
                    repository = koinInject(),
                    onOpen = { id -> navController.navigate(Screen.DoYouKnow.with(id)) },
                    onMyDiscoveries = { navController.navigate(Screen.MyDiscoveries.route) },
                )
            } else {
                null
            }
            DashboardScreen(
                greeting = timeBasedGreeting,
                childName = dashboardChildName,
                onStoryClick = { story -> navController.openHomeStory(story.id, story.parentId == 0L, curated, story) },
                featuredStories = homeFeaturedStories,
                learnStories = homeLearnStories,
                moralStories = homeMoralStories,
                rashomonStories = homeRashomonStories,
                decisionStories = homeDecisionStories,
                kathaiKeluStories = homeKathaiKeluStories,
                onNewStory = { navController.navigate(Screen.StoryGeneration.route) },
                onRefresh = {
                    storyViewModel.refreshDashboard(prefLang)
                    settingsViewModel.loadListeningStreak()
                },
                isRefreshing = dashboardRefreshing,
                onHomeDestination = { destination ->
                    when (destination) {
                        // Live in Fun & Learn → Today (Daily Discovery).
                        HomeDestination.Riddles, HomeDestination.TongueTwisters, HomeDestination.BrainTeasers,
                        HomeDestination.Proverbs, HomeDestination.DailyDiscovery,
                        HomeDestination.DailyChallenge,
                        -> openFunAndLearn()
                        HomeDestination.Activities -> navController.navigate(Screen.ActivitiesHome.route)
                        // Today's Thirukkural directly when it is loaded (same as the banner's Read), else Fun & Learn.
                        HomeDestination.Thirukkural ->
                            homeKural?.let { navController.navigate(Screen.DailyItem.withId(it.itemId)) } ?: openFunAndLearn()
                        HomeDestination.Tales -> navController.navigate(Screen.Library.withHub(Screen.Library.HUB_BROWSE))
                        // Home "Stories" tile: the story categories (Tales, POV, Play the story, Series, ...), not only Tales.
                        HomeDestination.StoryCategories ->
                            navController.navigate(Screen.Library.withHub(Screen.Library.HUB_CATEGORIES)) { launchSingleTop = true }
                        HomeDestination.Rhymes -> navController.navigate(Screen.RhymesLibrary.route)
                        // Curiosity Corner "See all": its tiles are Fun & Learn content (riddles, proverbs, ...).
                        HomeDestination.AllCategories -> openFunAndLearn()
                        // Learn with Tamixa = short stories where Tamixa teaches one small skill (e.g. a bank slip).
                        HomeDestination.LearnWithTamixa ->
                            navController.navigate(Screen.Library.withHub(Screen.Library.HUB_LEARN_WITH_TAMIXA))
                        HomeDestination.PlayTheStory ->
                            if (com.tamixa.ui.edu.InteractiveFeatures.PLAY_THE_STORY) {
                                navController.navigate(Screen.Library.withHub(Screen.Library.HUB_PLAY_THE_STORY))
                            } else {
                                navController.navigate(Screen.Library.withHub(Screen.Library.HUB_LEARN_WITH_TAMIXA))
                            }
                        HomeDestination.KathaiKelu -> navController.navigate(Screen.Library.withHub(Screen.Library.HUB_KATHAI_KELU))
                        HomeDestination.Rashomon ->
                            if (com.tamixa.ui.edu.InteractiveFeatures.PLAY_THE_STORY) {
                                navController.navigate(Screen.Library.withHub(Screen.Library.HUB_RASHOMON))
                            } else {
                                navController.navigate(Screen.Library.withHub(Screen.Library.HUB_LEARN_WITH_TAMIXA))
                            }
                        // POV = the interactive stories (choose a character, questions, activities).
                        HomeDestination.Pov -> navController.navigate(Screen.Library.withHub(Screen.Library.HUB_SIMULATOR))
                        HomeDestination.AllGames -> navController.navigate(Screen.AllGames.route)
                        HomeDestination.Tangram -> navController.navigate(Screen.TangramLevels.route)
                        HomeDestination.Abacus -> navController.navigate(Screen.AbacusHome.route)
                        HomeDestination.ListeningHistory -> navController.navigate(Screen.ListeningHistory.route)
                        // No content/screen exists yet: say so instead of doing nothing.
                        HomeDestination.DidYouKnow,
                        HomeDestination.Series,
                        HomeDestination.Notifications,
                        -> showComingSoon()
                        HomeDestination.OpenWorld -> navController.navigate(Screen.OpenWorld.route) { launchSingleTop = true }
                        HomeDestination.MyFamily -> navController.navigate(Screen.MyFamily.route) { launchSingleTop = true }
                        HomeDestination.StoryArena -> navController.navigate(Screen.StoryArena.route) { launchSingleTop = true }
                        // கற்போம் is switched off (SchoolClassesFeature); its buttons are hidden, so this only guards.
                        HomeDestination.SchoolClasses -> if (com.tamixa.ui.SchoolClassesFeature.ENABLED) {
                            navController.navigate(Screen.SchoolClasses.route) { launchSingleTop = true }
                        }
                        HomeDestination.Settings -> navController.navigate(Screen.Settings.route)
                    }
                },
                onNavigateToSearch = { navController.navigate(Screen.Search.route) },
                onNavigateToLibrary = { navController.navigate(Screen.Library.withHub()) },
                onNavigateToShortContent = openFunAndLearn,
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                recentPlayback = recentPlayback,
                apiBaseUrl = apiBaseUrl,
                listeningStreakDays = settingsState.listeningStreakDays,
                starsCount = rewardBalance?.stars,
                kural = homeKural,
                doYouKnow = doYouKnowHome?.slide,
                doYouKnowReview = doYouKnowHome?.review,
                onOpenKural = { id -> navController.navigate(Screen.DailyItem.withId(id)) },
            )
        }
        composable(
            route = Screen.Library.route,
            arguments = listOf(
                navArgument("hub") {
                    type = NavType.StringType
                    defaultValue = Screen.Library.HUB_CATEGORIES
                }
            )
        ) { libEntry ->
            val apiBaseUrl: String = koinInject(named("apiBaseUrl"))
            val appAnalyticsLib: AppAnalytics = koinInject()
            val storyApiLib: StoryApi = koinInject()
            val buildEnv: String = koinInject(named("tamixaBuildEnvironment"))
            val libraryPrepareScope = rememberCoroutineScope()
            var devDsgPrepareBusy by remember { mutableStateOf(false) }
            // The "Dev: prepare Digital Survival E2E seed" test button is hidden (user, 2026-11-27): it showed on story
            // lists in dev builds. Set back to `buildEnv == "dev"` to use it for E2E tests.
            val showDevDsgPrepare = false
            val hubArg = libEntry.arguments?.getString("hub") ?: Screen.Library.HUB_CATEGORIES
            val initialLibraryHub = when (hubArg) {
                Screen.Library.HUB_FUN -> com.tamixa.ui.screen.LibraryHubTab.FunCorner
                Screen.Library.HUB_LEARN, Screen.Library.HUB_LEARN_SAFETY -> com.tamixa.ui.screen.LibraryHubTab.LearnSafety
                Screen.Library.HUB_SIMULATOR -> com.tamixa.ui.screen.LibraryHubTab.Interactive
                Screen.Library.HUB_LEARN_WITH_TAMIXA -> com.tamixa.ui.screen.LibraryHubTab.LearnWithTamixa
                Screen.Library.HUB_PLAY_THE_STORY -> com.tamixa.ui.screen.LibraryHubTab.PlayTheStory
                Screen.Library.HUB_RASHOMON -> com.tamixa.ui.screen.LibraryHubTab.Rashomon
                Screen.Library.HUB_THIRAIYATTAM -> com.tamixa.ui.screen.LibraryHubTab.Thiraiyattam
                Screen.Library.HUB_KATHAI_KELU -> com.tamixa.ui.screen.LibraryHubTab.KathaiKelu
                Screen.Library.HUB_SERIES -> com.tamixa.ui.screen.LibraryHubTab.Series
                else -> com.tamixa.ui.screen.LibraryHubTab.Browse
            }
            val prefLangLib = settingsState.languageCode.ifEmpty { TamixaConstants.DEFAULT_LANGUAGE }
            LaunchedEffect(prefLangLib) { storyViewModel.loadLibraryScreen(prefLangLib) }
            val libraryLoading by storyViewModel.libraryLoading.collectAsState()
            val libraryError by storyViewModel.libraryError.collectAsState()
            val libraryAgeBand by storyViewModel.ageBand.collectAsState()
            // Reading this state recomposes the screen when the age filter changes (allStories() is not a flow).
            val libraryStoriesForBand by storyViewModel.libraryStories.collectAsState()
            val goHomeFromLibrary = { navController.navigate(Screen.Dashboard.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } }
            // Category screen → back to the category picker (pop when it is right below, else replace this screen).
            // A story list goes back to where it was opened from (கதைக்களம்); with nothing below it, to கதைக்களம்.
            val backToLibraryCategories: () -> Unit = {
                if (!navController.popBackStack()) navController.navigate(Screen.StoryArena.route)
            }
            if (hubArg == Screen.Library.HUB_CATEGORIES) {
                // வகைகள் (the category grid) was removed at the user's request (2026-11-27). Since 2026-12-01 the
                // bottom-bar Stories tab and any "library" link open the Tamixa studio (your voice, your avatar, make a
                // story, stories you made); the poster wall of every story opens from the Tamixa face.
                LaunchedEffect(Unit) {
                    navController.navigate(Screen.CreatorHub.route) { popUpTo(Screen.Library.route) { inclusive = true } }
                }
                return@composable
            }
            LibraryScreen(
                onBack = backToLibraryCategories,
                initialHubTab = initialLibraryHub,
                cachedStories = libraryStoriesForBand.let { storyViewModel.allStories() },
                loading = libraryLoading,
                loadError = libraryError,
                onRetry = { storyViewModel.loadLibraryScreen(prefLangLib) },
                onGenerateStory = { navController.navigate(Screen.StoryGeneration.route) },
                onStoryClick = { story -> navController.openStory(story) },
                onNavigateToHome = goHomeFromLibrary,
                onNavigateToLibrary = backToLibraryCategories,
                onNavigateToShortContent = { navController.navigate(Screen.ShortContent.route) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                apiBaseUrl = apiBaseUrl,
                onHubTabChange = { tab ->
                    appAnalyticsLib.trackLibraryHub(tab.toAnalyticsHubKey())
                },
                showDevDigitalSurvivalPrepare = showDevDsgPrepare,
                devDigitalSurvivalPrepareBusy = devDsgPrepareBusy,
                onPrepareDevDigitalSurvivalSeed =
                    if (showDevDsgPrepare) {
                        {
                            libraryPrepareScope.launch {
                                devDsgPrepareBusy = true
                                val r = storyApiLib.prepareDigitalSurvivalDevE2eSeed()
                                devDsgPrepareBusy = false
                                if (r.success) {
                                    appMessageNotifier.show(r.message, tag = "dev_dsg_seed")
                                    storyViewModel.loadLibraryScreen(prefLangLib)
                                } else {
                                    appMessageNotifier.show("DSG seed failed: ${r.message}", tag = "dev_dsg_seed")
                                }
                            }
                        }
                    } else {
                        null
                    },
                onNavigateToCrisisHelp = {
                    navController.navigate(Screen.CrisisHelp.route(Screen.CrisisHelp.FROM_LIB_SIM))
                },
                ageBand = libraryAgeBand,
                onAgeBandChange = { storyViewModel.setAgeBand(it) },
            )
        }
        composable(Screen.RhymesLibrary.route) {
            if (!com.tamixa.ui.FunAndLearnFeature.ENABLED) { LaunchedEffect(Unit) { navController.popBackStack() }; return@composable }
            val rhymeApi: com.tamixa.network.RhymeApi = koinInject()
            val apiBaseUrl: String = koinInject(named("apiBaseUrl"))
            com.tamixa.ui.screen.rhyme.RhymesLibraryScreen(
                rhymeApi = rhymeApi,
                apiBaseUrl = apiBaseUrl,
                preferredLanguage = com.tamixa.ui.strings.Strings.languageCode,
                onBack = { navController.popBackStack() },
                onOpenRhyme = { id -> navController.navigate(Screen.RhymePlayer.withId(id)) },
                onPlayRhyme = { id -> navController.navigate(Screen.RhymeCatcherSession.withId(id)) },
                onOpenCatcher = { navController.navigate(Screen.RhymeCatcher.route) },
                onNavigateToHome = { navController.navigate(Screen.Dashboard.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToLibrary = { navController.navigate(Screen.Library.withHub()) { popUpTo(Screen.Library.route) { inclusive = true } } },
                onNavigateToShortContent = { navController.navigate(Screen.ShortContent.route) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
            )
        }
        composable(
            Screen.RhymePlayer.route,
            arguments = listOf(navArgument("rhymeId") { type = NavType.LongType }),
        ) { entry ->
            if (!com.tamixa.ui.FunAndLearnFeature.ENABLED) { LaunchedEffect(Unit) { navController.popBackStack() }; return@composable }
            val rhymeApi: com.tamixa.network.RhymeApi = koinInject()
            val voiceApi: com.tamixa.network.VoiceApi = koinInject()
            val apiBaseUrl: String = koinInject(named("apiBaseUrl"))
            com.tamixa.ui.screen.rhyme.RhymePlayerScreen(
                rhymeId = entry.arguments?.getLong("rhymeId") ?: 0L,
                rhymeApi = rhymeApi,
                voiceApi = voiceApi,
                apiBaseUrl = apiBaseUrl,
                onBack = { navController.popBackStack() },
            )
        }
        composable(Screen.RhymeCatcher.route) {
            if (!com.tamixa.ui.FunAndLearnFeature.ENABLED) { LaunchedEffect(Unit) { navController.popBackStack() }; return@composable }
            val rhymeApi: com.tamixa.network.RhymeApi = koinInject()
            val apiBaseUrl: String = koinInject(named("apiBaseUrl"))
            val catcherProgress: com.tamixa.game.rhymecatcher.RhymeCatcherProgressStore = koinInject()
            com.tamixa.ui.screen.rhyme.catcher.RhymesCatcherHomeScreen(
                rhymeApi = rhymeApi,
                apiBaseUrl = apiBaseUrl,
                progressStore = catcherProgress,
                rewards = koinInject(),
                preferredLanguage = com.tamixa.ui.strings.Strings.languageCode,
                onBack = { navController.popBackStack() },
                onOpenRhyme = { id -> navController.navigate(Screen.RhymeCatcherSession.withId(id)) },
            )
        }
        composable(
            Screen.RhymeCatcherSession.route,
            arguments = listOf(navArgument("rhymeId") { type = NavType.LongType }),
        ) { entry ->
            if (!com.tamixa.ui.FunAndLearnFeature.ENABLED) { LaunchedEffect(Unit) { navController.popBackStack() }; return@composable }
            val rhymeApi: com.tamixa.network.RhymeApi = koinInject()
            val apiBaseUrl: String = koinInject(named("apiBaseUrl"))
            val catcherProgress: com.tamixa.game.rhymecatcher.RhymeCatcherProgressStore = koinInject()
            com.tamixa.ui.screen.rhyme.catcher.RhymeCatcherSessionScreen(
                rhymeId = entry.arguments?.getLong("rhymeId") ?: 0L,
                rhymeApi = rhymeApi,
                apiBaseUrl = apiBaseUrl,
                progressStore = catcherProgress,
                rewards = koinInject(),
                onBack = { navController.popBackStack() },
                onChooseAnother = { navController.popBackStack(Screen.RhymeCatcher.route, inclusive = false) },
                onBackToRhymes = { navController.popBackStack(Screen.RhymesLibrary.route, inclusive = false) },
            )
        }
        composable(Screen.WordDetective.route) {
            val apiBaseUrl: String = koinInject(named("apiBaseUrl"))
            com.tamixa.ui.screen.worddetective.WordDetectiveHomeScreen(
                progressStore = koinInject(),
                rewards = koinInject(),
                rewardsApi = koinInject(),
                detectiveApi = koinInject(),
                apiBaseUrl = apiBaseUrl,
                onBack = { navController.popBackStack() },
                onPlay = { lang, mode, category, level ->
                    navController.navigate(Screen.WordDetectiveGame.with(lang.code, mode.name, category, level))
                },
            )
        }
        composable(
            Screen.WordDetectiveGame.route,
            arguments = listOf(
                navArgument("lang") { type = NavType.StringType },
                navArgument("mode") { type = NavType.StringType },
                navArgument("category") { type = NavType.StringType },
                navArgument("level") { type = NavType.IntType },
            ),
        ) { entry ->
            val apiBaseUrl: String = koinInject(named("apiBaseUrl"))
            val lang = com.tamixa.game.worddetective.DetectiveLanguage.fromCode(entry.arguments?.getString("lang"))
                ?: com.tamixa.game.worddetective.DetectiveLanguage.English
            val mode = com.tamixa.game.worddetective.DetectiveMode.entries.firstOrNull { it.name == entry.arguments?.getString("mode") }
                ?: com.tamixa.game.worddetective.DetectiveMode.WordHunter
            val category = entry.arguments?.getString("category").orEmpty()
            val level = (entry.arguments?.getInt("level") ?: 1).coerceIn(1, com.tamixa.game.worddetective.DetectiveLevels.COUNT)
            com.tamixa.ui.screen.worddetective.WordDetectiveGameScreen(
                language = lang,
                mode = mode,
                categoryId = category,
                level = level,
                progressStore = koinInject(),
                rewards = koinInject(),
                detectiveApi = koinInject(),
                apiBaseUrl = apiBaseUrl,
                onBack = { navController.popBackStack() },
                // Next level replaces this one so Back still returns to the Word Detective home.
                onPlayLevel = { next ->
                    navController.navigate(Screen.WordDetectiveGame.with(lang.code, mode.name, category, next)) {
                        popUpTo(Screen.WordDetective.route)
                    }
                },
                onChooseCategory = { navController.popBackStack(Screen.WordDetective.route, inclusive = false) },
                onBackToGames = { navController.popBackStack(Screen.ShortContent.route, inclusive = false) },
            )
        }
        composable(Screen.MemoryMatchLevels.route) {
            val memoryProgress: com.tamixa.game.memory.MemoryProgressStore = koinInject()
            com.tamixa.ui.screen.memory.MemoryLevelSelectScreen(
                progressStore = memoryProgress,
                onBack = { navController.popBackStack() },
                onOpenLevel = { level -> navController.navigate(Screen.MemoryMatchGame.withLevel(level)) },
            )
        }
        composable(
            Screen.MemoryMatchGame.route,
            arguments = listOf(navArgument("level") { type = NavType.IntType }),
        ) { entry ->
            val memoryProgress: com.tamixa.game.memory.MemoryProgressStore = koinInject()
            val levelNumber = (entry.arguments?.getInt("level") ?: 1).coerceIn(1, com.tamixa.game.memory.MemoryLevels.count)
            com.tamixa.ui.screen.memory.MemoryGameScreen(
                levelNumber = levelNumber,
                progressStore = memoryProgress,
                rewards = koinInject(),
                onBack = { navController.popBackStack() },
                // Next level replaces this one so Back still returns to the level grid.
                onOpenLevel = { next ->
                    navController.navigate(Screen.MemoryMatchGame.withLevel(next)) {
                        popUpTo(Screen.MemoryMatchLevels.route)
                    }
                },
                onShowLevels = { navController.popBackStack(Screen.MemoryMatchLevels.route, inclusive = false) },
            )
        }
        activitiesGraph(navController)
        discoveryGraph(navController)
        notesGraph(navController)
        familyGraph(navController)
        storyArenaGraph(navController)
        composable(Screen.AbacusHome.route) {
            val store: com.tamixa.game.abacus.AbacusProgressStore = koinInject()
            com.tamixa.ui.screen.abacus.AbacusHomeScreen(
                store = store,
                actions = com.tamixa.ui.screen.abacus.AbacusHomeActions(
                    onBack = { navController.popBackStack() },
                    onOpenLevel = { level -> navController.openAbacusLevel(store, level) },
                    onLearn = { navController.navigate(Screen.AbacusLearn.route) },
                    onLevels = { navController.navigate(Screen.AbacusLevels.route) },
                    onModes = { navController.navigate(Screen.AbacusModes.route) },
                    onStartMode = { kind -> navController.navigate(Screen.AbacusPlay.with(kind.key, "0")) },
                    onDaily = { navController.navigate(Screen.AbacusDaily.route) },
                    onProgress = { navController.navigate(Screen.AbacusProgress.route) },
                    onHowToPlay = { navController.navigate(Screen.AbacusHowTo.route) },
                    onSettings = { navController.navigate(Screen.AbacusSettings.route) },
                ),
            )
        }
        composable(Screen.AbacusHowTo.route) {
            com.tamixa.ui.screen.abacus.AbacusHowToPlayScreen(
                onBack = { navController.popBackStack() },
                onLearn = { navController.navigate(Screen.AbacusLearn.route) },
            )
        }
        composable(Screen.AbacusLearn.route) {
            com.tamixa.ui.screen.abacus.AbacusLearnScreen(
                store = koinInject(),
                onBack = { navController.popBackStack() },
                onOpenTutorial = { id -> navController.navigate(Screen.AbacusTutorial.with(id)) },
            )
        }
        composable(
            Screen.AbacusTutorial.route,
            arguments = listOf(navArgument("topic") { type = NavType.StringType }, navArgument("next") { type = NavType.IntType }),
        ) { entry ->
            val store: com.tamixa.game.abacus.AbacusProgressStore = koinInject()
            val topic = entry.arguments?.getString("topic")?.takeIf { it in com.tamixa.game.abacus.AbacusTutorials.all }
                ?: com.tamixa.game.abacus.AbacusTutorials.BASICS
            val next = (entry.arguments?.getInt("next") ?: 0).takeIf { it in 1..com.tamixa.game.abacus.AbacusLevels.COUNT }
            com.tamixa.ui.screen.abacus.AbacusTutorialScreen(
                store = store,
                tutorialId = topic,
                nextLevel = next,
                onBack = { navController.popBackStack() },
                onDone = {
                    // Straight on to the level (or the next lesson it needs); the lesson leaves the back stack.
                    if (next != null) navController.openAbacusLevel(store, next, replaceCurrent = true)
                    else navController.popBackStack()
                },
            )
        }
        composable(Screen.AbacusLevels.route) {
            val store: com.tamixa.game.abacus.AbacusProgressStore = koinInject()
            com.tamixa.ui.screen.abacus.AbacusLevelsScreen(
                store = store,
                onBack = { navController.popBackStack() },
                onOpenLevel = { level -> navController.openAbacusLevel(store, level) },
            )
        }
        composable(Screen.AbacusModes.route) {
            com.tamixa.ui.screen.abacus.AbacusModesScreen(
                store = koinInject(),
                onBack = { navController.popBackStack() },
                onStartTimeAttack = { navController.navigate(Screen.AbacusPlay.with("time-attack", "0")) },
                onStartAccuracy = { d, timed -> navController.navigate(Screen.AbacusPlay.with("accuracy", "${d.key}-${if (timed) 1 else 0}")) },
                onStartEndless = { navController.navigate(Screen.AbacusPlay.with("endless", "0")) },
                onDaily = { navController.navigate(Screen.AbacusDaily.route) },
            )
        }
        composable(Screen.AbacusDaily.route) {
            com.tamixa.ui.screen.abacus.AbacusDailyScreen(
                store = koinInject(),
                onBack = { navController.popBackStack() },
                onPlay = { practice -> navController.navigate(Screen.AbacusPlay.with("daily", if (practice) "practice" else "official")) },
            )
        }
        composable(Screen.AbacusProgress.route) {
            com.tamixa.ui.screen.abacus.AbacusProgressScreen(store = koinInject(), onBack = { navController.popBackStack() })
        }
        composable(Screen.AbacusSettings.route) {
            com.tamixa.ui.screen.abacus.AbacusSettingsScreen(store = koinInject(), onBack = { navController.popBackStack() })
        }
        composable(
            Screen.AbacusPlay.route,
            arguments = listOf(navArgument("mode") { type = NavType.StringType }, navArgument("arg") { type = NavType.StringType }),
        ) { entry ->
            val store: com.tamixa.game.abacus.AbacusProgressStore = koinInject()
            val mode = entry.arguments?.getString("mode").orEmpty()
            val arg = entry.arguments?.getString("arg").orEmpty()
            val setup = com.tamixa.ui.screen.abacus.AbacusSetup.parse(mode, arg)
            // Each play is its own entry: a replay or the next level replaces this one, so Back leads to the menu.
            com.tamixa.ui.screen.abacus.AbacusPlayScreen(
                store = store,
                rewards = koinInject(),
                setup = setup,
                onExit = { navController.popBackStack() },
                onOpenLevel = { level -> navController.openAbacusLevel(store, level, replaceCurrent = true) },
                onReplay = {
                    val (m, a) = com.tamixa.ui.screen.abacus.AbacusSetup.route(setup)
                    navController.navigate(Screen.AbacusPlay.with(m, a)) { popUpTo(Screen.AbacusPlay.route) { inclusive = true } }
                },
            )
        }
        composable(Screen.TangramLevels.route) {
            val tangramProgress: com.tamixa.game.tangram.TangramProgressStore = koinInject()
            com.tamixa.ui.screen.tangram.TangramLevelSelectScreen(
                progressStore = tangramProgress,
                onBack = { navController.popBackStack() },
                onOpenLevel = { level -> navController.navigate(Screen.TangramGame.withLevel(level)) },
            )
        }
        composable(
            Screen.TangramGame.route,
            arguments = listOf(navArgument("level") { type = NavType.IntType }),
        ) { entry ->
            val tangramProgress: com.tamixa.game.tangram.TangramProgressStore = koinInject()
            val levelNumber = entry.arguments?.getInt("level") ?: 1
            com.tamixa.ui.screen.tangram.TangramGameScreen(
                levelNumber = levelNumber,
                progressStore = tangramProgress,
                rewards = koinInject(),
                onBack = { navController.popBackStack() },
                // Next level replaces this one so Back still returns to the level grid.
                onOpenLevel = { next ->
                    navController.navigate(Screen.TangramGame.withLevel(next)) {
                        popUpTo(Screen.TangramLevels.route)
                    }
                },
                onShowLevels = { navController.popBackStack(Screen.TangramLevels.route, inclusive = false) },
            )
        }
        composable(Screen.Profile.route) {
            val storyApi: StoryApi = koinInject()
            val authApi: AuthApi = koinInject()
            val preferencesPort: PreferencesPort = koinInject()
            val profilePrefsScope = rememberCoroutineScope()
            LaunchedEffect(Unit) {
                authViewModel.loadCurrentUser()
                storyViewModel.loadMyStories()
            }
            val myStories by storyViewModel.myStories.collectAsState()
            val lifeSkillRefreshVersion by storyViewModel.lifeSkillCountersRefreshVersion.collectAsState()
            val educationChildId = remember(myStories) { storyViewModel.firstEducationChildId() }
            var profileChildren by remember { mutableStateOf<List<com.tamixa.network.ProfileChildJson>>(emptyList()) }
            LaunchedEffect(myStories) {
                profileChildren = authApi.getProfile()?.children.orEmpty()
            }
            val lifeSkillChildOptions = remember(profileChildren, educationChildId) {
                when {
                    profileChildren.isNotEmpty() -> profileChildren.map { it.id to it.name }
                    educationChildId != null && educationChildId > 0L ->
                        listOf(educationChildId to com.tamixa.ui.strings.Strings.lifeSkillPracticeUnnamedChild())
                    else -> emptyList()
                }
            }
            var selectedLifeSkillChildId by remember { mutableStateOf<Long?>(null) }
            LaunchedEffect(lifeSkillChildOptions) {
                if (lifeSkillChildOptions.isEmpty()) {
                    selectedLifeSkillChildId = null
                    return@LaunchedEffect
                }
                val currentValid =
                    selectedLifeSkillChildId?.let { id -> lifeSkillChildOptions.any { it.first == id } } == true
                if (currentValid) return@LaunchedEffect
                val preferred = preferencesPort.getLifeSkillPreferredChildId()
                val preferredValid =
                    preferred != null && lifeSkillChildOptions.any { it.first == preferred }
                selectedLifeSkillChildId =
                    if (preferredValid) preferred else lifeSkillChildOptions.first().first
            }
            var lifeSkillCounters by remember { mutableStateOf<com.tamixa.network.LifeSkillCountersResponseDto?>(null) }
            var lifeSkillCountersLoading by remember { mutableStateOf(false) }
            LaunchedEffect(selectedLifeSkillChildId, lifeSkillRefreshVersion) {
                lifeSkillCounters = null
                val cid = selectedLifeSkillChildId ?: return@LaunchedEffect
                if (cid <= 0L) return@LaunchedEffect
                lifeSkillCountersLoading = true
                try {
                    lifeSkillCounters = storyApi.getLifeSkillCounters(cid)
                } finally {
                    lifeSkillCountersLoading = false
                }
            }
            ProfileScreen(
                userState = currentUser,
                onRetryLoadUser = { authViewModel.loadCurrentUser() },
                onUpdateProfile = { nickname, displayName -> authViewModel.updateProfile(nickname, displayName) },
                onNavigateToMyVoiceAndAvatar = { navController.navigate(Screen.MyVoiceAndAvatar.route) },
                onNavigateToVoiceUpload = { navController.navigate(Screen.VoiceUpload.route) },
                onNavigateToAvatarUpload = { navController.navigate(Screen.AvatarUpload.route) },
                onNavigateToFavorites = { navController.navigate(Screen.Favorites.route) },
                onNavigateToListeningHistory = { navController.navigate(Screen.ListeningHistory.route) },
                onNavigateToShortContent = { navController.navigate(Screen.ShortContent.route) },
                onNavigateToSendStory = { navController.navigate(Screen.StoryGeneration.route) },
                onNavigateToAchievements = { navController.navigate(Screen.Achievements.route) },
                onNavigateToSubscription = { navController.navigate(Screen.Subscription.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                onNavigateToHome = { navController.navigate(Screen.Dashboard.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToLibrary = { navController.navigate(Screen.Library.withHub()) },
                educationChildId = educationChildId,
                lifeSkillCounters = lifeSkillCounters,
                lifeSkillCountersLoading = lifeSkillCountersLoading,
                lifeSkillChildOptions = lifeSkillChildOptions,
                selectedLifeSkillChildId = selectedLifeSkillChildId,
                onLifeSkillChildChange = { id ->
                    selectedLifeSkillChildId = id
                    profilePrefsScope.launch {
                        preferencesPort.setLifeSkillPreferredChildId(id)
                    }
                },
                onNavigateToReadingLevel = {
                    educationChildId?.let { cid ->
                        navController.navigate(Screen.ReadingLevel.withId(cid))
                    }
                },
                onNavigateToReadingStreak = {
                    educationChildId?.let { cid ->
                        navController.navigate(Screen.Streak.withId(cid))
                    }
                },
                onNavigateToVocabulary = {
                    educationChildId?.let { cid ->
                        navController.navigate(Screen.Vocabulary.withId(cid))
                    }
                },
                onNavigateToClassroom = {
                    educationChildId?.let { cid ->
                        navController.navigate(Screen.Classroom.withId(cid))
                    }
                },
                onNavigateToLifeReadiness = { navController.navigate(Screen.LifeReadiness.route) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.LifeReadiness.route) {
            val storyApiLr: StoryApi = koinInject()
            val authApiLr: AuthApi = koinInject()
            val preferencesPortLr: PreferencesPort = koinInject()
            val profilePrefsScopeLr = rememberCoroutineScope()
            val appAnalyticsLr: AppAnalytics = koinInject()
            LaunchedEffect(Unit) {
                authViewModel.loadCurrentUser()
                storyViewModel.loadMyStories()
                appAnalyticsLr.trackScreenView("life_readiness")
            }
            val myStoriesLr by storyViewModel.myStories.collectAsState()
            val lifeSkillRefreshVersionLr by storyViewModel.lifeSkillCountersRefreshVersion.collectAsState()
            val educationChildIdLr = remember(myStoriesLr) { storyViewModel.firstEducationChildId() }
            var profileChildrenLr by remember { mutableStateOf<List<com.tamixa.network.ProfileChildJson>>(emptyList()) }
            LaunchedEffect(myStoriesLr) {
                profileChildrenLr = authApiLr.getProfile()?.children.orEmpty()
            }
            val lifeSkillChildOptionsLr = remember(profileChildrenLr, educationChildIdLr) {
                when {
                    profileChildrenLr.isNotEmpty() -> profileChildrenLr.map { it.id to it.name }
                    educationChildIdLr != null && educationChildIdLr > 0L ->
                        listOf(educationChildIdLr to com.tamixa.ui.strings.Strings.lifeSkillPracticeUnnamedChild())
                    else -> emptyList()
                }
            }
            var selectedLifeSkillChildIdLr by remember { mutableStateOf<Long?>(null) }
            LaunchedEffect(lifeSkillChildOptionsLr) {
                if (lifeSkillChildOptionsLr.isEmpty()) {
                    selectedLifeSkillChildIdLr = null
                    return@LaunchedEffect
                }
                val currentValid =
                    selectedLifeSkillChildIdLr?.let { id -> lifeSkillChildOptionsLr.any { it.first == id } } == true
                if (currentValid) return@LaunchedEffect
                val preferred = preferencesPortLr.getLifeSkillPreferredChildId()
                val preferredValid =
                    preferred != null && lifeSkillChildOptionsLr.any { it.first == preferred }
                selectedLifeSkillChildIdLr =
                    if (preferredValid) preferred else lifeSkillChildOptionsLr.first().first
            }
            var lifeSkillCountersLr by remember { mutableStateOf<com.tamixa.network.LifeSkillCountersResponseDto?>(null) }
            var lifeSkillCountersLoadingLr by remember { mutableStateOf(false) }
            LaunchedEffect(selectedLifeSkillChildIdLr, lifeSkillRefreshVersionLr) {
                lifeSkillCountersLr = null
                val cid = selectedLifeSkillChildIdLr ?: return@LaunchedEffect
                if (cid <= 0L) return@LaunchedEffect
                lifeSkillCountersLoadingLr = true
                try {
                    lifeSkillCountersLr = storyApiLr.getLifeSkillCounters(cid)
                } finally {
                    lifeSkillCountersLoadingLr = false
                }
            }
            LifeReadinessScreen(
                counters = lifeSkillCountersLr,
                countersLoading = lifeSkillCountersLoadingLr,
                lifeSkillChildOptions = lifeSkillChildOptionsLr,
                selectedLifeSkillChildId = selectedLifeSkillChildIdLr,
                onLifeSkillChildChange = { id ->
                    selectedLifeSkillChildIdLr = id
                    profilePrefsScopeLr.launch {
                        preferencesPortLr.setLifeSkillPreferredChildId(id)
                    }
                },
                onBack = { navController.popBackStack() },
                onNavigateToHome = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Dashboard.route) { inclusive = true }
                    }
                },
                onNavigateToLibrary = { navController.navigate(Screen.Library.withHub()) },
                onNavigateToShortContent = { navController.navigate(Screen.ShortContent.route) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                onNavigateToLibraryHub = { hub ->
                    navController.navigate(Screen.Library.withHub(hub)) {
                        launchSingleTop = true
                    }
                },
            )
        }
        /** Deep-link / legacy alias: same destination as [Screen.StorySelection]. */
        composable(Screen.Categories.route) {
            LaunchedEffect(Unit) {
                navController.navigate(Screen.StorySelection.route) {
                    popUpTo(Screen.Categories.route) { inclusive = true }
                }
            }
            Box(Modifier.fillMaxSize())
        }
        composable(Screen.Search.route) {
            val apiBaseUrl: String = koinInject(named("apiBaseUrl"))
            val appAnalytics: AppAnalytics = koinInject()
            val prefLang = settingsState.languageCode.ifEmpty { TamixaConstants.DEFAULT_LANGUAGE }
            LaunchedEffect(prefLang) { storyViewModel.loadFavorites(prefLang) }
            val searchResults by storyViewModel.searchResults.collectAsState()
            val searchLoading by storyViewModel.searchLoading.collectAsState()
            val searchError by storyViewModel.searchError.collectAsState()
            val favorites by storyViewModel.favorites.collectAsState()
            val favoriteIds = favorites.map { it.id }.toSet()
            var searchQuery by remember { mutableStateOf("") }
            LaunchedEffect(Unit) { appAnalytics.trackScreenView("search") }
            LaunchedEffect(searchQuery) {
                if (searchQuery.length >= 2) storyViewModel.searchStories(searchQuery, prefLang)
                else storyViewModel.searchStories("", prefLang)
            }
            SearchScreen(
                searchResults = searchResults,
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                onSearch = {
                    storyViewModel.searchStories(it, prefLang)
                    if (it.isNotBlank()) appAnalytics.trackSearch(it.length)
                },
                onBack = { navController.popBackStack() },
                onStoryClick = { storyId, storySource ->
                    navController.navigate(Screen.AudioPlayer.withId(storyId, storySource))
                },
                apiBaseUrl = apiBaseUrl,
                favoriteStoryIds = favoriteIds,
                onFavoriteToggle = { storyId, storySource, add ->
                    if (add) {
                        storyViewModel.addFavorite(storyId, storySource)
                        appAnalytics.trackFavoriteAdd(storyId, storySource)
                    } else {
                        storyViewModel.removeFavorite(storyId)
                    }
                },
                searchLoading = searchLoading,
                searchError = searchError,
                onRetry = { storyViewModel.searchStories(searchQuery, prefLang) }
            )
        }
        composable(Screen.Achievements.route) {
            val achievementApi: com.tamixa.network.AchievementApi = koinInject()
            val scope = rememberCoroutineScope()
            var achievements by remember { mutableStateOf<List<com.tamixa.network.AchievementDto>?>(null) }
            var achievementsLoading by remember { mutableStateOf(true) }
            var achievementsError by remember { mutableStateOf<String?>(null) }
            fun loadAchievements() {
                scope.launch {
                    achievementsLoading = true
                    achievementsError = null
                    try {
                        achievements = achievementApi.getMe()
                    } catch (e: Throwable) {
                        achievementsError = com.tamixa.ui.strings.UiStrings.couldNotLoad()
                    }
                    achievementsLoading = false
                }
            }
            LaunchedEffect(Unit) { loadAchievements() }
            AchievementsScreen(
                achievements = achievements,
                loading = achievementsLoading,
                loadError = achievementsError,
                onRetry = { loadAchievements() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.ListeningHistory.route) {
            val prefLang = settingsState.languageCode.ifEmpty { TamixaConstants.DEFAULT_LANGUAGE }
            ListeningHistoryScreen(
                storyViewModel = storyViewModel,
                languageCode = prefLang,
                onBack = { navController.popBackStack() },
                onStoryClick = { storyId, source -> navController.navigate(Screen.AudioPlayer.withId(storyId, source)) }
            )
        }
        composable(Screen.Favorites.route) {
            val apiBaseUrl: String = koinInject(named("apiBaseUrl"))
            val appAnalytics: AppAnalytics = koinInject()
            val prefLang = settingsState.languageCode.ifEmpty { TamixaConstants.DEFAULT_LANGUAGE }
            LaunchedEffect(Unit) { appAnalytics.trackScreenView("favorites") }
            FavoritesScreen(
                storyViewModel = storyViewModel,
                onBack = { navController.navigate(Screen.Dashboard.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onStoryClick = { story -> navController.openStory(story) },
                languageCode = prefLang,
                apiBaseUrl = apiBaseUrl,
                onFavoriteRemoved = { id, source -> appAnalytics.trackFavoriteRemove(id, source) },
                onNavigateToLibrary = { navController.navigate(Screen.Library.withHub()) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) { launchSingleTop = true } },
            )
        }
        composable(
            Screen.DailyItem.route,
            arguments = listOf(navArgument("itemId") { type = NavType.LongType }),
        ) { entry ->
            if (!com.tamixa.ui.FunAndLearnFeature.ENABLED) { LaunchedEffect(Unit) { navController.popBackStack() }; return@composable }
            val prefLang = settingsState.languageCode.ifEmpty { TamixaConstants.DEFAULT_LANGUAGE }
            val apiBaseUrl: String = koinInject(named("apiBaseUrl"))
            val dailyAnalytics: AppAnalytics = koinInject()
            val storyBand by storyViewModel.ageBand.collectAsState()
            com.tamixa.ui.screen.daily.DailyItemScreen(
                itemId = entry.arguments?.getLong("itemId") ?: 0L,
                api = koinInject(),
                settings = koinInject(),
                rewards = koinInject(),
                apiBaseUrl = apiBaseUrl,
                appLanguage = prefLang,
                storyAgeBand = storyBand,
                onTrack = { action, category, language -> dailyAnalytics.trackDaily(action, category, language) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Screen.ShortContent.route) {
            if (!com.tamixa.ui.FunAndLearnFeature.ENABLED) { LaunchedEffect(Unit) { navController.popBackStack() }; return@composable }
            val prefLang = settingsState.languageCode.ifEmpty { TamixaConstants.DEFAULT_LANGUAGE }
            ShortContentScreen(
                shortContentViewModel = shortContentViewModel,
                onBack = { navController.popBackStack() },
                languageCode = prefLang,
                onNavigateToHome = { navController.navigate(Screen.Dashboard.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToLibrary = { navController.navigate(Screen.Library.withHub()) },
                onNavigateToShortContent = { },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                todayLabel = com.tamixa.ui.strings.DailyStrings(if (prefLang == "ta") "ta" else "en").tab(),
                todayContent = { modifier ->
                    val dailySettings: com.tamixa.ui.screen.daily.DailyDiscoverySettings = koinInject()
                    val dailyAnalytics: AppAnalytics = koinInject()
                    val storyBand by storyViewModel.ageBand.collectAsState()
                    com.tamixa.ui.screen.daily.DailyDiscoveryContent(
                        api = koinInject(),
                        settings = dailySettings,
                        appLanguage = prefLang,
                        storyAgeBand = storyBand,
                        onOpenItem = { id -> navController.navigate(Screen.DailyItem.withId(id)) },
                        onTrack = { action, category, language -> dailyAnalytics.trackDaily(action, category, language) },
                        modifier = modifier,
                    )
                },
                gamesContent = { modifier ->
                    com.tamixa.ui.screen.puzzle.PuzzleGameCards(
                        memoryProgressStore = koinInject(),
                        tangramProgressStore = koinInject(),
                        wordDetectiveProgressStore = koinInject(),
                        abacusProgressStore = koinInject(),
                        onOpenAbacus = { navController.navigate(Screen.AbacusHome.route) },
                        onOpenMemoryMatch = { navController.navigate(Screen.MemoryMatchLevels.route) },
                        onOpenTangram = { navController.navigate(Screen.TangramLevels.route) },
                        onOpenWordDetective = { navController.navigate(Screen.WordDetective.route) },
                        modifier = modifier,
                    )
                },
            )
        }
        composable(Screen.OpenWorld.route) {
            com.tamixa.ui.screen.OpenWorldComingSoonScreen(
                onBack = { navController.popBackStack() },
                onPlayStory = { navController.navigate(Screen.Library.withHub(Screen.Library.HUB_SIMULATOR)) },
            )
        }
        composable(Screen.SchoolClasses.route) {
            com.tamixa.ui.screen.school.SchoolClassesScreen(
                onBack = { navController.popBackStack() },
                onOpenClass = { grade -> navController.navigate(Screen.SchoolClass.withGrade(grade)) },
            )
        }
        composable(
            Screen.SchoolClass.route,
            arguments = listOf(navArgument("grade") { type = NavType.IntType }),
        ) { entry ->
            val grade = (entry.arguments?.getInt("grade") ?: com.tamixa.ui.screen.school.SCHOOL_MIN_GRADE)
                .coerceIn(com.tamixa.ui.screen.school.SCHOOL_MIN_GRADE, com.tamixa.ui.screen.school.SCHOOL_MAX_GRADE)
            com.tamixa.ui.screen.school.SchoolClassScreen(
                grade = grade,
                onBack = { navController.popBackStack() },
                onOpenSubject = { subject ->
                    when (subject) {
                        com.tamixa.ui.screen.school.SchoolSubject.Tamil ->
                            navController.navigate(Screen.SchoolTamilTopics.withGrade(grade))
                        com.tamixa.ui.screen.school.SchoolSubject.English ->
                            navController.navigate(Screen.SchoolEnglishTopics.withGrade(grade))
                        else -> Unit
                    }
                },
            )
        }
        composable(
            Screen.SchoolTamilTopics.route,
            arguments = listOf(navArgument("grade") { type = NavType.IntType }),
        ) { entry ->
            val grade = (entry.arguments?.getInt("grade") ?: com.tamixa.ui.screen.school.SCHOOL_MIN_GRADE)
                .coerceIn(com.tamixa.ui.screen.school.SCHOOL_MIN_GRADE, com.tamixa.ui.screen.school.SCHOOL_MAX_GRADE)
            com.tamixa.ui.screen.school.SchoolTamilTopicsScreen(
                grade = grade,
                onBack = { navController.popBackStack() },
                onOpenVowels = { navController.navigate(Screen.SchoolTamilVowels.route) },
                onOpenMatching = { navController.navigate(Screen.SchoolVowelMatching.route) },
                onOpenWriting = { navController.navigate(Screen.SchoolTracingLetters.route) },
                onOpenMissingVowel = { navController.navigate(Screen.SchoolMissingVowel.route) },
            )
        }
        composable(
            Screen.SchoolEnglishTopics.route,
            arguments = listOf(navArgument("grade") { type = NavType.IntType }),
        ) { entry ->
            val grade = (entry.arguments?.getInt("grade") ?: com.tamixa.ui.screen.school.SCHOOL_MIN_GRADE)
                .coerceIn(com.tamixa.ui.screen.school.SCHOOL_MIN_GRADE, com.tamixa.ui.screen.school.SCHOOL_MAX_GRADE)
            com.tamixa.ui.screen.school.SchoolEnglishTopicsScreen(
                grade = grade,
                onBack = { navController.popBackStack() },
                onOpenAlphabet = { navController.navigate(Screen.SchoolEnglishLetters.route) },
                onOpenWriting = { navController.navigate(Screen.SchoolEnglishTracingLetters.route) },
                onOpenSpeaking = { navController.navigate(Screen.SchoolEnglishSpeak.route) },
                onOpenLookAndSay = { navController.navigate(Screen.SchoolEnglishLookAndSay.route) },
                onOpenMatching = { navController.navigate(Screen.SchoolEnglishMatching.route) },
            )
        }
        composable(Screen.SchoolEnglishMatching.route) {
            com.tamixa.ui.screen.school.EnglishMatchingScreen(
                onBack = { navController.popBackStack() },
                onOpenLevel = { level -> navController.navigate(Screen.SchoolEnglishMatchingLevel.withLevel(level)) },
            )
        }
        composable(
            Screen.SchoolEnglishMatchingLevel.route,
            arguments = listOf(navArgument("level") { type = NavType.IntType }),
        ) { entry ->
            val level = (entry.arguments?.getInt("level") ?: 1).coerceIn(1, com.tamixa.school.EnglishMatching.course.count)
            com.tamixa.ui.screen.school.EnglishMatchingLevelScreen(
                levelNumber = level,
                onBack = { navController.popBackStack() },
                onLevels = { navController.popBackStack() },
                // Next level replaces this one, so Back returns to the level list.
                onNextLevel = { next ->
                    navController.navigate(Screen.SchoolEnglishMatchingLevel.withLevel(next)) {
                        popUpTo(Screen.SchoolEnglishMatchingLevel.route) { inclusive = true }
                    }
                },
            )
        }
        composable(Screen.SchoolEnglishLookAndSay.route) {
            com.tamixa.ui.screen.school.LookAndSayScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.SchoolEnglishSpeak.route) {
            com.tamixa.ui.screen.school.SpeakAndCompleteScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.SchoolEnglishLetters.route) {
            com.tamixa.ui.screen.school.EnglishLettersScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.SchoolEnglishTracingLetters.route) {
            com.tamixa.ui.screen.school.EnglishTracingLettersScreen(
                onBack = { navController.popBackStack() },
                onOpenLetter = { letter -> navController.navigate(Screen.SchoolEnglishTracingLetter.withLetter(letter)) },
            )
        }
        composable(
            Screen.SchoolEnglishTracingLetter.route,
            arguments = listOf(navArgument("letter") { type = NavType.IntType }),
        ) { entry ->
            val letter = com.tamixa.school.EnglishTracingLessons.LETTERS.getOrElse(entry.arguments?.getInt("letter") ?: 0) { "A" }
            com.tamixa.ui.screen.school.EnglishTracingScreen(
                letter = letter,
                onBack = { navController.popBackStack() },
                onLetters = { navController.popBackStack() },
            )
        }
        composable(Screen.SchoolMissingVowel.route) {
            com.tamixa.ui.screen.school.MissingVowelScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.SchoolTracingLetters.route) {
            com.tamixa.ui.screen.school.TracingLettersScreen(
                repository = koinInject(),
                onBack = { navController.popBackStack() },
                onOpenLetter = { letter -> navController.navigate(Screen.SchoolTracingLetter.withLetter(letter)) },
            )
        }
        composable(
            Screen.SchoolTracingLetter.route,
            arguments = listOf(navArgument("letter") { type = NavType.IntType }),
        ) { entry ->
            val letter = com.tamixa.school.TamilTracingLessons.LETTERS.getOrElse(entry.arguments?.getInt("letter") ?: 0) { "அ" }
            com.tamixa.ui.screen.school.TamilTracingScreen(
                letter = letter,
                repository = koinInject(),
                onBack = { navController.popBackStack() },
                onLetters = { navController.popBackStack() },
            )
        }
        composable(Screen.SchoolVowelMatching.route) {
            com.tamixa.ui.screen.school.VowelMatchingScreen(
                repository = koinInject(),
                onBack = { navController.popBackStack() },
                onOpenLevel = { level -> navController.navigate(Screen.SchoolVowelMatchingLevel.withLevel(level)) },
            )
        }
        composable(
            Screen.SchoolVowelMatchingLevel.route,
            arguments = listOf(navArgument("level") { type = NavType.IntType }),
        ) { entry ->
            val level = (entry.arguments?.getInt("level") ?: 1).coerceIn(1, com.tamixa.school.MatchingLevel.COUNT)
            com.tamixa.ui.screen.school.VowelMatchingLevelScreen(
                levelNumber = level,
                repository = koinInject(),
                onBack = { navController.popBackStack() },
                onLevels = { navController.popBackStack() },
                // Next level replaces this one, so Back returns to the level list.
                onNextLevel = { next ->
                    navController.navigate(Screen.SchoolVowelMatchingLevel.withLevel(next)) {
                        popUpTo(Screen.SchoolVowelMatchingLevel.route) { inclusive = true }
                    }
                },
            )
        }
        composable(Screen.SchoolTamilVowels.route) {
            com.tamixa.ui.screen.school.TamilVowelLearningScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.AllGames.route) {
            com.tamixa.ui.screen.puzzle.AllGamesScreen(
                onBack = { navController.popBackStack() },
                gamesContent = { modifier ->
                    com.tamixa.ui.screen.puzzle.PuzzleGameCards(
                        memoryProgressStore = koinInject(),
                        tangramProgressStore = koinInject(),
                        wordDetectiveProgressStore = koinInject(),
                        abacusProgressStore = koinInject(),
                        onOpenAbacus = { navController.navigate(Screen.AbacusHome.route) },
                        onOpenMemoryMatch = { navController.navigate(Screen.MemoryMatchLevels.route) },
                        onOpenTangram = { navController.navigate(Screen.TangramLevels.route) },
                        onOpenWordDetective = { navController.navigate(Screen.WordDetective.route) },
                        modifier = modifier,
                    )
                },
            )
        }
        composable(Screen.StorySelection.route) {
            val apiBaseUrl: String = koinInject(named("apiBaseUrl"))
            val curated by storyViewModel.libraryStories.collectAsState()
            val myStories by storyViewModel.myStories.collectAsState()
            val prefLang = settingsState.languageCode.ifEmpty { TamixaConstants.DEFAULT_LANGUAGE }
            LaunchedEffect(prefLang) { storyViewModel.loadLibraryStories(prefLang) }
            LaunchedEffect(Unit) { storyViewModel.loadMyStories() }
            StorySelectionScreen(
                cachedStories = storyViewModel.allStories(),
                onGenerateStory = { navController.navigate(Screen.StoryGeneration.route) },
                onStoryClick = { story -> navController.openStory(story) },
                onBack = { navController.popBackStack() },
                listLayout = StorySelectionListLayout.LibraryPosterGrid,
                apiBaseUrl = apiBaseUrl,
            )
        }
        composable(Screen.StoriesExplore.route) {
            val exploreApiBaseUrl: String = koinInject(named("apiBaseUrl"))
            val exploreStories by storyViewModel.allAgesLibraryStories.collectAsState()
            val exploreLoading by storyViewModel.libraryLoading.collectAsState()
            val exploreLang = settingsState.languageCode.ifEmpty { TamixaConstants.DEFAULT_LANGUAGE }
            LaunchedEffect(exploreLang) { if (exploreStories.isEmpty()) storyViewModel.loadLibraryScreen(exploreLang) }
            com.tamixa.ui.screen.StoriesExploreScreen(
                stories = exploreStories,
                loading = exploreLoading,
                apiBaseUrl = exploreApiBaseUrl,
                onOpen = { story -> navController.openStory(story) },
                onSearch = { navController.navigate(Screen.Search.route) },
                onNavigateToStories = { navController.navigate(Screen.CreatorHub.route) { launchSingleTop = true } },
                onNavigateToHome = { navController.navigate(Screen.Dashboard.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) { launchSingleTop = true } },
            )
        }
        // Tamixa studio from the Tamixa face (2026-11-30): voices, avatars, make a story, stories you made.
        composable(Screen.CreatorHub.route) {
            var voiceCount by remember { mutableStateOf(0) }
            var avatarCount by remember { mutableStateOf(0) }
            val myStories by storyViewModel.myStories.collectAsState()
            LaunchedEffect(Unit) {
                storyViewModel.loadMyStories()
                voiceCount = com.tamixa.platform.listLocalVoiceRecordings().size
                avatarCount = com.tamixa.platform.listLocalAvatarImages().size
            }
            com.tamixa.ui.screen.creator.CreatorHubScreen(
                voiceCount = voiceCount,
                avatarCount = avatarCount,
                storyCount = myStories.size,
                onVoices = { navController.navigate(Screen.StudioVoices.route) },
                onAvatars = { navController.navigate(Screen.StudioAvatars.route) },
                onCreateStory = { navController.navigate(Screen.CreateStory.route) },
                onMyStories = { navController.navigate(Screen.StudioStories.route) },
                onBack = { navController.popBackStack() },
                // The bar's Stories tab opens this studio since 2026-12-01.
                bottomBar = {
                    com.tamixa.ui.components.TamixaBottomBar(
                        selectedTab = com.tamixa.ui.components.TamixaTab.Library,
                        onHome = { navController.navigate(Screen.Dashboard.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                        onLibrary = {},
                        onFunAndLearn = {},
                        onProfile = { navController.navigate(Screen.Profile.route) { launchSingleTop = true } },
                    )
                },
            )
        }
        composable(Screen.StudioVoices.route) {
            val studioMediaSync: com.tamixa.repository.LocalMediaSyncRepository = koinInject()
            LaunchedEffect(Unit) { voiceViewModel.loadVoiceConsent() }
            val hasVoiceConsent by voiceViewModel.hasVoiceConsent.collectAsState()
            val withConsent = com.tamixa.ui.components.rememberVoiceConsentGate(hasVoiceConsent) { voiceViewModel.giveVoiceConsent() }
            com.tamixa.ui.screen.creator.MyVoicesScreen(
                canRecord = subscription?.isActive == true || com.tamixa.platform.isLocalVoiceRecordingTestEnabled(),
                withConsent = withConsent,
                onUpgrade = { navController.navigate(Screen.Subscription.route) },
                onSync = {
                    if (studioMediaSync.syncPending().voiceLimitReached) {
                        appMessageNotifier.show(Strings.voiceLimitReachedKeepOnPhone())
                    }
                    voiceViewModel.loadProfiles()
                },
                onDelete = { recording ->
                    when (studioMediaSync.deleteVoiceRecording(recording)) {
                        com.tamixa.repository.RecordingDeleteOutcome.DELETED_EVERYWHERE,
                        com.tamixa.repository.RecordingDeleteOutcome.CLOUD_DELETE_PENDING -> appMessageNotifier.show(Strings.recordingDeleted())
                        com.tamixa.repository.RecordingDeleteOutcome.IN_USE -> appMessageNotifier.show(Strings.voiceInUseCannotDelete())
                        else -> appMessageNotifier.showError()
                    }
                    voiceViewModel.loadProfiles()
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Screen.StudioAvatars.route) {
            val studioMediaSync: com.tamixa.repository.LocalMediaSyncRepository = koinInject()
            com.tamixa.ui.screen.creator.MyAvatarsScreen(
                canAdd = subscription?.isActive == true || com.tamixa.platform.isLocalVoiceRecordingTestEnabled(),
                onUpgrade = { navController.navigate(Screen.Subscription.route) },
                onSync = {
                    studioMediaSync.syncPending()
                    avatarViewModel.loadAvatar()
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Screen.StudioStories.route) {
            val studioApiBaseUrl: String = koinInject(named("apiBaseUrl"))
            val myStories by storyViewModel.myStories.collectAsState()
            LaunchedEffect(Unit) { storyViewModel.loadMyStories() }
            com.tamixa.ui.screen.creator.MyCreatedStoriesScreen(
                stories = myStories,
                apiBaseUrl = studioApiBaseUrl,
                onOpen = { s -> navController.navigate(Screen.AudioPlayer.withId(s.id, TamixaConstants.STORY_SOURCE_GENERATED)) },
                onCreateNew = { navController.navigate(Screen.CreateStory.route) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Screen.CreateStory.route) {
            // Make your own story from the Tamixa face (2026-11-30): the existing generator, then straight into the
            // player; with "your voice, your avatar" the story's voice preference is set to the parent's cloned voice
            // (and avatar mode when an avatar is uploaded) before the player opens.
            val createStoryApi: StoryApi = koinInject()
            val generateState by storyViewModel.generateState.collectAsState()
            var wantsMyVoice by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                storyViewModel.clearGenerateState()
                voiceViewModel.loadProfiles()
                avatarViewModel.loadAvatar()
            }
            val myVoiceId = (profilesState as? UiState.Success)?.data?.firstOrNull()?.id
            val hasAvatar = !avatarUrl.isNullOrBlank()
            LaunchedEffect(generateState) {
                val made = (generateState as? UiState.Success<*>)?.data as? com.tamixa.domain.Story ?: return@LaunchedEffect
                storyViewModel.clearGenerateState()
                storyViewModel.loadMyStories()
                subscriptionViewModel.loadSubscription()
                if (wantsMyVoice && myVoiceId != null) {
                    runCatching {
                        createStoryApi.setVoicePreference(
                            made.id, TamixaConstants.STORY_SOURCE_GENERATED, "cloned:$myVoiceId",
                            if (hasAvatar) "avatar" else "my_voice",
                        )
                    }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
                        .onFailure { TamixaLog.w("CreateStory", "Could not set own voice for the new story", it) }
                }
                TamixaLog.i("CreateStory", "story made id=${made.id} ownVoice=${wantsMyVoice && myVoiceId != null}")
                navController.navigate(Screen.AudioPlayer.withId(made.id, TamixaConstants.STORY_SOURCE_GENERATED)) {
                    popUpTo(Screen.CreateStory.route) { inclusive = true }
                }
            }
            com.tamixa.ui.screen.CreateStoryScreen(
                generateState = generateState,
                hasMyVoice = myVoiceId != null,
                hasAvatar = hasAvatar,
                onCreate = { choice ->
                    wantsMyVoice = choice.useMyVoice
                    storyViewModel.generateStory(choice.request)
                },
                onSetUpVoice = { navController.navigate(Screen.StudioVoices.route) },
                onUpgradeRequired = { navController.navigate(Screen.Subscription.route) },
                onClearError = { storyViewModel.clearGenerateState() },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Screen.StoryGeneration.route) {
            val generateState by storyViewModel.generateState.collectAsState()
            val usage by subscriptionViewModel.usage.collectAsState()
            var showSuccessModal by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                storyViewModel.clearGenerateState()
                subscriptionViewModel.loadSubscription()
                storyViewModel.loadGenerationTopics()
            }
            LaunchedEffect(generateState) {
                when (generateState) {
                    is UiState.Success<*> -> {
                        storyViewModel.loadMyStories()
                        subscriptionViewModel.loadSubscription()
                        showSuccessModal = true
                    }
                    else -> {}
                }
            }
            val generationTopics by storyViewModel.generationTopics.collectAsState()
            StoryGenerationScreen(
                generateState = generateState,
                generationTopics = generationTopics,
                storiesUsed = usage?.storiesUsed ?: 0,
                storiesLimit = usage?.storiesLimit,
                onGenerate = { storyViewModel.generateStory(it) },
                onBack = { navController.popBackStack() },
                onStoryGenerated = { },
                showSuccessModal = showSuccessModal,
                onDismissSuccess = {
                    showSuccessModal = false
                    navController.navigate(Screen.Dashboard.route) { popUpTo(Screen.StoryGeneration.route) { inclusive = true } }
                },
                onUpgradeRequired = { navController.navigate(Screen.Subscription.route) },
                onClearGenerateError = { storyViewModel.clearGenerateState() },
            )
        }
        composable(
            Screen.StoryIntro.route,
            arguments = listOf(navArgument("storyId") { type = NavType.LongType }),
        ) { introEntry ->
            val introStoryId = introEntry.arguments?.getLong("storyId") ?: 0L
            val introApiBaseUrl: String = koinInject(named("apiBaseUrl"))
            // Library stories are already loaded (the intro is opened from a list); recompose when they refresh.
            val introLibrary by storyViewModel.libraryStories.collectAsState()
            val introStory = remember(introStoryId, introLibrary) {
                storyViewModel.allStories().firstOrNull { it.id == introStoryId && it.parentId == 0L }
            }
            val introGraph = remember(introStory?.interactiveGraph) {
                com.tamixa.ui.edu.parseInteractiveStoryGraph(introStory?.interactiveGraph)
            }
            if (introStory == null || introGraph == null || !introGraph.hasCharacters) {
                // Not a point-of-view story (or no longer in the library): play it normally.
                LaunchedEffect(introStoryId, introStory) {
                    navController.navigate(Screen.AudioPlayer.withId(introStoryId, TamixaConstants.STORY_SOURCE_LIBRARY)) {
                        popUpTo(Screen.StoryIntro.route) { inclusive = true }
                    }
                }
                return@composable
            }
            // "Play the story": endings found so far, and "Start fresh" once something is remembered.
            val introIsPlay = introGraph.isPlayTheStory
            val introPlayStore: com.tamixa.ui.edu.play.PlayProgressStore = koinInject()
            val introPlayAll by introPlayStore.all.collectAsState()
            val introPlayProgress = introPlayAll[introStory.id]
            var playAsMeFor by remember(introStory.id) { mutableStateOf<String?>(null) }
            val introPlayProgressLine = if (introIsPlay) {
                val endings = introGraph.allEndings
                val found = introPlayProgress?.endingsFound.orEmpty().count { f -> endings.any { it.id == f } }
                if (endings.isNotEmpty() && found > 0) Strings.playEndingsFound(found, endings.size) else null
            } else null
            com.tamixa.ui.screen.StoryIntroScreen(
                story = introStory,
                summary = introGraph.summary,
                characters = introGraph.playableCharacters,
                apiBaseUrl = introApiBaseUrl,
                // The intro stays below the player: Back from the story returns here to play as someone else.
                onPlay = { characterId ->
                    navController.navigate(
                        Screen.AudioPlayer.withId(introStory.id, TamixaConstants.STORY_SOURCE_LIBRARY, characterId)
                    )
                },
                onBack = { navController.popBackStack() },
                progressLine = introPlayProgressLine,
                onStartFresh = if (introIsPlay && introPlayProgress != null) {
                    { introPlayStore.reset(introStory.id) }
                } else null,
                // Every character story (point of view and "Play the story"): play as the child's own cartoon.
                onPlayAsMe = { characterId -> playAsMeFor = characterId },
            )
            // "Play as me": grown-up check, consent, picture, cartoon preview, then the story as the child's cartoon.
            introGraph.playableCharacters.firstOrNull { it.id == playAsMeFor }?.let { character ->
                com.tamixa.ui.edu.play.PlayAsMeFlow(
                    storyId = introStory.id,
                    character = character,
                    onReady = {
                        playAsMeFor = null
                        navController.navigate(
                            Screen.AudioPlayer.withId(introStory.id, TamixaConstants.STORY_SOURCE_LIBRARY, character.id, asMe = true)
                        )
                    },
                    onClose = { playAsMeFor = null },
                )
            }
        }
        composable(
            "audio/{storyId}?storySource={storySource}&character={character}&me={me}",
            arguments = listOf(
                navArgument("storyId") { type = NavType.LongType },
                navArgument("storySource") { defaultValue = TamixaConstants.STORY_SOURCE_GENERATED },
                // Point-of-view stories: the character chosen on the story intro ("" → the first character).
                navArgument("character") { type = NavType.StringType; defaultValue = "" },
                // "Play the story": play as the child's own cartoon of that character ("Play as me").
                navArgument("me") { type = NavType.BoolType; defaultValue = false },
            )
        ) { backStackEntry ->
            val storyId = backStackEntry.arguments?.getLong("storyId") ?: 0L
            val storySource = backStackEntry.arguments?.getString("storySource") ?: TamixaConstants.STORY_SOURCE_GENERATED
            val playAsCharacter = backStackEntry.arguments?.getString("character")?.takeIf { it.isNotBlank() }
            val playAsMe = backStackEntry.arguments?.getBoolean("me") == true
            val scope = rememberCoroutineScope()
            val storyApi: StoryApi = koinInject()
            val apiBaseUrl: String = koinInject(named("apiBaseUrl"))
            val prefLang = settingsState.languageCode.ifEmpty { TamixaConstants.DEFAULT_LANGUAGE }
            val curated by storyViewModel.libraryStories.collectAsState()
            val favorites by storyViewModel.favorites.collectAsState()
            val allStories = storyViewModel.allStories()
            var story by remember(storyId) { mutableStateOf<com.tamixa.domain.Story?>(null) }
            // True once the story fetch has finished: a story that can't be loaded (e.g. 404 while it is in audio
            // review) then shows "not available" instead of an endless loading spinner.
            var storyLoadDone by remember(storyId) { mutableStateOf(false) }
            var streamUrl by remember(storyId) { mutableStateOf<String?>(null) }
            var streamAvatarUrl by remember(storyId) { mutableStateOf<String?>(null) }
            var streamAvatarVideoUrl by remember(storyId) { mutableStateOf<String?>(null) }
            var streamWordTimings by remember(storyId) { mutableStateOf<List<com.tamixa.network.WordTiming>?>(null) }
            var streamNarrativeScenes by remember(storyId) { mutableStateOf<List<com.tamixa.network.NarrativeSceneVisual>?>(null) }
            var streamHostStoryClipUrl by remember(storyId) { mutableStateOf<String?>(null) }
            var streamDurationSeconds by remember(storyId) { mutableStateOf<Int?>(null) }
            // The server audio URL that failed to play (e.g. 404). Device TTS stands in only while that same URL is
            // selected: a flag alone stayed set after switching voice, so the newly picked voice never played.
            var failedStreamUrl by remember(storyId) { mutableStateOf<String?>(null) }
            var streamUrlLoading by remember(storyId) { mutableStateOf(false) }
            var streamUrlError by remember(storyId) { mutableStateOf<String?>(null) }
            var streamLoadRetryTrigger by remember(storyId) { mutableStateOf(0) }
            var avatarVideoSurfaceFailed by remember(storyId) { mutableStateOf(false) }
            var synthesizedUri by remember(storyId) { mutableStateOf<String?>(null) }
            var conversationalTtsUri by remember(storyId) { mutableStateOf<String?>(null) }
            var selectedVoice by remember(storyId) { mutableStateOf(TamixaConstants.VOICE_PROFILE_DEFAULT) }
            var selectedPlaybackMode by remember(storyId) { mutableStateOf("default") }
            // Audio must not start before the saved voice is known, or the default narrator plays first and is then
            // replaced by the parent's chosen (e.g. cloned) voice — heard as two voices.
            var voicePreferenceLoaded by remember(storyId) { mutableStateOf(false) }
            var streamAvatarStatus by remember(storyId) { mutableStateOf<String?>(null) }
            var streamVoiceFallback by remember(storyId) { mutableStateOf(false) }
            var availableVoices by remember(storyId) { mutableStateOf<List<com.tamixa.network.VoiceOptionDto>>(emptyList()) }
            var showUpgradeDialog by remember { mutableStateOf(false) }
            val appMessageNotifier: AppMessageNotifier = koinInject()
            var showSleepTimerDialog by remember { mutableStateOf(false) }
            val appAnalytics: AppAnalytics = koinInject()
            // Point-of-view stories play only the chosen character's scenes (unchanged for other stories).
            val interactiveStoryGraph = remember(story?.id, story?.interactiveGraph, playAsCharacter) {
                // Interactive playback switched off: the story plays as plain narration (no graph = normal player).
                com.tamixa.ui.edu.parseInteractiveStoryGraph(story?.interactiveGraph)
                    ?.takeIf { com.tamixa.ui.edu.InteractiveFeatures.INTERACTIVE_PLAYBACK }
                    ?.forCharacter(playAsCharacter)
            }
            // "Play the story": the child becomes the character (transformation first), decides by tapping the scene
            // picture, and the choices (facts) are shared with the story's other characters (see PlayTheStorySession).
            val play = com.tamixa.ui.edu.play.rememberPlayTheStorySession(story?.id, story?.interactiveGraph, interactiveStoryGraph, playAsCharacter, playAsMe)
            var currentSegmentId by remember(story?.id) { mutableStateOf<String?>(null) }
            var interactiveSegmentEpoch by remember(story?.id) { mutableIntStateOf(0) }
            var choiceOverlayVisible by remember(story?.id) { mutableStateOf(false) }
            // Learning questions: explanation box, the character's reply to an answer, stars at the end.
            val learning = remember(story?.id) { com.tamixa.ui.edu.InteractiveLearningState() }
            var missionOverlayVisible by remember(story?.id) { mutableStateOf(false) }
            /** Terminal segment auto-opens mission once; dismissing must not retrigger (progress stays ~1f). */
            var missionPromptShownForSegmentId by remember(story?.id) { mutableStateOf<String?>(null) }
            // Scenes already heard and their total length, so the whole interactive story plays as one (one bar).
            var playedSegmentIds by remember(story?.id) { mutableStateOf<List<String>>(emptyList()) }
            var playedSegmentSeconds by remember(story?.id) { mutableIntStateOf(0) }
            // Scenes played before the story was reopened: their length wasn't measured in this session.
            var untimedPlayedCount by remember(story?.id) { mutableIntStateOf(0) }
            // Interactive scenes: milliseconds skipped with fast-forward in the current scene (see the scene-end check).
            var sceneSkippedMs by remember(story?.id) { mutableStateOf(0L) }
            val interactiveTimeline = remember(interactiveStoryGraph) {
                interactiveStoryGraph?.let { com.tamixa.ui.edu.InteractiveStoryTimeline(it) }
            }
            /** Interactive stories: the saved scene to resume at has been looked up (no scene audio loads before). */
            var resumeChecked by remember(story?.id) { mutableStateOf(false) }
            LaunchedEffect(story?.id, interactiveStoryGraph?.startSegmentId) {
                resumeChecked = false
                val graph = interactiveStoryGraph
                val s = story
                var start = graph?.startSegmentId
                // Play the story: every run starts at the chosen character's first scene (the facts the child chose
                // are kept by PlayProgressStore); a saved mid-story scene may belong to another character or run.
                if (graph != null && s != null && storySource == TamixaConstants.STORY_SOURCE_LIBRARY && !graph.isPlayTheStory) {
                    // Resume where the child left off; a finished story starts over (and its saved progress resets).
                    // Learn with Tamixa lessons always start over: every visit is a full lesson with all activities.
                    val saved = storyApi.getInteractiveProgress(s.id, storySource)
                    val finished = saved?.completed == true || graph.isLearnWithTamixa
                    start = graph.resumeSegmentId(saved?.currentSegmentId, finished)
                    learning.completedActivities = if (finished) emptySet() else saved?.completedActivities.orEmpty().toSet()
                    if (finished) storyApi.saveInteractiveProgress(s.id, storySource, 0, start, emptyList(), completed = false)
                    com.tamixa.util.TamixaLog.i(
                        "InteractivePlayer",
                        "open story=${s.id} start=$start saved=${saved?.currentSegmentId} finished=$finished " +
                            "activitiesDone=${learning.completedActivities.size}",
                    )
                }
                currentSegmentId = start
                interactiveSegmentEpoch = 0
                choiceOverlayVisible = false
                missionOverlayVisible = false
                missionPromptShownForSegmentId = null
                playedSegmentIds = if (graph != null && start != null) graph.scenesBefore(start) else emptyList()
                playedSegmentSeconds = 0
                untimedPlayedCount = playedSegmentIds.size
                resumeChecked = true
            }
            val effectiveInteractiveMode =
                storySource == TamixaConstants.STORY_SOURCE_LIBRARY && interactiveStoryGraph != null
            val effectiveSegmentId = currentSegmentId ?: interactiveStoryGraph?.startSegmentId
            val currentInteractiveSegment =
                interactiveStoryGraph?.segments?.get(effectiveSegmentId.orEmpty())
            LaunchedEffect(storyId, allStories, curated, prefLang, storySource) {
                story = if (storyId > 0) {
                    storyViewModel.fetchStoryById(storyId, prefLang, storySource, forceRefresh = true)
                } else {
                    null
                } ?: allStories.find { it.id == storyId }
                    ?: SampleData.sampleStories().find { it.id == storyId }
                storyLoadDone = true
            }
            var familyVoiceRefreshTrigger by remember(storyId) { mutableStateOf(0) }
            val voiceRefreshTrigger by voiceViewModel.refreshVoicesTrigger.collectAsState(0)
            LaunchedEffect(prefLang, storyId) {
                storyViewModel.loadFavorites(prefLang)
            }
            val playerLocalMediaSync: com.tamixa.repository.LocalMediaSyncRepository = koinInject()
            // Recordings saved on the phone but not (or no longer) on the server can't narrate; back them up in the
            // background and reload the voice list when one was uploaded, so "Your voices" shows it.
            LaunchedEffect(story?.id) {
                if (story?.id == null) return@LaunchedEffect
                val synced = runCatching { playerLocalMediaSync.syncPending() }
                    .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
                    .onFailure { TamixaLog.w("AudioPlayer", "Voice recording sync failed", it) }
                    .getOrNull()
                if ((synced?.voicesUploaded ?: 0) > 0) familyVoiceRefreshTrigger++
            }
            LaunchedEffect(story?.id, familyVoiceRefreshTrigger, voiceRefreshTrigger, storySource) {
                val id = story?.id ?: return@LaunchedEffect
                try {
                    availableVoices = storyApi.getAvailableVoices(id, prefLang)
                    if (availableVoices.isEmpty()) availableVoices = listOf(
                        com.tamixa.network.VoiceOptionDto(TamixaConstants.VOICE_PROFILE_DEFAULT, false),
                        com.tamixa.network.VoiceOptionDto("calm", true)
                    )
                    val voices = availableVoices
                    val hasCloned = voices.any { it.voiceProfile.startsWith("cloned:", ignoreCase = true) }
                    val deduped = if (hasCloned) voices.filter { !it.voiceProfile.equals("family", ignoreCase = true) } else voices
                    val (voicePref, modePref) = storyApi.getVoicePreference(id, storySource)
                    selectedVoice = when {
                        voicePref.equals(TamixaConstants.VOICE_PROFILE_DEFAULT, ignoreCase = true) -> TamixaConstants.VOICE_PROFILE_DEFAULT
                        deduped.any { it.voiceProfile.equals(voicePref, ignoreCase = true) } -> voicePref
                        else -> TamixaConstants.VOICE_PROFILE_DEFAULT
                    }
                    val voiceIsCloned = selectedVoice.startsWith("cloned:", ignoreCase = true) || selectedVoice.equals("family", ignoreCase = true)
                    val sanitizedMode = when {
                        modePref == "avatar" && !voiceIsCloned -> "default"
                        modePref in setOf("default", "my_voice", "avatar") -> modePref
                        else -> "default"
                    }
                    selectedPlaybackMode = sanitizedMode
                    if (sanitizedMode != modePref) {
                        scope.launch { storyApi.setVoicePreference(id, storySource, selectedVoice, sanitizedMode) }
                    }
                    voicePreferenceLoaded = true
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Still let playback start (default voice) instead of waiting forever.
                    TamixaLog.w("AudioPlayer", "Voice preference load failed; using default voice", e)
                    voicePreferenceLoaded = true
                }
            }
            LaunchedEffect(streamVoiceFallback) {
                if (streamVoiceFallback) {
                    appMessageNotifier.show(Strings.voiceFallbackMessage(), tag = "voiceFallback")
                    streamVoiceFallback = false
                }
            }
            // Interactive parts in the parent's own voice: made by the server on first request, then reused.
            val ownVoiceForSegments = selectedVoice.takeIf {
                selectedPlaybackMode == "my_voice" && it.startsWith("cloned:", ignoreCase = true)
            }
            val ownVoiceSegmentUrls = remember(storyId, ownVoiceForSegments, prefLang) { mutableStateMapOf<String, String>() }
            // Narrated stories that just run scene after scene (கதை கேளு, எதிர் புதிர்): every scene from here to the end
            // goes to the player as one queue, so the narration flows on without stopping to load each scene. The
            // player then reports which scene it is on and the screen follows it (subtitles, pictures, progress).
            var sceneQueue by remember(story?.id) { mutableStateOf<List<String>?>(null) }
            LaunchedEffect(
                story?.id,
                story?.audioFileUrl,
                story?.content,
                apiBaseUrl,
                prefLang,
                selectedVoice,
                selectedPlaybackMode,
                streamLoadRetryTrigger,
                interactiveSegmentEpoch,
                effectiveSegmentId,
                effectiveInteractiveMode,
                interactiveStoryGraph,
                currentSegmentId,
                voicePreferenceLoaded,
                resumeChecked,
                play.holdsPlayback,
            ) {
                val s = story ?: return@LaunchedEffect
                streamUrlError = null
                if (!voicePreferenceLoaded || (effectiveInteractiveMode && !resumeChecked) || play.holdsPlayback) {
                    streamUrlLoading = true
                    return@LaunchedEffect
                }
                if (effectiveInteractiveMode && interactiveStoryGraph != null) {
                    val segId = currentSegmentId ?: interactiveStoryGraph.startSegmentId
                    val queue = if (ownVoiceForSegments != null) null else sceneQueue?.takeIf { segId in it } ?: play.straightRun(segId)
                    if (queue != null) {
                        val queueUrl = com.tamixa.player.AudioQueue.encode(
                            queue.map { id ->
                                val raw = interactiveStoryGraph.segments.getValue(id).audioUrl.trim()
                                ApiConfig.resolveAudioUrl(apiBaseUrl, raw) ?: raw
                            },
                        )
                        sceneQueue = queue
                        // Same queue as before (the player moved on to the next scene by itself): keep playing.
                        if (streamUrl != queueUrl) {
                            com.tamixa.util.TamixaLog.i("InteractivePlayer", "scene queue from=$segId scenes=${queue.size}")
                            streamUrl = queueUrl
                            streamAvatarUrl = null
                            streamAvatarVideoUrl = null
                            streamAvatarStatus = null
                            streamWordTimings = null
                            streamDurationSeconds = null
                            streamNarrativeScenes = null
                            streamHostStoryClipUrl = null
                        }
                        streamUrlLoading = false
                        return@LaunchedEffect
                    }
                    sceneQueue = null
                    val seg = interactiveStoryGraph.segments[segId]
                    if (seg == null) {
                        streamUrlLoading = false
                        streamUrl = null
                        streamAvatarUrl = null
                        streamAvatarVideoUrl = null
                        streamAvatarStatus = null
                        streamWordTimings = null
                        streamDurationSeconds = null
                        streamNarrativeScenes = null
                        streamHostStoryClipUrl = null
                        streamUrlError = Strings.interactiveStorySegmentUnavailable()
                        return@LaunchedEffect
                    }
                    val rawUrl = seg.audioUrl.trim()
                    if (rawUrl.isBlank()) {
                        streamUrlLoading = false
                        streamUrl = null
                        streamAvatarUrl = null
                        streamAvatarVideoUrl = null
                        streamAvatarStatus = null
                        streamWordTimings = null
                        streamDurationSeconds = null
                        streamNarrativeScenes = null
                        streamHostStoryClipUrl = null
                        streamUrlError = Strings.interactiveSegmentAudioMissing()
                        return@LaunchedEffect
                    }
                    streamUrlLoading = true
                    try {
                        val defaultVoiceUrl = ApiConfig.resolveAudioUrl(apiBaseUrl, rawUrl) ?: rawUrl
                        // Own voice when chosen; the default-voice part plays if it can't be made (never silence).
                        streamUrl = ownVoiceForSegments?.let { voice ->
                            ownVoiceSegmentUrls[segId] ?: when (val own = storyApi.getInteractiveSegmentVoiceUrl(s.id, prefLang, segId, voice)) {
                                is StoryApi.StreamUrlResult.Url ->
                                    (ApiConfig.resolveAudioUrl(apiBaseUrl, own.url) ?: own.url).also { ownVoiceSegmentUrls[segId] = it }
                                StoryApi.StreamUrlResult.UpgradeRequired -> {
                                    showUpgradeDialog = true
                                    null
                                }
                                else -> null
                            }
                        } ?: defaultVoiceUrl
                        // While this scene plays, download the next scenes' audio so they start without a wait.
                        play.prefetchAfter(segId) { ApiConfig.resolveAudioUrl(apiBaseUrl, it) ?: it }
                        streamAvatarUrl = null
                        streamAvatarVideoUrl = null
                        streamAvatarStatus = null
                        streamWordTimings = null
                        streamDurationSeconds = null
                        streamNarrativeScenes = null
                        streamHostStoryClipUrl = null
                    } catch (e: Exception) {
                        com.tamixa.util.TamixaLog.w("TamixaNavHost", "interactive segment audio failed", e)
                        streamUrlError = com.tamixa.ui.strings.UiStrings.couldNotPrepareAudio()
                    } finally {
                        streamUrlLoading = false
                    }
                    return@LaunchedEffect
                }
                val isPlaceholder = s.audioFileUrl.isNullOrBlank() || s.audioFileUrl.startsWith(TamixaConstants.PLACEHOLDER_AUDIO_PREFIX)
                val voiceParam = if (selectedVoice == TamixaConstants.VOICE_PROFILE_DEFAULT) null else selectedVoice
                if (isPlaceholder && !s.content.isNullOrBlank()) {
                    streamUrlLoading = false
                    streamUrl = ApiConfig.resolveAudioUrl(apiBaseUrl, s.audioFileUrl)
                    streamAvatarUrl = null
                    streamAvatarVideoUrl = null
                    streamAvatarStatus = null
                    streamWordTimings = null
                    streamNarrativeScenes = null
                    streamHostStoryClipUrl = null
                } else {
                    streamUrlLoading = true
                    try {
                        when (val result = storyApi.getStreamUrl(s.id, prefLang, voiceParam, storySource, selectedPlaybackMode)) {
                            is StoryApi.StreamUrlResult.Url -> {
                                streamUrl = ApiConfig.resolveAudioUrl(apiBaseUrl, result.url) ?: result.url
                                streamAvatarUrl = result.avatarUrl?.let { ApiConfig.resolveCoverUrl(apiBaseUrl, it) ?: it }
                                streamAvatarVideoUrl = result.avatarVideoUrl?.let { ApiConfig.resolveCoverUrl(apiBaseUrl, it) ?: it }
                                streamAvatarStatus = result.avatarStatus
                                streamVoiceFallback = result.voiceFallback
                                streamWordTimings = result.wordTimings
                                streamDurationSeconds = result.durationSeconds
                                streamNarrativeScenes = result.narrativeScenes
                                streamHostStoryClipUrl = result.hostStoryClipUrl
                            }
                            is StoryApi.StreamUrlResult.UpgradeRequired -> {
                                showUpgradeDialog = true
                                streamUrl = null
                                streamAvatarUrl = null
                                streamAvatarVideoUrl = null
                                streamAvatarStatus = null
                                streamWordTimings = null
                                streamDurationSeconds = null
                                streamNarrativeScenes = null
                                streamHostStoryClipUrl = null
                            }
                            is StoryApi.StreamUrlResult.NotFound -> {
                                if (voiceParam != null) {
                                    val fallback = storyApi.getStreamUrl(s.id, prefLang, null, storySource, selectedPlaybackMode)
                                    if (fallback is StoryApi.StreamUrlResult.Url) {
                                        streamUrl = ApiConfig.resolveAudioUrl(apiBaseUrl, fallback.url) ?: fallback.url
                                        streamAvatarUrl = fallback.avatarUrl?.let { ApiConfig.resolveCoverUrl(apiBaseUrl, it) ?: it }
                                        streamAvatarVideoUrl = fallback.avatarVideoUrl?.let { ApiConfig.resolveCoverUrl(apiBaseUrl, it) ?: it }
                                        streamAvatarStatus = fallback.avatarStatus
                                        streamVoiceFallback = fallback.voiceFallback
                                        streamWordTimings = fallback.wordTimings
                                        streamDurationSeconds = fallback.durationSeconds
                                        streamNarrativeScenes = fallback.narrativeScenes
                                        streamHostStoryClipUrl = fallback.hostStoryClipUrl
                                    } else {
                                        streamUrl = ApiConfig.resolveAudioUrl(apiBaseUrl, s.audioFileUrl)
                                        streamAvatarUrl = null
                                        streamAvatarVideoUrl = null
                                        streamAvatarStatus = null
                                        streamDurationSeconds = null
                                        streamNarrativeScenes = null
                                        streamHostStoryClipUrl = null
                                    }
                                } else {
                                    streamUrl = ApiConfig.resolveAudioUrl(apiBaseUrl, s.audioFileUrl)
                                    streamAvatarUrl = null
                                    streamAvatarVideoUrl = null
                                    streamAvatarStatus = null
                                    streamDurationSeconds = null
                                    streamNarrativeScenes = null
                                    streamHostStoryClipUrl = null
                                }
                            }
                        }
                    } catch (e: Exception) {
                        TamixaLog.w("TamixaNavHost", "getStreamUrl failed", e)
                        streamUrlError = com.tamixa.ui.strings.UiStrings.couldNotPrepareAudio()
                    } finally {
                        streamUrlLoading = false
                    }
                }
            }
            val useTts =
                story?.content?.trim()?.let { NarrationTextUtils.stripRemainingMarkers(it).isNotBlank() } == true &&
                    !effectiveInteractiveMode
            LaunchedEffect(story?.id, story?.content, prefLang, useTts) {
                if (useTts) {
                    val s = story ?: return@LaunchedEffect
                    val content =
                        NarrationTextUtils.stripRemainingMarkers(s.content?.trim() ?: "")
                    if (content.isBlank()) {
                        synthesizedUri = null
                        conversationalTtsUri = null
                        return@LaunchedEffect
                    }
                    synthesizedUri = withContext(Dispatchers.Default) {
                        com.tamixa.platform.synthesizeStoryToFile(content, prefLang)
                    }
                    val script = storyApi.getNarrationScript(s.id, prefLang)
                    if (!script.isNullOrBlank()) {
                        val scriptClean = NarrationTextUtils.stripRemainingMarkers(script.trim())
                        conversationalTtsUri = if (scriptClean.isNotBlank()) {
                            withContext(Dispatchers.Default) {
                                com.tamixa.platform.synthesizeStoryToFile(scriptClean, prefLang)
                            }
                        } else {
                            null
                        }
                    } else {
                        conversationalTtsUri = null
                    }
                } else {
                    synthesizedUri = null
                    conversationalTtsUri = null
                }
            }
            val currentStreamUrl = streamUrl
            val hasAvatarVideo = !streamAvatarVideoUrl.isNullOrBlank()
            val reduceMotion = platformIsReduceMotionEnabled()
            val hostStoryClipResolved = streamHostStoryClipUrl?.let { raw ->
                ApiConfig.resolveCoverUrl(apiBaseUrl, raw) ?: raw
            }
            val hostClipVideoUrlForPlayer =
                if (!hasAvatarVideo && !reduceMotion && !hostStoryClipResolved.isNullOrBlank()) hostStoryClipResolved else null
            val hasRealAudio = !currentStreamUrl.isNullOrBlank() && !currentStreamUrl.startsWith(TamixaConstants.PLACEHOLDER_AUDIO_PREFIX)
            val ttsFallback = conversationalTtsUri ?: synthesizedUri
            val resolvedStreamUrl = currentStreamUrl?.let {
                if (com.tamixa.player.AudioQueue.isQueue(it)) it else ApiConfig.resolveAudioUrl(apiBaseUrl, it) ?: it
            }
            val streamUrlFailed = hasRealAudio && failedStreamUrl != null && failedStreamUrl == resolvedStreamUrl
            val playbackUrl = when {
                hasAvatarVideo -> streamAvatarVideoUrl
                streamUrlFailed -> ttsFallback
                hasRealAudio -> resolvedStreamUrl
                else -> ttsFallback
            }
            val isTtsFile = playbackUrl?.startsWith("file://") == true && !hasAvatarVideo
            val avatarVideoResult = if (hasAvatarVideo && playbackUrl != null) {
                rememberAvatarVideoController(
                    videoUrl = playbackUrl,
                    storyTitle = story?.title ?: story?.theme ?: "Story",
                    storyTheme = story?.theme ?: "",
                    scope = scope,
                    onProgressChanged = { },
                    onPlaybackError = { avatarVideoSurfaceFailed = true },
                    muteVideoAudio = false,
                    repeatVideo = false
                )
            } else null
            val hostClipVideoResult = rememberAvatarVideoController(
                videoUrl = hostClipVideoUrlForPlayer,
                storyTitle = story?.title ?: story?.theme ?: "Story",
                storyTheme = story?.theme ?: "",
                scope = scope,
                onProgressChanged = { },
                onPlaybackError = null,
                muteVideoAudio = true,
                repeatVideo = true
            )
            val controller = when {
                avatarVideoResult != null -> avatarVideoResult.controller
                isTtsFile -> rememberLocalFileController(
                    fileUri = playbackUrl,
                    storyTitle = story?.title ?: story?.theme ?: "Story",
                    storyTheme = story?.theme ?: "",
                    scope = scope,
                    onProgressChanged = { }
                )
                else -> rememberStreamingController(
                    streamUrl = playbackUrl,
                    storyTitle = story?.title ?: story?.theme ?: "Story",
                    storyTheme = story?.theme ?: "",
                    scope = scope,
                    onProgressChanged = { },
                    onPlaybackError = if (useTts) { { failedStreamUrl = resolvedStreamUrl } } else null
                )
            }
            val playbackDurationSeconds = remember(
                streamDurationSeconds,
                controller.durationMillis,
                story?.readingTimeMinutes,
                story?.id,
                effectiveInteractiveMode,
                currentInteractiveSegment?.text,
            ) {
                val meta = streamDurationSeconds?.takeIf { it > 0 }
                val dm = controller.durationMillis
                val fromPlayer =
                    if (dm > 750L) ((dm + 500L) / 1000L).toInt().coerceAtLeast(1) else null
                val reading = ((story?.readingTimeMinutes ?: 1.0) * 60).toInt().coerceAtLeast(1)
                val interactiveGuess =
                    if (effectiveInteractiveMode) {
                        val seg = currentInteractiveSegment?.text?.trim().orEmpty()
                        if (seg.isNotBlank()) {
                            val w = seg.split(Regex("\\s+")).count { it.isNotBlank() }
                            // Calm Tamil narration runs about 0.6 s a word (story 89: 1,115 words in 11.6 min).
                            (w * 65 / 100 + 3).coerceIn(5, 180)
                        } else {
                            null
                        }
                    } else {
                        null
                    }
                // Remember the scene's real length: once its clip ends the player reports none (see continueToNextScene).
                if (effectiveInteractiveMode) interactiveTimeline?.noteClipSeconds(currentSegmentId ?: interactiveStoryGraph?.startSegmentId, fromPlayer)
                meta ?: fromPlayer ?: interactiveGuess ?: reading
            }
            // Interactive stories: progress and length of the whole story, not just the current scene's clip.
            val interactiveSegmentForTimeline = effectiveSegmentId?.takeIf { effectiveInteractiveMode }
            val storyProgress = interactiveSegmentForTimeline?.let { seg ->
                interactiveTimeline?.progress(playedSegmentIds, seg, controller.progress)
            }
            val storyDurationSeconds = interactiveSegmentForTimeline?.let { seg ->
                interactiveTimeline?.durationSeconds(
                    playedSegmentIds, seg, playedSegmentSeconds, playbackDurationSeconds,
                    timedPlayed = playedSegmentIds.drop(untimedPlayedCount),
                )
            }
            val interactiveQuestionMarks = remember(interactiveTimeline, playedSegmentIds, interactiveSegmentForTimeline) {
                interactiveSegmentForTimeline?.let { interactiveTimeline?.questionMarks(playedSegmentIds, it) }.orEmpty()
            }
            /** Whole-story progress and length for "stopped early" tracking (interactive: across all scenes). */
            val overallProgress = storyProgress ?: controller.progress
            val overallDurationSeconds = storyDurationSeconds ?: playbackDurationSeconds
            val tracker = storyViewModel.playbackTracker()
            LaunchedEffect(story?.id) { tracker.reset() }
            val audioPlayerPageLoading =
                (story == null && storyId > 0 && !storyLoadDone) ||
                    // The device-TTS backup is only waited for when there is no real narration to play; otherwise
                    // the player showed a spinner for the whole backup synthesis (30s+ on long stories).
                    (useTts && synthesizedUri == null && story != null && (!hasRealAudio || streamUrlFailed)) ||
                    streamUrlLoading
            LaunchedEffect(playbackUrl, controller.isReady, audioPlayerPageLoading, streamUrlError) {
                if (audioPlayerPageLoading || streamUrlError != null) return@LaunchedEffect
                if (playbackUrl != null && controller.isReady && !controller.isPlaying) {
                    delay(48)
                    if (audioPlayerPageLoading || streamUrlError != null) return@LaunchedEffect
                    if (controller.isReady && !controller.isPlaying) {
                        controller.playPause()
                    }
                }
            }
            val hostClipController = hostClipVideoResult.controller
            // Host clip follows main narration only (no separate auto-start); avoids racing main's LaunchedEffect above.
            LaunchedEffect(controller.isPlaying, hostClipVideoUrlForPlayer, hostClipController.isReady) {
                if (hostClipVideoUrlForPlayer == null || !hostClipController.isReady) return@LaunchedEffect
                val mainPlaying = controller.isPlaying
                val clipPlaying = hostClipController.isPlaying
                if (mainPlaying && !clipPlaying) hostClipController.playPause()
                else if (!mainPlaying && clipPlaying) hostClipController.playPause()
            }
            LaunchedEffect(hostClipVideoUrlForPlayer, story?.id) {
                val sid = story?.id ?: return@LaunchedEffect
                if (hostClipVideoUrlForPlayer == null) return@LaunchedEffect
                val src =
                    if (story?.parentId == 0L) TamixaConstants.STORY_SOURCE_LIBRARY else TamixaConstants.STORY_SOURCE_GENERATED
                appAnalytics.trackHostStoryClipImpression(sid, src)
            }
            val analytics = remember(tracker) {
                com.tamixa.ui.screen.StoryAnalyticsCallbacks(
                    onStoryStarted = { s, pos -> tracker.onStoryStarted(s, pos) },
                    onProgress = { s, p, pos -> tracker.onProgress(s, p, pos) },
                    onCompleted = { s, pos -> tracker.onCompleted(s, pos) },
                    onStoppedEarly = { s, pos -> tracker.onStoppedEarly(s, pos) }
                )
            }
            val hasMissionContent =
                !story?.postStoryMission.isNullOrBlank() || !story?.postStoryResourceUrl.isNullOrBlank()
            // A scene without a question continues with its next scene (after Tamixa's doubt, if it has one).
            // The player starts as a placeholder (no URL yet) and is replaced once the scene's audio URL is known; the
            // scene loop below must read the current one, or it waits forever on the placeholder's progress (0).
            val sceneController by androidx.compose.runtime.rememberUpdatedState(controller)
            /** Interactive stories: saves the scene to resume at, finished activities and (at the end) completion. */
            val saveInteractiveProgress: (String?, Boolean?) -> Unit = { segmentId, completed ->
                val s = story
                if (s != null && effectiveInteractiveMode) {
                    val activities = learning.completedActivities.toList()
                    val pos = (overallProgress * overallDurationSeconds).toInt()
                    scope.launch { storyApi.saveInteractiveProgress(s.id, storySource, pos, segmentId, activities, completed) }
                }
            }
            val continueToNextScene: (String) -> Unit = { next ->
                learning.doubtVisible = false
                learning.activityVisible = false
                play.sceneHeard(interactiveStoryGraph?.segments?.get((currentSegmentId ?: interactiveStoryGraph?.startSegmentId).orEmpty()))
                playedSegmentIds = playedSegmentIds + (currentSegmentId ?: interactiveStoryGraph?.startSegmentId).orEmpty()
                playedSegmentSeconds += interactiveTimeline?.clipSeconds((currentSegmentId ?: interactiveStoryGraph?.startSegmentId).orEmpty()) ?: playbackDurationSeconds
                currentSegmentId = next
                interactiveSegmentEpoch++
                saveInteractiveProgress(next, null)
            }
            /** The scene's activity is still to be played (not shown in this playback, not finished before). */
            val activityPending: (com.tamixa.ui.edu.InteractiveSegment, String) -> Boolean = { seg, segId ->
                interactiveStoryGraph?.activitySegmentOf(seg) != null && learning.shouldOpenActivity(segId, seg.activitySegmentId)
            }
            LaunchedEffect(
                effectiveInteractiveMode,
                interactiveStoryGraph,
                currentSegmentId,
                interactiveSegmentEpoch,
                story?.id,
                hasMissionContent,
            ) {
                if (!effectiveInteractiveMode || interactiveStoryGraph == null) return@LaunchedEffect
                var stoppedNearEndPolls = 0
                var endSaved = false
                // How long this scene's clip has really been playing: a scene only counts as ended once most of its
                // clip was heard (or skipped), so a stale or misreported position can never open the activity (with
                // its own voice) while the narration is still playing.
                var playedMs = 0L
                sceneSkippedMs = 0L
                while (true) {
                    delay(400)
                    if (sceneController.isPlaying) playedMs += 400
                    val segId = currentSegmentId ?: interactiveStoryGraph.startSegmentId
                    val seg = interactiveStoryGraph.segments[segId] ?: continue
                    // A scene's question comes once its clip has played to the end, so its last words are heard;
                    // the story then continues with the chosen scene. Ended: the player reports ~1, or playback
                    // stopped within the last few percent for over a second (an estimated MP3 length can leave
                    // the final position just short of 1).
                    val nearEnd = sceneController.progress >= SCENE_NEAR_END_PROGRESS
                    stoppedNearEndPolls = if (nearEnd && !sceneController.isPlaying) stoppedNearEndPolls + 1 else 0
                    val clipMs = sceneController.durationMillis
                    // Spoken narration takes well over 5 s per 100 characters; also guards a misreported clip length.
                    val minByTextMs = seg.text.length * 50L
                    val heardEnough = (clipMs <= 0L || playedMs + sceneSkippedMs >= clipMs * 8 / 10) &&
                        playedMs + sceneSkippedMs >= minByTextMs
                    val clipEnded = (sceneController.progress >= SCENE_END_PROGRESS || stoppedNearEndPolls >= 3) && heardEnough
                    if (clipEnded && stoppedNearEndPolls <= 1) {
                        com.tamixa.util.TamixaLog.i(
                            "InteractivePlayer",
                            "scene ended seg=$segId choices=${seg.choices.size} next=${seg.autoNextSegmentId} " +
                                "doubt=${seg.doubtSegmentId} learning=${seg.isLearningQuestion} " +
                                "overlay=$choiceOverlayVisible learn=${learning.learnVisible} doubtOpen=${learning.doubtVisible}",
                        )
                    }
                    if (seg.choices.isNotEmpty()) {
                        if (clipEnded && !choiceOverlayVisible && !learning.learnVisible && learning.reply == null) {
                            // Learning question with an explanation: the narrator reads it first (once per scene).
                            val hasLearn = seg.learnSegmentId?.let { interactiveStoryGraph.segments[it] } != null
                            if (hasLearn && learning.learnShownFor != segId) {
                                learning.learnShownFor = segId
                                learning.learnVisible = true
                            } else {
                                choiceOverlayVisible = true
                            }
                            if (sceneController.isPlaying) sceneController.playPause()
                        }
                    } else if (play.nextSceneOf(seg) != null) {
                        if (clipEnded && !learning.doubtVisible && !learning.activityVisible) {
                            if (seg.doubtSegmentId != null && play.allowsCompanion && learning.doubtShownFor != segId) {
                                // Tamixa pops up with her doubt; the narrator explains; then the activity (if any)
                                // or the next scene.
                                learning.doubtShownFor = segId
                                learning.doubtVisible = true
                                if (sceneController.isPlaying) sceneController.playPause()
                            } else if (activityPending(seg, segId)) {
                                // Activity without a doubt before it: Tamixa introduces it to the child.
                                learning.openActivity(segId)
                                if (sceneController.isPlaying) sceneController.playPause()
                            } else if (sceneQueue == null) {
                                play.nextSceneOf(seg)?.let(continueToNextScene)
                            }
                            // Scene queue: the player goes on to the next scene by itself (followed below).
                        }
                    } else if (clipEnded && !learning.activityVisible && activityPending(seg, segId)) {
                        // An activity after the last scene (e.g. a closing puzzle), before the stars.
                        learning.openActivity(segId)
                        if (sceneController.isPlaying) sceneController.playPause()
                    } else if (
                        clipEnded && !learning.activityVisible && !learning.starsShown &&
                        interactiveStoryGraph.learningQuestionCount > 0
                    ) {
                        // End of a learning story: stars first, then the mission card (if any).
                        learning.starsShown = true
                        learning.starsVisible = true
                        if (sceneController.isPlaying) sceneController.playPause()
                    } else if (clipEnded && play.isPlay && !learning.activityVisible && play.nextSceneOf(seg) == null) {
                        // "Play the story" ending: the ending card (endings found, shared moments, play as …).
                        if (play.reachedEnd(segId, seg) && sceneController.isPlaying) sceneController.playPause()
                    } else if (
                        clipEnded && !learning.activityVisible && !learning.starsVisible && hasMissionContent && !missionOverlayVisible
                    ) {
                        if (missionPromptShownForSegmentId != segId) {
                            missionPromptShownForSegmentId = segId
                            missionOverlayVisible = true
                            if (sceneController.isPlaying) sceneController.playPause()
                        }
                    }
                    // The last scene (and its activity) is done: the story is finished; next time it starts over.
                    val ending = seg.choices.isEmpty() &&
                        play.nextSceneOf(seg) == null
                    if (!endSaved && clipEnded && ending && !learning.activityVisible && !activityPending(seg, segId)) {
                        endSaved = true
                        com.tamixa.util.TamixaLog.i("InteractivePlayer", "story finished at $segId")
                        saveInteractiveProgress(segId, true)
                    }
                }
            }
            // Scene queue: the player went on to the next scene by itself; the screen follows (scene heard, subtitles,
            // pictures, saved progress), the same as when a scene ends in the one-clip-per-scene player.
            LaunchedEffect(sceneQueue, controller.currentItemIndex) {
                val queue = sceneQueue ?: return@LaunchedEffect
                val index = controller.currentItemIndex
                val now = queue.getOrNull(index) ?: return@LaunchedEffect
                val shown = currentSegmentId ?: interactiveStoryGraph?.startSegmentId
                if (now != shown && queue.indexOf(shown) == index - 1) continueToNextScene(now)
            }
            // Scene queue: the screen moved to another of its scenes (e.g. starting over): the player jumps there.
            LaunchedEffect(sceneQueue, currentSegmentId, interactiveSegmentEpoch) {
                val queue = sceneQueue ?: return@LaunchedEffect
                val index = queue.indexOf(currentSegmentId ?: interactiveStoryGraph?.startSegmentId)
                if (index >= 0 && index != sceneController.currentItemIndex && sceneController.isReady) {
                    sceneController.playItem(index)
                }
            }
            val playbackSubtitle = remember(story?.id, story?.theme, story?.category, story?.title, storySource) {
                story?.let { com.tamixa.ui.listenerPlaybackSubtitle(it, storySource) }
            }
            if (showUpgradeDialog) {
                AlertDialog(
                    onDismissRequest = { showUpgradeDialog = false },
                    shape = TamixaDialogDefaults.shape,
                    containerColor = MaterialTheme.colorScheme.surface,
                    title = {
                        Text(
                            Strings.premiumVoiceTitle(),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    text = {
                        Text(
                            Strings.premiumVoiceMessage(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showUpgradeDialog = false
                                navController.navigate(Screen.Subscription.route)
                            },
                            shape = RoundedCornerShape(TamixaDesignTokens.buttonRadius)
                        ) { Text(Strings.upgrade()) }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            showUpgradeDialog = false
                            selectedVoice = TamixaConstants.VOICE_PROFILE_DEFAULT
                        }) { Text(Strings.cancel()) }
                    }
                )
            }
            com.tamixa.platform.PlatformBackHandler {
                    com.tamixa.util.TamixaLog.w("InteractivePlayer", "leaving player: system back", Throwable("player leave trace"))
                scope.launch {
                    val s = story
                    if (s != null) {
                        val pos = (overallProgress * overallDurationSeconds).toInt().coerceAtLeast(0)
                        if (overallProgress < 0.99f) {
                            tracker.onStoppedEarly(s, pos)
                        }
                        delay(400)
                    }
                    storyViewModel.loadRecentPlayback(TamixaConstants.RECENT_PLAYBACK_LIMIT, prefLang)
                    navController.popBackStack()
                }
            }
            if (showSleepTimerDialog) {
                AlertDialog(
                    onDismissRequest = { showSleepTimerDialog = false },
                    shape = TamixaDialogDefaults.shape,
                    containerColor = MaterialTheme.colorScheme.surface,
                    title = {
                        Text(
                            Strings.sleepTimer(),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    text = {
                        Column {
                            Text(
                                Strings.sleepTimerHint(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            TamixaConstants.SLEEP_TIMER_PRESETS.forEach { min ->
                                TextButton(onClick = {
                                    controller.setSleepTimer(min)
                                    showSleepTimerDialog = false
                                }) { Text(Strings.minutesShort(min)) }
                            }
                            TextButton(onClick = {
                                controller.setSleepTimer(0)
                                showSleepTimerDialog = false
                            }) { Text(Strings.cancelTimer()) }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showSleepTimerDialog = false }) { Text(Strings.cancel()) }
                    }
                )
            }
            Box(modifier = Modifier.fillMaxSize()) {
            // "Play the story" decision: the story stays visible behind the choices, softly blurred.
            Box(modifier = Modifier.fillMaxSize().blur(if (play.isPlay && choiceOverlayVisible) 10.dp else 0.dp)) {
            AudioPlayerScreen(
                story = story,
                playbackSubtitle = playbackSubtitle,
                showInteractivePracticeChip = effectiveInteractiveMode,
                interactiveSceneTranscript = currentInteractiveSegment?.text,
                playbackUsesDeviceTts = isTtsFile,
                wordTimings = streamWordTimings,
                isPlayerReady = controller.isReady,
                isPlaying = controller.isPlaying,
                onPlayPause = controller::playPause,
                onRewind = { controller.rewind(); sceneSkippedMs = (sceneSkippedMs - TamixaConstants.SEEK_MS).coerceAtLeast(0L) },
                onFastForward = { controller.fastForward(); sceneSkippedMs += TamixaConstants.SEEK_MS },
                apiBaseUrl = apiBaseUrl,
                storytellingAvatarUrl = if (avatarVideoResult == null || avatarVideoSurfaceFailed) streamAvatarUrl else null,
                storytellingAvatarVideoContent = if (!avatarVideoSurfaceFailed && avatarVideoResult != null) {
                    avatarVideoResult.let { r ->
                        { com.tamixa.platform.AvatarVideoSurface(player = r.player, modifier = Modifier.fillMaxSize()) }
                    }
                } else null,
                hostStoryClipVideoContent = if (hostClipVideoUrlForPlayer != null && hostClipVideoResult.player != null) {
                    {
                        com.tamixa.platform.AvatarVideoSurface(
                            player = hostClipVideoResult.player,
                            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                        )
                    }
                } else null,
                onNavigateToVoiceUpload = {
                    voiceViewModel.setReturnToStory(storyId, storySource)
                    navController.navigate(Screen.VoiceUpload.route) { launchSingleTop = true }
                },
                onNavigateToMyVoiceAndAvatar = {
                    voiceViewModel.setReturnToStory(storyId, storySource)
                    avatarViewModel.setReturnToStory(storyId, storySource)
                    navController.navigate(Screen.MyVoiceAndAvatar.route) { launchSingleTop = true }
                },
                hasAvatarAvailable = hasAvatarVideo,
                avatarStatus = streamAvatarStatus,
                playbackMode = selectedPlaybackMode,
                isPremiumForVoice = subscription?.isActive == true,
                onNavigateToSubscription = { navController.navigate(Screen.Subscription.route) },
                onBack = {
                    com.tamixa.util.TamixaLog.w("InteractivePlayer", "leaving player: back arrow", Throwable("player leave trace"))
                    scope.launch {
                        val s = story
                        if (s != null) {
                            val pos = (overallProgress * overallDurationSeconds).toInt().coerceAtLeast(0)
                            if (overallProgress < 0.99f) {
                                tracker.onStoppedEarly(s, pos)
                            }
                            delay(400)
                        }
                        storyViewModel.loadRecentPlayback(TamixaConstants.RECENT_PLAYBACK_LIMIT, prefLang)
                        navController.popBackStack()
                    }
                },
                progress = controller.progress,
                storyProgress = storyProgress,
                storyDurationSeconds = storyDurationSeconds,
                questionMarks = interactiveQuestionMarks,
                onSleepTimer = { showSleepTimerDialog = true },
                onDownload = if (hasAvatarVideo && streamAvatarVideoUrl != null) {
                    { controller.download(streamAvatarVideoUrl!!, "story_${story?.id ?: 0}_avatar", "video/mp4") }
                } else if (hasRealAudio && currentStreamUrl != null) {
                    { controller.download(currentStreamUrl, "story_${story?.id ?: 0}", "audio/mpeg") }
                } else null,
                onShare = { controller.share() },
                bottomNavSelectedTab = if (storySource == TamixaConstants.STORY_SOURCE_LIBRARY) TamixaTab.Library else TamixaTab.Home,
                onBottomNavHome = {
                    com.tamixa.util.TamixaLog.w("InteractivePlayer", "leaving player: bottom nav home", Throwable("player leave trace"))
                    scope.launch {
                        story?.let { s ->
                            val pos = (overallProgress * overallDurationSeconds).toInt().coerceAtLeast(0)
                            if (overallProgress < 0.99f) tracker.onStoppedEarly(s, pos)
                        }
                        storyViewModel.loadRecentPlayback(TamixaConstants.RECENT_PLAYBACK_LIMIT, prefLang)
                        navController.navigate(Screen.Dashboard.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } }
                    }
                },
                onBottomNavLibrary = {
                    com.tamixa.util.TamixaLog.w("InteractivePlayer", "leaving player: bottom nav categories", Throwable("player leave trace"))
                    scope.launch {
                        story?.let { s ->
                            val pos = (overallProgress * overallDurationSeconds).toInt().coerceAtLeast(0)
                            if (overallProgress < 0.99f) tracker.onStoppedEarly(s, pos)
                        }
                        storyViewModel.loadRecentPlayback(TamixaConstants.RECENT_PLAYBACK_LIMIT, prefLang)
                        navController.navigate(Screen.Library.withHub()) {
                            popUpTo(Screen.Dashboard.route) { inclusive = false }
                        }
                    }
                },
                onBottomNavFunAndLearn = {
                    com.tamixa.util.TamixaLog.w("InteractivePlayer", "leaving player: bottom nav fun", Throwable("player leave trace"))
                    scope.launch {
                        story?.let { s ->
                            val pos = (overallProgress * overallDurationSeconds).toInt().coerceAtLeast(0)
                            if (overallProgress < 0.99f) tracker.onStoppedEarly(s, pos)
                        }
                        storyViewModel.loadRecentPlayback(TamixaConstants.RECENT_PLAYBACK_LIMIT, prefLang)
                        navController.navigate(Screen.ShortContent.route) {
                            popUpTo(Screen.Dashboard.route) { inclusive = false }
                        }
                    }
                },
                onBottomNavProfile = {
                    com.tamixa.util.TamixaLog.w("InteractivePlayer", "leaving player: bottom nav profile", Throwable("player leave trace"))
                    scope.launch {
                        story?.let { s ->
                            val pos = (overallProgress * overallDurationSeconds).toInt().coerceAtLeast(0)
                            if (overallProgress < 0.99f) tracker.onStoppedEarly(s, pos)
                        }
                        storyViewModel.loadRecentPlayback(TamixaConstants.RECENT_PLAYBACK_LIMIT, prefLang)
                        navController.navigate(Screen.Profile.route) {
                            popUpTo(Screen.Dashboard.route) { inclusive = false }
                        }
                    }
                },
                onRemix = { id, instruction ->
                    storyViewModel.remixStory(id, instruction) { newStory ->
                        navController.popBackStack()
                        navController.navigate(Screen.AudioPlayer.withId(newStory.id, TamixaConstants.STORY_SOURCE_GENERATED))
                    }
                },
                analytics = analytics,
                isLoading = audioPlayerPageLoading,
                loadingMessage = if (streamUrlLoading) Strings.preparingAudio() else null,
                loadError = streamUrlError,
                onRetryLoad = if (streamUrlError != null) { { streamUrlError = null; failedStreamUrl = null; streamLoadRetryTrigger++ } } else null,
                selectedVoice = selectedVoice,
                onVoiceAndModeChange = { newVoice, newMode ->
                    selectedVoice = newVoice
                    selectedPlaybackMode = newMode
                    story?.id?.let { sid ->
                        scope.launch { storyApi.setVoicePreference(sid, storySource, newVoice, newMode) }
                    }
                },
                availableVoices = availableVoices,
                durationSeconds = playbackDurationSeconds,
                // Interactive picture-book: the current scene's own picture while it is narrated.
                narrativeScenes = (if (effectiveInteractiveMode) currentInteractiveSegment?.pictureBookShots { ApiConfig.resolveCoverUrl(apiBaseUrl, it) } else null)
                    ?: streamNarrativeScenes,
                storyArtPersonalizationOptIn = settingsState.storyArtPersonalizationOptIn,
                isFavorite = story?.let { s -> favorites.any { it.id == s.id } } == true,
                onFavoriteToggle = story?.let { s ->
                    {
                        val src = if (s.parentId == 0L) TamixaConstants.STORY_SOURCE_LIBRARY else TamixaConstants.STORY_SOURCE_GENERATED
                        val fav = favorites.any { it.id == s.id }
                        if (fav) {
                            storyViewModel.removeFavorite(s.id) {
                                appAnalytics.trackFavoriteRemove(s.id, src)
                            }
                        } else {
                            storyViewModel.addFavorite(s.id, src) {
                                appAnalytics.trackFavoriteAdd(s.id, src)
                            }
                        }
                    }
                },
                onAddToList = story?.let { s ->
                    {
                        val src = if (s.parentId == 0L) TamixaConstants.STORY_SOURCE_LIBRARY else TamixaConstants.STORY_SOURCE_GENERATED
                        if (favorites.any { it.id == s.id }) {
                            appMessageNotifier.show(Strings.playerAlreadyInListSnackbar())
                        } else {
                            storyViewModel.addFavorite(s.id, src) {
                                appMessageNotifier.show(Strings.playerAddedToListSnackbar())
                                appAnalytics.trackFavoriteAdd(s.id, src)
                            }
                        }
                    }
                },
                onVolumeClick = null,
                // Interactive stories: "Need help?" sits in the player's top bar next to the ⋮ menu (it used to cover it).
                topBarAction = if (effectiveInteractiveMode && story != null) {
                    {
                        Surface(
                            onClick = {
                                story?.let { s ->
                                    appAnalytics.trackCrisisHelpSosTap(s.id, storySource, prefLang)
                                }
                                navController.navigate(Screen.CrisisNavigator.route)
                            },
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.95f),
                        ) {
                            Text(
                                text = Strings.crisisHelpSosChip(),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                } else null,
                onOpenQuiz = story?.childId?.takeIf { it > 0L }?.let { cid ->
                    {
                        navController.navigate(Screen.Quiz.withIds(storyId, cid))
                    }
                }
            )
            }
            // "Play the story": only the choices the remembered facts allow.
            val segmentChoices = play.choicesOf(currentInteractiveSegment)
            // While a part plays, have the server make the possible next parts in the parent's voice, so a choice
            // doesn't wait for them. Parts already made are reused by the server, so this costs nothing on replay.
            LaunchedEffect(effectiveInteractiveMode, interactiveStoryGraph, currentSegmentId, ownVoiceForSegments) {
                val graph = interactiveStoryGraph ?: return@LaunchedEffect
                val voice = ownVoiceForSegments ?: return@LaunchedEffect
                val id = story?.id ?: return@LaunchedEffect
                if (!effectiveInteractiveMode) return@LaunchedEffect
                val current = graph.segments[currentSegmentId ?: graph.startSegmentId] ?: return@LaunchedEffect
                current.choices.map { it.nextSegmentId }.distinct()
                    .filter { it !in ownVoiceSegmentUrls && graph.segments.containsKey(it) }
                    .forEach { next ->
                        val own = storyApi.getInteractiveSegmentVoiceUrl(id, prefLang, next, voice)
                        if (own is StoryApi.StreamUrlResult.Url) {
                            ownVoiceSegmentUrls[next] = ApiConfig.resolveAudioUrl(apiBaseUrl, own.url) ?: own.url
                        }
                    }
            }
            LaunchedEffect(choiceOverlayVisible, segmentChoices, interactiveStoryGraph, apiBaseUrl) {
                if (!choiceOverlayVisible || segmentChoices.isNullOrEmpty() || interactiveStoryGraph == null) return@LaunchedEffect
                val resolved = segmentChoices.mapNotNull { ch ->
                    val seg = interactiveStoryGraph.segments[ch.nextSegmentId] ?: return@mapNotNull null
                    val raw = seg.audioUrl.trim()
                    // Same resolution as playback: also maps localhost links to the host the device can reach.
                    if (raw.isBlank()) null else ApiConfig.resolveAudioUrl(apiBaseUrl, raw) ?: raw
                }
                if (resolved.isNotEmpty()) storyApi.prefetchInteractiveSegmentAudio(resolved)
            }
            // Question picture: fetched while the scene plays so the popup opens with it.
            val questionImageUrl = currentInteractiveSegment?.imageUrl?.trim()?.takeIf { it.isNotBlank() }
                ?.let { ApiConfig.resolveCoverUrl(apiBaseUrl, it) }
            LaunchedEffect(questionImageUrl) {
                com.tamixa.ui.components.prefetchStoryCover(questionImageUrl)
            }
            // Voice answers (parent setting, off until a parent agrees): the recording goes to the server and is not kept.
            val voiceAnswerRecorder = com.tamixa.ui.edu.rememberVoiceAnswerRecorder()
            val voiceAnswerInput = remember(voiceAnswerRecorder, settingsState.voiceAnswersEnabled, story?.id, effectiveSegmentId, prefLang) {
                val rec = voiceAnswerRecorder
                val sid = story?.id
                val segmentId = effectiveSegmentId
                if (!settingsState.voiceAnswersEnabled || rec == null || sid == null || segmentId.isNullOrBlank()) {
                    null
                } else {
                    com.tamixa.ui.edu.VoiceAnswerInput(rec) { audio ->
                        storyApi.sendInteractiveVoiceAnswer(sid, prefLang, segmentId, audio)
                            ?.let { com.tamixa.ui.edu.VoiceAnswerOutcome(it.choiceId, it.heardText) }
                    }
                }
            }
            // Continues the story with [ch]'s next scene (records the choice for life-skill analytics).
            val advanceWithChoice: (com.tamixa.ui.edu.InteractiveChoice) -> Unit = { ch ->
                    choiceOverlayVisible = false
                    learning.reply = null
                    val segKey = effectiveSegmentId.orEmpty()
                    story?.let { st ->
                        appAnalytics.trackInteractiveBranch(st.id, storySource, prefLang)
                    }
                    scope.launch {
                        val cid = storyViewModel.firstEducationChildId()
                        val st = story
                        if (cid != null && st != null) {
                            val ok = storyApi.recordLifeSkillChoice(
                                libraryStoryId = st.id,
                                childId = cid,
                                segmentId = segKey,
                                choiceId = ch.id,
                                skillDeltas = ch.skillDeltas,
                            )
                            if (ok) storyViewModel.bumpLifeSkillCountersRefresh()
                        }
                    }
                    play.choiceMade(currentInteractiveSegment, segKey, ch)
                    playedSegmentIds = playedSegmentIds + segKey
                    playedSegmentSeconds += interactiveTimeline?.clipSeconds(segKey) ?: playbackDurationSeconds
                    currentSegmentId = ch.nextSegmentId
                    interactiveSegmentEpoch++
                    saveInteractiveProgress(ch.nextSegmentId, null)
            }
            // Learning question: the character replies first (see the reply card); other questions continue at once.
            val onInteractiveChoice: (com.tamixa.ui.edu.InteractiveChoice) -> Unit = { ch ->
                if (currentInteractiveSegment?.isLearningQuestion == true) {
                    choiceOverlayVisible = false
                    learning.answer(effectiveSegmentId.orEmpty(), ch)
                } else {
                    advanceWithChoice(ch)
                }
            }
            com.tamixa.ui.edu.InteractiveLearningOverlays(
                graph = interactiveStoryGraph,
                currentSegment = currentInteractiveSegment,
                apiBaseUrl = apiBaseUrl,
                learnVisible = learning.learnVisible,
                replyChoice = learning.reply,
                starsVisible = learning.starsVisible,
                correctFirstTry = learning.firstTryCorrect.size,
                onAnswerNow = {
                    learning.learnVisible = false
                    choiceOverlayVisible = true
                },
                onReplyContinue = { ch ->
                    if (ch.correct == true && ch.nextSegmentId.isNotBlank()) {
                        advanceWithChoice(ch)
                    } else {
                        // Wrong answer (or a correct answer that ends the story here): ask the question again.
                        learning.reply = null
                        choiceOverlayVisible = ch.correct != true
                    }
                },
                onStarsDone = { learning.starsVisible = false },
                answerVisible = choiceOverlayVisible && currentInteractiveSegment?.isLearningQuestion == true,
                voice = voiceAnswerInput,
                onAnswer = onInteractiveChoice,
                doubtVisible = learning.doubtVisible,
                onDoubtDone = {
                    val sceneId = effectiveSegmentId.orEmpty()
                    if (currentInteractiveSegment?.let { activityPending(it, sceneId) } == true) {
                        // After the explanation: "now I understand — can you help?"
                        learning.openActivity(sceneId)
                    } else {
                        currentInteractiveSegment?.let(play::nextSceneOf)?.let(continueToNextScene)
                            ?: run { learning.doubtVisible = false }
                    }
                },
                wrongAnswers = learning.wrongAnswers[effectiveSegmentId.orEmpty()] ?: 0,
                activityVisible = learning.activityVisible,
                onActivityDone = { result ->
                    learning.activityDone(effectiveSegmentId.orEmpty(), currentInteractiveSegment?.activitySegmentId, result)
                    // Next scene (saves progress); after the last scene the loop goes on to the stars / end.
                    currentInteractiveSegment?.let(play::nextSceneOf)?.let(continueToNextScene)
                        ?: saveInteractiveProgress(effectiveSegmentId, null)
                },
            )
            // "Play the story": decision picture (tap an object — no question, no hint), ending card, transformation.
            val pictureShowsChoices = com.tamixa.ui.edu.play.PlayTheStoryOverlays(
                session = play,
                segmentId = effectiveSegmentId,
                currentSegment = currentInteractiveSegment,
                choicesOpen = choiceOverlayVisible,
                choices = segmentChoices,
                pictureUrl = questionImageUrl,
                apiBaseUrl = apiBaseUrl,
                onChoice = onInteractiveChoice,
                onPlayAs = { characterId ->
                    story?.id?.let { sid ->
                        // Playing again as the same character keeps "Play as me"; another character is played as drawn.
                        val asMe = playAsMe && characterId == play.character?.id
                        navController.navigate(Screen.AudioPlayer.withId(sid, TamixaConstants.STORY_SOURCE_LIBRARY, characterId, asMe)) {
                            popUpTo("audio/{storyId}?storySource={storySource}&character={character}&me={me}") { inclusive = true }
                        }
                    }
                },
                onDone = { navController.popBackStack() },
            )
            if (!pictureShowsChoices && choiceOverlayVisible && !segmentChoices.isNullOrEmpty() && currentInteractiveSegment?.isLearningQuestion != true) {
                if (questionImageUrl != null) {
                    com.tamixa.ui.edu.InteractiveQuestionCard(
                        question = currentInteractiveSegment?.questionText(),
                        imageUrl = questionImageUrl,
                        choices = segmentChoices,
                        onChoice = onInteractiveChoice,
                        voice = voiceAnswerInput,
                    )
                } else {
                    com.tamixa.ui.edu.InteractiveChoiceOverlay(
                        choices = segmentChoices,
                        overlayStyle = interactiveStoryGraph?.overlayStyle,
                        onChoice = onInteractiveChoice,
                        voice = voiceAnswerInput,
                    )
                }
            }
            if (missionOverlayVisible && hasMissionContent) {
                com.tamixa.ui.edu.MissionCardOverlay(
                    missionText = story?.postStoryMission,
                    resourceUrl = story?.postStoryResourceUrl,
                    onDismiss = { missionOverlayVisible = false },
                    onOpenResource = { com.tamixa.platform.openUrl(it) },
                )
            }
            }
        }
        composable(Screen.MyVoiceAndAvatar.route) {
            val localMediaSync: com.tamixa.repository.LocalMediaSyncRepository = koinInject()
            LaunchedEffect(Unit) {
                voiceViewModel.loadProfiles()
                voiceViewModel.loadVoiceConsent()
            }
            val hasVoiceConsent by voiceViewModel.hasVoiceConsent.collectAsState()
            val hasMyVoice = (profilesState as? UiState.Success)?.data?.isNotEmpty() == true
            MyVoiceAndAvatarScreen(
                onNavigateToVoice = { navController.navigate(Screen.VoiceUpload.route) { popUpTo(Screen.MyVoiceAndAvatar.route) { inclusive = true } } },
                onNavigateToAvatar = { navController.navigate(Screen.AvatarUpload.route) { popUpTo(Screen.MyVoiceAndAvatar.route) { inclusive = true } } },
                onNavigateToHome = { navController.navigate(Screen.Dashboard.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToLibrary = { navController.navigate(Screen.Library.withHub()) },
                onNavigateToShortContent = { navController.navigate(Screen.ShortContent.route) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                onBack = { navController.popBackStack() },
                isPremiumForVoice = subscription?.isActive == true,
                isPremiumForAvatar = subscription?.isActive == true,
                onNavigateToSubscription = { navController.navigate(Screen.Subscription.route) },
                hasMyVoice = hasMyVoice,
                onBackToStory = if (voiceViewModel.hasReturnToStory()) { { navController.popBackStack() } } else null,
                allowLocalRecordingTest = com.tamixa.platform.isLocalVoiceRecordingTestEnabled(),
                hasVoiceConsent = hasVoiceConsent,
                onGiveVoiceConsent = { voiceViewModel.giveVoiceConsent() },
                onSyncLocalMedia = {
                    if (localMediaSync.syncPending().voiceLimitReached) {
                        appMessageNotifier.show(Strings.voiceLimitReachedKeepOnPhone())
                    }
                },
                onDeleteVoiceRecording = { recording ->
                    val outcome = localMediaSync.deleteVoiceRecording(recording)
                    when (outcome) {
                        // A server delete still queued (offline) finishes on its own; the user just sees it deleted.
                        com.tamixa.repository.RecordingDeleteOutcome.DELETED_EVERYWHERE,
                        com.tamixa.repository.RecordingDeleteOutcome.CLOUD_DELETE_PENDING ->
                            appMessageNotifier.show(Strings.recordingDeleted())
                        com.tamixa.repository.RecordingDeleteOutcome.IN_USE ->
                            appMessageNotifier.show(Strings.voiceInUseCannotDelete())
                        com.tamixa.repository.RecordingDeleteOutcome.OFFLINE ->
                            appMessageNotifier.show(Strings.noInternetConnection())
                        com.tamixa.repository.RecordingDeleteOutcome.FAILED -> appMessageNotifier.showError()
                    }
                }
            )
        }
        composable(Screen.VoiceUpload.route) {
            val apiBaseUrl: String = koinInject(named("apiBaseUrl"))
            val localMediaSync: com.tamixa.repository.LocalMediaSyncRepository = koinInject()
            val savedVoicePlayback by voiceViewModel.savedPlayback.collectAsState()
            val deletingVoiceProfileIds by voiceViewModel.deletingProfileIds.collectAsState()
            val hasVoiceConsent by voiceViewModel.hasVoiceConsent.collectAsState()
            LaunchedEffect(Unit) { voiceViewModel.loadVoiceConsent() }
            val myStories by storyViewModel.myStories.collectAsState()
            LaunchedEffect(Unit) { storyViewModel.loadMyStories() }
            LaunchedEffect(uploadState) {
                if (uploadState is UiState.Success && (uploadState as UiState.Success).data.id > 0) {
                    voiceViewModel.getAndClearReturnToStory()?.let { _ ->
                        voiceViewModel.notifyVoiceUploadCompleted()
                        navController.popBackStack()
                    }
                }
            }
            VoiceUploadScreen(
                uploadState = uploadState,
                profilesState = profilesState,
                voiceStories = myStories,
                onUpload = { bytes, name -> voiceViewModel.uploadVoice(bytes, name) },
                onLoadProfiles = { voiceViewModel.loadProfiles() },
                onStoryClick = { story ->
                    navController.navigate(Screen.AudioPlayer.withId(story.id, TamixaConstants.STORY_SOURCE_GENERATED))
                },
                onBack = { navController.popBackStack() },
                isPremium = subscription?.isActive == true,
                onUpgradeClick = { navController.navigate(Screen.Subscription.route) },
                apiBaseUrl = apiBaseUrl,
                onNavigateToHome = { navController.navigate(Screen.Dashboard.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToAvatar = { navController.navigate(Screen.AvatarUpload.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToVoice = { },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToMyVoiceAndAvatarHub = { navController.navigate(Screen.MyVoiceAndAvatar.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToLibrary = { navController.navigate(Screen.Library.withHub()) },
                onNavigateToShortContent = { navController.navigate(Screen.ShortContent.route) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                savedPlayback = savedVoicePlayback,
                onPlayProfile = { id -> voiceViewModel.playSavedProfile(id) },
                onStopProfile = { voiceViewModel.stopSavedPlayback() },
                allowLocalRecordingTest = com.tamixa.platform.isLocalVoiceRecordingTestEnabled(),
                onDeleteProfile = { id -> voiceViewModel.deleteProfile(id) { localMediaSync.deleteServerVoice(it) } },
                deletingProfileIds = deletingVoiceProfileIds,
                hasVoiceConsent = hasVoiceConsent,
                onGiveVoiceConsent = { voiceViewModel.giveVoiceConsent() }
            )
        }
        composable(Screen.AvatarUpload.route) {
            val apiBaseUrl: String = koinInject(named("apiBaseUrl"))
            val myStories by storyViewModel.myStories.collectAsState()
            LaunchedEffect(Unit) { storyViewModel.loadMyStories() }
            LaunchedEffect(avatarUploadState) {
                if (avatarUploadState is UiState.Success && (avatarUploadState as UiState.Success).data.isNotBlank()) {
                    avatarViewModel.getAndClearReturnToStory()?.let { _ ->
                        navController.popBackStack()
                    }
                }
            }
            val launchImagePicker = rememberImagePickerLauncher { bytes, contentType ->
                bytes?.let { avatarViewModel.uploadAvatar(it, contentType ?: "image/jpeg") }
            }
            AvatarUploadScreen(
                uploadState = avatarUploadState,
                avatarUrl = avatarUrl,
                avatarStories = myStories,
                onUpload = { bytes, contentType -> avatarViewModel.uploadAvatar(bytes, contentType) },
                onPickImage = launchImagePicker,
                onDelete = { avatarViewModel.deleteAvatar() },
                onLoadAvatar = { avatarViewModel.loadAvatar() },
                onStoryClick = { story ->
                    navController.navigate(Screen.AudioPlayer.withId(story.id, TamixaConstants.STORY_SOURCE_GENERATED))
                },
                onBack = { navController.popBackStack() },
                apiBaseUrl = apiBaseUrl,
                onNavigateToHome = { navController.navigate(Screen.Dashboard.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToAvatar = { },
                onNavigateToVoice = { navController.navigate(Screen.VoiceUpload.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToMyVoiceAndAvatarHub = { navController.navigate(Screen.MyVoiceAndAvatar.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToLibrary = { navController.navigate(Screen.Library.withHub()) },
                onNavigateToShortContent = { navController.navigate(Screen.ShortContent.route) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) }
            )
        }
        composable(Screen.Subscription.route) {
            LaunchedEffect(Unit) { subscriptionViewModel.loadSubscription() }
            SubscriptionScreen(
                subscription = subscription,
                usage = usage,
                loading = subscriptionLoading,
                loadError = subscriptionLoadError,
                canceling = subscriptionCanceling,
                appliedReferral = appliedReferral,
                referralError = referralError,
                onLoadSubscription = { subscriptionViewModel.loadSubscription() },
                onCancelSubscription = {
                    subscriptionViewModel.cancelSubscription {
                        // Optional: show snackbar or navigate
                    }
                },
                onApplyReferralCode = { subscriptionViewModel.applyReferralCode(it) },
                onClearReferralCode = { subscriptionViewModel.clearReferralCode() },
                onSubscribe = { referralCode ->
                    subscriptionViewModel.createCheckoutAndOpen(
                        referralCode,
                        onUrl = { url -> com.tamixa.platform.openUrl(url) },
                        onFallback = { com.tamixa.platform.openUrl(com.tamixa.platform.getSubscriptionWebUrl()) }
                    )
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Settings.route) {
            val settingsScope = rememberCoroutineScope()
            LaunchedEffect(Unit) { settingsViewModel.loadSettings() }
            SettingsScreen(
                languageCode = settingsState.languageCode.ifEmpty { TamixaConstants.DEFAULT_LANGUAGE },
                useSystemTheme = settingsState.useSystemTheme,
                darkMode = settingsState.darkMode,
                preferredVoiceProfile = settingsState.preferredVoiceProfile.ifEmpty { TamixaConstants.VOICE_PROFILE_DEFAULT },
                consentRecords = settingsState.consentRecords,
                exportJobs = settingsState.exportJobs,
                listeningProgress = settingsState.listeningProgress,
                settingsLoading = settingsState.settingsLoading,
                settingsLoadError = settingsState.settingsLoadError,
                exporting = settingsState.exporting,
                onPreferredVoiceChange = { settingsViewModel.setPreferredVoiceProfile(it) },
                storyArtPersonalizationOptIn = settingsState.storyArtPersonalizationOptIn,
                onStoryArtPersonalizationOptInChange = { settingsViewModel.setStoryArtPersonalizationOptIn(it) },
                voiceAnswersEnabled = settingsState.voiceAnswersEnabled,
                onVoiceAnswersEnabledChange = { settingsViewModel.setVoiceAnswersEnabled(it) },
                apiBaseUrlOverride = settingsState.apiBaseUrlOverride,
                subscriptionWebUrlOverride = settingsState.subscriptionWebUrlOverride,
                serverEnvironmentMessage = settingsState.serverEnvironmentMessage,
                serverEnvironmentError = settingsState.serverEnvironmentError,
                onApiBaseUrlOverrideChange = { settingsViewModel.setApiBaseUrlOverrideDraft(it) },
                onSubscriptionWebUrlOverrideChange = { settingsViewModel.setSubscriptionWebUrlOverrideDraft(it) },
                onSaveServerEnvironment = { settingsViewModel.saveServerEnvironment() },
                onClearServerEnvironment = { settingsViewModel.clearServerEnvironment() },
                onDismissServerEnvironmentMessage = { settingsViewModel.dismissServerEnvironmentMessage() },
                onLanguageChange = { code ->
                    settingsViewModel.setLanguage(code)
                    Strings.setLanguage(code)
                },
                onUseSystemThemeChange = { settingsViewModel.setUseSystemTheme(it) },
                onDarkModeChange = { settingsViewModel.setDarkMode(it) },
                themeMode = settingsState.themeMode,
                onThemeModeChange = { settingsViewModel.setThemeMode(it) },
                onLoadSettings = { settingsViewModel.loadSettings() },
                onRequestDataExport = { settingsViewModel.requestDataExport() },
                onOpenUrl = { url -> com.tamixa.platform.openUrl(url) },
                onLogout = {
                    appMessageNotifier.clear()
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        val root =
                            navController.graph.startDestinationRoute ?: Screen.Splash.route
                        popUpTo(root) { inclusive = true }
                    }
                },
                onDeleteAccount = {
                    settingsScope.launch {
                        authViewModel.deleteAccount()
                            .onSuccess {
                                authViewModel.logout()
                                navController.navigate(Screen.Login.route) {
                                    val root =
                                        navController.graph.startDestinationRoute
                                            ?: Screen.Splash.route
                                    popUpTo(root) { inclusive = true }
                                }
                            }
                            .onFailure { appMessageNotifier.showError() }
                    }
                },
                onBack = { navController.popBackStack() },
                onNavigateToVoiceUpload = { navController.navigate(Screen.VoiceUpload.route) },
                onNavigateToAvatarUpload = { navController.navigate(Screen.AvatarUpload.route) },
                onNavigateToSubscription = { navController.navigate(Screen.Subscription.route) },
                isPremiumForAvatar = subscription?.isActive == true,
                isPremiumForVoice = subscription?.isActive == true,
                onNavigateToHome = { navController.navigate(Screen.Dashboard.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToAvatar = { navController.navigate(Screen.AvatarUpload.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToVoice = { navController.navigate(Screen.VoiceUpload.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToSettings = { },
                onNavigateToMyVoiceAndAvatar = { navController.navigate(Screen.MyVoiceAndAvatar.route) { popUpTo(Screen.Dashboard.route) { inclusive = true } } },
                onNavigateToLibrary = { navController.navigate(Screen.Library.withHub()) },
                onNavigateToShortContent = { navController.navigate(Screen.ShortContent.route) },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) },
                onNavigateToCrisisHelp = {
                    navController.navigate(Screen.CrisisHelp.route(Screen.CrisisHelp.FROM_SETTINGS))
                },
            )
        }
        composable(
            route = Screen.CrisisHelp.route,
            arguments = listOf(
                navArgument(Screen.CrisisHelp.FROM_ARG) {
                    type = NavType.StringType
                    defaultValue = Screen.CrisisHelp.FROM_UNKNOWN
                },
            ),
        ) { crisisEntry ->
            val fromRaw = crisisEntry.arguments?.getString(Screen.CrisisHelp.FROM_ARG)
            val from = when (fromRaw) {
                Screen.CrisisHelp.FROM_LIB_SIM,
                Screen.CrisisHelp.FROM_SETTINGS,
                Screen.CrisisHelp.FROM_PLAYER,
                -> fromRaw
                else -> Screen.CrisisHelp.FROM_UNKNOWN
            }
            val appAnalyticsCrisis: AppAnalytics = koinInject()
            LaunchedEffect(from) { appAnalyticsCrisis.trackCrisisHelpOpen(from) }
            val preferencesPortCrisis: PreferencesPort = koinInject()
            var vaultInit by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(Unit) { vaultInit = preferencesPortCrisis.getCrisisSafetyVaultText() }
            when (val v = vaultInit) {
                null -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
                else -> CrisisHelpScreen(
                    initialVaultText = v,
                    onSaveVault = { text -> preferencesPortCrisis.setCrisisSafetyVaultText(text) },
                    onOpenUrl = { url -> com.tamixa.platform.openUrl(url) },
                    onBack = { navController.popBackStack() },
                    onNavigateToCrisisNavigator = {
                        navController.navigate(Screen.CrisisNavigator.route)
                    },
                )
            }
        }
        composable(Screen.CrisisNavigator.route) {
            val appAnalyticsNavigator: AppAnalytics = koinInject()
            CrisisNavigatorScreen(
                onBack = { navController.popBackStack() },
                onOpenFullDirectory = {
                    navController.navigate(Screen.CrisisHelp.route(Screen.CrisisHelp.FROM_PLAYER))
                },
                onOpenUrl = { url -> com.tamixa.platform.openUrl(url) },
                onTrackScreenView = { appAnalyticsNavigator.trackScreenView("crisis_navigator") },
            )
        }
        // ── Education routes ──────────────────────────────────────────────────
        composable(
            Screen.ReadingLevel.route,
            arguments = listOf(navArgument("childId") { type = NavType.LongType })
        ) { backStackEntry ->
            val childId = backStackEntry.arguments?.getLong("childId") ?: 0L
            val readingLevel by educationViewModel.readingLevel.collectAsState()
            val readingLevelLoading by educationViewModel.readingLevelLoading.collectAsState()
            val readingLevelError by educationViewModel.readingLevelError.collectAsState()
            LaunchedEffect(childId) {
                if (childId > 0L) educationViewModel.loadReadingLevel(childId)
            }
            ReadingLevelScreen(
                readingLevel = readingLevel,
                loading = readingLevelLoading,
                error = readingLevelError,
                onRetry = {
                    if (childId > 0L) educationViewModel.loadReadingLevel(childId)
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            Screen.Streak.route,
            arguments = listOf(navArgument("childId") { type = NavType.LongType })
        ) { backStackEntry ->
            val childId = backStackEntry.arguments?.getLong("childId") ?: 0L
            val streak by educationViewModel.streak.collectAsState()
            val loading by educationViewModel.streakLoading.collectAsState()
            val error by educationViewModel.streakError.collectAsState()
            LaunchedEffect(childId) { educationViewModel.loadStreak(childId) }
            StreakScreen(
                streak = streak,
                loading = loading,
                error = error,
                onRetry = { educationViewModel.loadStreak(childId) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            Screen.Vocabulary.route,
            arguments = listOf(navArgument("childId") { type = NavType.LongType })
        ) { backStackEntry ->
            val childId = backStackEntry.arguments?.getLong("childId") ?: 0L
            val progress by educationViewModel.vocabProgress.collectAsState()
            val learnedWords by educationViewModel.learnedWords.collectAsState()
            val suggestions by educationViewModel.suggestions.collectAsState()
            val loading by educationViewModel.vocabLoading.collectAsState()
            val error by educationViewModel.vocabError.collectAsState()
            LaunchedEffect(childId) { educationViewModel.loadVocabulary(childId) }
            VocabularyScreen(
                progress = progress,
                learnedWords = learnedWords,
                suggestions = suggestions,
                loading = loading,
                error = error,
                onRetry = { educationViewModel.loadVocabulary(childId) },
                onMarkLearned = { wordId -> educationViewModel.markWordLearned(childId, wordId) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            Screen.Classroom.route,
            arguments = listOf(navArgument("childId") { type = NavType.LongType })
        ) { backStackEntry ->
            val childId = backStackEntry.arguments?.getLong("childId") ?: 0L
            val classrooms by educationViewModel.classrooms.collectAsState()
            val loading by educationViewModel.classroomsLoading.collectAsState()
            val error by educationViewModel.classroomsError.collectAsState()
            val joinLoading by educationViewModel.joinLoading.collectAsState()
            val joinError by educationViewModel.joinError.collectAsState()
            val joinResult by educationViewModel.joinResult.collectAsState()
            LaunchedEffect(childId) { educationViewModel.loadClassrooms(childId) }
            ClassroomScreen(
                classrooms = classrooms,
                loading = loading,
                error = error,
                joinLoading = joinLoading,
                joinError = joinError,
                joinSuccess = joinResult,
                onRetry = { educationViewModel.loadClassrooms(childId) },
                onJoin = { code -> educationViewModel.joinClassroom(code, childId) },
                onClearJoin = { educationViewModel.clearJoinResult() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            Screen.Quiz.route,
            arguments = listOf(
                navArgument("storyId") { type = NavType.LongType },
                navArgument("childId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val storyId = backStackEntry.arguments?.getLong("storyId") ?: 0L
            val childId = backStackEntry.arguments?.getLong("childId") ?: 0L
            val quiz by educationViewModel.quiz.collectAsState()
            val result by educationViewModel.quizResult.collectAsState()
            val loading by educationViewModel.quizLoading.collectAsState()
            val error by educationViewModel.quizError.collectAsState()
            LaunchedEffect(storyId, childId) {
                educationViewModel.loadQuiz(storyId)
            }
            QuizScreen(
                quiz = quiz,
                result = result,
                loading = loading,
                error = error,
                quizChildId = childId,
                onSubmit = { answers ->
                    val q = quiz
                    if (q != null && childId != 0L) {
                        educationViewModel.submitQuiz(q.id, childId, answers)
                    }
                },
                onDone = {
                    educationViewModel.clearQuiz()
                    navController.popBackStack()
                },
                onBack = {
                    educationViewModel.clearQuiz()
                    navController.popBackStack()
                }
            )
        }
    }
    }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Opens a story: a library point-of-view story (characters written in Admin) goes to the story intro, where the child
 * picks who to play as; every other story goes straight to the player.
 */
private fun androidx.navigation.NavController.openStory(story: com.tamixa.domain.Story) {
    val library = story.parentId == 0L
    val source = if (library) TamixaConstants.STORY_SOURCE_LIBRARY else TamixaConstants.STORY_SOURCE_GENERATED
    // "Learn with Tamixa" stories are short and have one child to play: they start straight away, no character picker.
    val pointOfView = com.tamixa.ui.edu.InteractiveFeatures.CHARACTER_SELECTION &&
        library && !com.tamixa.ui.edu.isLearnWithTamixaGraph(story.interactiveGraph) &&
        com.tamixa.ui.edu.parseInteractiveStoryGraph(story.interactiveGraph)?.hasCharacters == true
    navigate(if (pointOfView) Screen.StoryIntro.withId(story.id) else Screen.AudioPlayer.withId(story.id, source))
}

/**
 * Opens a story tapped on the home screen. Home rows (continue listening, spotlight, recommended) carry slim stories
 * without the interactive graph, so a library story is first swapped for the full copy from the loaded library list —
 * that way a point-of-view story shows the character picker, same as from Categories.
 */
private fun androidx.navigation.NavController.openHomeStory(
    storyId: Long,
    isLibrary: Boolean,
    library: List<com.tamixa.domain.Story>,
    fallback: com.tamixa.domain.Story?,
) {
    val full = if (isLibrary) library.firstOrNull { it.id == storyId } else null
    when {
        full != null -> openStory(full)
        fallback != null -> openStory(fallback)
        else -> navigate(
            Screen.AudioPlayer.withId(
                storyId,
                if (isLibrary) TamixaConstants.STORY_SOURCE_LIBRARY else TamixaConstants.STORY_SOURCE_GENERATED,
            )
        )
    }
}

/** Opens an Abacus Speed Maths level, first showing any lesson the player has not seen yet (basics, then the operation's). */
private fun androidx.navigation.NavController.openAbacusLevel(
    store: com.tamixa.game.abacus.AbacusProgressStore,
    level: Int,
    replaceCurrent: Boolean = false,
) {
    val tutorial = com.tamixa.game.abacus.AbacusTutorials.requiredBefore(level, store.save.value.tutorialsSeen)
    val route = if (tutorial != null) Screen.AbacusTutorial.with(tutorial, level) else Screen.AbacusPlay.with("level", "$level")
    val current = currentBackStackEntry?.destination?.route
    navigate(route) { if (replaceCurrent && current != null) popUpTo(current) { inclusive = true } }
}
