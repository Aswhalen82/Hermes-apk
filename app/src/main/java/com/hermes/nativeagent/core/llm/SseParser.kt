package com.hermes.nativeagent.core.llm

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID

/**
 * Pure-Kotlin incremental SSE parser for OpenAI Chat Completions and Anthropic Messages streams.
 * Safely reassembles fragmented streaming tool call arguments and reasoning blocks.
 */
class OpenAiSseAccumulator(private val fallbackModel: String = "") {
    private val json = Json { ignoreUnknownKeys = true }
    private val pendingTools = sortedMapOf<Int, MutableToolBuffer>()
    var finishReason: String = "stop"
        private set
    var modelUsed: String = fallbackModel
        private set
    var sawDone: Boolean = false
        private set

    private class MutableToolBuffer(
        var id: String = "",
        var name: String = "",
        val args: StringBuilder = StringBuilder()
    )

    fun processDataPayload(rawData: String): List<LlmEvent> {
        val data = rawData.trim()
        if (data.isEmpty()) return emptyList()
        if (data == "[DONE]") {
            sawDone = true
            return flushTools() + LlmEvent.Done(finishReason, modelUsed)
        }
        val obj = runCatching { json.parseToJsonElement(data).jsonObject }.getOrNull()
            ?: return emptyList()

        // Inline API error inside SSE frame
        obj["error"]?.let { errEl ->
            val msg = (errEl as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull
                ?: errEl.toString()
            throw LlmApiException(msg)
        }

        obj["model"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let {
            modelUsed = it
        }

        val choices = obj["choices"]?.jsonArray ?: return emptyList()
        if (choices.isEmpty()) return emptyList()

        val choice = choices[0].jsonObject
        val events = mutableListOf<LlmEvent>()

        val delta = choice["delta"]?.jsonObject
        if (delta != null) {
            val reasoning = delta["reasoning_content"]?.jsonPrimitive?.contentOrNull
                ?: delta["reasoning"]?.jsonPrimitive?.contentOrNull
            if (!reasoning.isNullOrEmpty()) {
                events += LlmEvent.ReasoningDelta(reasoning)
            }

            val content = extractText(delta["content"])
            if (content.isNotEmpty()) {
                events += LlmEvent.TextDelta(content)
            }

            val toolCalls = delta["tool_calls"]?.jsonArray
            toolCalls?.forEachIndexed { fallbackIdx, element ->
                val tc = element.jsonObject
                val idx = tc["index"]?.jsonPrimitive?.intOrNull ?: fallbackIdx
                val buf = pendingTools.getOrPut(idx) { MutableToolBuffer() }
                tc["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let {
                    buf.id = it
                }
                tc["function"]?.jsonObject?.let { fn ->
                    fn["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let {
                        buf.name += it
                    }
                    fn["arguments"]?.jsonPrimitive?.contentOrNull?.let {
                        buf.args.append(it)
                    }
                }
            }
        }

        // Non-streaming fallback shape ("message") if a proxy ignores stream=true
        val message = choice["message"]?.jsonObject
        if (message != null && delta == null) {
            val reasoning = message["reasoning_content"]?.jsonPrimitive?.contentOrNull
                ?: message["reasoning"]?.jsonPrimitive?.contentOrNull
            if (!reasoning.isNullOrEmpty()) events += LlmEvent.ReasoningDelta(reasoning)

            val content = extractText(message["content"])
            if (content.isNotEmpty()) events += LlmEvent.TextDelta(content)

            message["tool_calls"]?.jsonArray?.forEachIndexed { idx, element ->
                val tc = element.jsonObject
                val fn = tc["function"]?.jsonObject ?: return@forEachIndexed
                val buf = pendingTools.getOrPut(idx) { MutableToolBuffer() }
                buf.id = tc["id"]?.jsonPrimitive?.contentOrNull ?: "call_${UUID.randomUUID()}"
                buf.name = fn["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                buf.args.append(fn["arguments"]?.jsonPrimitive?.contentOrNull ?: "{}")
            }
        }

        choice["finish_reason"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let {
            finishReason = it
            if (it == "tool_calls" || it == "stop" || it == "length") {
                events += flushTools()
            }
        }

        return events
    }

    fun finish(): List<LlmEvent> {
        if (sawDone) return emptyList()
        sawDone = true
        return flushTools() + LlmEvent.Done(finishReason, modelUsed)
    }

    private fun flushTools(): List<LlmEvent> {
        if (pendingTools.isEmpty()) return emptyList()
        val emitted = pendingTools.values
            .filter { it.name.isNotBlank() }
            .map { buf ->
                LlmEvent.ToolCallReady(
                    LlmToolCall(
                        id = buf.id.ifBlank { "call_${UUID.randomUUID().toString().take(8)}" },
                        name = buf.name,
                        argumentsJson = buf.args.toString().ifBlank { "{}" }
                    )
                )
            }
        pendingTools.clear()
        return emitted
    }

    private fun extractText(el: JsonElement?): String = when (el) {
        null -> ""
        is JsonArray -> buildString {
            el.forEach { part ->
                val text = (part as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull
                if (!text.isNullOrEmpty()) append(text)
            }
        }
        else -> runCatching { el.jsonPrimitive.contentOrNull.orEmpty() }.getOrDefault("")
    }
}

class AnthropicSseAccumulator(private val fallbackModel: String = "") {
    private val json = Json { ignoreUnknownKeys = true }
    private val toolBlocks = mutableMapOf<Int, MutableToolBlock>()
    private var stopReason: String = "stop"
    private var modelUsed: String = fallbackModel
    private var finished: Boolean = false

    private class MutableToolBlock(
        val id: String,
        val name: String,
        val inputJson: StringBuilder = StringBuilder()
    )

    fun processEvent(eventName: String?, rawData: String): List<LlmEvent> {
        val data = rawData.trim()
        if (data.isEmpty()) return emptyList()
        val obj = runCatching { json.parseToJsonElement(data).jsonObject }.getOrNull()
            ?: return emptyList()

        val type = eventName?.takeIf { it.isNotBlank() }
            ?: obj["type"]?.jsonPrimitive?.contentOrNull.orEmpty()

        return when (type) {
            "error" -> {
                val msg = obj["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
                    ?: data
                throw LlmApiException(msg)
            }
            "message_start" -> {
                obj["message"]?.jsonObject?.get("model")?.jsonPrimitive?.contentOrNull?.let {
                    modelUsed = it
                }
                emptyList()
            }
            "content_block_start" -> {
                val index = obj["index"]?.jsonPrimitive?.intOrNull ?: 0
                val block = obj["content_block"]?.jsonObject ?: return emptyList()
                when (block["type"]?.jsonPrimitive?.contentOrNull) {
                    "tool_use" -> {
                        toolBlocks[index] = MutableToolBlock(
                            id = block["id"]?.jsonPrimitive?.contentOrNull
                                ?: "toolu_${UUID.randomUUID().toString().take(8)}",
                            name = block["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        )
                    }
                    "text" -> {
                        val initial = block["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        if (initial.isNotEmpty()) return listOf(LlmEvent.TextDelta(initial))
                    }
                }
                emptyList()
            }
            "content_block_delta" -> {
                val index = obj["index"]?.jsonPrimitive?.intOrNull ?: 0
                val delta = obj["delta"]?.jsonObject ?: return emptyList()
                when (delta["type"]?.jsonPrimitive?.contentOrNull) {
                    "text_delta" -> {
                        val text = delta["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        if (text.isNotEmpty()) listOf(LlmEvent.TextDelta(text)) else emptyList()
                    }
                    "thinking_delta" -> {
                        val thinking = delta["thinking"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        if (thinking.isNotEmpty()) listOf(LlmEvent.ReasoningDelta(thinking)) else emptyList()
                    }
                    "input_json_delta" -> {
                        toolBlocks[index]?.inputJson?.append(
                            delta["partial_json"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        )
                        emptyList()
                    }
                    else -> emptyList()
                }
            }
            "content_block_stop" -> {
                val index = obj["index"]?.jsonPrimitive?.intOrNull ?: 0
                val block = toolBlocks.remove(index) ?: return emptyList()
                if (block.name.isBlank()) return emptyList()
                listOf(
                    LlmEvent.ToolCallReady(
                        LlmToolCall(
                            id = block.id,
                            name = block.name,
                            argumentsJson = block.inputJson.toString().ifBlank { "{}" }
                        )
                    )
                )
            }
            "message_delta" -> {
                obj["delta"]?.jsonObject?.get("stop_reason")?.jsonPrimitive?.contentOrNull?.let {
                    stopReason = it
                }
                emptyList()
            }
            "message_stop" -> {
                finish()
            }
            else -> emptyList()
        }
    }

    fun finish(): List<LlmEvent> {
        if (finished) return emptyList()
        finished = true
        val remaining = toolBlocks.values
            .filter { it.name.isNotBlank() }
            .map {
                LlmEvent.ToolCallReady(
                    LlmToolCall(
                        id = it.id,
                        name = it.name,
                        argumentsJson = it.inputJson.toString().ifBlank { "{}" }
                    )
                )
            }
        toolBlocks.clear()
        return remaining + LlmEvent.Done(stopReason, modelUsed)
    }
}
