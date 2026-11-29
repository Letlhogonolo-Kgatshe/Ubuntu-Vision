package com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

// Port of the iOS OpenVision app's Meeting, MeetingStore and MeetingNotesLogic.

data class Segment(val atSeconds: Int, val text: String)

data class ActionItem(val task: String, val owner: String? = null, val due: String? = null) {
    val spoken: String get() = task + (owner?.let { ", $it" } ?: "") + (due?.let { ", by $it" } ?: "")
}

data class MeetingSummary(
    val title: String,
    val overview: String,
    val decisions: List<String>,
    val actionItems: List<ActionItem>,
)

data class Meeting(
    val id: String = UUID.randomUUID().toString(),
    val startedAt: Long = System.currentTimeMillis(),
    val endedAt: Long? = null,
    val segments: List<Segment> = emptyList(),
    val summary: MeetingSummary? = null,
    val summarizedBy: String? = null,
    val summaryError: String? = null,
) {
    val transcript: String get() = segments.joinToString(" ") { it.text }
    val durationSeconds: Int get() = (((endedAt ?: System.currentTimeMillis()) - startedAt) / 1000).toInt()
    val isRecording: Boolean get() = endedAt == null
    val title: String get() = summary?.title?.ifBlank { null }
        ?: "Meeting " + SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(startedAt))
    val timestampedTranscript: String get() = segments.joinToString("\n") { "[${MeetingLogic.clock(it.atSeconds)}] ${it.text}" }
}

object MeetingStore {
    private val gson = Gson()
    private var file: File? = null
    private val lock = Any()
    private val _meetings = MutableStateFlow<List<Meeting>>(emptyList())
    /** Newest first. */
    val meetings: StateFlow<List<Meeting>> = _meetings.asStateFlow()

    fun init(context: Context) {
        val f = File(context.filesDir, "meetings.json")
        file = f
        if (f.exists()) {
            runCatching {
                gson.fromJson<List<Meeting>>(f.readText(), object : TypeToken<List<Meeting>>() {}.type)
            }.getOrNull()?.let { loaded ->
                // A meeting still "recording" from a previous run was interrupted: close it.
                _meetings.value = loaded.map { if (it.endedAt == null) it.copy(endedAt = it.startedAt + 1000L * (it.segments.lastOrNull()?.atSeconds ?: 0)) else it }
            }
        }
    }

    fun get(id: String) = _meetings.value.firstOrNull { it.id == id }

    fun upsert(meeting: Meeting) = synchronized(lock) {
        val list = _meetings.value.toMutableList()
        val i = list.indexOfFirst { it.id == meeting.id }
        if (i >= 0) list[i] = meeting else list.add(0, meeting)
        _meetings.value = list
        save()
    }

    fun delete(id: String) = synchronized(lock) {
        _meetings.value = _meetings.value.filterNot { it.id == id }
        save()
    }

    private fun save() {
        runCatching { file?.writeText(gson.toJson(_meetings.value)) }
    }
}

object MeetingLogic {
    /** Whole-command start phrases. Deliberately not "take a note", which saves a quick note. */
    private val startPhrases = listOf(
        "start taking notes", "start meeting notes", "take meeting notes", "start note taking",
        "start the meeting notes", "take notes for this meeting", "take notes of this meeting",
        "start transcribing", "meeting mode", "record this meeting", "record the meeting",
    )
    private val stopPhrases = listOf(
        "stop taking notes", "stop the notes", "stop meeting notes", "stop the meeting notes",
        "stop note taking", "end meeting notes", "end the meeting notes", "finish taking notes",
        "stop transcribing", "stop recording the meeting", "end the meeting recording",
    )
    private val fillers = setOf("please", "now", "ok", "okay", "vision", "hey", "can", "you", "could", "the", "for", "me", "thanks", "thank")

    fun normalized(text: String) = text.lowercase(Locale.getDefault()).replace(Regex("[^\\p{L}\\p{N} ]"), " ").replace(Regex("\\s+"), " ").trim()

    /** A start phrase that is the whole command (only filler words around it). */
    fun isStartCommand(text: String): Boolean {
        val n = normalized(text)
        return startPhrases.any { phrase ->
            val i = n.indexOf(phrase)
            if (i < 0) return@any false
            val rest = (n.substring(0, i) + " " + n.substring(i + phrase.length)).split(" ").filter { it.isNotBlank() }
            rest.all { it in fillers }
        }
    }

    /** If [text] ends with a stop phrase (allowing "please" etc. after it), the text before it. */
    fun textBeforeStopCommand(text: String): String? {
        val n = normalized(text)
        for (phrase in stopPhrases) {
            val i = n.lastIndexOf(phrase)
            if (i < 0) continue
            val after = n.substring(i + phrase.length).split(" ").filter { it.isNotBlank() }
            if (after.all { it in fillers }) {
                // Map back roughly onto the original text by word count.
                val keepWords = n.substring(0, i).split(" ").filter { it.isNotBlank() }
                    .dropLastWhile { it in setOf("ok", "okay", "vision", "hey") }.size
                return text.split(Regex("\\s+")).take(keepWords).joinToString(" ").trim()
            }
        }
        return null
    }

