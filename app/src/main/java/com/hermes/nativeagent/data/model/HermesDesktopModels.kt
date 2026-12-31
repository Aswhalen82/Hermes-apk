package com.hermes.nativeagent.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class ReasoningEffort(val label: String, val shortLabel: String, val wireValue: String?, val anthropicBudgetTokens: Int?) {
    OFF("Mati", "Off", null, null),
    LOW("Rendah", "Low", "low", 2048),
    MEDIUM("Sedang", "Med", "medium", 8192),
    HIGH("Tinggi", "High", "high", 16384)
}

@Serializable
enum class BusySubmitMode(val label: String, val shortLabel: String, val description: String) {
    QUEUE("Antre (Queue)", "Queue", "Simpan pesan ke antrean dan kirim otomatis setelah balasan selesai"),
    STEER("Arahkan (Steer)", "Steer", "Sisipkan koreksi di tengah langkah agen lokal saat ini"),
    INTERRUPT("Potong (Interrupt)", "Cut", "Hentikan balasan saat ini dan langsung kirim pesan baru")
}

@Serializable
enum class SidebarDensity(val label: String, val description: String) {
    CARDS("Default", "Kartu agen lengkap dengan ruang napas nyaman"),
    SLIM("Compact", "Baris agen satu jalur lebih rapat dengan hitungan chat"),
    ROWS("Extra compact", "Baris ultra-ringkas untuk daftar sesi padat")
}

@Serializable
enum class InboxKind(val label: String) {
    ROUTINE("Routine"),
    APPROVAL("Izin"),
    REPLY("Balasan"),
    ERROR("Peringatan")
}

@Serializable
data class InboxEntry(
    val id: String,
    val kind: InboxKind,
    val title: String,
    val body: String,
    val sessionId: String? = null,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class QueuedPrompt(
    val id: String,
    val text: String,
    val images: List<com.hermes.nativeagent.core.llm.ImageAttachment> = emptyList(),
    val targetAgentId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

enum class LibraryKind(val label: String) {
    CODE("Kode"),
    DIFF("Diff"),
    DOC("Dokumen"),
    FILE("File")
}

data class LibraryItem(
    val id: String,
    val kind: LibraryKind,
    val title: String,
    val language: String = "",
    val content: String,
    val sourceSessionId: String? = null,
    val sourceTitle: String = "",
    val createdAt: Long = 0L
)

enum class WorkspacePaneTab(val label: String) {
    FILES("Files"),
    REVIEW("Review"),
    TERMINAL("Terminal"),
    ITEMS("Items")
}

@Serializable
enum class KanbanStatus(val label: String) {
    TODO("Todo"),
    IN_PROGRESS("Dikerjakan"),
    DONE("Selesai")
}

@Serializable
data class KanbanTask(
    val id: String,
    val title: String,
    val description: String = "",
    val status: KanbanStatus = KanbanStatus.TODO,
    val agentId: String = "default",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class OfficialSkillEntry(
    val slug: String,
    val name: String,
    val category: String,
    val description: String,
    val rawPath: String,
    val source: String = "official"
)
