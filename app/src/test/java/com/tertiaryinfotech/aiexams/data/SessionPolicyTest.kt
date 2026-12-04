package com.tertiaryinfotech.aiexams.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionPolicyTest {

    private val start = 1_764_806_400_000L // 2025-12-04T00:00:00Z
    private val day = SessionPolicy.DAY_MS

    @Test fun defaultIsThirtyDays() {
        assertEquals(30, SessionPolicy.DEFAULT_DAYS)
        assertEquals(listOf(1, 3, 7, 30), SessionPolicy.STAY_SIGNED_IN_DAYS)
    }

    @Test fun expiresAtIsStartPlusChosenDays() {
        assertEquals(start + 1 * day, SessionPolicy.expiresAt(start, 1))
        assertEquals(start + 3 * day, SessionPolicy.expiresAt(start, 3))
        assertEquals(start + 7 * day, SessionPolicy.expiresAt(start, 7))
        assertEquals(start + 30 * day, SessionPolicy.expiresAt(start, 30))
    }

    @Test fun unknownDurationFallsBackToThirtyDays() {
        assertEquals(30, SessionPolicy.sanitizeDays(5))
        assertEquals(start + 30 * day, SessionPolicy.expiresAt(start, 0))
    }

    @Test fun expiresExactlyAtTheEndOfThePeriod() {
        assertFalse(SessionPolicy.isExpired(start, 1, start + day - 1))
        assertTrue(SessionPolicy.isExpired(start, 1, start + day))
        assertFalse(SessionPolicy.isExpired(start, 7, start + 6 * day))
        assertTrue(SessionPolicy.isExpired(start, 7, start + 8 * day))
    }

    @Test fun missingStartNeverExpires() {
        assertFalse(SessionPolicy.isExpired(0L, 1, start))
    }

    @Test fun locksAfterThirtySecondsInBackground() {
        assertFalse(SessionPolicy.shouldLockAfterBackground(null, start))
        assertFalse(SessionPolicy.shouldLockAfterBackground(start, start + 29_999))
        assertTrue(SessionPolicy.shouldLockAfterBackground(start, start + 30_000))
        assertTrue(SessionPolicy.shouldLockAfterBackground(start, start + 5 * 60_000))
    }

    @Test fun labels() {
        assertEquals("1 day", SessionPolicy.label(1))
        assertEquals("3 days", SessionPolicy.label(3))
        assertEquals("30 days", SessionPolicy.label(30))
    }
}
