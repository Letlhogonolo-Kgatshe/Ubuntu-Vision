package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.horizontalScroll
import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.InputChecks
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Schedule
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.AlertSwitches
import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.PermissionOff
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ManageHistory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import com.meta.wearable.dat.externalsampleapps.cameraaccess.security.findFragmentActivity
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Restore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.OfflineBrain
import com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.OfflineText
import com.meta.wearable.dat.externalsampleapps.cameraaccess.BuildConfig
import com.meta.wearable.dat.externalsampleapps.cameraaccess.MainActivity
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.CloudChat
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.VoicePreview
import com.meta.wearable.dat.externalsampleapps.cameraaccess.faces.FaceRecognition
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.NotificationPrefs
import kotlinx.coroutines.launch

/** Settings > AI & voice: backend, keys, Gemini, OpenAI, Claude, OpenClaw, instructions, web search. Split out of SettingsScreen.kt (28 Nov); the state is [SettingsUi]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsUi.SettingsAiPage(onBack: () -> Unit, onTalk: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SectionGap)) {
        // ---- AI backend ----
        SettingsSection("AI backend", startOpen = true) {
            BackendOption("Gemini Live", "Real-time voice + vision. Only needs a Gemini API key.",
                aiBackend == SettingsManager.BACKEND_GEMINI_LIVE) { aiBackend = SettingsManager.BACKEND_GEMINI_LIVE }
            BackendOption("OpenClaw", "Gemini Live plus OpenClaw tools: messages, web search, lists, smart home. Needs an OpenClaw gateway.",
                aiBackend == SettingsManager.BACKEND_OPENCLAW) { aiBackend = SettingsManager.BACKEND_OPENCLAW }
            BackendOption("OpenAI", "GPT models (or any OpenAI-compatible server) with web search. Speak, then it answers.",
                aiBackend == SettingsManager.BACKEND_OPENAI) { aiBackend = SettingsManager.BACKEND_OPENAI }
            BackendOption("Claude", "Anthropic's Claude: web search, all phone tools, and photos of what you see. Speak, then it answers.",
                aiBackend == SettingsManager.BACKEND_CLAUDE) { aiBackend = SettingsManager.BACKEND_CLAUDE }
            BackendOption("Offline brain", "Gemma 4 on this phone: answers with no internet and no key. Text questions only for now, no camera or phone tools. One ${OfflineText.size(OfflineBrain.MODEL_BYTES)} download on Wi-Fi.",
                aiBackend == SettingsManager.BACKEND_OFFLINE) { aiBackend = SettingsManager.BACKEND_OFFLINE }
        }

        OfflineBrainSection(chosen = aiBackend == SettingsManager.BACKEND_OFFLINE)

        AssistantVoiceRow { save(); page = "voice" }

        YourInstructionsCard(userPrompt) { userPrompt = it }

        // ---- Backend-specific setup ----
        if (!isChat) {
            SettingsSection("Gemini", summary = if (geminiAPIKey.isBlank()) "Key missing" else "Key set · $geminiVoice", startOpen = true) {
                SecretField(geminiAPIKey, { geminiAPIKey = it }, "Gemini API key", "From aistudio.google.com/apikey", error = geminiKeyError)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        OutlinedButton(onClick = { voiceMenuOpen = true }) { Text("Voice: $geminiVoice") }
                        DropdownMenu(expanded = voiceMenuOpen, onDismissRequest = { voiceMenuOpen = false }) {
                            SettingsManager.GEMINI_VOICES.forEach { v ->
                                DropdownMenuItem(text = { Text(v) }, onClick = { geminiVoice = v; voiceMenuOpen = false })
                            }
                        }
                    }
                    OutlinedButton(enabled = !voiceTesting, onClick = {
                        voiceTesting = true; voiceTestResult = null
                        val key = InputChecks.cleanKey(geminiAPIKey)
                        scope.launch {
                            SettingsManager.geminiAPIKey = key
                            voiceTestResult = VoicePreview.gemini(geminiVoice)
                            voiceTesting = false
                        }
                    }) { if (!voiceTesting) Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(18.dp)); Text(if (voiceTesting) "Playing…" else "Test") }
                }
                voiceTestResult?.let { Hint(it, error = true) }
                // Google Search in Gemini Live (owner's approved mockup, 28 Nov).
                var webSearch by remember { mutableStateOf(SettingsManager.geminiWebSearch) }
                SwitchRow(
                    "Web search",
                    if (webSearch && com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini.GeminiSearch.unavailable)
                        "Google search isn't available on your Gemini key right now, so free search is used instead."
                    else "Gemini looks up news, prices and opening hours with Google, using your Gemini key. If Google search isn't available on your key, free search is used instead.",
                    webSearch,
                ) {
                    webSearch = it
                    SettingsManager.geminiWebSearch = it
                    if (it) com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini.GeminiSearch.unavailable = false // try Google again
                }
                AdvancedGeminiPrompt(
                    open = showFullPrompt, onOpen = { showFullPrompt = it },
                    prompt = systemPrompt, onChange = { systemPrompt = it },
                    onReset = { systemPrompt = SettingsManager.defaultPromptForBackend },
                )
            }
        }
        if (aiBackend == SettingsManager.BACKEND_OPENCLAW) {
            SettingsSection("OpenClaw gateway", summary = openClawHost.ifBlank { "Not set" }, startOpen = true) {
                PlainField(openClawHost, { openClawHost = it }, "Host", "http://your-computer.local", KeyboardType.Uri, error = hostError)
                PlainField(openClawPort, { openClawPort = it.filter(Char::isDigit).take(5) }, "Port", "18789", KeyboardType.Number, error = portError)
                SecretField(openClawHookToken, { openClawHookToken = it }, "Hook token", "Hook token", error = reenter("openClawHookToken", openClawHookToken))
                SecretField(openClawGatewayToken, { openClawGatewayToken = it }, "Gateway token", "Gateway auth token", error = reenter("openClawGatewayToken", openClawGatewayToken))
                SwitchRow("Proactive notifications", "Updates from OpenClaw spoken through the glasses.", proactiveNotificationsEnabled) {
                    proactiveNotificationsEnabled = it
                }
            }
        }
        if (aiBackend == SettingsManager.BACKEND_OPENAI) {
            SettingsSection("OpenAI", summary = if (openAIAPIKey.isBlank()) "Key missing" else "Key set · $openAIModel", startOpen = true) {
                SecretField(openAIAPIKey, { openAIAPIKey = it }, "API key", "sk-...", error = openAIKeyError)
                PlainField(openAIModel, { openAIModel = it }, "Model", "gpt-4o-mini", error = openAIModelError)
                PlainField(openAIBaseURL, { openAIBaseURL = it }, "Base URL", "https://api.openai.com/v1", KeyboardType.Uri, error = baseUrlError)
            }
        }
        if (aiBackend == SettingsManager.BACKEND_CLAUDE) {
            SettingsSection("Claude", summary = if (claudeAPIKey.isBlank()) "Key missing" else "Key set · $claudeModel", startOpen = true) {
                Hint("Your Anthropic API key from console.anthropic.com (Settings → API keys). Stored only on this phone.")
                SecretField(claudeAPIKey, { claudeAPIKey = it }, "Anthropic API key", "sk-ant-...", error = claudeKeyError)
                PlainField(claudeModel, { claudeModel = it }, "Model", "claude-opus-5-5", error = claudeModelError)
                Hint("Claude searches the web itself and can use every phone tool (timers, calendar, notes, memory, look and do, SOS).")
            }
        }
        if (isChat) {
            if (aiBackend != SettingsManager.BACKEND_OFFLINE) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    save()
                    testResult = "Testing…"
                    scope.launch {
                        testResult = if (aiBackend == SettingsManager.BACKEND_CLAUDE) {
                            if (claudeAPIKey.isBlank()) "Add your Anthropic API key first."
                            else runCatching {
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.ClaudeText.complete("Reply with exactly: OK", "Connection test", null)
                                }
                                "Connected to Claude ($claudeModel)."
                            }.getOrElse { "Couldn't reach Claude: ${it.message}" }
                        } else {
                            val ep = CloudChat.endpointFor(aiBackend)
                            if (ep == null) "Fill in the fields above first." else CloudChat.test(ep)
                        }
                    }
                }) { Text("Test connection") }
                testResult?.let { Hint(it) }
            }
            SettingsSection("Voice", summary = if (wakeWordEnabled) "Wake word: $wakeWord" else "Wake word off") {
                SwitchRow(
                    "Hands-free wake word",
                    "Only answer when you start with the wake word. Follow-ups within 20 seconds don't need it; say \"stop\" or \"goodbye\" to end them.",
                    wakeWordEnabled,
                ) { wakeWordEnabled = it }
                if (wakeWordEnabled) PlainField(wakeWord, { wakeWord = it }, "Wake word", "Ok Vision", error = wakeWordError)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Hint("Uses your phone's speech recognition and text-to-speech.")
                }
            }
        }

        // Web search key for every AI (owner, 28 Nov): fact checks, the daily summary's news and your own summary
        // items search with it whichever AI is chosen; OpenAI's web search too.
        SingleControl {
            Hint("Free DuckDuckGo search is built in. A Tavily key gives better live results (news, prices, scores) for fact checks, the daily summary and web questions, with any AI.")
            SecretField(tavilyAPIKey, { tavilyAPIKey = it }, "Tavily API key (optional)", "tvly-...", error = tavilyKeyError)
        }

    }
}
