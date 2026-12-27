package com.hermes.nativeagent.core.llm

import com.hermes.nativeagent.data.model.ApiDialect
import com.hermes.nativeagent.data.model.ProviderConfig
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

data class ActiveEndpoint(
    val config: ProviderConfig,
    val apiKey: String
)

/**
 * Routes requests across ranked providers with automatic failover when one provider errors.
 */
class ProviderRouter(
    private val endpointSupplier: () -> List<ActiveEndpoint>,
    private val httpClient: OkHttpClient = defaultHttpClient()
) {

    fun createClient(endpoint: ActiveEndpoint): LlmClient = when (endpoint.config.dialect) {
        ApiDialect.OPENAI_COMPATIBLE -> OpenAiCompatibleClient(
            httpClient = httpClient,
            baseUrl = endpoint.config.baseUrl,
            apiKey = endpoint.apiKey,
            model = endpoint.config.model,
            supportsTools = endpoint.config.supportsTools
        )
        ApiDialect.ANTHROPIC_MESSAGES -> AnthropicClient(
            httpClient = httpClient,
            baseUrl = endpoint.config.baseUrl,
            apiKey = endpoint.apiKey,
            model = endpoint.config.model,
            supportsTools = endpoint.config.supportsTools
        )
    }

    suspend fun streamWithFailover(
        request: LlmRequest,
        onProviderSelected: (ProviderConfig) -> Unit = {},
        onEvent: suspend (LlmEvent) -> Unit
    ): ProviderConfig {
        val candidates = endpointSupplier().filter { it.config.enabled && it.config.baseUrl.isNotBlank() && it.config.model.isNotBlank() }
        if (candidates.isEmpty()) {
            throw LlmApiException("Belum ada provider aktif. Tambahkan API key atau endpoint di Pengaturan.")
        }

        val errors = mutableListOf<String>()
        for (candidate in candidates) {
            onProviderSelected(candidate.config)
            var emittedAnything = false
            try {
                createClient(candidate).streamChat(request) { ev ->
                    if (ev is LlmEvent.TextDelta || ev is LlmEvent.ToolCallReady || ev is LlmEvent.ReasoningDelta) {
                        emittedAnything = true
                    }
                    onEvent(ev)
                }
                return candidate.config
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errors += "${candidate.config.name} (${candidate.config.model}): ${e.message}"
                // Don't switch mid-stream after partial content was already shown to the user.
                if (emittedAnything) {
                    throw LlmApiException(errors.last(), cause = e)
                }
            }
        }
        throw LlmApiException("Semua provider gagal:\n" + errors.joinToString("\n"))
    }

    suspend fun testConnection(endpoint: ActiveEndpoint): Result<String> = runCatching {
        val output = StringBuilder()
        var modelReply = endpoint.config.model
        createClient(endpoint).streamChat(
            LlmRequest(
                messages = listOf(LlmMessage(role = "user", content = "Reply with only: OK")),
                tools = emptyList(),
                temperature = 0.0,
                maxTokens = 16
            )
        ) { ev ->
            when (ev) {
                is LlmEvent.TextDelta -> output.append(ev.text)
                is LlmEvent.Done -> if (ev.model.isNotBlank()) modelReply = ev.model
                else -> {}
            }
        }
        "Terhubung ke $modelReply (${output.toString().trim().ifBlank { "OK" }})"
    }

    companion object {
        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
