package com.hermes.nativeagent.core.tools

import com.hermes.nativeagent.core.llm.LlmEvent
import com.hermes.nativeagent.core.llm.LlmMessage
import com.hermes.nativeagent.core.llm.LlmRequest
import com.hermes.nativeagent.core.llm.ProviderRouter
import com.hermes.nativeagent.core.memory.MemoryManager
import com.hermes.nativeagent.data.model.RiskLevel
import com.hermes.nativeagent.data.model.TodoItem
import com.hermes.nativeagent.data.model.TodoStatus
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import java.util.UUID

interface SessionSearchBridge {
    fun search(query: String, limit: Int): String
}

/**
 * Registers Hermes Agent's signature parity tools:
 * todo_write/read, clarify, session_search, file_patch, memory_replace/remove, delegate_task.
 */
object HermesParityTools {

    fun registerAll(
        registry: ToolRegistry,
        workspaceDir: File,
        memoryManager: MemoryManager,
        todoStore: TodoStore,
        clarifyGate: ClarifyGate,
        sessionSearchBridge: SessionSearchBridge,
        providerRouter: ProviderRouter
    ) {
        // --- Todo Checklist ---
        registry.register(object : AgentTool {
            override val name = "todo_write"
            override val description = "Buat atau perbarui daftar rencana tugas bertahap untuk sesi saat ini agar progres terlihat jelas di UI."
            override val riskLevel = RiskLevel.SAFE
            override val parametersSchema = buildJsonObject {
                put("type", "object")
                put("properties", buildJsonObject {
                    put("items", buildJsonObject {
                        put("type", "array")
                        put("description", "Daftar item rencana lengkap")
                        put("items", buildJsonObject {
                            put("type", "object")
                            put("properties", buildJsonObject {
                                put("title", buildJsonObject { put("type", "string") })
                                put("status", buildJsonObject {
                                    put("type", "string")
                                    put("enum", buildJsonArray {
                                        add(JsonPrimitive("pending"))
                                        add(JsonPrimitive("in_progress"))
                                        add(JsonPrimitive("done"))
                                    })
                                })
                            })
                            put("required", buildJsonArray {
                                add(JsonPrimitive("title"))
                                add(JsonPrimitive("status"))
                            })
                        })
                    })
                })
                put("required", buildJsonArray { add(JsonPrimitive("items")) })
            }
            override fun summarizeCall(args: JsonObject) = "Perbarui rencana tugas"
            override suspend fun execute(args: JsonObject): ToolResult {
                val arr = args["items"] as? JsonArray
                    ?: return ToolResult("Parameter 'items' harus array.", isError = true)
                val parsed = arr.mapIndexedNotNull { idx, el ->
                    val obj = el as? JsonObject ?: return@mapIndexedNotNull null
                    val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (title.isEmpty()) return@mapIndexedNotNull null
                    val st = when (obj["status"]?.jsonPrimitive?.contentOrNull?.lowercase()) {
                        "done", "completed" -> TodoStatus.DONE
                        "in_progress", "active" -> TodoStatus.IN_PROGRESS
                        else -> TodoStatus.PENDING
                    }
                    TodoItem(id = "${idx + 1}_${UUID.randomUUID().toString().take(4)}", title = title, status = st)
                }
                todoStore.replace(parsed)
                val formatted = if (parsed.isEmpty()) "(daftar tugas dikosongkan)"
                else parsed.joinToString("\n") { item ->
                    val box = when (item.status) {
                        TodoStatus.DONE -> "[x]"
                        TodoStatus.IN_PROGRESS -> "[~]"
                        TodoStatus.PENDING -> "[ ]"
                    }
                    "$box ${item.title}"
                }
                return ToolResult(formatted)
            }
        })

        registry.register(object : AgentTool {
            override val name = "todo_read"
            override val description = "Baca daftar rencana tugas sesi saat ini."
            override val riskLevel = RiskLevel.SAFE
            override val parametersSchema = buildJsonObject {
                put("type", "object")
                put("properties", buildJsonObject {})
            }
            override suspend fun execute(args: JsonObject): ToolResult {
                val items = todoStore.list()
                if (items.isEmpty()) return ToolResult("(belum ada rencana tugas)")
                return ToolResult(items.joinToString("\n") { "[${it.status.symbol}] ${it.title}" })
            }
        })

        // --- Interactive Clarify ---
        registry.register(object : AgentTool {
            override val name = "clarify"
            override val description = "Minta klarifikasi singkat dari pengguna dengan opsi tombol pilihan langsung di dalam chat ketika permintaan ambigu."
            override val riskLevel = RiskLevel.SAFE
            override val parametersSchema = buildJsonObject {
                put("type", "object")
                put("properties", buildJsonObject {
                    put("question", buildJsonObject {
                        put("type", "string")
                        put("description", "Pertanyaan singkat yang jelas")
                    })
                    put("options", buildJsonObject {
                        put("type", "array")
                        put("description", "2–5 opsi jawaban singkat")
                        put("items", buildJsonObject { put("type", "string") })
                    })
                })
                put("required", buildJsonArray { add(JsonPrimitive("question")) })
            }
            override fun summarizeCall(args: JsonObject) = args["question"]?.jsonPrimitive?.contentOrNull?.take(60) ?: "Tanya pengguna"
            override suspend fun execute(args: JsonObject): ToolResult {
                val q = args["question"]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (q.isBlank()) return ToolResult("Parameter 'question' kosong.", isError = true)
                val opts = (args["options"] as? JsonArray)
                    ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                    .orEmpty()
                val reply = clarifyGate.ask(q, opts)
                return ToolResult("Jawaban pengguna: $reply")
            }
        })

        // --- Session Search ---
        registry.register(object : AgentTool {
            override val name = "session_search"
            override val description = "Cari kata kunci di seluruh riwayat percakapan lintas sesi yang tersimpan di perangkat."
            override val riskLevel = RiskLevel.SAFE
            override val parametersSchema = buildJsonObject {
                put("type", "object")
                put("properties", buildJsonObject {
                    put("query", buildJsonObject { put("type", "string") })
                    put("limit", buildJsonObject { put("type", "integer") })
                })
                put("required", buildJsonArray { add(JsonPrimitive("query")) })
            }
            override suspend fun execute(args: JsonObject): ToolResult {
                val query = args["query"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val limit = (args["limit"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 8).coerceIn(1, 20)
                return ToolResult(sessionSearchBridge.search(query, limit))
            }
        })

        // --- Targeted File Patch ---
        registry.register(object : AgentTool {
            override val name = "file_patch"
            override val description = "Ganti potongan teks spesifik di dalam file workspace tanpa menimpa seluruh file."
            override val riskLevel = RiskLevel.MODERATE
            override val parametersSchema = buildJsonObject {
                put("type", "object")
                put("properties", buildJsonObject {
                    put("path", buildJsonObject { put("type", "string") })
                    put("find", buildJsonObject { put("type", "string") })
                    put("replace", buildJsonObject { put("type", "string") })
                })
                put("required", buildJsonArray {
                    add(JsonPrimitive("path"))
                    add(JsonPrimitive("find"))
                    add(JsonPrimitive("replace"))
                })
            }
            override fun summarizeCall(args: JsonObject) = "Patch ${args["path"]?.jsonPrimitive?.contentOrNull.orEmpty()}"
            override suspend fun execute(args: JsonObject): ToolResult {
                val rawPath = args["path"]?.jsonPrimitive?.contentOrNull.orEmpty().trim().trimStart('/')
                val find = args["find"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val replace = args["replace"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val base = workspaceDir.canonicalFile
                val target = File(base, rawPath).canonicalFile
                if (!target.path.startsWith(base.path + File.separator) || !target.isFile) {
                    return ToolResult("File tidak valid atau tidak ditemukan: $rawPath", isError = true)
                }
                val old = target.readText()
                if (!old.contains(find)) {
                    return ToolResult("Teks target tidak ditemukan di $rawPath.", isError = true)
                }
                val updated = old.replaceFirst(find, replace)
                target.writeText(updated)
                val diff = MemoryManager.computeDiff(old, updated)
                return ToolResult("Patch diterapkan ke $rawPath.", diffPreview = diff)
            }
        })

        // --- Memory Replace & Remove ---
        registry.register(object : AgentTool {
            override val name = "memory_replace"
            override val description = "Perbarui potongan teks lama di MEMORY.md atau USER.md."
            override val riskLevel = RiskLevel.SAFE
            override val parametersSchema = buildJsonObject {
                put("type", "object")
                put("properties", buildJsonObject {
                    put("file", buildJsonObject { put("type", "string") })
                    put("old_text", buildJsonObject { put("type", "string") })
                    put("new_text", buildJsonObject { put("type", "string") })
                })
                put("required", buildJsonArray {
                    add(JsonPrimitive("file"))
                    add(JsonPrimitive("old_text"))
                    add(JsonPrimitive("new_text"))
                })
            }
            override suspend fun execute(args: JsonObject): ToolResult {
                val file = args["file"]?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { MemoryManager.FILE_MEMORY }
                val oldText = args["old_text"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val newText = args["new_text"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val current = memoryManager.read(file)
                if (!current.contains(oldText)) {
                    return ToolResult("Teks '$oldText' tidak ditemukan di $file.", isError = true)
                }
                val diff = memoryManager.write(file, current.replaceFirst(oldText, newText))
                return ToolResult("Memori diperbarui di $file.\n$diff", diffPreview = diff)
            }
        })

        registry.register(object : AgentTool {
            override val name = "memory_remove"
            override val description = "Hapus baris atau catatan tertentu dari MEMORY.md atau USER.md."
            override val riskLevel = RiskLevel.SAFE
            override val parametersSchema = buildJsonObject {
                put("type", "object")
                put("properties", buildJsonObject {
                    put("file", buildJsonObject { put("type", "string") })
                    put("target_text", buildJsonObject { put("type", "string") })
                })
                put("required", buildJsonArray {
                    add(JsonPrimitive("file"))
                    add(JsonPrimitive("target_text"))
                })
            }
            override suspend fun execute(args: JsonObject): ToolResult {
                val file = args["file"]?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { MemoryManager.FILE_MEMORY }
                val needle = args["target_text"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                val current = memoryManager.read(file)
                val updatedLines = current.lines().filterNot { it.contains(needle, ignoreCase = true) }
                if (updatedLines.size == current.lines().size) {
                    return ToolResult("Tidak ada baris cocok dengan '$needle' di $file.", isError = true)
                }
                val diff = memoryManager.write(file, updatedLines.joinToString("\n"))
                return ToolResult("Catatan dihapus dari $file.\n$diff", diffPreview = diff)
            }
        })

        // --- Lightweight Sub-Agent Delegation ---
        registry.register(object : AgentTool {
            override val name = "delegate_task"
            override val description = "Delegasikan sub-tugas analisis/riset mandiri ke sub-agen terisolasi lalu kembalikan hasil ringkasnya."
            override val riskLevel = RiskLevel.SAFE
            override val parametersSchema = buildJsonObject {
                put("type", "object")
                put("properties", buildJsonObject {
                    put("goal", buildJsonObject {
                        put("type", "string")
                        put("description", "Instruksi fokus untuk sub-agen")
                    })
                    put("context", buildJsonObject {
                        put("type", "string")
                        put("description", "Data/konteks tambahan opsional")
                    })
                })
                put("required", buildJsonArray { add(JsonPrimitive("goal")) })
            }
            override fun summarizeCall(args: JsonObject) =
                "Delegasi: ${args["goal"]?.jsonPrimitive?.contentOrNull?.take(60).orEmpty()}"
            override suspend fun execute(args: JsonObject): ToolResult {
                val goal = args["goal"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val ctx = args["context"]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (goal.isBlank()) return ToolResult("Parameter 'goal' kosong.", isError = true)
                val prompt = if (ctx.isBlank()) goal else "$goal\n\nKonteks:\n$ctx"
                val out = StringBuilder()
                return try {
                    providerRouter.streamWithFailover(
                        request = LlmRequest(
                            messages = listOf(
                                LlmMessage("system", "Kamu adalah sub-agen fokus Hermes. Jawab padat, faktual, terstruktur tanpa basa-basi."),
                                LlmMessage("user", prompt)
                            ),
                            tools = emptyList(),
                            temperature = 0.2,
                            maxTokens = 1024
                        )
                    ) { ev ->
                        if (ev is LlmEvent.TextDelta) out.append(ev.text)
                    }
                    ToolResult(out.toString().trim().ifBlank { "(sub-agen selesai tanpa output)" })
                } catch (e: Exception) {
                    ToolResult("Sub-agen gagal: ${e.message}", isError = true)
                }
            }
        })
    }
}
