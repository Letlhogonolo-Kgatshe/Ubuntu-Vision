package com.meta.wearable.dat.externalsampleapps.cameraaccess.assist

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Where the assistant's voice goes. Phone mode: the loudspeaker (not the earpiece) unless headphones are in.
 * Glasses mode: the glasses' Bluetooth headset profile (their mic and speakers), when connected.
 */
object AudioRouting {
    fun forSession(context: Context, glasses: Boolean) {
        if (Build.VERSION.SDK_INT < 31) return
        val am = context.getSystemService(AudioManager::class.java)
        val devices = am.availableCommunicationDevices
        val headset = devices.firstOrNull {
            it.type in setOf(AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_HEADSET)
        }
        val target = when {
            glasses -> devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || it.type == AudioDeviceInfo.TYPE_BLE_HEADSET } ?: headset
            headset != null -> headset
            else -> devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
        }
        target?.let { runCatching { am.setCommunicationDevice(it) } }
    }

    fun reset(context: Context) {
        if (Build.VERSION.SDK_INT >= 31) runCatching { context.getSystemService(AudioManager::class.java).clearCommunicationDevice() }
    }
}

/** A tool's result shown as a card on the camera screen while the assistant talks about it. */
object ToolCards {
    enum class Tone { NEUTRAL, GOOD, BAD }

    /**
     * One line of figures on a card ("Your day", owner's approved mockup 28 Nov): an [icon] key ("weather", "food",
     * "time" or "" for none), a label, the figure, and an optional [change] coloured by [tone]. A row with a [section]
     * starts a small heading above it ("Markets · since last close").
     */
    data class Row(
        val icon: String, val label: String, val value: String,
        val change: String = "", val tone: Tone = Tone.NEUTRAL, val section: String? = null,
    )

    data class Card(val title: String, val body: String, val at: Long = System.currentTimeMillis(), val rows: List<Row> = emptyList())

    /** Rows a tool prepared for the card of its next result (read once by [post]). */
    private val pendingRows = java.util.concurrent.ConcurrentHashMap<String, List<Row>>()

    /** Called by a tool while it runs; the card that [post] makes for its result shows these rows instead of the text. */
    fun rowsFor(tool: String, rows: List<Row>) {
        if (rows.isEmpty()) pendingRows.remove(tool) else pendingRows[tool] = rows
    }

    private val _card = MutableStateFlow<Card?>(null)
    val card: StateFlow<Card?> = _card.asStateFlow()

    private val TITLES = mapOf(
        "calendar" to "Calendar", "note" to "Notes", "memory" to "Memory", "meetings" to "Meetings", "check_this" to "Check", "read" to "Page", "fact_check" to "Fact check", "scam_check" to "Scam check",
        "log_meal" to "Meal logged", "count_money" to "Money", "explain_document" to "Document", "grocery_total" to "Trolley",
        "daily_briefing" to "Your day", "find_object" to "Found it?", "translate" to "Translation", "look_and_do" to "Look and do",
        "read_page" to "Page", "set_timer" to "Timer", "create_reminder" to "Reminder", "location_reminder" to "Place reminder",
        "search_documents" to "Your documents",
    )

    fun post(tool: String, result: String) {
        val rows = pendingRows.remove(tool).orEmpty()
        val title = TITLES[tool] ?: return
        _card.value = Card(title, result.take(400), rows = rows)
    }

    fun dismiss() { _card.value = null }
}

/** Photos taken with the Photo button, kept in the app (photos/) for the gallery. */
object PhotoGallery {
    private lateinit var dir: File
    private val _photos = MutableStateFlow<List<File>>(emptyList())
    val photos: StateFlow<List<File>> = _photos.asStateFlow()

    fun init(context: Context) {
        dir = File(context.filesDir, "photos").apply { mkdirs() }
        refresh()
    }

    fun save(bitmap: Bitmap) {
        if (!::dir.isInitialized) return
        runCatching {
            FileOutputStream(File(dir, "photo_${System.currentTimeMillis()}.jpg")).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        }
        refresh()
    }

    fun delete(file: File) { file.delete(); refresh() }

    private fun refresh() { _photos.value = dir.listFiles()?.filter { it.extension == "jpg" }?.sortedByDescending { it.lastModified() } ?: emptyList() }
}

/**
 * Your own documents (manuals, recipes, guides) to ask about by voice. Text, Markdown, HTML and CSV are read
 * as they are; PDFs are read page by page with on-phone text recognition. Everything stays on the phone.
 */
