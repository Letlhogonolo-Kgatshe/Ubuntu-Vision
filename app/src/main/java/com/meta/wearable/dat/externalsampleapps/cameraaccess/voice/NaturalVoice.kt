package com.meta.wearable.dat.externalsampleapps.cameraaccess.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsKokoroModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import java.io.File
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream

/**
 * Natural voices (Kokoro, via sherpa-onnx), spoken on the phone with no connection. English only.
 *
 * The voice pack (about 330 MB) is downloaded once (Wi-Fi recommended) into the app's files. Speech is made one sentence
 * at a time and played as it's made, so long replies start quickly. The model is unloaded after a few idle minutes.
 */
object NaturalVoice {
    private const val TAG = "NaturalVoice"

    data class Voice(val id: String, val name: String, val description: String, val speakerId: Int)

    /** The three voices offered (speaker numbers in Kokoro's English model). */
    val VOICES = listOf(
        Voice("sarah", "Sarah", "Warm, clear · American", 3),
        Voice("adam", "Adam", "Deep, steady · American", 5),
        Voice("michael", "Michael", "Calm, friendly · American", 6),
    )
    /** The speed slider's stops (owner, 30 Nov: 0.5x, 1x, 1.25x, 1.5x, 1.75x and 2x). */
    val SPEEDS = listOf(0.5f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
    /** Download size. The full-precision model: on the S21 the smaller int8 one was 1.6× slower than speech plays. */
    const val PACK_MB = 330

    private const val PACK_URL = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-en-v0_19.tar.bz2"
    private const val LEXICON_URL = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/lexicon-en-us.txt"
    private val PACK_FILES = listOf("model.onnx", "voices.bin", "tokens.txt")
    private const val LEXICON = "lexicon-en-us.txt"
    private const val IDLE_UNLOAD_MS = 3 * 60_000L

    sealed class Pack {
        object Missing : Pack()
        data class Downloading(val percent: Int, val step: String) : Pack()
        object Ready : Pack()
        data class Failed(val message: String) : Pack()
    }

    private lateinit var appContext: Context
    private val _pack = MutableStateFlow<Pack>(Pack.Missing)
    val pack: StateFlow<Pack> = _pack

    /** Which voice is speaking a sample right now (for the ▶ buttons), or null. */
    private val _previewing = MutableStateFlow<String?>(null)
    val previewing: StateFlow<String?> = _previewing

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null

    fun init(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        _pack.value = if (isInstalled()) Pack.Ready else Pack.Missing
    }

    private fun dir() = File(appContext.filesDir, "voices/kokoro-en")
    fun isInstalled(): Boolean = ::appContext.isInitialized && (PACK_FILES + LEXICON).all { File(dir(), it).length() > 0 }

    /** Natural voice is used when the pack is there and the owner didn't pick the phone's voice. */
    val isActive: Boolean
        get() = ::appContext.isInitialized && SettingsManager.voiceMode != SettingsManager.VOICE_PHONE && isInstalled()

    // ---------------- pack ----------------

    fun download() {
        if (downloadJob?.isActive == true) return
        downloadJob = scope.launch {
            val tmp = File(appContext.cacheDir, "kokoro.tar.bz2")
            val out = dir().apply { mkdirs() }
            try {
                val http = com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Http.shared.newBuilder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build()
                fetch(http, PACK_URL, tmp) { _pack.value = Pack.Downloading(it * 85 / 100, "Downloading") }
                _pack.value = Pack.Downloading(85, "Unpacking")
                TarArchiveInputStream(BZip2CompressorInputStream(tmp.inputStream().buffered(1 shl 16))).use { tar ->
                    while (isActive) {
                        val entry = tar.nextEntry ?: break
                        val name = entry.name.substringAfterLast('/')
                        if (entry.isDirectory || name !in PACK_FILES) continue
                        File(out, "$name.part").outputStream().use { tar.copyTo(it, 1 shl 16) }
                        File(out, "$name.part").renameTo(File(out, name))
                    }
                }
                tmp.delete()
                File(out, "model.int8.onnx").delete() // left from an earlier version
                _pack.value = Pack.Downloading(95, "Downloading dictionary")
                fetch(http, LEXICON_URL, File(out, LEXICON)) { _pack.value = Pack.Downloading(95 + it * 5 / 100, "Downloading dictionary") }
                _pack.value = if (isInstalled()) Pack.Ready else Pack.Failed("The voice pack is incomplete. Try again.")
            } catch (e: Exception) {
                Log.e(TAG, "Voice pack download failed", e)
                tmp.delete()
                _pack.value = Pack.Failed(if (e is java.io.IOException) "Download stopped. Check your connection and try again." else (e.message ?: "Download failed."))
            }
        }
    }

    fun cancelDownload() { downloadJob?.cancel(); _pack.value = if (isInstalled()) Pack.Ready else Pack.Missing }

    fun remove() {
        stop()
        synchronized(engineLock) { release() }
        dir().deleteRecursively()
        _pack.value = Pack.Missing
    }

    private fun fetch(http: OkHttpClient, url: String, to: File, progress: (Int) -> Unit) {
        val part = File(to.path + ".part")
        http.newCall(Request.Builder().url(url).build()).execute().use { resp ->
            if (!resp.isSuccessful) throw java.io.IOException("HTTP ${resp.code}")
            val body = resp.body ?: throw java.io.IOException("Empty download")
            val total = body.contentLength().takeIf { it > 0 } ?: -1L
            var done = 0L
            var last = -1
            body.byteStream().use { input ->
                part.outputStream().use { output ->
                    val buf = ByteArray(1 shl 16)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        if (downloadJob?.isActive == false) throw java.io.IOException("Cancelled")
                        output.write(buf, 0, n)
                        done += n
                        val pct = if (total > 0) (done * 100 / total).toInt() else 0
                        if (pct != last) { last = pct; progress(pct) }
                    }
                }
            }
        }
        if (!part.renameTo(to)) { part.copyTo(to, overwrite = true); part.delete() }
    }

