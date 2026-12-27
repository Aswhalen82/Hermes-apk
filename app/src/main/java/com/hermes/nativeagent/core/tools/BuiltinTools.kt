package com.hermes.nativeagent.core.tools

import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.hermes.nativeagent.core.memory.MemoryManager
import com.hermes.nativeagent.core.skills.SkillManager
import com.hermes.nativeagent.data.model.CronJob
import com.hermes.nativeagent.data.model.RiskLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

interface CronToolBridge {
    fun list(): List<CronJob>
    fun create(title: String, prompt: String, intervalMinutes: Long): CronJob
    fun delete(idOrTitle: String): Boolean
}

object BuiltinTools {

    fun registerAll(
        context: Context,
        registry: ToolRegistry,
        workspaceDir: File,
        memoryManager: MemoryManager,
        skillManager: SkillManager,
        cronBridge: CronToolBridge,
        httpClient: OkHttpClient
    ) {
        if (!workspaceDir.exists()) workspaceDir.mkdirs()

        // --- Memory Tools ---
        registry.register(simpleTool(
            name = "memory_read",
            description = "Baca dokumen memori Hermes (SOUL.md, USER.md, atau MEMORY.md).",
            risk = RiskLevel.SAFE,
            props = mapOf("file" to strProp("Nama file: SOUL.md, USER.md, atau MEMORY.md")),
            required = listOf("file")
        ) { args ->
            val file = args.str("file")
            ToolResult(memoryManager.read(file).ifBlank { "(kosong)" })
        })

        registry.register(object : AgentTool {
            override val name = "memory_append"
            override val description = "Tambahkan fakta atau preferensi baru ke MEMORY.md atau USER.md."
            override val riskLevel = RiskLevel.SAFE
            override val parametersSchema = schema(
                mapOf(
                    "file" to strProp("MEMORY.md atau USER.md"),
                    "note" to strProp("Fakta/preferensi singkat yang ingin diingat")
                ),
                listOf("file", "note")
            )
            override fun summarizeCall(args: JsonObject) = "Simpan memori ke ${args.str("file")}"
            override suspend fun execute(args: JsonObject): ToolResult {
                val file = args.str("file").ifBlank { MemoryManager.FILE_MEMORY }
                val note = args.str("note")
                if (note.isBlank()) return ToolResult("Parameter 'note' kosong.", isError = true)
                val diff = memoryManager.append(file, note)
                return ToolResult("Memori diperbarui di $file.\n$diff", diffPreview = diff)
            }
        })

        registry.register(simpleTool(
            name = "memory_search",
            description = "Cari kata kunci di seluruh dokumen memori Hermes (SOUL, USER, MEMORY).",
            risk = RiskLevel.SAFE,
            props = mapOf("query" to strProp("Kata kunci pencarian")),
            required = listOf("query")
        ) { args ->
            ToolResult(memoryManager.search(args.str("query")))
        })

        // --- Skill Tools ---
        registry.register(simpleTool(
            name = "skill_list",
            description = "Daftar semua skill Hermes yang tersedia.",
            risk = RiskLevel.SAFE,
            props = emptyMap(),
            required = emptyList()
        ) {
            ToolResult(skillManager.buildIndexSummary())
        })

        registry.register(simpleTool(
            name = "skill_read",
            description = "Baca isi lengkap instruksi sebuah skill (SKILL.md).",
            risk = RiskLevel.SAFE,
            props = mapOf("name" to strProp("Slug atau nama skill")),
            required = listOf("name")
        ) { args ->
            val skill = skillManager.getSkill(args.str("name"))
                ?: return@simpleTool ToolResult("Skill '${args.str("name")}' tidak ditemukan.", isError = true)
            ToolResult("# ${skill.name} (${skill.slug})\n${skill.description}\n\n${skill.body}")
        })

        registry.register(object : AgentTool {
            override val name = "skill_save"
            override val description = "Simpan atau perbarui skill reusable (self-improvement loop Hermes)."
            override val riskLevel = RiskLevel.MODERATE
            override val parametersSchema = schema(
                mapOf(
                    "name" to strProp("Nama skill singkat"),
                    "description" to strProp("Kapan skill ini digunakan"),
                    "tags" to buildJsonObject {
                        put("type", "array")
                        put("items", buildJsonObject { put("type", "string") })
                    },
                    "body" to strProp("Langkah-langkah instruksi dalam Markdown")
                ),
                listOf("name", "description", "body")
            )
            override fun summarizeCall(args: JsonObject) = "Simpan skill '${args.str("name")}'"
            override suspend fun execute(args: JsonObject): ToolResult {
                val tags = (args["tags"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
                val saved = skillManager.saveSkill(
                    name = args.str("name"),
                    description = args.str("description"),
                    tags = tags,
                    body = args.str("body")
                )
                return ToolResult("Skill '${saved.name}' disimpan sebagai `${saved.slug}.md`.")
            }
        })

        // --- Workspace File Tools ---
        registry.register(simpleTool(
            name = "file_list",
            description = "Daftar file di dalam workspace lokal Hermes.",
            risk = RiskLevel.SAFE,
            props = mapOf("path" to strProp("Subdirektori relatif (kosong = root workspace)")),
            required = emptyList()
        ) { args ->
            val target = safeWorkspaceFile(workspaceDir, args.str("path"))
            if (!target.exists()) return@simpleTool ToolResult("Path tidak ditemukan.", isError = true)
            if (target.isFile) return@simpleTool ToolResult("${target.name} (${target.length()} B)")
            val items = target.listFiles().orEmpty().sortedBy { it.name.lowercase() }
            if (items.isEmpty()) ToolResult("(direktori kosong)")
            else ToolResult(items.joinToString("\n") {
                val tag = if (it.isDirectory) "[DIR]" else "[FILE ${it.length()}B]"
                "$tag ${it.relativeTo(workspaceDir).path}"
            })
        })

        registry.register(simpleTool(
            name = "file_read",
            description = "Baca isi file teks dari workspace lokal Hermes.",
            risk = RiskLevel.SAFE,
            props = mapOf("path" to strProp("Path relatif di dalam workspace")),
            required = listOf("path")
        ) { args ->
            val target = safeWorkspaceFile(workspaceDir, args.str("path"))
            if (!target.exists() || !target.isFile) {
                return@simpleTool ToolResult("File tidak ditemukan: ${args.str("path")}", isError = true)
            }
            ToolResult(target.readText().take(MAX_FILE_READ))
        })

        registry.register(object : AgentTool {
            override val name = "file_write"
            override val description = "Tulis atau buat file teks di workspace lokal Hermes."
            override val riskLevel = RiskLevel.MODERATE
            override val parametersSchema = schema(
                mapOf(
                    "path" to strProp("Path relatif di dalam workspace"),
                    "content" to strProp("Isi teks yang akan ditulis")
                ),
                listOf("path", "content")
            )
            override fun summarizeCall(args: JsonObject) = "Tulis file ${args.str("path")}"
            override suspend fun execute(args: JsonObject): ToolResult {
                val target = safeWorkspaceFile(workspaceDir, args.str("path"))
                val old = if (target.exists() && target.isFile) target.readText() else ""
                target.parentFile?.mkdirs()
                val content = args.str("content")
                target.writeText(content)
                val diff = MemoryManager.computeDiff(old, content)
                return ToolResult("File '${target.relativeTo(workspaceDir).path}' disimpan (${content.length} karakter).", diffPreview = diff)
            }
        })

        registry.register(object : AgentTool {
            override val name = "file_delete"
            override val description = "Hapus file dari workspace lokal Hermes."
            override val riskLevel = RiskLevel.DANGEROUS
            override val parametersSchema = schema(
                mapOf("path" to strProp("Path relatif di dalam workspace")),
                listOf("path")
            )
            override fun summarizeCall(args: JsonObject) = "Hapus file ${args.str("path")}"
            override suspend fun execute(args: JsonObject): ToolResult {
                val target = safeWorkspaceFile(workspaceDir, args.str("path"))
                if (!target.exists()) return ToolResult("File tidak ada.", isError = true)
                val ok = target.deleteRecursively()
                return ToolResult(if (ok) "Berhasil dihapus: ${args.str("path")}" else "Gagal menghapus.", isError = !ok)
            }
        })

        // --- Shell Execution Tools ---
        registry.register(object : AgentTool {
            override val name = "shell_exec"
            override val description = "Jalankan perintah shell Android standar (`sh -c`) di dalam direktori workspace (tanpa root)."
            override val riskLevel = RiskLevel.DANGEROUS
            override val parametersSchema = schema(
                mapOf("command" to strProp("Perintah shell untuk dijalankan")),
                listOf("command")
            )
            override fun summarizeCall(args: JsonObject) = "sh -c ${args.str("command").take(80)}"
            override suspend fun execute(args: JsonObject): ToolResult =
                runShellCommand(listOf("sh", "-c", args.str("command")), workspaceDir)
        })

        registry.register(object : AgentTool {
            override val name = "root_shell_exec"
            override val description = "Jalankan perintah dengan hak ROOT (`su -c`). Hanya aktif jika pengguna menyalakan opsi Root di Pengaturan."
            override val riskLevel = RiskLevel.DANGEROUS
            override val isRootOnly = true
            override val parametersSchema = schema(
                mapOf("command" to strProp("Perintah shell root")),
                listOf("command")
            )
            override fun summarizeCall(args: JsonObject) = "su -c ${args.str("command").take(80)}"
            override suspend fun execute(args: JsonObject): ToolResult =
                runShellCommand(listOf("su", "-c", args.str("command")), workspaceDir)
        })

        // --- Web Tools ---
        registry.register(simpleTool(
            name = "web_search",
            description = "Cari informasi terbaru di web menggunakan DuckDuckGo Lite (tanpa API key).",
            risk = RiskLevel.SAFE,
            props = mapOf(
                "query" to strProp("Kata kunci pencarian"),
                "limit" to buildJsonObject {
                    put("type", "integer")
                    put("description", "Jumlah hasil maksimal (default 5)")
                }
            ),
            required = listOf("query")
        ) { args ->
            val q = args.str("query")
            val limit = (args["limit"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 5).coerceIn(1, 10)
            duckDuckGoSearch(httpClient, q, limit)
        })

        registry.register(simpleTool(
            name = "web_fetch",
            description = "Ambil konten teks bersih dari sebuah URL HTTP/HTTPS.",
            risk = RiskLevel.SAFE,
            props = mapOf("url" to strProp("URL lengkap (https://...)")),
            required = listOf("url")
        ) { args ->
            fetchCleanUrl(httpClient, args.str("url"))
        })

        // --- Android Device Tools ---
        registry.register(simpleTool(
            name = "device_info",
            description = "Dapatkan informasi baterai, RAM, penyimpanan, versi Android, dan koneksi jaringan HP.",
            risk = RiskLevel.SAFE,
            props = emptyMap(),
            required = emptyList()
        ) {
            ToolResult(collectDeviceInfo(context))
        })

        registry.register(simpleTool(
            name = "clipboard_read",
            description = "Baca teks dari clipboard Android saat ini.",
            risk = RiskLevel.MODERATE,
            props = emptyMap(),
            required = emptyList()
        ) {
            withContext(Dispatchers.Main) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val text = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                ToolResult(if (text.isBlank()) "(clipboard kosong)" else text.take(4000))
            }
        })

        registry.register(simpleTool(
            name = "clipboard_write",
            description = "Salin teks ke clipboard Android.",
            risk = RiskLevel.MODERATE,
            props = mapOf("text" to strProp("Teks yang akan disalin")),
            required = listOf("text")
        ) { args ->
            withContext(Dispatchers.Main) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Hermes", args.str("text")))
                ToolResult("Teks berhasil disalin ke clipboard.")
            }
        })

        registry.register(object : AgentTool {
            override val name = "android_open_url"
            override val description = "Buka tautan URL di browser atau aplikasi default Android."
            override val riskLevel = RiskLevel.MODERATE
            override val parametersSchema = schema(
                mapOf("url" to strProp("URL https:// atau intent URI")),
                listOf("url")
            )
            override fun summarizeCall(args: JsonObject) = "Buka URL ${args.str("url").take(60)}"
            override suspend fun execute(args: JsonObject): ToolResult = withContext(Dispatchers.Main) {
                val url = args.str("url").trim()
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    ToolResult("Membuka $url")
                }.getOrElse { ToolResult("Gagal membuka URL: ${it.message}", isError = true) }
            }
        })

        // --- Cron Tools ---
        registry.register(simpleTool(
            name = "cron_list",
            description = "Lihat daftar tugas terjadwal (cron) yang aktif di Hermes.",
            risk = RiskLevel.SAFE,
            props = emptyMap(),
            required = emptyList()
        ) {
            val jobs = cronBridge.list()
            if (jobs.isEmpty()) ToolResult("Belum ada tugas terjadwal.")
            else ToolResult(jobs.joinToString("\n") {
                "- [${it.id.take(8)}] ${it.title} (tiap ${it.intervalMinutes} mnt, aktif=${it.enabled}): ${it.prompt}"
            })
        })

        registry.register(object : AgentTool {
            override val name = "cron_schedule"
            override val description = "Buat tugas terjadwal berkala (minimal interval 15 menit karena kebijakan Android WorkManager)."
            override val riskLevel = RiskLevel.MODERATE
            override val parametersSchema = schema(
                mapOf(
                    "title" to strProp("Judul singkat tugas"),
                    "prompt" to strProp("Instruksi yang akan dijalankan Hermes secara otomatis"),
                    "interval_minutes" to buildJsonObject {
                        put("type", "integer")
                        put("description", "Interval menit (>= 15)")
                    }
                ),
                listOf("title", "prompt", "interval_minutes")
            )
            override fun summarizeCall(args: JsonObject) =
                "Jadwalkan '${args.str("title")}' tiap ${args["interval_minutes"]?.jsonPrimitive?.contentOrNull ?: "?"} mnt"
            override suspend fun execute(args: JsonObject): ToolResult {
                val interval = (args["interval_minutes"]?.jsonPrimitive?.longOrNull ?: 60L).coerceAtLeast(15L)
                val job = cronBridge.create(args.str("title"), args.str("prompt"), interval)
                return ToolResult("Tugas terjadwal dibuat: '${job.title}' (id=${job.id.take(8)}, tiap $interval menit).")
            }
        })

        registry.register(simpleTool(
            name = "cron_delete",
            description = "Hapus tugas terjadwal berdasarkan ID atau judul.",
            risk = RiskLevel.MODERATE,
            props = mapOf("target" to strProp("ID atau judul tugas")),
            required = listOf("target")
        ) { args ->
            val ok = cronBridge.delete(args.str("target"))
            ToolResult(if (ok) "Tugas dihapus." else "Tugas tidak ditemukan.", isError = !ok)
        })
    }

