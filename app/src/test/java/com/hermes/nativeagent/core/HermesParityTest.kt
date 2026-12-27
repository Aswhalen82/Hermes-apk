package com.hermes.nativeagent.core

import com.hermes.nativeagent.core.agent.ContextCompressor
import com.hermes.nativeagent.core.agent.SlashCommands
import com.hermes.nativeagent.core.llm.ProviderRouter
import com.hermes.nativeagent.core.memory.MemoryManager
import com.hermes.nativeagent.core.tools.ClarifyGate
import com.hermes.nativeagent.core.tools.HermesParityTools
import com.hermes.nativeagent.core.tools.SessionSearchBridge
import com.hermes.nativeagent.core.tools.TodoStore
import com.hermes.nativeagent.core.tools.ToolLabels
import com.hermes.nativeagent.core.tools.ToolRegistry
import com.hermes.nativeagent.data.model.MessageRole
import com.hermes.nativeagent.data.model.TodoStatus
import com.hermes.nativeagent.data.model.UiMessage
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class HermesParityTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun contextCompressorSplitsAndEstimatesTokens() {
        val messages = (1..14).map { i ->
            UiMessage(
                id = "m$i",
                sessionId = "s1",
                role = if (i % 2 == 1) MessageRole.USER else MessageRole.ASSISTANT,
                content = "Pesan ke-$i " + "isi panjang ".repeat(40),
                createdAt = i.toLong()
            )
        }
        val tokens = ContextCompressor.estimateHistoryTokens(messages)
        assertTrue(tokens > 1000)

        val (older, recent) = ContextCompressor.splitForCompression(messages, keepRecent = 6)
        assertEquals(8, older.size)
        assertEquals(6, recent.size)
        val summary = ContextCompressor.buildLocalFallbackSummary(older)
        assertTrue(summary.contains("Ringkasan konteks"))
    }

    @Test
    fun slashCommandsAndToolLabelsParseProperly() {
        assertEquals("skin", SlashCommands.parseCommandName("/skin oled"))
        assertEquals("oled", SlashCommands.parseCommandArgs("/skin oled"))
        assertEquals("compress", SlashCommands.parseCommandName("/compress"))
        assertEquals("", SlashCommands.parseCommandArgs("/compress"))

        assertEquals("Memori" to "simpan", ToolLabels.format("memory_append"))
        assertEquals("Sub-Agent" to "delegasikan tugas", ToolLabels.format("delegate_task"))
        val (mcpCat, mcpAct) = ToolLabels.format("mcp_github_list_issues")
        assertEquals("MCP · Github", mcpCat)
        assertEquals("list issues", mcpAct)
    }

    @Test
    fun clarifyGateSuspendsAndReturnsUserSelection() = runTest {
        val gate = ClarifyGate()
        val deferred = async {
            gate.ask("Pilih mode?", listOf("Cepat", "Teliti"))
        }
        testScheduler.advanceUntilIdle()
        assertEquals("Pilih mode?", gate.pendingRequest.value?.question)
        gate.answer("Teliti")
        assertEquals("Teliti", deferred.await())
        assertEquals(null, gate.pendingRequest.value)

        val skipped = ClarifyGate(autoSkipInteractive = true).ask("Apa?", listOf("A"))
        assertTrue(skipped.contains("non-interaktif"))
    }

    @Test
    fun parityToolsManageTodoPatchMemoryAndSearchSessions() = runTest {
        val workspace = tempFolder.newFolder("ws")
        val memDir = tempFolder.newFolder("mem")
        val memory = MemoryManager(memDir)
        val todoStore = TodoStore()
        val registry = ToolRegistry()

        HermesParityTools.registerAll(
            registry = registry,
            workspaceDir = workspace,
            memoryManager = memory,
            todoStore = todoStore,
            clarifyGate = ClarifyGate(autoSkipInteractive = true),
            sessionSearchBridge = object : SessionSearchBridge {
                override fun search(query: String, limit: Int) = "hit:$query:$limit"
            },
            providerRouter = ProviderRouter({ emptyList() })
        )

        // todo_write
        val todoRes = registry.find("todo_write")!!.execute(
            buildJsonObject {
                put("items", buildJsonArray {
                    add(buildJsonObject { put("title", "Langkah 1"); put("status", "done") })
                    add(buildJsonObject { put("title", "Langkah 2"); put("status", "in_progress") })
                })
            }
        )
        assertFalse(todoRes.isError)
        assertEquals(2, todoStore.list().size)
        assertEquals(TodoStatus.DONE, todoStore.list()[0].status)

        // file_patch
        val note = File(workspace, "notes.txt").apply { writeText("halo dunia lama\nbaris 2") }
        val patchRes = registry.find("file_patch")!!.execute(
            buildJsonObject {
                put("path", "notes.txt")
                put("find", "lama")
                put("replace", "baru")
            }
        )
        assertFalse(patchRes.isError)
        assertTrue(note.readText().contains("halo dunia baru"))
        assertTrue(patchRes.diffPreview!!.contains("+ halo dunia baru"))

        // memory_append -> memory_replace -> memory_remove
        memory.append(MemoryManager.FILE_MEMORY, "Suka kopi hitam")
        val repRes = registry.find("memory_replace")!!.execute(
            buildJsonObject {
                put("file", "MEMORY.md")
                put("old_text", "kopi hitam")
                put("new_text", "kopi susu")
            }
        )
        assertFalse(repRes.isError)
        assertTrue(memory.read("MEMORY.md").contains("kopi susu"))

        val rmRes = registry.find("memory_remove")!!.execute(
            buildJsonObject {
                put("file", "MEMORY.md")
                put("target_text", "kopi susu")
            }
        )
        assertFalse(rmRes.isError)
        assertFalse(memory.read("MEMORY.md").contains("kopi susu"))

        // session_search
        val searchRes = registry.find("session_search")!!.execute(
            buildJsonObject {
                put("query", "gradle")
                put("limit", JsonPrimitive(5))
            }
        )
        assertEquals("hit:gradle:5", searchRes.output)
    }
}