object Documents {
    data class Doc(val id: String, val name: String, val chars: Int)

    private lateinit var dir: File
    private val _docs = MutableStateFlow<List<Doc>>(emptyList())
    val docs: StateFlow<List<Doc>> = _docs.asStateFlow()

    fun init(context: Context) {
        dir = File(context.filesDir, "documents").apply { mkdirs() }
        refresh()
    }

    private fun refresh() {
        _docs.value = dir.listFiles()?.filter { it.extension == "txt" }?.map { f ->
            Doc(f.nameWithoutExtension, File(dir, f.nameWithoutExtension + ".name").takeIf { it.exists() }?.readText() ?: f.nameWithoutExtension, f.length().toInt())
        }?.sortedBy { it.name.lowercase() } ?: emptyList()
    }

    /** Imports a picked file. Returns a message for the user. */
    fun import(context: Context, uri: Uri): String {
        val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: "Document"
        val type = context.contentResolver.getType(uri).orEmpty()
        val text = runCatching {
            if (type == "application/pdf" || name.lowercase().endsWith(".pdf")) pdfText(context, uri)
            else context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                .let { if (type.contains("html") || name.lowercase().endsWith(".html")) it.replace(Regex("<[^>]+>"), " ") else it }
        }.getOrElse { return "Couldn't read $name: ${it.message}" }
        if (text.isBlank()) return "$name has no text I can read."
        val id = "doc_${System.currentTimeMillis()}"
        File(dir, "$id.txt").writeText(text.take(2_000_000))
        File(dir, "$id.name").writeText(name)
        refresh()
        return "Added $name (" + (if (text.length < 1000) "${text.length} characters" else "${text.length / 1000} k characters") + ")."
    }

    fun delete(id: String) { File(dir, "$id.txt").delete(); File(dir, "$id.name").delete(); refresh() }

    private fun pdfText(context: Context, uri: Uri): String {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val sb = StringBuilder()
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd: ParcelFileDescriptor ->
            PdfRenderer(pfd).use { pdf ->
                for (i in 0 until minOf(pdf.pageCount, 60)) {
                    pdf.openPage(i).use { page ->
                        val scale = 1600f / maxOf(page.width, page.height)
                        val bmp = Bitmap.createBitmap((page.width * scale).toInt(), (page.height * scale).toInt(), Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val t = runCatching { Tasks.await(recognizer.process(InputImage.fromBitmap(bmp, 0)), 20, TimeUnit.SECONDS).text }.getOrDefault("")
                        sb.append(t).append("\n\n")
                    }
                }
            }
        }
        recognizer.close()
        return sb.toString()
    }

    /** The passages that best match [query]: simple word scoring over ~700-character chunks. */
    fun search(query: String, limit: Int = 3): List<Pair<String, String>> {
        val terms = query.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 2 }.toSet()
        if (terms.isEmpty()) return emptyList()
        val hits = mutableListOf<Triple<Int, String, String>>()
        _docs.value.forEach { d ->
            val text = File(dir, "${d.id}.txt").takeIf { it.exists() }?.readText() ?: return@forEach
            text.chunked(700).forEach { chunk ->
                val low = chunk.lowercase()
                val score = terms.sumOf { t -> Regex(Regex.escape(t)).findAll(low).count().coerceAtMost(5) } + terms.count { low.contains(it) } * 3
                if (score > 0) hits += Triple(score, d.name, chunk.trim())
            }
        }
        return hits.sortedByDescending { it.first }.take(limit).map { it.second to it.third }
    }
}

object SearchDocumentsTool : NativeTool {
    override val name = "search_documents"
    override val description = "Search the user's own imported documents (manuals, recipes, guides, notes) and answer from them. Use when they ask about 'my manual', 'the recipe', 'my documents' or something only their files would know."
    override val parameters = NativeTools.schema(listOf("query"), "query" to ("string" to "What to look for, in a few keywords"))

    override suspend fun execute(args: JSONObject): String {
        if (Documents.docs.value.isEmpty()) return "No documents yet. Add some in Settings, More, Your documents."
        val hits = Documents.search(args.optString("query"))
        if (hits.isEmpty()) return "Nothing in your documents matches that."
        return "From your documents (answer from these, and say which document):\n" + hits.joinToString("\n---\n") { (name, text) -> "[$name] $text" }
    }
}

