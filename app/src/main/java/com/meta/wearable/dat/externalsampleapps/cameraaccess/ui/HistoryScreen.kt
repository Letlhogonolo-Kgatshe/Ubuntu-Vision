package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.history.ChatMessage
import com.meta.wearable.dat.externalsampleapps.cameraaccess.history.Conversation
import com.meta.wearable.dat.externalsampleapps.cameraaccess.history.ConversationStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.history.MessageRole
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Past conversations, searchable and grouped by day; tap one to read it. */
@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val conversations by ConversationStore.conversations.collectAsStateWithLifecycle()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }
    val open = conversations.firstOrNull { it.id == openId }
    // Back: close an open conversation first, then leave History.
    BackHandler { if (openId != null) openId = null else onBack() }

    if (open != null) {
        Column(Modifier.fillMaxSize()) {
            SubHeader(open.title, onBack = { openId = null }) {
                IconButton(onClick = { ConversationStore.delete(open.id); openId = null }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete this conversation")
                }
            }
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { items(open.messages, key = { it.id }) { MessageBubble(it) } }
        }
        return
    }

    val q = query.trim().lowercase()
    val shown = if (q.isEmpty()) conversations else conversations.filter { c ->
        c.title.lowercase().contains(q) || c.messages.any { it.text.lowercase().contains(q) }
    }
    val groups = shown.groupBy { dayLabel(it.lastActivityAt) }

    Column(Modifier.fillMaxSize()) {
        TabHeader("History") {
            if (conversations.isNotEmpty()) {
                IconButton(onClick = { confirmClear = true }) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Delete all conversations")
                }
            }
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (conversations.isNotEmpty()) item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it.take(100) },
                    placeholder = { Text("Search what you asked or heard") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true, shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            when {
                conversations.isEmpty() -> item {
                    ScreenCard {
                        Text("No conversations yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Tap Start talking on Home. What you ask and what Ubuntu Vision answers is saved here, on this phone.",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                shown.isEmpty() -> item {
                    Text("Nothing matches “${query.trim()}”.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(8.dp))
                }
                else -> groups.forEach { (label, convs) ->
                    item(key = "label-$label") { SectionLabel(label) }
                    item(key = "group-$label") {
                        ScreenCard(padded = false) {
                            convs.forEachIndexed { i, conv ->
                                ConversationRow(conv) { openId = conv.id }
                                if (i < convs.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.background)
                            }
                        }
                    }
                }
            }
            item { androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp)) }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Delete all conversations?") },
            text = { Text("This removes every saved conversation from this phone. It can't be undone.") },
            confirmButton = {
                TextButton(onClick = { ConversationStore.deleteAll(); confirmClear = false }) { Text("Delete all") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ConversationRow(conv: Conversation, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(conv.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            "${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(conv.lastActivityAt))} · ${conv.messages.size} messages",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MessageBubble(msg: ChatMessage) {
    val isUser = msg.role == MessageRole.USER
    val bg = when (msg.role) {
        MessageRole.USER -> MaterialTheme.colorScheme.primaryContainer
        MessageRole.ASSISTANT -> MaterialTheme.colorScheme.surfaceVariant
        MessageRole.TOOL -> MaterialTheme.colorScheme.secondaryContainer
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            msg.text,
            modifier = Modifier.widthIn(max = 300.dp)
                .background(bg, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/** "Today", "Yesterday", or "Mon 24 Nov". */
private fun dayLabel(ms: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    val today = Calendar.getInstance()
    fun same(a: Calendar, b: Calendar) = a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    if (same(c, today)) return "Today"
    today.add(Calendar.DAY_OF_YEAR, -1)
    if (same(c, today)) return "Yesterday"
    return SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date(ms))
}
