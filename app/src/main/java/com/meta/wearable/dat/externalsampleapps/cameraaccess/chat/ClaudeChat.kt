package com.meta.wearable.dat.externalsampleapps.cameraaccess.chat

import android.graphics.Bitmap
import android.util.Log
import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.core.JsonValue
import com.anthropic.helpers.MessageAccumulator

import com.anthropic.models.messages.Base64ImageSource
import com.anthropic.models.messages.CacheControlEphemeral
import com.anthropic.models.messages.ContentBlockParam
import com.anthropic.models.messages.ImageBlockParam
import com.anthropic.models.messages.Message
import com.anthropic.models.messages.MessageCreateParams
import com.anthropic.models.messages.MessageParam
import com.anthropic.models.messages.OutputConfig
import com.anthropic.models.messages.StopReason
import com.anthropic.models.messages.TextBlockParam
import com.anthropic.models.messages.Tool
import com.anthropic.models.messages.ToolResultBlockParam
import com.anthropic.models.messages.WebSearchTool20260209
import com.meta.wearable.dat.externalsampleapps.cameraaccess.memory.Memory
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** A turn-based assistant backend the voice loop can drive (OpenAI-compatible or Claude). */
interface ChatBackend {
    val label: String
    /** One user turn → the reply to speak. [onToolRunning] reports tool activity (null = done). */
    suspend fun reply(text: String, image: Bitmap?, onToolRunning: (String?) -> Unit, onSentence: ((String) -> Unit)? = null): String
    fun reset()
    /** Runs on the phone without internet: speech recognition is asked to stay offline too. */
    val offline: Boolean get() = false
}

/** OpenAI (or any OpenAI-compatible server) through [CloudChat]. */
class OpenAICompatibleBackend(private val endpoint: ChatEndpoint) : ChatBackend {
    override val label get() = endpoint.label
    override suspend fun reply(text: String, image: Bitmap?, onToolRunning: (String?) -> Unit, onSentence: ((String) -> Unit)?) =
        CloudChat.reply(endpoint, text, image, onToolRunning, onSentence)
    override fun reset() = CloudChat.clearContext()
}

/**
 * Claude through Anthropic's official Java SDK: Claude's own web search, the phone tools
 * (timers, calendar, notes, memory, SOS, look-and-do...), and the camera frame when asked
 * about what you see. Conversation context is kept for the session.
 */
class ClaudeBackend(apiKey: String, private val model: String) : ChatBackend {
    override val label = "Claude"

    private val client: AnthropicClient = AnthropicOkHttpClient.builder().apiKey(apiKey).build()
    private val history = mutableListOf<MessageParam>()

    override fun reset() = synchronized(history) { history.clear() }

