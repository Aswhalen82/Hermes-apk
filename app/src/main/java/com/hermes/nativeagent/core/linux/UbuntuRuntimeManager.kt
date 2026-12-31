package com.hermes.nativeagent.core.linux

import android.content.Context
import android.net.ConnectivityManager
import android.os.Build
import android.os.StatFs
import com.hermes.nativeagent.core.env.EnvironmentManager
import com.hermes.nativeagent.core.llm.HermesGatewayClient
import com.hermes.nativeagent.data.crypto.KeystoreVault
import com.hermes.nativeagent.data.model.ApiDialect
import com.hermes.nativeagent.data.model.ProviderConfig
import com.hermes.nativeagent.data.prefs.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Serializable
enum class LinuxRuntimeMode(val label: String, val description: String) {
    PROOT(
        "Non-Root (PRoot)",
        "Ubuntu 24.04 ARM64 langsung di dalam aplikasi tanpa root dan tanpa Termux"
    ),
    CHROOT(
        "Root (Native Chroot)",
        "Ubuntu 24.04 ARM64 native chroot tanpa overhead emulasi (khusus perangkat rooted)"
    )
}

data class LinuxRuntimeState(
    val mode: LinuxRuntimeMode = LinuxRuntimeMode.PROOT,
    val primaryAbi: String = "",
    val abiSupported: Boolean = true,
    val freeSpaceMb: Long = 0L,
    val rootfsPath: String = "",
    val rootfsInstalled: Boolean = false,
    val depsInstalled: Boolean = false,
    val hermesInstalled: Boolean = false,
    val gatewayRunning: Boolean = false,
    val gatewayHealthy: Boolean = false,
    val gatewaySummary: String = "Belum berjalan",
    val busy: Boolean = false,
    val currentTask: String = "",
    val progressPct: Int = 0,
    val prootNoSeccomp: Boolean = false,
    val hasApiKey: Boolean = false,
    val nodeVersion: String = "",
    val syncedProviderSummary: String = "",
    val syncedProviderHasKey: Boolean = false,
    val dshWebRunning: Boolean = false,
    val lastError: String? = null
)

object UbuntuConstants {
    const val UBUNTU_BASE_URL =
        "https://cdimage.ubuntu.com/ubuntu-base/releases/24.04/release/ubuntu-base-24.04.5-base-arm64.tar.gz"
    const val UBUNTU_BASE_SHA256 =
        "a91d5a93010193712d346d761372b7c9db6dfcf093893161c64ca107f05914f2"
    const val HERMES_SOURCE_TARBALL_URL =
        "https://codeload.github.com/NousResearch/hermes-agent/tar.gz/refs/heads/main"
    const val EXIT_CODE_NEED_HOST_TARBALL = 42
    const val GATEWAY_HOST = "127.0.0.1"
    const val GATEWAY_PORT = 8642
    const val GATEWAY_BASE_URL = "http://127.0.0.1:8642/v1"
    const val WEBAPP_URL = "http://127.0.0.1:9120"
    const val DEFAULT_CHROOT_PATH = "/data/local/hermes-ubuntu"
    const val MIN_RECOMMENDED_MB = 2500L
    const val MAX_LOG_LINES = 500
    val SCRIPT_NAMES = listOf(
        "bootstrap-env.sh",
        "install-hermes.sh",
        "sync-provider.sh",
        "manage-agent.sh",
        "start-gateway.sh",
        "stop-gateway.sh",
        "update-hermes.sh"
    )
}

/**
 * Manages a real Ubuntu 24.04.5 LTS ARM64 runtime executing upstream NousResearch/hermes-agent
 * plus optional CLI/WebUI coding agents (DSH, OpenCode, Claude Code, Codex, Gemini CLI, Aider)
 * either via bundled PRoot (non-root, zero Termux required) or native chroot (rooted devices).
 */
