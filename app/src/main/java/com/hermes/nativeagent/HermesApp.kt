package com.hermes.nativeagent

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.hermes.nativeagent.core.agent.AgentEngine
import com.hermes.nativeagent.core.agent.PromptBuilder
import com.hermes.nativeagent.core.cron.CronScheduler
import com.hermes.nativeagent.core.llm.ActiveEndpoint
import com.hermes.nativeagent.core.llm.ProviderRouter
import com.hermes.nativeagent.core.memory.MemoryManager
import com.hermes.nativeagent.core.skills.SkillManager
import com.hermes.nativeagent.core.tools.ApprovalGate
import com.hermes.nativeagent.core.tools.BuiltinTools
import com.hermes.nativeagent.core.tools.CronToolBridge
import com.hermes.nativeagent.core.tools.McpClient
import com.hermes.nativeagent.core.tools.ToolRegistry
import com.hermes.nativeagent.data.crypto.KeystoreVault
import com.hermes.nativeagent.data.db.HermesDatabase
import com.hermes.nativeagent.data.model.AgentMode
import com.hermes.nativeagent.data.model.ApiDialect
import com.hermes.nativeagent.data.model.CronJob
import com.hermes.nativeagent.data.model.ProviderConfig
import com.hermes.nativeagent.data.prefs.SettingsRepository
import java.io.File
import java.util.UUID

class HermesApp : Application() {

    lateinit var database: HermesDatabase
        private set
    lateinit var vault: KeystoreVault
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var memoryManager: MemoryManager
        private set
    lateinit var skillManager: SkillManager
        private set
    lateinit var toolRegistry: ToolRegistry
        private set
    lateinit var approvalGate: ApprovalGate
        private set
    lateinit var clarifyGate: com.hermes.nativeagent.core.tools.ClarifyGate
        private set
    lateinit var todoStore: com.hermes.nativeagent.core.tools.TodoStore
        private set
    lateinit var mcpClient: McpClient
        private set
    lateinit var modelFetcher: com.hermes.nativeagent.core.llm.ModelFetcher
        private set
    lateinit var gatewayClient: com.hermes.nativeagent.core.llm.HermesGatewayClient
        private set
    lateinit var hermesSessionApi: com.hermes.nativeagent.core.llm.HermesSessionApiClient
        private set
    lateinit var processRegistry: com.hermes.nativeagent.core.tools.ProcessRegistry
        private set
    lateinit var providerRouter: ProviderRouter
        private set
    lateinit var promptBuilder: PromptBuilder
        private set
    lateinit var agentEngine: AgentEngine
        private set
    lateinit var cronScheduler: CronScheduler
        private set
    lateinit var workspaceDir: File
        private set
    lateinit var ubuntuRuntimeManager: com.hermes.nativeagent.core.linux.UbuntuRuntimeManager
        private set
    lateinit var updateChecker: com.hermes.nativeagent.core.update.UpdateChecker
        private set
    lateinit var inboxStore: com.hermes.nativeagent.core.desktop.InboxStore
        private set
    lateinit var kanbanStore: com.hermes.nativeagent.core.desktop.KanbanStore
        private set
    lateinit var sharedHttpClient: okhttp3.OkHttpClient
        private set

    @Volatile
    var isAppInForeground: Boolean = true

