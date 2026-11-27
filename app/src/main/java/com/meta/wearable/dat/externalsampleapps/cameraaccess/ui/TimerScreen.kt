package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.RamenDining
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import com.meta.wearable.dat.externalsampleapps.cameraaccess.util.TimeSpan
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.AlertStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.Alerts
import kotlinx.coroutines.delay

private data class Preset(val name: String, val minutes: Int, val icon: ImageVector, val color: Color)

private val PRESETS = listOf(
    Preset("Pomodoro", 25, Icons.Default.HourglassTop, Color(0xFF4A2A26)),
    Preset("Rooibos", 4, Icons.Default.LocalCafe, Color(0xFF3A2E22)),
    Preset("Pasta", 10, Icons.Default.RamenDining, Color(0xFF2F3A26)),
    Preset("Power nap", 20, Icons.Default.Bedtime, Color(0xFF232C3F)),
)

/** Opal-style timer: a digital display, a minutes stepper, Start, and presets. Shows running timers too. */
@Composable
fun TimerScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val alerts by AlertStore.items.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }
    val running = alerts.filter { it.kind != AlertStore.REMINDER && it.atMillis > now }
    var minutes by rememberSaveable { mutableStateOf(5) }
    var label by rememberSaveable { mutableStateOf<String?>(null) }
    var speak by remember { mutableStateOf(SettingsManager.alertsSpeak) }
    var message by remember { mutableStateOf<String?>(null) }
    val top = running.firstOrNull()
    // Finished timers from the last day, newest first, so old ones can be cleared away.
    val finished = alerts.filter { it.kind != AlertStore.REMINDER && it.atMillis <= now }.sortedByDescending { it.atMillis }
    var toConfirm by remember { mutableStateOf<AlertStore.Item?>(null) }

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), MaterialTheme.colorScheme.background), endY = 900f))
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        SubHeader("Timer", onBack = onBack)

        // The display: the running timer counting down, or the time you're setting.
        // Seconds on the display: what's left on the running timer, or the time being set. Under a day it's a clock;
        // longer, the two largest units ("2mo 1w") with the full breakdown in words underneath.
        val shownSeconds = if (top != null) ((top.atMillis - now) / 1000).coerceAtLeast(0) else minutes * 60L
        val shown = TimeSpan.short(shownSeconds)
        val inWords = TimeSpan.words(shownSeconds)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.width(250.dp).background(Color(0xFF1A1F1D), RoundedCornerShape(28.dp)).padding(10.dp),
            ) {
                Box(
                    Modifier.fillMaxWidth().height(108.dp).background(Color(0xFF9EB2A1), RoundedCornerShape(18.dp))
                        .semantics {
                            contentDescription = if (top != null) "${top.title}: $inWords left" else inWords
                            liveRegion = LiveRegionMode.Polite
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        shown, fontFamily = FontFamily.Monospace, color = Color(0xFF1D2A22), letterSpacing = 2.sp, maxLines = 1,
                        fontSize = when { shown.length > 7 -> 38.sp; shown.length > 5 -> 46.sp; else -> 64.sp },
                    )
                }
            }
        }
        // A day or longer: spell out every unit (years down to seconds) under the display.
        if (shownSeconds >= 86_400) {
            Text(
                inWords, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            )
        }

        if (top != null) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(top.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                OutlinedButton(onClick = { toConfirm = top }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Cancel this timer") }
                running.drop(1).forEach { t ->
                    val left = ((t.atMillis - now) / 1000).coerceAtLeast(0)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("${t.title} · ${TimeSpan.short(left)}", modifier = Modifier.weight(1f))
                        androidx.compose.material3.TextButton(onClick = { toConfirm = t }) { Text("Cancel") }
                    }
                }
                Text("Or set another one below.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Stepper
        Row(Modifier.fillMaxWidth().padding(horizontal = 32.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalIconButton(onClick = { minutes = (minutes - 1).coerceAtLeast(1); label = null }, modifier = Modifier.size(52.dp)) { Icon(Icons.Default.Remove, contentDescription = "One minute less") }
            // Type any number of minutes (up to 9,999,999, about 19 years) instead of tapping − / + many times.
            var typed by remember(minutes) { mutableStateOf(minutes.toString()) }
            Box(
                Modifier.weight(1f).height(52.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.text.BasicTextField(
                        value = typed,
                        onValueChange = { v ->
                            typed = v.filter(Char::isDigit).take(7)
                            typed.toIntOrNull()?.takeIf { it in 1..TimeSpan.MAX_MINUTES }?.let { minutes = it; label = null }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface,
                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        ),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                            imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                        ),
                        modifier = Modifier.width(112.dp).semantics { contentDescription = "Minutes, type a number from 1 to 9999999" },
                    )
                    Text(" min", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            FilledTonalIconButton(onClick = { minutes = (minutes + 1).coerceAtMost(TimeSpan.MAX_MINUTES); label = null }, modifier = Modifier.size(52.dp)) { Icon(Icons.Default.Add, contentDescription = "One minute more") }
        }

        Button(
            onClick = { message = Alerts.startTimer(context, minutes * 60, label) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(56.dp),
            shape = RoundedCornerShape(28.dp),
        ) { Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.padding(end = 8.dp)); Text("Start" + (label?.let { " $it" } ?: ""), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 24.dp)) }

        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Surface(
                onClick = { speak = !speak; SettingsManager.alertsSpeak = speak },
                shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.semantics { contentDescription = "Say it out loud when done: " + if (speak) "on" else "off" },
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (speak) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(18.dp))
                    Text("Say it out loud: " + if (speak) "Yes" else "No", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Text("For you", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 16.dp))
        // Small pills (owner's request): icon, name and minutes on one line; swipe sideways for more.
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PRESETS.forEach { p ->
                Surface(
                    onClick = { minutes = p.minutes; label = p.name.lowercase() },
                    shape = RoundedCornerShape(50), color = p.color, contentColor = Color.White,
                    modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "${p.name}, ${p.minutes} minutes" },
                ) {
                    Row(Modifier.padding(start = 14.dp, end = 16.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(p.icon, contentDescription = null, tint = Color.White, modifier = Modifier.padding(end = 8.dp).size(18.dp))
                        Text(p.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(" · ${p.minutes} min", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f), maxLines = 1)
                    }
                }
            }
        }
        if (finished.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Recent timers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
            ScreenCard(Modifier.padding(horizontal = 16.dp), padded = false) {
                finished.forEach { t ->
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                            Text(t.title, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Finished " + java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(t.atMillis)) +
                                    if (t.totalSeconds > 0) " · ${TimeSpan.words(t.totalSeconds.toLong())}" else "",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        androidx.compose.material3.IconButton(onClick = { toConfirm = t }) {
                            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Default.Delete, contentDescription = "Delete ${t.title}")
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(110.dp))
    }

    toConfirm?.let { t ->
        val stillRunning = t.atMillis > now
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { toConfirm = null },
            title = { Text(if (stillRunning) "Cancel \u201c${t.title}\u201d?" else "Delete \u201c${t.title}\u201d?") },
            text = { Text(if (stillRunning) "The timer stops and won't go off." else "It's removed from your recent timers and today's plan.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { AlertStore.cancel(context, t.id); toConfirm = null }) {
                    Text(if (stillRunning) "Cancel timer" else "Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { toConfirm = null }) { Text("Keep") } },
        )
    }
}
