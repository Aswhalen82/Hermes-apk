package com.hermes.nativeagent.core.linux

import com.hermes.nativeagent.data.model.ApiDialect
import com.hermes.nativeagent.data.model.ProviderConfig

/**
 * Pure, unit-testable builder translating an Android [ProviderConfig] + secret into
 * NousResearch/hermes-agent `.env` and `config.yaml` (`model:`) configuration,
 * while also populating standard env vars used by DSH, OpenCode, Claude Code,
 * Codex CLI, Gemini CLI, and Aider inside Ubuntu.
 */
object UbuntuProviderConfigBuilder {

    const val ENV_PROVIDER_SLUG = "HERMES_ANDROID_PROVIDER_SLUG"
    const val ENV_PROVIDER_MODEL = "HERMES_ANDROID_PROVIDER_MODEL"
    const val ENV_PROVIDER_BASE_URL = "HERMES_ANDROID_PROVIDER_BASE_URL"
    const val ENV_PROVIDER_KEY_NAME = "HERMES_ANDROID_PROVIDER_ENV"
    const val ENV_PROVIDER_KEY = "HERMES_ANDROID_PROVIDER_KEY"
    const val ENV_PROVIDER_DIALECT = "HERMES_ANDROID_PROVIDER_DIALECT"

    private val TRAILING_ENDPOINT_SUFFIXES = listOf(
        "/chat/completions",
        "/completions",
        "/messages",
        "/models"
    )

    fun normalizeBaseUrl(rawUrl: String): String {
        var clean = rawUrl.trim().trimEnd('/')
        if (clean.isEmpty()) return ""
        for (suffix in TRAILING_ENDPOINT_SUFFIXES) {
            if (clean.lowercase().endsWith(suffix)) {
                clean = clean.dropLast(suffix.length).trimEnd('/')
                break
            }
        }
        return clean
    }

    fun sanitizeEnvValue(raw: String): String =
        raw.replace("\r", "").replace("\n", "").trim()

    fun resolveHermesProviderSlug(provider: ProviderConfig): String {
        val url = normalizeBaseUrl(provider.baseUrl).lowercase()
        val name = provider.name.lowercase()
        return when {
            "openrouter.ai" in url -> "openrouter"
            "inference-api.nousresearch.com" in url -> "nous-api"
            "api.anthropic.com" in url -> "anthropic"
            "generativelanguage.googleapis.com" in url -> "gemini"
            "api.openai.com" in url -> "openai"
            "127.0.0.1:1234" in url || "localhost:1234" in url -> "lmstudio"
            "openrouter" in name && url.isEmpty() -> "openrouter"
            "nous" in name && url.isEmpty() -> "nous-api"
            provider.dialect == ApiDialect.ANTHROPIC_MESSAGES && url.isEmpty() -> "anthropic"
            else -> "custom"
        }
    }

    fun resolveEnvKeyName(provider: ProviderConfig): String {
        val url = normalizeBaseUrl(provider.baseUrl).lowercase()
        val name = provider.name.lowercase()
        return when {
            "openrouter.ai" in url || "openrouter" in name -> "OPENROUTER_API_KEY"
            "nousresearch.com" in url || "nous" in name -> "NOUS_API_KEY"
            "anthropic.com" in url || provider.dialect == ApiDialect.ANTHROPIC_MESSAGES -> "ANTHROPIC_API_KEY"
            "api.openai.com" in url -> "OPENAI_API_KEY"
            "generativelanguage.googleapis.com" in url || "gemini" in name -> "GEMINI_API_KEY"
            "groq.com" in url || "groq" in name -> "GROQ_API_KEY"
            "deepseek.com" in url || "deepseek" in name -> "DEEPSEEK_API_KEY"
            "mistral.ai" in url || "mistral" in name -> "MISTRAL_API_KEY"
            else -> "OPENAI_API_KEY"
        }
    }

    fun buildEnvOverrides(provider: ProviderConfig, rawApiKey: String): Map<String, String> {
        val slug = resolveHermesProviderSlug(provider)
        val envKeyName = resolveEnvKeyName(provider)
        val baseUrl = normalizeBaseUrl(provider.baseUrl)
        val model = sanitizeEnvValue(provider.model)
        val apiKey = sanitizeEnvValue(rawApiKey)
        val isAnthropic = provider.dialect == ApiDialect.ANTHROPIC_MESSAGES || "anthropic.com" in baseUrl.lowercase()

        return buildMap {
            put(ENV_PROVIDER_SLUG, slug)
            put(ENV_PROVIDER_KEY_NAME, envKeyName)
            put(ENV_PROVIDER_DIALECT, if (isAnthropic) "anthropic" else "openai")
            if (model.isNotEmpty()) put(ENV_PROVIDER_MODEL, model)
            if (baseUrl.isNotEmpty()) put(ENV_PROVIDER_BASE_URL, baseUrl)

            if (apiKey.isNotEmpty()) {
                put(ENV_PROVIDER_KEY, apiKey)
                put(envKeyName, apiKey)
                if (slug == "gemini") {
                    put("GOOGLE_API_KEY", apiKey)
                }
                if (slug == "custom" && !isAnthropic) {
                    put("OPENAI_API_KEY", apiKey)
                    put("CUSTOM_API_KEY", apiKey)
                }
                if (slug == "custom" && isAnthropic) {
                    put("ANTHROPIC_API_KEY", apiKey)
                }
            }

            if (baseUrl.isNotEmpty()) {
                if (isAnthropic) {
                    put("ANTHROPIC_BASE_URL", baseUrl)
                } else {
                    put("OPENAI_BASE_URL", baseUrl)
                    put("OPENAI_API_BASE", baseUrl)
                    if ("deepseek.com" in baseUrl.lowercase()) {
                        put("DEEPSEEK_BASE_URL", baseUrl)
                    }
                }
            }
        }
    }

    fun describeSyncTarget(provider: ProviderConfig): String {
        val slug = resolveHermesProviderSlug(provider)
        val base = normalizeBaseUrl(provider.baseUrl).ifBlank { "(default)" }
        val model = provider.model.trim().ifBlank { "(auto)" }
        return "$slug • $model @ $base"
    }

    fun redactSecrets(rawLine: String, secrets: Collection<String>): String {
        var out = rawLine
        secrets.forEach { secret ->
            val clean = sanitizeEnvValue(secret)
            if (clean.length >= 8 && clean in out) {
                out = out.replace(clean, "••••••••")
            }
        }
        return out
    }
}
