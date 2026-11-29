package com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings

import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONObject

/** Port of the iOS OpenVision app's MeetingsTool: "what did we decide?", "what are my action items?" */
object MeetingsTool : NativeTool {
    override val name = "meetings"
    override val description = "Look up the user's recorded meeting notes. Actions: 'latest' (summary of the most recent meeting), 'list' (recent meetings), 'search' (needs query), 'action_items' (action items from recent meetings). To START recording a meeting use kind 'start' instead."
    override val parameters = NativeTools.schema(
        listOf("action"),
        "action" to ("string" to "latest, list, search, or action_items"),
        "query" to ("string" to "Words to look for (for search)"),
    )

    override suspend fun execute(args: JSONObject): String {
        val meetings = MeetingStore.meetings.value.filter { !it.isRecording }
        if (meetings.isEmpty()) return "No meetings recorded yet. Say 'start taking notes' to record one."
        val query = args.optString("query").trim()
        return when (args.optString("action", "latest").lowercase()) {
            "list", "recent" -> "Recent meetings: " + meetings.take(5).joinToString("; ") {
                "${it.title} (" + SimpleDateFormat("d MMM HH:mm", Locale.getDefault()).format(Date(it.startedAt)) + ", ${MeetingLogic.clock(it.durationSeconds)})"
            } + "."
            "search", "find" -> {
                if (query.isEmpty()) return "What should I look for in your meetings?"
                val words = MeetingLogic.normalized(query).split(" ").filter { it.isNotBlank() }
                val hits = meetings.filter { m ->
                    val t = MeetingLogic.normalized(MeetingLogic.notes(m) + " " + m.transcript)
                    words.all { t.contains(it) }
                }
                if (hits.isEmpty()) "No meetings mention '$query'." else hits.take(2).joinToString("\n---\n") { MeetingLogic.notes(it, words) }
            }
            "action_items", "actions", "todo", "todos" -> {
                val items = meetings.take(5).flatMap { m -> m.summary?.actionItems.orEmpty().map { "${it.spoken} (from ${m.title})" } }
                if (items.isEmpty()) "No action items from your recent meetings." else "Action items: " + items.joinToString("; ") + "."
            }
            else -> MeetingLogic.notes(meetings.first())
        }
    }
}

/** Lets Gemini Live / OpenAI / Claude start meeting notes when the user asks in their own words. */
object StartMeetingTool : NativeTool {
    override val name = "start_meeting_notes"
    override val description = "Start recording and transcribing a meeting or conversation so it can be summarised later (decisions and action items). Use when the user says things like 'take notes for this meeting' or 'record this meeting'. The conversation with you pauses while notes are taken; the user says 'stop taking notes' to finish."
    override val parameters = NativeTools.schema(
        emptyList(),
        "topic" to ("string" to "Optional: what the meeting is about, if the user said"),
    )

    /** Set by the session view model: ends the AI session and starts the recorder. */
    @Volatile var onStartRequested: (() -> Unit)? = null

    override suspend fun execute(args: JSONObject): String {
        val start = onStartRequested ?: return "Meeting notes can only start while the assistant is open."
        start()
        return "Meeting notes will start in a moment. Tell the user briefly; they can say 'stop taking notes' to finish."
    }
}
