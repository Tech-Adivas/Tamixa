package com.tamixa.android

import android.app.Application
import android.os.Build
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.network.ktor2.KtorNetworkFetcherFactory
import coil3.request.crossfade
import com.tamixa.android.player.clearTtsCacheFiles
import com.tamixa.di.androidPlatformModule
import com.tamixa.di.sharedModule
import com.tamixa.di.viewModelModule
import com.tamixa.platform.DataStorePreferences
import com.tamixa.platform.setPlatformAppContext
import com.tamixa.runtime.ServerEnvironmentCache
import com.tamixa.ui.viewmodel.VoiceViewModel
import com.tamixa.util.TamixaLog
import com.google.firebase.crashlytics.FirebaseCrashlytics
import io.ktor.client.HttpClient
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class TamixaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        setPlatformAppContext(this)
        // Nothing is playing yet, so leftover synthesized story WAVs and saved-voice playback copies can all go.
        Thread({
            clearTtsCacheFiles(this)
            cacheDir.listFiles { f -> f.isFile && f.name.startsWith(VoiceViewModel.SAVED_VOICE_FILE_PREFIX) }
                ?.forEach { f -> if (!f.delete()) TamixaLog.w("TamixaApp", "Could not delete ${f.name}") }
        }, "cache-cleanup").start()
        // Only enable Crashlytics in release; debug uses placeholder google-services.json (see FIREBASE_SETUP.md)
        FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(!BuildConfig.DEBUG)
        val prefsBootstrap = DataStorePreferences(this)
        val apiOverride = runBlocking { prefsBootstrap.getApiBaseUrlOverride().trim() }
        val subOverride = runBlocking { prefsBootstrap.getSubscriptionWebUrlOverride().trim() }
        ServerEnvironmentCache.subscriptionWebUrlOverride = subOverride
        val baseUrl = com.tamixa.network.ApiBaseUrlPolicy.resolve(apiOverride, BuildConfig.BASE_URL, BuildConfig.DEBUG)
        val env = BuildConfig.TAMIXA_ENVIRONMENT.trim().ifEmpty { "unknown" }
        FirebaseCrashlytics.getInstance().setCustomKey("tamixa_environment", env)
        FirebaseCrashlytics.getInstance().setCustomKey("api_base_redacted", redactBaseUrlForLog(baseUrl))
        TamixaLog.i(
            "TamixaApp",
            "Build environment=$env apiBase=${redactBaseUrlForLog(baseUrl)} (override=${apiOverride.isNotBlank()})"
        )
        startKoin {
            androidContext(this@TamixaApplication)
            modules(
                androidPlatformModule(this@TamixaApplication),
                sharedModule(baseUrl = baseUrl, buildEnvironment = env),
                viewModelModule()
            )
        }
        // Coil: use Ktor for network image loading (HD covers). The factory runs on the first image request,
        // so the HTTP client is not built during app start-up (faster launch / intro).
        SingletonImageLoader.setSafe {
            val httpClient = GlobalContext.get().get<HttpClient>()
            ImageLoader.Builder(it)
                .components {
                    add(KtorNetworkFetcherFactory(httpClient))
                    if (Build.VERSION.SDK_INT >= 28) {
                        add(AnimatedImageDecoder.Factory())
                    } else {
                        add(GifDecoder.Factory())
                    }
                }
                .crossfade(100)
                .build()
        }
    }

    private companion object {
        /** Log / Crashlytics only: strips user:password@ from postgres-style URLs. */
        private fun redactBaseUrlForLog(url: String): String =
            url.trim().replace(Regex("//[^/@:]+:[^@/]+@"), "//***@")
    }
}
