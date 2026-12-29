package com.hermes.nativeagent.core.llm

import kotlinx.serialization.json.JsonObject

data class LlmToolCall(
    val id: String,
    val name: String,
    val argumentsJson: String
)

data class ImageAttachment(
    val mimeType: String,
    val base64Data: String,
    val fileName: String = "image.jpg"
)

data class LlmMessage(
    val role: String, // system, user, assistant, tool
    val content: String = "",
    val toolCalls: List<LlmToolCall> = emptyList(),
    val toolCallId: String? = null,
    val name: String? = null,
    val images: List<ImageAttachment> = emptyList()
)

data class LlmToolDefinition(
    val name: String,
    val description: String,
    val parametersSchema: JsonObject
)

sealed class LlmEvent {
    data class TextDelta(val text: String) : LlmEvent()
    data class ReasoningDelta(val text: String) : LlmEvent()
    data class ToolCallReady(val call: LlmToolCall) : LlmEvent()
    data class Done(val finishReason: String = "stop", val model: String = "") : LlmEvent()
}

data class LlmRequest(
    val messages: List<LlmMessage>,
    val tools: List<LlmToolDefinition> = emptyList(),
    val temperature: Double = 0.3,
    val maxTokens: Int = 4096,
    val reasoningEffort: com.hermes.nativeagent.data.model.ReasoningEffort =
        com.hermes.nativeagent.data.model.ReasoningEffort.OFF
)

class LlmApiException(
    message: String,
    val statusCode: Int = 0,
    cause: Throwable? = null
) : RuntimeException(message, cause)

interface LlmClient {
    suspend fun streamChat(
        request: LlmRequest,
        onEvent: suspend (LlmEvent) -> Unit
    )
}
