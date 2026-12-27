package com.hermes.nativeagent.core.llm

import com.hermes.nativeagent.data.model.ApiDialect
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelFetcherTest {

    @Test
    fun normalizesModelsUrlsAcrossProviderFormats() {
        assertEquals(
            "https://openrouter.ai/api/v1/models",
            ModelFetcher.normalizeModelsUrl("https://openrouter.ai/api/v1")
        )
        assertEquals(
            "https://api.openai.com/v1/models",
            ModelFetcher.normalizeModelsUrl("https://api.openai.com/v1/chat/completions")
        )
        assertEquals(
            "https://api.anthropic.com/v1/models",
            ModelFetcher.normalizeModelsUrl("https://api.anthropic.com/v1/messages")
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/openai/models",
            ModelFetcher.normalizeModelsUrl("https://generativelanguage.googleapis.com/v1beta/openai")
        )
        assertEquals(
            "http://127.0.0.1:11434/v1/models",
            ModelFetcher.normalizeModelsUrl("http://127.0.0.1:11434")
        )
    }

    @Test
    fun fetchesOpenAiCompatibleAndAnthropicModelsViaHttp() = runTest {
        val server = MockWebServer()
        server.start()
        try {
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody(
                        """
                        {
                          "data": [
                            {"id": "z-model", "owned_by": "nous", "context_length": 131072},
                            {"id": "a-model", "name": "Alpha Model", "context_length": 200000},
                            {"id": "a-model", "name": "Duplicate"}
                          ]
                        }
                        """.trimIndent()
                    )
            )
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody(
                        """
                        {
                          "data": [
                            {"id": "claude-sonnet-4-20250514", "display_name": "Claude Sonnet 4"}
                          ]
                        }
                        """.trimIndent()
                    )
            )

            val fetcher = ModelFetcher(OkHttpClient())

            val openAiRes = fetcher.fetchModels(
                dialect = ApiDialect.OPENAI_COMPATIBLE,
                baseUrl = server.url("/v1").toString(),
                apiKey = "sk-test"
            )
            assertTrue(openAiRes.isSuccess)
            val list = openAiRes.getOrThrow()
            assertEquals(2, list.size)
            assertEquals("a-model", list[0].id)
            assertEquals("Alpha Model", list[0].displayName)
            assertEquals("200k ctx", list[0].subtitle)
            assertEquals("z-model", list[1].id)
            val req1 = server.takeRequest()
            assertEquals("/v1/models", req1.path)
            assertEquals("Bearer sk-test", req1.getHeader("Authorization"))

            val anthRes = fetcher.fetchModels(
                dialect = ApiDialect.ANTHROPIC_MESSAGES,
                baseUrl = server.url("/v1").toString(),
                apiKey = "sk-ant-test"
            )
            assertTrue(anthRes.isSuccess)
            assertEquals("Claude Sonnet 4", anthRes.getOrThrow().single().displayName)
            val req2 = server.takeRequest()
            assertEquals("sk-ant-test", req2.getHeader("x-api-key"))
            assertEquals("2023-06-01", req2.getHeader("anthropic-version"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun parsesOllamaTagsFallbackShape() {
        val fetcher = ModelFetcher(OkHttpClient())
        val parsed = fetcher.parseModelsResponse(
            """{"models":[{"name":"qwen2.5:7b"},{"name":"llama3.2:3b"}]}"""
        )
        assertEquals(listOf("llama3.2:3b", "qwen2.5:7b"), parsed.map { it.id })
    }
}
