package com.meta.wearable.dat.externalsampleapps.cameraaccess.interpreter

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import za.openvision.satranslate.SaLanguage
import za.openvision.satranslate.SaLanguages
import za.openvision.satranslate.Translator
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Live interpreter between two of South Africa's official languages (ideas from CJ / Avenkin).
 *
 * Turn by turn: listen to one side in its language → translate (offline NLLB / OPUS-MT, or online)
 * → speak the translation to the other side → listen to the other side. "You" hear translations
 * in your ear (glasses / headset); "them" hear them from the phone's loudspeaker and can read them
 * in big text. The side buttons switch who is speaking at any time.
 */
object Interpreter {
    private const val TAG = "Interpreter"

    enum class Side { YOU, THEM }
    enum class Phase { IDLE, LISTENING, TRANSLATING, SPEAKING }
    /** CONVERSATION: two-way, turn by turn. LISTEN: one-way live translation of what they say (lectures, radio, a talk). */
    enum class Mode { CONVERSATION, LISTEN }

    data class Entry(
        val id: String = UUID.randomUUID().toString(),
        val speaker: Side,
        val original: String,
        val translation: String?,
        val engine: String? = null,
        val error: String? = null,
    )

    data class State(
        val open: Boolean = false,
        val running: Boolean = false,
        val you: SaLanguage = SaLanguages.byCode("en"),
        val them: SaLanguage = SaLanguages.byCode("zu"),
        val turn: Side = Side.YOU,
        val phase: Phase = Phase.IDLE,
        val partial: String = "",
        val entries: List<Entry> = emptyList(),
        val notice: String? = null,
        val mode: Mode = Mode.CONVERSATION,
        /** LISTEN mode: speak translations into your ear (true) or captions only (false, no gaps in listening). */
        val speakInListen: Boolean = true,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    /** Set by the session view model so the assistant releases the mic first. */
    @Volatile var releaseMic: (() -> Unit)? = null

    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var ctx: Context? = null
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var job: Job? = null
    /** Recognizer errors in a row (reset once it's listening again); stops the retry loop after [MAX_FAILURES]. */
    private var failures = 0
    private const val MAX_FAILURES = 4
    /** Languages already warned about having no voice, so the warning shows once instead of after every sentence. */
    private val warnedNoVoice = mutableSetOf<String>()

    // ---------------- public controls ----------------

    fun open(context: Context, them: SaLanguage? = null, you: SaLanguage? = null, mode: Mode? = null) = main.post {
        val c = context.applicationContext
        ctx = c
        ensureTts(c) // typed translations are spoken too, even before Start
        _state.update { s ->
            val m = mode ?: s.mode
            s.copy(open = true, them = them ?: s.them, you = you ?: s.you, notice = null, mode = m,
                turn = if (m == Mode.LISTEN) Side.THEM else s.turn)
        }
    }

    fun setMode(mode: Mode) = main.post {
        engines.forEach { it.stop() }
        _state.update { it.copy(mode = mode, turn = if (mode == Mode.LISTEN) Side.THEM else Side.YOU) }
        if (_state.value.running) listen(_state.value.turn)
    }

    fun setSpeakInListen(on: Boolean) = main.post { _state.update { it.copy(speakInListen = on) } }

    /**
     * Prefer Google's speech engine: Samsung's default engine has no South African languages,
     * while Google's offers more (and can download voices in Android Settings > Text-to-speech).
     */
    private fun ensureTts(c: Context) {
        if (engines.isNotEmpty()) return
        // Every installed speech engine, best first: Qfrency (all 11 official languages, paid), Google,
        // then free ones the user may add (sherpa-onnx voices for Afrikaans/Setswana, eSpeak NG...),
        // then the phone's default. Each language uses the first engine that has a voice for it.
        val installed = runCatching {
            c.packageManager.queryIntentServices(android.content.Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE), 0)
                .map { it.serviceInfo.packageName }
        }.getOrDefault(emptyList())
        val preferred = listOf(QFRENCY, "com.google.android.tts")
        val wanted = (preferred.filter { pkg -> runCatching { c.packageManager.getPackageInfo(pkg, 0) }.isSuccess } +
            installed.filterNot { it in preferred }).distinct()
        val names = if (wanted.isEmpty()) listOf<String?>(null) else wanted + listOf<String?>(null)
        names.forEach { pkg ->
            lateinit var engine: TextToSpeech
            val listener = TextToSpeech.OnInitListener { status ->
                main.post {
                    if (status == TextToSpeech.SUCCESS) {
                        readyEngines += engine
                        ttsReady = true
                        val voices = SaLanguages.all.filterNot { it.isSignLanguage }.map { l ->
                            "${l.code}=${if (voiceFor(engine, l) != null) "yes" else "no"}"
                        }
                        Log.d(TAG, "TTS engine ${pkg ?: "default"}: ${voices.joinToString(" ")}")
                    }
                }
            }
            engine = if (pkg != null) TextToSpeech(c, listener, pkg) else TextToSpeech(c, listener)
            engines += engine
        }
        tts = engines.first()
    }

