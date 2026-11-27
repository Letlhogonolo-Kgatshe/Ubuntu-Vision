package com.meta.wearable.dat.externalsampleapps.cameraaccess.voice

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Only one voice at a time. The app's own speech (Read page, SOS, alerts, meeting prompts: [Speaker] with the
 * natural or phone voice) "takes the floor": while it speaks, a Gemini Live session's audio is stopped and dropped,
 * and the mic isn't sent to Gemini, so Gemini neither talks over it nor answers it.
 */
object SpeechFloor {
    private val phoneUtterances = AtomicInteger(0)
    @Volatile private var naturalSpeaking = false

    private val _appSpeaking = MutableStateFlow(false)
    val appSpeaking: StateFlow<Boolean> = _appSpeaking

    /** Set by a Gemini Live session: silence its playback when the app starts speaking. */
    @Volatile var onAppSpeechStart: (() -> Unit)? = null

    val isAppSpeaking: Boolean get() = _appSpeaking.value

    fun phoneStarted() { phoneUtterances.incrementAndGet(); refresh() }
    fun phoneFinished() { if (phoneUtterances.decrementAndGet() < 0) phoneUtterances.set(0); refresh() }
    fun naturalSpeaking(on: Boolean) { naturalSpeaking = on; refresh() }

    @Synchronized private fun refresh() {
        val now = phoneUtterances.get() > 0 || naturalSpeaking
        val was = _appSpeaking.value
        _appSpeaking.value = now
        if (now && !was) onAppSpeechStart?.invoke()
    }
}
