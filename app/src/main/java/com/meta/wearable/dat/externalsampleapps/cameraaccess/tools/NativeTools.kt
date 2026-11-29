package com.meta.wearable.dat.externalsampleapps.cameraaccess.tools

import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Redact
import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.gson.Gson
import com.meta.wearable.dat.externalsampleapps.cameraaccess.faces.FacesTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.translate.TranslateTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.memory.MemoryTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.translate.InterpreterTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings.MeetingsTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings.StartMeetingTool
import com.google.gson.reflect.TypeToken
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

// Port of the iOS OpenVision app's NativeTools: on-phone productivity tools the AI can call.
// set_timer, start_pomodoro, create_reminder, calendar, note, copy_to_clipboard.

interface NativeTool {
    val name: String
    val description: String
    val parameters: JSONObject
    suspend fun execute(args: JSONObject): String
}

object NativeTools {
    private const val TAG = "NativeTools"
    private lateinit var appContext: Context

    /** The user's last utterance, for the relative-time guard ("in 20 minutes"). */
    @Volatile private var lastCommand: String? = null
    @Volatile private var lastCommandAt = 0L

    private val all: List<NativeTool> by lazy {
        listOf(CheckThisTool, ReadTool, TranslateTools, MeetingTools, TimeTools, CalendarTool, NotesTools, ClipboardTool, FacesTool, LookAndDoTool, SosTool, StopSpeakingTool, com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.CameraPrivacyTool, com.meta.wearable.dat.externalsampleapps.cameraaccess.food.LogMealTool, com.meta.wearable.dat.externalsampleapps.cameraaccess.sa.CountMoneyTool, com.meta.wearable.dat.externalsampleapps.cameraaccess.sa.GroceryTool, com.meta.wearable.dat.externalsampleapps.cameraaccess.sa.ShareTripTool, com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.HearingBoostTool, com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.CallControlTool, com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.FindObjectTool, com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.DailyBriefingTool, com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.SearchDocumentsTool, com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini.WebSearchTool)
    }

    fun init(context: Context) {
        appContext = context.applicationContext
        Alerts.ensureChannel(appContext)
        ActivityLog.init(appContext)
    }

    internal val context: Context get() = appContext

    fun setLastCommand(text: String) {
        lastCommand = text
        lastCommandAt = System.currentTimeMillis()
    }

    fun has(name: String) = all.any { it.name == name }

    // ---- Safety guards (SafetyGuards.kt): confirm outside-world actions, run repeats once, mark outside text ----

    /** One pending "shall I…?" at a time, shared by every backend (Gemini Live, OpenAI, Claude, OpenClaw). */
    val confirmGate = ConfirmGate()
    val repeatGuard = RepeatGuard()

    /** Tools that ask for a spoken yes (look_and_do asks inside the tool, once it knows what it read). */
    private val CONFIRM_TOOLS = setOf("share_trip", "call_control", "look_and_do")

    /** How long the same call with the same arguments counts as a repeat. SOS is left out on purpose. */
    private fun repeatWindowMs(name: String, args: JSONObject): Long? {
        val action = args.optString("action").lowercase()
        return when (name) {
            "share_trip" -> if (action == "status") null else 60_000L
            "call_control" -> 15_000L // a new call can ring soon after
            "set_timer", "start_pomodoro", "create_reminder", "location_reminder", "log_meal" -> 10_000L
            "calendar" -> if (action == "add") 10_000L else null
            "note" -> if (action in setOf("save", "note", "remember")) 10_000L else null
            else -> null
        }
    }

    // Combined tools (feature audit, 28 Nov): one entry each for the AI, the original tools do the work.
    val CheckThisTool = CombinedTool("check_this", "Check something for the user: is it a scam, or is it true.",
        listOf("scam" to ScamCheckTool, "fact" to FactCheckTool))
    val ReadTool = CombinedTool("read", "Read what the camera sees: word for word, or explained simply.",
        listOf("word_for_word" to ReadPageTool, "explain" to com.meta.wearable.dat.externalsampleapps.cameraaccess.sa.ExplainDocumentTool))
    val TranslateTools = CombinedTool("translate", "Translate between South Africa's official languages: once, or live with the interpreter.",
        listOf("once" to com.meta.wearable.dat.externalsampleapps.cameraaccess.translate.TranslateTool,
            "live" to com.meta.wearable.dat.externalsampleapps.cameraaccess.translate.InterpreterTool))
    val MeetingTools = CombinedTool("meetings", "The user's meetings: start recording notes now, or look up recorded ones.",
        listOf("look_up" to com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings.MeetingsTool,
            "start" to com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings.StartMeetingTool))
    // Lazy: TimerTool, ReminderTool and NoteTool read NativeTools.timeProps / schema while they start, so building them
    // while NativeTools itself is still starting crashed the app on launch (28 Nov).
    val TimeTools by lazy {
        CombinedTool("timer_or_reminder", "Timers and reminders: a countdown timer, a focus session, a reminder at a time, or a reminder on arriving at a place.",
            listOf("timer" to TimerTool, "pomodoro" to PomodoroTool, "reminder" to ReminderTool, "place" to LocationNudgeTool))
    }
    val NotesTools by lazy {
        CombinedTool("notes", "The user's notes and long-term memory, kept on the phone: quick notes tagged with place and time, or facts to remember.",
            listOf("note" to NoteTool, "memory" to MemoryTool))
    }

