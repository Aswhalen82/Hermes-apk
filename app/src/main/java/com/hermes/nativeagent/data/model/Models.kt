package com.hermes.nativeagent.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class ApiDialect {
    OPENAI_COMPATIBLE,
    ANTHROPIC_MESSAGES
}

@Serializable
enum class ApprovalPolicy(val label: String, val description: String) {
    ASK_ALL("Tanya semua", "Selalu minta izin sebelum menulis file, shell, atau akses sensitif"),
    AUTO_SAFE("Otomatis aman", "Alat baca/memori/search jalan otomatis; shell, tulis, & root tetap minta izin"),
    FULL_AUTO("Otomatis penuh", "Semua alat non-root jalan otomatis; root (su) tetap minta izin")
}

@Serializable
enum class RiskLevel(val label: String) {
    SAFE("Aman"),
    MODERATE("Sedang"),
    DANGEROUS("Berisiko")
}

@Serializable
enum class AgentMode(val label: String) {
    LOCAL_AGENT("On-Device Agent"),
    REMOTE_GATEWAY("Remote Hermes Gateway")
}

@Serializable
enum class ThemeMode(val label: String) {
    DARK("OLED Gelap"),
    LIGHT("Terang"),
    SYSTEM("Ikuti Sistem")
}

@Serializable
data class ProviderConfig(
    val id: String,
    val name: String,
    val dialect: ApiDialect = ApiDialect.OPENAI_COMPATIBLE,
    val baseUrl: String,
    val model: String,
    val apiKeyRef: String = "",
    val priority: Int = 0,
    val enabled: Boolean = true,
    val supportsTools: Boolean = true,
    val isPreset: Boolean = false
)

@Serializable
data class ProviderPreset(
    val id: String,
    val name: String,
    val dialect: ApiDialect,
    val baseUrl: String,
    val defaultModel: String,
    val keyHint: String
)

object ProviderPresets {
    val all = listOf(
        ProviderPreset(
            id = "openrouter",
            name = "OpenRouter",
            dialect = ApiDialect.OPENAI_COMPATIBLE,
            baseUrl = "https://openrouter.ai/api/v1",
            defaultModel = "nousresearch/hermes-4-70b",
            keyHint = "sk-or-v1-..."
        ),
        ProviderPreset(
            id = "nous",
            name = "Nous Portal",
            dialect = ApiDialect.OPENAI_COMPATIBLE,
            baseUrl = "https://inference-api.nousresearch.com/v1",
            defaultModel = "Hermes-4-70B",
            keyHint = "Nous API Key"
        ),
        ProviderPreset(
            id = "openai",
            name = "OpenAI",
            dialect = ApiDialect.OPENAI_COMPATIBLE,
            baseUrl = "https://api.openai.com/v1",
            defaultModel = "gpt-4.1-mini",
            keyHint = "sk-..."
        ),
        ProviderPreset(
            id = "anthropic",
            name = "Anthropic (Claude)",
            dialect = ApiDialect.ANTHROPIC_MESSAGES,
            baseUrl = "https://api.anthropic.com/v1",
            defaultModel = "claude-sonnet-4-20250514",
            keyHint = "sk-ant-..."
        ),
        ProviderPreset(
            id = "gemini",
            name = "Google Gemini",
            dialect = ApiDialect.OPENAI_COMPATIBLE,
            baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
            defaultModel = "gemini-2.5-flash",
            keyHint = "AIza..."
        ),
        ProviderPreset(
            id = "mistral",
            name = "Mistral AI",
            dialect = ApiDialect.OPENAI_COMPATIBLE,
            baseUrl = "https://api.mistral.ai/v1",
            defaultModel = "mistral-small-latest",
            keyHint = "Mistral API Key"
        ),
        ProviderPreset(
            id = "groq",
            name = "Groq",
            dialect = ApiDialect.OPENAI_COMPATIBLE,
            baseUrl = "https://api.groq.com/openai/v1",
            defaultModel = "llama-3.3-70b-versatile",
            keyHint = "gsk_..."
        ),
        ProviderPreset(
            id = "deepseek",
            name = "DeepSeek",
            dialect = ApiDialect.OPENAI_COMPATIBLE,
            baseUrl = "https://api.deepseek.com/v1",
            defaultModel = "deepseek-chat",
            keyHint = "sk-..."
        ),
        ProviderPreset(
            id = "ollama",
            name = "Ollama / Local Server",
            dialect = ApiDialect.OPENAI_COMPATIBLE,
            baseUrl = "http://127.0.0.1:11434/v1",
            defaultModel = "qwen2.5:3b",
            keyHint = "Opsional (kosongkan jika lokal)"
        ),
        ProviderPreset(
            id = "custom",
            name = "Custom OpenAI-Compatible",
            dialect = ApiDialect.OPENAI_COMPATIBLE,
            baseUrl = "https://",
            defaultModel = "",
            keyHint = "API Key / Bearer Token"
        )
    )
}

@Serializable
data class ChatSession(
    val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val mode: AgentMode = AgentMode.LOCAL_AGENT
)

@Serializable
enum class MessageRole {
    USER,
    ASSISTANT,
    TOOL,
    SYSTEM
}

@Serializable
data class ToolTrace(
    val id: String,
    val name: String,
    val argumentsJson: String,
    val output: String = "",
    val riskLevel: RiskLevel = RiskLevel.SAFE,
    val status: ToolStatus = ToolStatus.RUNNING,
    val durationMs: Long = 0L,
    val diffPreview: String? = null
)

@Serializable
enum class ToolStatus {
    PENDING_APPROVAL,
    RUNNING,
    SUCCESS,
    ERROR,
    DENIED
}

