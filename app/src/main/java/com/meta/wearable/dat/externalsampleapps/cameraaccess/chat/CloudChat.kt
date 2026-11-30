package com.meta.wearable.dat.externalsampleapps.cameraaccess.chat

import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Redact
import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools
import com.meta.wearable.dat.externalsampleapps.cameraaccess.memory.Memory
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/** One OpenAI-compatible Chat Completions endpoint (OpenAI or any compatible server). */
data class ChatEndpoint(
    val label: String,
    val baseUrl: String,          // ends in /v1
    val apiKey: String,
    val model: String,
    val systemPrompt: String,
    val offerTools: Boolean,      // false for servers that are agents with their own tools
    val maxTokens: Int?,          // null = the server's default (don't cut an agent off mid-task)
    val timeoutSeconds: Long = 60,
    val extraHeaders: Map<String, String> = emptyMap(),
)

class ChatException(message: String) : Exception(message)

// Port of the iOS OpenVision app's CloudChat: prompt, web_search tool and the tool-calling loop shared by the
// cloud chat backends. Each backend only supplies where to send and how to authenticate.
object CloudChat {
    private const val TAG = "CloudChat"
    private const val MAX_CONTEXT_MESSAGES = 12
    private const val MAX_SPOKEN_CHARS = 600

    private val baseClient = com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Http.shared.newBuilder().connectTimeout(15, TimeUnit.SECONDS).build()

    /** Prior turns so follow-ups work ("what's its population?"). Cleared when a session ends. */
    private val context = mutableListOf<Pair<String, String>>()

    fun clearContext() = synchronized(context) { context.clear() }

    fun endpointFor(backend: String): ChatEndpoint? = when (backend) {
        SettingsManager.BACKEND_OPENAI -> SettingsManager.openAIAPIKey.takeIf { it.isNotBlank() }?.let {
            ChatEndpoint(
                label = "OpenAI",
                baseUrl = SettingsManager.openAIBaseURL.trimEnd('/'),
                apiKey = it,
                model = SettingsManager.openAIModel.ifBlank { "gpt-4o-mini" },
                systemPrompt = systemPrompt(),
                offerTools = true,
                maxTokens = 400,
            )
        }
        else -> null
    }

    /** Runs one user turn and returns the reply to speak. [onSearching] fires while a tool runs. */
    suspend fun reply(
        endpoint: ChatEndpoint,
        text: String,
        image: Bitmap?,
        onToolRunning: (String?) -> Unit = {},
        onSentence: ((String) -> Unit)? = null,
    ): String = withContext(Dispatchers.IO) {
        val client = baseClient.newBuilder().readTimeout(endpoint.timeoutSeconds, TimeUnit.SECONDS).build()
        NativeTools.setLastCommand(text)

        val messages = JSONArray()
        if (endpoint.systemPrompt.isNotBlank()) {
            messages.put(JSONObject().put("role", "system").put("content", endpoint.systemPrompt))
        }
        synchronized(context) {
            context.forEach { (role, content) -> messages.put(JSONObject().put("role", role).put("content", content)) }
        }
        val userContent: Any = if (image != null) {
            JSONArray()
                .put(JSONObject().put("type", "text").put("text", text.ifBlank { "Describe what you see." }))
                .put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", "data:image/jpeg;base64,${jpegBase64(image)}")))
        } else text
        messages.put(JSONObject().put("role", "user").put("content", userContent))

        repeat(4) {
            val body = JSONObject().put("model", endpoint.model).put("messages", messages)
            if (endpoint.offerTools) {
                val tools = JSONArray().put(webSearchTool())
                NativeTools.openAISpecs().forEach { tools.put(it) }
                body.put("tools", tools)
            }
            endpoint.maxTokens?.let { body.put("max_tokens", it) }
            if (onSentence != null) body.put("stream", true)

            val request = Request.Builder()
                .url("${endpoint.baseUrl}/chat/completions")
                .header("Content-Type", "application/json")
                .apply {
                    if (endpoint.apiKey.isNotBlank()) header("Authorization", "Bearer ${endpoint.apiKey}")
                    endpoint.extraHeaders.forEach { (k, v) -> header(k, v) }
                }
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val message: JSONObject = try {
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        val raw = resp.body?.string().orEmpty()
                        throw ChatException("${endpoint.label} error: ${errorMessage(raw) ?: "HTTP ${resp.code}"}")
                    }
                    if (onSentence == null) {
                        JSONObject(resp.body?.string().orEmpty()).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
                    } else readStream(resp.body?.source(), onSentence)
                } ?: throw ChatException("${endpoint.label} returned an empty reply.")
            } catch (e: ChatException) {
                throw e
            } catch (e: Exception) {
                throw ChatException("${endpoint.label}: ${e.message ?: "network error"}")
            }

