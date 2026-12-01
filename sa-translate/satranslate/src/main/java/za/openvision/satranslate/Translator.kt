package za.openvision.satranslate

import android.util.Log

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Translation between South Africa's official languages.
 *
 * Order of preference:
 *  1. NLLB-200 offline, directly between any two of its 9 languages
 *  2. OPUS-MT offline, a direct pack for this direction
 *  3. Offline through English, mixing engines per leg (e.g. OPUS-MT xh→en, then NLLB en→zu)
 *  4. Online, through the host app's [OnlineTranslator] (e.g. Gemini / OpenAI / Claude)
 */
/** Online translation supplied by the host app (any LLM). */
interface OnlineTranslator {
    val isAvailable: Boolean
    /** Returns (reply, engine name). */
    suspend fun complete(system: String, text: String): Pair<String, String>
}

object Translator {
    private const val TAG = "Translator"

    /** Set by the host app; null = offline only. */
    @Volatile var online: OnlineTranslator? = null

    data class Result(val text: String, val engine: String, val offline: Boolean)

    class TranslateException(message: String) : Exception(message)

    private val lock = Mutex()
    private val loaded = HashMap<String, Seq2SeqModel>()

    /**
     * Called before a translation model is loaded, so the host app can free other big models first
     * (OpenVision unloads its on-phone Gemma model: the two don't fit in memory together).
     */
    @Volatile var beforeLoad: (suspend () -> Unit)? = null

    /** Releases a pack's model (before deleting it, or to free memory). */
    fun unload(packId: String) {
        loaded.remove(packId)?.close()
    }

    /** Releases every loaded model once any running translation has finished (to free memory for another model). */
    suspend fun unloadAll() = lock.withLock { loaded.keys.toList().forEach { unload(it) } }

    /** True while a translation model is held in memory. */
    val hasLoadedModel: Boolean get() = loaded.isNotEmpty()

    suspend fun translate(text: String, from: SaLanguage, to: SaLanguage): Result = withContext(Dispatchers.Default) {
        if (from.isSignLanguage || to.isSignLanguage) {
            throw TranslateException("South African Sign Language is signed, not written, so it can't be translated as text yet.")
        }
        val clean = text.trim()
        if (clean.isEmpty() || from.code == to.code) return@withContext Result(clean, "none", true)

        offlineDirect(clean, from, to)?.let { return@withContext it }

        // Through English, each leg with whatever offline engine covers it.
        if (from.code != "en" && to.code != "en") {
            val en = SaLanguages.byCode("en")
            val leg1 = offlineDirect(clean, from, en)
            if (leg1 != null) {
                val leg2 = offlineDirect(leg1.text, en, to)
                if (leg2 != null) return@withContext Result(leg2.text, "${leg1.engine} + ${leg2.engine} (via English)", true)
            }
        }

        if (online?.isAvailable != true) {
            throw TranslateException(
                "No offline model covers ${from.name} → ${to.name}, and no online AI key is set. " +
                    "Download the NLLB pack in Settings > Languages, or add a Gemini, OpenAI or Claude key."
            )
        }
        try {
            onlineTranslate(clean, from, to)
        } catch (e: java.io.IOException) {
            // Offline with no pack for this direction (offline test, 30 Nov: it showed "Unable to resolve host …").
            throw TranslateException(
                "No internet, and no offline pack for ${from.name} → ${to.name}. Connect, or download a language pack in Offline & data."
            )
        }
    }

    /** What would be used for this direction right now, for the UI. */
    fun routeLabel(from: SaLanguage, to: SaLanguage): String = when {
        from.isSignLanguage || to.isSignLanguage -> "Not supported (sign language)"
        from.code == to.code -> "—"
        nllbCovers(from, to) && TranslationPacks.nllbPack() != null -> "Offline · NLLB"
        TranslationPacks.installed("opus-${from.code}-${to.code}") -> "Offline · OPUS-MT"
        from.code != "en" && to.code != "en" && offlineAvailable(from, SaLanguages.byCode("en")) &&
            offlineAvailable(SaLanguages.byCode("en"), to) -> "Offline · via English"
        online?.isAvailable == true -> "Online"
        else -> "Unavailable: download a pack or add an AI key"
    }