    override suspend fun reply(text: String, image: Bitmap?, onToolRunning: (String?) -> Unit, onSentence: ((String) -> Unit)?): String = withContext(Dispatchers.IO) {
        NativeTools.setLastCommand(text)
        val userBlocks = mutableListOf<ContentBlockParam>()
        if (image != null) {
            userBlocks += ContentBlockParam.ofImage(
                ImageBlockParam.builder()
                    .source(Base64ImageSource.builder().data(jpegBase64(image)).mediaType(Base64ImageSource.MediaType.IMAGE_JPEG).build())
                    .build()
            )
        }
        userBlocks += ContentBlockParam.ofText(TextBlockParam.builder().text(text.ifBlank { "Describe what you see." }).build())
        val turn = synchronized(history) { history.toMutableList() }
        turn += MessageParam.ofUserOfContentBlockParams(userBlocks)

        repeat(8) {
            val splitter = onSentence?.let { SentenceSplitter(it) }
            val response: Message = try {
                if (splitter == null) client.messages().create(params(turn))
                else {
                    // Streamed: hand each finished sentence to the voice as it arrives.
                    val acc = MessageAccumulator.create()
                    client.messages().createStreaming(params(turn)).use { stream ->
                        stream.stream().forEach { event ->
                            acc.accumulate(event)
                            event.contentBlockDelta().flatMap { it.delta().text() }.ifPresent { splitter.add(it.text()) }
                        }
                    }
                    splitter.flush()
                    acc.message()
                }
            } catch (e: Exception) {
                throw ChatException("Claude: ${e.message ?: "request failed"}")
            }
            turn += response.toParam()
            when (response.stopReason().orElse(null)) {
                StopReason.TOOL_USE -> {
                    val results = mutableListOf<ContentBlockParam>()
                    for (block in response.content()) {
                        val use = block.toolUse().orElse(null) ?: continue
                        onToolRunning(use.name().replace('_', ' '))
                        val args = runCatching { JSONObject(use._input().convert(Map::class.java) as Map<*, *>) }.getOrDefault(JSONObject())
                        val result = NativeTools.execute(use.name(), args)
                        results += ContentBlockParam.ofToolResult(ToolResultBlockParam.builder().toolUseId(use.id()).content(result).build())
                    }
                    onToolRunning(null)
                    turn += MessageParam.ofUserOfContentBlockParams(results)
                }
                StopReason.PAUSE_TURN -> { /* server tool (web search) still working: send the turn back as-is */ }
                StopReason.REFUSAL -> return@withContext "Sorry, I can't help with that one."
                else -> {
                    val reply = response.content().mapNotNull { it.text().orElse(null)?.text() }.joinToString(" ").trim()
                    synchronized(history) { history.clear(); history += turn.takeLast(MAX_HISTORY) }
                    return@withContext reply.ifBlank { "Done." }
                }
            }
        }
        throw ChatException("Claude: the tool loop didn't finish")
    }

    private fun params(messages: List<MessageParam>): MessageCreateParams {
        val builder = MessageCreateParams.builder()
            .model(model)
            .maxTokens(16000L)
            // Voice replies: low effort keeps answers quick (thinking stays adaptive by default).
            .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build())
            // Stable instructions first (cached), then the parts that change (time, memory).
            .systemOfTextBlockParams(listOf(
                TextBlockParam.builder().text(STATIC_PROMPT).cacheControl(CacheControlEphemeral.builder().build()).build(),
                TextBlockParam.builder().text(dynamicPrompt()).build(),
            ))
            .messages(messages)
            // Also cache the conversation so far: each round of the tool loop (and the next question) re-reads it
            // from the cache instead of paying for it again. Tools + the static prompt are cached by the block above.
            .cacheControl(CacheControlEphemeral.builder().build())
            .addTool(WebSearchTool20260209.builder().maxUses(3L).build())
            // Server-side fallback: if a safety classifier declines, the API retries on a suitable model.
            .putAdditionalHeader("anthropic-beta", "server-side-fallback-2026-07-01")
            .putAdditionalBodyProperty("fallbacks", JsonValue.from("default"))
        NativeTools.claudeTools().forEach { builder.addTool(it) }
        return builder.build()
    }

    private fun dynamicPrompt(): String {
        val now = SimpleDateFormat("EEEE d MMMM yyyy, HH:mm", Locale.getDefault()).format(Date())
        return listOfNotNull(
            "The current date and time is $now.",
            com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Assistive.promptBlock().ifBlank { null },
            Memory.promptBlock().ifBlank { null },
            com.meta.wearable.dat.externalsampleapps.cameraaccess.sa.SaFirst.promptBlock(),
            SettingsManager.userPrompt.trim().ifBlank { null },
        ).joinToString("\n\n")
    }

    companion object {
        private const val MAX_HISTORY = 24
        const val DEFAULT_MODEL = "claude-opus-5-5"

        private val STATIC_PROMPT = """You are Ubuntu Vision, a voice assistant on the user's smart glasses (or phone camera). Your replies are spoken aloud: answer conversationally and briefly (one to three short sentences unless asked for more), with no markdown, lists, emoji or URLs. When an image is attached, it is what the user is looking at right now.
Use web search for anything current or that you're not sure of, and answer from the results.
${NativeTools.PROMPT_GUIDE}
${com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.Untrusted.PROMPT}"""
    }
}