    /** Tools whose results carry text from outside the user (web, documents, OCR, recordings of others). daily_briefing marks its web part itself. */
    private val UNTRUSTED_RESULTS = setOf(
        "check_this", "read", "search_documents", "meetings",
        "grocery_total", "find_object",
    )

    /** What a guarded call is about to do, for the confirmation question (null = no confirmation needed). */
    private fun confirmationFor(name: String, args: JSONObject): String? {
        val action = args.optString("action").lowercase()
        val settings = com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
        val who = runCatching { settings.emergencyContactName }.getOrNull().orEmpty().ifBlank { "your emergency contact" }
        // Nothing would be sent (no contact yet, or no trip to end): let the tool say why, without asking first.
        val tripOn = runCatching { com.meta.wearable.dat.externalsampleapps.cameraaccess.sa.Trip.active(appContext) }.getOrDefault(true)
        val hasContact = runCatching { settings.emergencyContactNumber.isNotBlank() }.getOrDefault(true)
        return when (name) {
            "share_trip" -> when {
                !hasContact -> null
                action == "start" -> "I'm about to text $who your location and share your trip, with check-ins every 10 minutes. Shall I?"
                action in setOf("end", "stop") && tripOn -> "I'm about to end trip sharing and text $who that you've arrived safely. Shall I?"
                else -> null
            }
            "call_control" -> if (action == "answer") "I'm about to answer the call. Shall I?" else null
            else -> null
        }
    }

    internal fun isConfirmed(args: JSONObject): Boolean = when (val v = args.opt("confirmed")) {
        is Boolean -> v
        is String -> v.trim().equals("true", ignoreCase = true) || v.trim().equals("yes", ignoreCase = true)
        else -> false
    }

    internal fun argsKey(name: String, args: JSONObject): String =
        RepeatGuard.key(name, args.keys().asSequence().associateWith { args.opt(it) })

    /** The user's latest words (speech transcript or typed), for the confirmation check. */
    internal fun lastUserText(): String? = lastCommand

    /** Adds the "confirmed" flag to the guarded tools' parameters. */
    private fun specParameters(tool: NativeTool): JSONObject {
        if (tool.name !in CONFIRM_TOOLS) return tool.parameters
        val p = JSONObject(tool.parameters.toString())
        val props = p.optJSONObject("properties") ?: JSONObject().also { p.put("properties", it) }
        props.put("confirmed", JSONObject().put("type", "boolean").put("description",
            "Leave out at first: the tool then tells you to ask the user. Set true only on the second call, after the user clearly said yes."))
        return p
    }

    /** Chat Completions format (OpenAI); converted for Claude in ClaudeChat. */
    /** Tools only Gemini Live is offered: the others have web search of their own. */
    private val GEMINI_ONLY = setOf("web_search")

    fun openAISpecs(): List<JSONObject> = all.filter { it.name !in GEMINI_ONLY }.map {
        JSONObject().put("type", "function").put("function", JSONObject()
            .put("name", it.name).put("description", it.description).put("parameters", specParameters(it)))
    }

    /** Gemini Live functionDeclarations format. */
    fun geminiDeclarations(): List<JSONObject> = all.filter {
        // Free web search only when Google Search isn't in the session.
        it.name != "web_search" || !com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini.GeminiSearch.useGoogle()
    }.map {
        JSONObject().put("name", it.name).put("description", it.description).put("parameters", specParameters(it))
    }

    /** Which AI is asking, for the "What Ubuntu Vision did" log (the backend chosen in Settings). */
    private fun currentSource(): String = when (runCatching { com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager.aiBackend }.getOrNull()) {
        com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager.BACKEND_OPENAI -> "OpenAI"
        com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager.BACKEND_CLAUDE -> "Claude"
        com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager.BACKEND_OFFLINE -> "Offline brain"
        com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager.BACKEND_OPENCLAW -> "Gemini Live (with OpenClaw)"
        else -> "Gemini Live"
    }

