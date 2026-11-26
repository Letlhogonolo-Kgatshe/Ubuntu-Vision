package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Memory") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            )
        },
        floatingActionButton = {
            if (enabled) FloatingActionButton(onClick = { adding = true }) { Icon(Icons.Default.Add, contentDescription = "Add a memory") }
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MemorySwitch("Remember things about me", "The assistant uses these facts in every conversation, with any AI backend. Stored only on this phone.", enabled) {
                        enabled = it; SettingsManager.memoryEnabled = it
                    }
                    if (enabled) MemorySwitch("Learn from conversations", "After each conversation, your online AI picks out lasting facts (people, places, plans, preferences). Off = only what you ask it to remember.", autoLearn) {
                        autoLearn = it; SettingsManager.memoryAutoLearn = it
                    }
                    Text(
                        "Say \"remember that…\" to save something, \"what do you remember about…\" to ask, or \"forget…\".",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider()
                }
            }
            if (items.isEmpty()) item {
                Text("Nothing remembered yet.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 24.dp))
            }
            Memory.Category.entries.forEach { cat ->
                val group = items.filter { it.category == cat }
                if (group.isNotEmpty()) {
                    item { Text(cat.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp)) }
                    items(group, key = { it.id }) { m ->
                        Row(Modifier.fillMaxWidth().clickable { editing = m }, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(m.text, style = MaterialTheme.typography.bodyLarge)
                                val origin = if (m.learned) "Learned" else "You saved"
                                val until = m.expiresAt?.let { " · until " + DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it)) } ?: ""
                                Text(
                                    "$origin · " + DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(m.updatedAt)) + until,
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { Memory.delete(m.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete memory") }
                        }
                    }
                }
            }
            if (items.isNotEmpty()) item {
                OutlinedButton(
                    onClick = { confirmWipe = true },
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                ) { Text("Forget everything") }
            }
            item { Spacer(Modifier.height(88.dp)) }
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
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
