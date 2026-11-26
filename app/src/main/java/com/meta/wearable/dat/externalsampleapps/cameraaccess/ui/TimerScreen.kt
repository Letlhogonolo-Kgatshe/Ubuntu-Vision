package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.activity.compose.BackHandler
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.AlertStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.Alerts
import kotlinx.coroutines.delay

private data class Preset(val name: String, val minutes: Int, val icon: String, val color: Color)

private val PRESETS = listOf(
    Preset("Pomodoro", 25, "🍅", Color(0xFF4A2A26)),
    Preset("Rooibos", 4, "☕", Color(0xFF3A2E22)),
    Preset("Pasta", 10, "🍝", Color(0xFF2F3A26)),
    Preset("Power nap", 20, "🌙", Color(0xFF232C3F)),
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

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), MaterialTheme.colorScheme.background), endY = 900f))
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        SubHeader("Timer", onBack = onBack)

        // The display: the running timer counting down, or the time you're setting.
        val shown = if (top != null) {
            val left = ((top.atMillis - now) / 1000).coerceAtLeast(0)
            "%02d:%02d".format(left / 60, left % 60)
        } else "%02d:00".format(minutes)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.width(250.dp).background(Color(0xFF1A1F1D), RoundedCornerShape(28.dp)).padding(10.dp),
            ) {
                Box(
                    Modifier.fillMaxWidth().height(108.dp).background(Color(0xFF9EB2A1), RoundedCornerShape(18.dp))
                        .semantics {
                            contentDescription = if (top != null) "${top.title}: $shown left" else "$minutes minutes"
                            liveRegion = LiveRegionMode.Polite
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(shown, fontFamily = FontFamily.Monospace, fontSize = 64.sp, color = Color(0xFF1D2A22), letterSpacing = 2.sp)
                }
            }
        }

        if (top != null) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(top.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                OutlinedButton(onClick = { AlertStore.cancel(context, top.id) }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Cancel this timer") }
                running.drop(1).forEach { t ->
                    val left = ((t.atMillis - now) / 1000).coerceAtLeast(0)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("${t.title} · %d:%02d".format(left / 60, left % 60), modifier = Modifier.weight(1f))
                        androidx.compose.material3.TextButton(onClick = { AlertStore.cancel(context, t.id) }) { Text("Cancel") }
                    }
                }
                Text("Or set another one below.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Stepper
        Row(Modifier.fillMaxWidth().padding(horizontal = 32.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalIconButton(onClick = { minutes = (minutes - 1).coerceAtLeast(1); label = null }, modifier = Modifier.size(52.dp)) { Text("−", fontSize = 26.sp) }
            Box(
                Modifier.weight(1f).height(52.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(26.dp)),
                contentAlignment = Alignment.Center,
            ) { Text("${minutes}m", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold) }
            FilledTonalIconButton(onClick = { minutes = (minutes + 1).coerceAtMost(180); label = null }, modifier = Modifier.size(52.dp)) { Text("+", fontSize = 26.sp) }
        }

        Button(
            onClick = { message = Alerts.startTimer(context, minutes * 60, label) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(56.dp),
            shape = RoundedCornerShape(28.dp),
        ) { Text("▶  Start" + (label?.let { " $it" } ?: ""), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 24.dp)) }

        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Surface(
                onClick = { speak = !speak; SettingsManager.alertsSpeak = speak },
                shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.semantics { contentDescription = "Say it out loud when done: " + if (speak) "on" else "off" },
            ) {
                Text(
                    "🔊 Say it out loud: " + if (speak) "Yes" else "No",
                    style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }

        Text("For you", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 16.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PRESETS.forEach { p ->
                Surface(
                    onClick = { minutes = p.minutes; label = p.name.lowercase() },
                    shape = RoundedCornerShape(24.dp), color = p.color, contentColor = Color.White,
                    modifier = Modifier.size(150.dp),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Text(p.icon, fontSize = 28.sp)
                        Column {
                            Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${p.minutes} min", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(110.dp))
    }
}
