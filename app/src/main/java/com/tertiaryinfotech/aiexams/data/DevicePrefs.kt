package com.tertiaryinfotech.aiexams.data

import android.content.Context

/**
 * Settings that belong to this device, not to an account: they survive sign-out
 * (the session DataStore is cleared on sign-out, so these live in their own file).
 */
class DevicePrefs(context: Context) {

    private val prefs = context.getSharedPreferences("ai_exams_device", Context.MODE_PRIVATE)

    /** "Stay signed in" duration in days: 1, 3, 7 or 30 (default 30). */
    var staySignedInDays: Int
        get() = SessionPolicy.sanitizeDays(prefs.getInt(KEY_DAYS, SessionPolicy.DEFAULT_DAYS))
        set(value) = prefs.edit().putInt(KEY_DAYS, SessionPolicy.sanitizeDays(value)).apply()

    /** When the current session's "Stay signed in" period started (epoch ms); 0 = none. */
    var sessionStart: Long
        get() = prefs.getLong(KEY_SESSION_START, 0L)
        set(value) = prefs.edit().putLong(KEY_SESSION_START, value).apply()

    /** "Unlock with biometrics" (off by default). */
    var biometricEnabled: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRIC, false)
        set(value) = prefs.edit().putBoolean(KEY_BIOMETRIC, value).apply()

    /** The one-time "Unlock with biometrics?" question has been shown. */
    var biometricAsked: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRIC_ASKED, false)
        set(value) = prefs.edit().putBoolean(KEY_BIOMETRIC_ASKED, value).apply()

    private companion object {
        const val KEY_DAYS = "stay-signed-in-days"
        const val KEY_SESSION_START = "session-start"
        const val KEY_BIOMETRIC = "biometric-unlock"
        const val KEY_BIOMETRIC_ASKED = "biometric-asked"
    }
}
