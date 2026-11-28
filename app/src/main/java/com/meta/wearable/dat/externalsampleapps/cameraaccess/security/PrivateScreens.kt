package com.meta.wearable.dat.externalsampleapps.cameraaccess.security

import android.content.Context
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The app's private-screen lock (More → Safety & privacy → App lock → "Also lock private screens"). Before API keys,
 * known faces, memories, SOS recordings, documents or conversation history are shown, [open] asks for the phone's own
 * check (fingerprint, face or PIN); one pass covers all of them for 5 minutes ([PrivateLock] has the rules).
 *
 * Cancelling the prompt simply leaves things as they were. A phone with no fingerprint, face or screen lock is never
 * asked (the owner could never get in), and the setting says so.
 */
object PrivateScreens {
    private val lock = PrivateLock()

    // Bumped whenever the unlock or the setting changes, so revealed fields hide again (see rememberPrivateOpen).
    private val _changes = MutableStateFlow(0)
    val changes: StateFlow<Int> = _changes.asStateFlow()

    private fun now() = SystemClock.elapsedRealtime()
    private fun changed() { _changes.value++ }

    fun mustAsk(context: Context): Boolean =
        PrivateLock.mustAsk(SettingsManager.lockPrivateScreens, Biometrics.isAvailable(context), lock.isOpen(now()))

    fun msLeft(): Long = lock.msLeft(now())

    /** The phone's check passed somewhere (here, the app lock screen, turning protection on). */
    fun unlocked() { lock.unlock(now()); changed() }

    /** The setting was switched. */
    fun settingChanged() = changed()

    /** MainActivity.onStop / onStart. */
    fun onBackground() = lock.onBackground(now())

    fun onForeground() {
        val wasOpen = lock.isOpen(now())
        lock.onForeground(now())
        if (wasOpen != lock.isOpen(now())) changed()
    }

    /**
     * Runs [onOpen] straight away when no check is needed, otherwise after the phone's check passes. Cancelled: nothing
     * happens. [what] finishes "To see …" / "To …" in the prompt.
     */
    fun open(context: Context, what: String, onOpen: () -> Unit) {
        if (!mustAsk(context)) { onOpen(); return }
        val host = context.findFragmentActivity()
        if (host == null) { notice(context, "Couldn't show the fingerprint check here."); return }
        Biometrics.prompt(
            activity = host,
            title = "Check it's you",
            subtitle = what,
            onSuccess = { unlocked(); onOpen() },
            onError = { notice(context, it) },
        )
    }

    private fun notice(context: Context, text: String) =
        Toast.makeText(context.applicationContext, text, Toast.LENGTH_LONG).show()
}

/**
 * True while private things may be shown here without asking (unlocked recently, the setting off, or no screen lock on
 * the phone). Turns false again when the 5 minutes run out or the app has been away for over a minute.
 */
@Composable
fun rememberPrivateOpen(): Boolean {
    val context = LocalContext.current
    val changes by PrivateScreens.changes.collectAsStateWithLifecycle()
    var expired by remember { mutableIntStateOf(0) }
    val open = remember(changes, expired) { !PrivateScreens.mustAsk(context) }
    LaunchedEffect(changes, expired) {
        val left = PrivateScreens.msLeft()
        if (left > 0) { delay(left + 50); expired++ }
    }
    return open
}
