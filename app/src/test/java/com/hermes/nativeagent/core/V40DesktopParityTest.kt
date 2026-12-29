package com.hermes.nativeagent.core

import com.hermes.nativeagent.core.desktop.BusySubmitInputs
import com.hermes.nativeagent.core.desktop.BusySubmitResolver
import com.hermes.nativeagent.core.desktop.ComposerBusyAction
import com.hermes.nativeagent.core.desktop.InboxStore
import com.hermes.nativeagent.core.desktop.LibraryExtractor
import com.hermes.nativeagent.core.llm.AnthropicClient
import com.hermes.nativeagent.core.llm.LlmMessage
import com.hermes.nativeagent.core.llm.LlmRequest
import com.hermes.nativeagent.core.llm.OpenAiCompatibleClient
import com.hermes.nativeagent.data.model.BusySubmitMode
import com.hermes.nativeagent.data.model.InboxKind
import com.hermes.nativeagent.data.model.LibraryKind
import com.hermes.nativeagent.data.model.MessageRole
import com.hermes.nativeagent.data.model.ReasoningEffort
import com.hermes.nativeagent.data.model.ToolStatus
import com.hermes.nativeagent.data.model.ToolTrace
import com.hermes.nativeagent.data.model.UiMessage
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V40DesktopParityTest {

    @Test
    fun busySubmitResolver_routesIdleStopSteerQueueAndInterruptAccurately() {
        val idleEmpty = BusySubmitResolver.derive(BusySubmitInputs(busy = false, hasPayload = false, mode = BusySubmitMode.QUEUE))
        assertFalse(idleEmpty.canSubmit)

        val busyEmpty = BusySubmitResolver.derive(BusySubmitInputs(busy = true, hasPayload = false, mode = BusySubmitMode.STEER))
        assertEquals(ComposerBusyAction.STOP, busyEmpty.action)
        assertTrue(busyEmpty.canSubmit)

        val steerOk = BusySubmitResolver.derive(
            BusySubmitInputs(busy = true, hasPayload = true, mode = BusySubmitMode.STEER, canSteerCurrentEngine = true)
        )
        assertEquals(ComposerBusyAction.STEER, steerOk.action)
        assertTrue(steerOk.canSteer)

        // Images, slash commands, blocking approvals, or remote gateway fall back to QUEUE.
        val steerWithImg = BusySubmitResolver.derive(
            BusySubmitInputs(busy = true, hasPayload = true, mode = BusySubmitMode.STEER, attachmentCount = 1)
        )
        assertEquals(ComposerBusyAction.QUEUE, steerWithImg.action)
        assertFalse(steerWithImg.canSteer)

        val steerBlocked = BusySubmitResolver.derive(
            BusySubmitInputs(busy = true, hasPayload = true, mode = BusySubmitMode.STEER, blockingPrompt = true)
        )
        assertEquals(ComposerBusyAction.QUEUE, steerBlocked.action)

        val interruptOk = BusySubmitResolver.derive(
            BusySubmitInputs(busy = true, hasPayload = true, mode = BusySubmitMode.INTERRUPT)
        )
        assertEquals(ComposerBusyAction.INTERRUPT, interruptOk.action)

        val interruptBlocked = BusySubmitResolver.derive(
            BusySubmitInputs(busy = true, hasPayload = true, mode = BusySubmitMode.INTERRUPT, blockingPrompt = true)
        )
        assertEquals(ComposerBusyAction.QUEUE, interruptBlocked.action)
    }

    @Test
    fun libraryExtractor_indexesCodeDiffsAndMarkdownDocs() {
        val md = buildString {
            appendLine("# Laporan Audit Sistem")
            appendLine()
            appendLine("Ringkasan status perangkat dan hasil pengecekan environment secara menyeluruh untuk dokumentasi workspace.")
            appendLine()
            appendLine("```kotlin")
            appendLine("fun helloHermes(): String {")
            appendLine("    return \"Desktop Ready\"")
            appendLine("}")
            appendLine("```")
            appendLine()
            appendLine("Catatan tambahan cukup panjang agar memenuhi batas indeks dokumen markdown di halaman Library.")
        }
        val msg = UiMessage(
            id = "m1",
            sessionId = "s1",
            role = MessageRole.ASSISTANT,
            content = md,
            toolTraces = listOf(
                ToolTrace(
                    id = "t1",
                    name = "file_patch",
                    argumentsJson = "{}",
                    output = "patched",
                    status = ToolStatus.SUCCESS,
                    diffPreview = "--- a/app.kt\n+++ b/app.kt\n@@ -1 +1 @@\n-old\n+new"
                )
            ),
            createdAt = 1000L
        )
        val items = LibraryExtractor.extractFromMessages(listOf(msg), mapOf("s1" to "Audit Session"))
        assertTrue(items.any { it.kind == LibraryKind.DIFF && it.language == "diff" })
        assertTrue(items.any { it.kind == LibraryKind.CODE && it.language == "kotlin" })
        assertTrue(items.any { it.kind == LibraryKind.DOC && it.title == "Laporan Audit Sistem" })
        assertTrue(items.all { it.sourceTitle == "Audit Session" })
    }

    @Test
    fun inboxStore_tracksUnreadMarkReadAndDeleteInMemory() {
        val store = InboxStore(db = null)
        val e1 = store.push(InboxKind.ROUTINE, "Cek Harian", "Semua normal")
        val e2 = store.push(InboxKind.APPROVAL, "Izin Shell", "ls -la")
        assertEquals(2, store.unreadCount())

        store.markRead(e1.id)
        assertEquals(1, store.unreadCount())

        store.markAllRead()
        assertEquals(0, store.unreadCount())

        store.delete(e2.id)
        assertEquals(1, store.entries.value.size)

        store.clearAll()
        assertTrue(store.entries.value.isEmpty())
    }

    @Test
    fun llmPayloadBuilders_emitReasoningEffortAndAnthropicThinking() {
        val ok = OkHttpClient()
        val openAi = OpenAiCompatibleClient(ok, "https://api.openai.com/v1", "test", "gpt-5")
        val offPayload = openAi.buildPayload(LlmRequest(messages = listOf(LlmMessage("user", "hi")), reasoningEffort = ReasoningEffort.OFF))
        assertNull(offPayload["reasoning_effort"])

        val highPayload = openAi.buildPayload(LlmRequest(messages = listOf(LlmMessage("user", "hi")), reasoningEffort = ReasoningEffort.HIGH))
        assertEquals("high", highPayload["reasoning_effort"]?.jsonPrimitive?.content)

        val anthropic = AnthropicClient(ok, "https://api.anthropic.com/v1", "test", "claude-sonnet-4")
        val aOff = anthropic.buildPayload(LlmRequest(messages = listOf(LlmMessage("user", "hi")), reasoningEffort = ReasoningEffort.OFF))
        assertNull(aOff["thinking"])
        assertEquals("0.3", aOff["temperature"]?.jsonPrimitive?.content)

        val aMed = anthropic.buildPayload(LlmRequest(messages = listOf(LlmMessage("user", "hi")), reasoningEffort = ReasoningEffort.MEDIUM))
        assertNull(aMed["temperature"])
        assertEquals("enabled", aMed["thinking"]?.jsonObject?.get("type")?.jsonPrimitive?.content)
        assertEquals("8192", aMed["thinking"]?.jsonObject?.get("budget_tokens")?.jsonPrimitive?.content)
    }
}
