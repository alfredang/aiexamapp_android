package com.tertiaryinfotech.aiexams

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import com.tertiaryinfotech.aiexams.ui.AppRoot
import com.tertiaryinfotech.aiexams.ui.BiometricAuthenticator
import com.tertiaryinfotech.aiexams.ui.Biometrics
import com.tertiaryinfotech.aiexams.ui.LocalBiometricAuthenticator
import com.tertiaryinfotech.aiexams.ui.SessionViewModel
import com.tertiaryinfotech.aiexams.ui.screens.BiometricOfferDialog
import com.tertiaryinfotech.aiexams.ui.screens.LockOverlay
import com.tertiaryinfotech.aiexams.ui.theme.AIExamsTheme
import kotlinx.coroutines.launch

/** FragmentActivity (not ComponentActivity) because BiometricPrompt needs one. */
class MainActivity : FragmentActivity() {

    private val session: SessionViewModel by viewModels()

    private val authenticator = BiometricAuthenticator { onResult -> showBiometricPrompt(onResult) }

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
                CompositionLocalProvider(LocalBiometricAuthenticator provides authenticator) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        if (session.isReady) {
                            Box(Modifier.fillMaxSize()) {
                                AppRoot(session)
                                // Above everything, including the exam runner and its dialogs.
                                if (session.isLocked && session.token != null) {
                                    LockOverlay(session, onBack = { moveTaskToBack(true) })
                                } else if (session.showBiometricOffer) {
                                    BiometricOfferDialog(session)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        session.onForeground(System.currentTimeMillis())
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) session.onBackground(System.currentTimeMillis())
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        session.handleGoogleCallback(intent.data)
    }

    /** Runs the system biometric prompt (device PIN / pattern / password as the fallback) once resumed. */
    private fun showBiometricPrompt(onResult: (Boolean, String?) -> Unit) {
        lifecycleScope.launch {
            withResumed {
                if (session.authInProgress) return@withResumed
                session.authInProgress = true
                val prompt = BiometricPrompt(
                    this@MainActivity,
                    ContextCompat.getMainExecutor(this@MainActivity),
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            session.authInProgress = false
                            onResult(true, null)
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            session.authInProgress = false
                            val cancelled = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                                errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                                errorCode == BiometricPrompt.ERROR_CANCELED
                            onResult(false, if (cancelled) null else errString.toString())
                        }
                    },
                )
                val info = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(Biometrics.PROMPT_TITLE)
                    .setSubtitle(Biometrics.PROMPT_SUBTITLE)
                    .setAllowedAuthenticators(Biometrics.PROMPT_AUTHENTICATORS)
                    .build()
                try {
                    prompt.authenticate(info)
                } catch (e: RuntimeException) {
                    session.authInProgress = false
                    onResult(false, "This device can't confirm it's you right now.")
                }
            }
        }
    }
}
