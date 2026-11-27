package com.meta.wearable.dat.externalsampleapps.cameraaccess.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** When the app lock appears (ported from Collective's AppLockTest). */
class AppLockTest {
    @Test fun locksOnAColdStartWhenEnabled() {
        assertTrue(AppLock.shouldLock(enabled = true, coldStart = true, awayMs = null))
    }

    @Test fun neverLocksWhenTurnedOff() {
        assertFalse(AppLock.shouldLock(enabled = false, coldStart = true, awayMs = null))
        assertFalse(AppLock.shouldLock(enabled = false, coldStart = false, awayMs = 10 * AppLock.RELOCK_AFTER_MS))
    }

    @Test fun relocksOnlyAfterAMinuteInTheBackground() {
        assertFalse(AppLock.shouldLock(enabled = true, coldStart = false, awayMs = 5_000))
        assertTrue(AppLock.shouldLock(enabled = true, coldStart = false, awayMs = AppLock.RELOCK_AFTER_MS + 1))
    }

    @Test fun returningWithoutHavingLeftDoesNotLock() {
        // e.g. rotation recreating the activity
        assertFalse(AppLock.shouldLock(enabled = true, coldStart = false, awayMs = null))
    }

    @Test fun launchRequestsWaitUntilUnlocked() {
        AppLock.onForeground(enabled = true, now = 0) // first call = cold start → locked
        assertEquals(LockState.LOCKED, AppLock.state.value)
        var ran = false
        AppLock.afterUnlock { ran = true }
        assertFalse(ran)
        AppLock.unlock()
        assertTrue(ran)
        // Back within a minute: stays open, and new requests run at once.
        AppLock.onBackground(now = 1_000)
        AppLock.onForeground(enabled = true, now = 30_000)
        assertEquals(LockState.UNLOCKED, AppLock.state.value)
        var ranNow = false
        AppLock.afterUnlock { ranNow = true }
        assertTrue(ranNow)
        // Away for over a minute: locked again.
        AppLock.onBackground(now = 40_000)
        AppLock.onForeground(enabled = true, now = 40_000 + AppLock.RELOCK_AFTER_MS + 1)
        assertEquals(LockState.LOCKED, AppLock.state.value)
        // Lock turned off (or the phone's screen lock removed): never stuck.
        AppLock.onForeground(enabled = false, now = 200_000)
        assertEquals(LockState.UNLOCKED, AppLock.state.value)
    }
}
