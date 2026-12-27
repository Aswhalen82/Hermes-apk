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

    private var activeRunJob: Job? = null

    init {
        refreshAll()
        val existing = _sessions.value.firstOrNull()
        if (existing != null) {
            selectSession(existing.id)
        } else {
            createNewSession()
        }
        // Re-sync enabled MCP servers silently on startup
        viewModelScope.launch { syncAllEnabledMcp(silent = true) }
    }

    fun refreshAll() {
        _sessions.value = db.listSessions()
        _providers.value = db.listProviders()
        _memoryDocs.value = app.memoryManager.listDocuments()
        _skills.value = app.skillManager.listSkills()
        _mcpServers.value = db.listMcpServers()
        _cronJobs.value = db.listCronJobs()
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
        _messages.value = emptyList()
        app.approvalGate.resetSessionOverrides()
        return session
    }

    fun selectSession(sessionId: String) {
        _activeSessionId.value = sessionId
        _messages.value = db.listMessages(sessionId)
    }

    fun deleteSession(sessionId: String) {
        db.deleteSession(sessionId)
        val remaining = db.listSessions()
        _sessions.value = remaining
        if (_activeSessionId.value == sessionId) {
            if (remaining.isNotEmpty()) selectSession(remaining.first().id)
            else createNewSession()
        }
    }

    fun sendMessage(rawText: String, onSpeakReply: ((String) -> Unit)? = null) {
        val text = rawText.trim()
        if (text.isEmpty() || _isRunning.value) return

        val sid = _activeSessionId.value ?: createNewSession().id
        val currentSession = _sessions.value.firstOrNull { it.id == sid }
        val now = System.currentTimeMillis()

        // Auto-title new session from first user prompt
        if (currentSession != null && currentSession.title == "Obrolan Baru") {
            val niceTitle = text.lineSequence().firstOrNull().orEmpty().take(42).ifBlank { "Obrolan Baru" }
            db.upsertSession(currentSession.copy(title = niceTitle, updatedAt = now))
            _sessions.value = db.listSessions()
        }

        // Expand "/slug" skill shortcut if matched
        val effectivePrompt = if (text.startsWith("/")) {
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
        } else text

        val userMsg = UiMessage(
            id = UUID.randomUUID().toString(),
            sessionId = sid,
            role = MessageRole.USER,
            content = text,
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
        _statusText.value = "Berpikir..."

        activeRunJob = viewModelScope.launch {
            try {
                val finalMsg = app.agentEngine.runTurn(
                    sessionHistory = historyForEngine,
                    assistantMessageId = assistantId,
                    sessionId = sid,
                    maxSteps = settings.value.maxAgentSteps,
                    temperature = settings.value.temperature,
                    remoteGatewayMode = settings.value.agentMode == AgentMode.REMOTE_GATEWAY,
                    callbacks = AgentRunCallbacks(
                        onStatus = { status -> _statusText.value = status },
                        onAssistantUpdated = { updated ->
                            _messages.value = _messages.value.map {
                                if (it.id == assistantId) updated else it
                            }
                        }
                    )
                )
                db.upsertMessage(finalMsg)
                db.listSessions().firstOrNull { it.id == sid }?.let {
                    db.upsertSession(it.copy(updatedAt = System.currentTimeMillis()))
                }
                _sessions.value = db.listSessions()
                _memoryDocs.value = app.memoryManager.listDocuments()
                _skills.value = app.skillManager.listSkills()
                _cronJobs.value = db.listCronJobs()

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
                _statusText.value = "Gagal"
            } finally {
                _isRunning.value = false
                activeRunJob = null
            }
        }
    }

    fun stopGeneration() {
        app.approvalGate.cancelPending()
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
        supportsTools: Boolean
    ) {
        val id = existingId ?: UUID.randomUUID().toString()
        val keyRef = "provider_key_$id"
        if (apiKeyInput.isNotBlank()) {
            vault.putSecret(keyRef, apiKeyInput.trim())
        }
        val current = _providers.value
        val existing = current.firstOrNull { it.id == id }
        val config = ProviderConfig(
            id = id,
            name = name.trim().ifBlank { "Provider" },
            dialect = dialect,
            baseUrl = baseUrl.trim(),
            model = model.trim(),
            apiKeyRef = if (apiKeyInput.isNotBlank() || existing?.apiKeyRef?.isNotBlank() == true) keyRef else "",
            priority = existing?.priority ?: current.size,
            enabled = existing?.enabled ?: true,
            supportsTools = supportsTools
        )
        db.upsertProvider(config)
        _providers.value = db.listProviders()
        showToast("Provider '${config.name}' disimpan.")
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
        showToast("Model ${provider.name} diubah ke $clean")
    }

    fun promoteProviderPrimary(provider: ProviderConfig) {
        val ordered = _providers.value.sortedBy { it.priority }.toMutableList()
        if (ordered.removeAll { it.id == provider.id }) {
            ordered.add(0, provider.copy(enabled = true))
            ordered.forEachIndexed { idx, p -> db.upsertProvider(p.copy(priority = idx)) }
            _providers.value = db.listProviders()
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
    fun updateRootShell(enabled: Boolean) = app.settingsRepository.update { it.copy(enableRootShell = enabled) }
    fun updateTheme(themeMode: ThemeMode) = app.settingsRepository.update { it.copy(themeMode = themeMode) }
    fun updateAutoTts(enabled: Boolean) = app.settingsRepository.update { it.copy(autoTts = enabled) }
    fun updateMaxSteps(steps: Int) = app.settingsRepository.update { it.copy(maxAgentSteps = steps.coerceIn(2, 24)) }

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

    fun exportFullBackupJson(): String {
        val json = Json { prettyPrint = true; encodeDefaults = true }
        val payload = buildJsonObject {
            put("app", "Hermes Native Android")
            put("version", "1.1.0")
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

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun consumeToast() {
        _toastMessage.value = null
    }
}
