package com.tertiaryinfotech.aiexams.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.browser.customtabs.CustomTabsIntent
import com.tertiaryinfotech.aiexams.BuildConfig
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Google sign-in through the website, same flow as the iOS app: open
 * /api/mobile/auth/google/start in a Custom Tab with a PKCE challenge, the
 * server finishes Google's OAuth and redirects to aiexams://auth/callback with
 * a short-lived code, which [ApiClient.exchangeGoogleCode] trades for a token.
 *
 * The verifier and state are kept in SharedPreferences so the callback still
 * works if Android kills the app while the browser is open.
 */
class GoogleSignIn(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("google_sign_in", Context.MODE_PRIVATE)

    /** Opens Google sign-in in a Custom Tab (or the default browser). */
    fun start(context: Context) {
        val verifier = randomString(48, VERIFIER_CHARS)
        val state = randomString(24, STATE_CHARS)
        prefs.edit().putString(KEY_VERIFIER, verifier).putString(KEY_STATE, state).apply()

        val challenge = Base64.encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()),
            Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP,
        )
        val url = Uri.parse(BuildConfig.API_BASE_URL).buildUpon()
            .appendEncodedPath("api/mobile/auth/google/start")
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("state", state)
            .build()

        try {
            CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, url)
        } catch (e: ActivityNotFoundException) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, url))
            } catch (e: ActivityNotFoundException) {
                throw ApiException("Could not open Google sign-in. Install or enable a web browser.")
            }
        }
    }

    /** True for the aiexams://auth/callback deep link. */
    fun isCallback(uri: Uri?): Boolean =
        uri?.scheme == "aiexams" && uri.host == "auth" && uri.path == "/callback"

    /** Validates the callback and exchanges its code for a session. */
    suspend fun finish(uri: Uri, api: ApiClient): AuthResponse {
        val verifier = prefs.getString(KEY_VERIFIER, null)
        val expectedState = prefs.getString(KEY_STATE, null)
        prefs.edit().clear().apply()

        uri.getQueryParameter("error")?.let { throw ApiException(it) }
        val code = uri.getQueryParameter("code")
        if (verifier == null || code == null || uri.getQueryParameter("state") != expectedState) {
            throw ApiException("Google sign-in failed. Please try again.")
        }
        return api.exchangeGoogleCode(code, verifier)
    }

    private companion object {
        const val KEY_VERIFIER = "verifier"
        const val KEY_STATE = "state"
        const val STATE_CHARS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        const val VERIFIER_CHARS = "$STATE_CHARS-._~"
        val random = SecureRandom()

        fun randomString(length: Int, alphabet: String) =
            String(CharArray(length) { alphabet[random.nextInt(alphabet.length)] })
    }
}
