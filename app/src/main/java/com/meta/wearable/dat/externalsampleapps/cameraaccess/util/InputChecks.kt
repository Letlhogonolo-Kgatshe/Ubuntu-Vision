package com.meta.wearable.dat.externalsampleapps.cameraaccess.util

import java.net.URI

/**
 * Checks for what people type in Settings and for what the AI passes to tools. Each check returns null when the
 * value is fine, or a short, plain message saying what's wrong (shown under the field, or said back to the AI so it
 * asks the user again). Pure Kotlin, so it's unit-tested.
 */
object InputChecks {

    /** Keys pasted from email or a password manager often carry spaces, new lines or invisible characters. */
    fun cleanKey(raw: String): String = raw.filterNot { it.isWhitespace() || it == '\u200B' || it == '\uFEFF' || it == '\u00A0' }

    enum class KeyKind(val provider: String, val prefix: String, val example: String) {
        GEMINI("Gemini", "AIza", "AIza…"),
        OPENAI("OpenAI", "sk-", "sk-…"),
        ANTHROPIC("Anthropic", "sk-ant-", "sk-ant-…"),
        TAVILY("Tavily", "tvly-", "tvly-…"),
    }

    // Dots too: Google's newer Gemini keys look like "AQ.Ab8…" (53 characters), not the classic "AIza…" (39).
    private val KEY_CHARS = Regex("^[A-Za-z0-9._\\-]+$")

    /**
     * Format of an API key. Blank is fine (the key is optional or not set yet). [strictPrefix] = false skips the prefix
     * check, for OpenAI-compatible servers that use their own keys.
     */
    fun apiKeyProblem(kind: KeyKind, raw: String, strictPrefix: Boolean = true): String? {
        val key = cleanKey(raw)
        if (key.isEmpty()) return null
        if (!KEY_CHARS.matches(key)) return "That doesn't look like an API key: it has characters keys don't use. Copy it again."
        // Gemini has more than one key format, so only the classic one is checked closely.
        if (strictPrefix && kind != KeyKind.GEMINI && !key.startsWith(kind.prefix)) {
            return "${kind.provider} keys start with \"${kind.prefix}\" (${kind.example}). Check you copied the whole ${kind.provider} key."
        }
        if (kind == KeyKind.GEMINI && key.startsWith("AIza") && key.length != 39) return "A Gemini key is 39 characters; this one has ${key.length}. Copy it again."
        if (key.length < 20) return "This key looks too short (${key.length} characters). Copy it again."
        if (key.length > 300) return "This key looks too long. Copy only the key."
        return null
    }

    /** OpenClaw host: a host name or IP address, with or without http:// or https://, no path. */
    fun hostProblem(raw: String): String? {
        val s = raw.trim()
        if (s.isEmpty()) return null
        if (s.any { it.isWhitespace() }) return "A host name can't have spaces."
        val withScheme = if (s.contains("://")) s else "http://$s"
        val uri = runCatching { URI(withScheme) }.getOrNull() ?: return "That isn't a valid address. Try something like http://my-pc.local"
        if (uri.scheme?.lowercase() !in setOf("http", "https")) return "Use http:// or https:// (or just the host name)."
        if (uri.host.isNullOrBlank()) return "That isn't a valid address. Try something like http://my-pc.local or 192.168.1.20"
        if (uri.port != -1) return "Put the port in the Port box, not in the host."
        if (!uri.path.isNullOrEmpty() && uri.path != "/") return "Just the host, without a path after it."
        if (uri.scheme.equals("http", ignoreCase = true) && !plainHttpAllowed(uri.host)) return PLAIN_HTTP_PROBLEM
        return null
    }

    /**
     * Names plain http:// may reach; everything else must use https. Same list as res/xml/network_security_config.xml
     * (Android blocks the rest anyway; this just explains it in Settings). Exact names, then suffixes (".local" etc.).
     */
    val PLAIN_HTTP_EXACT = setOf("localhost", "127.0.0.1", "10.0.2.2")
    val PLAIN_HTTP_SUFFIXES = setOf("local", "home.arpa", "lan")

    fun plainHttpAllowed(host: String?): Boolean {
        val h = host?.trim()?.trimEnd('.')?.lowercase() ?: return false
        return h in PLAIN_HTTP_EXACT || PLAIN_HTTP_SUFFIXES.any { h == it || h.endsWith(".$it") }
    }