    private fun nllbCovers(from: SaLanguage, to: SaLanguage) = from.nllb != null && to.nllb != null

    private fun offlineAvailable(from: SaLanguage, to: SaLanguage) =
        (nllbCovers(from, to) && TranslationPacks.nllbPack() != null) || TranslationPacks.installed("opus-${from.code}-${to.code}")

    private suspend fun offlineDirect(text: String, from: SaLanguage, to: SaLanguage): Result? {
        if (nllbCovers(from, to) && TranslationPacks.nllbPack() != null) {
            return Result(runNllb(text, from.nllb!!, to.nllb!!), "NLLB", true)
        }
        val opusId = "opus-${from.code}-${to.code}"
        if (TranslationPacks.installed(opusId)) return Result(runOpus(opusId, text), "OPUS-MT", true)
        return null
    }

    private suspend fun model(packId: String, create: () -> Seq2SeqModel): Seq2SeqModel = lock.withLock {
        loaded[packId] ?: run {
            // NLLB is large: keep only one model in memory at a time.
            loaded.keys.toList().forEach { unload(it) }
            beforeLoad?.invoke()
            val t0 = System.currentTimeMillis()
            create().also {
                loaded[packId] = it
                Log.d(TAG, "Loaded $packId in ${System.currentTimeMillis() - t0} ms")
            }
        }
    }

    private suspend fun runNllb(text: String, src: String, tgt: String): String {
        val pack = TranslationPacks.nllbPack() ?: throw TranslateException("No NLLB pack installed")
        val m = model(pack.id) {
            val tok = loadTokenizer(TranslationPacks.file(pack, "tokenizer.json"))
            Seq2SeqModel(
                TranslationPacks.file(pack, "encoder_model_quantized.onnx"),
                TranslationPacks.file(pack, "decoder_model_quantized.onnx"),
                tok, eosId = 2,
                bannedIds = setOf(0, 1, 3), // <s>, <pad>, <unk>
            )
        }
        val srcId = m.tokenizer.tokenId(src) ?: throw TranslateException("NLLB doesn't know $src")
        val tgtId = m.tokenizer.tokenId(tgt) ?: throw TranslateException("NLLB doesn't know $tgt")
        return Seq2SeqModel.sentences(text).joinToString(" ") { sentence ->
            val ids = m.tokenizer.encode(sentence)
            val out = m.generate(intArrayOf(srcId) + ids + intArrayOf(2), intArrayOf(2, tgtId), maxNewTokens = (ids.size * 2 + 16).coerceAtMost(200))
            m.tokenizer.decode(out)
        }
    }

    private suspend fun runOpus(packId: String, text: String): String {
        val pack = TranslationPacks.byId(packId)!!
        val m = model(packId) {
            val tok = loadTokenizer(TranslationPacks.file(pack, "tokenizer.json"))
            val pad = tok.tokenId("<pad>") ?: throw TranslateException("OPUS-MT tokenizer has no <pad>")
            Seq2SeqModel(
                TranslationPacks.file(pack, "encoder_model_quantized.onnx"),
                TranslationPacks.file(pack, "decoder_model_quantized.onnx"),
                tok, eosId = 0,
                bannedIds = setOf(pad),
            ).also { padIds[packId] = pad }
        }
        val pad = padIds[packId]!!
        return Seq2SeqModel.sentences(text).joinToString(" ") { sentence ->
            val ids = m.tokenizer.encode(sentence)
            val out = m.generate(ids + intArrayOf(0), intArrayOf(pad), maxNewTokens = (ids.size * 2 + 16).coerceAtMost(256))
            m.tokenizer.decode(out)
        }
    }

    private val padIds = HashMap<String, Int>()

    private suspend fun onlineTranslate(text: String, from: SaLanguage, to: SaLanguage): Result {
        val system = "You are a careful translator for South Africa's official languages. Translate the user's text from ${from.name} to ${to.name} (${to.nativeName}). Keep the meaning, tone, names and numbers. Use natural, everyday ${to.name} as spoken in South Africa. Reply with ONLY the translation, no notes or quotes."
        val (reply, by) = online!!.complete(system, text)
        return Result(reply.trim().trim('"'), "$by (online)", false)
    }
}
