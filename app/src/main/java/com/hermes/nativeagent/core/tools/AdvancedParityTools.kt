package com.hermes.nativeagent.core.tools

import com.hermes.nativeagent.core.env.EnvironmentManager
import com.hermes.nativeagent.core.env.ExecutionProfile
import com.hermes.nativeagent.data.model.RiskLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RuntimeShellPolicy(
    val profile: ExecutionProfile,
    val rootEnabled: Boolean,
    val chrootPath: String,
    val rootAlwaysConfirm: Boolean
)

/**
 * Registers background process tools, workspace search/grep, and profile-aware shell execution.
 */
object AdvancedParityTools {

    fun registerAll(
        registry: ToolRegistry,
        workspaceDir: File,
        processRegistry: ProcessRegistry,
        shellPolicySupplier: () -> RuntimeShellPolicy
    ) {
        // Override shell_exec so it transparently honors Non-Root Sandbox / Root su / Root Chroot.
        registry.register(object : AgentTool {
            override val name = "shell_exec"
            override val description = "Jalankan perintah shell sesuai profil aktif (Non-Root sandbox, Root su, atau Root Chroot Linux)."
            override val riskLevel = RiskLevel.DANGEROUS
            override val isRootOnly get() = shellPolicySupplier().let {
                it.rootAlwaysConfirm && it.rootEnabled && it.profile != ExecutionProfile.NON_ROOT_SANDBOX
            }
            override val parametersSchema = objSchema(
                mapOf("command" to strProp("Perintah shell untuk dijalankan")),
                listOf("command")
            )
            override fun summarizeCall(args: JsonObject): String {
                val p = shellPolicySupplier()
                val tag = when {
                    !p.rootEnabled || p.profile == ExecutionProfile.NON_ROOT_SANDBOX -> "sh"
                    p.profile == ExecutionProfile.ROOT_CHROOT -> "chroot"
                    else -> "su"
                }
                return "$tag: ${args.str("command").take(75)}"
            }

            override suspend fun execute(args: JsonObject): ToolResult = withContext(Dispatchers.IO) {
                val p = shellPolicySupplier()
                val cmdList = EnvironmentManager.buildShellCommand(
                    rawCommand = args.str("command"),
                    profile = p.profile,
                    rootEnabled = p.rootEnabled,
                    chrootPath = p.chrootPath
                )
                try {
                    val proc = ProcessBuilder(cmdList)
                        .directory(workspaceDir)
                        .redirectErrorStream(true)
                        .start()
                    val finished = proc.waitFor(30, java.util.concurrent.TimeUnit.SECONDS)
                    if (!finished) {
                        proc.destroyForcibly()
                        return@withContext ToolResult("Timeout (>30 dtk). Gunakan `shell_bg_start` untuk tugas lama.", isError = true)
                    }
                    val out = proc.inputStream.bufferedReader().readText().take(10_000)
                    val code = proc.exitValue()
                    ToolResult("[exit=$code]\n${out.ifBlank { "(tidak ada output)" }}", isError = code != 0)
                } catch (e: Exception) {
                    ToolResult("Gagal menjalankan shell: ${e.message}", isError = true)
                }
            }
        })

        // Background process tools
        registry.register(object : AgentTool {
            override val name = "shell_bg_start"
            override val description = "Mulai perintah shell jangka panjang di background dan kembalikan ID proses."
            override val riskLevel = RiskLevel.DANGEROUS
            override val isRootOnly get() = shellPolicySupplier().let {
                it.rootAlwaysConfirm && it.rootEnabled && it.profile != ExecutionProfile.NON_ROOT_SANDBOX
            }
            override val parametersSchema = objSchema(
                mapOf("command" to strProp("Perintah background")),
                listOf("command")
            )
            override fun summarizeCall(args: JsonObject) = "BG: ${args.str("command").take(70)}"
            override suspend fun execute(args: JsonObject): ToolResult = withContext(Dispatchers.IO) {
                val p = shellPolicySupplier()
                val raw = args.str("command")
                val cmdList = EnvironmentManager.buildShellCommand(raw, p.profile, p.rootEnabled, p.chrootPath)
                runCatching {
                    val info = processRegistry.start(
                        commandLabel = raw,
                        commandList = cmdList,
                        workDir = workspaceDir,
                        isRoot = p.rootEnabled && p.profile != ExecutionProfile.NON_ROOT_SANDBOX
                    )
                    ToolResult("Proses background dimulai: id=`${info.id}` (root=${info.isRoot})")
                }.getOrElse { ToolResult("Gagal memulai proses: ${it.message}", isError = true) }
            }
        })

        registry.register(object : AgentTool {
            override val name = "process_list"
            override val description = "Lihat daftar proses shell background beserta statusnya."
            override val riskLevel = RiskLevel.SAFE
            override val parametersSchema = objSchema(emptyMap(), emptyList())
            override suspend fun execute(args: JsonObject): ToolResult {
                val items = processRegistry.list()
                if (items.isEmpty()) return ToolResult("Tidak ada proses background.")
                val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                return ToolResult(items.joinToString("\n") { p ->
                    val status = if (p.alive) "AKTIF" else "SELESAI (exit=${p.exitCode})"
                    "- `${p.id}` [$status${if (p.isRoot) " ROOT" else ""}] ${fmt.format(Date(p.startedAt))}: ${p.command.take(70)}"
                })
            }
        })

        registry.register(object : AgentTool {
            override val name = "process_log"
            override val description = "Ambil baris output terbaru dari proses background berdasarkan ID."
            override val riskLevel = RiskLevel.SAFE
            override val parametersSchema = objSchema(
                mapOf(
                    "id" to strProp("ID proses (mis. bg_a1b2c3)"),
                    "tail" to buildJsonObject { put("type", "integer") }
                ),
                listOf("id")
            )
            override suspend fun execute(args: JsonObject): ToolResult {
                val tail = args["tail"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 60
                val log = processRegistry.readLog(args.str("id"), tail)
                    ?: return ToolResult("Proses '${args.str("id")}' tidak ditemukan.", isError = true)
                return ToolResult(log)
            }
        })

        registry.register(object : AgentTool {
            override val name = "process_kill"
            override val description = "Hentikan proses shell background berdasarkan ID."
            override val riskLevel = RiskLevel.MODERATE
            override val parametersSchema = objSchema(
                mapOf("id" to strProp("ID proses")),
                listOf("id")
            )
            override suspend fun execute(args: JsonObject): ToolResult {
                val ok = processRegistry.kill(args.str("id"))
                return ToolResult(if (ok) "Proses dihentikan." else "ID tidak ditemukan.", isError = !ok)
            }
        })

        // Workspace file search & regex grep
        registry.register(object : AgentTool {
            override val name = "file_search"
            override val description = "Cari file berdasarkan nama atau substring di dalam workspace lokal."
            override val riskLevel = RiskLevel.SAFE
            override val parametersSchema = objSchema(
                mapOf("query" to strProp("Nama atau potongan nama file")),
                listOf("query")
            )
            override suspend fun execute(args: JsonObject): ToolResult = withContext(Dispatchers.IO) {
                val q = args.str("query").trim().lowercase()
                val matches = workspaceDir.walkTopDown()
                    .filter { it.isFile && (q.isEmpty() || it.name.lowercase().contains(q) || it.relativeTo(workspaceDir).path.lowercase().contains(q)) }
                    .take(50)
                    .map { it.relativeTo(workspaceDir).path }
                    .toList()
                ToolResult(if (matches.isEmpty()) "Tidak ada file cocok dengan \"$q\"." else matches.joinToString("\n"))
            }
        })

        registry.register(object : AgentTool {
            override val name = "file_grep"
            override val description = "Cari isi teks atau regex di seluruh file teks dalam workspace."
            override val riskLevel = RiskLevel.SAFE
            override val parametersSchema = objSchema(
                mapOf(
                    "pattern" to strProp("Teks atau regex"),
                    "case_sensitive" to buildJsonObject { put("type", "boolean") }
                ),
                listOf("pattern")
            )
            override suspend fun execute(args: JsonObject): ToolResult = withContext(Dispatchers.IO) {
                val pat = args.str("pattern")
                if (pat.isBlank()) return@withContext ToolResult("Pattern kosong.", isError = true)
                val sensitive = args["case_sensitive"]?.jsonPrimitive?.contentOrNull == "true"
                val regex = runCatching {
                    if (sensitive) Regex(pat) else Regex(pat, RegexOption.IGNORE_CASE)
                }.getOrElse { Regex(Regex.escape(pat), RegexOption.IGNORE_CASE) }

                val hits = mutableListOf<String>()
                workspaceDir.walkTopDown().filter { it.isFile && it.length() < 512_000 }.forEach { file ->
                    if (hits.size >= 40) return@forEach
                    runCatching {
                        val rel = file.relativeTo(workspaceDir).path
                        file.useLines { seq ->
                            seq.forEachIndexed { idx, line ->
                                if (hits.size < 40 && regex.containsMatchIn(line)) {
                                    hits += "$rel:${idx + 1}: ${line.take(140)}"
                                }
                            }
                        }
                    }
                }
                ToolResult(if (hits.isEmpty()) "Tidak ditemukan kecocokan untuk \"$pat\"." else hits.joinToString("\n"))
            }
        })
    }

    private fun strProp(desc: String): JsonObject = buildJsonObject {
        put("type", "string")
        put("description", desc)
    }

    private fun objSchema(props: Map<String, JsonObject>, required: List<String>): JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject { props.forEach { (k, v) -> put(k, v) } })
        if (required.isNotEmpty()) {
            put("required", buildJsonArray { required.forEach { add(JsonPrimitive(it)) } })
        }
    }

    private fun JsonObject.str(key: String): String =
        this[key]?.jsonPrimitive?.contentOrNull.orEmpty()
}