    private const val PLAIN_HTTP_PROBLEM =
        "Plain http:// only works for this phone or a .local name (like http://my-pc.local). Use https://, or your computer's .local name."

    fun portProblem(raw: String): String? {
        val s = raw.trim()
        if (s.isEmpty()) return "Enter a port number (OpenClaw uses 18789 by default)."
        val n = s.toIntOrNull() ?: return "The port is a number, like 18789."
        return if (n in 1..65535) null else "The port must be between 1 and 65535."
    }

    /** A server's base URL (OpenAI-compatible endpoints). Blank uses the default. */
    fun baseUrlProblem(raw: String): String? {
        val s = raw.trim()
        if (s.isEmpty()) return null
        val uri = runCatching { URI(s) }.getOrNull()
        if (uri == null || uri.scheme?.lowercase() !in setOf("http", "https") || uri.host.isNullOrBlank()) {
            return "Enter a full web address starting with https://, e.g. https://api.openai.com/v1"
        }
        if (uri.scheme.equals("http", ignoreCase = true) && !plainHttpAllowed(uri.host)) return PLAIN_HTTP_PROBLEM
        return null
    }

    private val MODEL_CHARS = Regex("^[A-Za-z0-9._:/@\\-]+$")

    fun modelProblem(raw: String): String? {
        val s = raw.trim()
        if (s.isEmpty()) return "Enter a model name."
        if (s.length > 100) return "That model name is too long."
        if (!MODEL_CHARS.matches(s)) return "Model names have no spaces, e.g. gpt-4o-mini."
        return null
    }

    fun wakeWordProblem(raw: String): String? {
        val s = raw.trim()
        if (s.length < 2) return "Enter a wake word, e.g. \"Ok Vision\"."
        if (s.length > 40) return "Keep the wake word short (40 characters at most)."
        if (s.none { it.isLetter() }) return "The wake word needs letters, so you can say it."
        if (s.split(Regex("\\s+")).size > 4) return "Use at most four words."
        return null
    }

    /** People's names (known faces, emergency contact) and other short labels. */
    fun nameProblem(raw: String, what: String = "name", max: Int = 40): String? {
        val s = raw.trim()
        if (s.isEmpty()) return "The $what can't be empty."
        if (s.length > max) return "Keep the $what to $max characters."
        if (s.none { it.isLetterOrDigit() }) return "The $what needs letters."
        return null
    }

    /** Trimmed, with runs of spaces collapsed: how names are stored. */
    fun cleanName(raw: String): String = raw.trim().replace(Regex("\\s+"), " ")

    const val TRANSLATE_MAX_CHARS = 2000
    const val INTERPRETER_MAX_CHARS = 500

    // ---- data from the AI (tool arguments) ----

    /**
     * Time fields the AI passes for reminders and events (see NativeTools.timeProps). Null when they're usable;
     * otherwise what to ask the user again.
     */
    fun timeArgsProblem(hour: Int?, minute: Int?, dayOffset: Int?, minutesFromNow: Int?): String? {
        if (hour != null && hour !in 0..23) return "The hour $hour isn't a time of day. Ask the user what time they mean."
        if (minute != null && minute !in 0..59) return "The minute $minute isn't valid. Ask the user what time they mean."
        if (dayOffset != null && dayOffset !in 0..366) return "That day is more than a year away or in the past. Ask the user which day they mean."
        if (minutesFromNow != null && minutesFromNow !in 1..525_600) return "That's not a valid number of minutes from now. Ask the user when they mean."
        return null
    }

    /** A resolved date/time for a reminder or event: not in the past, not absurdly far ahead. */
    fun whenProblem(atMillis: Long, now: Long = System.currentTimeMillis()): String? {
        if (atMillis < now - 60_000L) return "That time has already passed. Ask the user for a time in the future."
        if (atMillis > now + 2L * 365 * 86_400_000L) return "That's more than two years away. Ask the user to confirm the date."
        return null
    }

    fun durationMinutesProblem(minutes: Int?): String? =
        if (minutes == null || minutes in 1..1440) null else "An event lasts between 1 minute and 24 hours. Ask the user how long it is."
}
