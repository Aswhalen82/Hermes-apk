package com.hermes.nativeagent.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hermes.nativeagent.HermesApp
import com.hermes.nativeagent.core.agent.AgentRunCallbacks
import com.hermes.nativeagent.core.llm.ActiveEndpoint
import com.hermes.nativeagent.core.llm.RemoteModelInfo
import com.hermes.nativeagent.core.tools.ApprovalDecision
import com.hermes.nativeagent.core.tools.McpClient
import com.hermes.nativeagent.data.model.AgentMode
import com.hermes.nativeagent.data.model.ApiDialect
import com.hermes.nativeagent.data.model.AppSettings
import com.hermes.nativeagent.data.model.ApprovalPolicy
import com.hermes.nativeagent.data.model.ChatSession
import com.hermes.nativeagent.data.model.CronJob
import com.hermes.nativeagent.data.model.McpServerConfig
import com.hermes.nativeagent.data.model.MemoryDocument
import com.hermes.nativeagent.data.model.MessageRole
import com.hermes.nativeagent.data.model.ProviderConfig
import com.hermes.nativeagent.data.model.SkillDoc
import com.hermes.nativeagent.data.model.ThemeMode
import com.hermes.nativeagent.data.model.UiMessage
import com.hermes.nativeagent.data.prefs.SettingsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as HermesApp
    private val db = app.database
    private val vault = app.vault
    val settings: StateFlow<AppSettings> = app.settingsRepository.settings
    val pendingApproval = app.approvalGate.pendingRequest
    val pendingClarify = app.clarifyGate.pendingRequest
    val todosBySession = app.todoStore.todosBySession

    private val _sessions = MutableStateFlow<List<ChatSession>>(emptyList())
    val sessions: StateFlow<List<ChatSession>> = _sessions.asStateFlow()

    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    private val _messages = MutableStateFlow<List<UiMessage>>(emptyList())
    val messages: StateFlow<List<UiMessage>> = _messages.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _statusText = MutableStateFlow("Siap")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private val _providers = MutableStateFlow<List<ProviderConfig>>(emptyList())
    val providers: StateFlow<List<ProviderConfig>> = _providers.asStateFlow()

    private val _memoryDocs = MutableStateFlow<List<MemoryDocument>>(emptyList())
    val memoryDocs: StateFlow<List<MemoryDocument>> = _memoryDocs.asStateFlow()

    private val _skills = MutableStateFlow<List<SkillDoc>>(emptyList())
    val skills: StateFlow<List<SkillDoc>> = _skills.asStateFlow()

    private val _mcpServers = MutableStateFlow<List<McpServerConfig>>(emptyList())
    val mcpServers: StateFlow<List<McpServerConfig>> = _mcpServers.asStateFlow()

    private val _cronJobs = MutableStateFlow<List<CronJob>>(emptyList())
    val cronJobs: StateFlow<List<CronJob>> = _cronJobs.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _testingStatus = MutableStateFlow<String?>(null)
    val testingStatus: StateFlow<String?> = _testingStatus.asStateFlow()

    private val _fetchedModels = MutableStateFlow<List<RemoteModelInfo>>(emptyList())
    val fetchedModels: StateFlow<List<RemoteModelInfo>> = _fetchedModels.asStateFlow()

    private val _isFetchingModels = MutableStateFlow(false)
    val isFetchingModels: StateFlow<Boolean> = _isFetchingModels.asStateFlow()

    private val _fetchModelsError = MutableStateFlow<String?>(null)
    val fetchModelsError: StateFlow<String?> = _fetchModelsError.asStateFlow()

    private val _rootProbe = MutableStateFlow<com.hermes.nativeagent.core.env.RootProbeResult?>(null)
    val rootProbe: StateFlow<com.hermes.nativeagent.core.env.RootProbeResult?> = _rootProbe.asStateFlow()

    private val _isProbingRoot = MutableStateFlow(false)
    val isProbingRoot: StateFlow<Boolean> = _isProbingRoot.asStateFlow()

    private val _gatewayStatus = MutableStateFlow<String?>(null)
    val gatewayStatus: StateFlow<String?> = _gatewayStatus.asStateFlow()

    // --- Hermes Desktop v4.0 state ---
    val inboxEntries = app.inboxStore.entries

    private val _promptQueue = MutableStateFlow<List<com.hermes.nativeagent.data.model.QueuedPrompt>>(emptyList())
    val promptQueue: StateFlow<List<com.hermes.nativeagent.data.model.QueuedPrompt>> = _promptQueue.asStateFlow()

    private val _runStartedAtMs = MutableStateFlow(0L)
    val runStartedAtMs: StateFlow<Long> = _runStartedAtMs.asStateFlow()

    private val _streamedCharsCount = MutableStateFlow(0)
    val streamedCharsCount: StateFlow<Int> = _streamedCharsCount.asStateFlow()

    private val _activeTurnIsLocalSteerable = MutableStateFlow(false)
    val activeTurnIsLocalSteerable: StateFlow<Boolean> = _activeTurnIsLocalSteerable.asStateFlow()

    private val pendingSteerBuffer = java.util.concurrent.ConcurrentLinkedQueue<String>()

    private val _libraryItems = MutableStateFlow<List<com.hermes.nativeagent.data.model.LibraryItem>>(emptyList())
    val libraryItems: StateFlow<List<com.hermes.nativeagent.data.model.LibraryItem>> = _libraryItems.asStateFlow()

    private val _workspaceFiles = MutableStateFlow<List<java.io.File>>(emptyList())
    val workspaceFiles: StateFlow<List<java.io.File>> = _workspaceFiles.asStateFlow()

    private val _workspaceTermLogs = MutableStateFlow<List<String>>(emptyList())
    val workspaceTermLogs: StateFlow<List<String>> = _workspaceTermLogs.asStateFlow()

    private var activeRunJob: Job? = null

    @Volatile
    private var activeRemoteRunId: String? = null
    @Volatile
    private var pendingRemoteApproval: com.hermes.nativeagent.core.llm.HermesStreamEvent.ApprovalNeeded? = null
    private val remoteSessionMap = java.util.concurrent.ConcurrentHashMap<String, String>()

    val linuxState = app.ubuntuRuntimeManager.state
    val linuxLogs = app.ubuntuRuntimeManager.logs
    val externalAgents = app.ubuntuRuntimeManager.externalAgents

    private val _updateInfo = MutableStateFlow<com.hermes.nativeagent.core.update.ReleaseUpdateInfo?>(null)
    val updateInfo: StateFlow<com.hermes.nativeagent.core.update.ReleaseUpdateInfo?> = _updateInfo.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateError = MutableStateFlow<String?>(null)
    val updateError: StateFlow<String?> = _updateError.asStateFlow()

    val kanbanTasks = app.kanbanStore.tasks

    private val _hubSkills = MutableStateFlow(com.hermes.nativeagent.core.skills.OfficialSkillCatalog.featured)
    val hubSkills: StateFlow<List<com.hermes.nativeagent.data.model.OfficialSkillEntry>> = _hubSkills.asStateFlow()

    private val _isLoadingHub = MutableStateFlow(false)
    val isLoadingHub: StateFlow<Boolean> = _isLoadingHub.asStateFlow()

    private val _hubError = MutableStateFlow<String?>(null)
    val hubError: StateFlow<String?> = _hubError.asStateFlow()

    private val _installingSkillSlug = MutableStateFlow<String?>(null)
    val installingSkillSlug: StateFlow<String?> = _installingSkillSlug.asStateFlow()

    init {
        val initialSessions = runCatching { db.listSessions() }.getOrDefault(emptyList())
        _sessions.value = initialSessions
        _providers.value = runCatching { db.listProviders() }.getOrDefault(emptyList())
        _mcpServers.value = runCatching { db.listMcpServers() }.getOrDefault(emptyList())
        _cronJobs.value = runCatching { db.listCronJobs() }.getOrDefault(emptyList())

        val existing = initialSessions.firstOrNull()
        if (existing != null) {
            selectSession(existing.id)
        } else {
            runCatching { createNewSession() }
        }

        // Move disk walks, memory/skill scans, upgrade marker, and MCP sync off the main thread
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val prevCode = settings.value.lastSeenVersionCode
            val curCode = com.hermes.nativeagent.BuildConfig.VERSION_CODE
            if (prevCode != curCode) {
                if (prevCode in 1 until curCode) {
                    app.ubuntuRuntimeManager.appendLog("Upgrade aplikasi terdeteksi: code $prevCode → $curCode (v${com.hermes.nativeagent.BuildConfig.VERSION_NAME})")
                }
                runCatching { app.settingsRepository.update { it.copy(lastSeenVersionCode = curCode) } }
            }
            refreshAll()
            syncAllEnabledMcp(silent = true)
        }
    }

    fun refreshAll() {
        runCatching { _sessions.value = db.listSessions() }
        runCatching { _providers.value = db.listProviders() }
        runCatching { _memoryDocs.value = app.memoryManager.listDocuments() }
        runCatching { _skills.value = app.skillManager.listSkills() }
        runCatching { _mcpServers.value = db.listMcpServers() }
        runCatching { _cronJobs.value = db.listCronJobs() }
        runCatching { app.inboxStore.reload() }
        runCatching { refreshLibrary() }
        runCatching { refreshWorkspaceFiles() }
    }

    fun hasConfiguredBackend(): Boolean {
        val s = settings.value
        return if (s.agentMode == AgentMode.REMOTE_GATEWAY) {
            s.remoteGatewayUrl.isNotBlank()
        } else {
            _providers.value.any { it.enabled && it.baseUrl.isNotBlank() && it.model.isNotBlank() }
        }
    }

    fun getMaskedKeyStatus(provider: ProviderConfig): Boolean =
        provider.apiKeyRef.isNotBlank() && vault.hasSecret(provider.apiKeyRef)

    fun hasRemoteGatewayToken(): Boolean =
        vault.hasSecret(SettingsRepository.KEY_REMOTE_GATEWAY_TOKEN)

    fun createNewSession(title: String = "Obrolan Baru"): ChatSession {
        val now = System.currentTimeMillis()
        val session = ChatSession(
            id = UUID.randomUUID().toString(),
            title = title,
            createdAt = now,
            updatedAt = now,
            mode = settings.value.agentMode
        )
        db.upsertSession(session)
        _sessions.value = db.listSessions()
        _activeSessionId.value = session.id
        app.todoStore.activeSessionId = session.id
        _messages.value = emptyList()
        app.approvalGate.resetSessionOverrides()
        return session
    }

    private fun remoteSessionIdFor(localSessionId: String): String? =
        remoteSessionMap[localSessionId] ?: localSessionId.removePrefix("hermes_")
            .takeIf { localSessionId.startsWith("hermes_") }
            ?.also { remoteSessionMap[localSessionId] = it }

    fun selectSession(sessionId: String) {
        _activeSessionId.value = sessionId
        app.todoStore.activeSessionId = sessionId
        val localMsgs = runCatching { db.listMessages(sessionId) }.getOrDefault(emptyList())
        _messages.value = localMsgs

        val remoteId = remoteSessionIdFor(sessionId)
        if (remoteId != null && localMsgs.isEmpty() && settings.value.agentMode == AgentMode.REMOTE_GATEWAY) {
            val url = settings.value.remoteGatewayUrl
            val token = vault.getSecret(SettingsRepository.KEY_REMOTE_GATEWAY_TOKEN)
            viewModelScope.launch {
                app.hermesSessionApi.loadMessages(url, token, remoteId).onSuccess { remoteMsgs ->
                    if (remoteMsgs.isNotEmpty()) {
                        val mapped = remoteMsgs.map { it.copy(sessionId = sessionId) }
                        mapped.forEach { runCatching { db.upsertMessage(it) } }
                        if (_activeSessionId.value == sessionId) {
                            _messages.value = runCatching { db.listMessages(sessionId) }.getOrDefault(emptyList())
                        }
                    }
                }
            }
        }
    }

    fun renameSession(sessionId: String, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        db.renameSession(sessionId, clean)
        _sessions.value = db.listSessions()
        val remoteId = remoteSessionIdFor(sessionId)
        if (remoteId != null && settings.value.agentMode == AgentMode.REMOTE_GATEWAY) {
            val url = settings.value.remoteGatewayUrl
            val token = vault.getSecret(SettingsRepository.KEY_REMOTE_GATEWAY_TOKEN)
            viewModelScope.launch { app.hermesSessionApi.renameSession(url, token, remoteId, clean) }
        }
        showToast("Sesi diganti nama menjadi '$clean'.")
    }

    fun forkActiveSession() {
        val sid = _activeSessionId.value ?: return
        val remoteId = remoteSessionIdFor(sid)
        val forked = db.forkSession(sid, UUID.randomUUID().toString(), "") ?: return
        _sessions.value = db.listSessions()
        selectSession(forked.id)
        if (remoteId != null && settings.value.agentMode == AgentMode.REMOTE_GATEWAY) {
            val url = settings.value.remoteGatewayUrl
            val token = vault.getSecret(SettingsRepository.KEY_REMOTE_GATEWAY_TOKEN)
            viewModelScope.launch {
                app.hermesSessionApi.forkSession(url, token, remoteId).onSuccess { remoteFork ->
                    remoteSessionMap[forked.id] = remoteFork.id
                }
            }
        }
        showToast("Sesi di-fork ke '${forked.title}'.")
    }

    fun deleteSession(sessionId: String) {
        val remoteId = remoteSessionIdFor(sessionId)
        remoteSessionMap.remove(sessionId)
        db.deleteSession(sessionId)
        app.todoStore.clear(sessionId)
        val remaining = db.listSessions()
        _sessions.value = remaining
        if (_activeSessionId.value == sessionId) {
            if (remaining.isNotEmpty()) selectSession(remaining.first().id)
            else createNewSession()
        }
        if (remoteId != null && settings.value.agentMode == AgentMode.REMOTE_GATEWAY) {
            val url = settings.value.remoteGatewayUrl
            val token = vault.getSecret(SettingsRepository.KEY_REMOTE_GATEWAY_TOKEN)
            viewModelScope.launch { app.hermesSessionApi.deleteSession(url, token, remoteId) }
        }
    }

    fun answerClarify(reply: String) {
        app.clarifyGate.answer(reply)
    }

    fun clearActiveTodos() {
        val sid = _activeSessionId.value ?: return
        app.todoStore.clear(sid)
    }

    fun estimatedContextTokens(): Int =
        com.hermes.nativeagent.core.agent.ContextCompressor.estimateHistoryTokens(_messages.value)

    fun retryLastTurn(onSpeakReply: ((String) -> Unit)? = null) {
        if (_isRunning.value) return
        val list = _messages.value
        val lastUserIdx = list.indexOfLast { it.role == MessageRole.USER }
        if (lastUserIdx < 0) {
            showToast("Belum ada pesan untuk diulang.")
            return
        }
        val sid = _activeSessionId.value ?: return
        val lastUserText = list[lastUserIdx].content
        list.drop(lastUserIdx).forEach { db.deleteMessage(it.id) }
        _messages.value = list.take(lastUserIdx)
        sendMessage(lastUserText, onSpeakReply = onSpeakReply)
    }

    fun compressActiveSession() {
        if (_isRunning.value) return
        val sid = _activeSessionId.value ?: return
        val current = _messages.value
        val (older, recent) = com.hermes.nativeagent.core.agent.ContextCompressor.splitForCompression(current, keepRecent = 6)
        if (older.isEmpty()) {
            showToast("Riwayat masih singkat, belum perlu dikompresi.")
            return
        }
        _isRunning.value = true
        _statusText.value = "Mengompresi konteks..."
        viewModelScope.launch {
            val summary = try {
                val out = StringBuilder()
                app.providerRouter.streamWithFailover(
                    request = com.hermes.nativeagent.core.llm.LlmRequest(
                        messages = listOf(
                            com.hermes.nativeagent.core.llm.LlmMessage(
                                "user",
                                com.hermes.nativeagent.core.agent.ContextCompressor.buildSummaryPrompt(older)
                            )
                        ),
                        tools = emptyList(),
                        temperature = 0.2,
                        maxTokens = 700
                    )
                ) { ev ->
                    if (ev is com.hermes.nativeagent.core.llm.LlmEvent.TextDelta) out.append(ev.text)
                }
                out.toString().trim().ifBlank {
                    com.hermes.nativeagent.core.agent.ContextCompressor.buildLocalFallbackSummary(older)
                }
            } catch (_: Exception) {
                com.hermes.nativeagent.core.agent.ContextCompressor.buildLocalFallbackSummary(older)
            }

            val checkpoint = UiMessage(
                id = UUID.randomUUID().toString(),
                sessionId = sid,
                role = MessageRole.SYSTEM,
                content = summary,
                createdAt = System.currentTimeMillis()
            )
            older.forEach { db.deleteMessage(it.id) }
            db.upsertMessage(checkpoint)
            _messages.value = listOf(checkpoint) + recent
            _isRunning.value = false
            _statusText.value = "Siap"
            showToast("${older.size} pesan dikompresi menjadi checkpoint.")
        }
    }

    /** Returns true when a built-in slash command was handled locally without sending to LLM. */
    fun handleLocalSlashCommand(
        rawText: String,
        onOpenSessions: () -> Unit,
        onOpenModelSwitch: () -> Unit,
        onExportMarkdown: (String) -> Unit
    ): Boolean {
        val cmd = com.hermes.nativeagent.core.agent.SlashCommands.parseCommandName(rawText) ?: return false
        val args = com.hermes.nativeagent.core.agent.SlashCommands.parseCommandArgs(rawText)
        return when (cmd) {
            "new" -> {
                createNewSession(args.ifBlank { "Obrolan Baru" })
                true
            }
            "sessions" -> {
                onOpenSessions()
                true
            }
            "fork" -> {
                forkActiveSession()
                true
            }
            "rename" -> {
                val sid = _activeSessionId.value
                if (sid != null && args.isNotBlank()) renameSession(sid, args)
                else showToast("Pakai: /rename <judul baru>")
                true
            }
            "retry" -> {
                retryLastTurn()
                true
            }
            "compress" -> {
                compressActiveSession()
                true
            }
            "todo" -> {
                if (args.equals("clear", ignoreCase = true)) {
                    clearActiveTodos()
                    showToast("Rencana tugas dibersihkan.")
                } else {
                    val items = app.todoStore.list()
                    showToast(if (items.isEmpty()) "Belum ada rencana tugas aktif." else "${items.size} tugas dalam rencana aktif.")
                }
                true
            }
            "model" -> {
                onOpenModelSwitch()
                true
            }
            "skin" -> {
                val target = when (args.lowercase()) {
                    "nous", "dark" -> com.hermes.nativeagent.data.model.SkinPreset.NOUS_DARK
                    "oled", "noir" -> com.hermes.nativeagent.data.model.SkinPreset.NOIR_OLED
                    "catppuccin", "mocha" -> com.hermes.nativeagent.data.model.SkinPreset.CATPPUCCIN
                    "amber", "classic", "gold" -> com.hermes.nativeagent.data.model.SkinPreset.CLASSIC_AMBER
                    "light", "github" -> com.hermes.nativeagent.data.model.SkinPreset.GITHUB_LIGHT
                    else -> null
                }
                if (target != null) {
                    updateSkinPreset(target)
                    showToast("Skin diubah ke ${target.label}")
                } else {
                    showToast("Pilihan: /skin nous | oled | catppuccin | amber | light")
                }
                true
            }
            "accent" -> {
                val match = com.hermes.nativeagent.data.model.AccentSwatch.entries.firstOrNull {
                    it.id.equals(args, ignoreCase = true)
                }
                if (match != null) {
                    updateAccentSwatch(match)
                    showToast("Aksen diubah ke ${match.label}")
                } else {
                    showToast("Pilihan: nous, amber, green, cyan, violet, pink, red, orange, mono")
                }
                true
            }
            "export" -> {
                onExportMarkdown(exportActiveSessionMarkdown())
                showToast("Obrolan diekspor ke clipboard.")
                true
            }
            "help" -> {
                val sid = _activeSessionId.value ?: return true
                val helpMsg = UiMessage(
                    id = UUID.randomUUID().toString(),
                    sessionId = sid,
                    role = MessageRole.ASSISTANT,
                    content = buildString {
                        appendLine("### Perintah Cepat Hermes")
                        com.hermes.nativeagent.core.agent.SlashCommands.builtIns.forEach { spec ->
                            appendLine("- `${spec.usage}` — ${spec.description}")
                        }
                    },
                    modelUsed = "Hermes",
                    createdAt = System.currentTimeMillis()
                )
                db.upsertMessage(helpMsg)
                _messages.value = _messages.value + helpMsg
                true
            }
            else -> false
        }
    }

    fun sendMessage(
        rawText: String,
        images: List<com.hermes.nativeagent.core.llm.ImageAttachment> = emptyList(),
        onSpeakReply: ((String) -> Unit)? = null
    ) {
        val text = rawText.trim().ifBlank { if (images.isNotEmpty()) "Jelaskan gambar ini." else "" }
        if (text.isEmpty() || _isRunning.value) return

        val sid = _activeSessionId.value ?: createNewSession().id
        app.todoStore.activeSessionId = sid
        val currentSession = _sessions.value.firstOrNull { it.id == sid }
        val now = System.currentTimeMillis()

        // Auto-title new session from first user prompt
        if (currentSession != null && currentSession.title == "Obrolan Baru") {
            val niceTitle = text.removePrefix("/goal").trim().lineSequence().firstOrNull().orEmpty().take(42).ifBlank { "Obrolan Baru" }
            db.upsertSession(currentSession.copy(title = niceTitle, updatedAt = now))
            _sessions.value = db.listSessions()
        }

        // Expand "/goal" or "/slug" skill shortcut if matched
        val isGoalMode = text.startsWith("/goal ", ignoreCase = true)
        val effectivePrompt = when {
            isGoalMode -> buildString {
                appendLine("Mode Target Otonom: pecah target berikut memakai `todo_write`, eksekusi langkah demi langkah sampai tuntas, verifikasi hasil, lalu laporkan ringkasan padat.")
                appendLine("Target: ${text.substringAfter(" ").trim()}")
            }
            text.startsWith("/") -> {
                val cmd = text.removePrefix("/").substringBefore(" ").trim()
                val rest = text.substringAfter(" ", "").trim()
                val skill = app.skillManager.getSkill(cmd)
                if (skill != null) {
                    buildString {
                        appendLine("Gunakan skill `${skill.slug}` (${skill.name}):")
                        appendLine(skill.body)
                        if (rest.isNotBlank()) {
                            appendLine()
                            appendLine("Tugas pengguna: $rest")
                        }
                    }.trim()
                } else text
            }
            else -> text
        }

        val displayContent = if (images.isNotEmpty()) {
            val tags = images.joinToString(" ") { "📎 ${it.fileName}" }
            "$text\n\n$tags"
        } else text

        val userMsg = UiMessage(
            id = UUID.randomUUID().toString(),
            sessionId = sid,
            role = MessageRole.USER,
            content = displayContent,
            createdAt = now
        )
        db.upsertMessage(userMsg)
        val historyForEngine = _messages.value + userMsg.copy(content = effectivePrompt)
        _messages.value = _messages.value + userMsg

        val assistantId = UUID.randomUUID().toString()
        val placeholder = UiMessage(
            id = assistantId,
            sessionId = sid,
            role = MessageRole.ASSISTANT,
            content = "",
            createdAt = now + 1,
            isStreaming = true
        )
        _messages.value = _messages.value + placeholder
        _isRunning.value = true
        _runStartedAtMs.value = System.currentTimeMillis()
        _streamedCharsCount.value = 0
        _statusText.value = if (isGoalMode) "Merencanakan target..." else "Berpikir..."

        activeRunJob = viewModelScope.launch {
            var completedNormally = false
            try {
                val effectiveMaxSteps = if (isGoalMode) maxOf(settings.value.maxAgentSteps, 18) else settings.value.maxAgentSteps
                val sessionAgentId = settings.value.sessionAgentMap[sid] ?: settings.value.activePersonaId
                val activePersona = allPersonas().firstOrNull { it.id == sessionAgentId }
                val isRemote = settings.value.agentMode == AgentMode.REMOTE_GATEWAY
                val remoteUrl = settings.value.remoteGatewayUrl
                val remoteToken = vault.getSecret(SettingsRepository.KEY_REMOTE_GATEWAY_TOKEN)
                val useRealSessionApi = isRemote && app.hermesSessionApi.isSupported(remoteUrl, remoteToken)
                val effort = settings.value.reasoningEffort
                _activeTurnIsLocalSteerable.value = !useRealSessionApi

                val finalMsg = if (useRealSessionApi) {
                    runRealHermesGatewayTurn(
                        localSessionId = sid,
                        assistantMessageId = assistantId,
                        userPrompt = effectivePrompt,
                        baseUrl = remoteUrl,
                        token = remoteToken,
                        model = activePersona?.modelOverride?.takeIf { it.isNotBlank() } ?: settings.value.remoteGatewayModel,
                        systemMessage = activePersona?.systemInstruction.orEmpty(),
                        reasoningEffort = effort.wireValue
                    )
                } else {
                    app.agentEngine.runTurn(
                        sessionHistory = historyForEngine,
                        assistantMessageId = assistantId,
                        sessionId = sid,
                        maxSteps = effectiveMaxSteps,
                        temperature = settings.value.temperature,
                        remoteGatewayMode = isRemote,
                        activeTurnImages = images,
                        personaHint = activePersona?.systemInstruction.orEmpty(),
                        reasoningEffort = effort,
                        steerDrain = { drainSteerNotes() },
                        callbacks = AgentRunCallbacks(
                            onStatus = { status -> _statusText.value = status },
                            onAssistantUpdated = { updated ->
                                _streamedCharsCount.value = updated.content.length + updated.reasoning.length
                                _messages.value = _messages.value.map {
                                    if (it.id == assistantId) updated else it
                                }
                            }
                        )
                    )
                }
                completedNormally = true
                db.upsertMessage(finalMsg)
                db.listSessions().firstOrNull { it.id == sid }?.let {
                    db.upsertSession(it.copy(updatedAt = System.currentTimeMillis()))
                }
                _sessions.value = db.listSessions()
                _memoryDocs.value = app.memoryManager.listDocuments()
                _skills.value = app.skillManager.listSkills()
                _cronJobs.value = db.listCronJobs()
                refreshLibrary()

                if (!app.isAppInForeground) {
                    app.inboxStore.push(
                        kind = com.hermes.nativeagent.data.model.InboxKind.REPLY,
                        title = currentSession?.title ?: "Obrolan Hermes",
                        body = finalMsg.content.take(240),
                        sessionId = sid
                    )
                    com.hermes.nativeagent.core.notify.HermesNotificationHelper.showReplyReadyNotification(
                        context = app,
                        sessionTitle = currentSession?.title ?: "Obrolan Hermes",
                        replyPreview = finalMsg.content
                    )
                }

                if (settings.value.autoTts && onSpeakReply != null) {
                    onSpeakReply(finalMsg.content)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                _statusText.value = "Dihentikan"
                val existing = _messages.value.firstOrNull { it.id == assistantId }
                if (existing != null) {
                    val stopped = existing.copy(
                        content = existing.content.ifBlank { "_(Dihentikan oleh pengguna.)_" },
                        isStreaming = false
                    )
                    _messages.value = _messages.value.map { if (it.id == assistantId) stopped else it }
                    db.upsertMessage(stopped)
                }
            } catch (e: Exception) {
                val errText = "⚠️ ${e.message ?: "Terjadi kesalahan."}"
                val errMsg = UiMessage(
                    id = assistantId,
                    sessionId = sid,
                    role = MessageRole.ASSISTANT,
                    content = errText,
                    createdAt = System.currentTimeMillis(),
                    isStreaming = false
                )
                _messages.value = _messages.value.map { if (it.id == assistantId) errMsg else it }
                db.upsertMessage(errMsg)
                app.inboxStore.push(
                    kind = com.hermes.nativeagent.data.model.InboxKind.ERROR,
                    title = "Gagal di ${currentSession?.title ?: "Chat"}",
                    body = e.message ?: "Terjadi kesalahan.",
                    sessionId = sid
                )
                _statusText.value = "Gagal"
            } finally {
                activeRemoteRunId = null
                pendingRemoteApproval = null
                _activeTurnIsLocalSteerable.value = false
                pendingSteerBuffer.clear()
                _isRunning.value = false
                activeRunJob = null
                if (settings.value.autoCompress &&
                    com.hermes.nativeagent.core.agent.ContextCompressor.shouldCompress(_messages.value)
                ) {
                    compressActiveSession()
                } else if (completedNormally) {
                    dispatchNextQueuedIfAny(onSpeakReply)
                }
            }
        }
    }

    private suspend fun runRealHermesGatewayTurn(
        localSessionId: String,
        assistantMessageId: String,
        userPrompt: String,
        baseUrl: String,
        token: String,
        model: String,
        systemMessage: String,
        reasoningEffort: String? = null
    ): UiMessage {
        _statusText.value = "Menghubungkan ke sesi Hermes..."
        val remoteId = remoteSessionIdFor(localSessionId) ?: run {
            val created = app.hermesSessionApi.createSession(
                baseUrl = baseUrl,
                token = token,
                title = _sessions.value.firstOrNull { it.id == localSessionId }?.title,
                model = model.takeIf { it.isNotBlank() && it != "hermes-agent" }
            ).getOrThrow()
            remoteSessionMap[localSessionId] = created.id
            created.id
        }

        val contentBuf = StringBuilder()
        val reasoningBuf = StringBuilder()
        val traces = mutableListOf<com.hermes.nativeagent.data.model.ToolTrace>()
        var modelUsed = model.ifBlank { "hermes-agent" }

        fun publish(isStreaming: Boolean) {
            _streamedCharsCount.value = contentBuf.length + reasoningBuf.length
            val msg = UiMessage(
                id = assistantMessageId,
                sessionId = localSessionId,
                role = MessageRole.ASSISTANT,
                content = contentBuf.toString(),
                reasoning = reasoningBuf.toString(),
                toolTraces = traces.toList(),
                modelUsed = modelUsed,
                createdAt = System.currentTimeMillis(),
                isStreaming = isStreaming
            )
            _messages.value = _messages.value.map { if (it.id == assistantMessageId) msg else it }
        }

        val streamRes = app.hermesSessionApi.streamChat(
            baseUrl = baseUrl,
            token = token,
            sessionId = remoteId,
            userMessage = userPrompt,
            model = model,
            systemMessage = systemMessage,
            reasoningEffort = reasoningEffort
        ) { ev ->
            when (ev) {
                is com.hermes.nativeagent.core.llm.HermesStreamEvent.RunStarted -> {
                    activeRemoteRunId = ev.runId
                    _statusText.value = "Hermes bekerja..."
                }
                is com.hermes.nativeagent.core.llm.HermesStreamEvent.TextDelta -> {
                    contentBuf.append(ev.delta)
                    publish(isStreaming = true)
                }
                is com.hermes.nativeagent.core.llm.HermesStreamEvent.Commentary -> {
                    if (contentBuf.isNotEmpty()) contentBuf.append("\n\n")
                    contentBuf.append(ev.text)
                    publish(isStreaming = true)
                }
                is com.hermes.nativeagent.core.llm.HermesStreamEvent.ThinkingDelta -> {
                    reasoningBuf.append(ev.delta)
                    publish(isStreaming = true)
                }
                is com.hermes.nativeagent.core.llm.HermesStreamEvent.ToolStarted -> {
                    _statusText.value = "Menjalankan ${ev.toolName}..."
                    traces += com.hermes.nativeagent.data.model.ToolTrace(
                        id = ev.callId,
                        name = ev.toolName,
                        argumentsJson = ev.argsJson,
                        output = ev.preview,
                        riskLevel = com.hermes.nativeagent.data.model.RiskLevel.MODERATE,
                        status = com.hermes.nativeagent.data.model.ToolStatus.RUNNING
                    )
                    publish(isStreaming = true)
                }
                is com.hermes.nativeagent.core.llm.HermesStreamEvent.ToolFinished -> {
                    val idx = traces.indexOfLast {
                        (ev.callId.isNotBlank() && it.id == ev.callId) || it.name == ev.toolName
                    }
                    if (idx >= 0) {
                        traces[idx] = traces[idx].copy(
                            output = ev.preview.ifBlank { traces[idx].output },
                            status = if (ev.failed) com.hermes.nativeagent.data.model.ToolStatus.ERROR
                            else com.hermes.nativeagent.data.model.ToolStatus.SUCCESS
                        )
                    }
                    publish(isStreaming = true)
                }
                is com.hermes.nativeagent.core.llm.HermesStreamEvent.ApprovalNeeded -> {
                    pendingRemoteApproval = ev
                    _statusText.value = "Menunggu izin..."
                    val approved = app.approvalGate.requestApproval(
                        toolName = "hermes_gateway",
                        summary = ev.description.ifBlank { ev.command },
                        argumentsJson = ev.command,
                        riskLevel = com.hermes.nativeagent.data.model.RiskLevel.DANGEROUS,
                        isRootOnly = false
                    )
                    val choice = if (approved) "once" else "deny"
                    app.hermesSessionApi.resolveRunApproval(
                        baseUrl = baseUrl,
                        token = token,
                        runId = ev.runId.ifBlank { activeRemoteRunId.orEmpty() },
                        requestId = ev.requestId.ifBlank { null },
                        choice = choice
                    )
                    pendingRemoteApproval = null
                }
                is com.hermes.nativeagent.core.llm.HermesStreamEvent.AssistantCompleted -> {
                    if (ev.content.isNotBlank() && contentBuf.isEmpty()) contentBuf.append(ev.content)
                    if (ev.model.isNotBlank()) modelUsed = ev.model
                    publish(isStreaming = false)
                }
                is com.hermes.nativeagent.core.llm.HermesStreamEvent.RunTerminal -> {
                    if (ev.status == "failed" && !ev.error.isNullOrBlank() && contentBuf.isEmpty()) {
                        contentBuf.append("⚠️ ${ev.error}")
                    }
                }
            }
        }
        streamRes.getOrThrow()
        _statusText.value = "Siap"
        val finalMsg = UiMessage(
            id = assistantMessageId,
            sessionId = localSessionId,
            role = MessageRole.ASSISTANT,
            content = contentBuf.toString().ifBlank { "_(Tidak ada balasan teks.)_" },
            reasoning = reasoningBuf.toString(),
            toolTraces = traces.toList(),
            modelUsed = modelUsed,
            createdAt = System.currentTimeMillis(),
            isStreaming = false
        )
        _messages.value = _messages.value.map { if (it.id == assistantMessageId) finalMsg else it }
        return finalMsg
    }

    fun syncRemoteSessions() {
        if (settings.value.agentMode != AgentMode.REMOTE_GATEWAY) return
        val url = settings.value.remoteGatewayUrl
        val token = vault.getSecret(SettingsRepository.KEY_REMOTE_GATEWAY_TOKEN)
        viewModelScope.launch {
            app.hermesSessionApi.listSessions(url, token).onSuccess { remotes ->
                remotes.forEach { remote ->
                    val existingLocal = remoteSessionMap.entries.firstOrNull { it.value == remote.id }?.key
                    val localId = existingLocal ?: "hermes_${remote.id}".also {
                        remoteSessionMap[it] = remote.id
                    }
                    db.upsertSession(
                        ChatSession(
                            id = localId,
                            title = remote.title,
                            createdAt = remote.lastActiveMs.takeIf { it > 0 } ?: System.currentTimeMillis(),
                            updatedAt = remote.lastActiveMs.takeIf { it > 0 } ?: System.currentTimeMillis(),
                            mode = AgentMode.REMOTE_GATEWAY
                        )
                    )
                }
                _sessions.value = db.listSessions()
                showToast("Tersinkron ${remotes.size} sesi dari Hermes Gateway.")
            }
        }
    }

    fun stopGeneration() {
        val runId = activeRemoteRunId
        if (!runId.isNullOrBlank() && settings.value.agentMode == AgentMode.REMOTE_GATEWAY) {
            val url = settings.value.remoteGatewayUrl
            val token = vault.getSecret(SettingsRepository.KEY_REMOTE_GATEWAY_TOKEN)
            viewModelScope.launch { app.hermesSessionApi.stopRun(url, token, runId) }
        }
        app.approvalGate.cancelPending()
        app.clarifyGate.cancelPending()
        activeRunJob?.cancel()
    }

    fun resolveApproval(decision: ApprovalDecision) {
        app.approvalGate.resolve(decision)
    }

    // --- Providers ---

    fun saveProvider(
        existingId: String?,
        name: String,
        dialect: ApiDialect,
        baseUrl: String,
        model: String,
        apiKeyInput: String,
        supportsTools: Boolean,
        promotePrimary: Boolean = false
    ) {
        val id = existingId ?: UUID.randomUUID().toString()
        val keyRef = "provider_key_$id"
        if (apiKeyInput.isNotBlank()) {
            vault.putSecret(keyRef, apiKeyInput.trim())
        }
        val current = _providers.value
        val existing = current.firstOrNull { it.id == id }
        val normalizedUrl = com.hermes.nativeagent.core.linux.UbuntuProviderConfigBuilder.normalizeBaseUrl(baseUrl)
        val config = ProviderConfig(
            id = id,
            name = name.trim().ifBlank { "Provider" },
            dialect = dialect,
            baseUrl = normalizedUrl.ifBlank { baseUrl.trim() },
            model = model.trim(),
            apiKeyRef = if (apiKeyInput.isNotBlank() || existing?.apiKeyRef?.isNotBlank() == true) keyRef else "",
            priority = existing?.priority ?: current.size,
            enabled = existing?.enabled ?: true,
            supportsTools = supportsTools
        )
        db.upsertProvider(config)
        _providers.value = db.listProviders()
        if (promotePrimary || current.isEmpty()) {
            promoteProviderPrimary(config)
        } else if (linuxState.value.rootfsInstalled && config.priority == 0) {
            app.ubuntuRuntimeManager.syncProviderToUbuntu(silent = true)
        }
        val extra = if (linuxState.value.rootfsInstalled) " (disinkronkan ke Ubuntu)" else ""
        showToast("Provider '${config.name}' disimpan$extra.")
    }

    fun toggleProvider(provider: ProviderConfig) {
        db.upsertProvider(provider.copy(enabled = !provider.enabled))
        _providers.value = db.listProviders()
    }

    fun moveProviderPriority(provider: ProviderConfig, delta: Int) {
        val list = _providers.value.sortedBy { it.priority }.toMutableList()
        val idx = list.indexOfFirst { it.id == provider.id }
        val target = (idx + delta).coerceIn(0, list.lastIndex)
        if (idx < 0 || idx == target) return
        val item = list.removeAt(idx)
        list.add(target, item)
        list.forEachIndexed { i, p -> db.upsertProvider(p.copy(priority = i)) }
        _providers.value = db.listProviders()
    }

    fun deleteProvider(provider: ProviderConfig) {
        if (provider.apiKeyRef.isNotBlank()) vault.removeSecret(provider.apiKeyRef)
        db.deleteProvider(provider.id)
        _providers.value = db.listProviders()
    }

    fun testProvider(provider: ProviderConfig) {
        viewModelScope.launch {
            _testingStatus.value = "Menguji ${provider.name}..."
            val key = if (provider.apiKeyRef.isNotBlank()) vault.getSecret(provider.apiKeyRef) else ""
            val res = app.providerRouter.testConnection(ActiveEndpoint(provider, key))
            _testingStatus.value = res.fold(
                onSuccess = { "✓ $it" },
                onFailure = { "✗ ${it.message}" }
            )
        }
    }

    fun clearTestStatus() {
        _testingStatus.value = null
    }

    fun clearFetchedModels() {
        _fetchedModels.value = emptyList()
        _fetchModelsError.value = null
    }

    fun fetchModels(
        dialect: ApiDialect,
        baseUrl: String,
        apiKeyInput: String,
        existingApiKeyRef: String = ""
    ) {
        if (baseUrl.isBlank()) {
            _fetchModelsError.value = "Isi Base URL terlebih dahulu."
            return
        }
        viewModelScope.launch {
            _isFetchingModels.value = true
            _fetchModelsError.value = null
            val resolvedKey = apiKeyInput.trim().ifBlank {
                if (existingApiKeyRef.isNotBlank()) vault.getSecret(existingApiKeyRef) else ""
            }
            val result = app.modelFetcher.fetchModels(dialect, baseUrl, resolvedKey)
            result.onSuccess { list ->
                _fetchedModels.value = list
                if (list.isEmpty()) {
                    _fetchModelsError.value = "Endpoint merespons tapi daftar model kosong."
                }
            }.onFailure { err ->
                _fetchedModels.value = emptyList()
                _fetchModelsError.value = err.message ?: "Gagal mengambil daftar model."
            }
            _isFetchingModels.value = false
        }
    }

    fun fetchModelsForRemoteGateway(url: String, tokenInput: String) {
        fetchModels(
            dialect = ApiDialect.OPENAI_COMPATIBLE,
            baseUrl = url,
            apiKeyInput = tokenInput,
            existingApiKeyRef = SettingsRepository.KEY_REMOTE_GATEWAY_TOKEN
        )
    }

    fun updateProviderModel(provider: ProviderConfig, modelId: String) {
        val clean = modelId.trim()
        if (clean.isBlank()) return
        db.upsertProvider(provider.copy(model = clean))
        _providers.value = db.listProviders()
        if (linuxState.value.rootfsInstalled && provider.priority == 0) {
            app.ubuntuRuntimeManager.syncProviderToUbuntu(silent = true)
        }
        showToast("Model ${provider.name} diubah ke $clean")
    }

    fun promoteProviderPrimary(provider: ProviderConfig) {
        val ordered = _providers.value.sortedBy { it.priority }.toMutableList()
        if (ordered.removeAll { it.id == provider.id }) {
            ordered.add(0, provider.copy(enabled = true))
            ordered.forEachIndexed { idx, p -> db.upsertProvider(p.copy(priority = idx)) }
            _providers.value = db.listProviders()
            if (linuxState.value.rootfsInstalled) {
                app.ubuntuRuntimeManager.syncProviderToUbuntu(silent = true)
            }
            showToast("Provider aktif: ${provider.name}")
        }
    }

    fun activeDisplayModel(): Pair<String, String> {
        val s = settings.value
        if (s.agentMode == AgentMode.REMOTE_GATEWAY) {
            return "Remote Gateway" to s.remoteGatewayModel.ifBlank { "hermes-agent" }
        }
        val active = _providers.value.sortedBy { it.priority }.firstOrNull { it.enabled }
        return if (active != null) active.name to active.model else "Belum diatur" to "Pilih model"
    }

    // --- Memory & Skills ---

    fun saveMemory(fileName: String, content: String) {
        app.memoryManager.write(fileName, content)
        _memoryDocs.value = app.memoryManager.listDocuments()
        showToast("$fileName disimpan.")
    }

    fun saveSkill(name: String, description: String, tagsRaw: String, body: String) {
        val tags = tagsRaw.split(',').map { it.trim() }.filter { it.isNotBlank() }
        runCatching {
            app.skillManager.saveSkill(name, description, tags, body)
        }.onSuccess {
            _skills.value = app.skillManager.listSkills()
            showToast("Skill '${it.name}' disimpan.")
        }.onFailure {
            showToast("Gagal: ${it.message}")
        }
    }

    fun deleteSkill(slug: String) {
        app.skillManager.deleteSkill(slug)
        _skills.value = app.skillManager.listSkills()
    }

    // --- Tools & MCP ---

    fun listRegisteredTools() = app.toolRegistry.listAll()

    fun toggleTool(toolName: String) {
        app.settingsRepository.update { s ->
            val next = s.disabledTools.toMutableSet()
            if (!next.add(toolName)) next.remove(toolName)
            s.copy(disabledTools = next)
        }
    }

    fun addMcpServer(name: String, url: String, token: String) {
        val id = UUID.randomUUID().toString()
        val ref = if (token.isNotBlank()) "mcp_token_$id" else ""
        if (ref.isNotBlank()) vault.putSecret(ref, token.trim())
        val server = McpServerConfig(id = id, name = name.trim(), url = url.trim(), bearerTokenRef = ref, enabled = true)
        db.upsertMcpServer(server)
        _mcpServers.value = db.listMcpServers()
        viewModelScope.launch { syncMcpServer(server, silent = false) }
    }

    fun deleteMcpServer(server: McpServerConfig) {
        if (server.bearerTokenRef.isNotBlank()) vault.removeSecret(server.bearerTokenRef)
        app.toolRegistry.replaceMcpTools(McpClient.prefixFor(server.name), emptyList())
        db.deleteMcpServer(server.id)
        _mcpServers.value = db.listMcpServers()
    }

    fun syncMcpServer(server: McpServerConfig, silent: Boolean = false) {
        viewModelScope.launch {
            val token = if (server.bearerTokenRef.isNotBlank()) vault.getSecret(server.bearerTokenRef) else ""
            val result = app.mcpClient.listTools(server, token)
            result.onSuccess { tools ->
                app.toolRegistry.replaceMcpTools(McpClient.prefixFor(server.name), tools)
                db.upsertMcpServer(server.copy(cachedToolCount = tools.size))
                _mcpServers.value = db.listMcpServers()
                if (!silent) showToast("MCP '${server.name}': ${tools.size} tool dimuat.")
            }.onFailure { err ->
                if (!silent) showToast("Gagal sync MCP '${server.name}': ${err.message}")
            }
        }
    }

    private suspend fun syncAllEnabledMcp(silent: Boolean) {
        db.listMcpServers().filter { it.enabled }.forEach { server ->
            val token = if (server.bearerTokenRef.isNotBlank()) vault.getSecret(server.bearerTokenRef) else ""
            app.mcpClient.listTools(server, token).onSuccess { tools ->
                app.toolRegistry.replaceMcpTools(McpClient.prefixFor(server.name), tools)
                db.upsertMcpServer(server.copy(cachedToolCount = tools.size))
            }
        }
        _mcpServers.value = db.listMcpServers()
    }

    // --- Cron ---

    fun addCronJob(title: String, prompt: String, intervalMinutes: Long) {
        val job = CronJob(
            id = UUID.randomUUID().toString(),
            title = title.trim().ifBlank { "Tugas Hermes" },
            prompt = prompt.trim(),
            intervalMinutes = intervalMinutes.coerceAtLeast(15L),
            enabled = true
        )
        db.upsertCronJob(job)
        app.cronScheduler.schedule(job.id, job.intervalMinutes)
        _cronJobs.value = db.listCronJobs()
        showToast("Tugas terjadwal ditambahkan.")
    }

    fun toggleCronJob(job: CronJob) {
        val updated = job.copy(enabled = !job.enabled)
        db.upsertCronJob(updated)
        if (updated.enabled) app.cronScheduler.schedule(updated.id, updated.intervalMinutes)
        else app.cronScheduler.cancel(updated.id)
        _cronJobs.value = db.listCronJobs()
    }

    fun runCronNow(job: CronJob) {
        app.cronScheduler.runNow(job.id)
        showToast("Menjalankan '${job.title}' di background...")
    }

    fun deleteCronJob(job: CronJob) {
        app.cronScheduler.cancel(job.id)
        db.deleteCronJob(job.id)
        _cronJobs.value = db.listCronJobs()
    }

    // --- Settings ---

    fun updateMode(mode: AgentMode) = app.settingsRepository.update { it.copy(agentMode = mode) }
    fun updatePolicy(policy: ApprovalPolicy) = app.settingsRepository.update { it.copy(approvalPolicy = policy) }
    fun updateRootShell(enabled: Boolean) = app.settingsRepository.update {
        it.copy(
            enableRootShell = enabled,
            executionProfile = if (!enabled && it.executionProfile != com.hermes.nativeagent.core.env.ExecutionProfile.NON_ROOT_SANDBOX)
                com.hermes.nativeagent.core.env.ExecutionProfile.NON_ROOT_SANDBOX
            else it.executionProfile
        )
    }
    fun updateExecutionProfile(profile: com.hermes.nativeagent.core.env.ExecutionProfile) = app.settingsRepository.update {
        it.copy(
            executionProfile = profile,
            enableRootShell = profile != com.hermes.nativeagent.core.env.ExecutionProfile.NON_ROOT_SANDBOX
        )
    }
    fun updateChrootPath(path: String) = app.settingsRepository.update { it.copy(chrootPath = path.trim()) }
    fun updateRootAlwaysConfirm(always: Boolean) = app.settingsRepository.update { it.copy(rootAlwaysConfirm = always) }
    fun updateTheme(themeMode: ThemeMode) = app.settingsRepository.update { it.copy(themeMode = themeMode) }
    fun updateSkinPreset(preset: com.hermes.nativeagent.data.model.SkinPreset) = app.settingsRepository.update { it.copy(skinPreset = preset) }
    fun updateAccentSwatch(swatch: com.hermes.nativeagent.data.model.AccentSwatch) = app.settingsRepository.update { it.copy(accentSwatch = swatch) }
    fun updateAutoCompress(enabled: Boolean) = app.settingsRepository.update { it.copy(autoCompress = enabled) }
    fun updateAutoTts(enabled: Boolean) = app.settingsRepository.update { it.copy(autoTts = enabled) }
    fun updateMaxSteps(steps: Int) = app.settingsRepository.update { it.copy(maxAgentSteps = steps.coerceIn(2, 24)) }

    fun probeRootEnvironment() {
        viewModelScope.launch {
            _isProbingRoot.value = true
            _rootProbe.value = com.hermes.nativeagent.core.env.EnvironmentManager.probeEnvironment(
                settings.value.chrootPath
            )
            _isProbingRoot.value = false
        }
    }

    fun probeRemoteGateway(url: String, tokenInput: String) {
        viewModelScope.launch {
            _gatewayStatus.value = "Memeriksa gateway..."
            val token = tokenInput.trim().ifBlank { vault.getSecret(SettingsRepository.KEY_REMOTE_GATEWAY_TOKEN) }
            val res = app.gatewayClient.probe(url, token)
            _gatewayStatus.value = res.fold(
                onSuccess = { status ->
                    "✓ ${status.summary}" +
                        if (status.skills.isNotEmpty()) "\nSkill: ${status.skills.take(8).joinToString(", ")}" else ""
                },
                onFailure = { "✗ ${it.message}" }
            )
        }
    }

    fun installSkillFromUrl(rawUrl: String) {
        val url = rawUrl.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            showToast("URL skill harus diawali https:// atau http://")
            return
        }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val req = okhttp3.Request.Builder().url(url).get().build()
                com.hermes.nativeagent.core.llm.ProviderRouter.defaultHttpClient()
                    .newCall(req).execute().use { res ->
                        if (!res.isSuccessful) error("HTTP ${res.code}")
                        res.body?.string().orEmpty()
                    }
            }.onSuccess { raw ->
                val slugGuess = url.substringAfterLast('/').substringBeforeLast('.').ifBlank { "skill-hub" }
                val parsed = com.hermes.nativeagent.core.skills.SkillManager.parseSkillFile(
                    slug = slugGuess,
                    raw = raw,
                    updatedAt = System.currentTimeMillis()
                )
                app.skillManager.saveSkill(parsed.name, parsed.description, parsed.tags, parsed.body)
                _skills.value = app.skillManager.listSkills()
                showToast("Skill '${parsed.name}' berhasil dipasang.")
            }.onFailure { err ->
                showToast("Gagal memasang skill: ${err.message}")
            }
        }
    }

    fun updateRemoteGateway(url: String, model: String, tokenInput: String) {
        app.settingsRepository.update {
            it.copy(remoteGatewayUrl = url.trim(), remoteGatewayModel = model.trim().ifBlank { "hermes-agent" })
        }
        if (tokenInput.isNotBlank()) {
            vault.putSecret(SettingsRepository.KEY_REMOTE_GATEWAY_TOKEN, tokenInput.trim())
        }
        showToast("Konfigurasi Remote Gateway disimpan.")
    }

    fun exportActiveSessionMarkdown(): String {
        val sid = _activeSessionId.value ?: return ""
        val session = _sessions.value.firstOrNull { it.id == sid }
        return buildString {
            appendLine("# ${session?.title ?: "Obrolan Hermes"}")
            appendLine()
            _messages.value.forEach { msg ->
                val who = if (msg.role == MessageRole.USER) "Pengguna" else "Hermes (${msg.modelUsed})"
                appendLine("### $who")
                appendLine(msg.content)
                appendLine()
            }
        }
    }

    // --- Ubuntu Linux Runtime (v2.0.0) ---

    fun refreshLinuxStatus() = app.ubuntuRuntimeManager.refreshStatus()
    fun setLinuxRuntimeMode(mode: com.hermes.nativeagent.core.linux.LinuxRuntimeMode) =
        app.ubuntuRuntimeManager.setRuntimeMode(mode)
    fun setLinuxChrootPath(path: String) {
        app.ubuntuRuntimeManager.setChrootPath(path)
        showToast("Path chroot Ubuntu disimpan.")
    }
    fun setProotNoSeccomp(enabled: Boolean) = app.ubuntuRuntimeManager.setProotNoSeccomp(enabled)
    fun runLinuxFullSetup() = app.ubuntuRuntimeManager.runFullSetup()
    fun installLinuxRootfs() = app.ubuntuRuntimeManager.installRootfs()
    fun installLinuxDeps() = app.ubuntuRuntimeManager.installDependencies()
    fun installLinuxHermes() = app.ubuntuRuntimeManager.installHermes()
    fun updateLinuxHermes() = app.ubuntuRuntimeManager.updateHermes()
    fun startLinuxGateway() {
        runCatching { com.hermes.nativeagent.core.linux.HermesLinuxService.start(app) }
            .onFailure { app.ubuntuRuntimeManager.startGateway() }
    }
    fun stopLinuxGateway() {
        runCatching { com.hermes.nativeagent.core.linux.HermesLinuxService.stop(app) }
            .onFailure { app.ubuntuRuntimeManager.stopGateway() }
    }
    fun runLinuxShellCommand(cmd: String) = app.ubuntuRuntimeManager.runInteractiveCommand(cmd)
    fun probeLinuxGatewayHealth() = app.ubuntuRuntimeManager.probeGatewayHealthNow()
    fun clearLinuxLogs() = app.ubuntuRuntimeManager.clearLogs()
    fun cancelLinuxTask() = app.ubuntuRuntimeManager.cancelActiveTask()
    fun resetLinuxRootfs() = app.ubuntuRuntimeManager.resetRootfs()
    fun restartLinuxGateway() {
        app.ubuntuRuntimeManager.restartGateway()
        showToast("Memulai ulang Ubuntu Hermes Gateway...")
    }
    fun syncProviderToUbuntu(silent: Boolean = false) {
        app.ubuntuRuntimeManager.syncProviderToUbuntu(silent = silent) { _, msg ->
            if (!silent) showToast(msg)
        }
    }
    fun probeExternalAgents() = app.ubuntuRuntimeManager.probeExternalAgents()
    fun ensureNode22InUbuntu() = app.ubuntuRuntimeManager.ensureNode22()
    fun installExternalAgent(id: String) = app.ubuntuRuntimeManager.installOrUpdateAgent(id, isUpdate = false)
    fun updateExternalAgent(id: String) = app.ubuntuRuntimeManager.installOrUpdateAgent(id, isUpdate = true)
    fun uninstallExternalAgent(id: String) = app.ubuntuRuntimeManager.uninstallAgent(id)
    fun startDshWeb() = app.ubuntuRuntimeManager.startDshWeb()
    fun stopDshWeb() = app.ubuntuRuntimeManager.stopDshWeb()

    fun connectChatToUbuntuGateway() {
        val key = app.ubuntuRuntimeManager.ensureApiServerKey()
        vault.putSecret(SettingsRepository.KEY_REMOTE_GATEWAY_TOKEN, key)
        if (linuxState.value.rootfsInstalled) {
            app.ubuntuRuntimeManager.syncProviderToUbuntu(silent = true)
        }
        app.settingsRepository.update {
            it.copy(
                agentMode = AgentMode.REMOTE_GATEWAY,
                remoteGatewayUrl = com.hermes.nativeagent.core.linux.UbuntuConstants.GATEWAY_BASE_URL,
                remoteGatewayModel = "hermes-agent"
            )
        }
        showToast("Chat terhubung ke Ubuntu Hermes Gateway (127.0.0.1:8642)!")
    }

    // --- Personas, Starred Models & Updates (v2.1.0) ---

    fun allPersonas(): List<com.hermes.nativeagent.data.model.AgentPersona> =
        com.hermes.nativeagent.data.model.DefaultPersonas.all + settings.value.customPersonas

    fun setActivePersona(personaId: String) {
        app.settingsRepository.update { it.copy(activePersonaId = personaId) }
        val name = allPersonas().firstOrNull { it.id == personaId }?.name ?: "Hermes"
        showToast("Persona aktif: $name")
    }

    fun toggleStarredModel(modelId: String) {
        val clean = modelId.trim()
        if (clean.isEmpty()) return
        app.settingsRepository.update { s ->
            val next = s.starredModels.toMutableSet()
            if (!next.add(clean)) next.remove(clean)
            s.copy(starredModels = next)
        }
    }

    fun recordRecentModel(modelId: String) {
        val clean = modelId.trim()
        if (clean.isEmpty()) return
        app.settingsRepository.update { s ->
            val next = (listOf(clean) + s.recentModels.filterNot { it == clean }).take(6)
            s.copy(recentModels = next)
        }
    }

    fun updateLinuxAutostart(enabled: Boolean) {
        app.settingsRepository.update { it.copy(linuxAutostart = enabled) }
    }

    fun checkForAppUpdate() {
        if (_isCheckingUpdate.value) return
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            _updateError.value = null
            app.updateChecker.checkLatest(com.hermes.nativeagent.BuildConfig.VERSION_NAME)
                .onSuccess { info ->
                    _updateInfo.value = info
                    if (!info.hasUpdate) showToast("Sudah memakai versi terbaru (v${info.currentVersion}).")
                }
                .onFailure { err ->
                    _updateError.value = err.message ?: "Gagal memeriksa pembaruan."
                }
            _isCheckingUpdate.value = false
        }
    }

    fun exportFullBackupJson(): String {
        val json = Json { prettyPrint = true; encodeDefaults = true }
        val payload = buildJsonObject {
            put("app", "Hermes Native Android")
            put("version", "5.3.0")
            put("settings", json.encodeToString(settings.value))
            put("providers_count", _providers.value.size)
            put("memory_soul", app.memoryManager.read("SOUL.md"))
            put("memory_user", app.memoryManager.read("USER.md"))
            put("memory_notes", app.memoryManager.read("MEMORY.md"))
            put("skills", json.encodeToString(_skills.value))
            put("cron_jobs", json.encodeToString(_cronJobs.value))
            put("sessions", json.encodeToString(_sessions.value))
        }
        return payload.toString()
    }

    // --- Hermes Desktop v4.0 actions ---

    fun workspacePathDisplay(): String = app.workspaceDir.name.ifBlank { "workspace" }

    fun updateReasoningEffort(effort: com.hermes.nativeagent.data.model.ReasoningEffort) {
        app.settingsRepository.update { it.copy(reasoningEffort = effort) }
    }

    fun updateBusySubmitMode(mode: com.hermes.nativeagent.data.model.BusySubmitMode) {
        app.settingsRepository.update { it.copy(busySubmitMode = mode) }
    }

    fun updateSidebarDensity(density: com.hermes.nativeagent.data.model.SidebarDensity) {
        app.settingsRepository.update { it.copy(sidebarDensity = density) }
    }

    fun updateShowStatusBar(enabled: Boolean) {
        app.settingsRepository.update { it.copy(showStatusBar = enabled) }
    }

    fun updateApprovalPolicyQuick(policy: ApprovalPolicy) {
        app.settingsRepository.update { it.copy(approvalPolicy = policy) }
        showToast("Izin alat: ${policy.label}")
    }

    fun togglePinSession(sessionId: String) {
        app.settingsRepository.update { s ->
            val next = s.pinnedSessionIds.toMutableSet()
            val added = next.add(sessionId)
            if (!added) next.remove(sessionId)
            s.copy(pinnedSessionIds = next)
        }
    }

    fun agentIdForSession(sessionId: String): String =
        settings.value.sessionAgentMap[sessionId] ?: settings.value.defaultAgentId.ifBlank { "default" }

    fun assignSessionAgent(sessionId: String, agentId: String) {
        app.settingsRepository.update { s ->
            s.copy(sessionAgentMap = s.sessionAgentMap + (sessionId to agentId))
        }
    }

    fun createNewSessionForAgent(agentId: String, title: String = "Obrolan Baru"): ChatSession {
        val created = createNewSession(title)
        app.settingsRepository.update { s ->
            s.copy(
                activePersonaId = agentId,
                sessionAgentMap = s.sessionAgentMap + (created.id to agentId)
            )
        }
        return created
    }

    fun saveAgentProfile(profile: com.hermes.nativeagent.data.model.AgentPersona) {
        val isBuiltIn = com.hermes.nativeagent.data.model.DefaultPersonas.all.any { it.id == profile.id }
        val target = if (isBuiltIn) {
            profile.copy(id = "custom_${UUID.randomUUID().toString().take(8)}")
        } else profile
        app.settingsRepository.update { s ->
            val existing = s.customPersonas.filterNot { it.id == target.id }
            s.copy(customPersonas = existing + target)
        }
        showToast("Agent '${target.name}' disimpan.")
    }

    fun duplicateAgentProfile(source: com.hermes.nativeagent.data.model.AgentPersona) {
        val copy = source.copy(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = "${source.name} (Salinan)"
        )
        app.settingsRepository.update { s -> s.copy(customPersonas = s.customPersonas + copy) }
        showToast("Agent diduplikasi ke '${copy.name}'.")
    }

    fun deleteAgentProfile(id: String) {
        if (com.hermes.nativeagent.data.model.DefaultPersonas.all.any { it.id == id }) {
            showToast("Agent bawaan tidak dapat dihapus; gunakan Sembunyikan.")
            return
        }
        app.settingsRepository.update { s ->
            s.copy(
                customPersonas = s.customPersonas.filterNot { it.id == id },
                hiddenAgentIds = s.hiddenAgentIds - id,
                activePersonaId = if (s.activePersonaId == id) "default" else s.activePersonaId,
                defaultAgentId = if (s.defaultAgentId == id) "default" else s.defaultAgentId
            )
        }
        showToast("Agent dihapus.")
    }

    fun toggleHideAgent(id: String) {
        app.settingsRepository.update { s ->
            val next = s.hiddenAgentIds.toMutableSet()
            if (!next.add(id)) next.remove(id)
            s.copy(hiddenAgentIds = next)
        }
    }

    fun setDefaultAgent(id: String) {
        app.settingsRepository.update { it.copy(defaultAgentId = id, activePersonaId = id) }
        val name = allPersonas().firstOrNull { it.id == id }?.name ?: "Hermes"
        showToast("Agent default: $name")
    }

    // Queue / Steer / Interrupt engine
    fun enqueuePrompt(
        text: String,
        images: List<com.hermes.nativeagent.core.llm.ImageAttachment> = emptyList()
    ) {
        val clean = text.trim()
        if (clean.isEmpty() && images.isEmpty()) return
        val item = com.hermes.nativeagent.data.model.QueuedPrompt(
            id = UUID.randomUUID().toString(),
            text = clean,
            images = images
        )
        _promptQueue.value = _promptQueue.value + item
        showToast("Pesan ditambahkan ke antrean (${_promptQueue.value.size}).")
    }

    fun removeQueuedPrompt(id: String) {
        _promptQueue.value = _promptQueue.value.filterNot { it.id == id }
    }

    fun forceSendQueuedPrompt(id: String, onSpeakReply: ((String) -> Unit)? = null) {
        val item = _promptQueue.value.firstOrNull { it.id == id } ?: return
        _promptQueue.value = _promptQueue.value.filterNot { it.id == id }
        interruptAndSend(item.text, item.images, onSpeakReply)
    }

    fun submitSteer(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        pendingSteerBuffer.offer(clean)
        val sid = _activeSessionId.value
        if (sid != null) {
            val steerMsg = UiMessage(
                id = UUID.randomUUID().toString(),
                sessionId = sid,
                role = MessageRole.USER,
                content = "↪ Steer: $clean",
                createdAt = System.currentTimeMillis()
            )
            db.upsertMessage(steerMsg)
            _messages.value = _messages.value + steerMsg
        }
        showToast("Arahan baru disisipkan ke langkah berikutnya.")
    }

    fun interruptAndSend(
        text: String,
        images: List<com.hermes.nativeagent.core.llm.ImageAttachment> = emptyList(),
        onSpeakReply: ((String) -> Unit)? = null
    ) {
        val previousJob = activeRunJob
        stopGeneration()
        viewModelScope.launch {
            previousJob?.join()
            sendMessage(text, images = images, onSpeakReply = onSpeakReply)
        }
    }

    private fun drainSteerNotes(): List<String> {
        val out = mutableListOf<String>()
        while (true) {
            val item = pendingSteerBuffer.poll() ?: break
            out += item
        }
        return out
    }

    private fun dispatchNextQueuedIfAny(onSpeakReply: ((String) -> Unit)?) {
        val next = _promptQueue.value.firstOrNull() ?: return
        _promptQueue.value = _promptQueue.value.drop(1)
        viewModelScope.launch {
            sendMessage(next.text, images = next.images, onSpeakReply = onSpeakReply)
        }
    }

    // Inbox
    fun markInboxRead(id: String) = app.inboxStore.markRead(id)
    fun markAllInboxRead() = app.inboxStore.markAllRead()
    fun deleteInboxEntry(id: String) = app.inboxStore.delete(id)
    fun clearInbox() = app.inboxStore.clearAll()

    // Library & Search
    fun refreshLibrary() {
        val titles = _sessions.value.associate { it.id to it.title }
        val msgs = runCatching { db.listAllMessages(350) }.getOrDefault(emptyList())
        val fromChat = com.hermes.nativeagent.core.desktop.LibraryExtractor.extractFromMessages(msgs, titles)
        val fromWs = com.hermes.nativeagent.core.desktop.LibraryExtractor.extractFromWorkspace(app.workspaceDir)
        _libraryItems.value = (fromChat + fromWs).sortedByDescending { it.createdAt }
    }

    fun searchAllMessages(query: String, limit: Int = 12): List<Pair<String, UiMessage>> =
        runCatching { db.searchMessages(query, limit) }.getOrDefault(emptyList())

    // Right Workspace Pane: Files + Terminal
    fun refreshWorkspaceFiles() {
        val dir = app.workspaceDir
        if (!dir.exists()) {
            _workspaceFiles.value = emptyList()
            return
        }
        _workspaceFiles.value = dir.walkTopDown()
            .maxDepth(4)
            .filter { it.isFile && !it.name.startsWith(".") }
            .sortedByDescending { it.lastModified() }
            .take(80)
            .toList()
    }

    fun relativeWorkspacePath(file: java.io.File): String =
        runCatching { file.relativeTo(app.workspaceDir).path }.getOrDefault(file.name)

    fun readWorkspaceFile(file: java.io.File): String =
        runCatching {
            if (file.length() > 160_000L) "[File terlalu besar: ${file.length()} bytes]"
            else file.readText(Charsets.UTF_8)
        }.getOrDefault("[Gagal membaca file]")

    fun writeWorkspaceFile(relativePath: String, content: String): Boolean {
        val clean = relativePath.trim().removePrefix("/")
        if (clean.isEmpty() || clean.contains("..")) return false
        return runCatching {
            val target = java.io.File(app.workspaceDir, clean)
            target.parentFile?.mkdirs()
            target.writeText(content, Charsets.UTF_8)
            refreshWorkspaceFiles()
            refreshLibrary()
            showToast("File '$clean' disimpan.")
            true
        }.getOrDefault(false)
    }

    fun deleteWorkspaceFile(file: java.io.File) {
        runCatching {
            if (file.canonicalPath.startsWith(app.workspaceDir.canonicalPath)) {
                file.delete()
                refreshWorkspaceFiles()
                refreshLibrary()
                showToast("File '${file.name}' dihapus.")
            }
        }
    }

    fun runWorkspaceTerminalCommand(cmd: String) {
        val clean = cmd.trim()
        if (clean.isEmpty()) return
        if (linuxState.value.hermesInstalled) {
            _workspaceTermLogs.value = (_workspaceTermLogs.value + "$ [ubuntu] $clean").takeLast(80)
            runLinuxShellCommand(clean)
            return
        }
        _workspaceTermLogs.value = (_workspaceTermLogs.value + "$ $clean").takeLast(80)
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val out = runCatching {
                val proc = ProcessBuilder("/system/bin/sh", "-c", clean)
                    .directory(app.workspaceDir)
                    .redirectErrorStream(true)
                    .start()
                val text = proc.inputStream.bufferedReader().readText().trimEnd().take(4000)
                val code = proc.waitFor()
                if (text.isBlank()) "[exit $code]" else "$text\n[exit $code]"
            }.getOrElse { "Error: ${it.message}" }
            _workspaceTermLogs.value = (_workspaceTermLogs.value + out.lines()).takeLast(120)
            refreshWorkspaceFiles()
        }
    }

    fun clearWorkspaceTerminal() {
        _workspaceTermLogs.value = emptyList()
    }

    // --- Hermes Mobile Control Edition (v5.0.0) ---

    fun updateUseDynamicColor(enabled: Boolean) {
        app.settingsRepository.update { it.copy(useDynamicColor = enabled) }
    }

    fun updateContextWindowLimit(limit: Int) {
        app.settingsRepository.update { it.copy(contextWindowLimit = limit.coerceIn(4_000, 2_000_000)) }
    }

    fun updateCronJob(job: CronJob, title: String, prompt: String, intervalMinutes: Long) {
        val safeInterval = intervalMinutes.coerceAtLeast(15L)
        val updated = job.copy(
            title = title.trim().ifBlank { job.title },
            prompt = prompt.trim().ifBlank { job.prompt },
            intervalMinutes = safeInterval
        )
        db.upsertCronJob(updated)
        if (updated.enabled) app.cronScheduler.schedule(updated.id, safeInterval)
        _cronJobs.value = db.listCronJobs()
        showToast("Jadwal '${updated.title}' diperbarui.")
    }

    fun addKanbanTask(title: String, description: String, status: com.hermes.nativeagent.data.model.KanbanStatus = com.hermes.nativeagent.data.model.KanbanStatus.TODO) {
        app.kanbanStore.add(title, description, status, settings.value.defaultAgentId.ifBlank { "default" })
        showToast("Tugas Kanban ditambahkan.")
    }

    fun moveKanbanTask(id: String, status: com.hermes.nativeagent.data.model.KanbanStatus) {
        app.kanbanStore.move(id, status)
    }

    fun updateKanbanTask(task: com.hermes.nativeagent.data.model.KanbanTask) {
        app.kanbanStore.update(task)
        showToast("Tugas Kanban diperbarui.")
    }

    fun deleteKanbanTask(id: String) {
        app.kanbanStore.delete(id)
        showToast("Tugas Kanban dihapus.")
    }

    fun refreshOfficialSkillHub() {
        if (_isLoadingHub.value) return
        viewModelScope.launch {
            _isLoadingHub.value = true
            _hubError.value = null
            com.hermes.nativeagent.core.skills.OfficialSkillCatalog.fetchLiveIndex(app.sharedHttpClient)
                .onSuccess { list -> _hubSkills.value = list }
                .onFailure { err ->
                    _hubSkills.value = com.hermes.nativeagent.core.skills.OfficialSkillCatalog.featured
                    _hubError.value = "Menampilkan katalog bawaan (${err.message})"
                }
            _isLoadingHub.value = false
        }
    }

    fun installOfficialSkill(entry: com.hermes.nativeagent.data.model.OfficialSkillEntry) {
        if (_installingSkillSlug.value != null) return
        val url = com.hermes.nativeagent.core.skills.OfficialSkillCatalog.rawUrlFor(entry)
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            _installingSkillSlug.value = entry.slug
            val res = runCatching {
                val req = okhttp3.Request.Builder().url(url).get().build()
                app.sharedHttpClient.newCall(req).execute().use { r ->
                    if (!r.isSuccessful) error("HTTP ${r.code}")
                    r.body?.string().orEmpty()
                }
            }
            res.onSuccess { raw ->
                val parsed = com.hermes.nativeagent.core.skills.SkillManager.parseSkillFile(
                    slug = entry.slug,
                    raw = raw,
                    updatedAt = System.currentTimeMillis()
                )
                app.skillManager.saveSkill(
                    name = parsed.name.ifBlank { entry.name },
                    description = parsed.description.ifBlank { entry.description },
                    tags = (parsed.tags + entry.category).distinct(),
                    body = parsed.body.ifBlank { raw }
                )
                _skills.value = app.skillManager.listSkills()
                showToast("Skill '${entry.slug}' berhasil dipasang!")
            }.onFailure { err ->
                showToast("Gagal memasang '${entry.slug}': ${err.message}")
            }
            _installingSkillSlug.value = null
        }
    }

    fun listManagedProcesses(): List<com.hermes.nativeagent.core.tools.ManagedProcessInfo> =
        app.processRegistry.list()

    fun readManagedProcessLog(id: String): String =
        app.processRegistry.readLog(id).orEmpty()

    fun killManagedProcess(id: String) {
        app.processRegistry.kill(id)
        showToast("Proses $id dihentikan.")
    }

    data class AnalyticsSummary(
        val sessionCount: Int,
        val messageCount: Int,
        val estimatedTokens: Int,
        val toolCallCount: Int,
        val topModels: List<Pair<String, Int>>,
        val topTools: List<Pair<String, Int>>
    )

    fun computeAnalytics(): AnalyticsSummary {
        val allSessions = _sessions.value
        val allMsgs = runCatching { db.listAllMessages(1000) }.getOrDefault(emptyList())
        val estTokens = com.hermes.nativeagent.core.agent.ContextCompressor.estimateHistoryTokens(allMsgs)
        val toolCounts = mutableMapOf<String, Int>()
        val modelCounts = mutableMapOf<String, Int>()
        allMsgs.forEach { msg ->
            if (msg.modelUsed.isNotBlank()) {
                val m = msg.modelUsed.substringAfterLast('/')
                modelCounts[m] = (modelCounts[m] ?: 0) + 1
            }
            msg.toolTraces.forEach { t ->
                toolCounts[t.name] = (toolCounts[t.name] ?: 0) + 1
            }
        }
        return AnalyticsSummary(
            sessionCount = allSessions.size,
            messageCount = allMsgs.size,
            estimatedTokens = estTokens,
            toolCallCount = toolCounts.values.sum(),
            topModels = modelCounts.entries.sortedByDescending { it.value }.take(6).map { it.key to it.value },
            topTools = toolCounts.entries.sortedByDescending { it.value }.take(6).map { it.key to it.value }
        )
    }

    // --- Hermes Native v5.2.0 (dsh-go inspired UX & upgrade resilience) ---

    fun updateCollapseStepsWhenDone(enabled: Boolean) {
        app.settingsRepository.update { it.copy(collapseStepsWhenDone = enabled) }
    }

    fun updateChatFontSizeSp(sizeSp: Float) {
        app.settingsRepository.update { it.copy(chatFontSizeSp = sizeSp.coerceIn(11f, 22f)) }
    }

    fun updateReplyStyle(style: com.hermes.nativeagent.data.model.AssistantReplyStyle) {
        app.settingsRepository.update { it.copy(replyStyle = style) }
    }

    fun updateSimpleMode(enabled: Boolean) {
        app.settingsRepository.update { it.copy(simpleMode = enabled) }
    }

    fun updateHideRecentsPreview(enabled: Boolean) {
        app.settingsRepository.update { it.copy(hideRecentsPreview = enabled) }
    }

    fun updateLinuxHttpProxy(rawProxy: String): Boolean {
        val trimmed = rawProxy.trim()
        if (trimmed.isEmpty()) {
            app.settingsRepository.update { it.copy(linuxHttpProxy = "") }
            showToast("Proxy Ubuntu dinonaktifkan.")
            return true
        }
        val safe = com.hermes.nativeagent.core.linux.UbuntuRuntimeManager.sanitizeHttpProxy(trimmed)
        if (safe.isEmpty()) {
            showToast("Format proxy tidak valid (gunakan http://host:port tanpa kredensial).")
            return false
        }
        app.settingsRepository.update { it.copy(linuxHttpProxy = safe) }
        showToast("Proxy Ubuntu disimpan: $safe")
        return true
    }

    fun switchHostQuick(target: String) {
        when (target) {
            "LOCAL" -> {
                updateMode(AgentMode.LOCAL_AGENT)
                showToast("Beralih ke On-Device Engine.")
            }
            "UBUNTU" -> {
                connectChatToUbuntuGateway()
            }
            "REMOTE" -> {
                updateMode(AgentMode.REMOTE_GATEWAY)
                showToast("Beralih ke Remote Gateway (${settings.value.remoteGatewayUrl}).")
            }
        }
    }

    fun readLastCrashLog(): String? = app.readLastCrashLog()

    fun clearLastCrashLog() {
        app.clearLastCrashLog()
        showToast("Crash log dihapus.")
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun consumeToast() {
        _toastMessage.value = null
    }
}
