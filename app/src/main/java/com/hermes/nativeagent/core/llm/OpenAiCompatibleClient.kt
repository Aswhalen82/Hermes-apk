package com.hermes.nativeagent.core.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.coroutines.coroutineContext

class OpenAiCompatibleClient(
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
        val endpoint = normalizeChatUrl(baseUrl)
        val bodyJson = buildPayload(request)

        val httpReqBuilder = Request.Builder()
            .url(endpoint)
            .header("Accept", "text/event-stream")
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))

        if (apiKey.isNotBlank()) {
            httpReqBuilder.header("Authorization", "Bearer $apiKey")
        }
        if (endpoint.contains("openrouter.ai", ignoreCase = true)) {
            httpReqBuilder.header("HTTP-Referer", "https://github.com/Aswhalen82/Hermes-apk")
            httpReqBuilder.header("X-Title", "Hermes Native Android")
        }

        val response = try {
            httpClient.newCall(httpReqBuilder.build()).execute()
        } catch (e: Exception) {
            throw LlmApiException("Koneksi gagal ke $endpoint: ${e.message ?: e.javaClass.simpleName}", 0, e)
        }

        response.use { res ->
            if (!res.isSuccessful) {
                val errBody = runCatching { res.body?.string().orEmpty() }.getOrDefault("")
                throw LlmApiException(
                    "HTTP ${res.code}: ${extractErrorMessage(errBody, res.message)}",
                    res.code
                )
            }
            val body = res.body ?: throw LlmApiException("Respons kosong dari server", res.code)
            val contentType = res.header("Content-Type").orEmpty()

            if (!contentType.contains("text/event-stream", ignoreCase = true)) {
                val raw = body.string()
                val acc = OpenAiSseAccumulator(model)
                acc.processDataPayload(raw).forEach { onEvent(it) }
                acc.finish().forEach { onEvent(it) }
                return@withContext
            }

            val accumulator = OpenAiSseAccumulator(model)
            val dataBuffer = StringBuilder()

            BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use { reader ->
                while (true) {
                    coroutineContext.ensureActive()
                    val line = reader.readLine() ?: break
                    when {
                        line.startsWith("data:") -> {
                            dataBuffer.append(line.removePrefix("data:").trimStart())
                        }
                        line.isEmpty() -> {
                            if (dataBuffer.isNotEmpty()) {
                                val events = accumulator.processDataPayload(dataBuffer.toString())
                                dataBuffer.setLength(0)
                                events.forEach { onEvent(it) }
                                if (accumulator.sawDone) return@withContext
                            }
                        }
                    }
                }
                if (dataBuffer.isNotEmpty()) {
                    accumulator.processDataPayload(dataBuffer.toString()).forEach { onEvent(it) }
                }
                accumulator.finish().forEach { onEvent(it) }
            }
        }
    }

    internal fun buildPayload(request: LlmRequest): JsonObject = buildJsonObject {
        put("model", model)
        put("stream", true)
        put("temperature", request.temperature)
        put("max_tokens", request.maxTokens)
        request.reasoningEffort.wireValue?.let { put("reasoning_effort", it) }

        put("messages", buildJsonArray {
            request.messages.forEach { msg ->
                add(buildJsonObject {
                    put("role", msg.role)
                    if (msg.images.isNotEmpty()) {
                        put("content", buildJsonArray {
                            if (msg.content.isNotBlank()) {
                                add(buildJsonObject {
                                    put("type", "text")
                                    put("text", msg.content)
                                })
                            }
                            msg.images.forEach { img ->
                                add(buildJsonObject {
                                    put("type", "image_url")
                                    put("image_url", buildJsonObject {
                                        put("url", "data:${img.mimeType};base64,${img.base64Data}")
                                    })
                                })
                            }
                        })
                    } else if (msg.content.isNotEmpty() || msg.toolCalls.isEmpty()) {
                        put("content", msg.content)
                    } else {
                        put("content", "")
                    }
                    if (!msg.toolCallId.isNullOrBlank()) {
                        put("tool_call_id", msg.toolCallId)
                    }
                    if (!msg.name.isNullOrBlank()) {
                        put("name", msg.name)
                    }
                    if (msg.toolCalls.isNotEmpty()) {
                        put("tool_calls", buildJsonArray {
                            msg.toolCalls.forEach { tc ->
                                add(buildJsonObject {
                                    put("id", tc.id)
                                    put("type", "function")
                                    put("function", buildJsonObject {
                                        put("name", tc.name)
                                        put("arguments", tc.argumentsJson.ifBlank { "{}" })
                                    })
                                })
                            }
                        })
                    }
                })
            }
        })

        if (supportsTools && request.tools.isNotEmpty()) {
            put("tools", buildJsonArray {
                request.tools.forEach { tool ->
                    add(buildJsonObject {
                        put("type", "function")
                        put("function", buildJsonObject {
                            put("name", tool.name)
                            put("description", tool.description)
                            put("parameters", tool.parametersSchema)
                        })
                    })
                }
            })
            put("tool_choice", "auto")
        }
    }

    private fun extractErrorMessage(body: String, fallback: String): String {
        val parsed = runCatching {
            val obj = json.parseToJsonElement(body) as? JsonObject
            val err = obj?.get("error")
            when (err) {
                is JsonObject -> (err["message"] as? JsonPrimitive)?.content
                is JsonPrimitive -> err.content
                else -> (obj?.get("message") as? JsonPrimitive)?.content
            }
        }.getOrNull()
        return parsed?.takeIf { it.isNotBlank() } ?: body.take(300).ifBlank { fallback }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun normalizeChatUrl(rawBaseUrl: String): String {
            val trimmed = rawBaseUrl.trim().trimEnd('/')
            return when {
                trimmed.endsWith("/chat/completions") -> trimmed
                trimmed.endsWith("/v1") || trimmed.endsWith("/openai") -> "$trimmed/chat/completions"
                else -> "$trimmed/v1/chat/completions"
            }
        }
    }
}
