package com.meta.wearable.dat.externalsampleapps.cameraaccess.offline

import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.SSLException

/** Plain helpers for the offline brain (no Android types, so they are unit-tested). */
object OfflineText {
    /** Short on purpose: every token here is read again before each first word (TODO_NEXT §7, "short prompts"). */
    const val BASE_PROMPT =
        "You are Ubuntu Vision, a voice assistant running offline on the user's phone in South Africa. " +
            "Your replies are spoken aloud: answer in one or two short sentences, plain words, " +
            "no lists, markdown, emoji or links. You have no internet: " +
            "if a question needs live information (news, weather, prices, scores), say you're offline and can't check."

    /**
     * The full offline system prompt: base + what it can do + date + the owner's own instructions and accessibility
     * lines. [tools]: the phone tools are on (the model supports tool calling). [camera]: the model takes images, so
     * a camera frame comes with "what am I looking at" questions.
     */
    fun systemPrompt(custom: String, accessibility: String, now: Date = Date(), tools: Boolean = false, camera: Boolean = false): String = buildString {
        append(BASE_PROMPT)
        append('\n').append(if (tools) OfflineTools.PROMPT_LINE else "You have no phone tools right now.")
        append(' ').append(if (camera) CAMERA_LINE else "You can't see the camera right now.")
        append("\nToday is ").append(SimpleDateFormat("EEEE d MMMM yyyy, HH:mm", Locale.ENGLISH).format(now)).append('.')
        accessibility.trim().takeIf { it.isNotEmpty() }?.let { append('\n').append(it) }
        // The owner's custom instructions, capped so a long one can't slow every reply.
        custom.trim().takeIf { it.isNotEmpty() }?.let { append("\nThe user's instructions: ").append(it.take(400)) }
    }

    const val CAMERA_LINE = "When a photo comes with a question, it is what the user's camera sees now: " +
        "answer from what is in it, and say so if you can't make it out."

    /** Longest side of the one camera frame sent per question (TODO_NEXT §5): enough to read a scene, light on memory. */
    const val FRAME_PX = 512

    /** [w]×[h] scaled down (never up) so the longest side is at most [max], keeping the shape. */
    fun fitWithin(w: Int, h: Int, max: Int = FRAME_PX): Pair<Int, Int> {
        if (w <= 0 || h <= 0) return w.coerceAtLeast(0) to h.coerceAtLeast(0)
        val longest = maxOf(w, h)
        if (longest <= max) return w to h
        val scale = max.toDouble() / longest
        return (Math.round(w * scale).toInt()).coerceAtLeast(1) to (Math.round(h * scale).toInt()).coerceAtLeast(1)
    }

    private val MARKDOWN = Regex("""[*_`#>]+""")
    private val BULLET = Regex("""(?m)^\s*(?:[-•]|\d+[.)])\s+""")

    /** Strip the markdown Gemma sometimes adds anyway, so the voice doesn't read "asterisk". */
    fun clean(text: String): String = text
        .replace(BULLET, "")
        .replace(MARKDOWN, "")
        .replace(Regex("""[ \t]{2,}"""), " ")
        .trim()

    /**
     * True when a cloud backend failed because it couldn't be reached or is busy (no signal, timeout,
     * rate limit, overloaded), which is when the offline brain should answer instead.
     * Wrong keys and other real errors return false: those need the owner, not a fallback.
     */
    fun isCloudUnavailable(e: Throwable): Boolean {
        var t: Throwable? = e
        var depth = 0
        while (t != null && depth++ < 6) {
            if (t is UnknownHostException || t is ConnectException || t is NoRouteToHostException ||
                t is InterruptedIOException || t is SSLException || t is SocketException
            ) return true
            val m = t.message?.lowercase(Locale.ROOT).orEmpty()
            if (BUSY_WORDS.any { it in m }) return true
            if (t is IOException && ("unable to resolve host" in m || "failed to connect" in m)) return true
            t = t.cause
        }
        return false
    }

    private val BUSY_WORDS = listOf(
        "overloaded", "rate limit", "rate_limit", "too many requests", "service unavailable", "timeout", "timed out",
        "unable to resolve host", "failed to connect", "no address associated", "network is unreachable",
        "http 429", "http 500", "http 502", "http 503", "http 504", "http 529", " 429", " 503", " 529",
    )

    /** The automatic fallback only takes short questions: long requests are better left for when the cloud is back. */
    fun isShortQuestion(text: String): Boolean = text.trim().split(Regex("\\s+")).count { it.isNotEmpty() } in 1..30

    const val FALLBACK_NOTICE = "I'm offline, so this is a shorter answer."

    /** "2.6 GB", "850 MB". */
    fun size(bytes: Long): String = when {
        bytes >= 1_000_000_000L -> String.format(Locale.US, "%.1f GB", bytes / 1e9)
        else -> "${(bytes / 1_000_000L).coerceAtLeast(0)} MB"
    }

    /**
     * GPU by default (first word sooner, about 15% faster on the S21); CPU when the GPU failed before,
     * the owner chose to save memory, or free memory is too low for the GPU's extra 0.7 GB.
     */
    fun useGpu(availableBytes: Long, gpuFailedBefore: Boolean, saveMemory: Boolean): Boolean =
        !gpuFailedBefore && !saveMemory && availableBytes >= GPU_MIN_FREE

    /** The GPU run peaked at 2.5 GB against 1.8 GB on CPU; below this much free memory, use the CPU. */
    const val GPU_MIN_FREE = 2_000_000_000L

    /** Whole percent of the download, 0 to 100. */
    fun percent(done: Long, total: Long): Int = if (total <= 0) 0 else ((done * 100) / total).toInt().coerceIn(0, 100)

    /** The progress notification's line while the model downloads: "1.2 GB of 2.6 GB · 46%". */
    fun downloadLine(done: Long, total: Long): String = "${size(done)} of ${size(total)} · ${percent(done, total)}%"

    /**
     * Speculative decoding (LiteRT-LM 0.20) only where it pays and is known to work: the model supports it, the
     * engine runs on the GPU (the ~1.7× speed-up was measured there), and it hasn't failed to start before.
     */
    fun useSpeculative(modelSupports: Boolean, gpu: Boolean, failedBefore: Boolean): Boolean =
        modelSupports && gpu && !failedBefore
}
