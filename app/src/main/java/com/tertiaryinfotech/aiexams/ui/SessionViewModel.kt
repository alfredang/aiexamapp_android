package com.tertiaryinfotech.aiexams.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tertiaryinfotech.aiexams.data.ApiClient
import com.tertiaryinfotech.aiexams.data.AuthResponse
import com.tertiaryinfotech.aiexams.data.SessionStore
import com.tertiaryinfotech.aiexams.data.User
import kotlinx.coroutines.launch

/** Auth state as Compose state, plus the token-bound [ApiClient] every screen uses. */
class SessionViewModel(app: Application) : AndroidViewModel(app) {

    private val store = SessionStore(app)

    var token by mutableStateOf<String?>(null)
        private set
    var user by mutableStateOf<User?>(null)
        private set
    var isReady by mutableStateOf(false)
        private set

    val api: ApiClient get() = store.api

    /** Owned exams + history, shared by the My Exams and History tabs. */
    val exams = ExamsState { store.api }

    init {
        store.api.onUnauthorized = { if (token != null) signOut() }
        viewModelScope.launch {
            store.restore()
            token = store.token
            user = store.user
            isReady = true
        }
    }

    suspend fun signIn(response: AuthResponse) {
        store.persist(response)
        token = store.token
        user = store.user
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
