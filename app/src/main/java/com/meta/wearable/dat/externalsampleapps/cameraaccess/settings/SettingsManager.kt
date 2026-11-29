package com.meta.wearable.dat.externalsampleapps.cameraaccess.settings

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.meta.wearable.dat.externalsampleapps.cameraaccess.Secrets
import com.meta.wearable.dat.externalsampleapps.cameraaccess.security.KeystoreKey
import com.meta.wearable.dat.externalsampleapps.cameraaccess.security.SecretBox
import com.meta.wearable.dat.externalsampleapps.cameraaccess.security.SecretStore

object SettingsManager {
    const val PREFS_NAME = "openvision_settings"

    private lateinit var prefs: SharedPreferences

    /** Secrets.kt placeholders ("YOUR_...") count as empty, so Settings fields start blank. */
    private fun real(value: String) = if (value.contains("YOUR_")) "" else value

    /** API keys and tokens: encrypted with an Android Keystore key (see security/SecretStore). */
    private lateinit var secrets: SecretStore

    /** Preference names that hold API keys or tokens. Grok and Hermes are gone but their old keys are encrypted too. */
    private val SECRET_NAMES = listOf(
        "geminiAPIKey", "claudeAPIKey", "openAIAPIKey", "tavilyAPIKey", "openClawHookToken", "openClawGatewayToken",
    )
    private val LEGACY_SECRET_NAMES = listOf("grokAPIKey", "hermesAPIKey")

    /** Every preference name that holds (or held) a key or token: never in a backup unless the owner asks. */
    val ALL_SECRET_NAMES: List<String> get() = SECRET_NAMES + LEGACY_SECRET_NAMES

