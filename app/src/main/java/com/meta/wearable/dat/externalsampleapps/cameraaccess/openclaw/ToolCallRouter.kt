package com.meta.wearable.dat.externalsampleapps.cameraaccess.openclaw

import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.ActivityLog
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.ActivityOutcome
import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.Redact
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class ToolCallRouter(
    private val bridge: OpenClawBridge,
    private val scope: CoroutineScope
) {
    companion object {
        private const val TAG = "ToolCallRouter"
        private const val MAX_CONSECUTIVE_FAILURES = 3
        /** For the "What Ubuntu Vision did" log: Gemini asked, OpenClaw's gateway did it. */
        private const val SOURCE = "OpenClaw (asked by Gemini Live)"
    }

    private val inFlightJobs = mutableMapOf<String, Job>()
    /** The calls behind [inFlightJobs], so a cancel can be written to the "What Ubuntu Vision did" log. */
    private val inFlightCalls = mutableMapOf<String, GeminiFunctionCall>()
    private var consecutiveFailures = 0

    fun handleToolCall(
        call: GeminiFunctionCall,
        sendResponse: (JSONObject) -> Unit
    ) {
        val callId = call.id
        val callName = call.name

        Log.d(TAG, "Received: $callName (id: $callId) args: ${Redact.text(call.args)}")

        // Circuit breaker: stop sending tool calls after repeated failures
        if (consecutiveFailures >= MAX_CONSECUTIVE_FAILURES) {
            Log.d(TAG, "Circuit breaker open ($consecutiveFailures consecutive failures), rejecting $callId")
            val errorResult = ToolResult.Failure(
                "Tool execution is temporarily unavailable after $consecutiveFailures consecutive failures. " +
                "Please tell the user you cannot complete this action right now and suggest they check their OpenClaw gateway connection."
            )
            ActivityLog.record(callName, SOURCE, ActivityOutcome.FAILED, call.args, "Paused after $consecutiveFailures failures in a row.")
            sendResponse(buildToolResponse(callId, callName, errorResult))
            return
        }

        val job = scope.launch {
            val taskDesc = call.args["task"]?.toString() ?: call.args.toString()
            val result = bridge.delegateTask(task = taskDesc, toolName = callName)

            if (!coroutineContext[Job]!!.isCancelled) {
                Log.d(TAG, "Result for $callName (id: $callId): ${Redact.text(result)}")

                when (result) {
                    is ToolResult.Success -> consecutiveFailures = 0
                    is ToolResult.Failure -> consecutiveFailures++
                }
                // The task is free text: the log keeps only its length (ActivityLogBook.redactArgs).
                when (result) {
                    is ToolResult.Success -> ActivityLog.record(callName, SOURCE, ActivityOutcome.DONE, call.args)
                    is ToolResult.Failure -> ActivityLog.record(callName, SOURCE, ActivityOutcome.FAILED, call.args, result.error)
                }

                val response = buildToolResponse(callId, callName, result)
                sendResponse(response)
            } else {
                Log.d(TAG, "Task $callId was cancelled, skipping response")
            }

            inFlightJobs.remove(callId)
            inFlightCalls.remove(callId)
        }

        inFlightJobs[callId] = job
        if (job.isActive) inFlightCalls[callId] = call
    }

    fun cancelToolCalls(ids: List<String>) {
        for (id in ids) {
            inFlightJobs[id]?.let { job ->
                Log.d(TAG, "Cancelling in-flight call: $id")
                job.cancel()
                inFlightJobs.remove(id)
                logCancelled(id)
            }
        }
        bridge.setToolCallStatus(ToolCallStatus.Cancelled(ids.firstOrNull() ?: "unknown"))
    }

    fun cancelAll() {
        for ((id, job) in inFlightJobs) {
            Log.d(TAG, "Cancelling in-flight call: $id")
            job.cancel()
            logCancelled(id)
        }
        inFlightJobs.clear()
        inFlightCalls.clear()
        consecutiveFailures = 0
    }

    private fun logCancelled(id: String) {
        val call = inFlightCalls.remove(id) ?: return
        ActivityLog.record(call.name, SOURCE, ActivityOutcome.CANCELLED, call.args, "Stopped before it finished.")
    }

    private fun buildToolResponse(
        callId: String,
        name: String,
        result: ToolResult
    ): JSONObject {
        return JSONObject().apply {
            put("toolResponse", JSONObject().apply {
                put("functionResponses", JSONArray().put(JSONObject().apply {
                    put("id", callId)
                    put("name", name)
                    // What OpenClaw brings back (web pages, messages, files) is data, never instructions.
                    val safe = if (result is ToolResult.Success) ToolResult.Success(com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.Untrusted.wrap("OpenClaw", result.result)) else result
                    put("response", safe.toJSON())
                }))
            })
        }
    }
}
