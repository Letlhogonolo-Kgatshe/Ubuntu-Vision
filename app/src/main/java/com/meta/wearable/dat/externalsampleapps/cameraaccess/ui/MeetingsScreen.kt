package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings.Meeting
import com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings.MeetingLogic
import com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings.MeetingRecorder
import com.meta.wearable.dat.externalsampleapps.cameraaccess.meetings.MeetingStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/** Port of the iOS OpenVision app's MeetingsView: list of recorded meetings, and each one's notes + transcript. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeetingsScreen(onBack: () -> Unit) {
    val meetings by MeetingStore.meetings.collectAsStateWithLifecycle()
    val recorder by MeetingRecorder.state.collectAsStateWithLifecycle()
    var openId by remember { mutableStateOf<String?>(null) }
    // Back: close an open meeting first, then leave Meetings.
    BackHandler { if (openId != null) openId = null else onBack() }
    var confirmDelete by remember { mutableStateOf<Meeting?>(null) }
    val open = meetings.firstOrNull { it.id == openId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(open?.title ?: "Meetings", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = { if (open != null) openId = null else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (open != null && !open.isRecording) {
                        IconButton(onClick = { confirmDelete = open }) { Icon(Icons.Default.Delete, contentDescription = "Delete meeting") }
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                open != null -> MeetingDetail(open, isSummarizing = recorder.summarizingId == open.id)
                meetings.isEmpty() -> Text(
                    "No meetings yet. While the assistant is on, say \"Ok Vision, start taking notes\" (or ask Gemini to take notes), then \"stop taking notes\" when you're done.",
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(meetings, key = { it.id }) { m ->
                        Column(Modifier.fillMaxWidth().clickable { openId = m.id }.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(if (m.isRecording) "Recording…" else m.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1,
                                color = if (m.isRecording) Color(0xFFDC2626) else MaterialTheme.colorScheme.onSurface)
                            Text(
                                SimpleDateFormat("EEE d MMM, HH:mm", Locale.getDefault()).format(Date(m.startedAt)) +
                                    " · ${MeetingLogic.clock(m.durationSeconds)} · ${MeetingLogic.wordCount(m.transcript)} words",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    confirmDelete?.let { m ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete this meeting?") },
            text = { Text("Its notes and transcript are removed from this phone. This can't be undone.") },
            confirmButton = { TextButton(onClick = { MeetingStore.delete(m.id); confirmDelete = null; openId = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun MeetingDetail(m: Meeting, isSummarizing: Boolean) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(
                SimpleDateFormat("EEEE d MMMM yyyy, HH:mm", Locale.getDefault()).format(Date(m.startedAt)) + " · ${MeetingLogic.clock(m.durationSeconds)}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val s = m.summary
        when {
            m.isRecording -> item { Text("Still recording. Say \"stop taking notes\" or tap Stop on the camera screen.") }
            isSummarizing -> item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("  Writing the summary…")
                }
            }
            s != null -> {
                if (s.overview.isNotEmpty()) item { Section("Summary") { Text(s.overview) } }
                item {
                    Section("Decisions") {
                        if (s.decisions.isEmpty()) Text("None recorded.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        s.decisions.forEach { Text("• $it") }
                    }
                }
                item {
                    Section("Action items") {
                        if (s.actionItems.isEmpty()) Text("None recorded.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        s.actionItems.forEach {
                            androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.Top) {
                                Icon(Icons.Default.CheckBoxOutlineBlank, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(20.dp))
                                Text(it.spoken)
                            }
                        }
                    }
                }
                m.summarizedBy?.let { item { Text("Summary by $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
            }
            else -> item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(m.summaryError?.let { "No summary yet: $it" } ?: "No summary yet.")
                    Button(onClick = { MeetingRecorder.summarize(m.id) }) { Text("Summarise") }
                }
            }
        }
        if (s != null && !isSummarizing && !m.isRecording) {
            item { OutlinedButton(onClick = { MeetingRecorder.summarize(m.id) }) { Text("Summarise again") } }
        }
        item { Text("Transcript", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp)) }
        if (m.segments.isEmpty()) item { Text("Nothing transcribed.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(m.segments) { seg ->
            Row {
                Text(MeetingLogic.clock(seg.atSeconds), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 8.dp, top = 2.dp))
                Text(seg.text)
            }
        }
        item { Box(Modifier.padding(bottom = 32.dp)) }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, fontWeight = FontWeight.SemiBold)
        content()
    }
}

/** Red banner on the camera screen while meeting notes are being taken. */
@Composable
fun MeetingBanner(onStop: () -> Unit, modifier: Modifier = Modifier) {
    val state by MeetingRecorder.state.collectAsStateWithLifecycle()
    val meetings by MeetingStore.meetings.collectAsStateWithLifecycle()
    if (!state.isRecording) return
    val meeting = meetings.firstOrNull { it.id == state.recordingId }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.recordingId) { while (true) { delay(1000); tick++ } }
    val seconds = remember(tick, meeting) { meeting?.durationSeconds ?: 0 }

    Column(
        modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(16.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(Color(0xFFEF4444), CircleShape))
            Text("  Taking notes · ${MeetingLogic.clock(seconds)}", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Button(onClick = onStop) { Text("Stop") }
        }
        val live = state.livePartial.ifBlank { meeting?.segments?.lastOrNull()?.text.orEmpty() }
        if (live.isNotBlank()) Text(live, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, maxLines = 2)
        Text("Say \"stop taking notes\" to finish.", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
    }
}
