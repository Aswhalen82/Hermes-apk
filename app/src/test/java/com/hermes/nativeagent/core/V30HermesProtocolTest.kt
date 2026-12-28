package com.hermes.nativeagent.core

import com.hermes.nativeagent.core.llm.HermesSessionApiClient
import com.hermes.nativeagent.core.llm.HermesStreamEvent
import com.hermes.nativeagent.data.model.MessageRole
import com.hermes.nativeagent.data.model.ToolStatus
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V30HermesProtocolTest {

    private val client = HermesSessionApiClient(OkHttpClient())

    @Test
    fun parseStreamEvents_coversFullUpstreamSseProtocol() {
        val started = HermesSessionApiClient.parseHermesStreamEvent(
            "run.started",
            """{"run_id":"run_123"}"""
        ) as HermesStreamEvent.RunStarted
        assertEquals("run_123", started.runId)

        val delta = HermesSessionApiClient.parseHermesStreamEvent(
            "assistant.delta",
            """{"delta":"Halo "}"""
        ) as HermesStreamEvent.TextDelta
        assertEquals("Halo ", delta.delta)

        val commentary = HermesSessionApiClient.parseHermesStreamEvent(
            "assistant.commentary",
            """{"text":"Mengecek repo dulu..."}"""
        ) as HermesStreamEvent.Commentary
        assertEquals("Mengecek repo dulu...", commentary.text)

        val thinking = HermesSessionApiClient.parseHermesStreamEvent(
            "tool.progress",
            """{"delta":"reasoning chunk"}"""
        ) as HermesStreamEvent.ThinkingDelta
        assertEquals("reasoning chunk", thinking.delta)

        val toolStart = HermesSessionApiClient.parseHermesStreamEvent(
            "tool.started",
            """{"tool_call_id":"tc_1","tool_name":"terminal","preview":"ls -la","args":{"cmd":"ls -la"}}"""
        ) as HermesStreamEvent.ToolStarted
        assertEquals("tc_1", toolStart.callId)
        assertEquals("terminal", toolStart.toolName)
        assertEquals("ls -la", toolStart.preview)
        assertTrue(toolStart.argsJson.contains("ls -la"))

        val toolOk = HermesSessionApiClient.parseHermesStreamEvent(
            "tool.completed",
            """{"tool_call_id":"tc_1","tool_name":"terminal","preview":"README.md"}"""
        ) as HermesStreamEvent.ToolFinished
        assertEquals(false, toolOk.failed)
        assertEquals("README.md", toolOk.preview)

        val toolFail = HermesSessionApiClient.parseHermesStreamEvent(
            "tool.failed",
            """{"tool_call_id":"tc_2","tool":"bash","preview":"exit 1"}"""
        ) as HermesStreamEvent.ToolFinished
        assertTrue(toolFail.failed)
        assertEquals("bash", toolFail.toolName)

        val approval = HermesSessionApiClient.parseHermesStreamEvent(
            "approval.request",
            """{"run_id":"run_123","request_id":"req_9","command":"rm -rf /tmp/x","description":"Hapus folder","choices":["once","deny"]}"""
        ) as HermesStreamEvent.ApprovalNeeded
        assertEquals("run_123", approval.runId)
        assertEquals("req_9", approval.requestId)
        assertEquals("rm -rf /tmp/x", approval.command)
        assertEquals(listOf("once", "deny"), approval.choices)

        val completed = HermesSessionApiClient.parseHermesStreamEvent(
            "assistant.completed",
            """{"content":"Selesai","runtime":{"model":"claude-sonnet"}}"""
        ) as HermesStreamEvent.AssistantCompleted
        assertEquals("Selesai", completed.content)
        assertEquals("claude-sonnet", completed.model)

        val runDone = HermesSessionApiClient.parseHermesStreamEvent(
            "run.completed",
            """{}"""
        ) as HermesStreamEvent.RunTerminal
        assertEquals("completed", runDone.status)
        assertNull(runDone.error)

        val runFail = HermesSessionApiClient.parseHermesStreamEvent(
            "run.failed",
            """{"error":"timeout"}"""
        ) as HermesStreamEvent.RunTerminal
        assertEquals("failed", runFail.status)
        assertEquals("timeout", runFail.error)

        val err = HermesSessionApiClient.parseHermesStreamEvent(
            "error",
            """{"message":"bad gateway"}"""
        ) as HermesStreamEvent.RunTerminal
        assertEquals("failed", err.status)
        assertEquals("bad gateway", err.error)

        assertNull(HermesSessionApiClient.parseHermesStreamEvent("", "[DONE]"))
        assertNull(HermesSessionApiClient.parseHermesStreamEvent("unknown.event", """{"foo":1}"""))
    }

    @Test
    fun parseSessionsList_convertsSecondsToMillisAndAppliesDefaults() {
        val raw = """
            {
              "sessions": [
                {"id":"s1","title":"Debug APK","model":"gpt-5","last_active":1735380000,"preview":"Halo"},
                {"id":"s2","title":"","started_at":1735380100000}
              ]
            }
        """.trimIndent()
        val parsed = client.parseSessionsList(raw)
        assertEquals(2, parsed.size)
        assertEquals("s1", parsed[0].id)
        assertEquals("Debug APK", parsed[0].title)
        assertEquals(1735380000000L, parsed[0].lastActiveMs)
        assertEquals("s2", parsed[1].id)
        assertEquals("Sesi Hermes", parsed[1].title)
        assertEquals(1735380100000L, parsed[1].lastActiveMs)
    }

    @Test
    fun parseMessagesList_handlesStringArrayReasoningAndToolCalls() {
        val raw = """
            {
              "messages": [
                {"id":"m1","role":"user","content":"cek status"},
                {
                  "id":"m2",
                  "role":"assistant",
                  "model":"hermes-3",
                  "reasoning":"Perlu menjalankan uname.",
                  "content":[{"type":"text","text":"Linux OK"},{"type":"text","text":"Siap dipakai."}],
                  "tool_calls":[{"id":"c1","function":{"name":"terminal","arguments":{"cmd":"uname -a"}},"preview":"Linux arm64"}]
                },
                {"id":"m3","role":"tool","content":"ignored raw role"}
              ]
            }
        """.trimIndent()
        val msgs = client.parseMessagesList("s1", raw)
        assertEquals(2, msgs.size)
        assertEquals(MessageRole.USER, msgs[0].role)
        assertEquals("cek status", msgs[0].content)
        assertEquals(MessageRole.ASSISTANT, msgs[1].role)
        assertEquals("Linux OK\nSiap dipakai.", msgs[1].content)
        assertEquals("Perlu menjalankan uname.", msgs[1].reasoning)
        assertEquals("hermes-3", msgs[1].modelUsed)
        assertEquals(1, msgs[1].toolTraces.size)
        assertNotNull(msgs[1].toolTraces[0].id)
        assertEquals("terminal", msgs[1].toolTraces[0].name)
        assertEquals(ToolStatus.SUCCESS, msgs[1].toolTraces[0].status)
    }
}
