package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.NaturalVoice

private val VOICE_TINTS = mapOf("sarah" to Color(0xFFF59E9E), "adam" to Color(0xFF93C5FD), "michael" to Color(0xFFA7F3D0))

/** Row on the AI & voice page that opens the Assistant voice page. */
@Composable
fun AssistantVoiceRow(onClick: () -> Unit) {
    val pack by NaturalVoice.pack.collectAsState()
    val mode = SettingsManager.voiceMode
    val voice = NaturalVoice.VOICES.firstOrNull { it.id == SettingsManager.naturalVoice } ?: NaturalVoice.VOICES[0]
    val summary = when {
        mode == SettingsManager.VOICE_PHONE -> "Phone's voice"
        pack != NaturalVoice.Pack.Ready -> "${voice.name} · natural (download the voice pack)"
        else -> "${voice.name} · natural, works offline"
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(if (mode == SettingsManager.VOICE_PHONE) null else voice, 40)
        Column(Modifier.weight(1f)) {
            Text("Assistant voice", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(summary, style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

/** The Assistant voice page: natural / phone / Gemini, the three natural voices with samples, speed and the voice pack. */
@Composable
fun VoiceSettingsPage(onManageDownloads: (() -> Unit)? = null) {
    var mode by remember { mutableStateOf(SettingsManager.voiceMode) }
    var voiceId by remember { mutableStateOf(SettingsManager.naturalVoice) }
    var speed by remember { mutableStateOf(SettingsManager.voiceSpeed) }
    val pack by NaturalVoice.pack.collectAsState()
    val previewing by NaturalVoice.previewing.collectAsState()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // ---- which engine ----
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(4.dp).selectableGroup(),
        ) {
            listOf(SettingsManager.VOICE_NATURAL to "Natural", SettingsManager.VOICE_PHONE to "Phone", SettingsManager.VOICE_GEMINI to "Gemini").forEach { (id, label) ->
                val on = mode == id
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(22.dp))
                        .background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .selectable(on, role = Role.RadioButton) { mode = id; SettingsManager.voiceMode = id; NaturalVoice.stop() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, fontWeight = FontWeight.SemiBold, color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        Text(
            when (mode) {
                SettingsManager.VOICE_PHONE -> "Your phone's own speech engine (Samsung or Google). Smallest and fastest."
                SettingsManager.VOICE_GEMINI -> "Gemini Live speaks for itself (voice: ${SettingsManager.geminiVoice}). Needs a connection; Claude, OpenAI and spoken alerts use the natural voice."
                else -> "Lifelike voices that run on the phone. Works offline, nothing is sent anywhere."
            },
            style = MaterialTheme.typography.bodyMedium, color = muted, modifier = Modifier.padding(horizontal = 4.dp),
        )

        if (mode == SettingsManager.VOICE_PHONE) {
            OutlinedButton(onClick = { com.meta.wearable.dat.externalsampleapps.cameraaccess.chat.VoicePreview.phone() }) { Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(18.dp)); Text("Test phone voice") }
        }

        // ---- voices ----
        if (mode != SettingsManager.VOICE_PHONE) {
            SectionLabel("Natural voices · English")
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NaturalVoice.VOICES.forEach { v ->
                    val on = v.id == voiceId
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                            .background(if (on) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .border(2.dp, if (on) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(20.dp))
                            .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            Modifier.weight(1f).heightIn(min = 56.dp)
                                .selectable(on, role = Role.RadioButton) { voiceId = v.id; SettingsManager.naturalVoice = v.id },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Avatar(v, 44)
                            Column {
                                Text(v.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(v.description, style = MaterialTheme.typography.bodySmall, color = muted)
                            }
                        }
                        PlayButton(
                            playing = previewing == v.id,
                            enabled = pack == NaturalVoice.Pack.Ready,
                            label = if (previewing == v.id) "Stop the ${v.name} sample" else "Play a sample of ${v.name}",
                        ) { NaturalVoice.preview(v.id) }
                    }
                }
            }
        }

        // ---- speed ----
        SectionLabel("Speed")
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NaturalVoice.SPEEDS.forEach { s ->
                val on = s == speed
                Box(
                    Modifier.weight(1f).height(48.dp).clip(CircleShape)
                        .border(BorderStroke(1.dp, if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant), CircleShape)
                        .background(if (on) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                        .selectable(on, role = Role.RadioButton) { speed = s; SettingsManager.voiceSpeed = s },
                    contentAlignment = Alignment.Center,
                ) { Text(speedLabel(s), fontWeight = FontWeight.SemiBold) }
            }
        }

        // ---- voice pack: managed on Settings > Offline & data when that page is reachable ----
        if (mode != SettingsManager.VOICE_PHONE && onManageDownloads != null) {
            ManageDownloadsRow(
                when (val p = pack) {
                    NaturalVoice.Pack.Ready -> "Natural voices pack downloaded · ${NaturalVoice.PACK_MB} MB"
                    is NaturalVoice.Pack.Downloading -> "Natural voices pack: ${p.step}… ${p.percent}%"
                    is NaturalVoice.Pack.Failed -> p.message
                    NaturalVoice.Pack.Missing -> "Natural voices pack not downloaded · ${NaturalVoice.PACK_MB} MB. Until then the phone's voice speaks."
                },
                onManageDownloads,
            )
        } else if (mode != SettingsManager.VOICE_PHONE) {
            ScreenCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Natural voices pack", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            when (val p = pack) {
                                NaturalVoice.Pack.Ready -> "Downloaded · ${NaturalVoice.PACK_MB} MB · works offline"
                                is NaturalVoice.Pack.Downloading -> "${p.step}… ${p.percent}%"
                                is NaturalVoice.Pack.Failed -> p.message
                                NaturalVoice.Pack.Missing -> "Not downloaded · ${NaturalVoice.PACK_MB} MB, best on Wi-Fi. Until then the phone's voice speaks."
                            },
                            style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                            color = if (pack is NaturalVoice.Pack.Failed) MaterialTheme.colorScheme.error else muted,
                        )
                        (pack as? NaturalVoice.Pack.Downloading)?.let {
                            LinearProgressIndicator(progress = { it.percent / 100f }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                        }
                    }
                    OutlinedButton(onClick = {
                        when (pack) {
                            NaturalVoice.Pack.Ready -> NaturalVoice.remove()
                            is NaturalVoice.Pack.Downloading -> NaturalVoice.cancelDownload()
                            else -> NaturalVoice.download()
                        }
                    }) {
                        Text(when (pack) { NaturalVoice.Pack.Ready -> "Remove"; is NaturalVoice.Pack.Downloading -> "Cancel"; else -> "Download" })
                    }
                }
            }
        }

        Text(
            "Natural voices speak English. Translations into other languages still use the phone's voice for that language.",
            style = MaterialTheme.typography.bodySmall, color = muted, modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

private fun speedLabel(s: Float) = com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.QuickVoice.speedLabel(s)

/** A natural voice's letter in its colour, or the phone icon for the phone's voice. Also used by the quick voice sheet. */
@Composable
internal fun Avatar(voice: NaturalVoice.Voice?, size: Int) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(voice?.let { VOICE_TINTS[it.id] } ?: MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (voice != null) Text(voice.name.take(1), color = Color(0xFF0B0F12), fontWeight = FontWeight.Bold, fontSize = (size * 0.4f).sp)
        else Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size((size * 0.5f).dp))
    }
}

@Composable
private fun PlayButton(playing: Boolean, enabled: Boolean, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f },
        contentAlignment = Alignment.Center,
    ) {
        if (playing) {
            val t = rememberInfiniteTransition(label = "bars")
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(0, 150, 300).forEach { delay ->
                    val h by t.animateFloat(0.35f, 1f, infiniteRepeatable(tween(350, delayMillis = delay), RepeatMode.Reverse), label = "bar")
                    // Stop motion / Seizure safe: still bars of different heights.
                    val shown = if (LocalStopMotion.current) 0.5f + delay / 600f else h
                    Box(Modifier.width(3.dp).height((18 * shown).dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary))
                }
            }
        } else {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
        }
    }
}
