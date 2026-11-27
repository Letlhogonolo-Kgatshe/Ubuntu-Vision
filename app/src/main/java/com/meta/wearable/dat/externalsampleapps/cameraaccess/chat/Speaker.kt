package com.meta.wearable.dat.externalsampleapps.cameraaccess.chat

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.NaturalVoice
import com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.SpeechFloor
import java.util.Locale

/** One-off spoken messages outside a conversation (Read page, meeting recaps, SOS, errors). */
object Speaker {
    private var tts: TextToSpeech? = null
    private var ready = false
    private val pending = mutableListOf<String>()
    private lateinit var appContext: Context
    private val main = Handler(Looper.getMainLooper())

    fun init(context: Context) {
        NaturalVoice.init(context)
        if (tts != null) return
        appContext = context.applicationContext
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            tts?.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            tts?.language = Locale.getDefault()
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) = SpeechFloor.phoneFinished()
                @Deprecated("Deprecated in Java") override fun onError(utteranceId: String?) = SpeechFloor.phoneFinished()
                override fun onStop(utteranceId: String?, interrupted: Boolean) = SpeechFloor.phoneFinished()
            })
            if (ready) synchronized(pending) { pending.forEach { say(it) }; pending.clear() }
        }
        // While the app reads something aloud outside an AI session, listen for "stop".
        SpeechFloor.listeners += { speaking -> main.post { if (speaking) StopListener.start() else StopListener.stop() } }
    }

    fun say(text: String) {
        // The natural voice (when chosen and downloaded) speaks English; other languages keep the phone's voice.
        if (NaturalVoice.isActive && Locale.getDefault().language == "en") { NaturalVoice.say(text); return }
        val engine = tts
        if (engine == null || !ready) { synchronized(pending) { pending += text }; return }
        engine.setSpeechRate(com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager.voiceSpeed)
        SpeechFloor.phoneStarted()
        if (engine.speak(text, TextToSpeech.QUEUE_ADD, null, "say-${System.nanoTime()}") != TextToSpeech.SUCCESS) SpeechFloor.phoneFinished()
    }

    /** Stops whatever the app is saying now (both voices) and drops what was waiting. */
    fun stop() {
        synchronized(pending) { pending.clear() }
        NaturalVoice.stop()
        tts?.stop()
        SpeechFloor.reset()
    }

    /**
     * Hears "stop" (or "quiet", "enough", "thula", "yima", "ema", "hou op") while the app is speaking and no AI session
     * holds the mic. Inside an AI session the assistant hears it instead and calls the stop_speaking tool.
     */
    private object StopListener {
        private var recognizer: SpeechRecognizer? = null
        private val words = listOf("stop", "quiet", "enough", "shut up", "be quiet", "thula", "yima", "ema", "hou op", "keep quiet")

        fun start() {
            if (recognizer != null || SpeechFloor.aiSessionActive) return
            if (!::appContext.isInitialized || !SpeechRecognizer.isRecognitionAvailable(appContext)) return
            recognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onPartialResults(partialResults: Bundle?) = check(partialResults)
                    override fun onResults(results: Bundle?) { check(results); restart() }
                    override fun onError(error: Int) = restart()
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
            listen()
        }

        private fun listen() {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            runCatching { recognizer?.startListening(intent) }
        }

        private fun restart() { main.postDelayed({ if (recognizer != null && SpeechFloor.isAppSpeaking) listen() }, 250) }

        private fun check(b: Bundle?) {
            val heard = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.joinToString(" ")?.lowercase() ?: return
            if (words.any { Regex("\\b${Regex.escape(it)}\\b").containsMatchIn(heard) }) { Speaker.stop(); stop() }
        }

        fun stop() {
            recognizer?.let { runCatching { it.cancel(); it.destroy() } }
            recognizer = null
        }
    }
}
