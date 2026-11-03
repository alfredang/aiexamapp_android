package com.tertiaryinfotech.aiexams

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.tertiaryinfotech.aiexams.ui.AppRoot
import com.tertiaryinfotech.aiexams.ui.SessionViewModel
import com.tertiaryinfotech.aiexams.ui.theme.AIExamsTheme

class MainActivity : ComponentActivity() {

    private val session: SessionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // First, before anything touches the window: swaps the launch theme for Theme.AIExams and
        // holds the plain launch screen until the saved session is restored (no spinner flash).
        installSplashScreen().setKeepOnScreenCondition { !session.isReady }
        // Light only, like the iOS app: dark system-bar icons on the light background.
        val bars = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        super.onCreate(savedInstanceState)
        // Cold start from the Google sign-in redirect; skip on recreation so it isn't redeemed twice.
        if (savedInstanceState == null) session.handleGoogleCallback(intent?.data)
        setContent {
            AIExamsTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (session.isReady) AppRoot(session)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        session.handleGoogleCallback(intent.data)
    }
}
