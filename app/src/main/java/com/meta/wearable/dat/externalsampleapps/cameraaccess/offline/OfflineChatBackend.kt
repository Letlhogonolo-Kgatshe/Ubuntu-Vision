package com.meta.wearable.dat.externalsampleapps.cameraaccess.offline

import android.graphics.Bitmap
import com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Assistive
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.ChatBackend
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.SentenceSplitter
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools

/**
 * The offline brain as a voice backend. It can use the simple phone tools (timers and reminders, notes and memories,
 * reading the calendar) when the model supports tool calling ([OfflinePhoneTools]); no camera yet.
 */
class OfflineChatBackend(private var firstNotice: String? = null) : ChatBackend {
    override val label = "Offline brain"
    override val offline = true

    override suspend fun reply(text: String, image: Bitmap?, onToolRunning: (String?) -> Unit, onSentence: ((String) -> Unit)?): String {
        val notice = firstNotice?.also { firstNotice = null; onSentence?.invoke(it) }
        if (OfflineBrain.brain.value !is OfflineBrain.Brain.Loaded) onToolRunning("Waking up the offline brain")
        val splitter = onSentence?.let { emit -> SentenceSplitter { s -> OfflineText.clean(s).takeIf { it.isNotEmpty() }?.let(emit) } }
        var started = false
        // For the guards' relative-time check ("in 20 minutes"), as the cloud backends do.
        NativeTools.setLastCommand(text)
        OfflinePhoneTools.onRunning = onToolRunning
        val reply = try {
            OfflineBrain.ask(text, { caps -> prompt(tools = caps.tools) }, tools = OfflinePhoneTools.all) { piece ->
                if (!started) { started = true; onToolRunning(null) }
                splitter?.add(piece)
            }
        } finally {
            OfflinePhoneTools.onRunning = null
        }
        splitter?.flush()
        val answer = OfflineText.clean(reply).ifEmpty { "Sorry, I didn't get an answer for that." }
        return if (notice != null) "$notice $answer" else answer
    }

    override fun reset() = OfflineBrain.resetConversation()

    companion object {
        fun prompt(tools: Boolean = false) = OfflineText.systemPrompt(SettingsManager.userPrompt, Assistive.promptBlock(), tools = tools)
    }
}

/**
 * Automatic fallback (TODO_NEXT §7): a cloud backend that, when there's no signal or the cloud is busy, answers
 * short questions with the offline brain and says so. Long requests and real errors (a wrong key) still fail.
 */
class FallbackBackend(private val cloud: ChatBackend) : ChatBackend {
    override val label get() = cloud.label
    private val local = OfflineChatBackend()

    private fun canFallBack(text: String) =
        SettingsManager.offlineFallback && OfflineBrain.isInstalled() && OfflineText.isShortQuestion(text)

    override suspend fun reply(text: String, image: Bitmap?, onToolRunning: (String?) -> Unit, onSentence: ((String) -> Unit)?): String {
        // No internet at all: don't wait for the cloud's timeout.
        if (!OfflineBrain.online() && canFallBack(text)) return offline(text, onToolRunning, onSentence)
        var spoke = false
        return try {
            cloud.reply(text, image, onToolRunning, onSentence?.let { emit -> { s: String -> spoke = true; emit(s) } })
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            // Half an answer was already spoken: don't start a second one on top.
            if (spoke || !canFallBack(text) || !OfflineText.isCloudUnavailable(e)) throw e
            offline(text, onToolRunning, onSentence)
        }
    }

    private suspend fun offline(text: String, onToolRunning: (String?) -> Unit, onSentence: ((String) -> Unit)?): String {
        onSentence?.invoke(OfflineText.FALLBACK_NOTICE)
        val answer = local.reply(text, null, onToolRunning, onSentence)
        return "${OfflineText.FALLBACK_NOTICE} $answer"
    }

    override fun reset() { cloud.reset(); local.reset() }
}
