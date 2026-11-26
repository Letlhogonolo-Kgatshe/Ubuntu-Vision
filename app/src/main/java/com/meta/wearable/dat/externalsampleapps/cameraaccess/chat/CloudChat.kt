package com.meta.wearable.dat.externalsampleapps.cameraaccess.chat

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

/** One OpenAI-compatible Chat Completions endpoint (OpenAI, Grok, Hermes). */
data class ChatEndpoint(
    val label: String,
    val baseUrl: String,          // ends in /v1
    val apiKey: String,
    val model: String,
    val systemPrompt: String,
    val offerTools: Boolean,      // false for Hermes: it's an agent with its own tools
    val maxTokens: Int?,          // null for Hermes: don't cut an agent off mid-task
    val timeoutSeconds: Long = 60,
    val extraHeaders: Map<String, String> = emptyMap(),
)

class ChatException(message: String) : Exception(message)

// Port of OpenVision's CloudChat: prompt, web_search tool and the tool-calling loop shared by the
// cloud chat backends. Each backend only supplies where to send and how to authenticate.
object CloudChat {
    private const val TAG = "CloudChat"
    private const val MAX_CONTEXT_MESSAGES = 12
    private const val MAX_SPOKEN_CHARS = 600

    private val baseClient = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).build()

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
        SettingsManager.BACKEND_GROK -> SettingsManager.grokAPIKey.takeIf { it.isNotBlank() }?.let {
            ChatEndpoint(
                label = "Grok",
                baseUrl = "https://api.x.ai/v1",
                apiKey = it,
                model = SettingsManager.grokModel.ifBlank { SettingsManager.DEFAULT_GROK_MODEL },
                systemPrompt = systemPrompt(),
                offerTools = true,
                maxTokens = 400,
            )
        }
        SettingsManager.BACKEND_HERMES -> hermesBase(SettingsManager.hermesServerURL)?.let { base ->
            ChatEndpoint(
                label = "Hermes",
                baseUrl = base,
                apiKey = SettingsManager.hermesAPIKey,
                model = "hermes-agent",
                systemPrompt = hermesPrompt(),
                offerTools = false,
                maxTokens = null,
                timeoutSeconds = 180,
                // Stable key so Hermes' long-term memory treats the glasses as one ongoing channel.
                extraHeaders = mapOf("X-Hermes-Session-Key" to SettingsManager.hermesSessionKey),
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

            val request = Request.Builder()
                .url("${endpoint.baseUrl}/chat/completions")
                .header("Content-Type", "application/json")
                .apply {
                    if (endpoint.apiKey.isNotBlank()) header("Authorization", "Bearer ${endpoint.apiKey}")
                    endpoint.extraHeaders.forEach { (k, v) -> header(k, v) }
                }
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val (code, raw) = try {
                client.newCall(request).execute().use { it.code to (it.body?.string() ?: "") }
            } catch (e: Exception) {
                throw ChatException("${endpoint.label}: ${e.message ?: "network error"}")
            }
            if (code !in 200..299) {
                throw ChatException("${endpoint.label} error: ${errorMessage(raw) ?: "HTTP $code"}")
            }
            val message = JSONObject(raw).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
                ?: throw ChatException("${endpoint.label} returned an empty reply.")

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
                        Log.d(TAG, "web_search: $query")
                        onToolRunning("Searching: $query")
                        WebSearch.search(query).ifEmpty { "No results found for \"$query\"." }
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

    /** One-off text with no history or tools (meeting summaries). Blocking; call off the main thread. */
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
        val path = if (endpoint.label == "Hermes") "capabilities" else "models"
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
            "You are OpenVision, a helpful voice assistant for smart glasses. Answer conversationally and briefly (1-3 short sentences) since your reply is spoken aloud. Don't use markdown, lists or emoji. If the user asks about current or real-time information, or anything you're not certain of, call the web_search tool and answer from its results; never say you can't access real-time data. When a photo is attached, it's what the user is looking at through their glasses.",
            NativeTools.PROMPT_GUIDE,
            "The current date and time is $now.",
        )
        Memory.promptBlock().takeIf { it.isNotEmpty() }?.let { parts += it }
        SettingsManager.userPrompt.trim().takeIf { it.isNotEmpty() }?.let { parts += it }
        return parts.joinToString("\n\n")
    }

    private fun hermesPrompt(): String {
        val parts = mutableListOf(
            "The user is talking to you by voice through smart glasses (OpenVision). Your reply is spoken aloud, so answer in plain conversational sentences: no markdown, lists, code blocks or URLs. Keep it brief unless they ask for detail. When a photo is attached, it's what they're looking at.",
        )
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

    /** `https://host`, `https://host/v1`, with or without trailing slash → `https://host/v1`. */
    fun hermesBase(url: String): String? {
        var t = url.trim()
        if (t.isEmpty()) return null
        if (!t.startsWith("http://") && !t.startsWith("https://")) t = "https://$t"
        t = t.trimEnd('/')
        if (t.endsWith("/v1")) t = t.removeSuffix("/v1")
        return "$t/v1"
    }

    fun newSessionKey(): String = "openvision-android-" + UUID.randomUUID().toString().take(8)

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
