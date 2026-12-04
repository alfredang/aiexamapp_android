package com.tertiaryinfotech.aiexams.data

/**
 * Pure rules for "Stay signed in" and the biometric lock (same as the iOS app).
 * No Android types, so they are unit-tested on the JVM.
 */
object SessionPolicy {
    /** Choices offered for "Stay signed in", in days. */
    val STAY_SIGNED_IN_DAYS = listOf(1, 3, 7, 30)
    const val DEFAULT_DAYS = 30

    const val DAY_MS = 24L * 60 * 60 * 1000

    /** Back in the foreground after this long in the background → locked (when biometric unlock is on). */
    const val LOCK_AFTER_BACKGROUND_MS = 30_000L

    /** A stored value that isn't one of the choices falls back to the default. */
    fun sanitizeDays(days: Int): Int = if (days in STAY_SIGNED_IN_DAYS) days else DEFAULT_DAYS

    /** "1 day", "3 days", … */
    fun label(days: Int): String = if (days == 1) "1 day" else "$days days"

    /** When the session started at [sessionStart] (epoch ms) ends. */
    fun expiresAt(sessionStart: Long, days: Int): Long = sessionStart + sanitizeDays(days) * DAY_MS

    /** True once [now] reaches the end of the session. A missing start (0) never expires here. */
    fun isExpired(sessionStart: Long, days: Int, now: Long): Boolean =
        sessionStart > 0 && now >= expiresAt(sessionStart, days)

    /** True when the app was in the background (since [backgroundedAt]) for 30 seconds or more. */
    fun shouldLockAfterBackground(backgroundedAt: Long?, now: Long): Boolean =
        backgroundedAt != null && now - backgroundedAt >= LOCK_AFTER_BACKGROUND_MS
}
