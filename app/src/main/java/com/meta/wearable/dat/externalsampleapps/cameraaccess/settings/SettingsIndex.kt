package com.meta.wearable.dat.externalsampleapps.cameraaccess.settings

/**
 * Everything you can change in Settings, for the search box on the Settings menu (owner, 28 Nov: "add search to find
 * settings easily"). Each entry says where it lives: a page ("ai", "voice", "access", "tools", "privacy"), the
 * collapsible section to open on that page, or a screen of its own ([opens]). Pure Kotlin, unit-tested.
 *
 * When you add a setting to SettingsScreen, add it here too (SettingsIndexTest checks the pages and sections exist).
 */
object SettingsIndex {
    data class Entry(
        val title: String,
        /** Breadcrumb shown under the title, e.g. "AI & voice › Gemini". Pages: ai, voice, access, tools, privacy, data. */
        val where: String,
        val page: String? = null,
        val section: String? = null,
        /** A screen of its own instead of a page: "history", "activity", "memory", "meetings", "photos", "documents", "commands", "dailySummary", "welcomeTour", "trolley". */
        val opens: String? = null,
        val keywords: String = "",
    )

    private const val AI = "AI & voice"
    private const val ACCESS = "Accessibility & display"
    private const val TOOLS = "Phone tools & alerts"
    private const val PRIVACY = "Safety & privacy"
    private const val MORE = "Settings"
    private const val DATA = "Offline & data"

