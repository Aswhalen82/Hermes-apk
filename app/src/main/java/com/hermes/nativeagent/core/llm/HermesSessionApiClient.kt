package com.hermes.nativeagent.core.llm

import com.hermes.nativeagent.data.model.MessageRole
import com.hermes.nativeagent.data.model.RiskLevel
import com.hermes.nativeagent.data.model.ToolStatus
import com.hermes.nativeagent.data.model.ToolTrace
import com.hermes.nativeagent.data.model.UiMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.UUID

sealed class HermesStreamEvent {
    data class RunStarted(val runId: String) : HermesStreamEvent()
    data class TextDelta(val delta: String) : HermesStreamEvent()
    data class Commentary(val text: String) : HermesStreamEvent()
    data class ThinkingDelta(val delta: String) : HermesStreamEvent()
    data class ToolStarted(
        val callId: String,
        val toolName: String,
        val preview: String,
        val argsJson: String
    ) : HermesStreamEvent()
    data class ToolFinished(
        val callId: String,
        val toolName: String,
        val preview: String,
        val failed: Boolean
    ) : HermesStreamEvent()
    data class ApprovalNeeded(
        val runId: String,
        val requestId: String,
        val command: String,
        val description: String,
        val choices: List<String>
    ) : HermesStreamEvent()
    data class AssistantCompleted(val content: String, val model: String) : HermesStreamEvent()
    data class RunTerminal(val status: String, val error: String?) : HermesStreamEvent()
}

data class RemoteHermesSessionInfo(
    val id: String,
    val title: String,
    val model: String,
    val lastActiveMs: Long,
    val preview: String
)

/**
 * Native client for the real upstream NousResearch/hermes-agent `/api/sessions` +
 * `/api/sessions/{id}/chat/stream` + `/v1/runs/{id}/approval` protocol.
 * Gives the Android app real Hermes sessions, live tool traces, reasoning, and approvals.
 */
class HermesSessionApiClient(private val httpClient: OkHttpClient) {
    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun isSupported(baseUrl: String, token: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = HermesGatewayClient.normalizeRootUrl(baseUrl)
                val req = Request.Builder().url("$root/api/sessions?limit=1").get().withAuth(token).build()
                httpClient.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
        }