    /**
     * Runs a tool for the AI, through the safety guards, and writes one line to the "What Ubuntu Vision did" log
     * ([ActivityLog]) for every call, whatever the outcome. [source] names the AI; by default the chosen backend.
     */
    suspend fun execute(name: String, args: JSONObject, source: String? = null): String {
        val who = source ?: currentSource()
        var logName = name
        fun log(outcome: ActivityOutcome, note: String? = null) = ActivityLog.record(
            logName, who, outcome, args.keys().asSequence().associateWith { args.opt(it) }, note,
        )
        val tool = all.firstOrNull { it.name == name } ?: return "I don't have a tool called $name."
            .also { log(ActivityOutcome.FAILED, "No such tool.") }
        // A combined tool runs the guards, the log and the card of the tool that does the work (e.g. set_timer).
        val routed = (tool as? CombinedTool)?.routedName(args) ?: name
        logName = routed
        if (routed == "calendar" || routed == "create_reminder" || (routed == "set_timer" && args.has("hour"))) applyRelativeTimeGuard(args)
        Log.d(TAG, "▶ $name ${Redact.text(args)}")
        val key = argsKey(name, args)
        val repeatWindow = repeatWindowMs(routed, args)
        repeatWindow?.let { w ->
            repeatGuard.repeated(key, w)?.let {
                Log.d(TAG, "↺ $name repeated, skipped")
                log(ActivityOutcome.DUPLICATE, it.substringBefore(" (Earlier result"))
                return it
            }
        }
        confirmationFor(routed, args)?.let { what ->
            val decision = if (isConfirmed(args)) confirmGate.confirm(name, key, lastUserText()) else ConfirmGate.Decision.NotPending
            when (decision) {
                is ConfirmGate.Decision.Proceed -> Log.d(TAG, "✓ $name confirmed by the user")
                is ConfirmGate.Decision.Stop -> return decision.message.also { log(ActivityOutcome.NOT_CONFIRMED, it) }
                ConfirmGate.Decision.NotPending -> return confirmGate.ask(name, key, what, lastUserText())
                    .also { log(ActivityOutcome.ASKED, "Waiting for your spoken yes.") }
            }
        }
        return try {
            tool.execute(args)
                .also { result -> repeatWindow?.let { repeatGuard.record(key, result) } }
                .also { Log.d(TAG, "✔ $name: ${Redact.text(it)}"); if (!it.startsWith("Not done")) com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.ToolCards.post(routed, it) }
                // look_and_do asks inside the tool ("Not done yet: … Ask the user to confirm").
                .also { if (it.startsWith("Not done")) log(ActivityOutcome.ASKED, "Waiting for your spoken yes.") else log(ActivityOutcome.DONE) }
                .let { if (name in UNTRUSTED_RESULTS) Untrusted.wrap(name.replace('_', ' '), it) else it }
        } catch (e: SecurityException) {
            log(ActivityOutcome.NO_PERMISSION, "A phone permission is off.")
            "I don't have permission for that yet. Open Ubuntu Vision Settings and tap Allow phone tools."
        } catch (e: kotlinx.coroutines.CancellationException) {
            log(ActivityOutcome.CANCELLED, "Stopped before it finished.")
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "✘ $name failed", e)
            log(ActivityOutcome.FAILED, e.message ?: e.javaClass.simpleName)
            "That didn't work: ${e.message}"
        }
    }

    /** Short guidance for the system prompt. */
    const val PROMPT_GUIDE = "You can handle productivity hands-free by calling the matching tool: sos (only in a real emergency, when the user asks for help), look_and_do (save a business card as a contact, a poster or invite as a calendar event, join a Wi-Fi network from a card, or keep a receipt as a note, from what the camera sees), check_this (kind scam: whether a message, SMS, WhatsApp, email, notification or letter is a scam or real, pass the text if the user read it out, else it reads the camera or the latest notification; kind fact: whether something heard or read is true), read (kind word_for_word: read a whole page, letter, menu or label word for word; kind explain: explain a bill, SARS letter, school form or lease simply, in the user's language), camera_privacy (pause or resume what you can see when the user asks for privacy), timer_or_reminder (kind timer for any 'timer', including 'a timer until 5pm' or 'a timer to call Mom at 17:00': it counts down on the Timer screen; kind pomodoro for a focus session; kind reminder only for 'remind me…' without a timer; kind place to remind when arriving at a place, or at the current spot), calendar (read today's or upcoming events, or add one), notes (kind note: save/search/list/delete notes auto-tagged with place and time; kind memory: when the user says remember…, or asks what you remember), copy_to_clipboard, translate (kind once: between South Africa's official languages, offline when a model is installed; kind live: the live two-way interpreter for talking to someone face to face, or mode listen for one-way live translation of a speaker, lecture or radio), faces (remember / identify / forget people using the camera; only enrol someone when the user says they agreed), log_meal (log food and calories from the camera or a description), count_money (identify and add up Rand notes and coins in view), grocery_total (shopping trolley running total and budget, reading price labels), share_trip (share a taxi or Uber trip with the emergency contact, with check-ins), hearing_boost (turn up the voices in front of the user, into headphones or glasses), call_control (answer, decline or hang up a WhatsApp or phone call), find_object (where did I leave my keys: looks back over recent camera views), daily_briefing ('give me a summary of the day' or 'brief me': the parts the user chose, in their order; say its results in a few short sentences), search_documents (the user's own imported manuals, recipes and guides) and meetings (kind start: record and summarise a meeting now; kind look_up: questions about their recorded meetings, decisions or action items). For a specific time of day (e.g. '6pm', '9:30am') pass the tool's hour (24-hour) and minute, plus day_offset (0=today, 1=tomorrow); let the tool do the date math. Use minutes_from_now only for 'in N minutes'. After a tool runs, briefly confirm what you did in one sentence."

    // LLMs often turn "in 20 minutes" into a wrong clock time; trust the user's words instead.
    private fun applyRelativeTimeGuard(args: JSONObject) {
        val cmd = lastCommand ?: return
        if (System.currentTimeMillis() - lastCommandAt > 120_000) return
        val m = Regex("\\b(?:in|after)\\s+(\\d+|an?|one|two|three|five|ten|fifteen|twenty|thirty)\\s*(minutes?|mins?|hours?|hrs?)\\b", RegexOption.IGNORE_CASE)
            .find(cmd) ?: Regex("\\b(\\d+)\\s*(minutes?|mins?|hours?|hrs?)\\s+(?:from now|later)\\b", RegexOption.IGNORE_CASE).find(cmd)
            ?: return
        val n = wordNumber(m.groupValues[1]) ?: return
        val minutes = if (m.groupValues[2].lowercase().startsWith("h")) n * 60 else n
        listOf("hour", "minute", "day_offset", "due_iso8601", "start_iso8601").forEach { args.remove(it) }
        args.put("minutes_from_now", minutes)
    }

    private fun wordNumber(s: String): Int? = s.toIntOrNull() ?: mapOf(
        "a" to 1, "an" to 1, "one" to 1, "two" to 2, "three" to 3, "five" to 5, "ten" to 10,
        "fifteen" to 15, "twenty" to 20, "thirty" to 30,
    )[s.lowercase()]

    // ---- helpers shared by tools ----

    internal fun int(args: JSONObject, key: String): Int? {
        if (!args.has(key) || args.isNull(key)) return null
        return when (val v = args.opt(key)) {
            is Number -> v.toInt()
            is String -> v.trim().toDoubleOrNull()?.toInt()
            else -> null
        }
    }

    /** What's wrong with the time fields the AI passed (null = usable), so the assistant asks the user again. */
    internal fun timeArgsProblem(args: JSONObject): String? =
        com.meta.wearable.dat.externalsampleapps.cameraaccess.util.InputChecks.timeArgsProblem(int(args, "hour"), int(args, "minute"), int(args, "day_offset"), int(args, "minutes_from_now"))

    /** hour/minute/day_offset → minutes_from_now → ISO 8601, like the iOS OpenVision app's resolveDate. */
    internal fun resolveDate(args: JSONObject): Long? {
        val now = System.currentTimeMillis()
        int(args, "hour")?.takeIf { it in 0..23 }?.let { hour ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, (int(args, "minute") ?: 0).coerceIn(0, 59))
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val offset = int(args, "day_offset") ?: 0
            if (offset != 0) cal.add(Calendar.DAY_OF_YEAR, offset)
            else if (cal.timeInMillis <= now) cal.add(Calendar.DAY_OF_YEAR, 1) // "at 6pm" when it's past 6pm
            return cal.timeInMillis
        }
        int(args, "minutes_from_now")?.takeIf { it > 0 }?.let { return now + it * 60_000L }
        val iso = args.optString("due_iso8601").ifBlank { args.optString("start_iso8601") }
        if (iso.isNotBlank()) return parseIso(iso)
        return null
    }

    private fun parseIso(s: String): Long? {
        val patterns = listOf("yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd'T'HH:mm", "yyyy-MM-dd HH:mm")
        for (p in patterns) {
            runCatching { SimpleDateFormat(p, Locale.US).apply { if (!p.contains("X")) timeZone = TimeZone.getDefault() }.parse(s)?.time }
                .getOrNull()?.let { return it }
        }
        return null
    }

    /** "today at 5:00 PM", "tomorrow at 9:00 AM", "Fri 12 Dec at 9:00 AM". */
    internal fun friendly(ms: Long): String {
        val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(ms))
        val target = Calendar.getInstance().apply { timeInMillis = ms }
        val today = Calendar.getInstance()
        fun sameDay(a: Calendar, b: Calendar) = a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
        if (sameDay(target, today)) return "today at $time"
        today.add(Calendar.DAY_OF_YEAR, 1)
        if (sameDay(target, today)) return "tomorrow at $time"
        return SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date(ms)) + " at $time"
    }

    internal fun duration(seconds: Int): String =
        com.meta.wearable.dat.externalsampleapps.cameraaccess.util.TimeSpan.words(seconds.toLong())

    internal fun granted(permission: String) =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    internal fun schema(required: List<String>, vararg props: Pair<String, Pair<String, String>>): JSONObject {
        val p = JSONObject()
        props.forEach { (name, td) -> p.put(name, JSONObject().put("type", td.first).put("description", td.second)) }
        return JSONObject().put("type", "object").put("properties", p).apply {
            if (required.isNotEmpty()) put("required", JSONArray(required))
        }
    }

    internal val timeProps = arrayOf(
        "hour" to ("integer" to "For a clock time like '6pm' or '9:30am': the hour in 24-hour form (0-23). Use this for any specific time of day; don't compute minutes yourself."),
        "minute" to ("integer" to "Minute 0-59 (with hour). Default 0."),
        "day_offset" to ("integer" to "With hour: 0=today, 1=tomorrow, 2=in two days. Default 0."),
        "minutes_from_now" to ("integer" to "This many minutes from now. Use ONLY for 'in N minutes / from now', never for a clock time."),
    )
}

