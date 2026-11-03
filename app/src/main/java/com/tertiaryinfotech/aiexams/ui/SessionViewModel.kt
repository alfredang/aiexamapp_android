package com.tertiaryinfotech.aiexams.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tertiaryinfotech.aiexams.data.ApiClient
import com.tertiaryinfotech.aiexams.data.ApiException
import com.tertiaryinfotech.aiexams.data.AuthResponse
import com.tertiaryinfotech.aiexams.data.GoogleSignIn
import com.tertiaryinfotech.aiexams.data.SessionStore
import com.tertiaryinfotech.aiexams.data.User
import kotlinx.coroutines.launch

/** Auth state as Compose state, plus the token-bound [ApiClient] every screen uses. */
class SessionViewModel(app: Application) : AndroidViewModel(app) {

    private val store = SessionStore(app)
    private val google = GoogleSignIn(app)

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

    val api: ApiClient get() = store.api

    /** Owned exams + history, shared by the My Exams and History tabs. */
    val exams = ExamsState { store.api }

    private val restored = viewModelScope.launch {
        store.restore()
        token = store.token
        user = store.user
        isReady = true
    }

    init {
        store.api.onUnauthorized = { if (token != null) signOut() }
    }

    suspend fun signIn(response: AuthResponse) {
        store.persist(response)
        token = store.token
        user = store.user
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
            token = null
            user = null
        }
    }
}