    private fun safeWorkspaceFile(workspaceDir: File, rawPath: String): File {
        val cleaned = rawPath.trim().trimStart('/')
        val base = workspaceDir.canonicalFile
        val target = if (cleaned.isEmpty()) base else File(base, cleaned).canonicalFile
        if (target.path != base.path && !target.path.startsWith(base.path + File.separator)) {
            throw SecurityException("Akses path di luar workspace ditolak: $rawPath")
        }
        return target
    }

    private suspend fun runShellCommand(command: List<String>, workDir: File): ToolResult =
        withContext(Dispatchers.IO) {
            try {
                val pb = ProcessBuilder(command)
                    .directory(workDir)
                    .redirectErrorStream(true)
                val proc = pb.start()
                val finished = proc.waitFor(25, TimeUnit.SECONDS)
                if (!finished) {
                    proc.destroyForcibly()
                    return@withContext ToolResult("Timeout (>25 detik), proses dihentikan.", isError = true)
                }
                val output = proc.inputStream.bufferedReader().readText().take(MAX_SHELL_OUTPUT)
                val code = proc.exitValue()
                val summary = "[exit=$code]\n${output.ifBlank { "(tidak ada output)" }}"
                ToolResult(summary, isError = code != 0)
            } catch (e: Exception) {
                ToolResult("Gagal menjalankan perintah: ${e.message}", isError = true)
            }
        }

