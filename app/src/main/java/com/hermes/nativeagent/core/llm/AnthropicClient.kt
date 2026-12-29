package com.hermes.nativeagent.core.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.coroutines.coroutineContext

class AnthropicClient(
    private val httpClient: OkHttpClient,
    private val baseUrl: String,
    private val apiKey: String,
    private val model: String,
    private val supportsTools: Boolean = true
) : LlmClient {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun streamChat(
        request: LlmRequest,
        onEvent: suspend (LlmEvent) -> Unit
    ) = withContext(Dispatchers.IO) {
        val trimmed = baseUrl.trim().trimEnd('/')
        val endpoint = when {
            trimmed.endsWith("/messages") -> trimmed
            trimmed.endsWith("/v1") -> "$trimmed/messages"
            else -> "$trimmed/v1/messages"
        }

        val payload = buildPayload(request)
        val req = Request.Builder()
            .url(endpoint)
            .header("Accept", "text/event-stream")
            .header("Content-Type", "application/json")
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val response = try {
            httpClient.newCall(req).execute()
        } catch (e: Exception) {
            throw LlmApiException("Koneksi gagal ke $endpoint: ${e.message ?: e.javaClass.simpleName}", 0, e)
        }

        response.use { res ->
            if (!res.isSuccessful) {
                val errBody = runCatching { res.body?.string().orEmpty() }.getOrDefault("")
                val msg = runCatching {
                    ((json.parseToJsonElement(errBody) as? JsonObject)
                        ?.get("error") as? JsonObject)
                        ?.get("message")?.let { (it as? JsonPrimitive)?.content }
                }.getOrNull() ?: errBody.take(300).ifBlank { res.message }
                throw LlmApiException("HTTP ${res.code}: $msg", res.code)
            }
            val body = res.body ?: throw LlmApiException("Respons kosong dari Anthropic", res.code)
            val accumulator = AnthropicSseAccumulator(model)
            var currentEvent: String? = null
            val dataBuffer = StringBuilder()

            BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use { reader ->
                while (true) {
                    coroutineContext.ensureActive()
                    val line = reader.readLine() ?: break
                    when {
                        line.startsWith("event:") -> {
                            currentEvent = line.removePrefix("event:").trim()
                        }
                        line.startsWith("data:") -> {
                            dataBuffer.append(line.removePrefix("data:").trimStart())
                        }
                        line.isEmpty() -> {
                            if (dataBuffer.isNotEmpty()) {
                                accumulator.processEvent(currentEvent, dataBuffer.toString())
                                    .forEach { onEvent(it) }
                                dataBuffer.setLength(0)
                                currentEvent = null
                            }
                        }
                    }
                }
                if (dataBuffer.isNotEmpty()) {
                    accumulator.processEvent(currentEvent, dataBuffer.toString())
                        .forEach { onEvent(it) }
                }
                accumulator.finish().forEach { onEvent(it) }
            }
        }
    }

    internal fun buildPayload(request: LlmRequest): JsonObject {
        val systemText = request.messages
            .filter { it.role == "system" }
            .joinToString("\n\n") { it.content }
        val thinkingBudget = request.reasoningEffort.anthropicBudgetTokens
        val effectiveMaxTokens = if (thinkingBudget != null) maxOf(request.maxTokens, thinkingBudget + 2048) else request.maxTokens

        return buildJsonObject {
            put("model", model)
            put("stream", true)
            put("max_tokens", effectiveMaxTokens)
            if (thinkingBudget != null) {
                put("thinking", buildJsonObject {
                    put("type", "enabled")
                    put("budget_tokens", thinkingBudget)
                })
            } else {
                put("temperature", request.temperature)
            }
            if (systemText.isNotBlank()) {
                put("system", systemText)
            }

            put("messages", buildJsonArray {
                request.messages.filter { it.role != "system" }.forEach { msg ->
                    when (msg.role) {
                        "tool" -> {
                            add(buildJsonObject {
                                put("role", "user")
                                put("content", buildJsonArray {
                                    add(buildJsonObject {
                                        put("type", "tool_result")
                                        put("tool_use_id", msg.toolCallId.orEmpty())
                                        put("content", msg.content)
                                    })
                                })
                            })
                        }
                        "assistant" -> {
                            if (msg.toolCalls.isNotEmpty()) {
                                add(buildJsonObject {
                                    put("role", "assistant")
                                    put("content", buildJsonArray {
                                        if (msg.content.isNotBlank()) {
                                            add(buildJsonObject {
                                                put("type", "text")
                                                put("text", msg.content)
                                            })
                                        }
                                        msg.toolCalls.forEach { tc ->
                                            val inputObj = runCatching {
                                                json.parseToJsonElement(tc.argumentsJson).jsonObject
                                            }.getOrDefault(buildJsonObject {})
                                            add(buildJsonObject {
                                                put("type", "tool_use")
                                                put("id", tc.id)
                                                put("name", tc.name)
                                                put("input", inputObj)
                                            })
                                        }
                                    })
                                })
                            } else {
                                add(buildJsonObject {
                                    put("role", "assistant")
                                    put("content", msg.content)
                                })
                            }
                        }
                        else -> {
                            add(buildJsonObject {
                                put("role", "user")
                                if (msg.images.isNotEmpty()) {
                                    put("content", buildJsonArray {
                                        msg.images.forEach { img ->
                                            add(buildJsonObject {
                                                put("type", "image")
                                                put("source", buildJsonObject {
                                                    put("type", "base64")
                                                    put("media_type", img.mimeType)
                                                    put("data", img.base64Data)
                                                })
                                            })
                                        }
                                        if (msg.content.isNotBlank()) {
                                            add(buildJsonObject {
                                                put("type", "text")
                                                put("text", msg.content)
                                            })
                                        }
                                    })
                                } else {
                                    put("content", msg.content)
                                }
                            })
                        }
                    }
                }
            })

            if (supportsTools && request.tools.isNotEmpty()) {
                put("tools", buildJsonArray {
                    request.tools.forEach { tool ->
                        add(buildJsonObject {
                            put("name", tool.name)
                            put("description", tool.description)
                            put("input_schema", tool.parametersSchema)
                        })
                    }
                })
            }
        }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
