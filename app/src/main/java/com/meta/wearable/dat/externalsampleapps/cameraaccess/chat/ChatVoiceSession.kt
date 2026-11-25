package com.meta.wearable.dat.externalsampleapps.cameraaccess.chat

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
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Voice loop for the turn-based cloud backends (OpenAI, Grok, Hermes), like OpenVision's
 * VoiceAgent: listen with Android speech recognition → send the text (plus the current camera
 * frame when the user asks about what they see) → speak the reply with text-to-speech → listen again.
 *
 * All SpeechRecognizer / TextToSpeech calls happen on the main thread.
 */
class ChatVoiceSession(
    context: Context,
    private val scope: CoroutineScope,
    private val endpoint: ChatEndpoint,
    private val latestFrame: () -> Bitmap?,
) {
    enum class Phase { STARTING, LISTENING, THINKING, SPEAKING }

    var onPhase: ((Phase) -> Unit)? = null
    var onUserText: ((partial: String, final: Boolean) -> Unit)? = null
    var onReply: ((String) -> Unit)? = null
    var onToolStatus: ((String?) -> Unit)? = null
    var onError: ((String) -> Unit)? = null

    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var active = false
    private var turnJob: Job? = null
    private var consecutiveErrors = 0

    fun start() = main.post {
        if (active) return@post
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onError?.invoke("Speech recognition isn't available on this phone. Install or enable the Google app.")
            return@post
        }
        active = true
        onPhase?.invoke(Phase.STARTING)
        tts = TextToSpeech(appContext) { status ->
            main.post {
                ttsReady = status == TextToSpeech.SUCCESS
                if (!ttsReady) Log.e(TAG, "TextToSpeech init failed: $status")
                tts?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                tts?.language = Locale.getDefault()
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) { main.post { if (active) listen() } }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { main.post { if (active) listen() } }
                })
                listen()
            }
        }
        recognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply { setRecognitionListener(listener) }
    }

    fun stop() = main.post {
        active = false
        turnJob?.cancel()
        turnJob = null
        recognizer?.cancel()
        recognizer?.destroy()
        recognizer = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        ttsReady = false
    }

    /** Stop speaking and go back to listening (tap-to-interrupt). */
    fun interrupt() = main.post {
        if (!active) return@post
        turnJob?.cancel()
        tts?.stop()
        listen()
    }

    private fun listen() {
        if (!active) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
        }
        try {
            recognizer?.cancel()
            recognizer?.startListening(intent)
            onPhase?.invoke(Phase.LISTENING)
        } catch (e: Exception) {
            Log.e(TAG, "startListening failed: ${e.message}")
            main.postDelayed({ listen() }, 1000)
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onPartialResults(partialResults: Bundle?) {
            partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                ?.takeIf { it.isNotBlank() }?.let { onUserText?.invoke(it, false) }
        }

        override fun onResults(results: Bundle?) {
            consecutiveErrors = 0
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
            if (text.isEmpty()) { listen(); return }
            onUserText?.invoke(text, true)
            handleTurn(text)
        }

        override fun onError(error: Int) {
            if (!active) return
            when (error) {
                // Silence / nothing recognised: just listen again.
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> listen()
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    onError?.invoke("Microphone permission is needed for voice input.")
                }
                else -> {
                    consecutiveErrors++
                    Log.w(TAG, "Recognizer error $error (x$consecutiveErrors)")
                    if (consecutiveErrors >= 5) {
                        onError?.invoke("Speech recognition keeps failing (error $error). Check your internet connection.")
                        consecutiveErrors = 0
                    }
                    main.postDelayed({ listen() }, 600)
                }
            }
        }
    }

    private fun handleTurn(text: String) {
        onPhase?.invoke(Phase.THINKING)
        val image = if (wantsVision(text)) latestFrame() else null
        turnJob = scope.launch {
            try {
                val reply = CloudChat.reply(endpoint, text, image) { status -> main.post { onToolStatus?.invoke(status) } }
                main.post {
                    if (!active) return@post
                    onReply?.invoke(reply)
                    speak(reply)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                main.post {
                    onError?.invoke(e.message ?: "${endpoint.label} failed")
                    if (active) listen()
                }
            }
        }
    }

    private fun speak(text: String) {
        val engine = tts
        if (engine == null || !ttsReady) { listen(); return }
        recognizer?.cancel() // don't transcribe our own voice
        onPhase?.invoke(Phase.SPEAKING)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "reply-${System.currentTimeMillis()}")
    }

    companion object {
        private const val TAG = "ChatVoiceSession"

        // Like OpenVision's photo commands: only send the camera frame when the user is asking
        // about what they see, so ordinary questions stay fast and cheap.
        private val VISION_WORDS = Regex(
            "\\b(see|seeing|look|looking|this|that|these|those|here|read|describe|picture|photo|identify|what is it|what's this|in front of me|holding)\\b",
            RegexOption.IGNORE_CASE,
        )

        fun wantsVision(text: String) = VISION_WORDS.containsMatchIn(text)
    }
}