    suspend fun listSessions(baseUrl: String, token: String, limit: Int = 40): Result<List<RemoteHermesSessionInfo>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = HermesGatewayClient.normalizeRootUrl(baseUrl)
                val req = Request.Builder().url("$root/api/sessions?limit=$limit").get().withAuth(token).build()
                httpClient.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    if (!res.isSuccessful) throw LlmApiException("HTTP ${res.code} saat memuat sesi Hermes", res.code)
                    parseSessionsList(raw)
                }
            }
        }

    suspend fun createSession(baseUrl: String, token: String, title: String? = null, model: String? = null): Result<RemoteHermesSessionInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = HermesGatewayClient.normalizeRootUrl(baseUrl)
                val body = buildJsonObject {
                    if (!title.isNullOrBlank()) put("title", title)
                    if (!model.isNullOrBlank()) put("model", model)
                    put("source", "android")
                }.toString()
                val req = Request.Builder()
                    .url("$root/api/sessions")
                    .post(body.toRequestBody(jsonMedia))
                    .withAuth(token)
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    if (!res.isSuccessful) throw LlmApiException("HTTP ${res.code} saat membuat sesi", res.code)
                    val obj = json.parseToJsonElement(raw).jsonObject
                    val sessObj = obj["session"]?.jsonObject ?: obj
                    parseSessionObject(sessObj)
                }
            }
        }

    suspend fun loadMessages(baseUrl: String, token: String, sessionId: String): Result<List<UiMessage>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = HermesGatewayClient.normalizeRootUrl(baseUrl)
                val req = Request.Builder()
                    .url("$root/api/sessions/$sessionId/messages?limit=100&tool_preview_chars=400")
                    .get()
                    .withAuth(token)
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    if (!res.isSuccessful) throw LlmApiException("HTTP ${res.code} saat memuat pesan", res.code)
                    parseMessagesList(sessionId, raw)
                }
            }
        }

    suspend fun deleteSession(baseUrl: String, token: String, sessionId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = HermesGatewayClient.normalizeRootUrl(baseUrl)
                val req = Request.Builder().url("$root/api/sessions/$sessionId").delete().withAuth(token).build()
                httpClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) throw LlmApiException("HTTP ${res.code}", res.code)
                }
            }
        }

    suspend fun forkSession(baseUrl: String, token: String, sessionId: String): Result<RemoteHermesSessionInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = HermesGatewayClient.normalizeRootUrl(baseUrl)
                val req = Request.Builder()
                    .url("$root/api/sessions/$sessionId/fork")
                    .post("{}".toRequestBody(jsonMedia))
                    .withAuth(token)
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    if (!res.isSuccessful) throw LlmApiException("HTTP ${res.code}", res.code)
                    val obj = json.parseToJsonElement(raw).jsonObject
                    parseSessionObject(obj["session"]?.jsonObject ?: obj)
                }
            }
        }

    suspend fun renameSession(baseUrl: String, token: String, sessionId: String, title: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = HermesGatewayClient.normalizeRootUrl(baseUrl)
                val body = buildJsonObject { put("title", title) }.toString()
                val req = Request.Builder()
                    .url("$root/api/sessions/$sessionId")
                    .patch(body.toRequestBody(jsonMedia))
                    .withAuth(token)
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) throw LlmApiException("HTTP ${res.code}", res.code)
                }
            }
        }

    suspend fun resolveRunApproval(
        baseUrl: String,
        token: String,
        runId: String,
        requestId: String?,
        choice: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val root = HermesGatewayClient.normalizeRootUrl(baseUrl)
            val body = buildJsonObject {
                put("choice", choice)
                if (!requestId.isNullOrBlank()) put("request_id", requestId)
            }.toString()
            val req = Request.Builder()
                .url("$root/v1/runs/$runId/approval")
                .post(body.toRequestBody(jsonMedia))
                .withAuth(token)
                .build()
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) throw LlmApiException("HTTP ${res.code} saat mengirim approval", res.code)
            }
        }
    }

    suspend fun stopRun(baseUrl: String, token: String, runId: String) {
        withContext(Dispatchers.IO) {
            runCatching {
                val root = HermesGatewayClient.normalizeRootUrl(baseUrl)
                val req = Request.Builder()
                    .url("$root/v1/runs/$runId/stop")
                    .post("{}".toRequestBody(jsonMedia))
                    .withAuth(token)
                    .build()
                httpClient.newCall(req).execute().close()
            }
        }
    }

    suspend fun streamChat(
        baseUrl: String,
        token: String,
        sessionId: String,
        userMessage: String,
        model: String? = null,
        systemMessage: String? = null,
        reasoningEffort: String? = null,
        onEvent: suspend (HermesStreamEvent) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val root = HermesGatewayClient.normalizeRootUrl(baseUrl)
            val payload = buildJsonObject {
                put("message", userMessage)
                if (!model.isNullOrBlank() && model != "hermes-agent") put("model", model)
                if (!systemMessage.isNullOrBlank()) put("system_message", systemMessage)
                if (!reasoningEffort.isNullOrBlank()) put("reasoning_effort", reasoningEffort)
            }.toString()

            val streamClient = httpClient.newBuilder()
                .readTimeout(0, java.util.concurrent.TimeUnit.MILLISECONDS)
                .build()
            val req = Request.Builder()
                .url("$root/api/sessions/$sessionId/chat/stream")
                .header("Accept", "text/event-stream")
                .post(payload.toRequestBody(jsonMedia))
                .withAuth(token)
                .build()

            val call = streamClient.newCall(req)
            val job = kotlin.coroutines.coroutineContext[kotlinx.coroutines.Job]
            val handle = job?.invokeOnCompletion { call.cancel() }
            try {
                call.execute().use { res ->
                    if (!res.isSuccessful) {
                        val errBody = res.body?.string().orEmpty().take(240)
                        throw LlmApiException("HTTP ${res.code} dari Hermes Gateway: $errBody", res.code)
                    }
                    val stream = res.body?.byteStream() ?: throw LlmApiException("Stream kosong dari Hermes Gateway", 500)
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                        var curEvent = ""
                        val dataBuf = StringBuilder()
                        while (true) {
                            val line = reader.readLine() ?: break
                            when {
                                line.startsWith("event:") -> curEvent = line.removePrefix("event:").trim()
                                line.startsWith("data:") -> {
                                    if (dataBuf.isNotEmpty()) dataBuf.append('\n')
                                    dataBuf.append(line.removePrefix("data:").trim())
                                }
                                line.isEmpty() -> {
                                    if (dataBuf.isNotEmpty()) {
                                        val ev = parseHermesStreamEvent(curEvent, dataBuf.toString())
                                        if (ev != null) {
                                            onEvent(ev)
                                            if (ev is HermesStreamEvent.RunTerminal) break
                                        }
                                    }
                                    curEvent = ""
                                    dataBuf.clear()
                                }
                            }
                        }
                        if (dataBuf.isNotEmpty()) {
                            val ev = parseHermesStreamEvent(curEvent, dataBuf.toString())
                            if (ev != null) onEvent(ev)
                        }
                    }
                }
            } finally {
                handle?.dispose()
            }
        }
    }

    internal fun parseSessionsList(rawJson: String): List<RemoteHermesSessionInfo> {
        val el = json.parseToJsonElement(rawJson)
        val arr: JsonArray = when (el) {
            is JsonObject -> el["data"]?.jsonArray ?: el["sessions"]?.jsonArray ?: JsonArray(emptyList())
            is JsonArray -> el
            else -> JsonArray(emptyList())
        }
        return arr.mapNotNull { runCatching { parseSessionObject(it.jsonObject) }.getOrNull() }
    }

    private fun parseSessionObject(obj: JsonObject): RemoteHermesSessionInfo {
        val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: error("Missing session id")
        val title = obj["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "Sesi Hermes"
        val model = obj["model"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val lastActiveRaw = obj["last_active"]?.jsonPrimitive?.longOrNull
            ?: obj["started_at"]?.jsonPrimitive?.longOrNull
            ?: 0L
        val lastActiveMs = if (lastActiveRaw in 1..9_999_999_999L) lastActiveRaw * 1000L else lastActiveRaw
        val preview = obj["preview"]?.jsonPrimitive?.contentOrNull.orEmpty()
        return RemoteHermesSessionInfo(id, title, model, lastActiveMs, preview)
    }

    internal fun parseMessagesList(sessionId: String, rawJson: String): List<UiMessage> {
        val el = json.parseToJsonElement(rawJson)
        val arr = when (el) {
            is JsonObject -> el["messages"]?.jsonArray ?: el["data"]?.jsonArray ?: JsonArray(emptyList())
            is JsonArray -> el
            else -> JsonArray(emptyList())
        }
        val out = mutableListOf<UiMessage>()
        val now = System.currentTimeMillis()
        arr.forEachIndexed { idx, item ->
            val obj = runCatching { item.jsonObject }.getOrNull() ?: return@forEachIndexed
            val roleStr = obj["role"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
            val role = when (roleStr) {
                "user" -> MessageRole.USER
                "assistant" -> MessageRole.ASSISTANT
                "system" -> MessageRole.SYSTEM
                else -> return@forEachIndexed
            }
            val content = extractContentText(obj["content"])
            val reasoning = obj["reasoning"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: "${sessionId}_$idx"
            val traces = parseToolTraces(obj["tool_calls"])
            if (content.isNotBlank() || reasoning.isNotBlank() || traces.isNotEmpty()) {
                out += UiMessage(
                    id = id,
                    sessionId = sessionId,
                    role = role,
                    content = content,
                    reasoning = reasoning,
                    toolTraces = traces,
                    modelUsed = obj["model"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    createdAt = now + idx
                )
            }
        }
        return out
    }

    private fun extractContentText(el: JsonElement?): String {
        if (el == null) return ""
        return when (el) {
            is JsonArray -> el.mapNotNull { part ->
                runCatching { part.jsonObject["text"]?.jsonPrimitive?.contentOrNull }.getOrNull()
            }.joinToString("\n")
            else -> runCatching { el.jsonPrimitive.contentOrNull }.getOrDefault("") ?: ""
        }
    }

    private fun parseToolTraces(el: JsonElement?): List<ToolTrace> {
        val arr = runCatching { el?.jsonArray }.getOrNull() ?: return emptyList()
        return arr.mapIndexedNotNull { idx, item ->
            val obj = runCatching { item.jsonObject }.getOrNull() ?: return@mapIndexedNotNull null
            val fn = obj["function"]?.jsonObject
            val name = obj["name"]?.jsonPrimitive?.contentOrNull
                ?: fn?.get("name")?.jsonPrimitive?.contentOrNull
                ?: return@mapIndexedNotNull null
            val args = obj["arguments"]?.toString()
                ?: fn?.get("arguments")?.toString()
                ?: "{}"
            ToolTrace(
                id = obj["id"]?.jsonPrimitive?.contentOrNull ?: "tc_$idx",
                name = name,
                argumentsJson = args,
                output = obj["preview"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                riskLevel = RiskLevel.MODERATE,
                status = ToolStatus.SUCCESS
            )
        }
    }

    private fun Request.Builder.withAuth(token: String): Request.Builder = apply {
        if (token.isNotBlank()) header("Authorization", "Bearer ${token.trim()}")
    }

    companion object {
        private val staticJson = Json { ignoreUnknownKeys = true }

        /** Parses one SSE frame emitted by upstream `POST /api/sessions/{id}/chat/stream`. */
        fun parseHermesStreamEvent(sseEvent: String, dataJson: String): HermesStreamEvent? {
            if (dataJson.isBlank() || dataJson == "[DONE]") return null
            val obj = runCatching { staticJson.parseToJsonElement(dataJson).jsonObject }.getOrNull()
                ?: return null
            val name = sseEvent.ifBlank { obj["event"]?.jsonPrimitive?.contentOrNull.orEmpty() }
            return when (name) {
                "run.started" -> HermesStreamEvent.RunStarted(
                    runId = obj["run_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
                )
                "assistant.delta" -> obj["delta"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotEmpty() }
                    ?.let { HermesStreamEvent.TextDelta(it) }
                "assistant.commentary" -> obj["text"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?.let { HermesStreamEvent.Commentary(it) }
                "tool.progress" -> {
                    val delta = obj["delta"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (delta.isNotEmpty()) HermesStreamEvent.ThinkingDelta(delta) else null
                }
                "tool.started" -> HermesStreamEvent.ToolStarted(
                    callId = obj["tool_call_id"]?.jsonPrimitive?.contentOrNull ?: UUID.randomUUID().toString(),
                    toolName = obj["tool_name"]?.jsonPrimitive?.contentOrNull
                        ?: obj["tool"]?.jsonPrimitive?.contentOrNull
                        ?: "tool",
                    preview = obj["preview"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    argsJson = obj["args"]?.toString() ?: "{}"
                )
                "tool.completed", "tool.failed" -> HermesStreamEvent.ToolFinished(
                    callId = obj["tool_call_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    toolName = obj["tool_name"]?.jsonPrimitive?.contentOrNull
                        ?: obj["tool"]?.jsonPrimitive?.contentOrNull
                        ?: "tool",
                    preview = obj["preview"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    failed = name == "tool.failed" ||
                        (obj["error"]?.jsonPrimitive?.contentOrNull?.equals("true", ignoreCase = true) == true)
                )
                "approval.request" -> HermesStreamEvent.ApprovalNeeded(
                    runId = obj["run_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    requestId = obj["request_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    command = obj["command"]?.jsonPrimitive?.contentOrNull
                        ?: obj["description"]?.jsonPrimitive?.contentOrNull
                        ?: "Perintah berisiko",
                    description = obj["description"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    choices = runCatching {
                        obj["choices"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }
                    }.getOrNull()?.takeIf { it.isNotEmpty() } ?: listOf("once", "deny")
                )
                "assistant.completed" -> HermesStreamEvent.AssistantCompleted(
                    content = obj["content"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    model = runCatching {
                        obj["runtime"]?.jsonObject?.get("model")?.jsonPrimitive?.contentOrNull
                    }.getOrNull().orEmpty()
                )
                "run.completed", "run.failed", "run.cancelled" -> HermesStreamEvent.RunTerminal(
                    status = name.removePrefix("run."),
                    error = obj["error"]?.jsonPrimitive?.contentOrNull
                )
                "error" -> HermesStreamEvent.RunTerminal(
                    status = "failed",
                    error = obj["message"]?.jsonPrimitive?.contentOrNull ?: "Gateway error"
                )
                else -> null
            }
        }
    }
}
