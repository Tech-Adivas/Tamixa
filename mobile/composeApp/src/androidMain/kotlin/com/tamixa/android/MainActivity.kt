package com.tamixa.android

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.tamixa.android.component.BrandIntroPlayer
import com.tamixa.android.component.BrandIntroVideo
import com.tamixa.navigation.LaunchUriBus
import com.tamixa.school.LocalSpeechServicesFactory
import com.tamixa.school.rememberAndroidSpeechServices
import com.tamixa.ui.TamixaApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        dispatchLaunchUri(intent)
        // Brand intro video on a fresh launch only (not on rotation / process restore).
        val playIntro = savedInstanceState == null
        // Start loading the intro video right away, in parallel with setting up the first screen.
        val introPlayer = if (playIntro) BrandIntroPlayer.create(this) else null
        setContent {
            var showIntro by rememberSaveable { mutableStateOf(playIntro) }
            // The intro is drawn first (fast first frame); the heavy app UI starts building once the video is playing.
            var appReady by rememberSaveable { mutableStateOf(!playIntro) }
            Box {
                if (appReady) {
                    // Speech recognition + narration for Speak & Complete (Android only; null elsewhere).
                    CompositionLocalProvider(LocalSpeechServicesFactory provides { rememberAndroidSpeechServices() }) {
                        TamixaApp(onSensitiveScreen = { secure ->
                            if (secure) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                            else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        })
                    }
                }
                // The app loads underneath while the intro plays, then the intro fades away (tap to skip).
                if (showIntro) {
                    BrandIntroVideo(
                        preparedPlayer = introPlayer,
                        onStarted = { appReady = true },
                        onFinished = { appReady = true; showIntro = false },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchLaunchUri(intent)
    }

    private fun dispatchLaunchUri(intent: Intent?) {
        intent?.dataString?.let { LaunchUriBus.emit(it) }
    }
}
