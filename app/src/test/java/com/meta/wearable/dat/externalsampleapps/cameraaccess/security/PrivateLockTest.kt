package com.meta.wearable.dat.externalsampleapps.cameraaccess.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** "Also lock private screens": when the fingerprint check is asked for, and how long one check lasts. */
class PrivateLockTest {
    private val min = 60_000L

    @Test fun closedUntilTheFirstCheck() {
        val lock = PrivateLock()
        assertFalse(lock.isOpen(0))
        assertFalse(lock.isOpen(10 * min))
        assertEquals(0L, lock.msLeft(0))
    }

    @Test fun oneCheckLastsFiveMinutes() {
        val lock = PrivateLock()
        lock.unlock(1_000)
        assertTrue(lock.isOpen(1_000))
        assertTrue(lock.isOpen(1_000 + 5 * min - 1))
        assertFalse(lock.isOpen(1_000 + 5 * min))
        assertEquals(5 * min - 30_000, lock.msLeft(31_000))
    }

    @Test fun aNewCheckRestartsTheWindow() {
        val lock = PrivateLock()
        lock.unlock(0)
        lock.unlock(4 * min)
        assertTrue(lock.isOpen(8 * min))
    }

    @Test fun aClockBeforeTheUnlockCountsAsClosed() {
        val lock = PrivateLock()
        lock.unlock(10 * min)
        assertFalse(lock.isOpen(9 * min))
    }

    @Test fun aQuickTripAwayKeepsItOpen() {
        val lock = PrivateLock()
        lock.unlock(0)
        lock.onBackground(10_000)
        lock.onForeground(10_000 + 30_000) // copied a key from the browser
        assertTrue(lock.isOpen(50_000))
    }

    @Test fun moreThanAMinuteAwayClosesIt() {
        val lock = PrivateLock()
        lock.unlock(0)
        lock.onBackground(10_000)
        lock.onForeground(10_000 + AppLock.RELOCK_AFTER_MS + 1)
        assertFalse(lock.isOpen(10_000 + AppLock.RELOCK_AFTER_MS + 2))
    }

    @Test fun exactlyAMinuteAwayKeepsItOpen() {
        val lock = PrivateLock()
        lock.unlock(0)
        lock.onBackground(0)
        lock.onForeground(AppLock.RELOCK_AFTER_MS)
        assertTrue(lock.isOpen(AppLock.RELOCK_AFTER_MS))
    }

    @Test fun comingBackWithoutHavingLeftChangesNothing() {
        val lock = PrivateLock()
        lock.unlock(0)
        lock.onForeground(2 * min) // e.g. a rotation
        assertTrue(lock.isOpen(2 * min))
    }

    @Test fun anUnlockWhileAwayIsKept() {
        // The phone PIN screen can send the app to the background; the check passing afterwards must count.
        val lock = PrivateLock()
        lock.onBackground(0)
        lock.unlock(5_000)
        lock.onForeground(6_000)
        assertTrue(lock.isOpen(6_000))
    }

    @Test fun lockClosesStraightAway() {
        val lock = PrivateLock()
        lock.unlock(0)
        lock.lock()
        assertFalse(lock.isOpen(1))
    }

    @Test fun settingFollowsTheAppLockUntilChosen() {
        assertTrue(PrivateLock.isOn(stored = null, appLock = true))
        assertFalse(PrivateLock.isOn(stored = null, appLock = false))
        assertTrue(PrivateLock.isOn(stored = true, appLock = false))
        assertFalse(PrivateLock.isOn(stored = false, appLock = true))
    }

    @Test fun neverAsksWithoutAScreenLockOnThePhone() {
        assertFalse(PrivateLock.mustAsk(on = true, phoneHasLock = false, open = false))
    }

    @Test fun asksOnlyWhenOnAndNotRecentlyUnlocked() {
        assertTrue(PrivateLock.mustAsk(on = true, phoneHasLock = true, open = false))
        assertFalse(PrivateLock.mustAsk(on = true, phoneHasLock = true, open = true))
        assertFalse(PrivateLock.mustAsk(on = false, phoneHasLock = true, open = false))
    }
}
