package com.meta.wearable.dat.externalsampleapps.cameraaccess.chat

import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Redact
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.NaturalVoice
import com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.PhoneVoice
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Voice loop for the turn-based cloud backends (OpenAI, Claude), like the iOS OpenVision app's
 * VoiceAgent: listen with Android speech recognition → send the text (plus the current camera
 * frame when the user asks about what they see) → speak the reply with text-to-speech → listen again.
 *
 * All SpeechRecognizer / TextToSpeech calls happen on the main thread.
 */
class ChatVoiceSession(
    context: Context,
    private val scope: CoroutineScope,
    private val backend: ChatBackend,
    private val latestFrame: () -> Bitmap?,
) {
    /** WAITING_WAKE = listening, but only acting on speech that starts with the wake word. */
    enum class Phase { STARTING, WAITING_WAKE, LISTENING, THINKING, SPEAKING }

    var onPhase: ((Phase) -> Unit)? = null
    var onUserText: ((partial: String, final: Boolean) -> Unit)? = null
    var onReply: ((String) -> Unit)? = null
    var onToolStatus: ((String?) -> Unit)? = null
    var onError: ((String) -> Unit)? = null
    /** Speech recognition can't do this language here (no offline pack while offline): the session should end. */
    var onSpeechUnavailable: (() -> Unit)? = null
    /** The first time speech is recognised in this session (e.g. to load the offline brain only once it can hear). */
    var onHeard: (() -> Unit)? = null
    private var heardOnce = false

    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    /** True while we stop the phone voice ourselves (stop / interrupt): those cut-offs don't reopen the mic. */
    private var cuttingOff = false
    /** Replies in the natural voice (Kokoro) instead of the phone's text-to-speech; checked again before every reply (quick voice button). */
    private var natural = false
    private var active = false
    private var turnJob: Job? = null
    private var consecutiveErrors = 0

    // Wake word ("Ok Vision") + conversation mode: after the wake word or a reply, follow-ups
    // are accepted without it until this time.
    private val wakeEnabled = SettingsManager.wakeWordEnabled
    private val wakeWord = SettingsManager.wakeWord.lowercase(Locale.getDefault()).trim()
    private var followUpUntil = 0L

    private val inConversation get() = !wakeEnabled || System.currentTimeMillis() < followUpUntil

    fun start() = main.post {
        if (active) return@post
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onError?.invoke("Speech recognition isn't available on this phone. Install or enable the Google app.")
            return@post
        }
        active = true
        onPhase?.invoke(Phase.STARTING)
        NaturalVoice.init(appContext)
        natural = NaturalVoice.isActive
        // The shared phone voice (voice/PhoneVoice): no engine of our own to start or shut down.
        PhoneVoice.init(appContext)
        main.post { listen() }
        recognizer = OfflineSpeech.create(appContext).apply { setRecognitionListener(listener) }
    }

    fun stop() = main.post {
        active = false
        turnJob?.cancel()
        turnJob = null
        recognizer?.cancel()
        recognizer?.destroy()
        recognizer = null
        NaturalVoice.stop()
        cutOff()
    }

    /** Stop speaking and go back to listening (tap-to-interrupt). */
    fun interrupt() = main.post {
        if (!active) return@post
        turnJob?.cancel()
        NaturalVoice.stop()
        cutOff()
        listen()
    }

    private fun listen() {
        if (!active) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, OfflineSpeech.languageTag(appContext))
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
            // Offline brain, or no signal: use the phone's on-device speech recognition.
            if (backend.offline || !com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.OfflineBrain.online()) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
        try {
            recognizer?.cancel()
            recognizer?.startListening(intent)
            onPhase?.invoke(if (inConversation) Phase.LISTENING else Phase.WAITING_WAKE)
        } catch (e: Exception) {
            Log.e(TAG, "startListening failed: ${Redact.clean(e.message)}")
            main.postDelayed({ listen() }, 1000)
        }
    }

    private val listener: RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                ?.takeIf { it.isNotBlank() } ?: return
            if (!heardOnce) { heardOnce = true; onHeard?.invoke() }
            // While waiting for the wake word, don't show unrelated chatter.
            if (inConversation || afterWakeWord(partial) != null) onUserText?.invoke(partial, false)
        }

        override fun onResults(results: Bundle?) {
            consecutiveErrors = 0
            val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
            if (heard.isEmpty()) { listen(); return }
            // Heard during a voice sample: that was the app, not the user.
            if (com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.SpeechFloor.micBlockedBySample) { listen(); return }

            val stripped = afterWakeWord(heard)
            if (stripped != null) com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Feedback.cue(appContext, com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Feedback.Cue.HEARD)
            val text = when {
                stripped != null -> stripped      // "Ok Vision, what's this?" → "what's this?"
                inConversation -> heard           // follow-up, no wake word needed
                else -> { listen(); return }      // not for us
            }
            if (text.isEmpty()) {
                // Just the wake word: acknowledge and wait for the question.
                followUpUntil = System.currentTimeMillis() + FOLLOW_UP_MS
                speak("Yes?")
                return
            }
            if (isEndPhrase(text)) {
                followUpUntil = 0
                onUserText?.invoke("", true)
                listen()
                return
            }
            onUserText?.invoke(text, true)
            handleTurn(text)
        }

        override fun onError(error: Int) {
            if (!active) return
            when (error) {
                // Silence / nothing recognised: just listen again.
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> listen()
                // 12 / 13: no recogniser for this language here (offline: the Google app's offline pack is missing).
                // Retrying can't help and each try beeps (offline test, 30 Nov: 16 retries): stop and say so once.
                SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> {
                    Log.w(TAG, "Recognizer error $error: no recogniser for this language here")
                    onSpeechUnavailable?.invoke()
                }
                // 8: busy. Retrying the same recogniser stays busy (offline test, 1 Dec: a loop every 0.6 s); start a fresh one.
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    consecutiveErrors++
                    Log.w(TAG, "Recognizer busy (x$consecutiveErrors): starting a fresh one")
                    recognizer?.cancel(); recognizer?.destroy(); recognizer = null
                    main.postDelayed({
                        if (!active) return@postDelayed
                        recognizer = OfflineSpeech.create(appContext).apply { setRecognitionListener(listener) }
                        listen()
                    }, 500L * consecutiveErrors.coerceAtMost(4))
                }
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    onError?.invoke("Microphone permission is needed for voice input.")
                }
                else -> {
                    consecutiveErrors++
                    Log.w(TAG, "Recognizer error $error (x$consecutiveErrors)")
                    if (consecutiveErrors >= 5) {
                        onError?.invoke(
                            if (backend.offline) "Speech recognition keeps failing (error $error). For offline use, download your language in the Google app (Settings, Voice, Offline speech recognition)."
                            else "Speech recognition keeps failing (error $error). Check your internet connection."
                        )
                        consecutiveErrors = 0
                    }
                    main.postDelayed({ listen() }, 600)
                }
            }
        }
    }

    private fun handleTurn(text: String) {
        onPhase?.invoke(Phase.THINKING)
        // The voice and speed may have changed mid-conversation (quick voice button): the next reply uses them.
        natural = NaturalVoice.isActive
        // Full size to read print; smaller for just looking (PhotoSize).
        val image = if (wantsVision(text)) latestFrame()?.let { PhotoSize.fit(it, PhotoSize.maxPx(text, SettingsManager.dataSaverNow)) } else null
        var streamed = false
        turnJob = scope.launch {
            try {
                val reply = backend.reply(
                    text, image,
                    onToolRunning = { status -> main.post { onToolStatus?.invoke(status) } },
                    // Start talking at the first sentence instead of waiting for the whole answer.
                    onSentence = { sentence -> main.post { if (active) { streamed = true; speakChunk(sentence) } } },
                )
                main.post {
                    if (!active) return@post
                    onReply?.invoke(reply)
                    if (streamed) finishStream() else speak(reply)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                main.post {
                    onError?.invoke(e.message ?: "${backend.label} failed")
                    if (active) listen()
                }
            }
        }
    }

    private var chunkNo = 0

    /** The reply has been spoken: follow-ups need no wake word for a while, and the mic opens again. */
    private fun afterReply() {
        followUpUntil = System.currentTimeMillis() + FOLLOW_UP_MS
        if (active) listen()
    }

    private fun speakChunk(sentence: String) {
        if (natural) {
            recognizer?.cancel()
            onPhase?.invoke(Phase.SPEAKING)
            NaturalVoice.say(sentence)
            return
        }
        recognizer?.cancel()
        onPhase?.invoke(Phase.SPEAKING)
        PhoneVoice.speak(sentence, id = "chunk-${chunkNo++}")
    }

    /** After the last streamed sentence: a tiny silent "reply" utterance whose end hands the mic back. */
    private fun finishStream() {
        if (natural) { NaturalVoice.then(::afterReply); return }
        PhoneVoice.marker("reply-${System.currentTimeMillis()}") { completed -> replyEnded(completed) }
    }

    private fun speak(text: String) {
        if (natural) {
            recognizer?.cancel()
            onPhase?.invoke(Phase.SPEAKING)
            NaturalVoice.say(text, flush = true) { afterReply() }
            return
        }
        recognizer?.cancel() // don't transcribe our own voice
        onPhase?.invoke(Phase.SPEAKING)
        PhoneVoice.speak(text, flush = true, id = "reply-${System.currentTimeMillis()}") { completed -> replyEnded(completed) }
    }

    /** The phone voice finished the reply: follow-ups and the mic, or just the mic if it failed. Not after our own cut-off. */
    private fun replyEnded(completed: Boolean) {
        if (cuttingOff) return
        if (completed) afterReply() else if (active) listen()
    }

    /** Stops the phone voice without its cancelled reply reopening the mic. */
    private fun cutOff() {
        cuttingOff = true
        PhoneVoice.stop()
        main.post { cuttingOff = false } // runs after PhoneVoice's stop, which is posted first
    }

    /**
     * If [heard] starts with the wake word (a little leeway for "uh, ok vision"), returns what
     * follows it (possibly ""). Otherwise null.
     */
    private fun afterWakeWord(heard: String): String? {
        val lower = heard.lowercase(Locale.getDefault())
        val variants = listOf(wakeWord, "ok vision", "okay vision", "o.k. vision", "ok, vision", "hey vision", "hi vision")
            .filter { it.isNotBlank() }.distinct()
        for (v in variants) {
            val idx = lower.indexOf(v)
            if (idx in 0..12) {
                return heard.substring(idx + v.length).trimStart(' ', ',', '.', '!', '?').trim()
            }
        }
        return null
    }

    private fun isEndPhrase(text: String) =
        text.lowercase(Locale.getDefault()).trim(' ', '.', '!').let {
            it == "stop" || it == "goodbye" || it == "bye" || it == "never mind" || it == "nevermind" ||
                it == "that's all" || it == "thank you that's all" || it == "stop listening" || it == "cancel"
        }

    companion object {
        private const val TAG = "ChatVoiceSession"
        private const val FOLLOW_UP_MS = 20_000L

        // Like the iOS OpenVision app's photo commands: only send the camera frame when the user is asking
        // about what they see, so ordinary questions stay fast and cheap.
        private val VISION_WORDS = Regex(
            "\\b(see|seeing|look|looking|this|that|these|those|here|read|describe|picture|photo|identify|what is it|what's this|in front of me|holding)\\b",
            RegexOption.IGNORE_CASE,
        )

        fun wantsVision(text: String) = VISION_WORDS.containsMatchIn(text)
    }
}
