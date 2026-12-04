package com.tertiaryinfotech.aiexams.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tertiaryinfotech.aiexams.data.ApiClient
import com.tertiaryinfotech.aiexams.data.ApiException
import com.tertiaryinfotech.aiexams.data.AuthResponse
import com.tertiaryinfotech.aiexams.data.DevicePrefs
import com.tertiaryinfotech.aiexams.data.GoogleSignIn
import com.tertiaryinfotech.aiexams.data.SessionPolicy
import com.tertiaryinfotech.aiexams.data.SessionStore
import com.tertiaryinfotech.aiexams.data.User
import kotlinx.coroutines.launch

/** Auth state as Compose state, plus the token-bound [ApiClient] every screen uses. */
class SessionViewModel(app: Application) : AndroidViewModel(app) {

    private val store = SessionStore(app)
    private val google = GoogleSignIn(app)
    private val device = DevicePrefs(app)

    var token by mutableStateOf<String?>(null)
        private set
    var user by mutableStateOf<User?>(null)
        private set
    var isReady by mutableStateOf(false)
        private set

    /** Google sign-in in progress (browser open or code being exchanged). */
    var googleBusy by mutableStateOf(false)
        private set
    var googleError by mutableStateOf<String?>(null)

    // ---- Stay signed in + biometric lock (device settings, kept on sign-out) ----

    /** "Stay signed in" duration in days (1, 3, 7 or 30). */
    var stayDays by mutableIntStateOf(device.staySignedInDays)
        private set
    /** Start of the current "Stay signed in" period (epoch ms); 0 when signed out. */
    var sessionStart by mutableLongStateOf(device.sessionStart)
        private set
    var biometricEnabled by mutableStateOf(device.biometricEnabled)
        private set
    /** The device has an enrolled biometric (re-checked each time the app comes to the foreground). */
    var biometricAvailable by mutableStateOf(Biometrics.isAvailable(app))
        private set
    /** Locked: the lock view covers everything until the prompt succeeds or the user signs out. */
    var isLocked by mutableStateOf(false)
        private set
    var lockError by mutableStateOf<String?>(null)
    /** The lock view should start the prompt by itself (once per lock / return to the foreground). */
    var pendingAutoPrompt by mutableStateOf(false)
    /** The one-time "Unlock with biometrics?" question after sign-in. */
    var showBiometricOffer by mutableStateOf(false)
    /** A system prompt is on screen; leaving the app for it (device PIN) doesn't count as background. */
    var authInProgress = false

    private var backgroundedAt: Long? = null

    val sessionExpiresAt: Long get() = SessionPolicy.expiresAt(sessionStart, stayDays)

    val api: ApiClient get() = store.api

    /** Owned exams + history, shared by the My Exams and History tabs. */
    val exams = ExamsState { store.api }

    private val restored = viewModelScope.launch {
        store.restore()
        val now = System.currentTimeMillis()
        if (store.token != null) {
            // First launch of 1.5 with an existing session: its period starts now.
            if (device.sessionStart <= 0L) updateSessionStart(now)
            if (SessionPolicy.isExpired(sessionStart, stayDays, now)) {
                store.signOut()
                updateSessionStart(0L)
            } else if (biometricEnabled) {
                lock() // cold start
            }
        }
        token = store.token
        user = store.user
        isReady = true
    }

    init {
        store.api.onUnauthorized = { if (token != null) signOut() }
    }

    suspend fun signIn(response: AuthResponse) {
        store.persist(response)
        updateSessionStart(System.currentTimeMillis())
        isLocked = false
        lockError = null
        pendingAutoPrompt = false
        backgroundedAt = null
        token = store.token
        user = store.user
        biometricAvailable = Biometrics.isAvailable(getApplication())
        if (!device.biometricAsked && biometricAvailable && !biometricEnabled) {
            device.biometricAsked = true
            showBiometricOffer = true
        }
    }

    /** "Stay signed in" changed: the new period counts from now. */
    fun updateStayDays(days: Int) {
        device.staySignedInDays = days
        stayDays = device.staySignedInDays
        if (token != null) updateSessionStart(System.currentTimeMillis())
    }

    fun updateBiometricEnabled(enabled: Boolean) {
        device.biometricEnabled = enabled
        biometricEnabled = enabled
    }

    private fun updateSessionStart(value: Long) {
        device.sessionStart = value
        sessionStart = value
    }

    private fun lock() {
        isLocked = true
        lockError = null
        pendingAutoPrompt = true
    }

    fun unlock() {
        isLocked = false
        lockError = null
        pendingAutoPrompt = false
    }

    /** MainActivity.onStop (not for configuration changes). */
    fun onBackground(now: Long) {
        if (token != null && !authInProgress) backgroundedAt = now
    }

    /** MainActivity.onStart: session expiry first (sign out), then the biometric lock. */
    fun onForeground(now: Long) {
        if (!isReady) return // cold start: the restore above does both checks
        biometricAvailable = Biometrics.isAvailable(getApplication())
        val since = backgroundedAt
        backgroundedAt = null
        if (token == null) return
        if (SessionPolicy.isExpired(sessionStart, stayDays, now)) {
            signOut()
            return
        }
        if (!biometricEnabled) return
        if (isLocked) {
            if (!authInProgress) pendingAutoPrompt = true // back while still locked: prompt again
        } else if (SessionPolicy.shouldLockAfterBackground(since, now)) {
            lock()
        }
    }

    fun startGoogleSignIn(context: Context) {
        googleError = null
        try {
            google.start(context)
        } catch (e: ApiException) {
            googleError = e.message
        }
    }

    /** Handles aiexams://auth/callback; returns false for any other intent. */
    fun handleGoogleCallback(uri: Uri?): Boolean {
        if (!google.isCallback(uri)) return false
        googleBusy = true
        googleError = null
        viewModelScope.launch {
            try {
                restored.join() // a cold start must not restore over the new session
                signIn(google.finish(uri!!, api))
            } catch (e: ApiException) {
                googleError = e.message
            } finally {
                googleBusy = false
            }
        }
        return true
    }

    fun signOut() {
        viewModelScope.launch {
            store.signOut()
            exams.clear()
            updateSessionStart(0L)
            showBiometricOffer = false
            unlock()
            token = null
            user = null
        }
    }
}
