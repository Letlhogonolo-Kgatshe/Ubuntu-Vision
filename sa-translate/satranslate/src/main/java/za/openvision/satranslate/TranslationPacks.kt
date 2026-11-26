package za.openvision.satranslate

import android.content.Context
import android.util.Log
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Downloadable offline translation models. Files come from Hugging Face (ONNX exports by
 * Xenova of Meta's NLLB-200 and Helsinki-NLP's OPUS-MT) and are stored in the app's files dir.
 */
data class TranslationPack(
    val id: String,
    val title: String,
    val description: String,
    val repo: String,
    val files: List<String>,
    val approxMb: Int,
    val license: String,
    /** Directions this pack translates, as "from>to" app codes; "*" = any pair among [nllbCodes]. */
    val directions: List<String>,
    /** Where each file downloads from; defaults to the Hugging Face [repo]. */
    val urlFor: (path: String) -> String = { path -> "https://huggingface.co/$repo/resolve/main/$path" },
    /** False while the files aren't hosted anywhere public yet (sideload only). */
    val downloadable: Boolean = true,
)

object TranslationPacks {
    private const val TAG = "TranslationPacks"

    /** GitHub release of the sa-translate repo that holds models converted here (needs the repo to be public). */
    const val MODELS_RELEASE = "https://github.com/Letlhogonolo-Kgatshe/sa-translate/releases/download/models-v1"

    private val opusFiles = listOf("onnx/encoder_model_quantized.onnx", "onnx/decoder_model_quantized.onnx", "tokenizer.json")

    val all: List<TranslationPack> = listOf(
        // NLLB-200 trimmed to the word pieces the nine SA languages use (tools/nllb_prune.py): 525 MB instead
        // of 907 MB. On FLORES-200 (72 directions) 95.1% of translations are identical to the full model and
        // the rest score 98.96 chrF. First in the list, so it's used when both NLLB packs are installed.
        TranslationPack(
            id = "nllb-sa",
            title = "NLLB-200, SA edition (9 languages, any direction)",
            description = "The same nine languages as NLLB-200 in 42% less space, trimmed to the word pieces South African languages use. Translations match the full model 95% of the time and are otherwise close rewordings.",
            repo = "facebook/nllb-200-distilled-600M",
            files = listOf("onnx/encoder_model_quantized.onnx", "onnx/decoder_model_quantized.onnx", "tokenizer.json"),
            approxMb = 525,
            license = "CC-BY-NC 4.0 (personal / non-commercial use)",
            directions = listOf("*"),
            urlFor = { path -> "$MODELS_RELEASE/nllb-sa_${path.substringAfterLast('/')}" },
            downloadable = false,
        ),
        TranslationPack(
            id = "nllb",
            title = "NLLB-200 (9 languages, any direction)",
            description = "English, Afrikaans, isiZulu, isiXhosa, Sepedi, Sesotho, Setswana, siSwati and Xitsonga, translating directly between any two. Meta's No Language Left Behind, distilled 600M, 8-bit.",
            repo = "Xenova/nllb-200-distilled-600M",
            files = listOf("onnx/encoder_model_quantized.onnx", "onnx/decoder_model_quantized.onnx", "tokenizer.json"),
            approxMb = 870,
            license = "CC-BY-NC 4.0 (personal / non-commercial use)",
            directions = listOf("*"),
        ),
        opus("en", "af", "English → Afrikaans"),
        opus("af", "en", "Afrikaans → English"),
        opus("en", "xh", "English → isiXhosa"),
        opus("xh", "en", "isiXhosa → English"),
        // Converted in this repo (tools/convert_opus.py) from Helsinki-NLP/opus-mt-ve-en. Tshivenda isn't in NLLB,
        // so this is the only offline Tshivenda model; with NLLB installed it reaches the other languages via English.
        TranslationPack(
            id = "opus-ve-en",
            title = "OPUS-MT Tshivenda → English",
            description = "The only offline Tshivenda model (converted from Helsinki-NLP). With NLLB installed, Tshivenda also reaches the other languages via English.",
            repo = "Helsinki-NLP/opus-mt-ve-en",
            files = opusFiles,
            approxMb = 125,
            license = "CC-BY 4.0",
            directions = listOf("ve>en"),
            urlFor = { path -> "$MODELS_RELEASE/opus-ve-en_${path.substringAfterLast('/')}" },
            downloadable = false,
        ),
    )

    private fun opus(from: String, to: String, title: String) = TranslationPack(
        id = "opus-$from-$to",
        title = "OPUS-MT $title",
        description = "Small, fast single-direction model (Helsinki-NLP). Use it instead of the big NLLB download, or chain it through English.",
        repo = "Xenova/opus-mt-$from-$to",
        files = opusFiles,
        approxMb = 105,
        license = "CC-BY 4.0",
        directions = listOf("$from>$to"),
    )

