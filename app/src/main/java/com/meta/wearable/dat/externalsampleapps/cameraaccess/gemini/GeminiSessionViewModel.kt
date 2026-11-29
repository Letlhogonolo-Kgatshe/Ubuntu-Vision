package com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.ChatVoiceSession
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.CloudChat
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.ChatBackend
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.ClaudeBackend
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.OpenAICompatibleBackend
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.Speaker
import com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.FallbackBackend
import com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.OfflineBrain
import com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.OfflineChatBackend
import com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.OfflineText
import com.meta.wearable.dat.externalsampleapps.cameraaccess.faces.FaceRecognition
import com.meta.wearable.dat.externalsampleapps.cameraaccess.interpreter.Interpreter
import com.meta.wearable.dat.externalsampleapps.cameraaccess.memory.Memory
import com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings.MeetingRecorder
import com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings.StartMeetingTool
import com.meta.wearable.dat.externalsampleapps.cameraaccess.history.ConversationStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.openclaw.OpenClawBridge
import com.meta.wearable.dat.externalsampleapps.cameraaccess.openclaw.OpenClawEventClient
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.openclaw.OpenClawConnectionState
import com.meta.wearable.dat.externalsampleapps.cameraaccess.openclaw.ToolCallRouter
import com.meta.wearable.dat.externalsampleapps.cameraaccess.openclaw.ToolCallStatus
import com.meta.wearable.dat.externalsampleapps.cameraaccess.stream.StreamingMode
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NativeTools
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.CameraFrame
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class GeminiUiState(
    val isGeminiActive: Boolean = false,
    val connectionState: GeminiConnectionState = GeminiConnectionState.Disconnected,
    val isModelSpeaking: Boolean = false,
    val errorMessage: String? = null,
    val userTranscript: String = "",
    val aiTranscript: String = "",
    val toolCallStatus: ToolCallStatus = ToolCallStatus.Idle,
    val openClawConnectionState: OpenClawConnectionState = OpenClawConnectionState.NotConfigured,
    /** Chat backends with the wake word on: listening, but waiting for "Ok Vision". */
    val awaitingWakeWord: Boolean = false,
)

class GeminiSessionViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        private const val TAG = "GeminiSessionVM"
    }

    private val _uiState = MutableStateFlow(GeminiUiState())
    val uiState: StateFlow<GeminiUiState> = _uiState.asStateFlow()

    private val geminiService = GeminiLiveService()
    private val openClawBridge = OpenClawBridge()
    private var toolCallRouter: ToolCallRouter? = null
    private val audioManager = AudioManager()
    private val eventClient = OpenClawEventClient()
    private var lastVideoFrameTime: Long = 0
    private var stateObservationJob: Job? = null
    private var glanceJob: Job? = null

    // Turn-based cloud backends (OpenAI / Claude)
    private var chatSession: ChatVoiceSession? = null
    @Volatile private var latestFrame: Bitmap? = null

    var streamingMode: StreamingMode = StreamingMode.GLASSES

    init {
        Speaker.init(application)
        // Talk screen opened with the offline brain chosen: load Gemma now, so the first answer doesn't wait for it.
        OfflineBrain.init(application)
        if (SettingsManager.aiBackend == SettingsManager.BACKEND_OFFLINE) OfflineBrain.preload()
        MeetingRecorder.speak = { Speaker.say(it) }
        FaceRecognition.frameProvider = { com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.CameraPrivacy.allow(latestFrame) }
        CameraFrame.provider = { com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.CameraPrivacy.allow(latestFrame) }
        // The interpreter needs the mic: end the assistant conversation and any meeting notes first.
        Interpreter.releaseMic = {
            if (_uiState.value.isGeminiActive) stopSession()
            if (MeetingRecorder.state.value.isRecording) MeetingRecorder.stop()
        }
        // The AI asked to start meeting notes (start_meeting_notes tool): let it say so, then switch.
        StartMeetingTool.onStartRequested = {
            viewModelScope.launch {
                delay(3500)
                startMeeting()
            }
        }
    }

    /** Ends the AI conversation and starts transcribing a meeting. */
    fun startMeeting() {
        if (MeetingRecorder.state.value.isRecording) return
        if (_uiState.value.isGeminiActive) stopSession()
        // Reminder to tell people (docs/SECURITY.md, threat 6): recording others without saying so isn't fair to them.
        Speaker.say("Taking notes. Please let everyone here know you're recording. Say stop taking notes when you're done.")
        viewModelScope.launch {
            delay(4000) // let the prompt finish so it isn't transcribed
            MeetingRecorder.start(getApplication())
        }
    }

    fun stopMeeting() = MeetingRecorder.stop()

    fun startSession() {
        if (MeetingRecorder.state.value.isRecording) {
            _uiState.value = _uiState.value.copy(errorMessage = "Stop the meeting notes first.")
            return
        }
        if (_uiState.value.isGeminiActive) return
        com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.AudioRouting.forSession(getApplication(), glasses = streamingMode == StreamingMode.GLASSES)
        sessionStartedAt = System.currentTimeMillis()

        if (SettingsManager.isChatBackend) {
            startChatSession()
            return
        }

        // Gemini Live with no internet: the offline brain takes the conversation (automatic fallback).
        if (SettingsManager.offlineFallback && OfflineBrain.isInstalled() && !OfflineBrain.online()) {
            startChatSession(forceOffline = true)
            return
        }

        if (!GeminiConfig.isConfigured) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Gemini API key not configured. Open Settings and add your key from https://aistudio.google.com/apikey"
            )
            return
        }

        _uiState.value = _uiState.value.copy(isGeminiActive = true)

        // Natural voice (owner, 28 Nov): with Sarah, Adam or Michael picked and downloaded, Gemini's own audio is not
        // played; the natural voice reads Gemini's live transcript sentence by sentence instead. Checked per reply,
        // so a change in the quick voice sheet applies from the next answer.
        fun naturalReads(): Boolean = !com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.QuickVoice.geminiSpeaksItself(
            SettingsManager.aiBackend, SettingsManager.voiceMode,
            com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.NaturalVoice.isInstalled())
        var replyNatural = naturalReads()
        val reader = com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.SentenceSplitter { sentence ->
            com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.NaturalVoice.say(sentence)
        }

        // Wire audio callbacks
        audioManager.onAudioCaptured = lambda@{ data ->
            // Phone mode: the natural voice reading an answer would be heard by the mic (echo), so wait until it's done.
            if (streamingMode == StreamingMode.PHONE && replyNatural && com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.SpeechFloor.isAppSpeaking) return@lambda
            // Phone mode: mute mic while model speaks to prevent echo
            if (streamingMode == StreamingMode.PHONE && geminiService.isModelSpeaking.value) return@lambda
            // A voice sample playing on the phone isn't the user talking.
            if (com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.SpeechFloor.micBlockedBySample) return@lambda
            geminiService.sendAudio(data)
        }

        geminiService.onAudioReceived = { data ->
            // One voice at a time: while the app speaks, Gemini's audio is dropped. With the natural voice, it's never played.
            if (!replyNatural && !com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.SpeechFloor.isAppSpeaking) audioManager.playAudio(data)
        }
        com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.SpeechFloor.onAppSpeechStart = { audioManager.stopPlayback() }
        com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.SpeechFloor.aiSessionActive = true

        geminiService.onInterrupted = {
            audioManager.stopPlayback()
            if (replyNatural) { reader.flushInto { }; com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.NaturalVoice.stop() }
            saveTurnToHistory()
        }

        geminiService.onTurnComplete = {
            if (replyNatural) reader.flush()
            replyNatural = naturalReads()
            saveTurnToHistory()
            _uiState.value = _uiState.value.copy(userTranscript = "")
        }

        geminiService.onInputTranscription = { text ->
            // Heat guard (hot): one look per question instead of continuous video, sent as the user starts speaking.
            if (pendingUserText.isEmpty() && com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.HeatGuard.level.value == com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.HeatGuard.Level.HOT && SettingsManager.videoStreamingEnabled &&
                !com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.CameraPrivacy.paused.value) {
                latestFrame?.let { geminiService.sendVideoFrame(downscale(it, 512)) }
            }
            pendingUserText.append(text)
            _uiState.value = _uiState.value.copy(
                userTranscript = _uiState.value.userTranscript + text,
                aiTranscript = ""
            )
        }

        geminiService.onOutputTranscription = { text ->
            if (replyNatural) reader.add(text)
            pendingAiText.append(text)
            _uiState.value = _uiState.value.copy(
                aiTranscript = _uiState.value.aiTranscript + text
            )
        }

        geminiService.onDisconnected = { reason ->
            if (_uiState.value.isGeminiActive) {
                stopSession()
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Connection lost: ${reason ?: "Unknown error"}"
                )
            }
        }

        // Check OpenClaw and start session
        viewModelScope.launch {
            if (SettingsManager.useOpenClaw) {
                openClawBridge.checkConnection()
                openClawBridge.resetSession()
            }

            // Wire tool call handling
            toolCallRouter = ToolCallRouter(openClawBridge, viewModelScope)

            geminiService.onToolCall = { toolCall ->
                for (call in toolCall.functionCalls) {
                    if (NativeTools.has(call.name)) {
                        // On-phone tool (timer, reminder, calendar, note, clipboard): run it here.
                        NativeTools.setLastCommand(pendingUserText.toString())
                        viewModelScope.launch {
                            val args = JSONObject()
                            call.args.forEach { (k, v) -> args.put(k, v ?: JSONObject.NULL) }
                            val result = NativeTools.execute(call.name, args)
                            ConversationStore.addToolMessage(call.name, result)
                            geminiService.sendToolResponse(JSONObject().put("toolResponse", JSONObject()
                                .put("functionResponses", JSONArray().put(JSONObject()
                                    .put("id", call.id)
                                    .put("name", call.name)
                                    .put("response", JSONObject().put("result", result))))))
                        }
                    } else {
                        toolCallRouter?.handleToolCall(call) { response ->
                            geminiService.sendToolResponse(response)
                        }
                    }
                }
            }

            geminiService.onToolCallCancellation = { cancellation ->
                toolCallRouter?.cancelToolCalls(cancellation.ids)
            }

            // Assistive mode: periodic glance checks while connected and quiet.
            val glance = com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Assistive.glanceSeconds
            if (glance > 0) glanceJob = viewModelScope.launch {
                while (isActive) {
                    delay(glance * 1000L)
                    if (geminiService.connectionState.value == GeminiConnectionState.Ready && !geminiService.isModelSpeaking.value) {
                        geminiService.sendTextMessage(com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Assistive.GLANCE_PROMPT)
                    }
                }
            }

            // Observe service state
            stateObservationJob = viewModelScope.launch {
                while (isActive) {
                    delay(100)
                    _uiState.value = _uiState.value.copy(
                        connectionState = geminiService.connectionState.value,
                        isModelSpeaking = geminiService.isModelSpeaking.value,
                        toolCallStatus = openClawBridge.lastToolCallStatus.value,
                        openClawConnectionState = openClawBridge.connectionState.value,
                    )
                }
            }

            // Connect to Gemini
            geminiService.connect { setupOk ->
                if (!setupOk) {
                    val msg = when (val state = geminiService.connectionState.value) {
                        is GeminiConnectionState.Error -> state.message
                        else -> "Failed to connect to Gemini"
                    }
                    _uiState.value = _uiState.value.copy(errorMessage = msg)
                    geminiService.disconnect()
                    stateObservationJob?.cancel()
                    _uiState.value = _uiState.value.copy(
                        isGeminiActive = false,
                        connectionState = GeminiConnectionState.Disconnected
                    )
                    return@connect
                }

                com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Feedback.cue(getApplication(), com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Feedback.Cue.START)
                // Start mic capture
                try {
                    audioManager.startCapture()
                } catch (e: Exception) {
                    _uiState.value = _uiState.value.copy(
                        errorMessage = "Mic capture failed: ${e.message}"
                    )
                    geminiService.disconnect()
                    stateObservationJob?.cancel()
                    _uiState.value = _uiState.value.copy(
                        isGeminiActive = false,
                        connectionState = GeminiConnectionState.Disconnected
                    )
                }

                // Connect to OpenClaw event stream for proactive notifications
                if (SettingsManager.useOpenClaw && SettingsManager.proactiveNotificationsEnabled) {
                    eventClient.onNotification = { text ->
                        val state = _uiState.value
                        if (state.isGeminiActive && state.connectionState == GeminiConnectionState.Ready) {
                            geminiService.sendTextMessage(text)
                        }
                    }
                    eventClient.connect()
                }
            }
        }
    }

    // Transcript text for the current turn, saved to history when the turn ends.
    private val pendingUserText = StringBuilder()
    private val pendingAiText = StringBuilder()

    private fun saveTurnToHistory() {
        val user = pendingUserText.toString()
        val ai = pendingAiText.toString()
        pendingUserText.clear()
        pendingAiText.clear()
        if (user.isNotBlank()) ConversationStore.addUserMessage(user)
        if (ai.isNotBlank()) ConversationStore.addAssistantMessage(ai)
    }

    private fun startChatSession(forceOffline: Boolean = false) {
        val offline = forceOffline || SettingsManager.aiBackend == SettingsManager.BACKEND_OFFLINE
        if (offline && !OfflineBrain.isInstalled()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Download the offline brain in Settings, AI & voice first (Wi-Fi, ${OfflineText.size(OfflineBrain.MODEL_BYTES)}).")
            return
        }
        val endpoint: ChatBackend? = when {
            // Fell back from Gemini Live: the first answer says why it's shorter.
            offline -> OfflineChatBackend(firstNotice = if (forceOffline) "No signal, so I'm answering offline." else null)
            SettingsManager.aiBackend == SettingsManager.BACKEND_CLAUDE -> SettingsManager.claudeAPIKey.takeIf { it.isNotBlank() }
                ?.let { ClaudeBackend(it, SettingsManager.claudeModel) }
            else -> CloudChat.endpointFor(SettingsManager.BACKEND_OPENAI)?.let { OpenAICompatibleBackend(it) }
        }?.let { if (offline) it else FallbackBackend(it) }
        if (endpoint == null) {
            val what = if (SettingsManager.aiBackend == SettingsManager.BACKEND_CLAUDE) "your Anthropic (Claude) API key" else "an OpenAI API key"
            _uiState.value = _uiState.value.copy(errorMessage = "Add $what in Settings first.")
            return
        }

        _uiState.value = _uiState.value.copy(
            isGeminiActive = true,
            connectionState = GeminiConnectionState.Connecting,
        )
        endpoint.reset()

        if (offline) {
            OfflineBrain.inUse = true
            OfflineBrain.preload()
        }
        com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Feedback.cue(getApplication(), com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Feedback.Cue.START)
        val session = ChatVoiceSession(getApplication(), viewModelScope, endpoint) { com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.CameraPrivacy.allow(latestFrame) }
        session.onPhase = { phase ->
            _uiState.value = _uiState.value.copy(
                connectionState = if (phase == ChatVoiceSession.Phase.STARTING) GeminiConnectionState.Connecting
                    else GeminiConnectionState.Ready,
                isModelSpeaking = phase == ChatVoiceSession.Phase.SPEAKING,
                toolCallStatus = if (phase == ChatVoiceSession.Phase.THINKING) ToolCallStatus.Executing(endpoint.label)
                    else ToolCallStatus.Idle,
                awaitingWakeWord = phase == ChatVoiceSession.Phase.WAITING_WAKE,
            )
        }
        session.onUserText = { text, final ->
            _uiState.value = _uiState.value.copy(userTranscript = text, aiTranscript = "")
            if (final) ConversationStore.addUserMessage(text)
        }
        session.onReply = { reply ->
            _uiState.value = _uiState.value.copy(aiTranscript = reply)
            ConversationStore.addAssistantMessage(reply)
        }
        session.onToolStatus = { status ->
            _uiState.value = _uiState.value.copy(
                toolCallStatus = if (status != null) ToolCallStatus.Executing(status) else ToolCallStatus.Executing(endpoint.label)
            )
        }
        session.onError = { msg -> _uiState.value = _uiState.value.copy(errorMessage = msg) }
        session.onStartMeeting = { startMeeting() }
        chatSession = session
        session.start()
    }

    /** Tap on the orb while the assistant is talking: stop speaking and listen (chat backends). */
    fun interruptChat() {
        chatSession?.interrupt()
    }

    /** When the current assistant session began (0 = none), for learning memories at the end. */
    private var sessionStartedAt = 0L

    fun stopSession() {
        // Ending the session also ends anything the app is reading aloud.
        Speaker.stop()
        com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.SpeechFloor.aiSessionActive = false
        if (_uiState.value.isGeminiActive) com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Feedback.cue(getApplication(), com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Feedback.Cue.STOP)
        glanceJob?.cancel(); glanceJob = null
        com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.AudioRouting.reset(getApplication())
        chatSession?.stop()
        chatSession = null
        OfflineBrain.inUse = false
        CloudChat.clearContext()
        saveTurnToHistory()
        // Long-term memory: pick up facts from what was said in this session (runs in the background).
        if (sessionStartedAt > 0) {
            val since = sessionStartedAt
            sessionStartedAt = 0
            Memory.learnFrom(ConversationStore.conversations.value.flatMap { it.messages }.filter { it.timestamp >= since }.sortedBy { it.timestamp })
        }
        eventClient.disconnect()
        toolCallRouter?.cancelAll()
        toolCallRouter = null
        com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.SpeechFloor.onAppSpeechStart = null
        audioManager.stopCapture()
        geminiService.disconnect()
        stateObservationJob?.cancel()
        stateObservationJob = null
        _uiState.value = GeminiUiState()
    }

    private fun downscale(b: Bitmap, max: Int): Bitmap {
        if (b.width <= max && b.height <= max) return b
        val s = max.toFloat() / maxOf(b.width, b.height)
        return Bitmap.createScaledBitmap(b, (b.width * s).toInt(), (b.height * s).toInt(), true)
    }

    fun sendVideoFrameIfThrottled(bitmap: Bitmap) {
        // Privacy pause: nothing leaves the camera, not even to on-phone features.
        if (com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.CameraPrivacy.paused.value) { latestFrame = null; return }
        // Keep the newest frame for on-demand use (chat backends' photos, face recognition).
        latestFrame = bitmap
        com.meta.wearable.dat.externalsampleapps.cameraaccess.everyday.ObjectMemory.offer(bitmap)
        if (!SettingsManager.videoStreamingEnabled) return
        // Chat backends send a frame only when the user asks about what they see.
        if (chatSession != null) return
        if (!_uiState.value.isGeminiActive) return
        if (_uiState.value.connectionState != GeminiConnectionState.Ready) return
        // Heat guard: hot = no continuous video (one snapshot when the user starts speaking, see onInputTranscription);
        // warm = Data saver's pace.
        val heat = com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.HeatGuard.level.value
        if (heat == com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.HeatGuard.Level.HOT) return
        val now = System.currentTimeMillis()
        // Data saver: one smaller frame every 3 s instead of one a second (~85% less video data).
        val saver = SettingsManager.dataSaverNow || heat == com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.HeatGuard.Level.WARM
        if (now - lastVideoFrameTime < (if (saver) 3000L else GeminiConfig.VIDEO_FRAME_INTERVAL_MS)) return
        lastVideoFrameTime = now
        geminiService.sendVideoFrame(downscale(bitmap, if (saver) 512 else 1024))
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    override fun onCleared() {
        super.onCleared()
        stopSession()
        // Talk screen closed: give Gemma's 2 GB back.
        OfflineBrain.unload()
        StartMeetingTool.onStartRequested = null
        FaceRecognition.frameProvider = null
        CameraFrame.provider = null
        Interpreter.releaseMic = null
        latestFrame = null
        // Leaving the camera screen ends meeting notes too (the summary is still written).
        if (MeetingRecorder.state.value.isRecording) MeetingRecorder.stop()
    }
}
