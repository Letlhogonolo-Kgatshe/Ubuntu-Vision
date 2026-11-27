package com.meta.wearable.dat.externalsampleapps.cameraaccess.util

/**
 * Makes values safe to write to the log (logcat is readable over adb and ends up in bug reports).
 * Rule: never log API keys, tokens, phone numbers or what someone said or wrote. Log sizes, names of tools and
 * HTTP codes instead. Pure Kotlin, so it's unit-tested.
 */
object Redact {

    /** Something said or written (transcripts, messages, tool arguments): only its length. */
    fun text(value: Any?): String = "<${value?.toString()?.length ?: 0} chars>"

    /** A key or token: only whether it's set. */
    fun secret(value: String?): String = if (value.isNullOrEmpty()) "<not set>" else "<set>"

    /**
     * An error message or other free text that might carry a key, token or phone number by accident: masks those,
     * puts it on one line (no forged log lines) and keeps it short.
     */
    fun clean(value: Any?, max: Int = 200): String {
        var s = value?.toString() ?: return "null"
        s = s.replace(LINE_BREAKS, " ")
        for ((pattern, replacement) in MASKS) s = pattern.replace(s, replacement)
        return if (s.length > max) s.take(max) + "…" else s
    }

    private val LINE_BREAKS = Regex("[\\r\\n\\t\\u2028\\u2029]+")

    private val MASKS: List<Pair<Regex, String>> = listOf(
        // "Authorization: Bearer abc", "Bearer abc"
        Regex("(?i)\\b(bearer|basic)\\s+[A-Za-z0-9._~+/=\\-]+") to "$1 <hidden>",
        // ...?key=abc&token=def, x-api-key: abc, "api_key": "abc"
        Regex("(?i)([?&](?:key|api[_-]?key|token|access_token|auth|session[_-]?key|password)=)[^&\\s\"']+") to "$1<hidden>",
        Regex("(?i)\\b((?:x-)?(?:api[_-]?key|goog-api-key|session[_-]?key|token|password)\"?\\s*[:=]\\s*\"?)[^\\s\"',}]+") to "$1<hidden>",
        // Known key shapes: Gemini (AIza…, AQ.…), OpenAI / Anthropic (sk-…, sk-ant-…), Tavily (tvly-…)
        Regex("\\bAIza[0-9A-Za-z_\\-]{20,}") to "<key>",
        Regex("\\bAQ\\.[0-9A-Za-z_\\-.]{20,}") to "<key>",
        Regex("\\bsk-[0-9A-Za-z_\\-]{10,}") to "<key>",
        Regex("\\btvly-[0-9A-Za-z_\\-]{10,}") to "<key>",
        // Phone numbers: +27 82 123 4567, 082-123-4567, 0821234567 (9 or more digits, spaces / dashes allowed)
        Regex("(?<![\\w.])\\+?\\d(?:[ \\-]?\\d){8,}(?![\\w.])") to "<number>",
    )
}
