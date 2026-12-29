package com.hermes.nativeagent.core.desktop

import com.hermes.nativeagent.data.model.LibraryItem
import com.hermes.nativeagent.data.model.LibraryKind
import com.hermes.nativeagent.data.model.MessageRole
import com.hermes.nativeagent.data.model.UiMessage
import java.io.File

/**
 * Indexes generated code blocks, inline diffs, markdown notes, and workspace files into
 * the Hermes Desktop Library view without requiring separate storage tables.
 */
object LibraryExtractor {

    private val FENCED_CODE_REGEX = Regex("```([a-zA-Z0-9_+-]*)\\s*\\n([\\s\\S]*?)```")
    private val HEADING_REGEX = Regex("(?m)^#{1,3}\\s+(.+)$")

    fun extractFromMessages(
        messages: List<UiMessage>,
        sessionTitles: Map<String, String> = emptyMap()
    ): List<LibraryItem> {
        val out = mutableListOf<LibraryItem>()
        for (msg in messages) {
            val sTitle = sessionTitles[msg.sessionId].orEmpty().ifBlank { "Chat" }

            // 1. Inline diffs from tool traces
            msg.toolTraces.forEachIndexed { idx, trace ->
                val diff = trace.diffPreview?.trim().orEmpty()
                if (diff.isNotEmpty()) {
                    out += LibraryItem(
                        id = "diff_${msg.id}_$idx",
                        kind = LibraryKind.DIFF,
                        title = "${trace.name} patch",
                        language = "diff",
                        content = diff,
                        sourceSessionId = msg.sessionId,
                        sourceTitle = sTitle,
                        createdAt = msg.createdAt
                    )
                }
            }

            if (msg.role != MessageRole.ASSISTANT || msg.content.isBlank()) continue

            // 2. Fenced code blocks
            FENCED_CODE_REGEX.findAll(msg.content).forEachIndexed { idx, match ->
                val lang = match.groupValues[1].trim().ifBlank { "text" }
                val body = match.groupValues[2].trimEnd()
                if (body.length >= 24) {
                    val firstLine = body.lineSequence().firstOrNull()?.trim().orEmpty().take(48)
                    out += LibraryItem(
                        id = "code_${msg.id}_$idx",
                        kind = LibraryKind.CODE,
                        title = firstLine.ifBlank { "Snippet $lang" },
                        language = lang,
                        content = body,
                        sourceSessionId = msg.sessionId,
                        sourceTitle = sTitle,
                        createdAt = msg.createdAt
                    )
                }
            }

            // 3. Substantial markdown documents (has heading & >= 220 chars)
            val heading = HEADING_REGEX.find(msg.content)?.groupValues?.getOrNull(1)?.trim()
            if (heading != null && msg.content.length >= 220) {
                out += LibraryItem(
                    id = "doc_${msg.id}",
                    kind = LibraryKind.DOC,
                    title = heading.take(60),
                    language = "markdown",
                    content = msg.content,
                    sourceSessionId = msg.sessionId,
                    sourceTitle = sTitle,
                    createdAt = msg.createdAt
                )
            }
        }
        return out.sortedByDescending { it.createdAt }
    }

    fun extractFromWorkspace(workspaceDir: File, maxFiles: Int = 60): List<LibraryItem> {
        if (!workspaceDir.exists()) return emptyList()
        return workspaceDir.walkTopDown()
            .maxDepth(4)
            .filter { it.isFile && !it.name.startsWith(".") && it.length() <= 128_000L }
            .sortedByDescending { it.lastModified() }
            .take(maxFiles)
            .map { file ->
                val rel = file.relativeTo(workspaceDir).path
                val ext = file.extension.lowercase()
                val preview = runCatching {
                    if (ext in BINARY_EXTS) "[File biner: ${file.length()} bytes]"
                    else file.readText(Charsets.UTF_8).take(12_000)
                }.getOrDefault("[Tidak dapat membaca file]")
                LibraryItem(
                    id = "file_${rel.hashCode()}",
                    kind = LibraryKind.FILE,
                    title = rel,
                    language = ext.ifBlank { "file" },
                    content = preview,
                    sourceSessionId = null,
                    sourceTitle = "workspace",
                    createdAt = file.lastModified()
                )
            }.toList()
    }

    private val BINARY_EXTS = setOf("png", "jpg", "jpeg", "webp", "gif", "zip", "gz", "tar", "apk", "so", "pdf")
}
