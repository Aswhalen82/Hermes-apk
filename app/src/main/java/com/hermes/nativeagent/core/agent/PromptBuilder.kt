package com.hermes.nativeagent.core.agent

import com.hermes.nativeagent.core.memory.MemoryManager
import com.hermes.nativeagent.core.skills.SkillManager

class PromptBuilder(
    private val memoryManager: MemoryManager,
    private val skillManager: SkillManager
) {
    fun buildSystemPrompt(remoteGatewayMode: Boolean = false): String {
        if (remoteGatewayMode) {
            return memoryManager.read(MemoryManager.FILE_SOUL).trim()
        }
        val soul = memoryManager.read(MemoryManager.FILE_SOUL).trim()
        val user = memoryManager.read(MemoryManager.FILE_USER).trim()
        val memory = memoryManager.read(MemoryManager.FILE_MEMORY).trim()
        val skills = skillManager.buildIndexSummary()

        return buildString {
            appendLine(soul)
            appendLine()
            appendLine("## Konteks Runtime")
            appendLine("Kamu berjalan secara native di dalam aplikasi Android **Hermes Native**.")
            appendLine("Gunakan tool yang tersedia untuk membaca data nyata, mengelola memori (`memory_append`), menyimpan skill baru (`skill_save`), mencari web (`web_search`), atau menjadwalkan tugas (`cron_schedule`).")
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
