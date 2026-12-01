package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.VoicePreview
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.NaturalVoice
import com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.QuickVoice
import kotlinx.coroutines.launch

/** The voice in words ("Michael · 1.2×"), for the camera screen's status bar; [refresh] changes whenever the sheet changes a setting. */
@Composable
fun quickVoiceLabel(refresh: Int): String {
    val backend = SettingsManager.aiBackend
    val mode = SettingsManager.voiceMode
    val naturalReady = NaturalVoice.pack.collectAsState().value == NaturalVoice.Pack.Ready
    val voice = NaturalVoice.VOICES.firstOrNull { it.id == SettingsManager.naturalVoice } ?: NaturalVoice.VOICES[0]
    return remember(refresh, backend, naturalReady) {
        QuickVoice.chipLabel(backend, mode, voice.name, SettingsManager.voiceSpeed, SettingsManager.geminiVoice, naturalReady)
    }
}

/** The voice chip on the camera screen ("Michael · 1.2×"); [refresh] changes whenever the sheet changes a setting. */
@Composable
fun QuickVoiceChip(refresh: Int, onClick: () -> Unit) {
    val backend = SettingsManager.aiBackend
    val mode = SettingsManager.voiceMode
    val naturalReady = NaturalVoice.pack.collectAsState().value == NaturalVoice.Pack.Ready
    val gemini = QuickVoice.geminiSpeaksItself(backend, mode, naturalReady)
    val voice = NaturalVoice.VOICES.firstOrNull { it.id == SettingsManager.naturalVoice } ?: NaturalVoice.VOICES[0]
    val label = remember(refresh, backend, naturalReady) {
        QuickVoice.chipLabel(backend, mode, voice.name, SettingsManager.voiceSpeed, SettingsManager.geminiVoice, naturalReady)
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color(0xC70A0F14),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.heightIn(min = 40.dp).semantics { contentDescription = "Voice: $label. Change voice and speed" },
    ) {
        Row(
            Modifier.padding(start = 5.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when {
                gemini -> GeminiAvatar(SettingsManager.geminiVoice, 26)
                mode == SettingsManager.VOICE_PHONE -> Avatar(null, 26)
                else -> Avatar(voice, 26)
            }
            Text(label, color = Color.White, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * Bottom sheet from the camera screen's voice chip: switch voice and speed without leaving the conversation.
 * Natural voices and speed apply to the next reply; Gemini Live's voice is set when a conversation starts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickVoiceSheet(onDismiss: () -> Unit, onChanged: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var allSettings by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = { onChanged(); onDismiss() }, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.background) {
        // Back: from "All voice settings" back to the quick list, otherwise close the sheet (owner found Back did nothing).
        androidx.activity.compose.BackHandler { if (allSettings) { onChanged(); allSettings = false } else { onChanged(); onDismiss() } }
        Column(
            Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (allSettings) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onChanged(); allSettings = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to quick voice") }
                    Text("Assistant voice", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                VoiceSettingsPage()
            } else {
                QuickVoiceContent(onChanged = onChanged, onAllSettings = { allSettings = true })
            }
        }
    }
}

@Composable
private fun QuickVoiceContent(onChanged: () -> Unit, onAllSettings: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val backend = SettingsManager.aiBackend
    val live = QuickVoice.isGeminiLive(backend)
    var mode by remember { mutableStateOf(SettingsManager.voiceMode) }
    var voiceId by remember { mutableStateOf(SettingsManager.naturalVoice) }
    val geminiVoice = SettingsManager.geminiVoice
    var speed by remember { mutableStateOf(SettingsManager.voiceSpeed) }
    var geminiSampleBusy by remember { mutableStateOf(false) }
    val pack by NaturalVoice.pack.collectAsState()
    val previewing by NaturalVoice.previewing.collectAsState()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    // The fourth tile: Gemini's own voice on Gemini Live, the phone's voice for Claude and OpenAI.
    val fourthPicked = if (live) mode != SettingsManager.VOICE_NATURAL else mode == SettingsManager.VOICE_PHONE
    val gemini = live && fourthPicked

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Voice", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Text(
            if (gemini) "Used from your next conversation" else "Changes apply to the next reply",
            style = MaterialTheme.typography.bodySmall, color = muted, textAlign = TextAlign.End,
        )
    }

    // Sarah, Adam and Michael for every AI (owner, 28 Nov); with Gemini Live they read Gemini's answers.
    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NaturalVoice.VOICES.forEach { v ->
            VoiceTile(v.name, selected = !fourthPicked && v.id == voiceId, modifier = Modifier.weight(1f), avatar = { Avatar(v, 44) }) {
                voiceId = v.id; SettingsManager.naturalVoice = v.id
                mode = QuickVoice.modeAfterPicking(backend, pickedFourth = false); SettingsManager.voiceMode = mode
                onChanged()
            }
        }
        VoiceTile(if (live) "Gemini" else "Phone", selected = fourthPicked, modifier = Modifier.weight(1f),
            avatar = { if (live) GeminiAvatar(geminiVoice, 44) else Avatar(null, 44) }) {
            mode = QuickVoice.modeAfterPicking(backend, pickedFourth = true); SettingsManager.voiceMode = mode
            NaturalVoice.stop(); onChanged()
        }
    }
    when {
        !fourthPicked && pack != NaturalVoice.Pack.Ready -> Text(
            "The natural voices need the voice pack (${NaturalVoice.PACK_MB} MB, in All voice settings). Until then " +
                (if (live) "Gemini speaks in its own voice ($geminiVoice)." else "the phone's voice speaks."),
            style = MaterialTheme.typography.bodySmall, color = muted,
        )
        live && !fourthPicked -> Text(
            "Gemini's answers are read in this voice from the next one. Pick Gemini for its own voice ($geminiVoice, changed in All voice settings).",
            style = MaterialTheme.typography.bodySmall, color = muted,
        )
    }

    // ---- speed (the natural and phone voices; Gemini Live sets its own pace) ----
    SpeedSlider(if (gemini) "Speed for reading aloud and alerts" else "Speed", speed) { s -> speed = s; SettingsManager.voiceSpeed = s; onChanged() }

    // ---- hear it / all settings ----
    val naturalSample = !fourthPicked && pack == NaturalVoice.Pack.Ready
    val playing = (naturalSample && previewing == voiceId) || (gemini && geminiSampleBusy)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
        PillButton(
            onClick = {
                when {
                    gemini -> if (!geminiSampleBusy) {
                        geminiSampleBusy = true
                        scope.launch {
                            VoicePreview.gemini(geminiVoice)?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
                            geminiSampleBusy = false
                        }
                    }
                    naturalSample -> NaturalVoice.preview(voiceId)
                    else -> VoicePreview.phone()
                }
            },
        ) {
            when {
                gemini && geminiSampleBusy -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                playing -> Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                else -> Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Text(if (playing && !gemini) "  Stop" else "  Hear it")
        }
        PillButton(onClick = onAllSettings) {
            Text("All voice settings")
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

/** One voice in the sheet: avatar and name, outlined when chosen. */
@Composable
private fun VoiceTile(name: String, selected: Boolean, modifier: Modifier, avatar: @Composable () -> Unit, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp))
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(20.dp))
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        avatar()
        Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Gemini's voices have no colours of their own: the first letter on the neutral tint. */
@Composable
private fun GeminiAvatar(name: String, size: Int) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(name.take(1), color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold, fontSize = (size * 0.42f).sp)
    }
}