    override fun onCreate() {
        super.onCreate()
        if (isCrashProcess()) return
        installCrashHandler()
        runCatching { createNotificationChannels() }

        val hermesHome = File(filesDir, "hermes").apply { mkdirs() }
        workspaceDir = File(hermesHome, "workspace").apply { mkdirs() }

        database = HermesDatabase(this)
        vault = KeystoreVault(this)
        settingsRepository = SettingsRepository(database)
        memoryManager = MemoryManager(File(hermesHome, "memory"))
        skillManager = SkillManager(File(hermesHome, "skills"))
        cronScheduler = CronScheduler(this)
        clarifyGate = com.hermes.nativeagent.core.tools.ClarifyGate()
        todoStore = com.hermes.nativeagent.core.tools.TodoStore()
        processRegistry = com.hermes.nativeagent.core.tools.ProcessRegistry()
        inboxStore = com.hermes.nativeagent.core.desktop.InboxStore(database)
        kanbanStore = com.hermes.nativeagent.core.desktop.KanbanStore(database)

        val httpClient = ProviderRouter.defaultHttpClient()
        sharedHttpClient = httpClient
        mcpClient = McpClient(httpClient)
        modelFetcher = com.hermes.nativeagent.core.llm.ModelFetcher(httpClient)
        gatewayClient = com.hermes.nativeagent.core.llm.HermesGatewayClient(httpClient)
        hermesSessionApi = com.hermes.nativeagent.core.llm.HermesSessionApiClient(httpClient)
        updateChecker = com.hermes.nativeagent.core.update.UpdateChecker(httpClient)

        toolRegistry = ToolRegistry(
            disabledToolsSupplier = { settingsRepository.current.disabledTools },
            rootEnabledSupplier = { settingsRepository.current.enableRootShell }
        )

        val cronBridge = object : CronToolBridge {
            override fun list(): List<CronJob> = database.listCronJobs()
            override fun create(title: String, prompt: String, intervalMinutes: Long): CronJob {
                val job = CronJob(
                    id = UUID.randomUUID().toString(),
                    title = title.ifBlank { "Tugas Hermes" },
                    prompt = prompt,
                    intervalMinutes = intervalMinutes.coerceAtLeast(15L),
                    enabled = true
                )
                database.upsertCronJob(job)
                cronScheduler.schedule(job.id, job.intervalMinutes)
                return job
            }

            override fun delete(idOrTitle: String): Boolean {
                val match = database.listCronJobs().firstOrNull {
                    it.id.startsWith(idOrTitle, ignoreCase = true) ||
                        it.title.equals(idOrTitle, ignoreCase = true)
                } ?: return false
                cronScheduler.cancel(match.id)
                database.deleteCronJob(match.id)
                return true
            }
        }

        BuiltinTools.registerAll(
            context = this,
            registry = toolRegistry,
            workspaceDir = workspaceDir,
            memoryManager = memoryManager,
            skillManager = skillManager,
            cronBridge = cronBridge,
            httpClient = httpClient
        )

        com.hermes.nativeagent.core.tools.AdvancedParityTools.registerAll(
            registry = toolRegistry,
            workspaceDir = workspaceDir,
            processRegistry = processRegistry,
            shellPolicySupplier = {
                val s = settingsRepository.current
                com.hermes.nativeagent.core.tools.RuntimeShellPolicy(
                    profile = s.executionProfile,
                    rootEnabled = s.enableRootShell,
                    chrootPath = s.chrootPath,
                    rootAlwaysConfirm = s.rootAlwaysConfirm
                )
            }
        )

        approvalGate = ApprovalGate(
            policySupplier = { settingsRepository.current.approvalPolicy },
            onApprovalRequested = { req ->
                inboxStore.push(
                    kind = com.hermes.nativeagent.data.model.InboxKind.APPROVAL,
                    title = "Izin diperlukan: ${req.toolName}",
                    body = req.summary.ifBlank { req.argumentsJson.take(180) },
                    sessionId = todoStore.activeSessionId
                )
                if (!isAppInForeground) {
                    com.hermes.nativeagent.core.notify.HermesNotificationHelper.showApprovalNotification(this, req)
                }
            },
            onApprovalCleared = {
                com.hermes.nativeagent.core.notify.HermesNotificationHelper.cancelApprovalNotification(this)
            }
        )

        providerRouter = ProviderRouter(
            endpointSupplier = { resolveActiveEndpoints() },
            httpClient = httpClient
        )

        val sessionSearchBridge = object : com.hermes.nativeagent.core.tools.SessionSearchBridge {
            override fun search(query: String, limit: Int): String {
                val hits = database.searchMessages(query, limit)
                if (hits.isEmpty()) return "Tidak ada percakapan cocok dengan \"$query\"."
                return hits.joinToString("\n") { (title, msg) ->
                    val role = if (msg.role == com.hermes.nativeagent.data.model.MessageRole.USER) "User" else "Hermes"
                    val snippet = msg.content.replace('\n', ' ').take(140)
                    "- [$title] $role: $snippet"
                }
            }
        }

        com.hermes.nativeagent.core.tools.HermesParityTools.registerAll(
            registry = toolRegistry,
            workspaceDir = workspaceDir,
            memoryManager = memoryManager,
            todoStore = todoStore,
            clarifyGate = clarifyGate,
            sessionSearchBridge = sessionSearchBridge,
            providerRouter = providerRouter
        )

        promptBuilder = PromptBuilder(memoryManager, skillManager)
        agentEngine = AgentEngine(
            router = providerRouter,
            toolRegistry = toolRegistry,
            approvalGate = approvalGate,
            promptBuilder = promptBuilder
        )

        ubuntuRuntimeManager = com.hermes.nativeagent.core.linux.UbuntuRuntimeManager(
            context = this,
            settingsRepository = settingsRepository,
            vault = vault,
            httpClient = httpClient,
            gatewayClient = gatewayClient,
            workspaceDir = workspaceDir,
            primaryProviderSupplier = {
                val primary = database.listProviders().sortedBy { it.priority }.firstOrNull { it.enabled }
                val key = if (primary != null && primary.apiKeyRef.isNotBlank()) vault.getSecret(primary.apiKeyRef) else ""
                primary to key
            }
        )
    }

