package com.hermes.nativeagent.core.env

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

@kotlinx.serialization.Serializable
enum class ExecutionProfile(val label: String, val description: String) {
    NON_ROOT_SANDBOX("Non-Root (Sandbox)", "Berjalan aman tanpa akses root di dalam workspace aplikasi"),
    ROOT_SU("Root (su)", "Gunakan hak akses su untuk perintah terminal pada perangkat rooted"),
    ROOT_CHROOT("Root + Chroot Linux", "Jalankan perintah di dalam rootfs Linux (Ubuntu/Debian/PocketVPS) via chroot")
}

data class RootProbeResult(
    val suBinaryPath: String?,
    val rootManager: String,
    val granted: Boolean,
    val idOutput: String,
    val chrootReady: Boolean,
    val termuxDetected: Boolean
)

/**
 * Detects device root/non-root/Termux/chroot capabilities and builds shell commands strictly
 * honoring the user's chosen ExecutionProfile and root permission toggle.
 */
object EnvironmentManager {

    private val SU_CANDIDATES = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/debug_ramdisk/su",
        "/su/bin/su",
        "/data/adb/magisk/magisk",
        "/data/adb/ksu/bin/ksud",
        "/data/adb/ap/bin/apd"
    )

    private const val TERMUX_PREFIX = "/data/data/com.termux/files/usr"

    fun findSuBinary(): String? =
        listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/debug_ramdisk/su", "/su/bin/su")
            .firstOrNull { File(it).exists() }

    fun detectRootManager(): String = when {
        File("/data/adb/ksu").exists() || File("/data/adb/ksud").exists() -> "KernelSU"
        File("/data/adb/ap").exists() || File("/data/adb/apd").exists() -> "APatch"
        File("/data/adb/magisk").exists() || File("/sbin/.magisk").exists() -> "Magisk"
        findSuBinary() != null -> "su (Generic)"
        else -> "Tidak terdeteksi"
    }

    fun isTermuxDetected(): Boolean =
        File("$TERMUX_PREFIX/bin/bash").exists() || File("$TERMUX_PREFIX/bin/sh").exists()

    fun isChrootReady(chrootPath: String): Boolean {
        val clean = chrootPath.trim()
        if (clean.isEmpty()) return false
        val root = File(clean)
        return root.isDirectory && (
            File(root, "bin/sh").exists() ||
                File(root, "bin/bash").exists() ||
                File(root, "usr/bin/env").exists()
            )
    }

    suspend fun probeEnvironment(chrootPath: String): RootProbeResult = withContext(Dispatchers.IO) {
        val suBin = findSuBinary()
        val manager = detectRootManager()
        val termux = isTermuxDetected()
        val chrootOk = isChrootReady(chrootPath)

        val (granted, idOut) = if (suBin != null || manager != "Tidak terdeteksi") {
            try {
                val cmd = listOf(suBin ?: "su", "-c", "id")
                val proc = ProcessBuilder(cmd).redirectErrorStream(true).start()
                val done = proc.waitFor(8, TimeUnit.SECONDS)
                if (!done) {
                    proc.destroyForcibly()
                    false to "Timeout saat menunggu konfirmasi root"
                } else {
                    val out = proc.inputStream.bufferedReader().readText().trim().take(200)
                    (proc.exitValue() == 0 && out.contains("uid=0")) to out.ifBlank { "exit=${proc.exitValue()}" }
                }
            } catch (e: Exception) {
                false to (e.message ?: "Gagal menjalankan su")
            }
        } else {
            false to "Perangkat tidak memiliki binary su (mode non-root)."
        }

        RootProbeResult(
            suBinaryPath = suBin,
            rootManager = manager,
            granted = granted,
            idOutput = idOut,
            chrootReady = chrootOk,
            termuxDetected = termux
        )
    }

    /**
     * Resolves the exact ProcessBuilder command list for executing a shell command under the
     * active ExecutionProfile. Falls back safely to non-root `sh` when root is disabled.
     */
    fun buildShellCommand(
        rawCommand: String,
        profile: ExecutionProfile,
        rootEnabled: Boolean,
        chrootPath: String
    ): List<String> {
        if (!rootEnabled || profile == ExecutionProfile.NON_ROOT_SANDBOX) {
            return listOf("sh", "-c", rawCommand)
        }
        val suBin = findSuBinary() ?: "su"
        return when (profile) {
            ExecutionProfile.ROOT_SU -> listOf(suBin, "-c", rawCommand)
            ExecutionProfile.ROOT_CHROOT -> {
                val safeRoot = chrootPath.trim().ifBlank { "/data/local/ubuntu" }
                val escapedRoot = safeRoot.replace("'", "'\"'\"'")
                val escapedCmd = rawCommand.replace("'", "'\"'\"'")
                val inner = "PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin " +
                    "HOME=/root TERM=xterm-256color chroot '$escapedRoot' /bin/sh -c '$escapedCmd'"
                listOf(suBin, "-c", inner)
            }
            ExecutionProfile.NON_ROOT_SANDBOX -> listOf("sh", "-c", rawCommand)
        }
    }
}
