package com.meta.wearable.dat.externalsampleapps.cameraaccess.security

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LockState { CHECKING, LOCKED, UNLOCKED }

/**
 * App lock, borrowed from the owner's Collective app (`security/AppLock.kt`). When it's on (More → Safety & privacy →
 * App lock), the app locks on a cold start and after it has been in the background for more than [RELOCK_AFTER_MS];
 * the lock screen sits over the app until the phone's own check passes (fingerprint, face or the phone's PIN). Quick
 * switches (rotation recreating the activity, glancing at a message) don't relock.
 *
 * Differences from Collective: no account sign-in here, so there's no "signed in" condition and no "use password"
 * button; the phone's PIN / pattern is offered inside the system prompt instead. Anything asked of the app while it is
 * locked (the Quick Settings tile, the launcher shortcut) waits until it's unlocked ([afterUnlock]).
 *
 * The fingerprint / face never reaches the app: Android's BiometricPrompt only reports success or failure.
 */
object AppLock {
    const val RELOCK_AFTER_MS = 60_000L

    private val _state = MutableStateFlow(LockState.CHECKING)
    val state: StateFlow<LockState> = _state.asStateFlow()

    private var checkedSinceLaunch = false
    private var backgroundedAt: Long? = null
    private val waiting = mutableListOf<() -> Unit>()

    /** MainActivity.onCreate (before handling the launch intent) and onStart. */
    fun onForeground(enabled: Boolean, now: Long = System.currentTimeMillis()) {
        val lock = shouldLock(enabled, coldStart = !checkedSinceLaunch, awayMs = backgroundedAt?.let { now - it })
        checkedSinceLaunch = true
        backgroundedAt = null
        when {
            lock -> _state.value = LockState.LOCKED
            !enabled -> unlock() // turned off (or no screen lock left on the phone): never stay stuck behind the lock
            _state.value != LockState.LOCKED -> unlock()
        }
    }

    /** MainActivity.onStop. */
    fun onBackground(now: Long = System.currentTimeMillis()) {
        backgroundedAt = now
    }

    fun unlock() {
        _state.value = LockState.UNLOCKED
        val run = waiting.toList()
        waiting.clear()
        run.forEach { it() }
    }

    /** Runs [action] now if the app is open, otherwise right after it's unlocked. */
    fun afterUnlock(action: () -> Unit) {
        if (_state.value == LockState.UNLOCKED) action() else waiting += action
    }

    fun shouldLock(enabled: Boolean, coldStart: Boolean, awayMs: Long?): Boolean =
        enabled && (coldStart || (awayMs != null && awayMs > RELOCK_AFTER_MS))
}

/** Thin wrapper over BiometricPrompt: Class 2 ("weak") biometrics so face unlock counts, or the phone's PIN. */
object Biometrics {
    private const val AUTHENTICATORS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    /** True if the phone has a fingerprint, face or screen lock (PIN, pattern, password) the app may use. */
    fun isAvailable(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS

    fun prompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit = {},
    ) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED && errorCode != BiometricPrompt.ERROR_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    ) {
                        onError(errString.toString())
                    }
                }
            },
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(AUTHENTICATORS)
                .build(),
        )
    }
}

/** The Activity behind a Compose context (it may be wrapped, e.g. by the theme). */
tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}
