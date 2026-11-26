package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import com.meta.wearable.dat.externalsampleapps.cameraaccess.history.ChatMessage
import com.meta.wearable.dat.externalsampleapps.cameraaccess.history.Conversation
import com.meta.wearable.dat.externalsampleapps.cameraaccess.history.ConversationStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.history.MessageRole
import java.text.DateFormat
import java.util.Date

// Port of OpenVision's ConversationListView + conversation detail.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val conversations by ConversationStore.conversations.collectAsStateWithLifecycle()
    var openId by remember { mutableStateOf<String?>(null) }
    // Back: close an open conversation first, then leave History.
    BackHandler { if (openId != null) openId = null else onBack() }
    var confirmClear by remember { mutableStateOf(false) }
    val open = conversations.firstOrNull { it.id == openId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(open?.title ?: "History") },
                navigationIcon = {
                    IconButton(onClick = { if (open != null) openId = null else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (open != null) {
                        IconButton(onClick = { ConversationStore.delete(open.id); openId = null }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete conversation")
                        }
                    } else if (conversations.isNotEmpty()) {
                        IconButton(onClick = { confirmClear = true }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Delete all")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                open != null -> ConversationDetail(open)
                conversations.isEmpty() -> Text(
                    "No conversations yet. Tap the AI button while streaming to start one.",
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(conversations, key = { it.id }) { conv ->
                        Column(
                            Modifier.fillMaxWidth().clickable { openId = conv.id }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(conv.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                            Text(
                                "${formatTime(conv.lastActivityAt)} · ${conv.messages.size} messages",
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
private fun ConversationDetail(conv: Conversation) {
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(conv.messages, key = { it.id }) { MessageBubble(it) }
    }
}

@Composable
private fun MessageBubble(msg: ChatMessage) {
    val isUser = msg.role == MessageRole.USER
    val bg = when (msg.role) {
        MessageRole.USER -> MaterialTheme.colorScheme.primaryContainer
        MessageRole.ASSISTANT -> MaterialTheme.colorScheme.surfaceVariant
        MessageRole.TOOL -> MaterialTheme.colorScheme.tertiaryContainer
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Text(
            msg.text,
            modifier = Modifier.widthIn(max = 300.dp)
                .background(bg, RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

private fun formatTime(ms: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(ms))