    // ---------------- engine ----------------

    private val engineLock = Any()
    private var tts: OfflineTts? = null
    private var text: KokoroText? = null
    private val main = Handler(Looper.getMainLooper())
    private val unload = Runnable { synchronized(engineLock) { release() } }

    private fun engine(): Pair<OfflineTts, KokoroText>? = synchronized(engineLock) {
        main.removeCallbacks(unload)
        tts?.let { return it to text!! }
        if (!isInstalled()) return null
        val d = dir()
        val t0 = System.currentTimeMillis()
        val config = OfflineTtsConfig(
            model = OfflineTtsModelConfig(
                kokoro = OfflineTtsKokoroModelConfig(
                    model = File(d, "model.onnx").path,
                    voices = File(d, "voices.bin").path,
                    tokens = File(d, "tokens.txt").path,
                ),
                numThreads = threads,
                provider = "cpu",
            ),
        )
        return try {
            val engine = OfflineTts(null, config)
            val kt = KokoroText(KokoroText.loadLexicon(File(d, LEXICON)))
            tts = engine; text = kt
            Log.i(TAG, "Loaded in ${System.currentTimeMillis() - t0} ms")
            engine to kt
        } catch (e: Throwable) {
            Log.e(TAG, "Couldn't load the voice", e)
            null
        }
    }

    /** CPU threads for the voice model (the speed test tries others). */
    @Volatile var threads = 4
        set(value) { field = value; synchronized(engineLock) { release() } }

    private fun release() { tts?.release(); tts = null; text = null }

    /** Frees the voice model now if nothing is queued or playing (low memory); it loads again on the next sentence. */
    fun releaseIfIdle() = synchronized(engineLock) {
        // [working] is set before the worker asks for the engine, so a sentence never loses its model mid-way:
        // if it starts right after this check, engine() waits for the lock and loads the model again.
        if (working || queue.isNotEmpty()) return@synchronized
        main.removeCallbacks(unload)
        release()
    }

    /** True from the moment the worker takes an item until it's done with it. */
    @Volatile private var working = false

    /** For the speed test: makes speech without playing it. Returns (seconds of audio, milliseconds taken). */
    fun measure(text: String, voiceId: String): Pair<Float, Long>? {
        val (engine, kt) = engine() ?: return null
        val voice = VOICES.first { it.id == voiceId }
        val t0 = System.currentTimeMillis()
        var samples = 0L
        for (s in kt.phonemize(text)) {
            val audio = engine.generateWithConfig("", GenerationConfig(sid = voice.speakerId, speed = 1f, phonemeCodepoints = arrayOf(s.codePoints().toArray())))
            samples += audio.samples.size
        }
        return samples.toFloat() / engine.sampleRate() to (System.currentTimeMillis() - t0)
    }

    // ---------------- speaking ----------------

    private sealed class Item {
        class Say(val text: String, val voice: Voice, val speed: Float, val onDone: (() -> Unit)?) : Item()
        class Then(val run: () -> Unit) : Item()
    }