    const val QFRENCY = "com.qfrency.speech.tts"
    private val engines = mutableListOf<TextToSpeech>()
    private val readyEngines = mutableListOf<TextToSpeech>()

    /** True if Qfrency (SA voices) is installed. */
    fun hasQfrency(c: Context) = runCatching { c.packageManager.getPackageInfo(QFRENCY, 0) }.isSuccess

    fun close() = main.post { stop(); _state.update { it.copy(open = false) } }

    fun setLanguages(you: SaLanguage, them: SaLanguage) = main.post {
        _state.update { it.copy(you = you, them = them) }
        if (_state.value.running) listen(_state.value.turn)
    }

    fun start(context: Context) = main.post {
        val c = context.applicationContext
        ctx = c
        if (_state.value.running) return@post
        releaseMic?.invoke()
        if (!SpeechRecognizer.isRecognitionAvailable(c)) {
            _state.update { it.copy(notice = "Speech recognition isn't available on this phone. Use the text box instead.") }
            return@post
        }
        _state.update { it.copy(running = true, notice = null) }
        failures = 0
        ensureTts(c)
        recognizer = newRecognizer(c)
        // Let the assistant finish releasing the mic before we start.
        main.postDelayed({ listen(_state.value.turn) }, 600)
    }

    fun stop() = main.post {
        job?.cancel()
        recognizer?.cancel(); recognizer?.destroy(); recognizer = null
        engines.forEach { it.stop() }
        clearSpeakerRoute()
        _state.update { it.copy(running = false, phase = Phase.IDLE, partial = "") }
    }

    /** Switch who is speaking now. */
    fun speakerIs(side: Side) = main.post {
        engines.forEach { it.stop() }
        _state.update { it.copy(turn = side) }
        failures = 0
        if (_state.value.running) listen(side)
    }

    private fun newRecognizer(c: Context) = com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.OfflineSpeech.create(c).apply { setRecognitionListener(listener) }

    /** Typed input (when a language has no speech recognition on this phone). */
    fun submitTyped(side: Side, text: String) = main.post {
        if (text.isBlank()) return@post
        recognizer?.cancel()
        handle(side, text.trim())
    }

    fun clear() = main.post { _state.update { it.copy(entries = emptyList()) } }

    // ---------------- listening ----------------

    private fun langOf(side: Side) = if (side == Side.YOU) _state.value.you else _state.value.them

    private fun localeTag(l: SaLanguage) = when (l.code) {
        "en" -> "en-ZA"
        else -> "${l.code}-ZA"
    }

