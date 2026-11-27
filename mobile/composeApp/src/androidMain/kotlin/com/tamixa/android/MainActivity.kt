package com.tamixa.android

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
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
        setContent {
            // Speech recognition + narration for Speak & Complete (Android only; null elsewhere).
            CompositionLocalProvider(LocalSpeechServicesFactory provides { rememberAndroidSpeechServices() }) {
                TamixaApp(onSensitiveScreen = { secure ->
                    if (secure) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                })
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
