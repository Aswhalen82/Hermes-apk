package com.hermes.nativeagent.core.llm

import com.hermes.nativeagent.data.model.ApiDialect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

data class RemoteModelInfo(
    val id: String,
    val displayName: String = id,
    val contextLength: Int? = null,
    val subtitle: String = ""
)

/**
 * Fetches live model catalogs from OpenAI-compatible (`/v1/models`) and Anthropic (`/v1/models`)
 * endpoints, including OpenRouter, Nous Portal, OpenAI, Gemini, Mistral, Groq, DeepSeek, Ollama,
 * and self-hosted Hermes gateways.
 */
class ModelFetcher(private val httpClient: OkHttpClient) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchModels(
        dialect: ApiDialect,
        baseUrl: String,
        apiKey: String
    ): Result<List<RemoteModelInfo>> = withContext(Dispatchers.IO) {
        runCatching {
            val endpoint = normalizeModelsUrl(baseUrl)
            val reqBuilder = Request.Builder()
                .url(endpoint)
                .header("Accept", "application/json")
                .get()

            when (dialect) {
                ApiDialect.ANTHROPIC_MESSAGES -> {
                    if (apiKey.isNotBlank()) reqBuilder.header("x-api-key", apiKey.trim())
                    reqBuilder.header("anthropic-version", "2023-06-01")
                }
                ApiDialect.OPENAI_COMPATIBLE -> {
                    if (apiKey.isNotBlank()) reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")
                }
            }

            httpClient.newCall(reqBuilder.build()).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    throw LlmApiException(
                        "HTTP ${res.code} saat mengambil daftar model dari $endpoint: ${extractError(raw, res.message)}",
                        res.code
                    )
                }
                parseModelsResponse(raw)
            }
        }
    }

    internal fun parseModelsResponse(rawJson: String): List<RemoteModelInfo> {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val models = mutableListOf<RemoteModelInfo>()

        // Standard OpenAI / OpenRouter / Anthropic / Gemini-OAI shape: { "data": [ ... ] }
        val dataArr = root["data"]?.jsonArray
        if (dataArr != null) {
            dataArr.forEach { el ->
                val obj = el as? JsonObject ?: return@forEach
                val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (id.isEmpty()) return@forEach
                val name = obj["display_name"]?.jsonPrimitive?.contentOrNull
                    ?: obj["name"]?.jsonPrimitive?.contentOrNull
                    ?: id
                val ctx = obj["context_length"]?.jsonPrimitive?.intOrNull
                    ?: obj["top_provider"]?.jsonObject?.get("context_length")?.jsonPrimitive?.intOrNull
                val owner = obj["owned_by"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val subtitle = buildList {
                    ctx?.let { add(formatContext(it)) }
                    if (owner.isNotBlank() && !name.contains(owner, ignoreCase = true)) add(owner)
                }.joinToString(" • ")

                models += RemoteModelInfo(
                    id = id,
                    displayName = name,
                    contextLength = ctx,
                    subtitle = subtitle
                )
            }
        } else {
            // Native Ollama `/api/tags` fallback shape: { "models": [ { "name": "..." } ] }
            root["models"]?.jsonArray?.forEach { el ->
                val obj = el as? JsonObject ?: return@forEach
                val id = (obj["name"] ?: obj["model"])?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (id.isNotEmpty()) {
                    models += RemoteModelInfo(id = id, displayName = id)
                }
            }
        }

        return models
            .distinctBy { it.id }
            .sortedBy { it.id.lowercase() }
    }

    private fun extractError(body: String, fallback: String): String {
        val parsed = runCatching {
            val obj = json.parseToJsonElement(body) as? JsonObject
            val err = obj?.get("error")
            when (err) {
                is JsonObject -> (err["message"] as? JsonPrimitive)?.content
                is JsonPrimitive -> err.content
                else -> (obj?.get("message") as? JsonPrimitive)?.content
            }
        }.getOrNull()
        return parsed?.takeIf { it.isNotBlank() } ?: body.take(200).ifBlank { fallback }
    }

    companion object {
        fun normalizeModelsUrl(rawBaseUrl: String): String {
            val trimmed = rawBaseUrl.trim().trimEnd('/')
            return when {
                trimmed.endsWith("/chat/completions") ->
                    trimmed.removeSuffix("/chat/completions") + "/models"
                trimmed.endsWith("/messages") ->
                    trimmed.removeSuffix("/messages") + "/models"
                trimmed.endsWith("/models") -> trimmed
                trimmed.endsWith("/v1") || trimmed.endsWith("/openai") -> "$trimmed/models"
                else -> "$trimmed/v1/models"
            }
        }

        private fun formatContext(tokens: Int): String = when {
            tokens >= 1_000_000 -> "${tokens / 1_000_000}M ctx"
            tokens >= 1_000 -> "${tokens / 1_000}k ctx"
            else -> "$tokens ctx"
        }
    }
}