    private fun listen(side: Side) {
        if (!_state.value.running) {
            // Not started (typed use): just make it the other side's turn and go idle.
            _state.update { it.copy(turn = side, phase = Phase.IDLE) }
            return
        }
        val lang = langOf(side)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, ctx?.let { com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.OfflineSpeech.tagFor(it, localeTag(lang)) } ?: localeTag(lang))
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
        }
        _state.update { it.copy(turn = side, phase = Phase.LISTENING, partial = "") }
        try {
            recognizer?.cancel()
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            retryAfterError(side, -1)
        }
    }

    /**
     * The recognizer failed with something other than "heard nothing". Each restart plays the phone's listening
     * sound, so retry with growing gaps (0.7, 1.4, 2.8 s) on a fresh recognizer (error 5 "client" and 8 "busy" leave
     * the old one stuck), and stop after [MAX_FAILURES] in a row instead of beeping forever.
     */
    private fun retryAfterError(side: Side, error: Int) {
        failures++
        Log.w(TAG, "Recognizer error $error ($failures in a row)")
        if (failures >= MAX_FAILURES) {
            recognizer?.cancel()
            _state.update {
                it.copy(phase = Phase.IDLE, partial = "",
                    notice = "Listening stopped: the phone's speech recognition keeps failing. Tap who's speaking to try again.")
            }
            return
        }
        ctx?.let { c -> runCatching { recognizer?.destroy() }; recognizer = newRecognizer(c) }
        main.postDelayed({
            if (_state.value.running && _state.value.phase == Phase.LISTENING && _state.value.turn == side) listen(side)
        }, 700L shl (failures - 1))
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) { failures = 0 }
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onPartialResults(partialResults: Bundle?) {
            partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                ?.let { p -> _state.update { it.copy(partial = p) } }
        }

        override fun onResults(results: Bundle?) {
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
            _state.update { it.copy(partial = "") }
            if (text.isEmpty()) listen(_state.value.turn) else handle(_state.value.turn, text)
        }

        override fun onError(error: Int) {
            if (!_state.value.running) return
            val side = _state.value.turn
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> listen(side)
                SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> {
                    _state.update {
                        it.copy(
                            phase = Phase.IDLE,
                            notice = "This phone can't recognise spoken ${langOf(side).name}. Type it in the box below, or check Google's speech languages in Android settings.",
                        )
                    }
                }
                else -> retryAfterError(side, error)
            }
        }
    }

    // ---------------- translating + speaking ----------------

    private fun handle(side: Side, text: String) {
        val from = langOf(side)
        val to = langOf(if (side == Side.YOU) Side.THEM else Side.YOU)
        val entry = Entry(speaker = side, original = text, translation = null)
        val listenMode = _state.value.mode == Mode.LISTEN
        val captionsOnly = listenMode && !_state.value.speakInListen
        // Keep a "no voice" warning: it stays true for the whole conversation (clearing it made it flash).
        _state.update { it.copy(phase = Phase.TRANSLATING, entries = it.entries + entry,
            notice = it.notice?.takeIf { n -> n.startsWith("No ") && n.contains(" voice on this phone") }) }
        // Captions only: keep listening while this sentence translates, so nothing they say is missed.
        if (captionsOnly) listen(Side.THEM)
        job = scope.launch {
            val updated = try {
                val r = Translator.translate(text, from, to)
                entry.copy(translation = r.text, engine = r.engine)
            } catch (e: Exception) {
                entry.copy(error = e.message ?: "Translation failed")
            }
            _state.update { s -> s.copy(entries = s.entries.map { if (it.id == entry.id) updated else it }) }
            val translation = updated.translation
            if (listenMode) {
                when {
                    captionsOnly -> {}
                    translation == null -> listen(Side.THEM)
                    // Into your ear (glasses / earpiece), then straight back to listening to them.
                    else -> speak(translation, to, toSide = Side.YOU) { listen(Side.THEM) }
                }
                return@launch
            }
            val next = if (side == Side.YOU) Side.THEM else Side.YOU
            if (translation == null) { listen(side); return@launch }
            // The other side hears it; then it's their turn to answer.
            speak(translation, to, toSide = next) { listen(next) }
        }
    }

    private fun speak(text: String, lang: SaLanguage, toSide: Side, then: () -> Unit) {
        val c = ctx
        if (!ttsReady || c == null) { then(); return }
        // First ready engine that has a voice for this language (Qfrency before Google before default).
        val pick = engines.filter { it in readyEngines }.firstNotNullOfOrNull { e -> voiceFor(e, lang)?.let { e to it } }
        if (pick == null) {
            // No voice for this language on the phone: the big text on screen is the output.
            if (warnedNoVoice.add(lang.code)) {
                val hint = if (hasQfrency(c)) "You can get the ${lang.name} voice in the Qfrency TTS app."
                    else "A ${lang.name} voice can be added in Android Settings, Text-to-speech."
                _state.update { it.copy(notice = "No ${lang.name} voice on this phone, so show them the screen. $hint") }
            }
            then(); return
        }
        val (engine, locale) = pick
        recognizer?.cancel() // don't transcribe our own voice
        engine.language = locale
        if (toSide == Side.THEM) routeToLoudspeaker(c) else clearSpeakerRoute()
        engine.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(if (toSide == Side.THEM) AudioAttributes.USAGE_VOICE_COMMUNICATION else AudioAttributes.USAGE_ASSISTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        val id = "interp-${System.nanoTime()}"
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) { if (utteranceId == id) main.post { clearSpeakerRoute(); then() } }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { if (utteranceId == id) main.post { clearSpeakerRoute(); then() } }
        })
        _state.update { it.copy(phase = Phase.SPEAKING) }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    /** A voice locale for [lang] in [engine]: "zu-ZA", then "zu", then the ISO-639-2 code ("zul"); null if none. */
    private fun voiceFor(engine: TextToSpeech, lang: SaLanguage): Locale? {
        val iso3 = mapOf("af" to "afr", "zu" to "zul", "xh" to "xho", "nso" to "nso", "st" to "sot", "tn" to "tsn",
            "ss" to "ssw", "ts" to "tso", "ve" to "ven", "nr" to "nbl", "en" to "eng")[lang.code]
        return listOfNotNull(Locale.forLanguageTag(localeTag(lang)), Locale(lang.code), iso3?.let { Locale(it, "ZA") }, iso3?.let { Locale(it) })
            .firstOrNull { runCatching { engine.isLanguageAvailable(it) >= TextToSpeech.LANG_AVAILABLE }.getOrDefault(false) }
    }

    // "Them" hear the phone's loudspeaker even while glasses/headphones are connected.
    private fun routeToLoudspeaker(c: Context) {
        val am = c.getSystemService(AudioManager::class.java)
        if (Build.VERSION.SDK_INT >= 31) {
            am.availableCommunicationDevices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                ?.let { am.setCommunicationDevice(it) }
        } else {
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = true
        }
    }

    private fun clearSpeakerRoute() {
        val am = ctx?.getSystemService(AudioManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 31) am.clearCommunicationDevice()
        else {
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = false
        }
    }
}
