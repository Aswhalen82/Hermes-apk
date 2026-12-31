package com.hermes.nativeagent.core

import com.hermes.nativeagent.core.desktop.KanbanStore
import com.hermes.nativeagent.core.skills.OfficialSkillCatalog
import com.hermes.nativeagent.data.model.KanbanStatus
import com.hermes.nativeagent.data.model.SkinPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V50MobileControlTest {

    @Test
    fun kanbanStore_supportsAddMoveUpdateAndDeleteInMemory() {
        val store = KanbanStore(db = null)
        val t1 = store.add("Audit Ubuntu", "Cek DNS dan SSL")
        assertEquals(1, store.tasks.value.size)
        assertEquals(KanbanStatus.TODO, t1.status)

        store.move(t1.id, KanbanStatus.IN_PROGRESS)
        assertEquals(KanbanStatus.IN_PROGRESS, store.tasks.value.first().status)

        store.update(store.tasks.value.first().copy(title = "Audit Ubuntu 24.04"))
        assertEquals("Audit Ubuntu 24.04", store.tasks.value.first().title)

        store.move(t1.id, KanbanStatus.DONE)
        assertEquals(KanbanStatus.DONE, store.tasks.value.first().status)

        store.delete(t1.id)
        assertTrue(store.tasks.value.isEmpty())
    }

    @Test
    fun officialSkillCatalog_buildsValidRawGitHubUrls() {
        assertTrue(OfficialSkillCatalog.featured.size >= 10)
        OfficialSkillCatalog.featured.forEach { entry ->
            val url = OfficialSkillCatalog.rawUrlFor(entry)
            assertTrue("Expected raw.githubusercontent.com URL: $url", url.startsWith("https://raw.githubusercontent.com/NousResearch/hermes-agent/main/skills/"))
            assertTrue("Expected SKILL.md path: $url", url.endsWith("/SKILL.md"))
        }
    }

    @Test
    fun skinPresets_includeFullHy4riThemeSuiteWithSlateDefault() {
        val names = SkinPreset.entries.map { it.name }.toSet()
        listOf("SLATE_TEAL", "SLATE_LIGHT", "MONOCHROME", "GRUVBOX", "CATPPUCCIN", "NORD", "GARNET", "NOIR_OLED", "NOUS_DARK").forEach {
            assertTrue("Missing preset $it", it in names)
        }
        assertTrue(SkinPreset.SLATE_TEAL.isDark)
        assertTrue(!SkinPreset.SLATE_LIGHT.isDark)
    }
}