/** Buffers streamed text and emits whole sentences (for speaking while the reply is still coming). */
internal class SentenceSplitter(private val emit: (String) -> Unit) {
    private val buf = StringBuilder()
    fun add(delta: String) {
        buf.append(delta)
        while (true) {
            val m = END.find(buf) ?: break
            val sentence = buf.substring(0, m.range.first + 1).trim()
            buf.delete(0, m.range.last + 1)
            if (sentence.isNotEmpty()) emit(sentence)
        }
    }
    fun flush() { buf.toString().trim().takeIf { it.isNotEmpty() }?.let(emit); buf.setLength(0) }
    /** Hands what is buffered to [sink] instead of [emit] (e.g. drop it on an interruption) and clears it. */
    fun flushInto(sink: (String) -> Unit) { buf.toString().trim().takeIf { it.isNotEmpty() }?.let(sink); buf.setLength(0) }
    private companion object { val END = Regex("""[.!?](?=\s)|\n+""") }
}

/** NativeTools definitions in the Claude Java SDK's Tool format. */
fun NativeTools.claudeTools(): List<Tool> = openAISpecs().map { spec ->
    val fn = spec.getJSONObject("function")
    val params = fn.getJSONObject("parameters")
    val props = params.optJSONObject("properties") ?: JSONObject()
    val propsBuilder = Tool.InputSchema.Properties.builder()
    props.keys().forEach { key -> propsBuilder.putAdditionalProperty(key, JsonValue.from(toPlain(props.getJSONObject(key)))) }
    val required = params.optJSONArray("required")?.let { arr -> (0 until arr.length()).map { arr.getString(it) } } ?: emptyList()
    Tool.builder()
        .name(fn.getString("name"))
        .description(fn.getString("description"))
        .inputSchema(Tool.InputSchema.builder().properties(propsBuilder.build()).required(required).build())
        .build()
}

private fun toPlain(v: Any?): Any? = when (v) {
    is JSONObject -> v.keys().asSequence().associateWith { toPlain(v.get(it)) }
    is JSONArray -> (0 until v.length()).map { toPlain(v.get(it)) }
    JSONObject.NULL -> null
    else -> v
}

/** One-off text with Claude (meeting summaries, online translation, look-and-do) via the official SDK. */
object ClaudeText {
    private var cached: Pair<String, AnthropicClient>? = null

    private fun client(): AnthropicClient {
        val key = SettingsManager.claudeAPIKey
        cached?.let { if (it.first == key) return it.second }
        return AnthropicOkHttpClient.builder().apiKey(key).build().also { cached = key to it }
    }

    /** Blocking; call off the main thread. [imageB64] is an optional JPEG. */
    fun complete(system: String, prompt: String, imageB64: String?): String {
        val blocks = mutableListOf<ContentBlockParam>()
        if (imageB64 != null) {
            blocks += ContentBlockParam.ofImage(ImageBlockParam.builder()
                .source(Base64ImageSource.builder().data(imageB64).mediaType(Base64ImageSource.MediaType.IMAGE_JPEG).build()).build())
        }
        blocks += ContentBlockParam.ofText(TextBlockParam.builder().text(prompt).build())
        val response = client().messages().create(
            MessageCreateParams.builder()
                .model(SettingsManager.claudeModel)
                .maxTokens(16000L)
                .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build())
                .system(system)
                .addMessage(MessageParam.ofUserOfContentBlockParams(blocks))
                .putAdditionalHeader("anthropic-beta", "server-side-fallback-2026-07-01")
                .putAdditionalBodyProperty("fallbacks", JsonValue.from("default"))
                .build()
        )
        if (response.stopReason().orElse(null) == StopReason.REFUSAL) throw IllegalStateException("Claude declined this request.")
        return response.content().mapNotNull { it.text().orElse(null)?.text() }.joinToString("").trim()
    }
}
