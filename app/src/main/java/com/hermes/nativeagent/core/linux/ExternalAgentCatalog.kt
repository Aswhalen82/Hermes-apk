package com.hermes.nativeagent.core.linux

/**
 * Verified catalog of upstream CLI & WebUI coding agents installable inside the embedded
 * Ubuntu 24.04 ARM64 runtime.
 */
data class ExternalAgentSpec(
    val id: String,
    val name: String,
    val shortCode: String,
    val badge: String,
    val description: String,
    val binaryName: String,
    val packageRef: String,
    val requiresNode: Boolean,
    val launchCommand: String,
    val webUiUrl: String? = null,
    val accentHex: Long,
    val docsUrl: String,
    val installNote: String = ""
)

data class ExternalAgentStatus(
    val id: String,
    val installed: Boolean = false,
    val version: String = "",
    val webRunning: Boolean = false,
    val busy: Boolean = false
)

object ExternalAgentCatalog {
    const val DSH_WEB_URL = "http://127.0.0.1:3080"
    const val DSH_WEB_PORT = 3080

    val all: List<ExternalAgentSpec> = listOf(
        ExternalAgentSpec(
            id = "dsh",
            name = "DeepSeek Harness",
            shortCode = "DS",
            badge = "Node 22 • Web UI :3080",
            description = "Agent modular plugin-first resmi DeepSeek dengan antarmuka web lokal di port 3080 dan terminal interaktif.",
            binaryName = "dsh",
            packageRef = "@deepseek-ai/dsh",
            requiresNode = true,
            launchCommand = "dsh web --no-open",
            webUiUrl = DSH_WEB_URL,
            accentHex = 0xFF4D6BFE,
            docsUrl = "https://github.com/deepseek-ai/deepseek-harness",
            installNote = "Jalankan `dsh web` untuk membuka UI lokal langsung di dalam aplikasi."
        ),
        ExternalAgentSpec(
            id = "opencode",
            name = "OpenCode v2",
            shortCode = "OC",
            badge = "Node 22 • Multi-Provider",
            description = "Coding agent terminal open-source (anomalyco/opencode) yang mendukung puluhan provider dan endpoint kustom.",
            binaryName = "opencode",
            packageRef = "@opencode/cli",
            requiresNode = true,
            launchCommand = "opencode",
            accentHex = 0xFF22C55E,
            docsUrl = "https://github.com/anomalyco/opencode",
            installNote = "Gunakan `/connect` di TUI OpenCode untuk memilih model atau pakai API yang tersinkron."
        ),
        ExternalAgentSpec(
            id = "claude",
            name = "Claude Code",
            shortCode = "CC",
            badge = "Node 22 • Anthropic",
            description = "CLI coding agent resmi dari Anthropic untuk refactoring, debugging, dan orkestrasi proyek di terminal Linux.",
            binaryName = "claude",
            packageRef = "@anthropic-ai/claude-code",
            requiresNode = true,
            launchCommand = "claude",
            accentHex = 0xFFD97757,
            docsUrl = "https://github.com/anthropics/claude-code",
            installNote = "Otomatis membaca `ANTHROPIC_API_KEY` dan `ANTHROPIC_BASE_URL` yang disinkronkan."
        ),
        ExternalAgentSpec(
            id = "codex",
            name = "OpenAI Codex CLI",
            shortCode = "CX",
            badge = "Node 22 • OpenAI",
            description = "Coding agent terminal resmi OpenAI dengan dukungan sandbox Linux dan provider OpenAI-compatible kustom.",
            binaryName = "codex",
            packageRef = "@openai/codex",
            requiresNode = true,
            launchCommand = "codex",
            accentHex = 0xFF10A37F,
            docsUrl = "https://github.com/openai/codex",
            installNote = "Otomatis membaca `OPENAI_API_KEY` dan `OPENAI_BASE_URL` dari `.env` Ubuntu."
        ),
        ExternalAgentSpec(
            id = "gemini",
            name = "Gemini CLI",
            shortCode = "GM",
            badge = "Node 22 • Google",
            description = "Agent terminal resmi Google Gemini untuk analisis repositori, shell automation, dan alur kerja multimoda.",
            binaryName = "gemini",
            packageRef = "@google/gemini-cli",
            requiresNode = true,
            launchCommand = "gemini",
            accentHex = 0xFF4285F4,
            docsUrl = "https://github.com/google-gemini/gemini-cli",
            installNote = "Otomatis membaca `GEMINI_API_KEY` / `GOOGLE_API_KEY` yang tersinkron."
        ),
        ExternalAgentSpec(
            id = "aider",
            name = "Aider",
            shortCode = "AD",
            badge = "Python uv • Git-Native",
            description = "Pair-programming AI di terminal dengan commit Git otomatis dan kompatibilitas penuh endpoint OpenAI kustom.",
            binaryName = "aider",
            packageRef = "aider-chat",
            requiresNode = false,
            launchCommand = "aider",
            accentHex = 0xFFF59E0B,
            docsUrl = "https://github.com/Aider-AI/aider",
            installNote = "Dipasang lewat `uv tool install --python python3.12 aider-chat` agar terisolasi rapi."
        )
    )

    fun findById(id: String): ExternalAgentSpec? = all.firstOrNull { it.id == id }

    fun isAllowedLocalWebUiUrl(rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        if (clean.isEmpty()) return false
        return runCatching {
            val uri = java.net.URI(clean)
            val scheme = uri.scheme?.lowercase()
            val host = uri.host?.lowercase()
            (scheme == "http" || scheme == "https") && (host == "127.0.0.1" || host == "localhost")
        }.getOrDefault(false)
    }
}
