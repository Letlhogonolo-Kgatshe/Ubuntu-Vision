package com.meta.wearable.dat.externalsampleapps.cameraaccess.history

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Port of the iOS OpenVision app's ConversationManager: conversations persisted as JSON in app storage.
// A new conversation starts after 5 minutes without activity; at most 100 are kept.

enum class MessageRole { USER, ASSISTANT, TOOL }

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: MessageRole,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
)

data class Conversation(
    val id: String = UUID.randomUUID().toString(),
    val createdAt: Long = System.currentTimeMillis(),
    val lastActivityAt: Long = System.currentTimeMillis(),
    val messages: List<ChatMessage> = emptyList(),
) {
    val title: String
        get() = messages.firstOrNull { it.role == MessageRole.USER }?.text?.take(60)?.ifBlank { null }
            ?: "Conversation"
}

object ConversationStore {
    private const val TAG = "ConversationStore"
    private const val FILE_NAME = "conversations.json"
    private const val INACTIVITY_TIMEOUT_MS = 5 * 60 * 1000L
    private const val MAX_CONVERSATIONS = 100

    private val gson = Gson()
    private var file: File? = null
    private val lock = Any()

    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private var currentId: String? = null

    fun init(context: Context) {
        val f = File(context.filesDir, FILE_NAME)
        file = f
        if (f.exists()) {
            try {
                val type = object : TypeToken<List<Conversation>>() {}.type
                _conversations.value = gson.fromJson<List<Conversation>>(f.readText(), type) ?: emptyList()
            } catch (e: Exception) {
                Log.e(TAG, "Could not read history: ${e.message}")
            }
        }
    }

    fun addUserMessage(text: String) = add(MessageRole.USER, text)
    fun addAssistantMessage(text: String) = add(MessageRole.ASSISTANT, text)
    fun addToolMessage(name: String, result: String) = add(MessageRole.TOOL, "$name: $result")

    private fun add(role: MessageRole, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val list = _conversations.value.toMutableList()
            val idx = list.indexOfFirst { it.id == currentId }
            val current = if (idx >= 0 && now - list[idx].lastActivityAt < INACTIVITY_TIMEOUT_MS) list[idx] else null
            val message = ChatMessage(role = role, text = clean, timestamp = now)
            if (current != null) {
                list[idx] = current.copy(lastActivityAt = now, messages = current.messages + message)
            } else {
                val conv = Conversation(createdAt = now, lastActivityAt = now, messages = listOf(message))
                currentId = conv.id
                list.add(0, conv)
            }
            _conversations.value = list.take(MAX_CONVERSATIONS)
            save()
        }
    }

    fun delete(id: String) = synchronized(lock) {
        _conversations.value = _conversations.value.filterNot { it.id == id }
        if (currentId == id) currentId = null
        save()
    }

    fun deleteAll() = synchronized(lock) {
        _conversations.value = emptyList()
        currentId = null
        save()
    }

    private fun save() {
        val f = file ?: return
        try {
            f.writeText(gson.toJson(_conversations.value))
        } catch (e: Exception) {
            Log.e(TAG, "Could not save history: ${e.message}")
        }
    }
}