    data class Status(val installed: Boolean, val downloading: Boolean = false, val progress: Float = 0f, val error: String? = null)

    private lateinit var root: File
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = HashMap<String, Job>()
    private val http = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build()

    private val _status = MutableStateFlow<Map<String, Status>>(emptyMap())
    val status: StateFlow<Map<String, Status>> = _status.asStateFlow()

    fun init(context: Context) {
        root = File(context.filesDir, "translate").apply { mkdirs() }
        importSideloaded(context)
        _status.value = all.associate { it.id to Status(installed = isInstalled(it)) }
    }

    /**
     * Packs copied to the phone by hand (tools/sideload.ps1) are moved into private storage on start.
     * Files go flat into the app's own `translate-import` folder as `<pack id>__<file name>`: a sub-folder
     * created by adb belongs to the shell user and the app can't list it.
     */
    fun importSideloaded(context: Context) {
        val inbox = context.getExternalFilesDir("translate-import") ?: return
        val files = inbox.listFiles()?.filter { it.isFile && it.name.contains("__") } ?: return
        files.groupBy { it.name.substringBefore("__") }.forEach { (packId, group) ->
            val pack = byId(packId) ?: return@forEach
            dir(pack).mkdirs()
            group.forEach { f ->
                val target = File(dir(pack), f.name.substringAfter("__"))
                runCatching { if (!f.renameTo(target)) { f.copyTo(target, overwrite = true); f.delete() } }
                    .onFailure { Log.w(TAG, "Couldn't import ${f.name}", it) }
            }
            Log.d(TAG, "Imported sideloaded $packId: installed=${isInstalled(pack)}")
        }
    }

    fun dir(pack: TranslationPack) = File(root, pack.id)
    fun file(pack: TranslationPack, path: String) = File(dir(pack), path.substringAfterLast('/'))
    fun isInstalled(pack: TranslationPack) = pack.files.all { file(pack, it).let { f -> f.exists() && f.length() > 0 } }
    fun installed(id: String) = _status.value[id]?.installed == true
    fun byId(id: String) = all.firstOrNull { it.id == id }

    /** The installed any-direction (NLLB) pack to use; earlier in [all] wins (the smaller SA edition first). */
    fun nllbPack(): TranslationPack? = all.firstOrNull { "*" in it.directions && installed(it.id) }

    /** Bytes the pack's files take on the phone (0 if not installed). */
    fun diskBytes(pack: TranslationPack): Long = dir(pack).listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

    private fun update(id: String, s: Status) { _status.value = _status.value + (id to s) }

    fun download(pack: TranslationPack) {
        if (jobs[pack.id]?.isActive == true) return
        jobs[pack.id] = scope.launch {
            update(pack.id, Status(installed = false, downloading = true))
            try {
                dir(pack).mkdirs()
                // Total size first, for one progress bar across all files.
                val sizes = pack.files.map { path -> head(pack.urlFor(path)) }
                val total = sizes.sum().coerceAtLeast(1L)
                var done = 0L
                pack.files.forEachIndexed { i, path ->
                    val target = file(pack, path)
                    if (target.exists() && target.length() == sizes[i]) { done += sizes[i]; return@forEachIndexed }
                    val part = File(target.path + ".part")
                    http.newCall(Request.Builder().url(pack.urlFor(path)).build()).execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code} for $path")
                        val body = resp.body ?: throw IllegalStateException("Empty download")
                        part.outputStream().use { out ->
                            val buf = ByteArray(1 shl 16)
                            body.byteStream().use { input ->
                                while (isActive) {
                                    val n = input.read(buf)
                                    if (n < 0) break
                                    out.write(buf, 0, n)
                                    done += n
                                    update(pack.id, Status(installed = false, downloading = true, progress = done.toFloat() / total))
                                }
                            }
                        }
                    }
                    if (!isActive) return@launch
                    if (!part.renameTo(target)) throw IllegalStateException("Couldn't save $path")
                }
                update(pack.id, Status(installed = isInstalled(pack)))
                Log.d(TAG, "${pack.id} installed")
            } catch (e: Exception) {
                Log.e(TAG, "${pack.id} download failed", e)
                update(pack.id, Status(installed = false, error = e.message ?: "Download failed"))
            }
        }
    }

    fun cancel(pack: TranslationPack) {
        jobs[pack.id]?.cancel()
        dir(pack).listFiles()?.filter { it.name.endsWith(".part") }?.forEach { it.delete() }
        update(pack.id, Status(installed = isInstalled(pack)))
    }

    fun delete(pack: TranslationPack) {
        Translator.unload(pack.id)
        dir(pack).deleteRecursively()
        update(pack.id, Status(installed = false))
    }

    private fun head(url: String): Long =
        http.newCall(Request.Builder().url(url).head().build()).execute().use { r ->
            r.header("x-linked-size")?.toLongOrNull() ?: r.header("Content-Length")?.toLongOrNull() ?: 0L
        }
}