/**
 * Voice speed as a slider with six stops, 0.5x to 2x (owner's pick, 30 Nov), the value shown large beside the label.
 * Shared by the camera screen's voice sheet and Settings, Voice.
 */
@Composable
fun SpeedSlider(title: String, speed: Float, onChange: (Float) -> Unit) {
    val stops = NaturalVoice.SPEEDS
    val index = QuickVoice.nearestStop(speed, stops)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text(QuickVoice.speedLabel(speed), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary)
        }
        androidx.compose.material3.Slider(
            value = index.toFloat(),
            onValueChange = { v -> val s = stops[v.toInt().coerceIn(0, stops.lastIndex)]; if (s != speed) onChange(s) },
            valueRange = 0f..stops.lastIndex.toFloat(),
            steps = stops.size - 2,
            modifier = Modifier.fillMaxWidth().semantics { stateDescription = "Speed " + QuickVoice.speedLabel(speed) },
        )
        // Each label centred under its own stop (owner: 1.75x sat off centre with equal-width boxes). The Material
        // slider's stops run from half a thumb in from each edge, so the labels use the same inset.
        androidx.compose.ui.layout.Layout(
            content = {
                stops.forEachIndexed { i, s ->
                    Text(QuickVoice.speedLabel(s), style = MaterialTheme.typography.labelSmall,
                        color = if (i == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { measurables, constraints ->
            val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
            val width = constraints.maxWidth
            val inset = 10.dp.roundToPx()
            val height = placeables.maxOf { it.height }
            layout(width, height) {
                placeables.forEachIndexed { i, p ->
                    val centre = inset + (width - 2 * inset) * i / (placeables.size - 1)
                    p.placeRelative((centre - p.width / 2).coerceIn(0, width - p.width), 0)
                }
            }
        }
    }
}
