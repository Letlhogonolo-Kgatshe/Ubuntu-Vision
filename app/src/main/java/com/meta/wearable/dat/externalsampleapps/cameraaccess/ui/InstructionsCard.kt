package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.Locale

/** The longest the user's own instructions can be. */
const val MAX_USER_INSTRUCTIONS = 3000

/**
 * "Your instructions" (owner's approved mockup, 28 Nov): how Ubuntu Vision should talk to you, read by every AI (Gemini,
 * Claude, OpenAI and the offline brain). Plain wording, a real example, a counter, and pills that add a line to edit.
 * The built-in tool rules aren't in here, so nothing the user writes can break them.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YourInstructionsCard(value: String, onChange: (String) -> Unit) {
    // Closed by default (owner, 28 Nov): the text starts with every ready-made line, so it's long. The pills and
    // "More ideas" were removed for a cleaner card now that all the lines are in the text.
    var open by rememberSaveable { mutableStateOf(false) }
    val lines = value.lines().count { it.isNotBlank() }
    ScreenCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { open = !open },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(20.dp))
            Column(Modifier.weight(1f)) {
                Text("Your instructions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (!open) Text(
                    if (lines == 0) "None yet · tap to add" else "$lines ${if (lines == 1) "line" else "lines"} · tap to read or edit",
                    style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                if (open) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = if (open) "Close your instructions" else "Open your instructions",
            )
        }
        if (!open) return@ScreenCard
        Text(
            "How Ubuntu Vision should talk to you. Used by every AI: Gemini, Claude, OpenAI and the offline brain.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
        )
        OutlinedTextField(
            value = value,
            onValueChange = { onChange(it.take(MAX_USER_INSTRUCTIONS)) },
            placeholder = { Text("Call me Lerato. Keep answers short. I'm vegetarian.", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
            shape = RoundedCornerShape(16.dp),
            textStyle = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "${value.length} / $MAX_USER_INSTRUCTIONS",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
        )
    }
}

/** Adds [line] on a new line at the end (once). Unchanged when it's already there or wouldn't fit whole. */
fun addLine(current: String, line: String): String {
    if (current.contains(line.trim())) return current
    val base = current.trimEnd()
    val next = if (base.isEmpty()) line else "$base\n$line"
    return if (next.length > MAX_USER_INSTRUCTIONS) current else next
}

/** The full Gemini prompt, closed by default, with Reset to default (owner's approved mockup, 28 Nov). */
@Composable
fun AdvancedGeminiPrompt(open: Boolean, onOpen: (Boolean) -> Unit, prompt: String, onChange: (String) -> Unit, onReset: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        NavRowPlain(
            title = "Advanced: full Gemini prompt",
            subtitle = if (open) "Changing it can stop the phone tools working" else "Built-in rules for the tools; most people never change it",
            open = open, onClick = { onOpen(!open) },
        )
        if (open) {
            OutlinedTextField(
                value = prompt, onValueChange = onChange,
                label = { Text("Gemini system prompt") },
                modifier = Modifier.fillMaxWidth().height(200.dp),
                textStyle = MaterialTheme.typography.bodySmall,
            )
            androidx.compose.material3.TextButton(onClick = onReset) { Text("Reset to default") }
        }
    }
}

@Composable
private fun NavRowPlain(title: String, subtitle: String, open: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            if (open) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = if (open) "Close" else "Open",
        )
    }
}
