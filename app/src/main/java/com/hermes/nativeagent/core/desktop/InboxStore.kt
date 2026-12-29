package com.hermes.nativeagent.core.desktop

import com.hermes.nativeagent.data.db.HermesDatabase
import com.hermes.nativeagent.data.model.InboxEntry
import com.hermes.nativeagent.data.model.InboxKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * Persistent Inbox store backed by `kv_store` (bounded to 80 entries, zero DB schema bump).
 * Captures Routine runs, Approvals, background replies, and runtime warnings.
 */
class InboxStore(private val db: HermesDatabase?) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val _entries = MutableStateFlow(load())
    val entries: StateFlow<List<InboxEntry>> = _entries.asStateFlow()

    private fun load(): List<InboxEntry> {
        val raw = db?.getKv(KEY_INBOX) ?: return emptyList()
        return runCatching { json.decodeFromString<List<InboxEntry>>(raw) }.getOrDefault(emptyList())
    }

    private fun persist(list: List<InboxEntry>) {
        val bounded = list.sortedByDescending { it.createdAt }.take(MAX_ENTRIES)
        _entries.value = bounded
        db?.setKv(KEY_INBOX, json.encodeToString(bounded))
    }

    fun push(
        kind: InboxKind,
        title: String,
        body: String,
        sessionId: String? = null
    ): InboxEntry {
        val entry = InboxEntry(
            id = UUID.randomUUID().toString(),
            kind = kind,
            title = title.trim().take(80).ifBlank { kind.label },
            body = body.trim().take(600),
            sessionId = sessionId,
            isRead = false,
            createdAt = System.currentTimeMillis()
        )
        persist(listOf(entry) + _entries.value)
        return entry
    }

    fun markRead(id: String) {
        persist(_entries.value.map { if (it.id == id) it.copy(isRead = true) else it })
    }

    fun markAllRead() {
        persist(_entries.value.map { it.copy(isRead = true) })
    }

    fun delete(id: String) {
        persist(_entries.value.filterNot { it.id == id })
    }

    fun clearAll() {
        persist(emptyList())
    }

    fun reload() {
        _entries.value = load()
    }

    fun unreadCount(): Int = _entries.value.count { !it.isRead }

    companion object {
        const val KEY_INBOX = "hermes_inbox_v1"
        private const val MAX_ENTRIES = 80
    }
}
