package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager

/**
 * One thing the user can say. [tool] is the voice tool that handles it (its `name`), or null when the AI does it
 * on its own (describing what the camera sees). Keep this list to tools that really exist: WhatCanISayTest checks
 * every [tool] against the code and that every tool is listed here (or deliberately left out).
 */
data class VoiceCommand(val phrase: String, val hint: String, val tool: String?)

enum class CommandGroup(val label: String) {
    SEEING("Seeing"), TIME("Time"), NOTES("Notes"), LANGUAGES("Languages"), SAFETY("Safety"), PHONE("Phone"),
}

/** Kept out of the enum so the command list loads in plain JVM unit tests. */
private val CommandGroup.icon: ImageVector get() = when (this) {
    CommandGroup.SEEING -> Icons.Filled.Visibility
    CommandGroup.TIME -> Icons.Filled.Schedule
    CommandGroup.NOTES -> Icons.Filled.EditNote
    CommandGroup.LANGUAGES -> Icons.Filled.Translate
    CommandGroup.SAFETY -> Icons.Filled.Shield
    CommandGroup.PHONE -> Icons.Filled.PhoneAndroid
}

object VoiceCommands {
    val all: Map<CommandGroup, List<VoiceCommand>> = linkedMapOf(
        CommandGroup.SEEING to listOf(
            VoiceCommand("What's in front of me?", "Describes what the camera sees", null),
            VoiceCommand("Read this page", "Reads it word for word", "read"),
            VoiceCommand("Explain this letter", "Bills, SARS letters, forms", "read"),
            VoiceCommand("Count my money", "South African notes and coins", "count_money"),
            VoiceCommand("Save this card", "Business card to contact, poster to event", "look_and_do"),
            VoiceCommand("Is this true?", "Checks a claim on the web", "check_this"),
            VoiceCommand("Who is this?", "Faces you saved, with their OK", "faces"),
            VoiceCommand("Where did I leave my keys?", "When \"Remember where things are\" is on", "find_object"),
        ),
        CommandGroup.TIME to listOf(
            VoiceCommand("Brief me", "Weather, calendar, reminders and markets", "daily_briefing"),
            VoiceCommand("Set a 10 minute timer", "Alerts you when it's done", "timer_or_reminder"),
            VoiceCommand("Start a focus session", "25 minutes of work, then a 5 minute break", "timer_or_reminder"),
            VoiceCommand("Remind me to call Mom at 5pm", "A reminder, with or without a time", "timer_or_reminder"),
            VoiceCommand("What's on my calendar today?", "Today or the next 7 days", "calendar"),
            VoiceCommand("Add lunch with Thandi tomorrow at 1", "Puts it in your calendar", "calendar"),
            VoiceCommand("Remind me to buy milk when I get to Pick n Pay", "Reminds you when you arrive there", "timer_or_reminder"),
        ),
        CommandGroup.NOTES to listOf(
            VoiceCommand("Note that the gate code is 4512", "Saved with the place and time", "notes"),
            VoiceCommand("Read my notes", "Lists or searches your notes", "notes"),
            VoiceCommand("Remember I parked on level 3", "Kept in your memory on the phone", "notes"),
            VoiceCommand("Where did I park?", "Answers from what you asked it to remember", "notes"),
            VoiceCommand("Take notes for this meeting", "Records and summarises it", "meetings"),
            VoiceCommand("What were the action items?", "From your recorded meetings", "meetings"),
            VoiceCommand("What does my manual say about the warranty?", "Searches your documents", "search_documents"),
            VoiceCommand("Copy that", "Puts the text on the clipboard", "copy_to_clipboard"),
        ),
        CommandGroup.LANGUAGES to listOf(
            VoiceCommand("How do you say thank you in isiZulu?", "All 11 official languages, offline", "translate"),
            VoiceCommand("Help me talk to her in Sesotho", "Opens the live interpreter", "translate"),
            VoiceCommand("Translate what they're saying into English", "Listens and translates into your ear", "translate"),
        ),
        CommandGroup.SAFETY to listOf(
            VoiceCommand("Help, SOS", "Texts your emergency contact after a 5 second countdown", "sos"),
            VoiceCommand("Share my trip", "Sends your location every 10 minutes", "share_trip"),
            VoiceCommand("Is this a scam?", "Checks a message, letter or your last notification", "check_this"),
            VoiceCommand("Stop looking", "Pauses the camera until you say \"you can look again\"", "camera_privacy"),
        ),
        CommandGroup.PHONE to listOf(
            VoiceCommand("Answer the call", "Or \"decline\" or \"hang up\"", "call_control"),
            VoiceCommand("Turn on hearing boost", "Makes voices in front of you louder", "hearing_boost"),
            VoiceCommand("Add this to my trolley", "Reads the price, keeps a Rand total", "grocery_total"),
            VoiceCommand("Log my lunch", "Calories in your food diary", "log_meal"),
            VoiceCommand("Stop", "Stops reading aloud (also thula, yima, hou op)", "stop_speaking"),
        ),
    )

    /** Commands whose phrase or hint contains [query] (any group). */
    fun search(query: String): List<VoiceCommand> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return all.values.flatten().filter { it.phrase.contains(q, ignoreCase = true) || it.hint.contains(q, ignoreCase = true) }
    }
}

/**
 * "What can I say?" (mockup 7, board 2): every voice command, grouped, with a search box. Tapping one starts
 * the assistant so the user can say it.
 */
@Composable
fun WhatCanISayScreen(onBack: () -> Unit, onTalk: () -> Unit) {
    BackHandler(onBack = onBack)
    var group by rememberSaveable { mutableStateOf(CommandGroup.SEEING) }
    var query by rememberSaveable { mutableStateOf("") }
    val colors = MaterialTheme.colorScheme
    val shown = if (query.isBlank()) VoiceCommands.all.getValue(group) else VoiceCommands.search(query)
    val intro = if (SettingsManager.wakeWordEnabled) "Start with \"${SettingsManager.wakeWord}\", or tap one to try it now."
        else "Tap one to start the assistant, then say it."

    Column(Modifier.fillMaxSize().background(colors.background)) {
        SubHeader("What can I say?", onBack = onBack)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    placeholder = { Text("Search commands") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Clear, contentDescription = "Clear search") }
                    },
                    singleLine = true, shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = colors.surfaceVariant, focusedContainerColor = colors.surfaceVariant,
                        unfocusedBorderColor = colors.surfaceVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isBlank()) item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CommandGroup.entries) { g ->
                        FilterChip(
                            selected = g == group, onClick = { group = g },
                            label = { Text(g.label, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = { Icon(g.icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            shape = RoundedCornerShape(20.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primaryContainer,
                                selectedLabelColor = colors.onPrimaryContainer,
                                selectedLeadingIconColor = colors.onPrimaryContainer,
                            ),
                        )
                    }
                }
            }
            item {
                Text(
                    if (query.isNotBlank() && shown.isEmpty()) "Nothing matches \"${query.trim()}\". Try another word." else intro,
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
            items(shown, key = { it.phrase }) { CommandRow(it, onTalk) }
            item { Spacer(Modifier.navigationBarsPadding().height(8.dp)) }
        }
    }
}

@Composable
private fun CommandRow(command: VoiceCommand, onTalk: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth()
            .background(colors.surfaceVariant, RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClickLabel = "Start the assistant", onClick = onTalk)
            .semantics(mergeDescendants = true) { contentDescription = "${command.phrase}. ${command.hint}" }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("“${command.phrase}”", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(command.hint, style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = colors.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.primary)
    }
}