// ---------------- Alerts: notifications at a time (timers, pomodoro, reminders) ----------------

object Alerts {
    const val CHANNEL_ID = "openvision_alerts"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "Timers & reminders", NotificationManager.IMPORTANCE_HIGH)
                        .apply { description = "Timers, Pomodoro and reminders set by voice" }
                )
            }
        }
    }

    fun notificationsAllowed(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Schedules a notification at [atMillis]. Exact when the phone allows it, otherwise within a few minutes. */
    @SuppressLint("MissingPermission")
    fun schedule(
        context: Context, atMillis: Long, title: String, body: String,
        kind: String = AlertStore.REMINDER, totalSeconds: Int = 0,
    ): Boolean {
        val id = UUID.randomUUID().hashCode()
        AlertStore.add(AlertStore.Item(id, kind, title, atMillis, totalSeconds, body))
        return arm(context, id, atMillis, title, body, kind)
    }

    /**
     * Timers and reminders saved in [AlertStore] that are still to come, armed again with the phone's alarm clock
     * (after restoring a backup: alarms live outside the app's files). Same ids, so it's safe to repeat.
     */
    fun rearm(context: Context, now: Long = System.currentTimeMillis()): Int {
        AlertStore.init(context)
        val due = AlertStore.items.value.filter { it.atMillis > now }
        due.forEach { arm(context, it.id, it.atMillis, it.title, it.body.ifBlank { it.title }, it.kind) }
        return due.size
    }

    @SuppressLint("MissingPermission")
    private fun arm(context: Context, id: Int, atMillis: Long, title: String, body: String, kind: String): Boolean {
        val intent = Intent(context, AlertReceiver::class.java)
            .putExtra("id", id).putExtra("title", title).putExtra("body", body).putExtra("kind", kind)
        val pi = PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val am = context.getSystemService(AlarmManager::class.java)
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        return exact
    }

    /** A countdown timer (voice tool and Timer screen). Returns what to say, or why it couldn't start. */
    fun startTimer(context: Context, seconds: Int, label: String?): String {
        if (seconds !in 1..com.meta.wearable.dat.externalsampleapps.cameraaccess.util.TimeSpan.MAX_SECONDS) {
            return "A timer needs a duration between 1 second and about 19 years."
        }
        if (!notificationsAllowed(context)) return "Notifications are off for Ubuntu Vision, so I can't alert you. Allow them in Settings."
        val d = NativeTools.duration(seconds)
        schedule(
            context, System.currentTimeMillis() + seconds * 1000L,
            label?.let { "${it.replaceFirstChar(Char::titlecase)} timer" } ?: "Timer",
            label?.let { "Time's up: your $it timer is done." } ?: "Time's up! Your $d timer is done.",
            kind = AlertStore.TIMER, totalSeconds = seconds,
        )
        val off = if (AlertSwitches.isOn(context, AlertStore.TIMER)) "" else AlertSwitches.offNote(AlertStore.TIMER)
        return (label?.let { "Timer set: $it for $d." } ?: "Timer set for $d.") + off
    }
}

