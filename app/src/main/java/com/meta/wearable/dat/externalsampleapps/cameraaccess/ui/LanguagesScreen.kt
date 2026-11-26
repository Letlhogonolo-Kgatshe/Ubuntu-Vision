package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Translate
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.luminance
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext
import com.meta.wearable.dat.externalsampleapps.cameraaccess.interpreter.Interpreter
import za.openvision.satranslate.SaLanguage
import za.openvision.satranslate.SaLanguages
import za.openvision.satranslate.TranslationPack
import za.openvision.satranslate.TranslationPacks
import za.openvision.satranslate.Translator
import kotlinx.coroutines.launch

/** South Africa's 12 official languages: offline packs, availability, and a translation box. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagesScreen(onBack: () -> Unit) {
    val status by TranslationPacks.status.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var from by remember { mutableStateOf(SaLanguages.byCode("en")) }
    var to by remember { mutableStateOf(SaLanguages.byCode("zu")) }
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var confirmDownload by remember { mutableStateOf<TranslationPack?>(null) }
    var confirmDelete by remember { mutableStateOf<TranslationPack?>(null) }
    BackHandler(onBack = onBack)

    Scaffold(
        topBar = { TabHeader("Languages") },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ---- Try it ----
            SectionLabel("Translate")
            ScreenCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                LanguagePicker(from, Modifier.weight(1f)) { from = it; output = null }
                IconButton(onClick = { val f = from; from = to; to = f; output = null }) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = "Swap languages")
                }
                LanguagePicker(to, Modifier.weight(1f)) { to = it; output = null }
            }
            OutlinedTextField(
                value = input, onValueChange = { input = it.take(com.meta.wearable.dat.externalsampleapps.cameraaccess.util.InputChecks.TRANSLATE_MAX_CHARS) },
                label = { Text("Text in ${from.name}") },
                supportingText = { Text("${input.length} / ${com.meta.wearable.dat.externalsampleapps.cameraaccess.util.InputChecks.TRANSLATE_MAX_CHARS}") },
                modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp),
            )
            Button(
                enabled = input.isNotBlank() && !busy,
                onClick = {
                    busy = true; output = null
                    scope.launch {
                        output = try {
                            val r = Translator.translate(input, from, to)
                            "${r.text}\n\n— ${r.engine}"
                        } catch (e: Exception) {
                            "⚠ ${e.message}"
                        }
                        busy = false
                    }
                },
            ) { Text(if (busy) "Translating…" else "Translate") }
            Text(Translator.routeLabel(from, to), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            output?.let {
                SelectionContainer {
                    Text(it, Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background, RoundedCornerShape(14.dp)).padding(12.dp), style = MaterialTheme.typography.bodyLarge)
                }
            }
            }

            // Live interpreter as a row, like the mockup.
            ScreenCard(padded = false) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = androidx.compose.ui.semantics.Role.Button) { Interpreter.open(context, them = to, you = from) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Default.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)) {
                        Text("Live interpreter", style = MaterialTheme.typography.bodyLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                        Text("${from.name} ⇄ ${to.name}, out loud", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // ---- Offline models ----
            val nllbOn = TranslationPacks.all.any { "*" in it.directions && status[it.id]?.installed == true }
            val offlineCount = SaLanguages.all.count { coverage(it, status).second == OfflineGreen }
            val usedMb = TranslationPacks.all.filter { status[it.id]?.installed == true }.sumOf { TranslationPacks.diskBytes(it) } / 1_000_000
            SectionLabel("Offline models")
            val freeMb = context.filesDir.usableSpace / 1_000_000
            Column(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("$offlineCount of ${SaLanguages.all.count { !it.isSignLanguage }} languages offline", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text("$usedMb MB used", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                // Language packs' share of the phone's space they could use (used + free).
                LinearProgressIndicator(
                    progress = { if (usedMb + freeMb > 0) usedMb.toFloat() / (usedMb + freeMb) else 0f },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    trackColor = MaterialTheme.colorScheme.background,
                )
                Text("%.1f GB free on this phone".format(freeMb / 1000.0), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val main = TranslationPacks.all.filter { "*" in it.directions }
            val extra = TranslationPacks.all.filterNot { "*" in it.directions }
            main.forEachIndexed { n, pack ->
                PackRow(pack, status[pack.id] ?: TranslationPacks.Status(false), if (n == 0) "Recommended" else null,
                    onDownload = { confirmDownload = pack }, onDelete = { confirmDelete = pack })
            }
            Fold("More packs", "${extra.count { status[it.id]?.installed == true }} of ${extra.size} installed") {
                Text(
                    "Small single-direction models: use them instead of NLLB to save space, or for Tshivenda.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                extra.forEach { pack ->
                    val covered = nllbOn && pack.directions.all { d -> d.split(">").all { c -> SaLanguages.byCode(c).nllb != null } }
                    PackRow(pack, status[pack.id] ?: TranslationPacks.Status(false), if (covered) "Not needed: NLLB covers this" else null,
                        onDownload = { confirmDownload = pack }, onDelete = { confirmDelete = pack })
                }
            }

            // ---- Coverage ----
            Fold("Language coverage", "$offlineCount offline") {
                SaLanguages.all.forEach { lang ->
                    val (label, color) = coverage(lang, status)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(lang.name, style = MaterialTheme.typography.bodyLarge)
                            if (lang.nativeName != lang.name) Text(lang.nativeName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(label, style = MaterialTheme.typography.labelMedium, color = readableStatus(color))
                    }
                }
            }

            // ---- Voices ----
            if (!Interpreter.hasQfrency(context)) {
                Fold("Voices", "English only on this phone") {
                    Text(
                        "Translations are spoken by whichever installed voice engine has the language, otherwise shown on screen. Free: sherpa-onnx (Afrikaans, Setswana). Paid: Qfrency (all languages).",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse("https://k2-fsa.github.io/sherpa/onnx/tts/apk-engine.html")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        }) { Text("Free voices") }
                        OutlinedButton(onClick = {
                            runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse("market://details?id=${Interpreter.QFRENCY}")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        }) { Text("Qfrency") }
                    }
                }
            }
            Box(Modifier.height(24.dp))
        }
    }

    confirmDownload?.let { pack ->
        AlertDialog(
            onDismissRequest = { confirmDownload = null },
            title = { Text("Download ${pack.title}?") },
            text = { Text("About ${pack.approxMb} MB from Hugging Face (${pack.repo}). Use Wi-Fi. Keep OpenVision open until it finishes.\n\nLicense: ${pack.license}") },
            confirmButton = { TextButton(onClick = { TranslationPacks.download(pack); confirmDownload = null }) { Text("Download") } },
            dismissButton = { TextButton(onClick = { confirmDownload = null }) { Text("Cancel") } },
        )
    }
    confirmDelete?.let { pack ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete ${pack.title}?") },
            text = { Text("Frees about ${pack.approxMb} MB. You can download it again later.") },
            confirmButton = { TextButton(onClick = { TranslationPacks.delete(pack); confirmDelete = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } },
        )
    }
}

private val OfflineGreen = Color(0xFF16A34A)

private fun coverage(lang: SaLanguage, status: Map<String, TranslationPacks.Status>): Pair<String, Color> {
    val nllb = TranslationPacks.all.any { "*" in it.directions && status[it.id]?.installed == true }
    val opus = status.filterKeys { it.startsWith("opus-") && it.split('-').drop(1).contains(lang.code) }.values.any { it.installed }
    return when {
        lang.isSignLanguage -> "Not supported yet" to Color(0xFF9CA3AF)
        lang.code == "en" && (nllb || opus) -> "Offline" to OfflineGreen
        lang.nllb != null && nllb -> "Offline · NLLB" to OfflineGreen
        opus -> "Offline · OPUS-MT" to OfflineGreen
        lang.nllb != null -> "Offline after NLLB download" to Color(0xFFD97706)
        else -> "Online only" to Color(0xFF2563EB)
    }
}

@Composable
private fun LanguagePicker(selected: SaLanguage, modifier: Modifier = Modifier, onPick: (SaLanguage) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) { Text(selected.name, maxLines = 1) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SaLanguages.all.filterNot { it.isSignLanguage }.forEach { l ->
                DropdownMenuItem(text = { Text(l.name) }, onClick = { onPick(l); open = false })
            }
        }
    }
}

/** One translation pack: name, short description, size, and its action on the right. */
@Composable
private fun PackRow(pack: TranslationPack, s: TranslationPacks.Status, tag: String?, onDownload: () -> Unit, onDelete: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(pack.title, fontWeight = FontWeight.SemiBold)
                tag?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
            }
            if (s.installed) InstalledChip()
            when {
                s.downloading -> TextButton(onClick = { TranslationPacks.cancel(pack) }) { Text("Cancel") }
                s.installed -> TextButton(onClick = onDelete) { Text("Delete") }
                pack.downloadable -> OutlinedButton(onClick = onDownload) { Text("Download") }
            }
        }
        Text(pack.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val size = if (s.installed) "${TranslationPacks.diskBytes(pack) / 1_000_000} MB used" else "~${pack.approxMb} MB"
        Text(
            listOfNotNull(size, pack.license, if (!s.installed && !pack.downloadable) "installed from a computer" else null).joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (s.downloading) LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
        s.error?.let { Text("Download failed: $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    }
}

/** A tap-to-open group with a one-line summary. */
@Composable
private fun Fold(title: String, summary: String, content: @Composable () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (open) "▾ " else "▸ ", color = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
            Text(summary, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (open) content()
    }
}

/** "Installed" as a chip that passes contrast in light and dark (the plain green text was 2.6:1). */
@Composable
private fun InstalledChip() {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Text(
        "Installed",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = if (dark) Color(0xFFBBF7D0) else Color(0xFF14532D),
        modifier = Modifier.padding(end = 8.dp)
            .background(if (dark) Color(0xFF14532D) else Color(0xFFDCFCE7), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