            val toolCalls = message.optJSONArray("tool_calls")
            if (toolCalls != null && toolCalls.length() > 0) {
                messages.put(message) // the assistant turn carrying tool_calls
                for (i in 0 until toolCalls.length()) {
                    val call = toolCalls.getJSONObject(i)
                    val fn = call.optJSONObject("function")
                    val name = fn?.optString("name").orEmpty()
                    val args = runCatching { JSONObject(fn?.optString("arguments") ?: "{}") }.getOrDefault(JSONObject())
                    val result = if (name == "web_search") {
                        val query = args.optString("query")
                        Log.d(TAG, "web_search: ${Redact.text(query)}")
                        onToolRunning("Searching: $query")
                        com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.ActivityLog.record(
                            "web_search", endpoint.label, com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.ActivityOutcome.DONE, mapOf("query" to query),
                        )
                        WebSearch.search(query).let { if (it.isEmpty()) "No results found for \"$query\"." else com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.Untrusted.wrap("web search", it) }
                    } else if (NativeTools.has(name)) {
                        onToolRunning(name.replace('_', ' '))
                        NativeTools.execute(name, args)
                    } else "Unknown tool $name"
                    messages.put(JSONObject().put("role", "tool").put("tool_call_id", call.optString("id")).put("content", result))
                }
                onToolRunning(null)
                return@repeat
            }