class AlertReceiver : BroadcastReceiver() {
    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        Alerts.ensureChannel(context)
        if (!Alerts.notificationsAllowed(context)) return
        // This kind of alert is switched off (Settings > Phone tools & alerts): no notification, no voice. Alarms set
        // before the kind was sent along are looked up in the store.
        val kind = intent.getStringExtra("kind") ?: run {
            AlertStore.init(context)
            AlertStore.items.value.firstOrNull { it.id == intent.getIntExtra("id", 0) }?.kind
        }
        if (!AlertSwitches.isOn(context, kind)) return
        val n = NotificationCompat.Builder(context, Alerts.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(intent.getStringExtra("title") ?: "Ubuntu Vision")
            .setContentText(intent.getStringExtra("body") ?: "")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(intent.getIntExtra("id", 0), n)
        // Also say it out loud (on by default; the Timer screen has the switch). Read straight from the
        // preferences: the app may not be running, so SettingsManager may not be set up.
        val speak = context.getSharedPreferences(com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager.PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean("alertsSpeak", true)
        val words = intent.getStringExtra("body") ?: return
        if (speak) {
            val pending = goAsync()
            var finished = false
            fun finish() { if (!finished) { finished = true; pending.finish() } }
            // The shared phone voice; queued after anything already speaking rather than cutting it off. Normal speed:
            // SettingsManager may not be set up when the app isn't running.
            val voice = com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.PhoneVoice
            voice.init(context.applicationContext)
            voice.speak(words, rate = 1f, id = "alert-${System.nanoTime()}") { finish() }
            // A broadcast may only run ~10 s.
            Handler(Looper.getMainLooper()).postDelayed({ finish() }, 9_000)
        }
    }
}

// ---------------- Tools ----------------

object TimerTool : NativeTool {
    override val name = "set_timer"
    // Owner, 28 Nov: "when I ask for a timer it should be set in the Timer, not just as a reminder", e.g. "a timer to
    // call Mom at 5". So a timer can also count down to a clock time, and the AI is told to prefer it for "timer".
    override val description = "Set a countdown timer that shows on the app's Timer screen and alerts the user when it ends. " +
        "Use it whenever the user says 'timer': for a length ('a 10 minute timer', 'timer for the pasta': seconds) and for a " +
        "clock time ('a timer until 5pm', 'set a timer to call Mom at 17:00': hour, minute, day_offset and a label like 'call Mom'). " +
        "Use kind 'reminder' only when the user says 'remind me' and doesn't ask for a timer."
    override val parameters = NativeTools.schema(
        emptyList(),
        "seconds" to ("integer" to "Length in seconds, for 'a 10 minute timer'. Leave out when counting down to a clock time."),
        NativeTools.timeProps[0], NativeTools.timeProps[1], NativeTools.timeProps[2],
        "label" to ("string" to "Optional label, e.g. 'pasta', 'break' or 'call Mom'"),
    )

