package com.meta.wearable.dat.externalsampleapps.cameraaccess.offline

/**
 * Which phone tools the offline brain may call, and their short descriptions (plain helpers, unit-tested).
 *
 * Kept small on purpose: every description is read before each first word and counts against Gemma's
 * 2,048-token context, so only the simple on-phone tools are offered: timers and reminders, notes and memories,
 * and reading the calendar. Each call still goes through [NativeTools.execute], so the safety guards and the
 * "What Ubuntu Vision did" log apply exactly as for the cloud AIs.
 */
object OfflineTools {
    const val TIMER = "timer_or_reminder"
    const val NOTES = "notes"
    const val CALENDAR = "calendar"
    val NAMES = listOf(TIMER, NOTES, CALENDAR)

    private val TIMER_KINDS = setOf("timer", "pomodoro", "reminder")
    private val NOTE_ACTIONS = setOf("save", "search", "list")
    private val MEMORY_ACTIONS = setOf("remember", "recall", "list")
    private val CALENDAR_ACTIONS = setOf("today", "upcoming")

    /**
     * Null when the call is allowed offline, else what to tell the model. Offline, the calendar is read only,
     * nothing is deleted or forgotten (a small model mishearing "delete" costs too much), and place reminders
     * (which need location) are left to the cloud AIs.
     */
    fun blockReason(name: String, kind: String?, action: String?): String? {
        val k = kind?.trim()?.lowercase().orEmpty()
        val a = action?.trim()?.lowercase().orEmpty()
        return when (name) {
            TIMER -> if (k.isEmpty() || k in TIMER_KINDS) null
                else "Offline I can only set timers, focus sessions and reminders at a time."
            NOTES -> when {
                k == "memory" -> if (a.isEmpty() || a in MEMORY_ACTIONS) null
                    else "Offline I can remember and recall things, but not forget them. Ask again when you're online."
                a.isEmpty() || a in NOTE_ACTIONS -> null
                else -> "Offline I can save, search and list notes, but not delete them. Use the Notes screen."
            }
            CALENDAR -> if (a in CALENDAR_ACTIONS) null
                else "Offline I can only read the calendar (today or upcoming). Ask again when you're online to add an event."
            else -> "That tool isn't available offline."
        }
    }

    private const val TIME = """"hour":{"type":"integer","description":"Clock time hour, 0-23, for '6pm' or '9:30am'"},""" +
        """"minute":{"type":"integer","description":"Minute 0-59, with hour"},""" +
        """"day_offset":{"type":"integer","description":"With hour: 0 today, 1 tomorrow"},""" +
        """"minutes_from_now":{"type":"integer","description":"Only for 'in N minutes'"}"""

    /** OpenAPI-style function descriptions (name, description, parameters), one JSON string per tool. */
    val DESCRIPTIONS: Map<String, String> = linkedMapOf(
        TIMER to """{"name":"$TIMER","description":"Set a countdown timer, a focus session, or a reminder at a time.",""" +
            """"parameters":{"type":"object","properties":{""" +
            """"kind":{"type":"string","enum":["timer","pomodoro","reminder"],"description":"timer for any timer; pomodoro for a focus session; reminder for 'remind me'"},""" +
            """"seconds":{"type":"integer","description":"Timer length in seconds"},""" +
            """"label":{"type":"string","description":"Timer label, e.g. pasta"},""" +
            """"title":{"type":"string","description":"What to be reminded about"},""" +
            TIME + """},"required":["kind"]}}""",
        NOTES to """{"name":"$NOTES","description":"The user's notes and memories, kept on the phone.",""" +
            """"parameters":{"type":"object","properties":{""" +
            """"kind":{"type":"string","enum":["note","memory"],"description":"note for quick notes; memory when the user says remember, or asks what you remember"},""" +
            """"action":{"type":"string","description":"note: save, search or list. memory: remember, recall or list"},""" +
            """"content":{"type":"string","description":"The note text, for save"},""" +
            """"text":{"type":"string","description":"The fact as a short sentence, for remember"},""" +
            """"key":{"type":"string","description":"Short stable key for a memory, e.g. parking_spot"},""" +
            """"query":{"type":"string","description":"Words to look for, for search or recall"}""" +
            """},"required":["kind","action"]}}""",
        CALENDAR to """{"name":"$CALENDAR","description":"Read the user's calendar.",""" +
            """"parameters":{"type":"object","properties":{""" +
            """"action":{"type":"string","enum":["today","upcoming"],"description":"today, or upcoming for the next 7 days"}""" +
            """},"required":["action"]}}""",
    )

    /** What the talk screen shows while a tool runs. */
    fun status(name: String): String = when (name) {
        TIMER -> "Setting it up"
        NOTES -> "Checking your notes"
        CALENDAR -> "Reading your calendar"
        else -> "Working on it"
    }

    /** The line the system prompt gets when tools are on. */
    const val PROMPT_LINE = "You can set timers and reminders, save and find notes and memories, and read the calendar with your tools. " +
        "For a clock time pass hour and minute; use minutes_from_now only for 'in N minutes'. After a tool runs, say what you did in one sentence."
}