            val reply = message.optString("content").trim()
            if (reply.isEmpty()) throw ChatException("${endpoint.label} returned an empty reply.")
            val spoken = capForSpeech(reply)
            synchronized(context) {
                context += "user" to text
                context += "assistant" to spoken
                while (context.size > MAX_CONTEXT_MESSAGES) context.removeAt(0)
            }
            return@withContext spoken
        }
        throw ChatException("${endpoint.label}: search loop didn't finish")
    }

    /** One-off text with no history or tools (look-and-do, online translation). Blocking; call off the main thread. */
    fun completeText(endpoint: ChatEndpoint, system: String, prompt: String, imageB64: String? = null): String {
        val userContent: Any = if (imageB64 == null) prompt else JSONArray()
            .put(JSONObject().put("type", "text").put("text", prompt))
            .put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$imageB64")))
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", system))
            .put(JSONObject().put("role", "user").put("content", userContent))
        val body = JSONObject().put("model", endpoint.model).put("messages", messages).put("max_tokens", 1500)
        val request = Request.Builder()
            .url("${endpoint.baseUrl}/chat/completions")
            .header("Authorization", "Bearer ${endpoint.apiKey}")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        baseClient.newBuilder().readTimeout(120, TimeUnit.SECONDS).build().newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw ChatException("${endpoint.label}: ${errorMessage(raw) ?: "HTTP ${resp.code}"}")
            return JSONObject(raw).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
                ?.takeIf { it.isNotBlank() } ?: throw ChatException("${endpoint.label} returned an empty reply.")
        }
    }

    /** Checks the endpoint answers (used by Settings' "Test connection"). */
    suspend fun test(endpoint: ChatEndpoint): String = withContext(Dispatchers.IO) {
        val path = "models"
        val request = Request.Builder().url("${endpoint.baseUrl}/$path")
            .apply { if (endpoint.apiKey.isNotBlank()) header("Authorization", "Bearer ${endpoint.apiKey}") }
            .build()
        try {
            baseClient.newBuilder().readTimeout(15, TimeUnit.SECONDS).build().newCall(request).execute().use {
                val raw = it.body?.string().orEmpty()
                when {
                    it.code == 401 || it.code == 403 -> "Key was rejected (HTTP ${it.code})."
                    it.isSuccessful -> "Connected to ${endpoint.label}."
                    else -> "${endpoint.label}: ${errorMessage(raw) ?: "HTTP ${it.code}"}"
                }
            }
        } catch (e: Exception) {
            "Couldn't reach ${endpoint.label}: ${e.message}"
        }
    }

    fun systemPrompt(): String {
        val now = SimpleDateFormat("EEEE d MMMM yyyy, HH:mm", Locale.getDefault()).format(Date())
        val parts = mutableListOf(
            "You are Ubuntu Vision, a helpful voice assistant for smart glasses. Answer conversationally and briefly (1-3 short sentences) since your reply is spoken aloud. Don't use markdown, lists or emoji. If the user asks about current or real-time information, or anything you're not certain of, call the web_search tool and answer from its results; never say you can't access real-time data. When a photo is attached, it's what the user is looking at through their glasses.",
            NativeTools.PROMPT_GUIDE,
            com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.Untrusted.PROMPT,
            "The current date and time is $now.",
        )
        com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Assistive.promptBlock().takeIf { it.isNotEmpty() }?.let { parts += it }
        Memory.promptBlock().takeIf { it.isNotEmpty() }?.let { parts += it }
        parts += com.meta.wearable.dat.externalsampleapps.cameraaccess.sa.SaFirst.promptBlock()
        SettingsManager.userPrompt.trim().takeIf { it.isNotEmpty() }?.let { parts += it }
        return parts.joinToString("\n\n")
    }

    private fun webSearchTool() = JSONObject()
        .put("type", "function")
        .put("function", JSONObject()
            .put("name", "web_search")
            .put("description", "Search the web for current, real-time information: news, weather, prices, sports scores, recent events, or anything you're not certain of.")
            .put("parameters", JSONObject()
                .put("type", "object")
                .put("properties", JSONObject().put("query", JSONObject().put("type", "string").put("description", "The search query")))
                .put("required", JSONArray().put("query"))))


    /**
     * Reads an OpenAI-style SSE stream: speaks text sentence by sentence (up to the spoken-length cap) and
     * rebuilds the final assistant message, including streamed tool_calls.
     */
    private fun readStream(source: okio.BufferedSource?, onSentence: (String) -> Unit): JSONObject? {
        source ?: return null
        val content = StringBuilder()
        val calls = sortedMapOf<Int, JSONObject>()
        var spokenChars = 0
        val splitter = SentenceSplitter { s ->
            if (spokenChars < MAX_SPOKEN_CHARS) { spokenChars += s.length; onSentence(s.replace(Regex("[*#`_]+"), "")) }
        }
        while (true) {
            val line = source.readUtf8Line() ?: break
            if (!line.startsWith("data:")) continue
            val data = line.removePrefix("data:").trim()
            if (data == "[DONE]") break
            val delta = runCatching { JSONObject(data).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("delta") }.getOrNull() ?: continue
            delta.optString("content", "").takeIf { it.isNotEmpty() && !delta.isNull("content") }?.let { content.append(it); splitter.add(it) }
            delta.optJSONArray("tool_calls")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val d = arr.getJSONObject(i)
                    val c = calls.getOrPut(d.optInt("index", i)) { JSONObject().put("type", "function").put("function", JSONObject().put("name", "").put("arguments", "")) }
                    d.optString("id").takeIf { it.isNotEmpty() }?.let { c.put("id", it) }
                    d.optJSONObject("function")?.let { f ->
                        val fn = c.getJSONObject("function")
                        f.optString("name").takeIf { it.isNotEmpty() }?.let { fn.put("name", fn.getString("name") + it) }
                        f.optString("arguments").takeIf { it.isNotEmpty() }?.let { fn.put("arguments", fn.getString("arguments") + it) }
                    }
                }
            }
        }
        if (calls.isEmpty()) splitter.flush()
        // Tool-call turns may have no text (null content); a plain reply keeps "" so the empty-reply check still works.
        val msg = JSONObject().put("role", "assistant").put("content", if (content.isEmpty() && calls.isNotEmpty()) JSONObject.NULL else content.toString())
        if (calls.isNotEmpty()) msg.put("tool_calls", JSONArray(calls.values.toList()))
        return msg
    }

    private fun capForSpeech(reply: String): String {
        val clean = reply.replace(Regex("[*#`_]+"), "").trim()
        if (clean.length <= MAX_SPOKEN_CHARS) return clean
        val sentences = clean.split(Regex("(?<=[.!?])\\s+"))
        val sb = StringBuilder()
        for (s in sentences) {
            if (sb.length + s.length + 1 > MAX_SPOKEN_CHARS && sb.isNotEmpty()) break
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(s)
        }
        return sb.toString()
    }

    private fun errorMessage(raw: String): String? = runCatching {
        val json = JSONObject(raw)
        json.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
            ?: json.optString("error").takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun jpegBase64(bitmap: Bitmap): String {
        val scaled = if (bitmap.width > 1024 || bitmap.height > 1024) {
            val s = 1024f / maxOf(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * s).toInt(), (bitmap.height * s).toInt(), true)
        } else bitmap
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 70, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
