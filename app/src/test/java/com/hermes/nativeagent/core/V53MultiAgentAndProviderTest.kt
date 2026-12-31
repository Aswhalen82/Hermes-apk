package com.hermes.nativeagent.core

import com.hermes.nativeagent.core.linux.ExternalAgentCatalog
import com.hermes.nativeagent.core.linux.UbuntuConstants
import com.hermes.nativeagent.core.linux.UbuntuProviderConfigBuilder
import com.hermes.nativeagent.data.model.ApiDialect
import com.hermes.nativeagent.data.model.ProviderConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class V53MultiAgentAndProviderTest {

    @Test
    fun normalizeBaseUrlStripsEndpointSuffixesAndTrailingSlash() {
        assertEquals(
            "https://relay.example.com/v1",
            UbuntuProviderConfigBuilder.normalizeBaseUrl("https://relay.example.com/v1/chat/completions/")
        )
        assertEquals(
            "https://api.example.com/v1",
            UbuntuProviderConfigBuilder.normalizeBaseUrl("  https://api.example.com/v1/models  ")
        )
        assertEquals(
            "https://proxy.example.com/v1",
            UbuntuProviderConfigBuilder.normalizeBaseUrl("https://proxy.example.com/v1/messages")
        )
        assertEquals("", UbuntuProviderConfigBuilder.normalizeBaseUrl("   "))
    }

    @Test
    fun customOpenAiProviderMapsToCustomSlugWithFullEnvOverrides() {
        val provider = ProviderConfig(
            id = "custom-1",
            name = "My Proxy",
            dialect = ApiDialect.OPENAI_COMPATIBLE,
            baseUrl = "https://my-relay.example.org/v1/chat/completions",
            model = "deepseek-v3.2",
            apiKeyRef = "provider_key_custom-1"
        )
        val env = UbuntuProviderConfigBuilder.buildEnvOverrides(provider, "sk-test-12345678\n")
        assertEquals("custom", env[UbuntuProviderConfigBuilder.ENV_PROVIDER_SLUG])
        assertEquals("https://my-relay.example.org/v1", env[UbuntuProviderConfigBuilder.ENV_PROVIDER_BASE_URL])
        assertEquals("deepseek-v3.2", env[UbuntuProviderConfigBuilder.ENV_PROVIDER_MODEL])
        assertEquals("sk-test-12345678", env[UbuntuProviderConfigBuilder.ENV_PROVIDER_KEY])
        assertEquals("sk-test-12345678", env["OPENAI_API_KEY"])
        assertEquals("sk-test-12345678", env["CUSTOM_API_KEY"])
        assertEquals("https://my-relay.example.org/v1", env["OPENAI_BASE_URL"])
        assertEquals("https://my-relay.example.org/v1", env["OPENAI_API_BASE"])
    }

    @Test
    fun anthropicCustomProxyUsesAnthropicBaseUrlAndKey() {
        val provider = ProviderConfig(
            id = "anth-1",
            name = "Claude Proxy",
            dialect = ApiDialect.ANTHROPIC_MESSAGES,
            baseUrl = "https://claude-proxy.local:8443/v1/messages",
            model = "claude-sonnet-4-20250514"
        )
        val env = UbuntuProviderConfigBuilder.buildEnvOverrides(provider, "sk-ant-proxy-99999")
        assertEquals("custom", env[UbuntuProviderConfigBuilder.ENV_PROVIDER_SLUG])
        assertEquals("anthropic", env[UbuntuProviderConfigBuilder.ENV_PROVIDER_DIALECT])
        assertEquals("sk-ant-proxy-99999", env["ANTHROPIC_API_KEY"])
        assertEquals("https://claude-proxy.local:8443/v1", env["ANTHROPIC_BASE_URL"])
        assertNull(env["OPENAI_BASE_URL"])
    }

    @Test
    fun knownProvidersResolveOfficialSlugsAndEnvNames() {
        val openRouter = ProviderConfig("1", "OpenRouter", ApiDialect.OPENAI_COMPATIBLE, "https://openrouter.ai/api/v1", "nousresearch/hermes-4-70b")
        assertEquals("openrouter", UbuntuProviderConfigBuilder.resolveHermesProviderSlug(openRouter))
        assertEquals("OPENROUTER_API_KEY", UbuntuProviderConfigBuilder.resolveEnvKeyName(openRouter))

        val nous = ProviderConfig("2", "Nous", ApiDialect.OPENAI_COMPATIBLE, "https://inference-api.nousresearch.com/v1", "Hermes-4-70B")
        assertEquals("nous-api", UbuntuProviderConfigBuilder.resolveHermesProviderSlug(nous))
        assertEquals("NOUS_API_KEY", UbuntuProviderConfigBuilder.resolveEnvKeyName(nous))

        val gemini = ProviderConfig("3", "Gemini", ApiDialect.OPENAI_COMPATIBLE, "https://generativelanguage.googleapis.com/v1beta/openai", "gemini-2.5-flash")
        val geminiEnv = UbuntuProviderConfigBuilder.buildEnvOverrides(gemini, "AIzaSyTestKey12345")
        assertEquals("gemini", geminiEnv[UbuntuProviderConfigBuilder.ENV_PROVIDER_SLUG])
        assertEquals("AIzaSyTestKey12345", geminiEnv["GEMINI_API_KEY"])
        assertEquals("AIzaSyTestKey12345", geminiEnv["GOOGLE_API_KEY"])
    }

    @Test
    fun redactSecretsMasksAllConfiguredKeys() {
        val line = "Connecting with sk-alpha-123456 and server_token_987654"
        val redacted = UbuntuProviderConfigBuilder.redactSecrets(line, listOf("sk-alpha-123456", "server_token_987654"))
        assertFalse(redacted.contains("sk-alpha-123456"))
        assertFalse(redacted.contains("server_token_987654"))
        assertTrue(redacted.contains("••••••••"))
    }

    @Test
    fun externalAgentCatalogHasUniqueIdsBinariesAndVerifiedPackages() {
        val agents = ExternalAgentCatalog.all
        assertTrue(agents.size >= 6)
        assertEquals(agents.size, agents.map { it.id }.toSet().size)
        assertEquals(agents.size, agents.map { it.binaryName }.toSet().size)
        assertNotNull(ExternalAgentCatalog.findById("dsh"))
        assertNotNull(ExternalAgentCatalog.findById("opencode"))
        assertNotNull(ExternalAgentCatalog.findById("claude"))
        assertNotNull(ExternalAgentCatalog.findById("codex"))
        assertNotNull(ExternalAgentCatalog.findById("gemini"))
        assertNotNull(ExternalAgentCatalog.findById("aider"))
        assertEquals("http://127.0.0.1:3080", ExternalAgentCatalog.findById("dsh")?.webUiUrl)
        assertTrue(UbuntuConstants.SCRIPT_NAMES.contains("sync-provider.sh"))
        assertTrue(UbuntuConstants.SCRIPT_NAMES.contains("manage-agent.sh"))
    }

    @Test
    fun localWebUiAllowlistPermitsLoopbackAndBlocksExternalHosts() {
        assertTrue(ExternalAgentCatalog.isAllowedLocalWebUiUrl("http://127.0.0.1:3080"))
        assertTrue(ExternalAgentCatalog.isAllowedLocalWebUiUrl("http://127.0.0.1:9120"))
        assertTrue(ExternalAgentCatalog.isAllowedLocalWebUiUrl("http://localhost:8642/v1"))
        assertFalse(ExternalAgentCatalog.isAllowedLocalWebUiUrl("https://evil.example.com"))
        assertFalse(ExternalAgentCatalog.isAllowedLocalWebUiUrl("file:///etc/passwd"))
        assertFalse(ExternalAgentCatalog.isAllowedLocalWebUiUrl("javascript:alert(1)"))
    }

    @Test
    fun linuxScriptsExistInAssetsDirectory() {
        val baseDir = listOf(File("src/main/assets/linux"), File("app/src/main/assets/linux"))
            .firstOrNull { it.exists() }
            ?: error("assets/linux not found")
        UbuntuConstants.SCRIPT_NAMES.forEach { script ->
            val file = File(baseDir, script)
            assertTrue("Missing asset script: $script", file.exists())
            assertTrue("Empty asset script: $script", file.readText().isNotBlank())
        }
    }
}