    private suspend fun duckDuckGoSearch(
        client: OkHttpClient,
        query: String,
        limit: Int
    ): ToolResult = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext ToolResult("Query kosong.", isError = true)
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://html.duckduckgo.com/html/?q=$encoded"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) HermesNative/1.0")
                .build()
            val html = client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext ToolResult("HTTP ${res.code} dari DuckDuckGo.", isError = true)
                res.body?.string().orEmpty()
            }
            val linkRegex = Regex("""<a[^>]*class="result__a"[^>]*href="([^"]+)"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
            val snippetRegex = Regex("""<a[^>]*class="result__snippet"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
            val links = linkRegex.findAll(html).take(limit).toList()
            val snippets = snippetRegex.findAll(html).take(limit).toList()

            if (links.isEmpty()) {
                return@withContext ToolResult("Tidak ada hasil ditemukan untuk \"$query\".")
            }

            val formatted = links.mapIndexed { idx, m ->
                val rawHref = m.groupValues[1]
                val cleanUrl = extractDdgUrl(rawHref)
                val title = stripHtml(m.groupValues[2])
                val snip = snippets.getOrNull(idx)?.groupValues?.get(1)?.let(::stripHtml).orEmpty()
                "${idx + 1}. $title\n   URL: $cleanUrl\n   $snip"
            }.joinToString("\n\n")
            ToolResult(formatted)
        } catch (e: Exception) {
            ToolResult("Pencarian gagal: ${e.message}", isError = true)
        }
    }

    private fun extractDdgUrl(href: String): String {
        val uddg = Regex("""[?&]uddg=([^&]+)""").find(href)?.groupValues?.get(1)
        return if (uddg != null) runCatching { URLDecoder.decode(uddg, "UTF-8") }.getOrDefault(href)
        else href
    }

    private suspend fun fetchCleanUrl(client: OkHttpClient, rawUrl: String): ToolResult =
        withContext(Dispatchers.IO) {
            val url = rawUrl.trim()
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                return@withContext ToolResult("URL harus diawali http:// atau https://", isError = true)
            }
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) HermesNative/1.0")
                    .build()
                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) {
                        return@withContext ToolResult("HTTP ${res.code} saat mengambil $url", isError = true)
                    }
                    val body = res.body?.string().orEmpty()
                    val contentType = res.header("Content-Type").orEmpty()
                    val text = if (contentType.contains("html", ignoreCase = true) || body.trimStart().startsWith("<")) {
                        stripHtml(body)
                    } else body
                    ToolResult(text.take(MAX_WEB_FETCH).ifBlank { "(halaman kosong)" })
                }
            } catch (e: Exception) {
                ToolResult("Gagal mengambil URL: ${e.message}", isError = true)
            }
        }

    private fun stripHtml(html: String): String = html
        .replace(Regex("""<(script|style|noscript)[^>]*>.*?</\1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
        .replace(Regex("""<br\s*/?>|</p>|</div>|</li>|</h[1-6]>""", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("""<[^>]+>"""), " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&nbsp;", " ")
        .replace(Regex("""[ \t]+"""), " ")
        .replace(Regex("""\n{3,}"""), "\n\n")
        .trim()

    private fun collectDeviceInfo(context: Context): String {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val charging = when (batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Mengisi daya"
            BatteryManager.BATTERY_STATUS_FULL -> "Penuh"
            else -> "Tidak mengisi"
        }

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val availRamMb = mi.availMem / (1024 * 1024)
        val totalRamMb = mi.totalMem / (1024 * 1024)

        val stat = StatFs(Environment.getDataDirectory().path)
        val freeGb = (stat.availableBytes.toDouble() / (1024 * 1024 * 1024))
        val totalGb = (stat.totalBytes.toDouble() / (1024 * 1024 * 1024))

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        val net = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Seluler"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Terhubung"
        }

        return buildString {
            appendLine("Perangkat: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("ABI: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
            appendLine("Baterai: $pct% ($charging)")
            appendLine("RAM: $availRamMb MB tersedia / $totalRamMb MB total")
            appendLine("Penyimpanan internal: ${"%.1f".format(freeGb)} GB bebas / ${"%.1f".format(totalGb)} GB total")
            appendLine("Jaringan: $net")
        }.trim()
    }

    private fun simpleTool(
        name: String,
        description: String,
        risk: RiskLevel,
        props: Map<String, JsonObject>,
        required: List<String>,
        runner: suspend (JsonObject) -> ToolResult
    ): AgentTool = object : AgentTool {
        override val name = name
        override val description = description
        override val riskLevel = risk
        override val parametersSchema = schema(props, required)
        override suspend fun execute(args: JsonObject) = runner(args)
    }

    private fun strProp(desc: String): JsonObject = buildJsonObject {
        put("type", "string")
        put("description", desc)
    }

    private fun schema(props: Map<String, JsonObject>, required: List<String>): JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            props.forEach { (k, v) -> put(k, v) }
        })
        if (required.isNotEmpty()) {
            put("required", buildJsonArray { required.forEach { add(JsonPrimitive(it)) } })
        }
    }

    private fun JsonObject.str(key: String): String =
        this[key]?.jsonPrimitive?.contentOrNull.orEmpty()

    private const val MAX_FILE_READ = 12_000
    private const val MAX_SHELL_OUTPUT = 10_000
    private const val MAX_WEB_FETCH = 12_000
}
