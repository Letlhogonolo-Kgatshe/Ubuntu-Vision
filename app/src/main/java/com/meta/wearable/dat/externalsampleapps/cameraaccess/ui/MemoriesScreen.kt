package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.memory.Memory
import com.meta.wearable.dat.externalsampleapps.cameraaccess.settings.SettingsManager
import java.text.DateFormat
import java.util.Date

/** See, edit, add and delete what the assistant remembers (ideas from smart-glasses-ai-agent). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoriesScreen(onBack: () -> Unit) {
    val items by Memory.items.collectAsStateWithLifecycle()
    var enabled by remember { mutableStateOf(SettingsManager.memoryEnabled) }
    var autoLearn by remember { mutableStateOf(SettingsManager.memoryAutoLearn) }
    var editing by remember { mutableStateOf<Memory.Item?>(null) }
    var adding by remember { mutableStateOf(false) }
    var confirmWipe by remember { mutableStateOf(false) }
    BackHandler(onBack = onBack)

    var filter by remember { mutableStateOf<Memory.Category?>(null) }
    Column(Modifier.fillMaxSize()) {
        SubHeader("Memories", onBack = onBack) {
            if (enabled) androidx.compose.material3.Button(onClick = { adding = true }, modifier = Modifier.padding(end = 4.dp)) {
                Icon(Icons.Default.Add, contentDescription = null); Text(" Add")
            }
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(
                    "Things Ubuntu Vision remembers about you, so you don't have to repeat them. Stored on this phone only.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                ScreenCard {
                    MemorySwitch("Remember things about me", "Used in every conversation, with any AI.", enabled) {
                        enabled = it; SettingsManager.memoryEnabled = it
                    }
                    if (enabled) MemorySwitch("Learn from conversations", "After each conversation your online AI picks out lasting facts. Off = only what you ask it to remember.", autoLearn) {
                        autoLearn = it; SettingsManager.memoryAutoLearn = it
                    }
                }
            }
            if (items.isNotEmpty()) item {
                androidx.compose.foundation.layout.Row(
                    Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    androidx.compose.material3.FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("All ${items.size}") })
                    Memory.Category.entries.filter { c -> items.any { it.category == c } }.forEach { c ->
                        androidx.compose.material3.FilterChip(selected = filter == c, onClick = { filter = c }, label = { Text(c.label) })
                    }
                }
            }
            if (items.isEmpty()) item {
                ScreenCard {
                    Text("Nothing remembered yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Say \"remember that my sister's name is Thandi\", or tap Add.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            val shown = items.filter { filter == null || it.category == filter }
            if (shown.isNotEmpty()) item {
                ScreenCard(padded = false) {
                    shown.forEachIndexed { i, m ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 72.dp).clickable(onClickLabel = "Edit") { editing = m }
                                .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(m.text, style = MaterialTheme.typography.bodyLarge)
                                val origin = if (m.learned) "learned" else "saved by you"
                                val until = m.expiresAt?.let { " · until " + DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it)) } ?: ""
                                Text(
                                    "${m.category.label} · $origin, " + DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(m.updatedAt)) + until,
                                    style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { Memory.delete(m.id) }) { Icon(Icons.Default.Delete, contentDescription = "Forget: ${m.text.take(40)}") }
                        }
                        if (i < shown.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.background)
                    }
                }
            }
            if (items.isNotEmpty()) item {
                Text(
                    "Tip: say \"forget that…\" to remove one by voice.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { confirmWipe = true },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                ) { Text("Forget everything") }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    editing?.let { m ->
        var text by remember(m.id) { mutableStateOf(m.text) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Edit memory") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it.take(500) }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(enabled = text.isNotBlank(), onClick = { Memory.edit(m.id, text); editing = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
        )
    }

    if (adding) {
        var text by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf(Memory.Category.FACT) }
        var menu by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text("Add a memory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(value = text, onValueChange = { text = it.take(500) }, label = { Text("e.g. My sister's name is Thandi") }, modifier = Modifier.fillMaxWidth())
                    Column {
                        OutlinedButton(onClick = { menu = true }) { Text(cat.label) }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            Memory.Category.entries.forEach { c -> DropdownMenuItem(text = { Text(c.label) }, onClick = { cat = c; menu = false }) }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = text.isNotBlank(), onClick = { Memory.upsert(key = "", text = text, category = cat); adding = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text("Cancel") } },
        )
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Forget everything?") },
            text = { Text("All ${items.size} memories are deleted from this phone. This can't be undone.") },
            confirmButton = { TextButton(onClick = { Memory.deleteAll(); confirmWipe = false }) { Text("Forget everything", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmWipe = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun MemorySwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    // The whole row is one switch for TalkBack and one tap target.
    Row(
        Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
