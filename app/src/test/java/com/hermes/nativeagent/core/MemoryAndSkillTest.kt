package com.hermes.nativeagent.core

import com.hermes.nativeagent.core.agent.PromptBuilder
import com.hermes.nativeagent.core.memory.MemoryManager
import com.hermes.nativeagent.core.skills.SkillManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MemoryAndSkillTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun memoryManagerCreatesDefaultsAppendsSearchesAndDiffs() {
        val manager = MemoryManager(tempFolder.newFolder("memory"))
        assertTrue(manager.read(MemoryManager.FILE_SOUL).contains("Hermes Agent"))

        val diff = manager.append(MemoryManager.FILE_MEMORY, "Pengguna memakai Android rooted")
        assertTrue(diff.contains("+ - Pengguna memakai Android rooted"))

        val hits = manager.search("rooted")
        assertTrue(hits.contains("MEMORY.md"))
    }

    @Test
    fun skillManagerSavesParsesFrontmatterAndDeletes() {
        val manager = SkillManager(tempFolder.newFolder("skills"))
        assertTrue(manager.listSkills().any { it.slug == "device-audit" })

        val saved = manager.saveSkill(
            name = "Backup Config",
            description = "Cadangkan konfigurasi penting ke workspace",
            tags = listOf("backup", "cli"),
            body = "1. Jalankan shell_exec untuk tar config."
        )
        assertEquals("backup-config", saved.slug)
        assertEquals(listOf("backup", "cli"), saved.tags)

        val reloaded = manager.getSkill("backup-config")
        assertNotNull(reloaded)
        assertTrue(reloaded!!.body.contains("shell_exec"))

        assertTrue(manager.deleteSkill("backup-config"))
        assertNull(manager.getSkill("backup-config"))
    }

    @Test
    fun promptBuilderInjectsSoulUserMemoryAndSkills() {
        val mem = MemoryManager(tempFolder.newFolder("mem2"))
        val skills = SkillManager(tempFolder.newFolder("skills2"))
        mem.append(MemoryManager.FILE_MEMORY, "Suka tema OLED gelap")

        val prompt = PromptBuilder(mem, skills).buildSystemPrompt(remoteGatewayMode = false)
        assertTrue(prompt.contains("SOUL") || prompt.contains("Hermes Agent"))
        assertTrue(prompt.contains("Suka tema OLED gelap"))
        assertTrue(prompt.contains("device-audit"))
    }
}