    override suspend fun execute(args: JSONObject): String {
        val label = args.optString("label").takeIf { it.isNotBlank() }?.take(40)
        val seconds = if (NativeTools.int(args, "hour") != null) {
            NativeTools.timeArgsProblem(args)?.let { return it }
            val at = NativeTools.resolveDate(args) ?: return "I couldn't work out that time. Ask the user again."
            ((at - System.currentTimeMillis() + 999) / 1000).toInt()
        } else NativeTools.int(args, "minutes_from_now")?.let { it * 60 } ?: NativeTools.int(args, "seconds") ?: 0
        return Alerts.startTimer(NativeTools.context, seconds, label)
    }
}

object PomodoroTool : NativeTool {
    override val name = "start_pomodoro"
    override val description = "Start a Pomodoro focus session: a work block then a break, each ending with an alert. Defaults: 25 min work, 5 min break."
    override val parameters = NativeTools.schema(
        emptyList(),
        "work_minutes" to ("integer" to "Focus block length in minutes (default 25)"),
        "break_minutes" to ("integer" to "Break length in minutes (default 5)"),
    )

    override suspend fun execute(args: JSONObject): String {
        val work = (NativeTools.int(args, "work_minutes") ?: 25).coerceIn(1, 120)
        val brk = (NativeTools.int(args, "break_minutes") ?: 5).coerceIn(1, 60)
        val ctx = NativeTools.context
        if (!Alerts.notificationsAllowed(ctx)) return "I couldn't start the Pomodoro because notifications are off. Allow them in Settings."
        val now = System.currentTimeMillis()
        Alerts.schedule(ctx, now + work * 60_000L, "Focus done", "Take a $brk-minute break.", AlertStore.POMODORO, work * 60)
        Alerts.schedule(ctx, now + (work + brk) * 60_000L, "Break over", "Back to focus.", AlertStore.POMODORO, brk * 60)
        val off = if (AlertSwitches.isOn(ctx, AlertStore.POMODORO)) "" else AlertSwitches.offNote(AlertStore.POMODORO)
        return "Pomodoro started: $work minutes focus, then a $brk-minute break.$off"
    }
}

/**
 * Android has no system Reminders app with a public API, so a timed reminder is an alert
 * notification at that time; one without a time is saved as a note tagged "reminder".
 */
object ReminderTool : NativeTool {
    override val name = "create_reminder"
    override val description = "Create a reminder, optionally at a time (the phone shows an alert then). Use for 'remind me to call mom at 5pm', 'remind me to buy milk'."
    override val parameters = NativeTools.schema(
        listOf("title"),
        "title" to ("string" to "What to be reminded about"),
        *NativeTools.timeProps,
        "due_iso8601" to ("string" to "Absolute due date/time in ISO 8601. Last resort only."),
    )

    override suspend fun execute(args: JSONObject): String {
        val title = args.optString("title").trim()
        if (title.isEmpty()) return "What should I remind you about?"
        NativeTools.timeArgsProblem(args)?.let { return it }
        val due = NativeTools.resolveDate(args)
        due?.let { com.meta.wearable.dat.externalsampleapps.cameraaccess.util.InputChecks.whenProblem(it) }?.let { return it }
        if (due == null) {
            NoteStore.save(NoteStore.Note(content = "Reminder: $title", tags = listOf("reminder")))
            return "Saved to your notes as a reminder: $title. Give me a time if you want an alert."
        }
        val ctx = NativeTools.context
        if (!Alerts.notificationsAllowed(ctx)) return "Notifications are off for Ubuntu Vision, so I can't alert you. Allow them in Settings."
        Alerts.schedule(ctx, due, "Reminder", title)
        val off = if (AlertSwitches.isOn(ctx, AlertStore.REMINDER)) "" else AlertSwitches.offNote(AlertStore.REMINDER)
        return "Reminder set: $title, ${NativeTools.friendly(due)}.$off"
    }
}

object CalendarTool : NativeTool {
    override val name = "calendar"
    override val description = "Read or add calendar events. action 'today' lists today's events, 'upcoming' lists the next 7 days, 'add' creates an event (needs title and a start time)."
    override val parameters = NativeTools.schema(
        listOf("action"),
        "action" to ("string" to "today, upcoming, or add"),
        "title" to ("string" to "Event title (for add)"),
        *NativeTools.timeProps,
        "start_iso8601" to ("string" to "For add: an absolute start time in ISO 8601. Last resort only."),
        "duration_minutes" to ("integer" to "Length in minutes (for add, default 30)"),
    )