    private fun isCrashProcess(): Boolean {
        val name = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                getProcessName()
            } else {
                File("/proc/self/cmdline").readText(Charsets.US_ASCII).trim('\u0000', ' ', '\n')
            }
        }.getOrDefault("")
        return name.endsWith(":crash")
    }

    private fun installCrashHandler() {
        if (isCrashProcess()) return

        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            var report = ""
            runCatching {
                report = formatCrashReport(
                    versionName = BuildConfig.VERSION_NAME,
                    versionCode = BuildConfig.VERSION_CODE,
                    sdkInt = Build.VERSION.SDK_INT,
                    device = "${Build.MANUFACTURER} ${Build.MODEL}",
                    threadName = thread.name,
                    throwable = throwable
                )
                File(filesDir, CRASH_LOG_FILE).writeText(report, Charsets.UTF_8)
            }
            val launched = runCatching {
                val guardPrefs = getSharedPreferences(CRASH_GUARD_PREFS, MODE_PRIVATE)
                val now = System.currentTimeMillis()
                val lastShown = guardPrefs.getLong(KEY_LAST_CRASH_UI_MS, 0L)
                if (now - lastShown < 1500L) return@runCatching false
                guardPrefs.edit().putLong(KEY_LAST_CRASH_UI_MS, now).commit()

                val intent = android.content.Intent(this, CrashReportActivity::class.java).apply {
                    addFlags(
                        android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                            android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK or
                            android.content.Intent.FLAG_ACTIVITY_NO_ANIMATION
                    )
                    putExtra(CrashReportActivity.EXTRA_REPORT, report)
                }
                startActivity(intent)
                true
            }.getOrDefault(false)

            if (launched) {
                runCatching { Thread.sleep(200L) }
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            } else {
                previous?.uncaughtException(thread, throwable)
            }
        }
    }

    fun readLastCrashLog(): String? = runCatching {
        val f = File(filesDir, CRASH_LOG_FILE)
        if (!f.exists() || f.length() == 0L) null else f.readText(Charsets.UTF_8).take(MAX_CRASH_LOG_CHARS)
    }.getOrNull()

    fun clearLastCrashLog() {
        runCatching { File(filesDir, CRASH_LOG_FILE).delete() }
    }

    private fun resolveActiveEndpoints(): List<ActiveEndpoint> {
        val current = settingsRepository.current
        if (current.agentMode == AgentMode.REMOTE_GATEWAY) {
            val token = vault.getSecret(SettingsRepository.KEY_REMOTE_GATEWAY_TOKEN)
            return listOf(
                ActiveEndpoint(
                    config = ProviderConfig(
                        id = "remote_gateway",
                        name = "Hermes Remote Gateway",
                        dialect = ApiDialect.OPENAI_COMPATIBLE,
                        baseUrl = current.remoteGatewayUrl,
                        model = current.remoteGatewayModel.ifBlank { "hermes-agent" },
                        enabled = true,
                        supportsTools = false
                    ),
                    apiKey = token
                )
            )
        }
        return database.listProviders()
            .sortedBy { it.priority }
            .map { provider ->
                val key = if (provider.apiKeyRef.isNotBlank()) vault.getSecret(provider.apiKeyRef) else ""
                ActiveEndpoint(provider, key)
            }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_CRON,
                    getString(R.string.channel_cron_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = getString(R.string.channel_cron_desc) }
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_APPROVAL,
                    getString(R.string.channel_approval_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = getString(R.string.channel_approval_desc) }
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_LINUX,
                    "Hermes Ubuntu Gateway",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Menjaga runtime Ubuntu Linux & gateway Hermes Agent aktif di latar belakang" }
            )
        }
    }

    companion object {
        const val CHANNEL_CRON = "hermes_cron_channel"
        const val CHANNEL_APPROVAL = "hermes_approval_channel"
        const val CHANNEL_LINUX = "hermes_linux_channel"
        const val CRASH_LOG_FILE = "last_crash.txt"
        const val CRASH_GUARD_PREFS = "hermes_crash_guard"
        private const val KEY_LAST_CRASH_UI_MS = "last_crash_ui_ms"
        const val MAX_CRASH_LOG_CHARS = 8000

        internal fun formatCrashReport(
            versionName: String,
            versionCode: Int,
            sdkInt: Int,
            device: String,
            threadName: String,
            throwable: Throwable,
            timestampMs: Long = System.currentTimeMillis()
        ): String {
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", java.util.Locale.US)
            val trace = runCatching { android.util.Log.getStackTraceString(throwable) }
                .getOrNull()
                .orEmpty()
                .ifBlank { throwable.stackTraceToString() }
            return buildString {
                appendLine("Hermes Native v$versionName ($versionCode)")
                appendLine("Time: ${fmt.format(java.util.Date(timestampMs))}")
                appendLine("Device: $device (Android SDK $sdkInt)")
                appendLine("Thread: $threadName")
                appendLine()
                append(trace)
            }.take(MAX_CRASH_LOG_CHARS)
        }
    }
}
