package com.tamixa.di

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import com.tamixa.analytics.AppAnalytics
import com.tamixa.network.AchievementApi
import com.tamixa.network.AnalyticsApi
import com.tamixa.network.ApiConfig
import com.tamixa.network.AvatarApi
import com.tamixa.network.AuthApi
import com.tamixa.network.createKtorClient
import com.tamixa.network.EducationApi
import com.tamixa.network.SettingsApi
import com.tamixa.network.ShortContentApi
import com.tamixa.network.StoryApi
import com.tamixa.network.SubscriptionApi
import com.tamixa.network.VoiceApi
import com.tamixa.security.SessionExpiredNotifier
import com.tamixa.repository.AvatarRepository
import com.tamixa.repository.AuthRepository
import com.tamixa.repository.EducationRepository
import com.tamixa.repository.StoryRepository
import com.tamixa.repository.SubscriptionRepository
import com.tamixa.repository.VoiceRepository
import com.tamixa.ui.AppMessageNotifier
import org.koin.core.qualifier.named
import org.koin.dsl.module

fun sharedModule(
    baseUrl: String = ApiConfig.DEFAULT_BASE_URL,
    /** dev | qa | prod — matches Android BuildConfig / iOS scheme; sent as X-Tamixa-Client-Env for support. */
    buildEnvironment: String = "unknown"
) = module {
    single(named("apiBaseUrl")) { baseUrl }
    single(named("tamixaBuildEnvironment")) { buildEnvironment.trim().ifEmpty { "unknown" } }
    // Default dispatcher: avoid Dispatchers.Main at Koin init (on iOS Main may not be set yet).
    single(named("appScope")) { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single { SessionExpiredNotifier() }
    single {
        createKtorClient(
            baseUrl = baseUrl,
            tokenStorage = get(),
            onSessionExpired = get<SessionExpiredNotifier>()::notifySessionExpired,
            enableLogging = true,
            buildEnvironment = get(named("tamixaBuildEnvironment"))
        )
    }
    single { AuthApi(get()) }
    single { StoryApi(get()) }
    single { AnalyticsApi(get()) }
    single {
        // Reuse the shared appScope instead of creating a second orphaned CoroutineScope
        AppAnalytics(get(), get(named("appScope")))
    }
    single { AchievementApi(get()) }
    single { VoiceApi(get()) }
    single { com.tamixa.network.RhymeApi(get()) }
    single { com.tamixa.network.DailyContentApi(get()) }
    single { com.tamixa.ui.screen.daily.DailyDiscoverySettings() }
    single { AvatarApi(get()) }
    single { SubscriptionApi(get()) }
    single { SettingsApi(get()) }
    single { ShortContentApi(get()) }
    single { EducationApi(get()) }
    single { EducationRepository(get()) }
    single { com.tamixa.repository.SettingsRepository(get()) }
    // StoryCache provided by platform module (DataStore/NSUserDefaults)
    single { AuthRepository(get(), get()) }
    single { StoryRepository(get(), get()) }
    single { VoiceRepository(get()) }
    single { AvatarRepository(get()) }
    single { com.tamixa.repository.LocalMediaSyncRepository(get(), get(), get()) }
    single { SubscriptionRepository(get()) }
    single { AppMessageNotifier() }
    single { com.tamixa.game.tangram.TangramProgressStore(get()) }
    single { com.tamixa.game.kindora.KindoraProgressStore(get()) }
    single { com.tamixa.game.abacus.AbacusProgressStore(get()) }
    single { com.tamixa.game.memory.MemoryProgressStore(get()) }
    single { com.tamixa.game.rhymecatcher.RhymeCatcherProgressStore(get()) }
    single { com.tamixa.network.RewardsApi(get()) }
    single { com.tamixa.game.rewards.TamixaRewardRepository(get<com.tamixa.network.RewardsApi>(), get()) }
    single { com.tamixa.network.WordDetectiveApi(get()) }
    single { com.tamixa.game.worddetective.WordDetectiveProgressStore(get()) }
}