    override suspend fun execute(args: JSONObject): String = withContext(Dispatchers.IO) {
        val ctx = NativeTools.context
        val action = args.optString("action", "today").lowercase()
        if (action == "add") {
            if (!NativeTools.granted(Manifest.permission.WRITE_CALENDAR)) return@withContext "I need calendar access. Open Ubuntu Vision Settings and tap Allow phone tools."
            val title = args.optString("title").trim()
            if (title.isEmpty()) return@withContext "What should I call the event?"
            NativeTools.timeArgsProblem(args)?.let { return@withContext it }
            val start = NativeTools.resolveDate(args) ?: return@withContext "When should the event start?"
            com.meta.wearable.dat.externalsampleapps.cameraaccess.util.InputChecks.whenProblem(start)?.let { return@withContext it }
            val (calId, calName) = writableCalendar(ctx) ?: return@withContext "I couldn't find a calendar I can add to. Check that a Google or Samsung calendar is set up on your phone."
            com.meta.wearable.dat.externalsampleapps.cameraaccess.util.InputChecks.durationMinutesProblem(NativeTools.int(args, "duration_minutes"))?.let { return@withContext it }
            val minutes = NativeTools.int(args, "duration_minutes") ?: 30
            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calId)
                put(CalendarContract.Events.TITLE, title)
                put(CalendarContract.Events.DTSTART, start)
                put(CalendarContract.Events.DTEND, start + minutes * 60_000L)
                put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            }
            val added = ctx.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
                ?: return@withContext "The calendar didn't accept the event."
            added.lastPathSegment?.toLongOrNull()?.let { AppEvents.remember(ctx, it) }
            return@withContext "Added \"$title\" ${NativeTools.friendly(start)} to $calName."
        }

        if (!NativeTools.granted(Manifest.permission.READ_CALENDAR)) return@withContext "I need calendar access. Open Ubuntu Vision Settings and tap Allow phone tools."
        val now = System.currentTimeMillis()
        val end = if (action == "upcoming") now + 7L * 86_400_000L
            else Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59) }.timeInMillis
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            android.content.ContentUris.appendId(it, now)
            android.content.ContentUris.appendId(it, end)
        }.build()
        val events = mutableListOf<String>()
        ctx.contentResolver.query(
            uri,
            arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.ALL_DAY),
            null, null, "${CalendarContract.Instances.BEGIN} ASC",
        )?.use { c ->
            while (c.moveToNext() && events.size < 10) {
                val t = c.getString(0) ?: "(no title)"
                val begin = c.getLong(1)
                events += if (c.getInt(2) == 1) "$t (all day)" else "$t ${NativeTools.friendly(begin)}"
            }
        }
        if (events.isEmpty()) return@withContext if (action == "upcoming") "Nothing on your calendar in the next 7 days." else "Nothing else on your calendar today."
        "${events.size} event${if (events.size == 1) "" else "s"}: ${events.joinToString("; ")}."
    }

    private fun writableCalendar(ctx: Context): Pair<Long, String>? {
        ctx.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf(CalendarContract.Calendars._ID, CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, CalendarContract.Calendars.IS_PRIMARY),
            "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ${CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR} AND ${CalendarContract.Calendars.VISIBLE} = 1",
            null, null,
        )?.use { c ->
            var first: Pair<Long, String>? = null
            while (c.moveToNext()) {
                val entry = c.getLong(0) to (c.getString(1) ?: "your calendar")
                if (c.getInt(2) == 1) return entry
                if (first == null) first = entry
            }
            return first
        }
        return null
    }
}

object NoteTool : NativeTool {
    override val name = "note"
    override val description = "Save, search, list, or delete quick notes. Notes are auto-tagged with the current place and time. Actions: 'save' (needs content), 'search' (needs query), 'list', 'delete' (needs query)."
    override val parameters = NativeTools.schema(
        listOf("action"),
        "action" to ("string" to "save, search, list, or delete"),
        "content" to ("string" to "The note text (for save)"),
        "tags" to ("string" to "Comma-separated tags (for save, optional)"),
        "query" to ("string" to "Keyword (for search/delete)"),
    )

