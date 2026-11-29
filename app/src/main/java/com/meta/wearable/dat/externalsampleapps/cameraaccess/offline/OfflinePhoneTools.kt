package com.meta.wearable.dat.externalsampleapps.cameraaccess.offline

import android.util.Log
import com.google.ai.edge.litertlm.OpenApiTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

/**
 * The phone tools the offline brain can call through LiteRT-LM's tool calling (TODO_NEXT §5): timers and reminders,
 * notes and memories, and reading the calendar ([OfflineTools] has the list, the limits and the descriptions).
 *
 * LiteRT-LM calls [OpenApiTool.execute] itself while it answers. Every call goes through [NativeTools.execute], so
 * the safety guards (relative-time check, run-once for repeats) and the "What Ubuntu Vision did" log apply exactly
 * as for Gemini, Claude and OpenAI.
 */
internal object OfflinePhoneTools {
    private const val TAG = "OfflinePhoneTools"
    private const val TIMEOUT_MS = 20_000L

    /** The current turn's "tool running" line for the talk screen (set by [OfflineChatBackend] each turn). */
    @Volatile var onRunning: ((String?) -> Unit)? = null

    val all: List<OpenApiTool> by lazy { OfflineTools.NAMES.map(::PhoneTool) }

    private class PhoneTool(private val name: String) : OpenApiTool {
        override fun getToolDescriptionJsonString(): String = OfflineTools.DESCRIPTIONS.getValue(name)

        override fun execute(paramsJsonString: String): String {
            val args = runCatching { JSONObject(paramsJsonString) }.getOrElse { JSONObject() }
            OfflineTools.blockReason(name, args.optString("kind").ifBlank { null }, args.optString("action").ifBlank { null })
                ?.let { Log.d(TAG, "$name refused offline"); return it }
            onRunning?.invoke(OfflineTools.status(name))
            // LiteRT-LM waits for the answer on its own thread, so blocking here is what it expects.
            return try {
                runBlocking { withTimeout(TIMEOUT_MS) { NativeTools.execute(name, args, source = "Offline brain") } }
            } catch (e: TimeoutCancellationException) {
                "That took too long, so it may not have worked."
            } catch (e: Exception) {
                Log.w(TAG, "$name failed: ${e.javaClass.simpleName}")
                "That didn't work."
            } finally {
                onRunning?.invoke(null)
            }
        }
    }
}
