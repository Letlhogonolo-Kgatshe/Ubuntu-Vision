package com.meta.wearable.dat.externalsampleapps.cameraaccess.voice

import android.content.Context
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import java.util.Locale

/**
 * The one phone voice (Android TextToSpeech) for the whole app (TODO_NEXT §6: one shared voice manager instead of a
 * TextToSpeech per feature). Speaker (one-off messages), the chat voice session and spoken timer alerts all speak
 * through it. Each utterance brings its own callbacks; requests made before the engine is ready wait in a queue.
 * The engine shuts itself down after [IDLE_SHUTDOWN_MS] with nothing to say, and starts again on the next request.
 *
 * The live interpreter keeps its own engines on purpose: it looks across every installed voice engine (Qfrency,
 * sherpa-onnx) for the other South African languages, which the default engine here doesn't have.
 */
object PhoneVoice {
    private const val TAG = "PhoneVoice"
    const val IDLE_SHUTDOWN_MS = 3 * 60_000L

    /** What happened to an utterance: spoken to the end, or stopped / failed. */
    fun interface Done { fun done(completed: Boolean) }

    private class Request(val id: String, val text: String?, val flush: Boolean, val rate: Float, val silentMs: Long)

    private val main = Handler(Looper.getMainLooper())
    private lateinit var appContext: Context
    private var tts: TextToSpeech? = null
    @Volatile private var ready = false
    private var starting = false
    private val waiting = mutableListOf<Request>()
    /** Ids handed to the engine and not finished yet (main thread only): a flush stops these. */
    private val inEngine = mutableListOf<String>()
    internal val router = UtteranceRouter<Done>()
    private val idle = Runnable { if (router.isEmpty()) shutdown() }

    fun init(context: Context) {
        if (!::appContext.isInitialized) appContext = context.applicationContext
    }

    val isReady: Boolean get() = ready

    /**
     * Says [text] in the phone's voice. [flush] drops what was queued (their callbacks get `false`). [onStart] runs when
     * it starts playing; [onDone] when it ends. Returns the utterance id. Callbacks run on the main thread.
     */
    fun speak(
        text: String,
        flush: Boolean = false,
        rate: Float = SettingsManager.voiceSpeed,
        id: String = "pv-${System.nanoTime()}",
        onStart: (() -> Unit)? = null,
        onDone: Done? = null,
    ): String {
        router.register(id, onDone, onStart)
        enqueue(Request(id, text, flush, rate, 0))
        return id
    }

    /** A short silence in the queue whose end tells you everything before it has been spoken. */
    fun marker(id: String = "pv-mark-${System.nanoTime()}", onDone: Done): String {
        router.register(id, onDone, null)
        enqueue(Request(id, null, false, 1f, 1))
        return id
    }

    /** Stops speaking and drops everything queued; their callbacks get `false`. */
    fun stop() = main.post {
        synchronized(waiting) { waiting.clear() }
        inEngine.clear()
        tts?.stop()
        router.drainAll().forEach { it.done(false) }
        scheduleIdle()
    }

    private fun enqueue(r: Request) = main.post {
        if (!::appContext.isInitialized) { router.finish(r.id)?.done(false); return@post }
        main.removeCallbacks(idle)
        val engine = tts
        if (engine != null && ready) { play(engine, r); return@post }
        synchronized(waiting) { if (r.flush) waiting.clear(); waiting += r }
        start()
    }

    private fun start() {
        if (starting || tts != null) return
        starting = true
        tts = TextToSpeech(appContext) { status ->
            main.post {
                starting = false
                ready = status == TextToSpeech.SUCCESS
                val engine = tts
                if (!ready || engine == null) {
                    Log.e(TAG, "TextToSpeech init failed: $status")
                    synchronized(waiting) { waiting.forEach { router.finish(it.id)?.done(false) }; waiting.clear() }
                    shutdown(); return@post
                }
                engine.setAudioAttributes(
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
                )
                engine.language = Locale.getDefault()
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { val cb = router.started(utteranceId ?: return); if (cb != null) main.post { cb() } }
                    override fun onDone(utteranceId: String?) = finished(utteranceId, true)
                    @Deprecated("Deprecated in Java") override fun onError(utteranceId: String?) = finished(utteranceId, false)
                    override fun onError(utteranceId: String?, errorCode: Int) = finished(utteranceId, false)
                    override fun onStop(utteranceId: String?, interrupted: Boolean) = finished(utteranceId, false)
                })
                val queued = synchronized(waiting) { waiting.toList().also { waiting.clear() } }
                queued.forEach { play(engine, it) }
                scheduleIdle()
            }
        }
    }

    private fun play(engine: TextToSpeech, r: Request) {
        val mode = if (r.flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        if (r.flush) { inEngine.forEach { router.finish(it)?.done(false) }; inEngine.clear() }
        inEngine += r.id
        val result = if (r.text == null) engine.playSilentUtterance(r.silentMs, mode, r.id)
        else { engine.setSpeechRate(r.rate); engine.speak(r.text, mode, null, r.id) }
        if (result != TextToSpeech.SUCCESS) { inEngine.remove(r.id); router.finish(r.id)?.done(false) }
    }

    private fun finished(id: String?, completed: Boolean) {
        val cb = router.finish(id ?: return)
        main.post { inEngine.remove(id); cb?.done(completed); scheduleIdle() }
    }

    private fun scheduleIdle() {
        main.removeCallbacks(idle)
        main.postDelayed(idle, IDLE_SHUTDOWN_MS)
    }

    private fun shutdown() {
        main.removeCallbacks(idle)
        tts?.let { runCatching { it.stop(); it.shutdown() } }
        tts = null; ready = false; starting = false; inEngine.clear()
    }
}

/**
 * Which callback belongs to which utterance (pure, unit-tested). Each id finishes at most once: TextToSpeech can report
 * both onStop and onError for the same utterance.
 */
class UtteranceRouter<T> {
    private val done = LinkedHashMap<String, T?>()
    private val starts = HashMap<String, () -> Unit>()

    @Synchronized fun register(id: String, onDone: T?, onStart: (() -> Unit)?) {
        done[id] = onDone
        if (onStart != null) starts[id] = onStart
    }

    /** The start callback, once. */
    @Synchronized fun started(id: String): (() -> Unit)? = starts.remove(id)

    /** The done callback, once; null if unknown, already finished, or registered without one. */
    @Synchronized fun finish(id: String): T? {
        starts.remove(id)
        return if (done.containsKey(id)) done.remove(id) else null
    }

    /** Everything still waiting, in order, and forgets it (stop). */
    @Synchronized fun drainAll(): List<T> = done.values.filterNotNull().also { done.clear(); starts.clear() }

    @Synchronized fun isEmpty() = done.isEmpty()
}