    private val queue = LinkedBlockingQueue<Pair<Int, Item>>()
    private val generation = AtomicInteger(0)
    @Volatile private var track: AudioTrack? = null
    private var worker: Thread? = null

    /** Speaks [text] after anything already queued (or instead of it with [flush]); [onDone] runs on the main thread. */
    fun say(text: String, flush: Boolean = false, voiceId: String? = null, onDone: (() -> Unit)? = null) {
        if (flush) stop()
        val voice = VOICES.firstOrNull { it.id == (voiceId ?: SettingsManager.naturalVoice) } ?: VOICES[0]
        enqueue(Item.Say(text, voice, SettingsManager.voiceSpeed, onDone))
    }

    /** Runs [action] on the main thread once everything queued before it has been spoken. */
    fun then(action: () -> Unit) = enqueue(Item.Then(action))

    /** Stops speaking now and drops whatever was waiting. Pending callbacks don't run. */
    fun stop() {
        generation.incrementAndGet()
        queue.clear()
        track?.let { runCatching { it.pause(); it.flush() } }
        SpeechFloor.naturalSpeaking(false)
        if (_previewing.value != null) SpeechFloor.sampleFinished()
        _previewing.value = null
    }

    /** "▶" on a voice card: a short sample in that voice. Tapping again stops it. */
    fun preview(voiceId: String) {
        if (_previewing.value == voiceId) { stop(); return }
        stop()
        _previewing.value = voiceId
        SpeechFloor.sampleStarted()
        val name = VOICES.firstOrNull { it.id == voiceId }?.name ?: "your assistant"
        say("Hi, I'm $name. This is how I'll sound when Ubuntu Vision talks to you.", voiceId = voiceId) {
            if (_previewing.value == voiceId) { _previewing.value = null; SpeechFloor.sampleFinished() }
        }
    }

    private fun enqueue(item: Item) {
        queue.put(generation.get() to item)
        synchronized(this) {
            if (worker?.isAlive != true) worker = Thread(::loop, "NaturalVoice").apply { isDaemon = true; start() }
        }
    }

    private fun loop() {
        while (true) {
            val (gen, item) = queue.poll(30, TimeUnit.SECONDS) ?: run { scheduleUnload(); return }
            working = true
            if (gen != generation.get()) { working = false; continue }
            when (item) {
                is Item.Then -> main.post { if (gen == generation.get()) item.run() }
                is Item.Say -> {
                    SpeechFloor.naturalSpeaking(true)
                    speakNow(gen, item)
                    if (queue.isEmpty()) SpeechFloor.naturalSpeaking(false)
                    item.onDone?.let { done -> main.post { if (gen == generation.get()) done() } }
                }
            }
            working = false
            if (queue.isEmpty()) scheduleUnload()
        }
    }

    private fun scheduleUnload() { main.removeCallbacks(unload); main.postDelayed(unload, IDLE_UNLOAD_MS) }

    private fun speakNow(gen: Int, item: Item.Say) {
        val (engine, kt) = engine() ?: return
        val sentences = kt.phonemize(item.text)
        if (sentences.isEmpty()) return
        val t = audioTrack(engine.sampleRate())
        t.play()
        var written = 0L
        for (sentence in sentences) {
            if (gen != generation.get()) break
            val cfg = GenerationConfig(sid = item.voice.speakerId, speed = item.speed, phonemeCodepoints = arrayOf(sentence.codePoints().toArray()))
            try {
                engine.generateWithConfigAndCallback("", cfg, object : (FloatArray) -> Int {
                    override fun invoke(samples: FloatArray): Int {
                        if (gen != generation.get()) return 0
                        t.write(samples, 0, samples.size, AudioTrack.WRITE_BLOCKING)
                        written += samples.size
                        return 1
                    }
                })
            } catch (e: Throwable) {
                Log.e(TAG, "Speech failed for a sentence", e)
            }
        }
        // Let the last of the audio play out before saying we're done.
        if (gen == generation.get()) {
            val rate = engine.sampleRate()
            while (gen == generation.get() && t.playbackHeadPosition < written - rate / 50) Thread.sleep(20)
        }
        runCatching { t.stop() }
        t.release()
        if (track === t) track = null
    }

    /** A fresh track per reply, so its play position starts at zero. */
    private fun audioTrack(rate: Int): AudioTrack {
        val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT)
        return AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_FLOAT).build())
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(maxOf(min, rate * 4 * 30)) // 30 s, so the next sentence is made while this one plays
            .build()
            .also {
                // With a long buffer, playback would otherwise wait until the buffer is full.
                it.setStartThresholdInFrames(rate / 10)
                track = it
            }
    }
}
