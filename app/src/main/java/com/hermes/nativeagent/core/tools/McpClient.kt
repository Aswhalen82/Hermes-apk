package com.hermes.nativeagent.core.tools

import com.hermes.nativeagent.data.model.McpServerConfig
import com.hermes.nativeagent.data.model.RiskLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.atomic.AtomicInteger

/**
 * Minimal JSON-RPC 2.0 Streamable HTTP MCP client supporting tools/list and tools/call.
 */
class McpClient(private val httpClient: OkHttpClient) {
    private val json = Json { ignoreUnknownKeys = true }
    private val reqId = AtomicInteger(1)

    suspend fun listTools(server: McpServerConfig, bearerToken: String): Result<List<AgentTool>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val res = rpcCall(server.url, bearerToken, "tools/list", buildJsonObject {})
                val arr = res["tools"]?.jsonArray ?: JsonArray(emptyList())
                val safePrefix = "mcp_${slug(server.name)}_"
                arr.mapNotNull { el ->
                    val obj = el as? JsonObject ?: return@mapNotNull null
                    val remoteName = obj["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                    val desc = obj["description"]?.jsonPrimitive?.contentOrNull ?: "MCP tool dari ${server.name}"
                    val schema = (obj["inputSchema"] as? JsonObject) ?: defaultEmptySchema()
                    RemoteMcpTool(
                        name = "$safePrefix$remoteName",
                        remoteName = remoteName,
                        serverName = server.name,
                        description = "[MCP:${server.name}] $desc",
                        parametersSchema = schema,
                        url = server.url,
                        bearerToken = bearerToken,
                        client = this@McpClient
                    )
                }
            }
        }

    internal suspend fun callTool(
        url: String,
        bearerToken: String,
        toolName: String,
        args: JsonObject
    ): ToolResult = withContext(Dispatchers.IO) {
        try {
            val params = buildJsonObject {
                put("name", toolName)
                put("arguments", args)
            }
            val result = rpcCall(url, bearerToken, "tools/call", params)
            val isError = result["isError"]?.jsonPrimitive?.contentOrNull == "true"
            val contentArr = result["content"]?.jsonArray
            val text = if (contentArr != null && contentArr.isNotEmpty()) {
                contentArr.mapNotNull { part ->
                    val obj = part as? JsonObject ?: return@mapNotNull null
                    obj["text"]?.jsonPrimitive?.contentOrNull ?: obj.toString()
                }.joinToString("\n")
            } else {
                result.toString()
            }
            ToolResult(output = text.take(MAX_OUTPUT_CHARS), isError = isError)
        } catch (e: Exception) {
            ToolResult("MCP error: ${e.message ?: e.javaClass.simpleName}", isError = true)
        }
    }

    private fun rpcCall(
        url: String,
        bearerToken: String,
        method: String,
        params: JsonObject
    ): JsonObject {
        val body = buildJsonObject {
            put("jsonrpc", "2.0")
            put("id", reqId.getAndIncrement())
            put("method", method)
            put("params", params)
        }
        val reqBuilder = Request.Builder()
            .url(url.trim())
            .header("Content-Type", "application/json")
            .header("Accept", "application/json, text/event-stream")
            .post(body.toString().toRequestBody(JSON_MEDIA))
        if (bearerToken.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer $bearerToken")
        }
        httpClient.newCall(reqBuilder.build()).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                throw IllegalStateException("HTTP ${res.code}: ${raw.take(240)}")
            }
            val jsonPayload = if (raw.trimStart().startsWith("data:") || raw.contains("\ndata:")) {
                raw.lines()
                    .filter { it.startsWith("data:") }
                    .map { it.removePrefix("data:").trim() }
                    .lastOrNull { it.startsWith("{") }
                    ?: throw IllegalStateException("Respons SSE MCP tidak valid")
            } else {
                raw
            }
            val root = json.parseToJsonElement(jsonPayload).jsonObject
            root["error"]?.let { err ->
                throw IllegalStateException(err.toString())
            }
            return root["result"]?.jsonObject ?: buildJsonObject {}
        }
    }

    private class RemoteMcpTool(
        override val name: String,
        private val remoteName: String,
        private val serverName: String,
        override val description: String,
        override val parametersSchema: JsonObject,
        private val url: String,
        private val bearerToken: String,
        private val client: McpClient
    ) : AgentTool {
        override val riskLevel: RiskLevel = RiskLevel.MODERATE

        override fun summarizeCall(args: JsonObject): String =
            "MCP $serverName → $remoteName"

        override suspend fun execute(args: JsonObject): ToolResult =
            client.callTool(url, bearerToken, remoteName, args)
    }

    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private const val MAX_OUTPUT_CHARS = 12_000

        fun prefixFor(serverName: String): String = "mcp_${slug(serverName)}_"

        private fun slug(name: String): String = name.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(20)
            .ifBlank { "server" }

        private fun defaultEmptySchema(): JsonObject = buildJsonObject {
            put("type", "object")
            put("properties", buildJsonObject {})
        }
    }
}
