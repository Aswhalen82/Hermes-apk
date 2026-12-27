package com.hermes.nativeagent.core.memory

import com.hermes.nativeagent.data.model.MemoryDocument
import java.io.File

/**
 * File-backed Hermes persistent memory store managing SOUL.md, USER.md, and MEMORY.md.
 * Computes compact unified-style diffs so every agent memory update is auditable inline.
 */
class MemoryManager(private val memoryDir: File) {

    init {
        if (!memoryDir.exists()) memoryDir.mkdirs()
        ensureDefaults()
    }

    private fun ensureDefaults() {
        val soul = File(memoryDir, FILE_SOUL)
        if (!soul.exists()) soul.writeText(DEFAULT_SOUL)
        val user = File(memoryDir, FILE_USER)
        if (!user.exists()) user.writeText(DEFAULT_USER)
        val mem = File(memoryDir, FILE_MEMORY)
        if (!mem.exists()) mem.writeText(DEFAULT_MEMORY)
    }

    fun listDocuments(): List<MemoryDocument> = KNOWN_FILES.map { (fileName, title) ->
        val f = File(memoryDir, fileName)
        MemoryDocument(
            fileName = fileName,
            title = title,
            content = if (f.exists()) f.readText() else "",
            updatedAt = if (f.exists()) f.lastModified() else 0L
        )
    }

    fun read(fileName: String): String {
        val safe = resolveSafe(fileName)
        return if (safe.exists()) safe.readText() else ""
    }

    /** Writes full content and returns a compact diff string against the previous version. */
    fun write(fileName: String, newContent: String): String {
        val safe = resolveSafe(fileName)
        val oldContent = if (safe.exists()) safe.readText() else ""
        safe.writeText(newContent)
        return computeDiff(oldContent, newContent)
    }

    /** Appends a single fact/note line and returns the unified diff preview. */
    fun append(fileName: String, note: String): String {
        val oldContent = read(fileName)
        val cleanNote = note.trim()
        val updated = if (oldContent.isBlank()) {
            cleanNote
        } else {
            oldContent.trimEnd() + "\n- $cleanNote"
        }
        return write(fileName, updated + "\n")
    }

    fun search(query: String): String {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return "Query kosong."
        val matches = mutableListOf<String>()
        listDocuments().forEach { doc ->
            doc.content.lines().forEachIndexed { idx, line ->
                if (line.lowercase().contains(q)) {
                    matches += "[${doc.fileName}:${idx + 1}] $line"
                }
            }
        }
        return if (matches.isEmpty()) "Tidak ada hasil untuk \"$query\"." else matches.joinToString("\n")
    }

    private fun resolveSafe(fileName: String): File {
        val normalized = fileName.trim().uppercase().let {
            when (it) {
                "SOUL", "SOUL.MD" -> FILE_SOUL
                "USER", "USER.MD" -> FILE_USER
                "MEMORY", "MEMORY.MD" -> FILE_MEMORY
                else -> {
                    val base = File(fileName).name
                    if (base.isBlank() || !base.endsWith(".md", ignoreCase = true)) {
                        throw IllegalArgumentException("Nama file memori tidak valid: $fileName")
                    }
                    base
                }
            }
        }
        return File(memoryDir, normalized)
    }

    companion object {
        const val FILE_SOUL = "SOUL.md"
        const val FILE_USER = "USER.md"
        const val FILE_MEMORY = "MEMORY.md"

        val KNOWN_FILES = listOf(
            FILE_SOUL to "SOUL.md (Identitas & Gaya)",
            FILE_USER to "USER.md (Profil Pengguna)",
            FILE_MEMORY to "MEMORY.md (Memori Jangka Panjang)"
        )

        val DEFAULT_SOUL = """
            You are Hermes Agent running natively on Android.
            Be direct, pragmatic, and concise: match the weight of your answer to the question.
            No filler phrases, no narrating obvious steps. When unsure, state uncertainty plainly.
            Use tools when real data, files, memory, web info, or actions are needed — never fabricate outputs.
            Respect user approval boundaries and explain risky actions clearly before executing them.
        """.trimIndent() + "\n"

        val DEFAULT_USER = """
            # Profil Pengguna
            - Bahasa utama: Indonesia (atau ikuti bahasa pesan pengguna)
            - Perangkat: Android native app
        """.trimIndent() + "\n"

        val DEFAULT_MEMORY = """
            # Memori Hermes
            (Catatan penting, preferensi, dan fakta yang dipelajari lintas sesi akan tersimpan di sini.)
        """.trimIndent() + "\n"

        fun computeDiff(oldText: String, newText: String, maxLines: Int = 24): String {
            val oldLines = oldText.trimEnd('\n').lines().filterNot { oldText.isEmpty() }
            val newLines = newText.trimEnd('\n').lines().filterNot { newText.isEmpty() }
            val oldSet = oldLines.toMutableList()
            val diff = mutableListOf<String>()

            // Simple readable line diff preserving order for typical memory edits
            for (line in newLines) {
                val idx = oldSet.indexOf(line)
                if (idx >= 0) {
                    oldSet.removeAt(idx)
                } else {
                    diff += "+ $line"
                }
            }
            for (removed in oldSet) {
                diff += "- $removed"
            }
            return if (diff.isEmpty()) {
                "(tidak ada perubahan)"
            } else if (diff.size > maxLines) {
                diff.take(maxLines).joinToString("\n") + "\n… (+${diff.size - maxLines} baris lagi)"
            } else {
                diff.joinToString("\n")
            }
        }
    }
}
