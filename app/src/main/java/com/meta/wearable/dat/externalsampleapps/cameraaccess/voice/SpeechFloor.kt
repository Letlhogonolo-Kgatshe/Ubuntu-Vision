package com.meta.wearable.dat.externalsampleapps.cameraaccess.voice

import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Only one voice at a time. The app's own speech (Read page, SOS, alerts, meeting prompts: [Speaker] with the
 * natural or phone voice) "takes the floor": while it speaks, a Gemini Live session's audio is stopped and dropped,
 * so Gemini doesn't talk over it. The mic still reaches Gemini, so "stop" works (stop_speaking tool).
 */
object SpeechFloor {
    private val phoneUtterances = AtomicInteger(0)
    @Volatile private var naturalSpeaking = false

    private val _appSpeaking = MutableStateFlow(false)
    val appSpeaking: StateFlow<Boolean> = _appSpeaking

    /** Set by a Gemini Live session: silence its playback when the app starts speaking. */
    @Volatile var onAppSpeechStart: (() -> Unit)? = null

    /** True while an AI conversation holds the mic (so the "stop" listener stays off). */
    @Volatile var aiSessionActive = false

    /** Told whenever the app starts or stops speaking. */
    val listeners = CopyOnWriteArrayList<(Boolean) -> Unit>()

    val isAppSpeaking: Boolean get() = _appSpeaking.value

    // ---- Voice samples ("hear this voice") ----
    // A sample is the app talking, not the user. While one plays (plus a moment for the echo to die down), what the
    // mic hears must never reach a conversation: once, a Gemini voice sample ("Hi, I'm Charon…") was taken as the
    // owner's words and even remembered.
    private val samples = AtomicInteger(0)
    @Volatile private var quietUntil = 0L

    fun sampleStarted() { samples.incrementAndGet() }
    fun sampleFinished() { if (samples.decrementAndGet() < 0) samples.set(0); quietUntil = System.currentTimeMillis() + SAMPLE_ECHO_MS }
    /** For samples whose end isn't reported (the phone's own voice): treat [ms] from now as sample time. */
    fun sampleFor(ms: Long) { quietUntil = maxOf(quietUntil, System.currentTimeMillis() + ms + SAMPLE_ECHO_MS) }

    /** True while a voice sample plays or just finished: drop mic audio / recognised speech. */
    val micBlockedBySample: Boolean get() = samples.get() > 0 || System.currentTimeMillis() < quietUntil

    private const val SAMPLE_ECHO_MS = 700L

    fun phoneStarted() { phoneUtterances.incrementAndGet(); refresh() }
    fun phoneFinished() { if (phoneUtterances.decrementAndGet() < 0) phoneUtterances.set(0); refresh() }
    fun naturalSpeaking(on: Boolean) { naturalSpeaking = on; refresh() }
    fun reset() { phoneUtterances.set(0); naturalSpeaking = false; refresh() }

    @Synchronized private fun refresh() {
        val now = phoneUtterances.get() > 0 || naturalSpeaking
        val was = _appSpeaking.value
        if (now == was) return
        _appSpeaking.value = now
        if (now) onAppSpeechStart?.invoke()
        listeners.forEach { runCatching { it(now) } }
    }
}