    override suspend fun execute(args: JSONObject): String = withContext(Dispatchers.IO) {
        when (args.optString("action", "list").lowercase()) {
            "save", "note", "remember" -> {
                val content = args.optString("content").trim()
                if (content.isEmpty()) return@withContext "What should I note down?"
                val tags = args.optString("tags").split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
                val place = currentPlace()
                NoteStore.save(NoteStore.Note(content = content, tags = tags, place = place))
                buildString {
                    append("Noted")
                    place?.let { append(" at $it") }
                    if (tags.isNotEmpty()) append(" (tagged: ${tags.joinToString(", ")})")
                    append(".")
                }
            }
            "search", "find" -> {
                val q = args.optString("query").lowercase().trim()
                if (q.isEmpty()) return@withContext "What should I search your notes for?"
                val results = NoteStore.search(q)
                if (results.isEmpty()) return@withContext "No notes match '$q'."
                val top = results.take(3).joinToString("\n---\n") { it.full() }
                val more = if (results.size > 3) "\n(plus ${results.size - 3} more.)" else ""
                "Found ${results.size} note${if (results.size == 1) "" else "s"}:\n$top$more"
            }
            "list", "recent" -> {
                val notes = NoteStore.recent(5)
                if (notes.isEmpty()) "No notes saved yet." else "${notes.size} recent: " + notes.joinToString("; ") { it.short() }
            }
            "delete" -> {
                val q = args.optString("query").ifBlank { args.optString("content") }.lowercase().trim()
                if (q.isEmpty()) return@withContext "Which note? Give me a keyword."
                val n = NoteStore.deleteMatching(q)
                if (n > 0) "Deleted $n note${if (n == 1) "" else "s"}." else "No notes match '$q'."
            }
            else -> "Use save, search, list, or delete."
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun currentPlace(): String? {
        val ctx = NativeTools.context
        if (!NativeTools.granted(Manifest.permission.ACCESS_COARSE_LOCATION)) return null
        return try {
            val lm = ctx.getSystemService(LocationManager::class.java)
            val loc = lm.getProviders(true).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
                .maxByOrNull { it.time } ?: return null
            if (!Geocoder.isPresent()) return null
            val a = Geocoder(ctx, Locale.getDefault()).getFromLocation(loc.latitude, loc.longitude, 1)?.firstOrNull() ?: return null
            listOfNotNull(a.featureName?.takeIf { it != a.subThoroughfare }, a.thoroughfare, a.locality ?: a.subAdminArea)
                .distinct().take(2).joinToString(", ").ifBlank { null }
        } catch (e: Exception) { null }
    }
}

object ClipboardTool : NativeTool {
    override val name = "copy_to_clipboard"
    override val description = "Copy text to the phone's clipboard so the user can paste it elsewhere."
    override val parameters = NativeTools.schema(listOf("text"), "text" to ("string" to "The text to copy"))

    override suspend fun execute(args: JSONObject): String {
        val text = args.optString("text")
        if (text.isBlank()) return "What should I copy?"
        Handler(Looper.getMainLooper()).post {
            NativeTools.context.getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText("Ubuntu Vision", text))
        }
        return "Copied to your clipboard."
    }
}

// ---------------- Note storage ----------------

object NoteStore {
    data class Note(
        val id: String = UUID.randomUUID().toString(),
        val content: String,
        val tags: List<String> = emptyList(),
        val place: String? = null,
        val createdAt: Long = System.currentTimeMillis(),
    ) {
        private fun ago(): String {
            val s = (System.currentTimeMillis() - createdAt) / 1000
            return when { s < 60 -> "${s}s"; s < 3600 -> "${s / 60}m"; s < 86400 -> "${s / 3600}h"; else -> "${s / 86400}d" }
        }
        fun short() = content.take(50) + (place?.let { " (at $it)" } ?: "") + " - ${ago()} ago"
        fun full() = content + (place?.let { " - at $it" } ?: "") + " (${ago()} ago)"
    }

    private val gson = Gson()
    private val lock = Any()
    private val file get() = File(NativeTools.context.filesDir, "notes.json")

    fun all(): List<Note> = synchronized(lock) {
        if (!file.exists()) return emptyList()
        runCatching { gson.fromJson<List<Note>>(file.readText(), object : TypeToken<List<Note>>() {}.type) }.getOrNull() ?: emptyList()
    }

    fun save(note: Note) = synchronized(lock) { persist(all() + note) }
    fun recent(n: Int) = all().sortedByDescending { it.createdAt }.take(n)
    fun search(q: String) = all().filter {
        it.content.lowercase().contains(q) || it.tags.any { t -> t.contains(q) } || (it.place?.lowercase()?.contains(q) ?: false)
    }.sortedByDescending { it.createdAt }

    fun deleteMatching(q: String): Int = synchronized(lock) {
        val notes = all()
        val kept = notes.filterNot { it.content.lowercase().contains(q) || it.tags.contains(q) }
        persist(kept)
        notes.size - kept.size
    }

    fun delete(id: String) = synchronized(lock) { persist(all().filterNot { it.id == id }) }

    private fun persist(notes: List<Note>) {
        runCatching { file.writeText(gson.toJson(notes)) }
    }
}
