package com.meta.wearable.dat.externalsampleapps.cameraaccess.offline

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.PowerManager
import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.LlmCapability
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.MessageCallback
import com.google.ai.edge.litertlm.ModelInfo
import com.google.ai.edge.litertlm.OpenApiTool
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.SpeculativeDecodingConfig
import com.google.ai.edge.litertlm.SpeculativeDecodingMode
import com.google.ai.edge.litertlm.tool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Redact
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * The "offline brain": Gemma 4 E2B running on the phone with LiteRT-LM (TODO_NEXT §7, docs/ON_DEVICE_AI.md).
 *
 * - The model (2.6 GB) downloads once into filesDir after the owner agrees: Wi-Fi only, resumable, checked by SHA-256.
 * - GPU by default with a CPU fallback; the GPU's compiled cache lives in noBackupFilesDir/gemma-cache, apart from the
 *   app's cache folder, so clearing caches never costs the 41 s first GPU load again.
 * - Loaded in the background when the talk screen opens, unloaded when it closes or the app goes to the background.
 * - Never held at the same time as the NLLB translator (they don't fit in memory together).
 *
 * All engine calls run on one thread ([engineThread]); LiteRT-LM isn't meant to be used from several at once.
 */
object OfflineBrain {
    private const val TAG = "OfflineBrain"

    const val MODEL_URL = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm"
    const val MODEL_NAME = "gemma-4-E2B-it.litertlm"
    const val MODEL_BYTES = 2_588_147_712L
    private const val MODEL_SHA256 = "181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c"

    /** Context window, as measured in the benchmark. A conversation that grows past [RESET_AT] starts afresh. */
    private const val MAX_TOKENS = 2048
    private const val RESET_AT = 1500
    /** Cap on one spoken reply (about 90 words): the prompt asks for two sentences, this stops rambling. */
    const val MAX_REPLY_TOKENS = 128

    sealed class Pack {
        object Missing : Pack()
        data class Downloading(val done: Long, val total: Long) : Pack()
        /** Stopped part-way (Wi-Fi lost, app closed, cancelled); [done] bytes are kept for resuming. */
        data class Paused(val done: Long, val reason: String) : Pack()
        object Verifying : Pack()
        object Ready : Pack()
        data class Failed(val message: String) : Pack()
    }

    /** What the downloaded model can do, read from the model file itself (LiteRT-LM's ModelInfo). */
    data class Caps(val tools: Boolean, val vision: Boolean, val speculative: Boolean = false)

    sealed class Brain {
        object Unloaded : Brain()
        /** [firstGpu]: the one-time GPU compile (about 40 s on the S21) is running. */
        data class Loading(val firstGpu: Boolean) : Brain()
        data class Loaded(val backend: String) : Brain()
        data class Failed(val message: String) : Brain()
    }

    private lateinit var appContext: Context
    private val prefs by lazy { appContext.getSharedPreferences("offline_brain", Context.MODE_PRIVATE) }

    private val _pack = MutableStateFlow<Pack>(Pack.Missing)
    val pack: StateFlow<Pack> = _pack
    private val _brain = MutableStateFlow<Brain>(Brain.Unloaded)
    val brain: StateFlow<Brain> = _brain
    /** True while the download runs (and the first GPU load straight after it): [ModelDownloadService] stays up. */
    private val _working = MutableStateFlow(false)
    val working: StateFlow<Boolean> = _working

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val engineThread = Executors.newSingleThreadExecutor { r -> Thread(r, "gemma").apply { isDaemon = true } }
        .asCoroutineDispatcher()
    private var downloadJob: Job? = null
    private var loadJob: Job? = null

    // Touched only on engineThread.
    private var engine: Engine? = null
    private var conversation: Conversation? = null
    private var conversationPrompt: String? = null
    /** The engine was loaded with the camera (vision) part: only after the first "what am I looking at". */
    private var engineVision = false
    /** Loading the vision part failed on this phone: the prompt then says it can't see, instead of guessing. */
    private var visionFailed = false
    private var caps: Caps? = null

    /** True while a talk session uses the brain: the app going to the background doesn't unload it then. */
    @Volatile var inUse = false

    fun init(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        _pack.value = when {
            isInstalled() -> Pack.Ready
            partFile().length() > 0 -> Pack.Paused(partFile().length(), "Download paused")
            else -> Pack.Missing
        }
        // The translator frees Gemma before loading NLLB.
        za.openvision.satranslate.Translator.beforeLoad = { unloadNow() }
    }

    private fun dir() = File(appContext.filesDir, "gemma").apply { mkdirs() }
    fun modelFile() = File(dir(), MODEL_NAME)
    private fun partFile() = File(dir(), "$MODEL_NAME.part")
    /** The GPU's compiled program cache (about 1.4 GB). Kept out of cacheDir so "clear cache" doesn't drop it. */
    private fun gpuCacheDir() = File(appContext.noBackupFilesDir, "gemma-cache").apply { mkdirs() }

    fun isInstalled(): Boolean = ::appContext.isInitialized && modelFile().length() == MODEL_BYTES

    /** Tool calling and image input, as the model file reports them; read once, on the engine thread. */
    private fun caps(): Caps = caps ?: runCatching {
        ModelInfo.from(modelFile().path).use { info ->
            val llm = info as? LlmCapability
            Caps(tools = llm?.supportsFunctionCalling() == true, vision = info.inputModalities().vision,
                speculative = llm?.hasSpeculativeDecodingSupport() == true)
        }
    }.getOrElse {
        Log.w(TAG, "Couldn't read what the model supports: ${Redact.clean(it.message)}")
        Caps(tools = false, vision = false)
    }.also { caps = it; Log.i(TAG, "Gemma supports tools=${it.tools} vision=${it.vision} speculative=${it.speculative}") }

    /** Space the model takes now (model + GPU cache + any partial download). */
    fun bytesOnPhone(): Long = if (!::appContext.isInitialized) 0 else
        modelFile().length() + partFile().length() + (gpuCacheDir().listFiles()?.sumOf { it.length() } ?: 0L)

    /** Wi-Fi (or another unmetered network): the only kind the 2.6 GB download uses. */
    fun onWifi(): Boolean {
        val cm = appContext.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    /** Any working internet right now (for the automatic fallback). */
    fun online(): Boolean {
        if (!::appContext.isInitialized) return true
        val cm = appContext.getSystemService(ConnectivityManager::class.java) ?: return true
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    // ---------------- download ----------------

    /**
     * Start or resume the download. Refuses on mobile data. The work runs inside [ModelDownloadService], a foreground
     * service with a progress notification, so it keeps going when the app is closed or Android stops the screen.
     */
    fun download() {
        if (downloadJob?.isActive == true || isInstalled()) return
        if (!canStart()) return
        // Remembered so the service can carry on if Android restarts it; cleared whenever the download ends.
        prefs.edit().putBoolean(WANT_DOWNLOAD, true).apply()
        if (!ModelDownloadService.start(appContext)) runDownload()
    }

    /** True when a download was running and never ended (the process was stopped part-way). */
    internal fun downloadWanted(): Boolean = ::appContext.isInitialized && prefs.getBoolean(WANT_DOWNLOAD, false) && !isInstalled()

    private const val WANT_DOWNLOAD = "wantDownload"

    private fun canStart(): Boolean {
        if (!onWifi()) {
            _pack.value = Pack.Paused(partFile().length(), "Connect to Wi-Fi to download. It never uses mobile data.")
            return false
        }
        val needed = MODEL_BYTES - partFile().length() + 200_000_000L
        if (appContext.filesDir.usableSpace < needed) {
            _pack.value = Pack.Failed("Not enough space: free up ${OfflineText.size(needed)} on the phone first.")
            return false
        }
        return true
    }

    /** The download itself; called by [ModelDownloadService] (or directly if the service couldn't start). */
    internal fun runDownload() {
        if (downloadJob?.isActive == true || isInstalled()) return
        if (!canStart()) { prefs.edit().remove(WANT_DOWNLOAD).apply(); return }
        _working.value = true
        downloadJob = scope.launch {
            val wifiLock = (appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager)
                ?.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "ubuntuvision:gemma")
            val wakeLock = (appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager)
                ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ubuntuvision:gemma-download")
            try {
                wifiLock?.acquire(); wakeLock?.acquire(TimeUnit.HOURS.toMillis(2))
                fetch()
                _pack.value = Pack.Verifying
                if (sha256(partFile()) != MODEL_SHA256) {
                    partFile().delete()
                    _pack.value = Pack.Failed("The download was damaged. Please download it again.")
                    return@launch
                }
                if (!partFile().renameTo(modelFile())) throw IOException("Couldn't save the model")
                _pack.value = Pack.Ready
                // A failed first load is shown by [brain]; the download itself is done either way.
                runCatching { prepareGpu() }
            } catch (e: kotlinx.coroutines.CancellationException) {
                _pack.value = Pack.Paused(partFile().length(), "Download paused")
            } catch (e: WifiLost) {
                _pack.value = Pack.Paused(partFile().length(), "Wi-Fi was lost. It carries on when you tap Resume on Wi-Fi.")
            } catch (e: Exception) {
                Log.e(TAG, "Model download failed: ${Redact.clean(e.message)}")
                _pack.value = if (partFile().length() > 0) Pack.Paused(partFile().length(), "Download stopped. Tap Resume to carry on.")
                    else Pack.Failed("Download failed. Check your Wi-Fi and try again.")
            } finally {
                runCatching { if (wifiLock?.isHeld == true) wifiLock.release() }
                runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
                prefs.edit().remove(WANT_DOWNLOAD).apply()
                _working.value = false
            }
        }
    }

    private class WifiLost : IOException("Wi-Fi lost")

    /** Resumable: asks for the bytes after what's already in the .part file. */
    private suspend fun fetch() = withContext(Dispatchers.IO) {
        val part = partFile()
        val http = com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Http.shared.newBuilder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build()
        var have = part.length()
        if (have >= MODEL_BYTES) return@withContext
        val req = Request.Builder().url(MODEL_URL).apply { if (have > 0) header("Range", "bytes=$have-") }.build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            // The server ignored the range: start again from zero.
            if (have > 0 && resp.code != 206) { part.delete(); have = 0 }
            val body = resp.body ?: throw IOException("Empty download")
            RandomAccessFile(part, "rw").use { out ->
                out.seek(have)
                val buf = ByteArray(1 shl 16)
                val src = body.byteStream()
                var sinceCheck = 0L
                _pack.value = Pack.Downloading(have, MODEL_BYTES)
                var lastShown = have
                while (isActive) {
                    val n = src.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    have += n
                    sinceCheck += n
                    if (have - lastShown > 4_000_000L) { _pack.value = Pack.Downloading(have, MODEL_BYTES); lastShown = have }
                    // Every 16 MB: still on Wi-Fi? Never carry on over mobile data.
                    if (sinceCheck > 16_000_000L) { sinceCheck = 0; if (!onWifi()) throw WifiLost() }
                }
            }
        }
        if (part.length() != MODEL_BYTES) throw IOException("Download incomplete (${part.length()} of $MODEL_BYTES bytes)")
    }

    private fun sha256(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().buffered(1 shl 20).use { input ->
            val buf = ByteArray(1 shl 20)
            while (true) { val n = input.read(buf); if (n < 0) break; md.update(buf, 0, n) }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun pauseDownload() { prefs.edit().remove(WANT_DOWNLOAD).apply(); downloadJob?.cancel() }

    /** Delete the model, the GPU cache and any partial download. */
    fun remove() {
        downloadJob?.cancel()
        scope.launch {
            unloadNow()
            modelFile().delete(); partFile().delete(); gpuCacheDir().deleteRecursively()
            prefs.edit().remove("gpuFailed").remove("gpuReady").remove(SPEC_FAILED).remove(TOOLS_FAILED).remove(WANT_DOWNLOAD).apply()
            withContext(engineThread) { caps = null; visionFailed = false }
            _pack.value = Pack.Missing
        }
    }

    // ---------------- engine ----------------

    /** Right after the download: do the slow first GPU load now ("getting ready"), then let go of the memory. */
    private suspend fun prepareGpu() {
        if (!useGpuNow()) return
        load()
        if (!inUse) unloadNow()
    }

    /** Load in the background (talk screen opened). Safe to call repeatedly. */
    fun preload() {
        if (!isInstalled() || engineLoadedOrLoading()) return
        loadJob = scope.launch { runCatching { load() } }
    }

    private fun engineLoadedOrLoading() = _brain.value is Brain.Loaded || _brain.value is Brain.Loading

    private fun useGpuNow(): Boolean {
        val am = appContext.getSystemService(ActivityManager::class.java)
        val mem = ActivityManager.MemoryInfo().also { am?.getMemoryInfo(it) }
        return OfflineText.useGpu(mem.availMem, prefs.getBoolean("gpuFailed", false), SettingsManager.offlineSaveMemory)
    }

    /**
     * Loads the engine if needed (GPU first, CPU if the GPU fails). Frees the translator first. With [vision] (a
     * camera question) and a model that takes images, the engine is reloaded once with its vision part, which then
     * stays until the brain is unloaded; text-only use never pays for it.
     */
    suspend fun load(vision: Boolean = false) {
        if (!isInstalled()) throw IllegalStateException("The offline brain isn't downloaded yet. Get it in Settings, AI & voice.")
        // Outside the engine thread, so the translator's own beforeLoad (which waits for this thread) can't deadlock.
        za.openvision.satranslate.Translator.unloadAll()
        withContext(engineThread) {
            val wantVision = vision && caps().vision && !visionFailed
            if (engine != null && (!wantVision || engineVision)) return@withContext
            if (engine != null) {
                // Reload with the camera part (about 1 to 4 s on the S21; the GPU cache is kept).
                runCatching { conversation?.close() }; conversation = null; conversationPrompt = null
                runCatching { engine?.close() }; engine = null
            }
            val gpu = useGpuNow()
            _brain.value = Brain.Loading(firstGpu = gpu && !prefs.getBoolean("gpuReady", false))
            val t0 = System.currentTimeMillis()
            var e = if (!wantVision) null
                else (if (gpu) tryEngine(Backend.GPU(), "GPU", vision = true) else null) ?: tryEngine(Backend.CPU(), "CPU", vision = true)
            engineVision = e != null
            if (wantVision && e == null) visionFailed = true
            if (e == null) e = (if (gpu) tryEngine(Backend.GPU(), "GPU") else null) ?: tryEngine(Backend.CPU(), "CPU")
            if (e == null) {
                _brain.value = Brain.Failed("The offline brain couldn't start on this phone.")
                throw IllegalStateException("The offline brain couldn't start on this phone.")
            }
            engine = e.first
            if (e.second == "GPU") prefs.edit().putBoolean("gpuReady", true).apply()
            Log.i(TAG, "Gemma loaded on ${e.second}${if (engineVision) " with vision" else ""} in ${System.currentTimeMillis() - t0} ms")
            _brain.value = Brain.Loaded(e.second)
        }
    }

    /**
     * [vision]: also load the image part, on the CPU (lighter on memory; one 512 px frame per question).
     * Speculative decoding (LiteRT-LM 0.20; up to ~1.7× faster replies on GPU) is asked for on the GPU when the model
     * supports it; if the engine won't start with it, that's remembered and it starts without.
     */
    private fun tryEngine(backend: Backend, name: String, vision: Boolean = false): Pair<Engine, String>? {
        val speculative = OfflineText.useSpeculative(caps().speculative, gpu = name == "GPU", prefs.getBoolean(SPEC_FAILED, false))
        if (speculative) {
            try {
                return Engine(engineConfig(backend, vision, SpeculativeDecodingConfig(SpeculativeDecodingMode.ADAPTIVE)))
                    .also { it.initialize() }
                    .also { Log.i(TAG, "Speculative decoding on") } to name
            } catch (t: Throwable) {
                Log.w(TAG, "Speculative decoding wouldn't start: ${Redact.clean(t.message)}")
                prefs.edit().putBoolean(SPEC_FAILED, true).apply()
            }
        }
        return tryPlainEngine(backend, name, vision)
    }

    private const val SPEC_FAILED = "speculativeFailed"
    /** The phone tools failed with this model once: talk only from then on (cleared when the model is removed). */
    private const val TOOLS_FAILED = "toolsFailed"

    private fun engineConfig(backend: Backend, vision: Boolean, speculative: SpeculativeDecodingConfig? = null) = EngineConfig(
        modelPath = modelFile().path, backend = backend,
        visionBackend = if (vision) Backend.CPU() else null, maxNumImages = if (vision) 1 else null,
        cacheDir = gpuCacheDir().path, maxNumTokens = MAX_TOKENS,
        speculativeDecodingConfig = speculative,
    )

    private fun tryPlainEngine(backend: Backend, name: String, vision: Boolean): Pair<Engine, String>? = try {
        val e = Engine(engineConfig(backend, vision))
        e.initialize()
        e to name
    } catch (t: Throwable) {
        Log.w(TAG, "Gemma on $name${if (vision) " with vision" else ""} failed: ${Redact.clean(t.message)}")
        // A vision failure says nothing about the GPU itself.
        if (name == "GPU" && !vision) prefs.edit().putBoolean("gpuFailed", true).apply()
        null
    }

    /** Unload in the background (talk screen closed). */
    fun unload() { scope.launch { unloadNow() } }

    suspend fun unloadNow() {
        loadJob?.cancel()
        withContext(engineThread) {
            runCatching { conversation?.cancelProcess() }
            runCatching { conversation?.close() }
            conversation = null; conversationPrompt = null
            runCatching { engine?.close() }
            if (engine != null) Log.i(TAG, "Gemma unloaded")
            engine = null; engineVision = false
            if (_brain.value !is Brain.Failed) _brain.value = Brain.Unloaded
        }
    }

    /** App went to the background: give the memory back unless a talk session is still running. */
    fun onAppBackground() { if (!inUse && engine != null) unload() }

    /** Forget the conversation so far (a new talk session). */
    fun resetConversation() {
        scope.launch { withContext(engineThread) { runCatching { conversation?.close() }; conversation = null; conversationPrompt = null } }
    }

    /**
     * One spoken question → the reply, streamed to [onPiece] as it comes. The conversation is kept between turns
     * (earlier turns aren't read again) and started afresh when it nears the context limit or the prompt changes.
     *
     * - [systemPrompt] gets what the model can do, so the prompt only mentions tools and the camera when they work.
     * - [tools]: the phone tools, used only when the model supports tool calling (LiteRT-LM runs them itself).
     * - [image]: one JPEG camera frame (512 px). Asked in a conversation of its own, then dropped, so the picture's
     *   tokens don't fill the small context for the turns after it. Ignored when the model takes no images.
     */
    suspend fun ask(
        question: String,
        systemPrompt: (Caps) -> String,
        image: ByteArray? = null,
        tools: List<OpenApiTool> = emptyList(),
        onPiece: (String) -> Unit,
    ): String {
        load(vision = image != null)
        return withContext(engineThread) {
            val eng = engine ?: throw IllegalStateException("The offline brain isn't loaded.")
            // Gemma 4 E2B does tool calls, but the downloaded file's metadata says it doesn't (offline test, 1 Dec:
            // "tools=false", so timers and notes were off). Try the tools anyway; drop them only if they fail.
            val toolsOn = tools.isNotEmpty() && (caps().tools || !prefs.getBoolean(TOOLS_FAILED, false))
            val c = caps().copy(tools = toolsOn)
            val picture = image?.takeIf { engineVision }
            var prompt = systemPrompt(c.copy(vision = c.vision && !visionFailed))
            val useTools = toolsOn
            val old = conversation
            if (old != null && (picture != null || conversationPrompt != prompt || !old.isAlive ||
                    runCatching { old.getTokenCount() }.getOrDefault(0) > RESET_AT)) {
                runCatching { old.close() }
                conversation = null
            }
            fun open(withTools: Boolean, p: String) = eng.createConversation(
                ConversationConfig(
                    systemInstruction = Contents.of(p),
                    tools = if (withTools) tools.map { tool(it) } else emptyList(),
                    samplerConfig = SamplerConfig(topK = 40, topP = 0.95, temperature = 0.7, seed = 0),
                    automaticToolCalling = true,
                    maxOutputToken = MAX_REPLY_TOKENS,
                )
            )
            val active = conversation ?: (if (useTools) runCatching { open(true, prompt) }.onFailure {
                    Log.w(TAG, "Tools didn't start with this model, talking only: ${Redact.clean(it.message)}")
                    prefs.edit().putBoolean(TOOLS_FAILED, true).apply()
                }.getOrNull() else null)
                ?: open(false, systemPrompt(c.copy(tools = false, vision = c.vision && !visionFailed)).also { prompt = it })
            if (conversation == null) { conversation = active; conversationPrompt = prompt; Log.d(TAG, "Conversation with tools=${useTools && !prefs.getBoolean(TOOLS_FAILED, false)}") }
            val input = if (picture != null) Contents.of(Content.ImageBytes(picture), Content.Text(question)) else Contents.of(question)
            val text = StringBuilder()
            try {
                // Callback API: the Flow variant needs a newer kotlinx-coroutines than the app ships.
                suspendCancellableCoroutine<String> { cont ->
                    cont.invokeOnCancellation { runCatching { active.cancelProcess() } }
                    active.sendMessageAsync(input, object : MessageCallback {
                        override fun onMessage(message: Message) {
                            // Only the words to speak: a tool call's own message has no text parts.
                            val piece = message.contents.contents.filterIsInstance<Content.Text>().joinToString("") { it.text }
                            if (piece.isNotEmpty()) { text.append(piece); onPiece(piece) }
                        }
                        override fun onDone() { if (cont.isActive) cont.resume(text.toString()) }
                        override fun onError(throwable: Throwable) {
                            if (!cont.isActive) return
                            // A cancelled reply still has the words so far.
                            if (text.isNotEmpty()) cont.resume(text.toString()) else cont.resumeWithException(throwable)
                        }
                    })
                }
            } finally {
                if (picture != null) { runCatching { active.close() }; conversation = null; conversationPrompt = null }
            }
        }
    }
}
