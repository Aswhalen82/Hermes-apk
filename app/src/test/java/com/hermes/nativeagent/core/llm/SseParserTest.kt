package com.hermes.nativeagent.core.llm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SseParserTest {

    @Test
    fun openAiReassemblesTextReasoningAndFragmentedToolCalls() {
        val acc = OpenAiSseAccumulator(fallbackModel = "fallback")
        val e1 = acc.processDataPayload(
            """{"model":"hermes-4-70b","choices":[{"delta":{"reasoning_content":"Cek dulu "}}]}"""
        )
        val e2 = acc.processDataPayload(
            """{"choices":[{"delta":{"content":"Halo "}}]}"""
        )
        val e3 = acc.processDataPayload(
            """{"choices":[{"delta":{"tool_calls":[{"index":0,"id":"call_1","function":{"name":"device_","arguments":"{\"ve"}}]}}]}"""
        )
        val e4 = acc.processDataPayload(
            """{"choices":[{"delta":{"tool_calls":[{"index":0,"function":{"name":"info","arguments":"rbose\":true}"}}]},"finish_reason":"tool_calls"}]}"""
        )
        val e5 = acc.processDataPayload("[DONE]")

        assertEquals(listOf(LlmEvent.ReasoningDelta("Cek dulu ")), e1)
        assertEquals(listOf(LlmEvent.TextDelta("Halo ")), e2)
        assertTrue(e3.isEmpty())
        assertEquals(1, e4.size)
        val toolEv = e4[0] as LlmEvent.ToolCallReady
        assertEquals("call_1", toolEv.call.id)
        assertEquals("device_info", toolEv.call.name)
        assertEquals("""{"verbose":true}""", toolEv.call.argumentsJson)
        assertEquals(listOf(LlmEvent.Done("tool_calls", "hermes-4-70b")), e5)
    }

    @Test(expected = LlmApiException::class)
    fun openAiThrowsOnInlineErrorPayload() {
        val acc = OpenAiSseAccumulator()
        acc.processDataPayload("""{"error":{"message":"rate limit exceeded"}}""")
    }

    @Test
    fun anthropicParsesThinkingTextAndToolUseBlocks() {
        val acc = AnthropicSseAccumulator()
        assertTrue(
            acc.processEvent(
                "message_start",
                """{"type":"message_start","message":{"model":"claude-sonnet-4"}}"""
            ).isEmpty()
        )
        val thinking = acc.processEvent(
            "content_block_delta",
            """{"index":0,"delta":{"type":"thinking_delta","thinking":"Hmm"}}"""
        )
        val text = acc.processEvent(
            "content_block_delta",
            """{"index":1,"delta":{"type":"text_delta","text":"Siap!"}}"""
        )
        acc.processEvent(
            "content_block_start",
            """{"index":2,"content_block":{"type":"tool_use","id":"toolu_9","name":"web_search"}}"""
        )
        acc.processEvent(
            "content_block_delta",
            """{"index":2,"delta":{"type":"input_json_delta","partial_json":"{\"query\":\"hermes\"}"}}"""
        )
        val stopped = acc.processEvent("content_block_stop", """{"index":2}""")
        val done = acc.processEvent("message_stop", """{"type":"message_stop"}""")

        assertEquals(listOf(LlmEvent.ReasoningDelta("Hmm")), thinking)
        assertEquals(listOf(LlmEvent.TextDelta("Siap!")), text)
        val call = (stopped.single() as LlmEvent.ToolCallReady).call
        assertEquals("toolu_9", call.id)
        assertEquals("web_search", call.name)
        assertEquals("""{"query":"hermes"}""", call.argumentsJson)
        assertEquals(LlmEvent.Done("stop", "claude-sonnet-4"), done.single())
    }
}
