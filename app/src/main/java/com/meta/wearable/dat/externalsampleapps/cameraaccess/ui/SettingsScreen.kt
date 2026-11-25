package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Translate
import androidx.compose.runtime.rememberCoroutineScope
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.meta.wearable.dat.externalsampleapps.cameraaccess.MainActivity
import com.meta.wearable.dat.externalsampleapps.cameraaccess.faces.FaceRecognition
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.CloudChat
import kotlinx.coroutines.launch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var geminiAPIKey by remember { mutableStateOf(SettingsManager.geminiAPIKey) }
    var systemPrompt by remember { mutableStateOf(SettingsManager.geminiSystemPrompt) }
    var openClawHost by remember { mutableStateOf(SettingsManager.openClawHost) }
    var openClawPort by remember { mutableStateOf(SettingsManager.openClawPort.toString()) }
    var openClawHookToken by remember { mutableStateOf(SettingsManager.openClawHookToken) }
    var openClawGatewayToken by remember { mutableStateOf(SettingsManager.openClawGatewayToken) }
    var webrtcSignalingURL by remember { mutableStateOf(SettingsManager.webrtcSignalingURL) }
    var videoStreamingEnabled by remember { mutableStateOf(SettingsManager.videoStreamingEnabled) }
    var proactiveNotificationsEnabled by remember { mutableStateOf(SettingsManager.proactiveNotificationsEnabled) }
    var showResetDialog by remember { mutableStateOf(false) }
    var aiBackend by remember { mutableStateOf(SettingsManager.aiBackend) }
    var geminiVoice by remember { mutableStateOf(SettingsManager.geminiVoice) }
    var voiceMenuOpen by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showMeetings by remember { mutableStateOf(false) }
    var showLanguages by remember { mutableStateOf(false) }
    var openAIAPIKey by remember { mutableStateOf(SettingsManager.openAIAPIKey) }
    var openAIBaseURL by remember { mutableStateOf(SettingsManager.openAIBaseURL) }
    var openAIModel by remember { mutableStateOf(SettingsManager.openAIModel) }
    var grokAPIKey by remember { mutableStateOf(SettingsManager.grokAPIKey) }
    var grokModel by remember { mutableStateOf(SettingsManager.grokModel) }
    var hermesServerURL by remember { mutableStateOf(SettingsManager.hermesServerURL) }
    var hermesAPIKey by remember { mutableStateOf(SettingsManager.hermesAPIKey) }
    var tavilyAPIKey by remember { mutableStateOf(SettingsManager.tavilyAPIKey) }
    var userPrompt by remember { mutableStateOf(SettingsManager.userPrompt) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var wakeWordEnabled by remember { mutableStateOf(SettingsManager.wakeWordEnabled) }
    var wakeWord by remember { mutableStateOf(SettingsManager.wakeWord) }
    var toolPermissionResult by remember { mutableStateOf<String?>(null) }
    val toolPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val denied = result.filterValues { !it }.keys.map { it.substringAfterLast('.').lowercase().replace('_', ' ') }
        toolPermissionResult = if (denied.isEmpty()) "All phone tools allowed."
            else "Not allowed: ${denied.joinToString(", ")}. You can change this in Android Settings > Apps > OpenVision."
    }
    val scope = rememberCoroutineScope()
    val knownFaces by FaceRecognition.known.collectAsStateWithLifecycle()

    fun save() {
        SettingsManager.aiBackend = aiBackend
        SettingsManager.geminiVoice = geminiVoice
        SettingsManager.openAIAPIKey = openAIAPIKey.trim()
        SettingsManager.openAIBaseURL = openAIBaseURL.trim()
        SettingsManager.openAIModel = openAIModel.trim()
        SettingsManager.grokAPIKey = grokAPIKey.trim()
        SettingsManager.grokModel = grokModel.trim()
        SettingsManager.hermesServerURL = hermesServerURL.trim()
        SettingsManager.hermesAPIKey = hermesAPIKey.trim()
        SettingsManager.tavilyAPIKey = tavilyAPIKey.trim()
        SettingsManager.userPrompt = userPrompt.trim()
        SettingsManager.wakeWordEnabled = wakeWordEnabled
        SettingsManager.wakeWord = wakeWord.trim()
        SettingsManager.geminiAPIKey = geminiAPIKey.trim()
        SettingsManager.geminiSystemPrompt = systemPrompt.trim()
        SettingsManager.openClawHost = openClawHost.trim()
        openClawPort.trim().toIntOrNull()?.let { SettingsManager.openClawPort = it }
        SettingsManager.openClawHookToken = openClawHookToken.trim()
        SettingsManager.openClawGatewayToken = openClawGatewayToken.trim()
        SettingsManager.webrtcSignalingURL = webrtcSignalingURL.trim()
        SettingsManager.videoStreamingEnabled = videoStreamingEnabled
        SettingsManager.proactiveNotificationsEnabled = proactiveNotificationsEnabled
    }

    fun reload() {
        aiBackend = SettingsManager.aiBackend
        geminiVoice = SettingsManager.geminiVoice
        openAIAPIKey = SettingsManager.openAIAPIKey
        openAIBaseURL = SettingsManager.openAIBaseURL
        openAIModel = SettingsManager.openAIModel
        grokAPIKey = SettingsManager.grokAPIKey
        grokModel = SettingsManager.grokModel
        hermesServerURL = SettingsManager.hermesServerURL
        hermesAPIKey = SettingsManager.hermesAPIKey
        tavilyAPIKey = SettingsManager.tavilyAPIKey
        userPrompt = SettingsManager.userPrompt
        wakeWordEnabled = SettingsManager.wakeWordEnabled
        wakeWord = SettingsManager.wakeWord
        geminiAPIKey = SettingsManager.geminiAPIKey
        systemPrompt = SettingsManager.geminiSystemPrompt
        openClawHost = SettingsManager.openClawHost
        openClawPort = SettingsManager.openClawPort.toString()
        openClawHookToken = SettingsManager.openClawHookToken
        openClawGatewayToken = SettingsManager.openClawGatewayToken
        webrtcSignalingURL = SettingsManager.webrtcSignalingURL
        videoStreamingEnabled = SettingsManager.videoStreamingEnabled
        proactiveNotificationsEnabled = SettingsManager.proactiveNotificationsEnabled
    }

    if (showHistory) {
        HistoryScreen(onBack = { showHistory = false })
        return
    }
    if (showLanguages) {
        LanguagesScreen(onBack = { showLanguages = false })
        return
    }
    if (showMeetings) {
        MeetingsScreen(onBack = { showMeetings = false })
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Settings") },
            navigationIcon = {
                IconButton(onClick = {
                    save()
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(onClick = { showLanguages = true }) {
                    Icon(Icons.Default.Translate, contentDescription = "Languages")
                }
                IconButton(onClick = { showMeetings = true }) {
                    Icon(Icons.Default.EventNote, contentDescription = "Meetings")
                }
                IconButton(onClick = { showHistory = true }) {
                    Icon(Icons.Default.History, contentDescription = "Conversation history")
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // AI backend (OpenVision)
            SectionHeader("AI Backend")
            BackendOption(
                title = "Gemini Live",
                summary = "Real-time voice + vision. Only needs a Gemini API key.",
                selected = aiBackend == SettingsManager.BACKEND_GEMINI_LIVE,
                onSelect = { aiBackend = SettingsManager.BACKEND_GEMINI_LIVE },
            )
            BackendOption(
                title = "OpenClaw",
                summary = "Gemini Live plus OpenClaw tools: messages, web search, lists, smart home. Needs an OpenClaw gateway.",
                selected = aiBackend == SettingsManager.BACKEND_OPENCLAW,
                onSelect = { aiBackend = SettingsManager.BACKEND_OPENCLAW },
            )
            BackendOption(
                title = "OpenAI",
                summary = "GPT models (or any OpenAI-compatible server) with web search. Turn-based: speak, then it answers.",
                selected = aiBackend == SettingsManager.BACKEND_OPENAI,
                onSelect = { aiBackend = SettingsManager.BACKEND_OPENAI },
            )
            BackendOption(
                title = "Grok",
                summary = "xAI's Grok with web search. Needs an xAI API key.",
                selected = aiBackend == SettingsManager.BACKEND_GROK,
                onSelect = { aiBackend = SettingsManager.BACKEND_GROK },
            )
            BackendOption(
                title = "Hermes",
                summary = "Your own Hermes Agent server: its tools, memory and skills.",
                selected = aiBackend == SettingsManager.BACKEND_HERMES,
                onSelect = { aiBackend = SettingsManager.BACKEND_HERMES },
            )

            val isChat = aiBackend == SettingsManager.BACKEND_OPENAI ||
                aiBackend == SettingsManager.BACKEND_GROK || aiBackend == SettingsManager.BACKEND_HERMES

            if (aiBackend == SettingsManager.BACKEND_OPENAI) {
                SectionHeader("OpenAI")
                MonoTextField(openAIAPIKey, { openAIAPIKey = it }, "API Key", "sk-...")
                MonoTextField(openAIModel, { openAIModel = it }, "Model", "gpt-4o-mini")
                MonoTextField(openAIBaseURL, { openAIBaseURL = it }, "Base URL", "https://api.openai.com/v1", KeyboardType.Uri)
            }
            if (aiBackend == SettingsManager.BACKEND_GROK) {
                SectionHeader("Grok (xAI)")
                MonoTextField(grokAPIKey, { grokAPIKey = it }, "API Key", "xai-...")
                MonoTextField(grokModel, { grokModel = it }, "Model", SettingsManager.DEFAULT_GROK_MODEL)
            }
            if (aiBackend == SettingsManager.BACKEND_HERMES) {
                SectionHeader("Hermes")
                MonoTextField(hermesServerURL, { hermesServerURL = it }, "Server URL", "https://hermes.example.com", KeyboardType.Uri)
                MonoTextField(hermesAPIKey, { hermesAPIKey = it }, "API key (API_SERVER_KEY)", "Server key")
                if (hermesServerURL.trim().startsWith("http://")) {
                    Text(
                        "Warning: plain http sends your key unencrypted, and it controls Hermes' tools. Use https or a private network like Tailscale.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            if (isChat) {
                OutlinedButton(onClick = {
                    save()
                    testResult = "Testing…"
                    scope.launch {
                        val ep = CloudChat.endpointFor(aiBackend)
                        testResult = if (ep == null) "Fill in the fields above first." else CloudChat.test(ep)
                    }
                }) { Text("Test connection") }
                testResult?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

                if (aiBackend != SettingsManager.BACKEND_HERMES) {
                    SectionHeader("Web Search")
                    Text(
                        "Free DuckDuckGo search is built in. A Tavily key gives better live results (news, prices, scores).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    MonoTextField(tavilyAPIKey, { tavilyAPIKey = it }, "Tavily API key (optional)", "tvly-...")
                }

                SectionHeader("Wake Word")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Hands-free wake word", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Only answer when you start with the wake word. Follow-ups within 20 seconds don't need it. Say \"stop\" or \"goodbye\" to end the follow-up window.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = wakeWordEnabled, onCheckedChange = { wakeWordEnabled = it })
                }
                if (wakeWordEnabled) {
                    MonoTextField(wakeWord, { wakeWord = it }, "Wake word", "Ok Vision")
                }

                SectionHeader("Custom Instructions")
                OutlinedTextField(
                    value = userPrompt,
                    onValueChange = { userPrompt = it },
                    label = { Text("Added to the assistant's instructions (optional)") },
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                )
                Text(
                    "Voice uses your phone's speech recognition and text-to-speech.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!isChat) {
            SectionHeader("Voice")
            Box {
                OutlinedButton(onClick = { voiceMenuOpen = true }) { Text("Gemini voice: $geminiVoice") }
                DropdownMenu(expanded = voiceMenuOpen, onDismissRequest = { voiceMenuOpen = false }) {
                    SettingsManager.GEMINI_VOICES.forEach { v ->
                        DropdownMenuItem(text = { Text(v) }, onClick = { geminiVoice = v; voiceMenuOpen = false })
                    }
                }
            }

            // Gemini section
            SectionHeader("Gemini API")
            MonoTextField(
                value = geminiAPIKey,
                onValueChange = { geminiAPIKey = it },
                label = "API Key",
                placeholder = "Enter Gemini API key",
            )

            SectionHeader("System Prompt")
            OutlinedTextField(
                value = systemPrompt,
                onValueChange = { systemPrompt = it },
                label = { Text("System prompt") },
                modifier = Modifier.fillMaxWidth().height(200.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            )
            }

            // OpenClaw section (only relevant for the OpenClaw backend)
            if (aiBackend == SettingsManager.BACKEND_OPENCLAW) {
            SectionHeader("OpenClaw")
            MonoTextField(
                value = openClawHost,
                onValueChange = { openClawHost = it },
                label = "Host",
                placeholder = "http://your-mac.local",
                keyboardType = KeyboardType.Uri,
            )
            MonoTextField(
                value = openClawPort,
                onValueChange = { openClawPort = it },
                label = "Port",
                placeholder = "18789",
                keyboardType = KeyboardType.Number,
            )
            MonoTextField(
                value = openClawHookToken,
                onValueChange = { openClawHookToken = it },
                label = "Hook Token",
                placeholder = "Hook token",
            )
            MonoTextField(
                value = openClawGatewayToken,
                onValueChange = { openClawGatewayToken = it },
                label = "Gateway Token",
                placeholder = "Gateway auth token",
            )
            }

            // WebRTC section
            SectionHeader("WebRTC")
            MonoTextField(
                value = webrtcSignalingURL,
                onValueChange = { webrtcSignalingURL = it },
                label = "Signaling URL",
                placeholder = "wss://your-server.example.com",
                keyboardType = KeyboardType.Uri,
            )

            // Phone tools (timers, reminders, calendar, notes, clipboard)
            SectionHeader("Phone Tools")
            Text(
                "The assistant can set timers and Pomodoros, create reminders, read and add calendar events, save location-tagged notes and copy text. Works with Gemini Live, OpenClaw, OpenAI and Grok.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = { toolPermissionLauncher.launch(MainActivity.TOOL_PERMISSIONS) }) {
                Text("Allow phone tools")
            }
            toolPermissionResult?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

            // Known faces (on-device face recognition)
            SectionHeader("Known Faces")
            Text(
                "Say \"remember this person as Sara\" while they're in view, \"who is this?\" to recognise them. Faces are stored only on this phone. Only add people who have agreed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (knownFaces.isEmpty()) {
                Text("No one yet.", style = MaterialTheme.typography.bodyMedium)
            }
            knownFaces.forEach { face ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(face.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${face.samples.size} sample${if (face.samples.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { FaceRecognition.forgetId(face.id) }) { Text("Forget") }
                }
            }

            // Video
            SectionHeader("Video")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Column {
                    Text("Video Streaming", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Disable to save battery. Audio remains active.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = videoStreamingEnabled,
                    onCheckedChange = { videoStreamingEnabled = it },
                )
            }

            // Notifications
            SectionHeader("Notifications")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Column {
                    Text("Proactive Notifications", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Receive updates from OpenClaw spoken through glasses.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = proactiveNotificationsEnabled,
                    onCheckedChange = { proactiveNotificationsEnabled = it },
                )
            }

            // Reset
            TextButton(onClick = { showResetDialog = true }) {
                Text("Reset to Defaults", color = Color.Red)
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Settings") },
            text = { Text("This will reset all settings to the values built into the app.") },
            confirmButton = {
                TextButton(onClick = {
                    SettingsManager.resetAll()
                    reload()
                    showResetDialog = false
                }) {
                    Text("Reset", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun BackendOption(title: String, summary: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onSelect),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Column(Modifier.padding(start = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun MonoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        modifier = Modifier.fillMaxWidth(),
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
    )
}
