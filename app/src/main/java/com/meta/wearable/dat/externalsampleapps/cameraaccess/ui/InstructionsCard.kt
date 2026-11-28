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
 * "Your instructions" (owner's approved mockup, 28 Nov): how OpenVision should talk to you, read by every AI (Gemini,
 * Claude, OpenAI and the offline brain). Plain wording, a real example, a counter, and pills that add a line to edit.
 * The built-in tool rules aren't in here, so nothing the user writes can break them.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YourInstructionsCard(value: String, onChange: (String) -> Unit) {
    val language = Locale.getDefault().getDisplayLanguage(Locale.ENGLISH).ifBlank { "English" }
    val quickAdds = listOf(
        "My name" to "Call me ",
        "Shorter answers" to "Keep answers short: one or two sentences unless I ask for more.",
        "Answer in my language" to "Answer in $language.",
        "Describe more for low vision" to "I have low vision: describe what you see in detail, including colours, text and where things are.",
    )
    ScreenCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(20.dp))
            Text("Your instructions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
        Text(
            "How OpenVision should talk to you. Used by every AI: Gemini, Claude, OpenAI and the offline brain.",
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
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            quickAdds.forEach { (label, line) -> IdeaPill(label, line, value, onChange) }
        }
        // Ready-made lines for most situations, grouped (owner, 28 Nov); closed until asked for.
        var more by rememberSaveable { mutableStateOf(false) }
        TextButton(onClick = { more = !more }, modifier = Modifier.padding(top = 4.dp)) {
            Icon(if (more) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                modifier = Modifier.padding(end = 6.dp).size(18.dp))
            Text(if (more) "Fewer ideas" else "More ideas: reading, walking, money, food, safety…")
        }
        if (more) InstructionIdeas.GROUPS.forEach { g ->
            Text(g.title.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                g.ideas.forEach { IdeaPill(it.label, it.line, value, onChange) }
            }
        }
    }
}

/** A pill that adds its line; a tick once the line is in the text (tapping again does nothing). */
@Composable
private fun IdeaPill(label: String, line: String, value: String, onChange: (String) -> Unit) {
    val added = line.trim().length > 8 && value.contains(line.trim())
    AssistChip(
        onClick = { onChange(addLine(value, line)) },
        label = { Text(label) },
        leadingIcon = {
            Icon(if (added) Icons.Default.Check else Icons.Default.Add, contentDescription = if (added) "Added" else null,
                modifier = Modifier.size(AssistChipDefaults.IconSize))
        },
        modifier = Modifier.height(40.dp),
    )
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
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            if (open) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = if (open) "Close" else "Open",
        )
    }
}
