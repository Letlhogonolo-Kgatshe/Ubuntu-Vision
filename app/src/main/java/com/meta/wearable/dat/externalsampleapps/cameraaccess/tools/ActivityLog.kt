package com.meta.wearable.dat.externalsampleapps.cameraaccess.tools

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Redact
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// "What Ubuntu Vision did" (More → Settings): every tool the assistant ran, when, which AI asked for it, with what
// (short, redacted) details and how it ended. Kept on this phone only (files/activity_log.json, removed by
// "Delete all my data" with everything else), newest first, capped at MAX_ENTRIES and MAX_AGE_MS.
//
// Privacy rule: an entry never holds what someone said or wrote. Only a few argument names with short, plain values
// (action, minutes, mode …) are kept as they are; any other argument is stored as its length. Tool results aren't
// stored at all, only a short reason when something was stopped or failed, run through Redact.clean (no keys,
// tokens or phone numbers).

/** How a tool call ended. */
enum class ActivityOutcome(val label: String) {
    DONE("Done"),
    ASKED("Asked you to confirm"),
    NOT_CONFIRMED("Stopped: no spoken yes"),
    DUPLICATE("Blocked as a repeat"),
    NO_PERMISSION("Needs permission"),
    CANCELLED("Cancelled"),
    FAILED("Failed"),
}

data class ActivityEntry(
    val id: String,
    val at: Long,
    /** Tool name as the AI called it, e.g. set_timer. */
    val tool: String,
    /** Which AI asked: "Gemini Live", "OpenAI", "Claude", "Offline brain", "OpenClaw". */
    val source: String,
    val outcome: ActivityOutcome,
    /** Redacted arguments, e.g. "action: add · title: 12 chars". */
    val details: String,
    /** Why it was stopped or failed (redacted, short); null when it simply ran. */
    val note: String? = null,
) {
    /** "Set a timer", "Notes · save". */
    val summary: String get() = ActivityLogBook.summary(tool, details)
}

/**
 * The log itself, without Android: kept in memory, saved through [persist] (a JSON string) after every change.
 * Unit-tested on the computer; [ActivityLog] is the app-wide instance backed by a file.
 */