class UbuntuRuntimeManager(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val vault: KeystoreVault,
    private val httpClient: OkHttpClient,
    private val gatewayClient: HermesGatewayClient,
    private val workspaceDir: File,
    private val primaryProviderSupplier: () -> Pair<ProviderConfig?, String>
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(LinuxRuntimeState())
    val state: StateFlow<LinuxRuntimeState> = _state.asStateFlow()

    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs.asStateFlow()

    private val _externalAgents = MutableStateFlow(
        ExternalAgentCatalog.all.associate { it.id to ExternalAgentStatus(id = it.id) }
    )
    val externalAgents: StateFlow<Map<String, ExternalAgentStatus>> = _externalAgents.asStateFlow()

    @Volatile
    private var activeProcess: Process? = null
    @Volatile
    private var gatewayProcess: Process? = null
    @Volatile
    private var dshWebProcess: Process? = null
    @Volatile
    private var lastDiagnosticError: String? = null
    @Volatile
    private var cachedSecrets: Set<String> = emptySet()
    private var healthPollJob: Job? = null

    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    private val prootRootDir: File
        get() = File(context.filesDir, "ubuntu-rootfs")

    private val prootTmpDir: File
        get() = File(context.cacheDir, "proot-tmp").apply { mkdirs() }

    private val hostScriptsDir: File
        get() = File(context.filesDir, "linux-scripts").apply { mkdirs() }

    init {
        scope.launch { refreshStatus() }
    }

    fun activeRootfsPath(): String {
        val s = settingsRepository.current
        return if (s.linuxRuntimeMode == LinuxRuntimeMode.CHROOT) {
            s.linuxChrootPath.trim().ifBlank { UbuntuConstants.DEFAULT_CHROOT_PATH }
        } else {
            prootRootDir.absolutePath
        }
    }

    fun isArm64Supported(): Boolean =
        Build.SUPPORTED_ABIS.any { it.equals("arm64-v8a", ignoreCase = true) }

    fun ensureApiServerKey(): String {
        val existing = vault.getSecret(SettingsRepository.KEY_LINUX_API_SERVER_KEY)
        if (existing.length >= 16) return existing
        val generated = generateApiServerKey()
        vault.putSecret(SettingsRepository.KEY_LINUX_API_SERVER_KEY, generated)
        _state.update { it.copy(hasApiKey = true) }
        return generated
    }

    fun getApiServerKey(): String = vault.getSecret(SettingsRepository.KEY_LINUX_API_SERVER_KEY)

    fun refreshStatus() {
        val s = settingsRepository.current
        val rootPath = activeRootfsPath()
        val abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
        val freeMb = readFreeSpaceMb(context.filesDir)
        val hasKey = vault.getSecret(SettingsRepository.KEY_LINUX_API_SERVER_KEY).length >= 16

        val (rootfsOk, depsOk, hermesOk) = if (s.linuxRuntimeMode == LinuxRuntimeMode.PROOT) {
            val root = File(rootPath)
            Triple(
                File(root, "bin/bash").exists() || File(root, "usr/bin/bash").exists(),
                File(root, "root/.hermes/.deps_ready").exists(),
                File(root, "root/.hermes/.hermes_ready").exists()
            )
        } else {
            probeChrootMarkers(rootPath)
        }

        val gwRunning = gatewayProcess?.isAlive == true || _state.value.gatewayHealthy

        val (syncedSummary, syncedHasKey) = if (s.linuxRuntimeMode == LinuxRuntimeMode.PROOT) {
            readSyncedProviderMarker(File(rootPath, "root/.hermes/.synced_provider"))
        } else {
            _state.value.syncedProviderSummary to _state.value.syncedProviderHasKey
        }
        val dshRunning = dshWebProcess?.isAlive == true

        _state.update {
            it.copy(
                mode = s.linuxRuntimeMode,
                primaryAbi = abi,
                abiSupported = isArm64Supported(),
                freeSpaceMb = freeMb,
                rootfsPath = rootPath,
                rootfsInstalled = rootfsOk,
                depsInstalled = depsOk,
                hermesInstalled = hermesOk,
                gatewayRunning = gwRunning,
                prootNoSeccomp = s.prootNoSeccomp,
                hasApiKey = hasKey,
                syncedProviderSummary = syncedSummary,
                syncedProviderHasKey = syncedHasKey,
                dshWebRunning = dshRunning
            )
        }
    }

    private fun readSyncedProviderMarker(file: File): Pair<String, Boolean> {
        if (!file.exists()) return "" to false
        return runCatching {
            val kv = file.readLines().mapNotNull { line ->
                val idx = line.indexOf('=')
                if (idx <= 0) null else line.substring(0, idx).trim() to line.substring(idx + 1).trim()
            }.toMap()
            val slug = kv["slug"].orEmpty()
            val model = kv["model"].orEmpty()
            val base = kv["base_url"].orEmpty()
            val hasKey = kv["has_key"] == "1"
            if (slug.isBlank() && model.isBlank() && base.isBlank()) {
                "" to hasKey
            } else {
                val summary = buildString {
                    append(slug.ifBlank { "custom" })
                    if (model.isNotBlank()) append(" • ").append(model)
                    if (base.isNotBlank()) append(" @ ").append(base)
                }
                summary to hasKey
            }
        }.getOrDefault("" to false)
    }

    private fun probeChrootMarkers(rootPath: String): Triple<Boolean, Boolean, Boolean> {
        val su = EnvironmentManager.findSuBinary() ?: return Triple(false, false, false)
        val esc = shellQuote(rootPath)
        val cmd = "[ -x $esc/bin/bash ] && echo R=1 || echo R=0; " +
            "[ -f $esc/root/.hermes/.deps_ready ] && echo D=1 || echo D=0; " +
            "[ -f $esc/root/.hermes/.hermes_ready ] && echo H=1 || echo H=0"
        return runCatching {
            val proc = ProcessBuilder(su, "-c", cmd).redirectErrorStream(true).start()
            val done = proc.waitFor(6, TimeUnit.SECONDS)
            if (!done) {
                proc.destroyForcibly()
                return Triple(false, false, false)
            }
            val out = proc.inputStream.bufferedReader().readText()
            Triple(out.contains("R=1"), out.contains("D=1"), out.contains("H=1"))
        }.getOrDefault(Triple(false, false, false))
    }

    fun setRuntimeMode(mode: LinuxRuntimeMode) {
        if (_state.value.busy) return
        settingsRepository.update { it.copy(linuxRuntimeMode = mode) }
        appendLog("Mode runtime diubah ke ${mode.label}")
        refreshStatus()
    }

    fun setChrootPath(path: String) {
        val clean = path.trim().ifBlank { UbuntuConstants.DEFAULT_CHROOT_PATH }
        settingsRepository.update { it.copy(linuxChrootPath = clean) }
        refreshStatus()
    }

    fun setProotNoSeccomp(enabled: Boolean) {
        settingsRepository.update { it.copy(prootNoSeccomp = enabled) }
        _state.update { it.copy(prootNoSeccomp = enabled) }
        appendLog("PRoot non-seccomp: ${if (enabled) "AKTIF" else "nonaktif"}")
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    fun runFullSetup() {
        if (_state.value.busy) return
        scope.launch {
            if (!isArm64Supported()) {
                failTask("Perangkat ini bukan ARM64 (arm64-v8a). Mode Ubuntu Linux memerlukan CPU 64-bit ARM.")
                return@launch
            }
            refreshStatus()
            if (!_state.value.rootfsInstalled) {
                if (!doInstallRootfs()) return@launch
            }
            if (!_state.value.depsInstalled) {
                if (!doInstallDeps()) return@launch
            }
            if (!_state.value.hermesInstalled) {
                if (!doInstallHermes()) return@launch
            }
            appendLog("✓ Setup penuh selesai! Menjalankan Hermes Gateway...")
            runCatching { HermesLinuxService.start(context) }
                .onFailure { startGatewayInternal() }
        }
    }

    fun installRootfs() {
        if (_state.value.busy) return
        scope.launch { doInstallRootfs() }
    }

    fun installDependencies() {
        if (_state.value.busy) return
        scope.launch { doInstallDeps() }
    }

    fun installHermes() {
        if (_state.value.busy) return
        scope.launch { doInstallHermes() }
    }

    fun updateHermes() {
        if (_state.value.busy) return
        scope.launch {
            beginTask("Memperbarui Hermes Agent...", 20)
            stageScriptsToRootfs()
            val code = runInsideLinux(
                command = "bash /root/.hermes-android/scripts/update-hermes.sh",
                extraEnv = buildHermesEnv(includeProvider = false)
            )
            if (code == 0) {
                finishTask("Pembaruan selesai.")
            } else {
                failTask("Pembaruan gagal (exit=$code).")
            }
            refreshStatus()
        }
    }

    fun startGateway() {
        if (_state.value.busy) return
        scope.launch { startGatewayInternal() }
    }

    fun stopGateway() {
        scope.launch {
            healthPollJob?.cancel()
            healthPollJob = null
            appendLog("Menghentikan Hermes Ubuntu Gateway...")
            gatewayProcess?.let { proc ->
                proc.destroy()
                delay(1200)
                if (proc.isAlive) proc.destroyForcibly()
            }
            gatewayProcess = null
            if (_state.value.rootfsInstalled) {
                runCatching {
                    stageScriptsToRootfs()
                    runInsideLinux("bash /root/.hermes-android/scripts/stop-gateway.sh", emptyMap())
                }
            }
            _state.update {
                it.copy(
                    gatewayRunning = false,
                    gatewayHealthy = false,
                    gatewaySummary = "Dihentikan"
                )
            }
            appendLog("Gateway dihentikan.")
        }
    }

    fun runInteractiveCommand(rawCommand: String) {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty() || _state.value.busy) return
        scope.launch {
            appendLog("$ $cmd")
            beginTask("Menjalankan perintah...", 50)
            val code = runInsideLinux(cmd, buildHermesEnv(includeProvider = false))
            appendLog("[exit=$code]")
            _state.update { it.copy(busy = false, currentTask = "", progressPct = 0) }
            refreshStatus()
        }
    }

    fun probeGatewayHealthNow() {
        scope.launch {
            val ok = checkHealthOnce()
            if (ok) appendLog("✓ Gateway sehat di ${UbuntuConstants.GATEWAY_BASE_URL}")
            else appendLog("Gateway belum merespons di ${UbuntuConstants.GATEWAY_BASE_URL}")
        }
    }

    fun cancelActiveTask() {
        activeProcess?.destroyForcibly()
        activeProcess = null
        _state.update { it.copy(busy = false, currentTask = "", progressPct = 0) }
        appendLog("Tugas aktif dibatalkan.")
    }

    fun resetRootfs() {
        if (_state.value.busy) return
        scope.launch {
            beginTask("Menghapus rootfs Ubuntu...", 30)
            stopGatewayAndWait()
            val mode = settingsRepository.current.linuxRuntimeMode
            val rootPath = activeRootfsPath()
            runCatching {
                if (mode == LinuxRuntimeMode.PROOT) {
                    val dir = File(rootPath)
                    if (dir.exists()) dir.deleteRecursively()
                } else {
                    if (!isSafeChrootDeletePath(rootPath)) {
                        error("Path chroot tidak aman untuk dihapus otomatis: $rootPath")
                    }
                    val su = EnvironmentManager.findSuBinary() ?: error("Binary su tidak ditemukan")
                    val script = buildChrootUnmountScript(rootPath) + "; rm -rf " + shellQuote(rootPath)
                    val proc = ProcessBuilder(su, "-c", script).redirectErrorStream(true).start()
                    proc.inputStream.bufferedReader().forEachLine { appendLog(it) }
                    proc.waitFor()
                }
            }.onSuccess {
                appendLog("Rootfs Ubuntu telah direset.")
                finishTask("Rootfs dihapus.")
            }.onFailure { err ->
                failTask("Gagal mereset rootfs: ${err.message}")
            }
            refreshStatus()
        }
    }

    private suspend fun stopGatewayAndWait() {
        healthPollJob?.cancel()
        gatewayProcess?.destroyForcibly()
        gatewayProcess = null
        dshWebProcess?.destroyForcibly()
        dshWebProcess = null
        _state.update {
            it.copy(
                gatewayRunning = false,
                gatewayHealthy = false,
                gatewaySummary = "Dihentikan",
                dshWebRunning = false
            )
        }
    }

    fun restartGateway() {
        scope.launch {
            stopGatewayAndWait()
            if (_state.value.rootfsInstalled) {
                runCatching {
                    stageScriptsToRootfs()
                    runInsideLinux("bash /root/.hermes-android/scripts/stop-gateway.sh", emptyMap())
                }
            }
            delay(500)
            startGatewayInternal()
        }
    }

    fun syncProviderToUbuntu(silent: Boolean = false, onDone: ((Boolean, String) -> Unit)? = null) {
        scope.launch {
            refreshStatus()
            if (!_state.value.rootfsInstalled) {
                val msg = "Ubuntu rootfs belum terpasang. Pasang di menu Gateway & Ubuntu terlebih dahulu."
                if (!silent) appendLog("INFO: $msg")
                onDone?.invoke(false, msg)
                return@launch
            }
            val (provider, key) = primaryProviderSupplier()
            if (provider == null) {
                val msg = "Belum ada provider aktif untuk disinkronkan."
                if (!silent) appendLog("INFO: $msg")
                onDone?.invoke(false, msg)
                return@launch
            }
            if (!silent && _state.value.busy) {
                val msg = "Runtime Ubuntu sedang sibuk. Coba lagi sebentar."
                onDone?.invoke(false, msg)
                return@launch
            }
            stageScriptsToRootfs()
            val env = buildHermesEnv(includeProvider = true)
            val summary = UbuntuProviderConfigBuilder.describeSyncTarget(provider)
            if (!silent) beginTask("Menyinkronkan provider ke Ubuntu...", 50)
            val code = runInsideLinux(
                command = "bash /root/.hermes-android/scripts/sync-provider.sh",
                extraEnv = env
            )
            refreshStatus()
            if (code == 0) {
                val note = if (_state.value.gatewayRunning) {
                    "Tersinkron ($summary). Restart Gateway agar perubahan aktif."
                } else {
                    "Tersinkron ke Ubuntu ($summary)."
                }
                _state.update {
                    it.copy(
                        syncedProviderSummary = summary,
                        syncedProviderHasKey = key.isNotBlank()
                    )
                }
                if (!silent) finishTask(note)
                onDone?.invoke(true, note)
            } else {
                val msg = "Gagal sinkron provider (exit=$code)."
                if (!silent) failTask(msg)
                onDone?.invoke(false, msg)
            }
        }
    }

    fun probeExternalAgents() {
        scope.launch {
            refreshStatus()
            if (!_state.value.rootfsInstalled) return@launch
            stageScriptsToRootfs()
            val pb = buildProcessBuilder(
                command = "bash /root/.hermes-android/scripts/manage-agent.sh probe",
                extraEnv = buildDnsEnv()
            )
            runCatching {
                val proc = pb.redirectErrorStream(true).start()
                val out = proc.inputStream.bufferedReader().readLines()
                proc.waitFor(20, TimeUnit.SECONDS)
                var nodeVer = ""
                var dshWeb = dshWebProcess?.isAlive == true
                val nextMap = _externalAgents.value.toMutableMap()
                out.forEach { raw ->
                    val line = raw.trim()
                    when {
                        line.startsWith("NODE|") -> {
                            val v = line.removePrefix("NODE|").trim()
                            nodeVer = if (v == "missing") "" else v
                        }
                        line.startsWith("WEB|dsh|") -> {
                            if (line.endsWith("|1")) dshWeb = true
                        }
                        line.startsWith("AGENT|") -> {
                            val parts = line.split('|')
                            if (parts.size >= 4) {
                                val id = parts[1]
                                val installed = parts[2] == "1"
                                val ver = parts[3].trim()
                                val prev = nextMap[id] ?: ExternalAgentStatus(id = id)
                                nextMap[id] = prev.copy(
                                    installed = installed,
                                    version = ver,
                                    webRunning = if (id == "dsh") dshWeb else prev.webRunning
                                )
                            }
                        }
                    }
                }
                _externalAgents.value = nextMap
                _state.update { it.copy(nodeVersion = nodeVer, dshWebRunning = dshWeb) }
            }.onFailure { err ->
                appendLog("INFO: Probe agent hub gagal: ${err.message}")
            }
        }
    }

    fun ensureNode22() {
        if (_state.value.busy) return
        scope.launch {
            if (!_state.value.rootfsInstalled) {
                failTask("Ubuntu rootfs belum terpasang (jalankan setup di Gateway & Ubuntu).")
                return@launch
            }
            beginTask("Memasang Node.js 22 LTS di Ubuntu...", 30)
            stageScriptsToRootfs()
            val code = runInsideLinux(
                command = "bash /root/.hermes-android/scripts/manage-agent.sh ensure-node",
                extraEnv = buildDnsEnv()
            )
            if (code == 0) {
                finishTask("Node.js 22 LTS siap digunakan!")
                probeExternalAgents()
            } else {
                failTask("Gagal memasang Node.js 22 (exit=$code).")
            }
        }
    }

    fun installOrUpdateAgent(id: String, isUpdate: Boolean = false) {
        if (_state.value.busy) return
        val spec = ExternalAgentCatalog.findById(id) ?: return
        scope.launch {
            if (!_state.value.rootfsInstalled) {
                failTask("Ubuntu rootfs belum terpasang. Siapkan Ubuntu 24.04 terlebih dahulu.")
                return@launch
            }
            val verb = if (isUpdate) "Memperbarui" else "Memasang"
            beginTask("$verb ${spec.name}...", 25)
            setAgentBusy(id, true)
            stageScriptsToRootfs()
            val action = if (isUpdate) "update" else "install"
            val code = runInsideLinux(
                command = "bash /root/.hermes-android/scripts/manage-agent.sh $action ${shellQuote(id)}",
                extraEnv = buildHermesEnv(includeProvider = true)
            )
            setAgentBusy(id, false)
            if (code == 0) {
                finishTask("${spec.name} berhasil ${if (isUpdate) "diperbarui" else "dipasang"}!")
                probeExternalAgents()
            } else {
                val detail = lastDiagnosticError?.let { ": $it" }.orEmpty()
                failTask("Gagal $verb ${spec.name} (exit=$code)$detail")
            }
        }
    }

    fun uninstallAgent(id: String) {
        if (_state.value.busy) return
        val spec = ExternalAgentCatalog.findById(id) ?: return
        scope.launch {
            if (!_state.value.rootfsInstalled) return@launch
            beginTask("Menghapus ${spec.name}...", 40)
            setAgentBusy(id, true)
            if (id == "dsh") stopDshWebInternal()
            stageScriptsToRootfs()
            val code = runInsideLinux(
                command = "bash /root/.hermes-android/scripts/manage-agent.sh uninstall ${shellQuote(id)}",
                extraEnv = emptyMap()
            )
            setAgentBusy(id, false)
            if (code == 0) {
                finishTask("${spec.name} dihapus.")
                probeExternalAgents()
            } else {
                failTask("Gagal menghapus ${spec.name} (exit=$code).")
            }
        }
    }

    fun startDshWeb() {
        scope.launch {
            if (dshWebProcess?.isAlive == true) {
                appendLog("DSH Web UI sudah berjalan di ${ExternalAgentCatalog.DSH_WEB_URL}")
                return@launch
            }
            if (!_state.value.rootfsInstalled) {
                failTask("Ubuntu rootfs belum terpasang.")
                return@launch
            }
            stageScriptsToRootfs()
            appendLog("Memulai DeepSeek Harness Web UI di ${ExternalAgentCatalog.DSH_WEB_URL} ...")
            runCatching {
                val pb = buildProcessBuilder(
                    command = "bash /root/.hermes-android/scripts/manage-agent.sh start-dsh-web",
                    extraEnv = buildHermesEnv(includeProvider = true)
                )
                val proc = pb.redirectErrorStream(true).start()
                dshWebProcess = proc
                _state.update { it.copy(dshWebRunning = true) }
                updateDshWebFlag(true)
                scope.launch {
                    runCatching {
                        proc.inputStream.bufferedReader().forEachLine { line -> appendLog("[dsh] $line") }
                    }
                    runCatching { proc.waitFor() }
                    if (dshWebProcess === proc) dshWebProcess = null
                    _state.update { it.copy(dshWebRunning = false) }
                    updateDshWebFlag(false)
                    appendLog("[dsh] DSH Web UI berhenti.")
                }
            }.onFailure { err ->
                dshWebProcess = null
                _state.update { it.copy(dshWebRunning = false) }
                updateDshWebFlag(false)
                appendLog("ERROR memulai DSH Web UI: ${err.message}")
            }
        }
    }

    fun stopDshWeb() {
        scope.launch { stopDshWebInternal() }
    }

    private suspend fun stopDshWebInternal() {
        dshWebProcess?.let { proc ->
            proc.destroy()
            delay(800)
            if (proc.isAlive) proc.destroyForcibly()
        }
        dshWebProcess = null
        if (_state.value.rootfsInstalled) {
            runCatching {
                stageScriptsToRootfs()
                runInsideLinux("bash /root/.hermes-android/scripts/manage-agent.sh stop-dsh-web", emptyMap())
            }
        }
        _state.update { it.copy(dshWebRunning = false) }
        updateDshWebFlag(false)
    }

    private fun setAgentBusy(id: String, busy: Boolean) {
        _externalAgents.update { current ->
            val prev = current[id] ?: ExternalAgentStatus(id = id)
            current + (id to prev.copy(busy = busy))
        }
    }

    private fun updateDshWebFlag(running: Boolean) {
        _externalAgents.update { current ->
            val prev = current["dsh"] ?: ExternalAgentStatus(id = "dsh")
            current + ("dsh" to prev.copy(webRunning = running))
        }
    }

    private suspend fun doInstallRootfs(): Boolean = withContext(Dispatchers.IO) {
        if (!isArm64Supported()) {
            failTask("CPU bukan arm64-v8a.")
            return@withContext false
        }
        val mode = settingsRepository.current.linuxRuntimeMode
        val rootPath = activeRootfsPath()
        beginTask("Mengunduh Ubuntu Base 24.04.5 ARM64...", 10)
        appendLog("Sumber: ${UbuntuConstants.UBUNTU_BASE_URL}")

        val tarFile = File(context.cacheDir, "ubuntu-base-24.04.5-arm64.tar.gz")
        try {
            val req = Request.Builder().url(UbuntuConstants.UBUNTU_BASE_URL).get().build()
            val dlClient = httpClient.newBuilder()
                .readTimeout(120, TimeUnit.SECONDS)
                .connectTimeout(30, TimeUnit.SECONDS)
                .build()
            dlClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("HTTP ${res.code} saat mengunduh Ubuntu Base")
                val body = res.body ?: error("Response kosong")
                val total = body.contentLength()
                var downloaded = 0L
                var lastPct = -1
                body.byteStream().use { input ->
                    FileOutputStream(tarFile).use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            downloaded += n
                            if (total > 0) {
                                val pct = ((downloaded * 55L) / total).toInt().coerceIn(0, 55)
                                if (pct >= lastPct + 5) {
                                    lastPct = pct
                                    _state.update { it.copy(progressPct = 10 + pct) }
                                    appendLog("Unduh: ${downloaded / (1024 * 1024)} / ${total / (1024 * 1024)} MB")
                                }
                            }
                        }
                    }
                }
            }

            _state.update { it.copy(currentTask = "Memverifikasi & mengekstrak Ubuntu 24.04...", progressPct = 70) }
            if (mode == LinuxRuntimeMode.PROOT) {
                val target = File(rootPath)
                if (target.exists()) target.deleteRecursively()
                target.mkdirs()
                val stats = TarGzExtractor.extract(
                    archiveFile = tarFile,
                    destDir = target,
                    expectedSha256 = UbuntuConstants.UBUNTU_BASE_SHA256,
                    onProgress = { msg -> appendLog(msg) }
                )
                appendLog("✓ Ekstrak selesai: ${stats.files} file, ${stats.directories} dir, ${stats.symlinks} symlink, ${stats.hardlinks} hardlink (skip dev=${stats.skippedSpecial})")
            } else {
                val actualHash = TarGzExtractor.sha256Hex(tarFile)
                if (!actualHash.equals(UbuntuConstants.UBUNTU_BASE_SHA256, ignoreCase = true)) {
                    throw SecurityException("Checksum SHA-256 tidak cocok ($actualHash)")
                }
                val su = EnvironmentManager.findSuBinary() ?: error("Binary su tidak ditemukan untuk mode Root Chroot")
                val escRoot = shellQuote(rootPath)
                val escTar = shellQuote(tarFile.absolutePath)
                val cmd = "mkdir -p $escRoot && tar -xpf $escTar -C $escRoot && chmod 755 $escRoot"
                appendLog("Mengekstrak Ubuntu Base ke $rootPath via root...")
                val proc = ProcessBuilder(su, "-c", cmd).redirectErrorStream(true).start()
                activeProcess = proc
                proc.inputStream.bufferedReader().forEachLine { appendLog(it) }
                val exit = proc.waitFor()
                activeProcess = null
                if (exit != 0) error("Ekstraksi root chroot gagal (exit=$exit)")
            }

            stageScriptsToRootfs()
            finishTask("Ubuntu 24.04.5 ARM64 siap!")
            refreshStatus()
            true
        } catch (e: Exception) {
            failTask("Gagal memasang Ubuntu Base: ${e.message}")
            refreshStatus()
            false
        } finally {
            runCatching { if (tarFile.exists()) tarFile.delete() }
        }
    }

    private suspend fun doInstallDeps(): Boolean = withContext(Dispatchers.IO) {
        if (!_state.value.rootfsInstalled) {
            failTask("Ubuntu rootfs belum terpasang (jalankan Langkah 1).")
            return@withContext false
        }
        beginTask("Memasang dependensi Linux (apt)...", 25)
        stageScriptsToRootfs()
        val code = runInsideLinux(
            command = "bash /root/.hermes-android/scripts/bootstrap-env.sh",
            extraEnv = buildDnsEnv()
        )
        refreshStatus()
        if (code == 0) {
            finishTask("Dependensi Linux siap!")
            true
        } else {
            val detail = lastDiagnosticError?.let { ": $it" }.orEmpty()
            failTask("Instalasi dependensi gagal (exit=$code)$detail")
            false
        }
    }

    private suspend fun doInstallHermes(): Boolean = withContext(Dispatchers.IO) {
        if (!_state.value.rootfsInstalled) {
            failTask("Ubuntu rootfs belum terpasang.")
            return@withContext false
        }
        if (!_state.value.depsInstalled) {
            appendLog("INFO: Dependensi Linux belum siap, menjalankan Langkah 2 otomatis...")
            if (!doInstallDeps()) return@withContext false
        }
        ensureApiServerKey()
        beginTask("Memasang NousResearch/hermes-agent...", 35)
        stageScriptsToRootfs()
        val env = buildHermesEnv(includeProvider = true)
        var code = runInsideLinux(
            command = "bash /root/.hermes-android/scripts/install-hermes.sh",
            extraEnv = env
        )
        if (code == UbuntuConstants.EXIT_CODE_NEED_HOST_TARBALL) {
            appendLog("INFO: Mengunduh source NousResearch/hermes-agent lewat jaringan Android native (bypass DNS/TLS Linux)...")
            _state.update { it.copy(currentTask = "Mengunduh source Hermes via Android...", progressPct = 45) }
            val stagedTar = File(workspaceDir, ".hermes-agent-src.tar.gz")
            val downloaded = downloadHermesTarballViaHost(stagedTar)
            if (downloaded) {
                _state.update { it.copy(currentTask = "Memasang NousResearch/hermes-agent...", progressPct = 65) }
                code = runInsideLinux(
                    command = "bash /root/.hermes-android/scripts/install-hermes.sh",
                    extraEnv = env
                )
            }
            runCatching { if (stagedTar.exists()) stagedTar.delete() }
        }
        refreshStatus()
        if (code == 0) {
            finishTask("Hermes Agent resmi terpasang di Ubuntu!")
            true
        } else {
            val detail = lastDiagnosticError?.let { ": $it" }.orEmpty()
            failTask("Instalasi Hermes Agent gagal (exit=$code)$detail")
            false
        }
    }

    private fun downloadHermesTarballViaHost(destFile: File): Boolean {
        return try {
            destFile.parentFile?.mkdirs()
            val req = Request.Builder()
                .url(UbuntuConstants.HERMES_SOURCE_TARBALL_URL)
                .header("Accept-Encoding", "identity")
                .get()
                .build()
            val dlClient = httpClient.newBuilder()
                .readTimeout(120, TimeUnit.SECONDS)
                .connectTimeout(30, TimeUnit.SECONDS)
                .build()
            dlClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    lastDiagnosticError = "HTTP ${res.code} saat mengunduh tarball GitHub via Android"
                    appendLog("✗ $lastDiagnosticError")
                    return false
                }
                val body = res.body ?: run {
                    lastDiagnosticError = "Response tarball kosong"
                    return false
                }
                var totalRead = 0L
                body.byteStream().use { input ->
                    FileOutputStream(destFile).use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            totalRead += n
                        }
                    }
                }
                appendLog("✓ Source tarball terunduh via Android (${totalRead / (1024 * 1024)} MB)")
                totalRead > 0L
            }
        } catch (e: Exception) {
            lastDiagnosticError = e.message ?: "Gagal mengunduh tarball via Android"
            appendLog("✗ Fallback unduh Android gagal: $lastDiagnosticError")
            false
        }
    }

    private suspend fun startGatewayInternal(): Boolean = withContext(Dispatchers.IO) {
        if (gatewayProcess?.isAlive == true) {
            appendLog("Gateway sudah berjalan.")
            return@withContext true
        }
        refreshStatus()
        if (!_state.value.hermesInstalled) {
            failTask("Hermes Agent belum terpasang di Ubuntu.")
            return@withContext false
        }
        ensureApiServerKey()
        stageScriptsToRootfs()

        appendLog("Memulai Hermes Gateway di http://${UbuntuConstants.GATEWAY_HOST}:${UbuntuConstants.GATEWAY_PORT} ...")
        _state.update {
            it.copy(
                gatewayRunning = true,
                gatewayHealthy = false,
                gatewaySummary = "Sedang memulai...",
                lastError = null
            )
        }

        return@withContext try {
            val pb = buildProcessBuilder(
                command = "bash /root/.hermes-android/scripts/start-gateway.sh",
                extraEnv = buildHermesEnv(includeProvider = true)
            )
            val proc = pb.redirectErrorStream(true).start()
            gatewayProcess = proc

            scope.launch {
                runCatching {
                    proc.inputStream.bufferedReader().forEachLine { line ->
                        appendLog("[gw] $line")
                    }
                }
                val exit = runCatching { proc.waitFor() }.getOrDefault(-1)
                if (gatewayProcess === proc) gatewayProcess = null
                appendLog("[gw] Proses gateway berhenti (exit=$exit)")
                _state.update {
                    it.copy(
                        gatewayRunning = false,
                        gatewayHealthy = false,
                        gatewaySummary = "Berhenti (exit=$exit)"
                    )
                }
            }

            healthPollJob?.cancel()
            healthPollJob = scope.launch {
                for (attempt in 1..60) {
                    if (gatewayProcess?.isAlive != true) break
                    if (checkHealthOnce()) {
                        appendLog("✓ Hermes Gateway aktif dan siap dihubungkan ke Chat!")
                        return@launch
                    }
                    delay(1500)
                }
            }
            true
        } catch (e: Exception) {
            gatewayProcess = null
            _state.update {
                it.copy(
                    gatewayRunning = false,
                    gatewayHealthy = false,
                    gatewaySummary = "Gagal: ${e.message}",
                    lastError = e.message
                )
            }
            appendLog("ERROR memulai gateway: ${e.message}")
            false
        }
    }

    private suspend fun checkHealthOnce(): Boolean {
        val token = getApiServerKey()
        val res = gatewayClient.probe(UbuntuConstants.GATEWAY_BASE_URL, token)
        return res.fold(
            onSuccess = { status ->
                _state.update {
                    it.copy(
                        gatewayRunning = true,
                        gatewayHealthy = true,
                        gatewaySummary = status.summary
                    )
                }
                true
            },
            onFailure = {
                if (gatewayProcess?.isAlive != true) {
                    _state.update { it.copy(gatewayHealthy = false, gatewaySummary = "Belum aktif") }
                }
                false
            }
        )
    }

    private fun stageScriptsToRootfs() {
        val mode = settingsRepository.current.linuxRuntimeMode
        val rootPath = activeRootfsPath()
        UbuntuConstants.SCRIPT_NAMES.forEach { name ->
            val content = context.assets.open("linux/$name").bufferedReader().use { it.readText() }
            val hostFile = File(hostScriptsDir, name)
            hostFile.writeText(content)
            hostFile.setExecutable(true, false)
        }
        if (mode == LinuxRuntimeMode.PROOT) {
            val targetDir = File(rootPath, "root/.hermes-android/scripts").apply { mkdirs() }
            UbuntuConstants.SCRIPT_NAMES.forEach { name ->
                val src = File(hostScriptsDir, name)
                val dst = File(targetDir, name)
                src.copyTo(dst, overwrite = true)
                dst.setExecutable(true, false)
            }
        } else {
            val su = EnvironmentManager.findSuBinary() ?: return
            val targetPath = "$rootPath/root/.hermes-android/scripts"
            val cmd = buildString {
                append("mkdir -p ${shellQuote(targetPath)} && ")
                append("cp ${shellQuote(hostScriptsDir.absolutePath)}/*.sh ${shellQuote(targetPath)}/ && ")
                append("chmod 755 ${shellQuote(targetPath)}/*.sh")
            }
            runCatching {
                ProcessBuilder(su, "-c", cmd).redirectErrorStream(true).start().waitFor(10, TimeUnit.SECONDS)
            }
        }
    }

    private fun buildDnsEnv(): Map<String, String> {
        val dnsList = readActiveDnsServers()
        return if (dnsList.isNotEmpty()) {
            mapOf("HERMES_ANDROID_DNS_SERVERS" to dnsList.joinToString(" "))
        } else emptyMap()
    }

    private fun readActiveDnsServers(): List<String> = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return@runCatching orderDnsServers(emptyList())
        val linkProps = cm.getLinkProperties(cm.activeNetwork) ?: return@runCatching orderDnsServers(emptyList())
        val raw = linkProps.dnsServers.mapNotNull { addr ->
            val host = addr.hostAddress?.substringBefore('%')?.trim().orEmpty()
            if (host.isNotEmpty()) host else null
        }
        orderDnsServers(raw)
    }.getOrElse { orderDnsServers(emptyList()) }

    private fun buildHermesEnv(includeProvider: Boolean): Map<String, String> {
        val map = mutableMapOf<String, String>()
        map.putAll(buildDnsEnv())
        val apiKey = ensureApiServerKey()
        map["HERMES_ANDROID_API_KEY"] = apiKey
        map["API_SERVER_KEY"] = apiKey
        map["API_SERVER_HOST"] = UbuntuConstants.GATEWAY_HOST
        map["API_SERVER_PORT"] = UbuntuConstants.GATEWAY_PORT.toString()
        val secrets = mutableSetOf(apiKey)
        if (includeProvider) {
            val (provider, key) = primaryProviderSupplier()
            if (provider != null) {
                map.putAll(UbuntuProviderConfigBuilder.buildEnvOverrides(provider, key))
                if (key.isNotBlank()) secrets += key
            }
        }
        cachedSecrets = secrets
        val proxy = sanitizeHttpProxy(settingsRepository.current.linuxHttpProxy)
        if (proxy.isNotEmpty()) {
            map["HTTP_PROXY"] = proxy
            map["HTTPS_PROXY"] = proxy
            map["http_proxy"] = proxy
            map["https_proxy"] = proxy
            map["NO_PROXY"] = "127.0.0.1,localhost,::1"
            map["no_proxy"] = "127.0.0.1,localhost,::1"
        }
        return map
    }

    private suspend fun runInsideLinux(command: String, extraEnv: Map<String, String>): Int =
        withContext(Dispatchers.IO) {
            lastDiagnosticError = null
            try {
                val pb = buildProcessBuilder(command, extraEnv)
                val proc = pb.redirectErrorStream(true).start()
                activeProcess = proc
                proc.inputStream.bufferedReader().forEachLine { line ->
                    extractDiagnosticError(line)?.let { lastDiagnosticError = it }
                    appendLog(line)
                }
                val exit = proc.waitFor()
                activeProcess = null
                exit
            } catch (e: Exception) {
                activeProcess = null
                lastDiagnosticError = e.message ?: "Gagal menjalankan proses Linux"
                appendLog("ERROR eksekusi Linux: ${e.message}")
                -1
            }
        }

    private fun buildProcessBuilder(command: String, extraEnv: Map<String, String>): ProcessBuilder {
        val s = settingsRepository.current
        val rootPath = activeRootfsPath()
        return if (s.linuxRuntimeMode == LinuxRuntimeMode.PROOT) {
            val nativeDir = context.applicationInfo.nativeLibraryDir
            val cmd = buildProotCommand(
                nativeLibDir = nativeDir,
                rootfsDir = rootPath,
                workspaceDir = workspaceDir.absolutePath,
                shellCommand = command,
                extraEnv = extraEnv
            )
            ProcessBuilder(cmd).also { pb ->
                pb.directory(context.filesDir)
                val env = pb.environment()
                buildProotEnv(
                    nativeLibDir = nativeDir,
                    tmpDir = prootTmpDir.absolutePath,
                    noSeccomp = s.prootNoSeccomp
                ).forEach { (k, v) -> env[k] = v }
            }
        } else {
            val su = EnvironmentManager.findSuBinary() ?: "su"
            val dnsList = readActiveDnsServers()
            val cmd = buildChrootCommand(
                suBin = su,
                rootfsDir = rootPath,
                workspaceDir = workspaceDir.absolutePath,
                shellCommand = command,
                extraEnv = extraEnv,
                dnsServers = dnsList
            )
            ProcessBuilder(cmd)
        }
    }

    private fun beginTask(title: String, pct: Int) {
        _state.update { it.copy(busy = true, currentTask = title, progressPct = pct, lastError = null) }
        appendLog("→ $title")
    }

    private fun finishTask(message: String) {
        _state.update { it.copy(busy = false, currentTask = "", progressPct = 100, lastError = null) }
        appendLog("✓ $message")
    }

    private fun failTask(message: String) {
        _state.update { it.copy(busy = false, currentTask = "", progressPct = 0, lastError = message) }
        appendLog("✗ $message")
    }

    fun appendLog(rawLine: String) {
        val line = rawLine.trimEnd('\r', '\n')
        if (line.isEmpty()) return
        // Avoid accidentally echoing generated API server key or provider API keys in logs
        val secrets = buildList {
            val apiServer = vault.getSecret(SettingsRepository.KEY_LINUX_API_SERVER_KEY)
            if (apiServer.isNotBlank()) add(apiServer)
            addAll(cachedSecrets)
        }
        val sanitized = UbuntuProviderConfigBuilder.redactSecrets(line, secrets)
        val stamped = "[${timeFmt.format(Date())}] $sanitized"
        _logs.update { current ->
            if (current.size >= UbuntuConstants.MAX_LOG_LINES) {
                current.drop(current.size - UbuntuConstants.MAX_LOG_LINES + 1) + stamped
            } else {
                current + stamped
            }
        }
    }

    private fun readFreeSpaceMb(dir: File): Long = runCatching {
        val stat = StatFs(dir.absolutePath)
        stat.availableBytes / (1024L * 1024L)
    }.getOrDefault(0L)

    companion object {
        private val VALID_IP_REGEX = Regex("^[0-9a-fA-F.:]+$")
        const val COMMON_TOOLS_CMD = "apt-get update && apt-get install -y curl unzip zstd jq less file htop"

        fun sanitizeHttpProxy(raw: String): String {
            val clean = raw.trim().trimEnd('/')
            if (clean.isEmpty()) return ""
            if (clean.any { it.isWhitespace() } || '@' in clean) return ""
            val lower = clean.lowercase()
            if (!lower.startsWith("http://") && !lower.startsWith("https://")) return ""
            val uri = runCatching { java.net.URI(clean) }.getOrNull() ?: return ""
            val host = uri.host?.takeIf { it.isNotBlank() } ?: return ""
            if (uri.port !in -1..65535 || uri.port == 0) return ""
            val scheme = uri.scheme.lowercase()
            val portPart = if (uri.port > 0) ":${uri.port}" else ""
            return "$scheme://$host$portPart"
        }

        fun shellQuote(value: String): String = "'" + value.replace("'", "'\"'\"'") + "'"

        fun generateApiServerKey(): String {
            val bytes = ByteArray(24)
            SecureRandom().nextBytes(bytes)
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun orderDnsServers(rawServers: List<String>): List<String> {
            val clean = rawServers.map { it.trim() }.filter { VALID_IP_REGEX.matches(it) }
            val ipv4 = clean.filter { '.' in it }
            val ipv6 = clean.filter { ':' in it }
            val fallbacks = listOf("8.8.8.8", "1.1.1.1", "9.9.9.9")
            return (ipv4 + fallbacks + ipv6).distinct()
        }

        fun formatResolvConf(dnsServers: List<String>): String = buildString {
            orderDnsServers(dnsServers).forEach { ns -> append("nameserver ").append(ns).append('\n') }
            append("options timeout:2 attempts:2 single-request\n")
        }

        fun extractDiagnosticError(line: String): String? {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return null
            val lower = trimmed.lowercase()
            val matches = lower.startsWith("fatal:") ||
                lower.startsWith("error:") ||
                lower.startsWith("curl:") ||
                "unable to access" in lower ||
                "could not resolve" in lower ||
                "certificate verification failed" in lower ||
                "gnutls_handshake" in lower ||
                "failed to connect" in lower ||
                "permission denied" in lower ||
                "no such file or directory" in lower
            return if (matches) trimmed.take(220) else null
        }

        fun isSafeChrootDeletePath(rawPath: String): Boolean {
            val clean = rawPath.trim().trimEnd('/')
            if (clean.length < 12) return false
            val forbidden = setOf("/", "/data", "/data/local", "/system", "/sdcard", "/storage", "/vendor")
            if (clean in forbidden) return false
            return clean.startsWith("/data/local/") && !clean.contains("..")
        }

        fun providerEnvVar(provider: ProviderConfig): String? =
            UbuntuProviderConfigBuilder.resolveEnvKeyName(provider)

        fun buildProotCommand(
            nativeLibDir: String,
            rootfsDir: String,
            workspaceDir: String,
            shellCommand: String,
            extraEnv: Map<String, String> = emptyMap()
        ): List<String> = buildList {
            add("$nativeLibDir/libproot.so")
            add("--link2symlink")
            add("--kill-on-exit")
            add("-0")
            add("-r"); add(rootfsDir)
            add("-b"); add("/dev")
            add("-b"); add("/proc")
            add("-b"); add("/sys")
            add("-b"); add("$workspaceDir:/workspace")
            add("-w"); add("/root")
            add("/usr/bin/env")
            add("-i")
            add("HOME=/root")
            add("USER=root")
            add("TERM=xterm-256color")
            add("LANG=C.UTF-8")
            add("LC_ALL=C.UTF-8")
            add("PATH=/root/.local/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin")
            extraEnv.forEach { (k, v) -> add("$k=$v") }
            add("/bin/bash")
            add("-c")
            add(shellCommand)
        }

        fun buildProotEnv(
            nativeLibDir: String,
            tmpDir: String,
            noSeccomp: Boolean,
            extraEnv: Map<String, String> = emptyMap()
        ): Map<String, String> = buildMap {
            put("PROOT_LOADER", "$nativeLibDir/libproot-loader.so")
            put("PROOT_TMP_DIR", tmpDir)
            put("LD_LIBRARY_PATH", nativeLibDir)
            if (noSeccomp) put("PROOT_NO_SECCOMP", "1")
            putAll(extraEnv)
        }

        fun buildChrootCommand(
            suBin: String,
            rootfsDir: String,
            workspaceDir: String,
            shellCommand: String,
            extraEnv: Map<String, String> = emptyMap(),
            dnsServers: List<String> = emptyList()
        ): List<String> {
            val r = shellQuote(rootfsDir)
            val w = shellQuote(workspaceDir)
            val envAssignments = extraEnv.entries.joinToString(" ") { (k, v) ->
                "$k=${shellQuote(v)}"
            }
            val resolvEsc = shellQuote(formatResolvConf(dnsServers))
            val script = buildString {
                append("mkdir -p $r/proc $r/sys $r/dev $r/dev/pts $r/workspace $r/etc && ")
                append("mountpoint -q $r/proc || mount -t proc proc $r/proc; ")
                append("mountpoint -q $r/sys || mount -t sysfs sysfs $r/sys; ")
                append("mountpoint -q $r/dev || mount -o bind /dev $r/dev; ")
                append("mountpoint -q $r/dev/pts || mount -t devpts devpts $r/dev/pts; ")
                append("mountpoint -q $r/workspace || mount -o bind $w $r/workspace; ")
                append("rm -f $r/etc/resolv.conf && printf '%s' $resolvEsc > $r/etc/resolv.conf; ")
                append("grep -q '127.0.0.1' $r/etc/hosts 2>/dev/null || { rm -f $r/etc/hosts; printf '127.0.0.1 localhost\\n::1 localhost ip6-localhost ip6-loopback\\n' > $r/etc/hosts; }; ")
                append("chroot $r /usr/bin/env -i HOME=/root USER=root TERM=xterm-256color LANG=C.UTF-8 LC_ALL=C.UTF-8 ")
                append("PATH=/root/.local/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin ")
                if (envAssignments.isNotEmpty()) append("$envAssignments ")
                append("/bin/bash -c ${shellQuote(shellCommand)}")
            }
            return listOf(suBin, "-c", script)
        }

        fun buildChrootUnmountScript(rootfsDir: String): String {
            val r = shellQuote(rootfsDir)
            return listOf("workspace", "dev/pts", "dev", "sys", "proc").joinToString("; ") { m ->
                "mountpoint -q $r/$m && (umount $r/$m || umount -l $r/$m) || true"
            }
        }
    }
}