    fun clock(seconds: Int): String {
        val h = seconds / 3600; val m = (seconds % 3600) / 60; val s = seconds % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s) else String.format(Locale.US, "%d:%02d", m, s)
    }

    fun wordCount(text: String) = text.split(Regex("\\s+")).count { it.isNotBlank() }

    const val SUMMARY_SYSTEM = "You write meeting notes from a raw speech-to-text transcript. The transcript has no speaker names and may contain recognition mistakes; fix obvious ones from context, but never invent facts, names, numbers or dates that aren't in it. Write in the language the meeting was held in."

    private const val JSON_INSTRUCTIONS = """Reply with ONLY a JSON object, no markdown, with these keys: "title" (3 to 6 words), "overview" (2 or 3 sentences), "decisions" (a list of strings), and "action_items" (a list of objects with "task", "owner" and "due"). Example shape: {"title": "", "overview": "", "decisions": [], "action_items": [{"task": "", "owner": "", "due": ""}]}
A decision is only something the people explicitly agreed or decided; topics that were merely discussed are not decisions. An action item is only a task someone committed to. Many conversations have neither: then use empty lists. Fill "owner" and "due" only with a name or time said in the transcript, otherwise leave them as empty strings."""

    fun finalPrompt(transcript: String) = "$JSON_INSTRUCTIONS\n\nMeeting transcript:\n$transcript"

    /** Accepts JSON (even inside code fences or prose). Without usable JSON, the reply becomes the overview. */
    fun parseSummary(reply: String): MeetingSummary {
        val text = reply.trim()
        val start = text.indexOf('{'); val end = text.lastIndexOf('}')
        if (start in 0 until end) {
            runCatching {
                val o = JSONObject(text.substring(start, end + 1))
                val decisions = o.optJSONArray("decisions").strings()
                val itemsArr = o.optJSONArray("action_items") ?: o.optJSONArray("actionItems") ?: JSONArray()
                val items = (0 until itemsArr.length()).mapNotNull { i ->
                    val v = itemsArr.opt(i)
                    when (v) {
                        is String -> clean(v)?.let { ActionItem(it) }
                        is JSONObject -> clean(v.optString("task"))?.let { ActionItem(it, clean(v.optString("owner")), clean(v.optString("due"))) }
                        else -> null
                    }
                }
                val overview = clean(o.optString("overview").ifBlank { o.optString("summary") }) ?: ""
                if (overview.isNotEmpty() || decisions.isNotEmpty() || items.isNotEmpty()) {
                    return MeetingSummary(clean(o.optString("title")) ?: "", overview, decisions, items)
                }
            }
        }
        return MeetingSummary("", text.replace("```", "").trim(), emptyList(), emptyList())
    }

    private fun JSONArray?.strings(): List<String> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { clean(optString(it)) }

    private val placeholders = setOf("none", "n/a", "na", "unknown", "empty", "-", "null", "tbd", "unspecified",
        "who", "when", "what", "owner", "due", "task", "name", "date", "not specified", "not mentioned")

    private fun clean(s: String?): String? = s?.trim()?.takeIf { it.isNotEmpty() && it.lowercase() !in placeholders }

    /** What's said aloud when the summary is ready: short, because the full notes are in the app. */
    fun spokenRecap(s: MeetingSummary): String {
        val parts = mutableListOf<String>()
        if (s.overview.isNotEmpty()) parts += s.overview.split(Regex("(?<=[.!?])\\s+")).first()
        fun count(n: Int, w: String) = "${if (n == 0) "no" else n.toString()} $w${if (n == 1) "" else "s"}"
        parts += "${count(s.decisions.size, "decision")} and ${count(s.actionItems.size, "action item")}.".replaceFirstChar { it.uppercase() }
        s.actionItems.firstOrNull()?.let { parts += "First action item: ${it.spoken}." }
        parts += "The full notes are in Meetings."
        return parts.joinToString(" ")
    }

    /** For the meetings tool: a meeting's notes as text for the model. */
    fun notes(m: Meeting, excerptWords: List<String> = emptyList()): String {
        val lines = mutableListOf(
            "Meeting: ${m.title}, " + SimpleDateFormat("d MMM yyyy HH:mm", Locale.getDefault()).format(Date(m.startedAt)) + ", ${clock(m.durationSeconds)} long."
        )
        m.summary?.let { s ->
            if (s.overview.isNotEmpty()) lines += "Summary: ${s.overview}"
            if (s.decisions.isNotEmpty()) lines += "Decisions: " + s.decisions.joinToString("; ")
            if (s.actionItems.isNotEmpty()) lines += "Action items: " + s.actionItems.joinToString("; ") { it.spoken }
        }
        if (m.summary == null || excerptWords.isNotEmpty()) {
            val segs = if (excerptWords.isEmpty()) m.segments else m.segments.filter { seg ->
                val t = normalized(seg.text); excerptWords.any { t.contains(it) }
            }
            segs.joinToString(" ") { it.text }.take(1500).takeIf { it.isNotEmpty() }?.let { lines += "From the transcript: $it" }
        }
        return lines.joinToString("\n")
    }
}
