package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.OfflineBrain
import com.meta.wearable.dat.externalsampleapps.cameraaccess.offline.OfflineText
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.NetworkState
import com.meta.wearable.dat.externalsampleapps.cameraaccess.voice.NaturalVoice
import za.openvision.satranslate.TranslationPack
import za.openvision.satranslate.TranslationPacks

/**
 * Settings > Offline & data (owner-approved mockup, canvas "v4", docs/mockups/7-from-testing/04-mockup-offline-and-data-saver-optional-packs.png):
 * Data saver as three choices, then every optional download in one list with its size and Download / Remove. The
 * downloads themselves are the existing ones (NaturalVoice, TranslationPacks, OfflineBrain); this page only gathers them.
 */
@Composable
fun OfflineDataPage() {
    val context = LocalContext.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // ---- Data saver ----
        var mode by remember { mutableStateOf(NetworkState.modeOf(SettingsManager.dataSaver, SettingsManager.dataSaverOnMobile)) }
        ScreenCard {
            Text("Data saver", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Uses less mobile data", style = MaterialTheme.typography.bodyMedium, color = muted)
            Row(Modifier.fillMaxWidth().selectableGroup().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NetworkState.SaverMode.values().forEach { m ->
                    val on = m == mode
                    // "On mobile data" gets more room so it stays on one line; the chosen pill is filled, like the
                    // language pills.
                    Box(
                        Modifier.weight(if (m == NetworkState.SaverMode.ON_MOBILE) 1.5f else 1f).heightIn(min = 48.dp).clip(CircleShape)
                            .border(BorderStroke(1.dp, if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant), CircleShape)
                            .background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .selectable(on, role = Role.RadioButton) {
                                mode = m
                                val (manual, auto) = NetworkState.switchesFor(m)
                                SettingsManager.dataSaver = manual; SettingsManager.dataSaverOnMobile = auto
                            }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            m.label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            val mobile = NetworkState.onMobileData
            val (manual, auto) = NetworkState.switchesFor(mode)
            val activeNow = NetworkState.dataSaverActive(manual, auto, mobile)
            // Airplane mode showed "Now: Wi-Fi · full video quality" (offline test, 1 Dec).
            val netOnline by NetworkState.online.collectAsStateWithLifecycle()
            Text(
                if (!netOnline) "Now: no internet · the offline packs below do the work." else
                "Now: ${if (mobile) "mobile data" else "Wi-Fi"} · " +
                    if (activeNow) "Gemini Live gets one smaller picture every 3 seconds instead of one a second (about 85% less video data)."
                    else "full video quality to the AI.",
                style = MaterialTheme.typography.bodySmall, color = muted, modifier = Modifier.padding(top = 4.dp),
            )
        }

        // ---- Offline packs ----
        val tStatus by TranslationPacks.status.collectAsStateWithLifecycle()
        val voicePack by NaturalVoice.pack.collectAsStateWithLifecycle()
        val brainPack by OfflineBrain.pack.collectAsStateWithLifecycle()
        val usedBytes = (if (voicePack == NaturalVoice.Pack.Ready) NaturalVoice.PACK_MB * 1_000_000L else 0L) +
            TranslationPacks.all.filter { tStatus[it.id]?.installed == true }.sumOf { TranslationPacks.diskBytes(it) } +
            OfflineBrain.bytesOnPhone()
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Offline packs", Modifier.weight(1f))
            Text("${OfflineText.size(usedBytes)} used · ${OfflineText.size(context.filesDir.usableSpace)} free",
                style = MaterialTheme.typography.labelMedium, color = muted)
        }

        // Natural voices (Kokoro)
        PackCard(
            Icons.Default.RecordVoiceOver, RowHue.BLUE, "Natural voices", "Sarah, Adam, Michael · English",
            status = when (val p = voicePack) {
                NaturalVoice.Pack.Ready -> "Downloaded · ${NaturalVoice.PACK_MB} MB"
                is NaturalVoice.Pack.Downloading -> "${p.step}… ${p.percent}%"
                is NaturalVoice.Pack.Failed -> p.message
                NaturalVoice.Pack.Missing -> "Not downloaded · ${NaturalVoice.PACK_MB} MB, best on Wi-Fi"
            },
            ready = voicePack == NaturalVoice.Pack.Ready, error = voicePack is NaturalVoice.Pack.Failed,
            progress = (voicePack as? NaturalVoice.Pack.Downloading)?.percent?.div(100f),
            action = when (voicePack) { NaturalVoice.Pack.Ready -> "Remove"; is NaturalVoice.Pack.Downloading -> "Cancel"; else -> "Download" },
        ) {
            when (voicePack) {
                NaturalVoice.Pack.Ready -> NaturalVoice.remove()
                is NaturalVoice.Pack.Downloading -> NaturalVoice.cancelDownload()
                else -> NaturalVoice.download()
            }
        }

        // Offline translator packs
        var confirmDownload by remember { mutableStateOf<TranslationPack?>(null) }
        var confirmDelete by remember { mutableStateOf<TranslationPack?>(null) }
        TranslationPacks.all.forEach { pack ->
            val s = tStatus[pack.id] ?: TranslationPacks.Status(false)
            if (!s.installed && !pack.downloadable) return@forEach // sideload-only packs that aren't here: nothing to do
            PackCard(
                Icons.Default.Translate, RowHue.PURPLE, "Offline translator", pack.title,
                status = when {
                    s.error != null -> "Download failed: ${s.error}"
                    s.downloading -> "Downloading… ${(s.progress * 100).toInt()}%"
                    s.installed -> "Downloaded · ${TranslationPacks.diskBytes(pack) / 1_000_000} MB"
                    else -> "Not downloaded · about ${pack.approxMb} MB, best on Wi-Fi"
                },
                ready = s.installed, error = s.error != null, progress = if (s.downloading) s.progress else null,
                action = when { s.downloading -> "Cancel"; s.installed -> "Remove"; else -> "Download" },
            ) {
                when {
                    s.downloading -> TranslationPacks.cancel(pack)
                    s.installed -> confirmDelete = pack
                    else -> confirmDownload = pack
                }
            }
        }

        // Offline brain (Gemma 4)
        var confirmBrain by remember { mutableStateOf(false) }
        var confirmBrainRemove by remember { mutableStateOf(false) }
        val brainSize = OfflineText.size(OfflineBrain.MODEL_BYTES)
        PackCard(
            Icons.Default.AutoAwesome, RowHue.TEAL, "Offline brain", "Gemma 4 E2B · answers with no signal",
            status = when (val p = brainPack) {
                OfflineBrain.Pack.Missing -> "Not downloaded · $brainSize, Wi-Fi only"
                is OfflineBrain.Pack.Downloading -> "Downloading ${OfflineText.size(p.done)} of ${OfflineText.size(p.total)}"
                is OfflineBrain.Pack.Paused -> "Paused at ${OfflineText.size(p.done)} of $brainSize · ${p.reason}"
                OfflineBrain.Pack.Verifying -> "Checking the download…"
                OfflineBrain.Pack.Ready -> "Downloaded · $brainSize"
                is OfflineBrain.Pack.Failed -> p.message
            },
            ready = brainPack == OfflineBrain.Pack.Ready, error = brainPack is OfflineBrain.Pack.Failed,
            progress = (brainPack as? OfflineBrain.Pack.Downloading)?.let { it.done.toFloat() / it.total },
            action = when (brainPack) {
                OfflineBrain.Pack.Ready -> "Remove"; is OfflineBrain.Pack.Downloading -> "Pause"
                is OfflineBrain.Pack.Paused -> "Resume"; OfflineBrain.Pack.Verifying -> null; else -> "Download"
            },
        ) {
            when (brainPack) {
                OfflineBrain.Pack.Ready -> confirmBrainRemove = true
                is OfflineBrain.Pack.Downloading -> OfflineBrain.pauseDownload()
                is OfflineBrain.Pack.Paused -> OfflineBrain.download()
                else -> confirmBrain = true
            }
        }

        Text(
            "With signal, your AI (Gemini, Claude or OpenAI) does this work. Packs take over with no signal or no data, " +
                "for example during load-shedding. The offline brain's other settings are in AI & voice.",
            style = MaterialTheme.typography.bodySmall, color = muted, modifier = Modifier.padding(horizontal = 4.dp),
        )
        Box(Modifier.heightIn(min = 16.dp))

        confirmDownload?.let { pack ->
            AlertDialog(
                onDismissRequest = { confirmDownload = null },
                title = { Text("Download ${pack.title}?") },
                text = { Text("About ${pack.approxMb} MB from Hugging Face (${pack.repo}). Use Wi-Fi. Keep Ubuntu Vision open until it finishes.\n\nLicense: ${pack.license}") },
                confirmButton = { TextButton(onClick = { TranslationPacks.download(pack); confirmDownload = null }) { Text("Download") } },
                dismissButton = { TextButton(onClick = { confirmDownload = null }) { Text("Cancel") } },
            )
        }
        confirmDelete?.let { pack ->
            AlertDialog(
                onDismissRequest = { confirmDelete = null },
                title = { Text("Remove ${pack.title}?") },
                text = { Text("Frees about ${pack.approxMb} MB. You can download it again later.") },
                confirmButton = { TextButton(onClick = { TranslationPacks.delete(pack); confirmDelete = null }) { Text("Remove") } },
                dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Keep") } },
            )
        }
        if (confirmBrain) AlertDialog(
            onDismissRequest = { confirmBrain = false },
            title = { Text("Download the offline brain?") },
            text = { Text("Gemma 4 is $brainSize. It downloads on Wi-Fi only, never on mobile data, and keeps going if you leave the app (a notification shows how far it is). It can be paused, resumed and removed here any time. It needs about ${OfflineText.size(OfflineBrain.MODEL_BYTES + 1_500_000_000L)} of free space, including its speed-up cache.") },
            confirmButton = { TextButton(onClick = { confirmBrain = false; OfflineBrain.download() }) { Text("Download") } },
            dismissButton = { TextButton(onClick = { confirmBrain = false }) { Text("Not now") } },
        )
        if (confirmBrainRemove) AlertDialog(
            onDismissRequest = { confirmBrainRemove = false },
            title = { Text("Remove the offline brain?") },
            text = { Text("This frees ${OfflineText.size(OfflineBrain.bytesOnPhone())}. Getting it back means downloading $brainSize again on Wi-Fi.") },
            confirmButton = { TextButton(onClick = { confirmBrainRemove = false; OfflineBrain.remove() }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { confirmBrainRemove = false }) { Text("Keep") } },
        )
    }
}

/** Offline & data as a screen of its own, for places outside Settings (the Languages tab). */
@Composable
fun OfflineDataScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubHeader("Offline & data", onBack = onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) { OfflineDataPage() }
    }
}

/** A link row to Offline & data, for pages whose downloads moved there. */
@Composable
fun ManageDownloadsRow(summary: String, onClick: () -> Unit) {
    ScreenCard(padded = false) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconDot(Icons.Default.CloudDownload, RowHue.TEAL)
            Column(Modifier.weight(1f)) {
                Text("Manage downloads in Offline & data", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(summary, style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PackCard(
    icon: ImageVector, hue: RowHue, title: String, subtitle: String, status: String, ready: Boolean, error: Boolean,
    progress: Float?, action: String?, onAction: () -> Unit,
) {
    ScreenCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconDot(icon, hue) // coloured circle, as on the More list
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    status, style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                    color = when { error -> MaterialTheme.colorScheme.error; ready -> MaterialTheme.colorScheme.primary; else -> MaterialTheme.colorScheme.onSurfaceVariant },
                )
                progress?.let { LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) }
            }
            action?.let { PillButton(onClick = onAction) { Text(it) } }
        }
    }
}