class ActivityLogBook(
    private val clock: () -> Long = System::currentTimeMillis,
    private val persist: (String) -> Unit = {},
) {
    companion object {
        const val MAX_ENTRIES = 500
        const val MAX_AGE_MS = 30L * 24 * 60 * 60 * 1000
        private const val MAX_VALUE = 24
        private const val MAX_NOTE = 120
        private const val MAX_DETAILS = 160

        /** Arguments whose short values say what was done without saying anything personal. */
        val SAFE_KEYS = setOf(
            "action", "mode", "seconds", "work_minutes", "break_minutes", "minutes_from_now", "hour", "minute",
            "day_offset", "duration_minutes", "expires_in_days", "radius_m", "every_time", "markets", "level",
            "quantity", "price", "from", "to", "language", "my_language", "their_language", "source", "category",
            "part", "app", "confirmed",
        )
        private val SAFE_VALUE = Regex("[\\p{L}\\p{N} _:.,\\-]+")
        /** 7 or more digits (spaces / dashes allowed): a phone or account number, even at the end of a sentence. */
        private val LONG_NUMBER = Regex("\\+?\\d(?:[ \\-]?\\d){6,}")

        private val LABELS = mapOf(
            "set_timer" to "Set a timer", "start_pomodoro" to "Started a focus timer", "create_reminder" to "Reminder",
            "calendar" to "Calendar", "note" to "Notes", "copy_to_clipboard" to "Copied to the clipboard",
            "meetings" to "Meetings", "check_this" to "Checked", "read" to "Read", "start_meeting_notes" to "Started meeting notes", "faces" to "Known faces",
            "translate" to "Translated", "start_interpreter" to "Started the interpreter", "memory" to "Memory",
            "look_and_do" to "Look and do", "sos" to "SOS", "location_reminder" to "Place reminder",
            "fact_check" to "Fact check", "scam_check" to "Scam check", "read_page" to "Read a page",
            "stop_speaking" to "Stopped speaking", "camera_privacy" to "Camera privacy", "log_meal" to "Logged a meal",
            "count_money" to "Counted money", "explain_document" to "Explained a document",
            "grocery_total" to "Trolley total", "share_trip" to "Share my trip", "hearing_boost" to "Hearing boost",
            "call_control" to "Call control", "find_object" to "Find my things", "daily_briefing" to "Daily summary",
            "search_documents" to "Searched your documents", "web_search" to "Web search",
            "timer_or_reminder" to "Timer or reminder", "notes" to "Notes",
        )

        /** Plain name of a tool. */
        fun label(tool: String): String =
            LABELS[tool] ?: tool.replace('_', ' ').trim().replaceFirstChar { it.uppercase() }.ifEmpty { "Tool" }

        /** "Notes · save" when the details start with an action, else just the label. */
        fun summary(tool: String, details: String): String {
            val action = details.split(" · ").firstOrNull { it.startsWith("action: ") }?.removePrefix("action: ")
            return if (action.isNullOrBlank() || action.endsWith(" chars")) label(tool) else "${label(tool)} · $action"
        }

        /**
         * Redacted, one-line view of a tool's arguments: safe keys keep a short plain value, everything else only its
         * length ("text: 42 chars"). Never holds message bodies, numbers or keys.
         */
        fun redactArgs(args: Map<String, Any?>): String {
            if (args.isEmpty()) return ""
            return args.toSortedMap().entries.joinToString(" · ") { (k, v) ->
                val key = Redact.clean(k, 30)
                val raw = v?.toString()?.trim().orEmpty()
                val safe = k in SAFE_KEYS && raw.length <= MAX_VALUE && SAFE_VALUE.matches(raw) && !LONG_NUMBER.containsMatchIn(raw)
                val cleaned = if (safe) Redact.clean(raw, MAX_VALUE) else ""
                // A safe key whose value still looked like a number to Redact (a phone number) is shown as hidden.
                if (safe && !cleaned.contains("<")) "$key: $cleaned" else "$key: ${raw.length} chars"
            }.let { if (it.length > MAX_DETAILS) it.take(MAX_DETAILS) + "…" else it }
        }

        /** A stop or failure reason: first sentence, no keys or numbers, short. */
        fun cleanNote(text: String?): String? {
            val t = text?.trim().orEmpty()
            if (t.isEmpty()) return null
            val first = t.split(Regex("(?<=[.!?])\\s")).first()
            return LONG_NUMBER.replace(Redact.clean(first, MAX_NOTE), "<number>")
        }
    }

    private val lock = Any()
    private val gson = Gson()
    private val _entries = MutableStateFlow<List<ActivityEntry>>(emptyList())

    /** Newest first. */
    val entries: StateFlow<List<ActivityEntry>> = _entries.asStateFlow()

    /** Loads a saved log (bad or missing JSON gives an empty log), applying the caps. */
    fun load(json: String?) {
        val list = runCatching {
            val type = object : TypeToken<List<ActivityEntry>>() {}.type
            gson.fromJson<List<ActivityEntry>>(json ?: return, type)
        }.getOrNull().orEmpty()
            // Gson can leave fields null on old or hand-edited files: drop those entries.
            .filter(::complete)
        synchronized(lock) { _entries.value = trim(list.sortedByDescending { it.at }) }
    }

    @Suppress("SENSELESS_COMPARISON")
    private fun complete(e: ActivityEntry?): Boolean =
        e != null && e.id != null && e.tool != null && e.source != null && e.outcome != null && e.details != null

    /** Adds one entry (arguments redacted here) and saves. Returns the stored entry. */
    fun record(
        tool: String,
        source: String,
        outcome: ActivityOutcome,
        args: Map<String, Any?> = emptyMap(),
        note: String? = null,
    ): ActivityEntry {
        val entry = ActivityEntry(
            id = UUID.randomUUID().toString(),
            at = clock(),
            tool = Redact.clean(tool, 40),
            source = Redact.clean(source, 40),
            outcome = outcome,
            details = redactArgs(args),
            note = cleanNote(note),
        )
        val json = synchronized(lock) {
            _entries.value = trim(listOf(entry) + _entries.value)
            gson.toJson(_entries.value)
        }
        persist(json)
        return entry
    }

    fun clear() {
        synchronized(lock) { _entries.value = emptyList() }
        persist("[]")
    }

    /** Newest first, at most [MAX_ENTRIES], nothing older than [MAX_AGE_MS]. */
    private fun trim(list: List<ActivityEntry>): List<ActivityEntry> {
        val cutoff = clock() - MAX_AGE_MS
        return list.filter { it.at >= cutoff }.take(MAX_ENTRIES)
    }
}

/** The app's log, saved in files/activity_log.json (written off the calling thread). */
object ActivityLog {
    private const val TAG = "ActivityLog"
    const val FILE_NAME = "activity_log.json"

    @Volatile private var file: File? = null
    private val writer = Executors.newSingleThreadExecutor { r -> Thread(r, "activity-log").apply { isDaemon = true } }

    private val book = ActivityLogBook(persist = { json ->
        val f = file ?: return@ActivityLogBook
        writer.execute {
            runCatching {
                val tmp = File(f.parentFile, "$FILE_NAME.tmp")
                tmp.writeText(json)
                if (!tmp.renameTo(f)) { f.writeText(json); tmp.delete() }
            }.onFailure { Log.w(TAG, "couldn't save: ${it.javaClass.simpleName}") }
        }
    })

    val entries: StateFlow<List<ActivityEntry>> get() = book.entries

    /** Loads the saved log once per process (MainActivity can be created again; the file may have a write queued). */
    @Synchronized
    fun init(context: Context) {
        if (file != null) return
        val f = File(context.filesDir, FILE_NAME)
        file = f
        book.load(runCatching { if (f.exists()) f.readText() else null }.getOrNull())
    }

    fun record(tool: String, source: String, outcome: ActivityOutcome, args: Map<String, Any?> = emptyMap(), note: String? = null) {
        runCatching { book.record(tool, source, outcome, args, note) }
            .onFailure { Log.w(TAG, "couldn't record: ${it.javaClass.simpleName}") }
    }

    fun clear() = book.clear()
}
