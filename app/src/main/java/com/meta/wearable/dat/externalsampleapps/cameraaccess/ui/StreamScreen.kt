/*
 * Copyright (c) Meta Platforms, Inc. and affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.activity.compose.BackHandler
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meta.wearable.dat.camera.types.StreamSessionState
import com.meta.wearable.dat.externalsampleapps.cameraaccess.R
import com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini.GeminiSessionViewModel
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.Speaker
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.LookAndDoTool
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import org.json.JSONObject
import com.meta.wearable.dat.externalsampleapps.cameraaccess.stream.StreamViewModel
import com.meta.wearable.dat.externalsampleapps.cameraaccess.stream.StreamingMode
import com.meta.wearable.dat.externalsampleapps.cameraaccess.wearables.WearablesViewModel

@Composable
fun StreamScreen(
    wearablesViewModel: WearablesViewModel,
    isPhoneMode: Boolean = false,
    modifier: Modifier = Modifier,
    streamViewModel: StreamViewModel =
        viewModel(
            factory =
                StreamViewModel.Factory(
                    application = (LocalActivity.current as ComponentActivity).application,
                    wearablesViewModel = wearablesViewModel,
                ),
        ),
    geminiViewModel: GeminiSessionViewModel = viewModel(),
) {
    val streamUiState by streamViewModel.uiState.collectAsStateWithLifecycle()
    val geminiUiState by geminiViewModel.uiState.collectAsStateWithLifecycle()
    var lookAndDoBusy by remember { mutableStateOf(false) }
    var readBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    // Shared by the Read tile and the "Read this page" chip: a full-resolution still, read aloud.
    var readJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    // Tap Read again while it's busy or speaking = stop.
    fun readPage() {
        if (readBusy || com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.SpeechFloor.isAppSpeaking) {
            readJob?.cancel(); readBusy = false; Speaker.stop(); return
        }
        readBusy = true
        readJob = scope.launch {
            // On-phone text recognition first (about a second); the AI only if it finds little text.
            val result = com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.ReadPageTool.readFast()
            readBusy = false
            Speaker.say(result)
        }
    }
    fun stopEverything() { readJob?.cancel(); readBusy = false; Speaker.stop() }
    fun lookAndDo() {
        lookAndDoBusy = true
        scope.launch {
            val result = LookAndDoTool.execute(JSONObject())
            lookAndDoBusy = false
            Toast.makeText(context, result, Toast.LENGTH_LONG).show()
            Speaker.say(result)
        }
    }
    // Back (gesture or button) does what Stop does, instead of closing the app.
    BackHandler {
        stopEverything()
        if (geminiUiState.isGeminiActive) geminiViewModel.stopSession()
        streamViewModel.stopStream()
        wearablesViewModel.navigateToDeviceSelection()
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    // The phone camera's live picture (CameraX Preview); glasses frames are drawn as images instead.
    val previewView = remember {
        androidx.camera.view.PreviewView(context).apply {
            scaleType = androidx.camera.view.PreviewView.ScaleType.FILL_CENTER
            implementationMode = androidx.camera.view.PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    // Wire Gemini VM to Stream VM for frame forwarding
    LaunchedEffect(geminiViewModel) {
        streamViewModel.geminiViewModel = geminiViewModel
    }

    // Started from the Quick Settings tile or launcher shortcut: begin talking once the camera is up.
    val startRequested by com.meta.wearable.dat.externalsampleapps.cameraaccess.LaunchRequest.startAssistant.collectAsStateWithLifecycle()
    LaunchedEffect(startRequested) {
        if (startRequested) {
            kotlinx.coroutines.delay(1200)
            if (com.meta.wearable.dat.externalsampleapps.cameraaccess.LaunchRequest.consume() && !geminiViewModel.uiState.value.isGeminiActive) {
                geminiViewModel.startSession()
            }
        }
    }

    // Start stream or phone camera
    LaunchedEffect(isPhoneMode) {
        if (isPhoneMode) {
            geminiViewModel.streamingMode = StreamingMode.PHONE
            streamViewModel.startPhoneCamera(lifecycleOwner, previewView.surfaceProvider)
        } else {
            geminiViewModel.streamingMode = StreamingMode.GLASSES
            streamViewModel.startStream()
        }
    }

    // Clean up on exit
    DisposableEffect(Unit) {
        onDispose {
            Speaker.stop()
            if (geminiUiState.isGeminiActive) {
                geminiViewModel.stopSession()
            }
        }
    }

    // Show errors as toasts
    LaunchedEffect(geminiUiState.errorMessage) {
        geminiUiState.errorMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            geminiViewModel.clearError()
        }
    }

    // Quick voice button: the chip opens a sheet; voiceTick re-reads the chip's label after a change.
    var voiceSheetOpen by remember { mutableStateOf(false) }
    var voiceTick by remember { mutableStateOf(0) }

    var swipe by remember { mutableStateOf(0f) }
    Box(
        modifier = modifier.fillMaxSize().pointerInput(isPhoneMode) {
            detectHorizontalDragGestures(
                onDragStart = { swipe = 0f },
                onHorizontalDrag = { _, dx -> swipe += dx },
                onDragEnd = {
                    if (kotlin.math.abs(swipe) > 220f) {
                        if (geminiUiState.isGeminiActive) geminiViewModel.stopSession()
                        streamViewModel.stopStream()
                        if (isPhoneMode) wearablesViewModel.switchToGlasses() else wearablesViewModel.navigateToPhoneMode()
                    }
                },
            )
        },
    ) {
        // Video feed: the phone camera's own live picture, or the glasses' frames
        val liveStream = stringResource(R.string.live_stream)
        if (isPhoneMode) {
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize().semantics { contentDescription = liveStream },
            )
        } else streamUiState.videoFrame?.let { videoFrame ->
            Image(
                bitmap = videoFrame.asImageBitmap(),
                contentDescription = stringResource(R.string.live_stream),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }

        if (!isPhoneMode && streamUiState.videoFrame == null) {
            androidx.compose.foundation.layout.Column(
                Modifier.align(Alignment.Center).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                androidx.compose.material3.Text(
                    if (streamUiState.reconnecting) "Reconnecting to your glasses…" else "Put your glasses on and unfold them",
                    color = Color.White, style = MaterialTheme.typography.titleMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                androidx.compose.material3.Text(
                    "Or swipe sideways to use the phone camera.", color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        if (streamUiState.streamSessionState == StreamSessionState.STARTING) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
            )
        }

        // Overlays + controls
        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            // Top overlays (below status bar)
            Column(modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val privacyPaused by com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.CameraPrivacy.paused.collectAsStateWithLifecycle()
                // Status: which AI and what it's doing, which camera, data saver, and one-tap privacy.
                val backendName = when (SettingsManager.aiBackend) {
                    SettingsManager.BACKEND_OPENCLAW -> "OpenClaw"; SettingsManager.BACKEND_OPENAI -> "OpenAI"
                    SettingsManager.BACKEND_CLAUDE -> "Claude"; SettingsManager.BACKEND_OFFLINE -> "Offline brain"; else -> "Gemini Live"
                }
                val activity = if (geminiUiState.isGeminiActive) geminiUiState.agentState().label.removeSuffix("…") else "Ready"
                // No internet: say so instead of naming an online AI that can't answer (offline test, 30 Nov).
                val isOnline by com.meta.wearable.dat.externalsampleapps.cameraaccess.util.NetworkState.online.collectAsStateWithLifecycle()
                val barName = if (isOnline) backendName
                    else if (com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.OfflineBrain.isInstalled()) "Offline brain" else "Offline"
                // One status bar (option C, owner 30 Nov): what the AI is doing, then the camera and the voice in words;
                // the voice sheet and Stop looking as two labelled icon buttons, so nothing wraps at large text sizes and
                // the bar keeps its place when the camera is paused (the eye turns into "You can look again").
                val heat by com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.HeatGuard.level.collectAsStateWithLifecycle()
                val details = listOfNotNull(
                    if (isPhoneMode) "Phone camera" else "Glasses",
                    "voice " + quickVoiceLabel(voiceTick),
                    if (SettingsManager.dataSaverNow) (if (SettingsManager.dataSaver) "data saver on" else "data saver, mobile data") else null,
                ).joinToString(" \u00b7 ")
                androidx.compose.foundation.layout.Row(
                    Modifier.fillMaxWidth()
                        .background(Color(0xD10A0F14), androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                        .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    androidx.compose.foundation.layout.Box(
                        Modifier.size(10.dp).background(
                            if (geminiUiState.isGeminiActive) MaterialTheme.colorScheme.primary else Color(0xFF9CA3AF),
                            androidx.compose.foundation.shape.CircleShape,
                        )
                    )
                    Column(Modifier.weight(1f)) {
                        androidx.compose.material3.Text("$barName \u00b7 $activity", color = Color.White, style = MaterialTheme.typography.titleSmall,
                            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        if (heat == com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.HeatGuard.Level.NORMAL) {
                            androidx.compose.material3.Text(details, color = Color(0xFFD1D5DB), style = MaterialTheme.typography.labelMedium,
                                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        } else androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Default.Thermostat, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(14.dp))
                            androidx.compose.material3.Text(
                                if (heat == com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.HeatGuard.Level.HOT) "Phone hot \u00b7 one look per question" else "Phone warm \u00b7 fewer frames",
                                color = Color(0xFFFCA5A5), style = MaterialTheme.typography.labelMedium, maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                    BarIconButton(androidx.compose.material.icons.Icons.Default.RecordVoiceOver, "Change voice and speed") { voiceSheetOpen = true }
                    if (privacyPaused) {
                        BarIconButton(androidx.compose.material.icons.Icons.Default.Visibility, "You can look again") {
                            com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.CameraPrivacy.resume()
                        }
                    } else {
                        BarIconButton(androidx.compose.material.icons.Icons.Default.VisibilityOff, "Stop looking") {
                            com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.CameraPrivacy.pause()
                        }
                    }
                }
                // No internet and no offline speech pack: what to do, once, instead of retrying and beeping.
                if (geminiUiState.offlineSpeechMissing) {
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    androidx.compose.foundation.layout.Row(
                        Modifier.fillMaxWidth()
                            .background(Color(0xD10A0F14), androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                            .border(1.dp, Color(0xFFFCD34D).copy(alpha = 0.45f), androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            androidx.compose.material3.Text("Can't hear you offline", color = Color.White, style = MaterialTheme.typography.labelLarge)
                            androidx.compose.material3.Text("Get English offline speech in the Google app", color = Color(0xFFD1D5DB),
                                style = MaterialTheme.typography.labelMedium)
                        }
                        androidx.compose.material3.TextButton(onClick = {
                            runCatching {
                                ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_VOICE_INPUT_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                            }.onFailure {
                                runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }
                        }) { androidx.compose.material3.Text("Open", color = Color(0xFFFCD34D)) }
                    }
                }
                // Paused: one calm line under the bar (owner, 30 Nov: "cleaner stop looking message"); the bar's eye resumes too.
                if (privacyPaused) {
                    androidx.compose.foundation.layout.Row(
                        Modifier.fillMaxWidth()
                            .background(Color(0xD10A0F14), androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                            .border(1.dp, Color(0xFFFCD34D).copy(alpha = 0.45f), androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                            .padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        androidx.compose.material3.Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = Color(0xFFFCD34D), modifier = Modifier.size(18.dp))
                        androidx.compose.material3.Text("Camera paused", color = Color.White, style = MaterialTheme.typography.labelLarge,
                            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        androidx.compose.material3.TextButton(onClick = { com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.CameraPrivacy.resume() }) {
                            androidx.compose.material3.Text("Resume", color = Color(0xFFFCD34D))
                        }
                    }
                }
                // Tool result card ("Your day", a scanned meal…): stacked under the banners, never on top of them.
                // Gemini searched with Google: "Sources: …" and Google's search suggestion chip (their display rule).
                val sources by com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini.GeminiSearch.latest.collectAsStateWithLifecycle()
                sources?.let { s -> SearchSourcesLine(s) }
                val card by com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.ToolCards.card.collectAsStateWithLifecycle()
                card?.let { c ->
                    // Cards with rows of figures stay longer: there's more to read.
                    LaunchedEffect(c) { kotlinx.coroutines.delay(if (c.rows.isEmpty()) 10_000 else 25_000); com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.ToolCards.dismiss() }
                    androidx.compose.material3.Surface(
                        onClick = { com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.ToolCards.dismiss() },
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp), color = Color(0xE60A0F14),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        androidx.compose.foundation.layout.Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            androidx.compose.material3.Text(c.title.uppercase(), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                            if (c.rows.isNotEmpty()) ToolCardRows(c.rows)
                            else androidx.compose.material3.Text(c.body, color = Color.White, style = MaterialTheme.typography.bodyMedium, maxLines = if (geminiUiState.isGeminiActive) 3 else 6,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                }
                // Gemini overlay
                if (geminiUiState.isGeminiActive) {
                    GeminiOverlay(uiState = geminiUiState)
                }
            }

        }

        // Bottom controls as one block over a dark gradient, so they stay readable on any image:
        // the voice orb, then Stop + Capture.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))))
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 32.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            run {
                // Ubuntu Vision voice orb: tap to start/stop the assistant; shows listening/working/speaking.
                VoiceOrb(
                    state = geminiUiState.agentState(),
                    onClick = {
                        when {
                            // Something is being read aloud: the first tap just stops it.
                            com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.SpeechFloor.isAppSpeaking -> stopEverything()
                            !geminiUiState.isGeminiActive -> geminiViewModel.startSession()
                            // Chat backends: tap while it's talking = stop talking and listen.
                            SettingsManager.isChatBackend && geminiUiState.isModelSpeaking -> geminiViewModel.interruptChat()
                            else -> geminiViewModel.stopSession()
                        }
                    },
                )
            }
            ControlsRow(
                onStopStream = {
                    stopEverything()
                    if (geminiUiState.isGeminiActive) geminiViewModel.stopSession()
                    streamViewModel.stopStream()
                    wearablesViewModel.navigateToDeviceSelection()
                },
                onCapturePhoto = { streamViewModel.capturePhoto() },
                onLookAndDo = { lookAndDo() },
                lookAndDoBusy = lookAndDoBusy,
                onReadPage = { readPage() },
                readBusy = readBusy,
            )
        }
    }

    if (voiceSheetOpen) {
        // Registered after the screen's own Back (which ends the session), so Back with the sheet open only closes it.
        BackHandler { voiceSheetOpen = false; voiceTick++ }
        QuickVoiceSheet(onDismiss = { voiceSheetOpen = false }, onChanged = { voiceTick++ })
    }

    // Share photo dialog
    streamUiState.capturedPhoto?.let { photo ->
        if (streamUiState.isShareDialogVisible) {
            SharePhotoDialog(
                photo = photo,
                onDismiss = { streamViewModel.hideShareDialog() },
                onShare = { bitmap ->
                    streamViewModel.sharePhoto(bitmap)
                    streamViewModel.hideShareDialog()
                },
            )
        }
    }
}

/** A 44 dp icon button in the camera screen's status bar, labelled for TalkBack. */
@Composable
private fun BarIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.08f),
        modifier = Modifier.size(44.dp).semantics { contentDescription = label },
    ) {
        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

/** A small dark pill over the camera view. */
@Composable
private fun StatusChip(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    androidx.compose.foundation.layout.Row(
        Modifier.background(Color(0xC70A0F14), androidx.compose.foundation.shape.RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/** The figures of a tool card ("Your day"): icon, label, figure and a coloured change, with small section headings. */
@Composable
private fun ToolCardRows(rows: List<com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.ToolCards.Row>) {
    val good = Color(0xFF4ADE80)
    val bad = Color(0xFFF87171)
    val muted = Color.White.copy(alpha = 0.6f)
    rows.forEach { r ->
        r.section?.let {
            androidx.compose.material3.Text(it.uppercase(), color = muted, style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 8.dp))
        }
        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            val icon = when (r.icon) {
                "weather" -> androidx.compose.material.icons.Icons.Default.Cloud
                "food" -> androidx.compose.material.icons.Icons.Default.Restaurant
                "time" -> androidx.compose.material.icons.Icons.Default.Schedule
                else -> null
            }
            if (icon != null) androidx.compose.material3.Icon(icon, contentDescription = null, tint = muted,
                modifier = Modifier.padding(end = 10.dp).size(18.dp))
            androidx.compose.material3.Text(r.label, color = Color.White, style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Start, modifier = Modifier.weight(1f), maxLines = 1)
            androidx.compose.material3.Text(r.value, color = Color.White, style = MaterialTheme.typography.bodyMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, maxLines = 1)
            if (r.change.isNotEmpty()) androidx.compose.material3.Text(
                r.change,
                color = when (r.tone) {
                    com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.ToolCards.Tone.GOOD -> good
                    com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.ToolCards.Tone.BAD -> bad
                    else -> muted
                },
                style = MaterialTheme.typography.bodySmall, maxLines = 1,
                modifier = Modifier.padding(start = 10.dp).widthIn(min = 56.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
            )
        }
    }
}

/** "Sources: …" under a searched answer, and Google's suggestion chip that opens the search in the browser. */
@Composable
private fun SearchSourcesLine(s: com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini.GeminiSearch.Sources) {
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(s) { kotlinx.coroutines.delay(25_000); com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini.GeminiSearch.dismiss() }
    androidx.compose.foundation.layout.Column(
        Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        androidx.compose.material3.Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp), color = Color(0xE60A0F14)) {
            androidx.compose.material3.Text(s.line, color = Color(0xFFB8C7D9), style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), maxLines = 2)
        }
        s.query?.let { q ->
            androidx.compose.material3.Surface(
                onClick = {
                    runCatching {
                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse(com.meta.wearable.dat.externalsampleapps.cameraaccess.gemini.GeminiSearch.searchUrl(q)))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(50), color = Color.White,
                modifier = Modifier.heightIn(min = 40.dp).semantics { contentDescription = "Search Google for $q" },
            ) {
                androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Text("G", color = Color(0xFF4285F4), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        modifier = Modifier.padding(end = 8.dp))
                    androidx.compose.material3.Text(q, color = Color(0xFF202124), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                }
            }
        }
    }
}
