package com.hermes.nativeagent.core.desktop

import com.hermes.nativeagent.data.db.HermesDatabase
import com.hermes.nativeagent.data.model.KanbanStatus
import com.hermes.nativeagent.data.model.KanbanTask
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * Local persistent Kanban board backed by `kv_store` (zero DB schema bump).
 * Mirrors Hy4ri/hermes-mobile task management while letting users hand tasks straight to chat.
 */
class KanbanStore(private val db: HermesDatabase?) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val _tasks = MutableStateFlow(load())
    val tasks: StateFlow<List<KanbanTask>> = _tasks.asStateFlow()

    private fun load(): List<KanbanTask> {
        val raw = db?.getKv(KEY_KANBAN) ?: return emptyList()
        return runCatching { json.decodeFromString<List<KanbanTask>>(raw) }.getOrDefault(emptyList())
    }

    private fun persist(list: List<KanbanTask>) {
        val sorted = list.sortedByDescending { it.updatedAt }
        _tasks.value = sorted
        db?.setKv(KEY_KANBAN, json.encodeToString(sorted))
    }

    fun add(
        title: String,
        description: String = "",
        status: KanbanStatus = KanbanStatus.TODO,
        agentId: String = "default"
    ): KanbanTask {
        val now = System.currentTimeMillis()
        val task = KanbanTask(
            id = UUID.randomUUID().toString(),
            title = title.trim().take(80).ifBlank { "Tugas Baru" },
            description = description.trim().take(600),
            status = status,
            agentId = agentId,
            createdAt = now,
            updatedAt = now
        )
        persist(listOf(task) + _tasks.value)
        return task
    }

    fun update(task: KanbanTask) {
        val now = System.currentTimeMillis()
        persist(_tasks.value.map { if (it.id == task.id) task.copy(updatedAt = now) else it })
    }

    fun move(id: String, status: KanbanStatus) {
        val now = System.currentTimeMillis()
        persist(_tasks.value.map { if (it.id == id) it.copy(status = status, updatedAt = now) else it })
    }

    fun delete(id: String) {
        persist(_tasks.value.filterNot { it.id == id })
    }

    fun reload() {
        _tasks.value = load()
    }

    companion object {
        const val KEY_KANBAN = "hermes_kanban_v1"
    }
}
