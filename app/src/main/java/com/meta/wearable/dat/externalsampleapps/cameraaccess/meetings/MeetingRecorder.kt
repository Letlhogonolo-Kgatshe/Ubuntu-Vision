package com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings

import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Redact
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.OnlineText
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * Meeting notes, like the iOS OpenVision app's MeetingNotesController: transcribe continuously with the
 * phone's speech recognition (on-device when available), stop on "stop taking notes" or the Stop
 * button, then write a summary with the user's AI and speak a short recap.
 */
object MeetingRecorder {
    private const val TAG = "MeetingRecorder"

    data class State(
        val recordingId: String? = null,
        val livePartial: String = "",
        val summarizingId: String? = null,
    ) {
        val isRecording get() = recordingId != null
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    /** Set by the session view model: speaks the recap (or an error) aloud. */
    var speak: ((String) -> Unit)? = null

    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var recognizer: SpeechRecognizer? = null
    private var appContext: Context? = null
    private var startedAt = 0L

    fun start(context: Context) = main.post {
        if (_state.value.isRecording) return@post
        val ctx = context.applicationContext
        appContext = ctx
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            speak?.invoke("Speech recognition isn't available on this phone, so I can't take notes.")
            return@post
        }
        val meeting = Meeting()
        MeetingStore.upsert(meeting)
        startedAt = meeting.startedAt
        _state.value = State(recordingId = meeting.id)
        recognizer = createRecognizer(ctx).apply { setRecognitionListener(listener) }
        listen()
        Log.d(TAG, "Meeting ${meeting.id} started")
    }

    fun stop() = main.post {
        val id = _state.value.recordingId ?: return@post
        recognizer?.cancel()
        recognizer?.destroy()
        recognizer = null
        _state.value = State(summarizingId = id)
        val meeting = MeetingStore.get(id)?.copy(endedAt = System.currentTimeMillis()) ?: return@post
        MeetingStore.upsert(meeting)
        summarize(meeting.id, speakRecap = true)
    }

    /** (Re)writes the summary for a stored meeting. */
    fun summarize(id: String, speakRecap: Boolean = false) {
        val meeting = MeetingStore.get(id) ?: return
        _state.value = _state.value.copy(summarizingId = id)
        scope.launch {
            val updated = try {
                if (MeetingLogic.wordCount(meeting.transcript) == 0) throw IllegalStateException("Nothing was transcribed.")
                val (reply, by) = OnlineText.complete(MeetingLogic.SUMMARY_SYSTEM, MeetingLogic.finalPrompt(meeting.timestampedTranscript), json = true)
                val summary = MeetingLogic.parseSummary(reply)
                if (speakRecap) speak?.invoke(MeetingLogic.spokenRecap(summary))
                meeting.copy(summary = summary, summarizedBy = by, summaryError = null)
            } catch (e: Exception) {
                Log.w(TAG, "Summary failed: ${Redact.clean(e.message)}")
                if (speakRecap) speak?.invoke("Notes saved, but I couldn't write the summary: ${e.message}")
                meeting.copy(summaryError = e.message ?: "Summary failed")
            }
            MeetingStore.upsert(updated)
            if (_state.value.summarizingId == id) _state.value = _state.value.copy(summarizingId = null)
        }
    }

    // ---- transcription ----

    private fun createRecognizer(ctx: Context): SpeechRecognizer =
        if (Build.VERSION.SDK_INT >= 31 && runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(ctx) }.getOrDefault(false))
            SpeechRecognizer.createOnDeviceSpeechRecognizer(ctx)
        else SpeechRecognizer.createSpeechRecognizer(ctx)

    private fun listen() {
        if (!_state.value.isRecording) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 15_000L)
        }
        try {
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            main.postDelayed({ listen() }, 800)
        }
    }

    private fun append(text: String) {
        val id = _state.value.recordingId ?: return
        val meeting = MeetingStore.get(id) ?: return
        val stopBefore = MeetingLogic.textBeforeStopCommand(text)
        val keep = stopBefore ?: text
        val updated = if (keep.isNotBlank()) {
            meeting.copy(segments = meeting.segments + Segment(((System.currentTimeMillis() - startedAt) / 1000).toInt(), keep.trim()))
        } else meeting
        MeetingStore.upsert(updated)
        if (stopBefore != null) stop()
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onPartialResults(partialResults: Bundle?) {
            partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let {
                _state.value = _state.value.copy(livePartial = it)
            }
        }

        override fun onResults(results: Bundle?) {
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            _state.value = _state.value.copy(livePartial = "")
            if (text.isNotBlank()) append(text)
            listen()
        }

        override fun onError(error: Int) {
            if (!_state.value.isRecording) return
            // Silence and "no match" are normal in a meeting: keep listening.
            main.postDelayed({ listen() }, if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 600 else 150)
        }
    }
}
