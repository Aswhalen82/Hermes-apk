package com.hermes.nativeagent.core.agent

import com.hermes.nativeagent.core.memory.MemoryManager
import com.hermes.nativeagent.core.skills.SkillManager

class PromptBuilder(
    private val memoryManager: MemoryManager,
    private val skillManager: SkillManager
) {
    fun buildSystemPrompt(
        remoteGatewayMode: Boolean = false,
        personaHint: String = ""
    ): String {
        if (remoteGatewayMode) {
            val base = memoryManager.read(MemoryManager.FILE_SOUL).trim()
            return listOf(base, personaHint.trim()).filter { it.isNotBlank() }.joinToString("\n\n")
        }
        val soul = memoryManager.read(MemoryManager.FILE_SOUL).trim()
        val user = memoryManager.read(MemoryManager.FILE_USER).trim()
        val memory = memoryManager.read(MemoryManager.FILE_MEMORY).trim()
        val skills = skillManager.buildIndexSummary()

        return buildString {
            appendLine(soul)
            if (personaHint.isNotBlank()) {
                appendLine()
                appendLine("## Persona Aktif")
                appendLine(personaHint.trim())
            }
            appendLine()
            appendLine("## Konteks & Mekanisme Hermes Native")
            appendLine("Kamu adalah Hermes Agent yang berjalan secara native di Android.")
            appendLine("- Untuk tugas multi-langkah, gunakan `todo_write` agar rencana dan progresmu tampil langsung di layar.")
            appendLine("- Jika permintaan ambigu atau butuh pilihan pengguna, panggil `clarify` dengan opsi singkat.")
            appendLine("- Gunakan `memory_append`/`memory_replace`/`memory_remove` untuk menjaga memori lintas sesi, dan `session_search` untuk mengecek obrolan lama.")
            appendLine("- Gunakan `delegate_task` untuk memecah analisis panjang ke sub-agen fokus.")
            appendLine("- Simpan alur kerja berulang yang terbukti berhasil dengan `skill_save`.")
            appendLine("- Untuk edit file parsial gunakan `file_patch`, mencari file/isi gunakan `file_search`/`file_grep`, dan untuk proses panjang gunakan `shell_bg_start`/`process_list`/`process_log`/`process_kill`.")
            if (user.isNotBlank()) {
                appendLine()
                appendLine("## Profil Pengguna (USER.md)")
                appendLine(user)
            }
            if (memory.isNotBlank()) {
                appendLine()
                appendLine("## Memori Persisten (MEMORY.md)")
                appendLine(memory)
            }
            appendLine()
            appendLine("## Skill Tersedia (panggil `skill_read` jika relevan)")
            appendLine(skills)
        }.trim()
    }
}
