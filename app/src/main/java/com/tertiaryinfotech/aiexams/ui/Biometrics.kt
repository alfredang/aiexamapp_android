package com.tertiaryinfotech.aiexams.ui

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.compose.runtime.staticCompositionLocalOf

/** Biometric unlock (the Android counterpart of the iOS app's Face ID lock). */
object Biometrics {
    const val PROMPT_TITLE = "Unlock TIA Exams"
    const val PROMPT_SUBTITLE = "Confirm it's you to open your practice exams"

    /**
     * What the prompt accepts: any enrolled biometric (Class 2 or 3) or the device PIN / pattern /
     * password. BIOMETRIC_WEAK | DEVICE_CREDENTIAL is the one combination androidx.biometric
     * supports on every API level from 24 (BIOMETRIC_STRONG | DEVICE_CREDENTIAL is not supported
     * on API 28–29, and DEVICE_CREDENTIAL alone needs API 30).
     */
    const val PROMPT_AUTHENTICATORS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    /** The device has an enrolled fingerprint or face that can unlock the app. */
    fun isAvailable(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
}

/** Shows the system prompt; [onResult] gets true on success, or false and an error to show (null when cancelled). */
fun interface BiometricAuthenticator {
    fun authenticate(onResult: (success: Boolean, error: String?) -> Unit)
}

/** Provided by MainActivity, which hosts the BiometricPrompt. */
val LocalBiometricAuthenticator = staticCompositionLocalOf<BiometricAuthenticator?> { null }
