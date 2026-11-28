package com.meta.wearable.dat.externalsampleapps.cameraaccess.security

/**
 * "Also lock private screens": the timing and policy behind the fingerprint check before keys, known faces, memories,
 * SOS recordings, documents and conversation history are shown. Pure Kotlin (no Android), so it's unit-tested;
 * [PrivateScreens] holds the app's single instance and talks to the phone.
 *
 * One successful check opens every private screen for [windowMs] (5 minutes). It ends early when the app has been in
 * the background for longer than [awayMs] (a minute, the same as the app lock), so a quick trip to copy a key from the
 * browser doesn't ask again, but leaving the phone does.
 *
 * Times are a monotonic clock (SystemClock.elapsedRealtime on the phone), so changing the phone's clock can't stretch
 * the window; a time before the unlock (shouldn't happen) counts as closed.
 */
class PrivateLock(
    private val windowMs: Long = WINDOW_MS,
    private val awayMs: Long = AppLock.RELOCK_AFTER_MS,
) {
    var unlockedAt: Long? = null
        private set
    private var backgroundedAt: Long? = null

    /** The phone's check passed (here, on the app lock screen, or when turning protection on). */
    fun unlock(now: Long) {
        unlockedAt = now
    }

    /** Closes the private screens straight away. */
    fun lock() {
        unlockedAt = null
    }

    fun isOpen(now: Long): Boolean {
        val at = unlockedAt ?: return false
        return now >= at && now - at < windowMs
    }

    /** How long the current unlock still lasts (0 when closed). */
    fun msLeft(now: Long): Long = if (isOpen(now)) windowMs - (now - unlockedAt!!) else 0L

    fun onBackground(now: Long) {
        backgroundedAt = now
    }

    fun onForeground(now: Long) {
        val away = backgroundedAt?.let { now - it }
        backgroundedAt = null
        if (away != null && (away > awayMs || away < 0)) unlockedAt = null
    }

    companion object {
        const val WINDOW_MS = 5 * 60_000L

        /**
         * Whether the setting is on. Until the owner sets it, it follows the app lock: on for owners who chose to lock
         * the app, off for those who didn't (no surprise prompts inside an app they left open on purpose).
         */
        fun isOn(stored: Boolean?, appLock: Boolean): Boolean = stored ?: appLock

        /**
         * Ask for the check? Only when it's on, the phone has a fingerprint, face or screen lock (otherwise the owner
         * could never get in, so nothing is locked), and there's no recent unlock.
         */
        fun mustAsk(on: Boolean, phoneHasLock: Boolean, open: Boolean): Boolean = on && phoneHasLock && !open
    }
}
