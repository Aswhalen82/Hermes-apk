package com.hermes.nativeagent.core.tools

import com.hermes.nativeagent.data.model.ClarifyRequest
import com.hermes.nativeagent.data.model.TodoItem
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Interactive human-clarification channel (parity with upstream `clarify_tool.py`).
 * Pauses the agent turn and renders clickable multiple-choice buttons + write-in directly in Chat.
 */
class ClarifyGate(
    private val autoSkipInteractive: Boolean = false
) {
    private val _pending = MutableStateFlow<ClarifyRequest?>(null)
    val pendingRequest: StateFlow<ClarifyRequest?> = _pending.asStateFlow()

    @Volatile
    private var activeDeferred: CompletableDeferred<String>? = null

    suspend fun ask(question: String, options: List<String>): String {
        if (autoSkipInteractive) {
            return "(Mode non-interaktif: tidak ada input pengguna. Lanjutkan dengan asumsi paling aman.)"
        }
        val deferred = CompletableDeferred<String>()
        activeDeferred = deferred
        _pending.value = ClarifyRequest(
            id = UUID.randomUUID().toString(),
            question = question.trim(),
            options = options.map { it.trim() }.filter { it.isNotBlank() }.take(6)
        )
        return try {
            deferred.await()
        } finally {
            activeDeferred = null
            _pending.value = null
        }
    }

    fun answer(reply: String) {
        activeDeferred?.complete(reply.trim().ifBlank { "(dilewati)" })
    }

    fun cancelPending() {
        activeDeferred?.complete("(dibatalkan oleh pengguna)")
        activeDeferred = null
        _pending.value = null
    }
}

/**
 * Per-session task checklist store (parity with upstream `todo_tool.py`).
 */
class TodoStore {
    private val _todosBySession = MutableStateFlow<Map<String, List<TodoItem>>>(emptyMap())
    val todosBySession: StateFlow<Map<String, List<TodoItem>>> = _todosBySession.asStateFlow()

    @Volatile
    var activeSessionId: String = "default"

    fun list(sessionId: String = activeSessionId): List<TodoItem> =
        _todosBySession.value[sessionId].orEmpty()

    fun replace(items: List<TodoItem>, sessionId: String = activeSessionId) {
        _todosBySession.value = _todosBySession.value.toMutableMap().apply {
            if (items.isEmpty()) remove(sessionId) else put(sessionId, items)
        }
    }

    fun clear(sessionId: String = activeSessionId) {
        _todosBySession.value = _todosBySession.value.toMutableMap().apply {
            remove(sessionId)
        }
    }
}
