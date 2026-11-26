package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
        topBar = {
            TopAppBar(
                title = { Text("Languages") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ---- Try it ----
            Text("Translate", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                LanguagePicker(from, Modifier.weight(1f)) { from = it; output = null }
                IconButton(onClick = { val f = from; from = to; to = f; output = null }) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = "Swap languages")
                }
                LanguagePicker(to, Modifier.weight(1f)) { to = it; output = null }
            }
            Text(Translator.routeLabel(from, to), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = { Interpreter.open(context, them = to, you = from) }, modifier = Modifier.fillMaxWidth()) {
                Text("Live interpreter: ${from.name} ⇄ ${to.name}")
            }
            if (!Interpreter.hasQfrency(context)) {
                OutlinedButton(onClick = {
                    runCatching {
                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("market://details?id=${Interpreter.QFRENCY}")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Get South African voices (Qfrency TTS, paid)") }
                OutlinedButton(onClick = {
                    runCatching {
                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://k2-fsa.github.io/sherpa/onnx/tts/apk-engine.html")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Free voices: Afrikaans & Setswana (sherpa-onnx)") }
                Text(
                    "Your phone only speaks English. Qfrency adds voices for all 11 official languages (bought per voice in its app). Free: sherpa-onnx's Afrikaans (af_ZA) and Setswana (tn_ZA) voice engines, or eSpeak NG (robotic). OpenVision uses whichever installed engine has the language.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedTextField(
                value = input, onValueChange = { input = it },
                label = { Text("Text in ${from.name}") },
                modifier = Modifier.fillMaxWidth().height(110.dp),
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
            output?.let {
                SelectionContainer {
                    Text(it, Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)).padding(12.dp))
                }
            }

            // ---- Coverage ----
            Text("Official languages", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            SaLanguages.all.forEach { lang ->
                val (label, color) = coverage(lang, status)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(lang.name, style = MaterialTheme.typography.bodyLarge)
                        if (lang.nativeName != lang.name) Text(lang.nativeName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(label, style = MaterialTheme.typography.labelMedium, color = color)
                }
            }

            // ---- Packs ----
            Text("Offline models", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Text(
                "Downloaded once over Wi-Fi, then translation works without internet. NLLB covers 9 languages; the small OPUS-MT packs are a lighter option for single directions and can be chained through English. Tshivenda and isiNdebele use your online AI for now.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TranslationPacks.all.forEach { pack ->
                val s = status[pack.id] ?: TranslationPacks.Status(false)
                Column(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(pack.title, fontWeight = FontWeight.SemiBold)
                    Text(pack.description, style = MaterialTheme.typography.bodySmall)
                    Text("~${pack.approxMb} MB · ${pack.license}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    when {
                        s.downloading -> {
                            LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${(s.progress * 100).toInt()}%", Modifier.weight(1f))
                                TextButton(onClick = { TranslationPacks.cancel(pack) }) { Text("Cancel") }
                            }
                        }
                        s.installed -> Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Installed", color = Color(0xFF16A34A), modifier = Modifier.weight(1f))
                            TextButton(onClick = { confirmDelete = pack }) { Text("Delete") }
                        }
                        else -> {
                            s.error?.let { Text("Download failed: $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                            if (pack.downloadable) {
                                OutlinedButton(onClick = { confirmDownload = pack }) { Text("Download") }
                            } else {
                                Text("Not hosted online yet: installed from a computer (see sa-translate README). Online translation covers it meanwhile.",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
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

private fun coverage(lang: SaLanguage, status: Map<String, TranslationPacks.Status>): Pair<String, Color> {
    val nllb = status["nllb"]?.installed == true
    val opus = status.filterKeys { it.startsWith("opus-") && it.split('-').drop(1).contains(lang.code) }.values.any { it.installed }
    return when {
        lang.isSignLanguage -> "Not supported yet" to Color(0xFF9CA3AF)
        lang.code == "en" -> "Offline (any pack)" to Color(0xFF16A34A)
        lang.nllb != null && nllb -> "Offline · NLLB" to Color(0xFF16A34A)
        opus -> "Offline · OPUS-MT" to Color(0xFF16A34A)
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