    val entries: List<Entry> = listOf(
        // ---- AI & voice ----
        Entry("AI backend", "$AI › AI backend", "ai", "AI backend", keywords = "gemini live openclaw openai chatgpt gpt claude anthropic offline brain gemma model which ai"),
        Entry("Gemini API key", "$AI › Gemini", "ai", "Gemini", keywords = "key google aistudio system prompt advanced"),
        Entry("Web search (Gemini)", "$AI › Gemini", "ai", "Gemini", keywords = "google search internet news prices opening hours sources grounding"),
        Entry("Grocery trolley", MORE, opens = "trolley", keywords = "shopping groceries total budget rand price scan till change"),
        Entry("Replay the welcome tour", MORE, opens = "welcomeTour", keywords = "welcome tour walkthrough introduction start again help getting started onboarding"),
        Entry("Your instructions", AI, "ai", keywords = "custom instructions prompt my name shorter answers language low vision how to talk"),
        Entry("Gemini's voice", "$AI › Gemini", "ai", "Gemini", keywords = "puck charon kore fenrir aoede leda orus zephyr voice gemini live"),
        Entry("OpenClaw gateway", "$AI › OpenClaw gateway", "ai", "OpenClaw gateway", keywords = "host port token hook messages smart home lists proactive notifications"),
        Entry("OpenAI key and model", "$AI › OpenAI", "ai", "OpenAI", keywords = "chatgpt gpt key base url server compatible"),
        Entry("Claude key and model", "$AI › Claude", "ai", "Claude", keywords = "anthropic key sonnet opus haiku"),
        Entry("Web search", AI, "ai", keywords = "tavily duckduckgo internet news prices live results search key"),
        Entry("Wake word", "$AI › Voice", "ai", "Voice", keywords = "ok vision hey hands-free listen follow-up wake"),
        Entry("Offline brain", "$AI › Offline brain", "ai", "Offline brain", keywords = "gemma offline no signal no internet download model save memory answer offline fallback airplane"),
        Entry("Assistant voice", "$AI › Assistant voice", "voice", keywords = "sarah adam michael natural voice kokoro phone voice speed reading aloud voice pack download sample"),
        // ---- Accessibility & display ----
        Entry("Text size", "$ACCESS › Text", "access", keywords = "font bigger larger smaller zoom read"),
        Entry("Line and letter spacing", "$ACCESS › Text", "access", keywords = "spacing dyslexia readable"),
        Entry("One-tap profiles", "$ACCESS › Profiles", "access", keywords = "low vision blind seizure safe focus easy reading older adults elderly"),
        Entry("Contrast, mono and motion", "$ACCESS › Colour and motion", "access", keywords = "dark contrast light contrast high contrast greyscale grayscale mono stop motion animation show focus mute tones"),
        Entry("Live captions, tones and vibration", "$ACCESS › Captions & cues", "access", "Captions & cues", keywords = "subtitles captions sounds beep earcons haptics vibrate"),
        Entry("Theme and colours", "$ACCESS › Appearance", "access", "Appearance", keywords = "dark mode light mode theme colour color accent appearance"),
        Entry("Assistive mode", ACCESS, "access", keywords = "blind low vision hazards clock directions glance checks"),
        // ---- Phone tools & alerts ----
        Entry("Permissions", "$TOOLS › Permissions", "tools", keywords = "allow turn off revoke notifications calendar alarms location sms access"),
        Entry("Timer and reminder alerts", "$TOOLS › Alerts", "tools", keywords = "timer pomodoro reminder location reminder ring speak out loud alert switch weather warnings rain storm heat cold"),
        Entry("Read notifications aloud", "$TOOLS › Notifications", "tools", keywords = "notifications whatsapp messages read aloud apps"),
        Entry("Location reminders", "$TOOLS › Location reminders", "tools", "Location reminders", keywords = "place arrive when I get to geofence"),
        Entry("Daily summary", "$TOOLS › Daily summary", opens = "dailySummary", keywords = "briefing brief me morning weather calendar markets news what's on today"),
        // ---- Safety & privacy ----
        Entry("App lock", "$PRIVACY › App lock", "privacy", "App lock", keywords = "fingerprint face pin biometric lock private screens password"),
        Entry("Emergency contact", "$PRIVACY › Emergency contact", "privacy", "Emergency contact", keywords = "sos help emergency share my trip sms text number contact"),
        Entry("SOS recordings", "$PRIVACY › SOS recordings", "privacy", "SOS recordings", keywords = "sos audio clips recordings"),
        Entry("Known faces", "$PRIVACY › Known faces", "privacy", "Known faces", keywords = "faces people recognise who is this forget"),
        Entry("Camera", "$PRIVACY › Camera", "privacy", "Camera", keywords = "video send video blur faces remember where things are keys obs browser share view"),
        // ---- Offline & data ----
        Entry("Data saver", DATA, "data", keywords = "mobile data wifi wi-fi save data always never video quality cheaper"),
        Entry("Downloads and offline packs", DATA, "data", keywords = "download remove offline pack natural voices kokoro translator nllb translation offline brain gemma storage space load-shedding no signal"),
        Entry("Back up or restore my data", "$PRIVACY › Back up my data", "privacy", "Back up my data", keywords = "backup export restore passphrase file move phone"),
        Entry("Delete all my data", "$PRIVACY › Delete all my data", "privacy", "Delete all my data", keywords = "wipe erase reset remove everything privacy popia"),
        // ---- Screens of their own (from the Settings menu) ----
        Entry("What can I say?", MORE, opens = "commands", keywords = "commands voice help examples"),
        Entry("Conversation history", MORE, opens = "history", keywords = "past conversations chats transcript"),
        Entry("What Ubuntu Vision did", MORE, opens = "activity", keywords = "activity log actions tools history audit"),
        Entry("Memory", MORE, opens = "memory", keywords = "remembers memories forget facts about me"),
        Entry("Meetings", MORE, opens = "meetings", keywords = "meeting notes summaries recordings minutes"),
        Entry("Photos", MORE, opens = "photos", keywords = "pictures gallery photo button"),
        Entry("Your documents", MORE, opens = "documents", keywords = "pdf manuals recipes guides files"),
    )

    /**
     * Entries matching every word of [query] (title, where or keywords), best first: title starts with the query, then
     * title contains it, then the rest. Blank query → nothing.
     */
    fun search(query: String): List<Entry> {
        val words = query.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val q = words.joinToString(" ")
        return entries.filter { e ->
            // Match from the start of a word: "lock" finds App lock, not "clock directions".
            val tokens = "${e.title} ${e.where} ${e.keywords}".lowercase().split(Regex("[^\\p{L}\\p{N}]+"))
            words.all { w -> tokens.any { it.startsWith(w) } }
        }.sortedBy { e ->
            val t = e.title.lowercase()
            when {
                t.startsWith(q) -> 0
                t.contains(q) -> 1
                else -> 2
            }
        }
    }
}