@Serializable
data class UiMessage(
    val id: String,
    val sessionId: String,
    val role: MessageRole,
    val content: String,
    val reasoning: String = "",
    val toolTraces: List<ToolTrace> = emptyList(),
    val modelUsed: String = "",
    val createdAt: Long,
    val isStreaming: Boolean = false
)

data class ApprovalRequest(
    val id: String,
    val toolName: String,
    val summary: String,
    val argumentsJson: String,
    val riskLevel: RiskLevel
)

@Serializable
data class MemoryDocument(
    val fileName: String,
    val title: String,
    val content: String,
    val updatedAt: Long
)

@Serializable
data class SkillDoc(
    val slug: String,
    val name: String,
    val description: String,
    val tags: List<String> = emptyList(),
    val body: String,
    val updatedAt: Long,
    val isBuiltIn: Boolean = false
)

@Serializable
data class McpServerConfig(
    val id: String,
    val name: String,
    val url: String,
    val bearerTokenRef: String = "",
    val enabled: Boolean = true,
    val cachedToolCount: Int = 0
)

@Serializable
data class CronJob(
    val id: String,
    val title: String,
    val prompt: String,
    val intervalMinutes: Long,
    val enabled: Boolean = true,
    val lastRunAt: Long? = null,
    val lastStatus: String = "Belum pernah berjalan",
    val lastSummary: String = ""
)

@Serializable
data class AgentPersona(
    val id: String,
    val name: String,
    val subtitle: String,
    val systemInstruction: String,
    val accentHex: Long = 0xFF8585FF,
    val modelOverride: String = "",
    val approvalOverride: ApprovalPolicy? = null
)

object DefaultPersonas {
    val all = listOf(
        AgentPersona(
            id = "default",
            name = "Hermes",
            subtitle = "Asisten otonom seimbang",
            systemInstruction = "",
            accentHex = 0xFF8585FF
        ),
        AgentPersona(
            id = "coder",
            name = "Coder Linux",
            subtitle = "Fokus kode, shell & debugging",
            systemInstruction = "Fokus sebagai senior software engineer & sysadmin Linux. Berikan jawaban ringkas, kode lengkap siap pakai, dan verifikasi setiap perubahan.",
            accentHex = 0xFF00F279
        ),
        AgentPersona(
            id = "research",
            name = "Riset Cepat",
            subtitle = "Ringkasan padat & terstruktur",
            systemInstruction = "Fokus sebagai analis riset. Sajikan temuan inti dalam poin/tabel rapi, pisahkan fakta vs asumsi, dan hindari basa-basi.",
            accentHex = 0xFFF2C230
        )
    )
}

@Serializable
data class AppSettings(
    val agentMode: AgentMode = AgentMode.LOCAL_AGENT,
    val approvalPolicy: ApprovalPolicy = ApprovalPolicy.AUTO_SAFE,
    val enableRootShell: Boolean = false,
    val maxAgentSteps: Int = 12,
    val temperature: Double = 0.3,
    val autoTts: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val remoteGatewayUrl: String = "http://127.0.0.1:8642/v1",
    val remoteGatewayModel: String = "hermes-agent",
    val disabledTools: Set<String> = emptySet(),
    val onboardingDone: Boolean = false,
    val skinPreset: SkinPreset = SkinPreset.SLATE_TEAL,
    val accentSwatch: AccentSwatch = AccentSwatch.THEME,
    val autoCompress: Boolean = true,
    val executionProfile: com.hermes.nativeagent.core.env.ExecutionProfile =
        com.hermes.nativeagent.core.env.ExecutionProfile.NON_ROOT_SANDBOX,
    val chrootPath: String = "/data/local/ubuntu",
    val rootAlwaysConfirm: Boolean = true,
    val linuxRuntimeMode: com.hermes.nativeagent.core.linux.LinuxRuntimeMode =
        com.hermes.nativeagent.core.linux.LinuxRuntimeMode.PROOT,
    val linuxChrootPath: String = com.hermes.nativeagent.core.linux.UbuntuConstants.DEFAULT_CHROOT_PATH,
    val prootNoSeccomp: Boolean = false,
    val linuxAutostart: Boolean = false,
    val starredModels: Set<String> = emptySet(),
    val recentModels: List<String> = emptyList(),
    val activePersonaId: String = "default",
    val customPersonas: List<AgentPersona> = emptyList(),
    // Hermes Desktop Edition (v4.0.0)
    val reasoningEffort: ReasoningEffort = ReasoningEffort.OFF,
    val busySubmitMode: BusySubmitMode = BusySubmitMode.QUEUE,
    val sidebarDensity: SidebarDensity = SidebarDensity.CARDS,
    val showStatusBar: Boolean = false,
    val pinnedSessionIds: Set<String> = emptySet(),
    val sessionAgentMap: Map<String, String> = emptyMap(),
    val hiddenAgentIds: Set<String> = emptySet(),
    val defaultAgentId: String = "default",
    // Hermes Mobile Control Edition (v5.0.0)
    val useDynamicColor: Boolean = false,
    val contextWindowLimit: Int = 128_000,
    // Hermes Native v5.2.0 (Upgrade Resilience + dsh-go inspired UX)
    val collapseStepsWhenDone: Boolean = true,
    val chatFontSizeSp: Float = 14.5f,
    val replyStyle: AssistantReplyStyle = AssistantReplyStyle.PLAIN,
    val simpleMode: Boolean = false,
    val hideRecentsPreview: Boolean = false,
    val linuxHttpProxy: String = "",
    val lastSeenVersionCode: Int = 0
)

@Serializable
enum class AssistantReplyStyle(val label: String) {
    PLAIN("Polos"),
    CARD("Kartu"),
    SIDE_RULE("Garis Sisi")
}