    /** "Back up my data" with "Include my API keys": the keys and tokens that are set, decrypted. */
    fun keysForBackup(): Map<String, String> =
        SECRET_NAMES.mapNotNull { n -> secret(n)?.takeIf { it.isNotBlank() }?.let { n to it } }.toMap()

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!::secrets.isInitialized) {
            secrets = SecretStore(prefs, SecretBox(KeystoreKey::get)) { Log.w("SettingsManager", it) }
        }
        // Older versions kept the keys in plain text: encrypt them, then delete the plain copies. Safe to repeat.
        runCatching { secrets.migrate(SECRET_NAMES + LEGACY_SECRET_NAMES) }
            .onFailure { Log.w("SettingsManager", "Key migration skipped: ${it.javaClass.simpleName}") }
    }

    /** True when a saved key couldn't be decrypted on this phone (Settings asks for it again). */
    fun isKeyUnreadable(name: String) = secrets.isUnreadable(name)

    private fun secret(name: String): String? = secrets.get(name)
    private fun setSecret(name: String, value: String) = secrets.set(name, value)

    var geminiAPIKey: String
        get() = secret("geminiAPIKey") ?: real(Secrets.geminiAPIKey)
        set(value) = setSecret("geminiAPIKey", value)

    /** Custom prompt if the user set one; otherwise the default for the chosen backend. */
    var geminiSystemPrompt: String
        get() = prefs.getString("geminiSystemPrompt", null) ?: defaultPromptForBackend
        set(value) {
            if (value.isBlank() || value == DEFAULT_SYSTEM_PROMPT.trim() || value == GEMINI_ONLY_SYSTEM_PROMPT.trim()) {
                prefs.edit().remove("geminiSystemPrompt").apply()
            } else {
                prefs.edit().putString("geminiSystemPrompt", value).apply()
            }
        }

    val defaultPromptForBackend: String
        get() = if (useOpenClaw) DEFAULT_SYSTEM_PROMPT else GEMINI_ONLY_SYSTEM_PROMPT

    // --- Ubuntu Vision additions ---

    /** "gemini_live" = voice + vision only; "openclaw" = Gemini Live + OpenClaw tools. */
    var aiBackend: String
        // Grok and Hermes were removed: a saved choice of either falls back to Gemini Live.
        get() = (prefs.getString("aiBackend", null) ?: BACKEND_GEMINI_LIVE).let { if (it == "grok" || it == "hermes") BACKEND_GEMINI_LIVE else it }
        set(value) = prefs.edit().putString("aiBackend", value).apply()

    val useOpenClaw: Boolean
        get() = aiBackend == BACKEND_OPENCLAW

    var geminiVoice: String
        get() = prefs.getString("geminiVoice", null) ?: "Puck"
        set(value) = prefs.edit().putString("geminiVoice", value).apply()

    /** Gemini Live searches the web with Google (its built-in search tool, on the Gemini key). On unless switched off. */
    var geminiWebSearch: Boolean
        get() = prefs.getBoolean("geminiWebSearch", true)
        set(value) = prefs.edit().putBoolean("geminiWebSearch", value).apply()

    const val BACKEND_GEMINI_LIVE = "gemini_live"
    const val BACKEND_OPENCLAW = "openclaw"
    const val BACKEND_OPENAI = "openai"
    const val BACKEND_CLAUDE = "claude"
    /** Gemma 4 on the phone (offline/OfflineBrain): no internet, no key. */
    const val BACKEND_OFFLINE = "offline"

    /** OpenAI / Claude / offline: turn-based, using phone speech recognition + text-to-speech. */
    val isChatBackend: Boolean
        get() = aiBackend == BACKEND_OPENAI || aiBackend == BACKEND_CLAUDE || aiBackend == BACKEND_OFFLINE

    /** Offline brain on the CPU only: slower first word, but 0.7 GB less memory than the GPU. */
    var offlineSaveMemory: Boolean
        get() = prefs.getBoolean("offlineSaveMemory", false)
        set(value) = prefs.edit().putBoolean("offlineSaveMemory", value).apply()

    /** With a cloud AI chosen: answer short questions with the offline brain when there's no signal or the cloud is busy. */
    var offlineFallback: Boolean
        get() = prefs.getBoolean("offlineFallback", true)
        set(value) = prefs.edit().putBoolean("offlineFallback", value).apply()

    /** Anthropic API key and model for the Claude backend. */
    var claudeAPIKey: String
        get() = secret("claudeAPIKey") ?: ""
        set(value) = setSecret("claudeAPIKey", value)

    var claudeModel: String
        get() = prefs.getString("claudeModel", null)?.ifBlank { null } ?: "claude-opus-5-5"
        set(value) = prefs.edit().putString("claudeModel", value).apply()

    // --- Phase 2: cloud chat backends + web search ---

    var openAIAPIKey: String
        get() = secret("openAIAPIKey") ?: ""
        set(value) = setSecret("openAIAPIKey", value)

    /** Any OpenAI-compatible server works here (OpenRouter, Groq, a local server...). */
    var openAIBaseURL: String
        get() = prefs.getString("openAIBaseURL", null)?.ifBlank { null } ?: "https://api.openai.com/v1"
        set(value) = prefs.edit().putString("openAIBaseURL", value).apply()

    var openAIModel: String
        get() = prefs.getString("openAIModel", null)?.ifBlank { null } ?: "gpt-4o-mini"
        set(value) = prefs.edit().putString("openAIModel", value).apply()

    /** Optional: better live results for web search (https://app.tavily.com). Blank = DuckDuckGo. */
    var tavilyAPIKey: String
        get() = secret("tavilyAPIKey") ?: ""
        set(value) = setSecret("tavilyAPIKey", value)

    /** Shows the debug (mock device) button. Off by default. Backed by Compose state, so the button appears or
     *  disappears the moment the switch is flipped (it used to wait until Settings was left and the screen redrawn). */
    private val developerModeState by lazy { androidx.compose.runtime.mutableStateOf(prefs.getBoolean("developerMode", false)) }
    var developerMode: Boolean
        get() = developerModeState.value
        set(value) { developerModeState.value = value; prefs.edit().putBoolean("developerMode", value).apply() }

    /** Long-term memory on/off, and whether facts are picked up from conversations automatically. */
    var memoryEnabled: Boolean
        get() = prefs.getBoolean("memoryEnabled", true)
        set(value) = prefs.edit().putBoolean("memoryEnabled", value).apply()

    var memoryAutoLearn: Boolean
        get() = prefs.getBoolean("memoryAutoLearn", true)
        set(value) = prefs.edit().putBoolean("memoryAutoLearn", value).apply()

    /** SOS: emergency contact (name + number). */
    var emergencyContactName: String
        get() = prefs.getString("emergencyContactName", null) ?: ""
        set(value) = prefs.edit().putString("emergencyContactName", value).apply()

    var emergencyContactNumber: String
        get() = prefs.getString("emergencyContactNumber", null) ?: ""
        set(value) = prefs.edit().putString("emergencyContactNumber", value).apply()

    /** Read notifications aloud (allowed apps only), and whether only while the camera screen is open. */
    var readNotifications: Boolean
        get() = prefs.getBoolean("readNotifications", false)
        set(value) = prefs.edit().putBoolean("readNotifications", value).apply()

    var readNotificationsOnlyWhenOpen: Boolean
        get() = prefs.getBoolean("readNotificationsOnlyWhenOpen", true)
        set(value) = prefs.edit().putBoolean("readNotificationsOnlyWhenOpen", value).apply()

    /** App lock (security/AppLock): fingerprint, face or phone PIN on launch and after a minute away. Off by default. */
    var appLock: Boolean
        get() = prefs.getBoolean("appLock", false)
        set(value) = prefs.edit().putBoolean("appLock", value).apply()

    /**
     * "Also lock private screens" (security/PrivateLock): the fingerprint check before keys, known faces, memories,
     * SOS recordings, documents and conversation history. Until the owner sets it, it follows [appLock].
     */
    var lockPrivateScreens: Boolean
        get() = com.meta.wearable.dat.externalsampleapps.cameraaccess.security.PrivateLock.isOn(
            stored = if (prefs.contains("lockPrivateScreens")) prefs.getBoolean("lockPrivateScreens", false) else null,
            appLock = appLock,
        )
        set(value) = prefs.edit().putBoolean("lockPrivateScreens", value).apply()

    /**
     * Called when the app lock is switched either way: an unset "lock private screens" becomes on, so turning the app
     * lock on brings it with it, and turning the app lock off doesn't quietly open the private screens too.
     */
    fun settleLockPrivateScreens() {
        if (!prefs.contains("lockPrivateScreens")) lockPrivateScreens = true
    }

    /** Which Settings sections are expanded (remembered between visits). */
    fun isSectionOpen(title: String, default: Boolean) = prefs.getBoolean("sectionOpen:$title", default)
    fun setSectionOpen(title: String, open: Boolean) = prefs.edit().putBoolean("sectionOpen:$title", open).apply()

    // --- Phase 3: wake word ---

    /** Chat backends: only act on speech that starts with the wake word (plus follow-ups). */
    var wakeWordEnabled: Boolean
        get() = prefs.getBoolean("wakeWordEnabled", true)
        set(value) = prefs.edit().putBoolean("wakeWordEnabled", value).apply()

    var wakeWord: String
        get() = prefs.getString("wakeWord", null)?.ifBlank { null } ?: "Ok Vision"
        set(value) = prefs.edit().putString("wakeWord", value).apply()

    /** Extra instructions added to the OpenAI / Claude prompt. */
    /** Appearance: "system", "light" or "dark". */
    var themeMode: String
        get() = prefs.getString("themeMode", null) ?: "system"
        set(value) = prefs.edit().putString("themeMode", value).apply()


    /** Accent colour id (see ACCENTS in UbuntuVisionTheme.kt); "teal" = Ubuntu Vision's own. */
    var accentColor: String
        get() = prefs.getString("accentColor", null) ?: "teal"
        set(value) = prefs.edit().putString("accentColor", value).apply()

    /** Show live captions (what you and the assistant say) over the camera view. */
    var captionsEnabled: Boolean
        get() = prefs.getBoolean("captionsEnabled", true)
        set(value) = prefs.edit().putBoolean("captionsEnabled", value).apply()

    /** Short tones when the assistant starts / stops / hears the wake word. */
    var earconsEnabled: Boolean
        get() = prefs.getBoolean("earconsEnabled", true)
        set(value) = prefs.edit().putBoolean("earconsEnabled", value).apply()

    /** Phone vibration for the same moments. */
    var hapticsEnabled: Boolean
        get() = prefs.getBoolean("hapticsEnabled", true)
        set(value) = prefs.edit().putBoolean("hapticsEnabled", value).apply()

    /** Data saver: Gemini Live video at one 512 px frame every 3 s; chat photos stay on-demand. */
    /** The welcome screen shows until the user connects glasses or chooses the phone camera. */
    /** The one-time "Lock Ubuntu Vision with your fingerprint?" card on Home was answered (docs/SECURITY.md, item 3). */
    var appLockSuggestionDone: Boolean
        get() = prefs.getBoolean("appLockSuggestionDone", false)
        set(value) = prefs.edit().putBoolean("appLockSuggestionDone", value).apply()

    var welcomeSeen: Boolean
        get() = prefs.getBoolean("welcomeSeen", false)
        set(value) = prefs.edit().putBoolean("welcomeSeen", value).apply()

    /** Who speaks replies for OpenAI / Claude and one-off messages: natural (Kokoro) or the phone's voice. */
    var voiceMode: String
        get() = prefs.getString("voiceMode", null) ?: VOICE_NATURAL
        set(value) = prefs.edit().putString("voiceMode", value).apply()

    /** Natural voice: sarah, adam or michael. */
    var naturalVoice: String
        get() = prefs.getString("naturalVoice", null) ?: "sarah"
        set(value) = prefs.edit().putString("naturalVoice", value).apply()

    var voiceSpeed: Float
        get() = prefs.getFloat("voiceSpeed", 1.0f)
        set(value) = prefs.edit().putFloat("voiceSpeed", value.coerceIn(0.5f, 2f)).apply()

    const val VOICE_NATURAL = "natural"
    const val VOICE_PHONE = "phone"
    const val VOICE_GEMINI = "gemini"

    /** Timers and reminders are also said out loud when they go off (Timer screen toggle). */
    var alertsSpeak: Boolean
        get() = prefs.getBoolean("alertsSpeak", true)
        set(value) = prefs.edit().putBoolean("alertsSpeak", value).apply()

    /** Daily calorie goal for the Meals screen and the Home arc. */
    var calorieGoal: Int
        get() = prefs.getInt("calorieGoal", 2000)
        set(value) = prefs.edit().putInt("calorieGoal", value.coerceIn(800, 6000)).apply()

    /** What the daily summary includes and in which order (format: everyday/DailySummary.kt). */
    var dailySummaryItems: String
        get() = prefs.getString("dailySummaryItems", null) ?: ""
        set(value) = prefs.edit().putString("dailySummaryItems", value).apply()

    /** Pixelate faces in photos before sharing them (bystanders' privacy). On by default. */
    var blurFacesWhenSharing: Boolean
        get() = prefs.getBoolean("blurFacesWhenSharing", true)
        set(value) = prefs.edit().putBoolean("blurFacesWhenSharing", value).apply()

    /** Keep the last ~10 minutes of small camera pictures in memory so "where are my keys?" works. Off by default. */
    var rememberWhereThingsAre: Boolean
        get() = prefs.getBoolean("rememberWhereThingsAre", false)
        set(value) = prefs.edit().putBoolean("rememberWhereThingsAre", value).apply()

    /** Data saver switches itself on when the phone is on mobile data (default on). */
    var dataSaverOnMobile: Boolean
        get() = prefs.getBoolean("dataSaverOnMobile", true)
        set(value) = prefs.edit().putBoolean("dataSaverOnMobile", value).apply()

    /** Data saver in effect now: switched on, or automatically on mobile data. */
    val dataSaverNow: Boolean
        get() = com.meta.wearable.dat.externalsampleapps.cameraaccess.util.NetworkState.dataSaverActive(
            dataSaver, dataSaverOnMobile, com.meta.wearable.dat.externalsampleapps.cameraaccess.util.NetworkState.onMobileData)

    var dataSaver: Boolean
        get() = prefs.getBoolean("dataSaver", false)
        set(value) = prefs.edit().putBoolean("dataSaver", value).apply()

    /** Assistive mode for blind / low-vision users (spatial, hazard-first descriptions). */
    var assistiveMode: Boolean
        get() = prefs.getBoolean("assistiveMode", false)
        set(value) = prefs.edit().putBoolean("assistiveMode", value).apply()

    /** Automatic glance checks in Gemini Live, every N seconds (0 = off). */
    var assistiveGlanceSeconds: Int
        get() = prefs.getInt("assistiveGlanceSeconds", 0)
        set(value) = prefs.edit().putInt("assistiveGlanceSeconds", value).apply()

    // --- Accessibility page (Settings > Accessibility & display) ---

    /** Text size step: 0 Default, 1 110%, 2 125%, 3 150%, 4 175%. */
    var textSizeStep: Int
        get() = prefs.getInt("textSizeStep", 0).coerceIn(0, 4)
        set(value) = prefs.edit().putInt("textSizeStep", value.coerceIn(0, 4)).apply()

    /** Line spacing step: 0 Default … 3 widest. */
    var lineSpacingStep: Int
        get() = prefs.getInt("lineSpacingStep", 0).coerceIn(0, 3)
        set(value) = prefs.edit().putInt("lineSpacingStep", value.coerceIn(0, 3)).apply()

    /** Letter spacing step: 0 Default … 3 widest. */
    var letterSpacingStep: Int
        get() = prefs.getInt("letterSpacingStep", 0).coerceIn(0, 3)
        set(value) = prefs.edit().putInt("letterSpacingStep", value.coerceIn(0, 3)).apply()

    /** High contrast: "off", "dark" or "light" (overrides the light/dark theme choice while on). */
    var contrastMode: String
        get() = prefs.getString("contrastMode", null) ?: CONTRAST_OFF
        set(value) = prefs.edit().putString("contrastMode", value).apply()

    const val CONTRAST_OFF = "off"
    const val CONTRAST_DARK = "dark"
    const val CONTRAST_LIGHT = "light"

    /** Greyscale colours throughout the app. */
    var monoColours: Boolean
        get() = prefs.getBoolean("monoColours", false)
        set(value) = prefs.edit().putBoolean("monoColours", value).apply()

    /** Turn off decorative animations (pulsing orbs, transitions). */
    var stopMotion: Boolean
        get() = prefs.getBoolean("stopMotion", false)
        set(value) = prefs.edit().putBoolean("stopMotion", value).apply()

    /** Draw a thick outline around whatever has keyboard / switch-access focus. */
    var showFocus: Boolean
        get() = prefs.getBoolean("showFocus", false)
        set(value) = prefs.edit().putBoolean("showFocus", value).apply()

    /** Everything a little bigger, so buttons are easier to hit. */
    var largerButtons: Boolean
        get() = prefs.getBoolean("largerButtons", false)
        set(value) = prefs.edit().putBoolean("largerButtons", value).apply()

    /** Ask the assistant for short replies (Focus profile). */
    var shortReplies: Boolean
        get() = prefs.getBoolean("shortReplies", false)
        set(value) = prefs.edit().putBoolean("shortReplies", value).apply()

    /** Ask the assistant for plain, simple words (Easy reading profile). */
    var plainLanguage: Boolean
        get() = prefs.getBoolean("plainLanguage", false)
        set(value) = prefs.edit().putBoolean("plainLanguage", value).apply()

    /** One-tap profiles that are switched on (ids from A11yProfile). */
    var a11yProfiles: Set<String>
        get() = prefs.getStringSet("a11yProfiles", null)?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet("a11yProfiles", value).apply()

    /**
     * Extra lines for the AI instructions from the Focus / Easy reading settings ("" when both are off).
     * Added to every backend's instructions through assist/Assistive.promptBlock().
     */
    val accessibilityPromptBlock: String
        get() = listOfNotNull(
            "Keep every reply very short: one or two sentences, the most important thing first. No lists unless asked.".takeIf { shortReplies },
            "Use plain, everyday words and short sentences. Avoid jargon; if you must use a hard word, explain it.".takeIf { plainLanguage },
        ).joinToString("\n")

    /** Accessibility page keys that its Reset button clears (theme and accent colour are kept). */
    val ACCESSIBILITY_KEYS = listOf(
        "textSizeStep", "lineSpacingStep", "letterSpacingStep", "contrastMode", "monoColours", "stopMotion",
        "showFocus", "largerButtons", "shortReplies", "plainLanguage", "a11yProfiles",
        "captionsEnabled", "earconsEnabled", "hapticsEnabled", "assistiveMode", "assistiveGlanceSeconds",
    )

    /** Back to defaults for everything on the Accessibility page. Voice speed too if a profile slowed it. */
    fun resetAccessibility() {
        val slowed = "older" in a11yProfiles
        prefs.edit().apply { ACCESSIBILITY_KEYS.forEach { remove(it) }; if (slowed) remove("voiceSpeed") }.apply()
    }

    /**
     * "Your instructions". Starts filled with every ready-made line (owner, 28 Nov). Once, the first time it's read after
     * this update, every line that's missing is added below what the user already wrote (their own lines stay first).
     * Deleting lines afterwards keeps them deleted.
     */
    var userPrompt: String
        get() {
            if (!prefs.getBoolean(USER_PROMPT_FILLED, false)) {
                val saved = prefs.getString("userPrompt", null).orEmpty()
                val v = com.meta.wearable.dat.externalsampleapps.cameraaccess.ui.InstructionIdeas.fillIn(saved)
                prefs.edit().putString("userPrompt", v).putBoolean(USER_PROMPT_FILLED, true).apply()
                return v
            }
            return prefs.getString("userPrompt", null) ?: ""
        }
        set(value) = prefs.edit().putString("userPrompt", value).putBoolean(USER_PROMPT_FILLED, true).apply()
    private const val USER_PROMPT_FILLED = "userPromptIdeasFilledV2"

    /** "Your instructions" for prompts that don't add them themselves (Gemini Live); "" when there are none. */
    val userPromptBlock: String
        get() = userPrompt.trim().takeIf { it.isNotEmpty() }
            ?.let { "The user's own instructions (follow them unless they conflict with safety or the tool rules):\n$it" } ?: ""

    val GEMINI_VOICES = listOf("Puck", "Charon", "Kore", "Fenrir", "Aoede", "Leda", "Orus", "Zephyr")

    const val GEMINI_ONLY_SYSTEM_PROMPT = """You are Ubuntu Vision, a helpful AI assistant for someone wearing Meta Ray-Ban smart glasses. You can see through their camera (about one frame per second) and talk with them by voice.

Keep answers short, natural and spoken: one to three sentences unless they ask for more. Describe what you see when it helps. If you can't see something clearly, say so and ask them to look closer or hold still.

You can't send messages, browse the web or control other apps. If asked, say that this needs the OpenClaw backend, which can be turned on in Settings."""

    var openClawHost: String
        get() = prefs.getString("openClawHost", null) ?: real(Secrets.openClawHost)
        set(value) = prefs.edit().putString("openClawHost", value).apply()

    var openClawPort: Int
        get() {
            val stored = prefs.getInt("openClawPort", 0)
            return if (stored != 0) stored else Secrets.openClawPort
        }
        set(value) = prefs.edit().putInt("openClawPort", value).apply()

    var openClawHookToken: String
        get() = secret("openClawHookToken") ?: real(Secrets.openClawHookToken)
        set(value) = setSecret("openClawHookToken", value)

    var openClawGatewayToken: String
        get() = secret("openClawGatewayToken") ?: real(Secrets.openClawGatewayToken)
        set(value) = setSecret("openClawGatewayToken", value)


    var videoStreamingEnabled: Boolean
        get() = prefs.getBoolean("videoStreamingEnabled", true)
        set(value) = prefs.edit().putBoolean("videoStreamingEnabled", value).apply()

    var proactiveNotificationsEnabled: Boolean
        get() = prefs.getBoolean("proactiveNotificationsEnabled", true)
        set(value) = prefs.edit().putBoolean("proactiveNotificationsEnabled", value).apply()

    fun resetAll() {
        prefs.edit().clear().apply()
        secrets.forget()
        developerModeState.value = false // the debug button goes away with the reset
    }

    const val DEFAULT_SYSTEM_PROMPT = """You are an AI assistant for someone wearing Meta Ray-Ban smart glasses. You can see through their camera and have a voice conversation. Keep responses concise and natural.

CRITICAL: You have NO memory, NO storage, and NO ability to take actions on your own. You cannot remember things, keep lists, set reminders, search the web, send messages, or do anything persistent. You are ONLY a voice interface.

You have exactly ONE tool: execute. This connects you to a powerful personal assistant that can do anything -- send messages, search the web, manage lists, set reminders, create notes, research topics, control smart home devices, interact with apps, and much more.

ALWAYS use execute when the user asks you to:
- Send a message to someone (any platform: WhatsApp, Telegram, iMessage, Slack, etc.)
- Search or look up anything (web, local info, facts, news)
- Add, create, or modify anything (shopping lists, reminders, notes, todos, events)
- Research, analyze, or draft anything
- Control or interact with apps, devices, or services
- Remember or store any information for later

Be detailed in your task description. Include all relevant context: names, content, platforms, quantities, etc. The assistant works better with complete information.

NEVER pretend to do these things yourself.

IMPORTANT: Before calling execute, ALWAYS speak a brief acknowledgment first. For example:
- "Sure, let me add that to your shopping list." then call execute.
- "Got it, searching for that now." then call execute.
- "On it, sending that message." then call execute.
Never call execute silently -- the user needs verbal confirmation that you heard them and are working on it. The tool may take several seconds to complete, so the acknowledgment lets them know something is happening.

For messages, confirm recipient and content before delegating unless clearly urgent."""
}
