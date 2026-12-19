package com.hanoibus.app.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persists the active user session locally using SharedPreferences and exposes
 * it as a reactive StateFlow for navigation and ViewModels.
 */
class SessionManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _currentUserId = MutableStateFlow(prefs.getString(KEY_USER_ID, null))
    val currentUserId: StateFlow<String?> = _currentUserId.asStateFlow()

    private val _demoStepSeconds = MutableStateFlow(
        prefs.getInt(KEY_DEMO_STEP_SECONDS, DEFAULT_DEMO_STEP_SECONDS).coerceIn(1, 10)
    )
    val demoStepSeconds: StateFlow<Int> = _demoStepSeconds.asStateFlow()

    fun saveSession(userId: String) {
        prefs.edit().putString(KEY_USER_ID, userId).apply()
        _currentUserId.value = userId
    }

    fun clearSession() {
        prefs.edit().remove(KEY_USER_ID).apply()
        _currentUserId.value = null
    }

    fun setDemoStepSeconds(seconds: Int) {
        val safe = seconds.coerceIn(1, 10)
        prefs.edit().putInt(KEY_DEMO_STEP_SECONDS, safe).apply()
        _demoStepSeconds.value = safe
    }

    fun isLoggedIn(): Boolean = !_currentUserId.value.isNullOrBlank()

    companion object {
        private const val PREFS_NAME = "hanoibus_session_prefs"
        private const val KEY_USER_ID = "current_user_id"
        private const val KEY_DEMO_STEP_SECONDS = "demo_step_seconds"
        const val DEFAULT_DEMO_STEP_SECONDS = 3
    }
}
