package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.ActivityEntry
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.ActivityLog
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.ActivityLogBook
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.ActivityOutcome
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * "What Ubuntu Vision did" (More → Settings): every tool the assistant ran, newest first, grouped by day.
 * Tap a row for its details. Kept on this phone only; [ActivityLog] holds the last 500 actions or 30 days.
 */
@Composable
fun ActivityLogScreen(onBack: () -> Unit) {
    val entries by ActivityLog.entries.collectAsStateWithLifecycle()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    val open = entries.firstOrNull { it.id == openId }
    BackHandler { onBack() }

    Column(Modifier.fillMaxSize()) {
        SubHeader("What Ubuntu Vision did", onBack = onBack) {
            if (entries.isNotEmpty()) {
                IconButton(onClick = { confirmClear = true }) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Clear log")
                }
            }
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (entries.isEmpty()) {
                item {
                    ScreenCard {
                        Text("Nothing yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "When the assistant sets a timer, saves a note, checks a message or does anything else for you, " +
                                "it's listed here: what, when, which AI asked and how it went. It stays on this phone.",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                item {
                    Text(
                        "On this phone only. What you said and the results aren't kept, just what was done. " +
                            "The last ${ActivityLogBook.MAX_ENTRIES} actions or 30 days.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                entries.groupBy { activityDayLabel(it.at) }.forEach { (label, dayEntries) ->
                    item(key = "label-$label") { SectionLabel(label) }
                    item(key = "group-$label") {
                        ScreenCard(padded = false) {
                            dayEntries.forEachIndexed { i, e ->
                                ActivityRow(e) { openId = e.id }
                                if (i < dayEntries.lastIndex) HorizontalDivider(Modifier.padding(start = 64.dp), color = MaterialTheme.colorScheme.background)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.padding(8.dp)) }
        }
    }

    if (open != null) ActivityDetails(open, onDismiss = { openId = null })

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            icon = { Icon(Icons.Default.DeleteSweep, contentDescription = null) },
            title = { Text("Clear the log?") },
            text = { Text("This removes the list of everything Ubuntu Vision did from this phone. It doesn't undo any of it. It can't be undone.") },
            confirmButton = { TextButton(onClick = { ActivityLog.clear(); openId = null; confirmClear = false }) { Text("Clear log") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ActivityRow(e: ActivityEntry, onClick: () -> Unit) {
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(e.at))
    val bad = e.outcome.isProblem()
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "${e.summary}, ${e.outcome.label}, at $time, asked by ${e.source}" }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(34.dp).background(
                if (bad) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer, CircleShape,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                activityIcon(e.tool), contentDescription = null, modifier = Modifier.size(18.dp),
                tint = if (bad) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(e.summary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${e.outcome.label} · ${e.source}",
                style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (bad) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(time, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ActivityDetails(e: ActivityEntry, onDismiss: () -> Unit) {
    val whenText = SimpleDateFormat("EEE d MMM yyyy, HH:mm:ss", Locale.getDefault()).format(Date(e.at))
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(activityIcon(e.tool), contentDescription = null) },
        title = { Text(e.summary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DetailLine("When", whenText)
                DetailLine("Asked by", e.source)
                DetailLine("Outcome", e.outcome.label)
                e.note?.let { DetailLine("Why", it) }
                DetailLine("Tool", e.tool)
                DetailLine("Details", e.details.ifBlank { "None" })
                Text(
                    "Words, numbers and messages are never kept here, only their length.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun ActivityOutcome.isProblem() =
    this == ActivityOutcome.FAILED || this == ActivityOutcome.NO_PERMISSION || this == ActivityOutcome.NOT_CONFIRMED ||
        this == ActivityOutcome.DUPLICATE

private fun activityIcon(tool: String): ImageVector = when (tool) {
    "set_timer", "timer_or_reminder" -> Icons.Default.Timer
    "start_pomodoro" -> Icons.Default.HourglassTop
    "create_reminder" -> Icons.Default.Alarm
    "calendar" -> Icons.Default.Event
    "note", "notes" -> Icons.Default.EditNote
    "copy_to_clipboard" -> Icons.Default.ContentCopy
    "meetings", "start_meeting_notes" -> Icons.Default.EventNote
    "faces" -> Icons.Default.Face
    "translate", "start_interpreter" -> Icons.Default.Translate
    "memory" -> Icons.Default.Psychology
    "look_and_do", "read_page", "read" -> Icons.Default.DocumentScanner
    "sos" -> Icons.Default.HealthAndSafety
    "location_reminder" -> Icons.Default.Place
    "fact_check" -> Icons.Default.FactCheck
    "scam_check", "check_this" -> Icons.Default.Shield
    "stop_speaking" -> Icons.AutoMirrored.Filled.VolumeOff
    "camera_privacy" -> Icons.Default.VisibilityOff
    "log_meal" -> Icons.Default.Restaurant
    "count_money" -> Icons.Default.Payments
    "explain_document" -> Icons.Default.Description
    "grocery_total" -> Icons.Default.ShoppingCart
    "share_trip" -> Icons.Default.Share
    "hearing_boost" -> Icons.Default.Hearing
    "call_control" -> Icons.Default.Call
    "find_object" -> Icons.Default.Search
    "daily_briefing" -> Icons.Default.WbSunny
    "search_documents" -> Icons.AutoMirrored.Filled.MenuBook
    "web_search" -> Icons.Default.Search
    else -> Icons.Default.AutoAwesome
}

/** "Today", "Yesterday", or "Mon 24 Nov". */
private fun activityDayLabel(ms: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    val today = Calendar.getInstance()
    fun same(a: Calendar, b: Calendar) = a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    if (same(c, today)) return "Today"
    today.add(Calendar.DAY_OF_YEAR, -1)
    if (same(c, today)) return "Yesterday"
    return SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date(ms))
}
