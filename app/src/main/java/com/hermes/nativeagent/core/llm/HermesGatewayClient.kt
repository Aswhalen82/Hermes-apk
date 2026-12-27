package com.hermes.nativeagent.core.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

data class RemoteGatewayStatus(
    val healthy: Boolean,
    val summary: String,
    val skills: List<String> = emptyList(),
    val toolsets: List<String> = emptyList()
)

/**
 * Inspects a real upstream NousResearch/hermes-agent HTTP gateway (`/v1/health`, `/v1/skills`,
 * `/v1/toolsets`) so this APK integrates cleanly with a server, Termux, or PocketVPS chroot instance.
 */
class HermesGatewayClient(private val httpClient: OkHttpClient) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun probe(baseUrl: String, token: String): Result<RemoteGatewayStatus> =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = normalizeRootUrl(baseUrl)
                val healthBody = get(root + "/v1/health", token)
                val skills = runCatching { parseNames(get(root + "/v1/skills", token), "skills") }
                    .getOrDefault(emptyList())
                val toolsets = runCatching { parseNames(get(root + "/v1/toolsets", token), "toolsets") }
                    .getOrDefault(emptyList())

                val summary = if (skills.isNotEmpty() || toolsets.isNotEmpty()) {
                    "Terhubung • ${skills.size} skill, ${toolsets.size} toolset"
                } else {
                    "Terhubung • ${healthBody.take(80).ifBlank { "OK" }}"
                }
                RemoteGatewayStatus(
                    healthy = true,
                    summary = summary,
                    skills = skills,
                    toolsets = toolsets
                )
            }
        }

    private fun get(url: String, token: String): String {
        val builder = Request.Builder().url(url).get()
        if (token.isNotBlank()) builder.header("Authorization", "Bearer ${token.trim()}")
        httpClient.newCall(builder.build()).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw LlmApiException("HTTP ${res.code} dari $url", res.code)
            return raw
        }
    }

    internal fun parseNames(rawJson: String, field: String): List<String> {
        val el = json.parseToJsonElement(rawJson)
        val arr = when (el) {
            is JsonObject -> el[field]?.jsonArray ?: el["data"]?.jsonArray
            else -> runCatching { el.jsonArray }.getOrNull()
        } ?: return emptyList()

        return arr.mapNotNull { item ->
            when (item) {
                is JsonObject -> (item["name"] ?: item["id"] ?: item["slug"])?.jsonPrimitive?.contentOrNull
                else -> runCatching { item.jsonPrimitive.contentOrNull }.getOrNull()
            }
        }.filter { it.isNotBlank() }.distinct()
    }

    companion object {
        fun normalizeRootUrl(rawBaseUrl: String): String {
            var trimmed = rawBaseUrl.trim().trimEnd('/')
            trimmed = trimmed.removeSuffix("/chat/completions")
            trimmed = trimmed.removeSuffix("/v1")
            return trimmed.trimEnd('/')
        }
    }
}
