package com.hermes.nativeagent.core.agent

import com.hermes.nativeagent.data.model.MessageRole
import com.hermes.nativeagent.data.model.UiMessage

/**
 * Estimates prompt token budget and compacts older conversation turns into a concise checkpoint
 * summary (parity with upstream `context_compressor.py` and `/compress`).
 */
object ContextCompressor {

    const val DEFAULT_TRIGGER_TOKENS = 18_000
    const val DEFAULT_KEEP_RECENT = 8

    fun estimateTokens(text: String): Int =
        ((text.length + 3) / 4).coerceAtLeast(if (text.isBlank()) 0 else 1)

    fun estimateHistoryTokens(messages: List<UiMessage>): Int = messages.sumOf { msg ->
        estimateTokens(msg.content) +
            estimateTokens(msg.reasoning) +
            msg.toolTraces.sumOf { estimateTokens(it.argumentsJson) + estimateTokens(it.output) } + 4
    }

    fun shouldCompress(messages: List<UiMessage>, thresholdTokens: Int = DEFAULT_TRIGGER_TOKENS): Boolean =
        messages.size > DEFAULT_KEEP_RECENT + 2 && estimateHistoryTokens(messages) >= thresholdTokens

    /**
     * Builds a deterministic local compaction prompt covering earlier messages so compression can
     * work cleanly either through the active LLM or via fast local bullet fallback.
     */
    fun buildSummaryPrompt(olderMessages: List<UiMessage>): String = buildString {
        appendLine("Ringkas percakapan sebelumnya secara padat dan faktual dalam bullet points (bahasa yang sama dengan percakapan).")
        appendLine("Pertahankan: keputusan, preferensi pengguna, nama file/path, hasil tool penting, dan tugas yang belum selesai.")
        appendLine("Jangan menambahkan spekulasi atau basa-basi.")
        appendLine()
        olderMessages.forEach { msg ->
            val role = when (msg.role) {
                MessageRole.USER -> "USER"
                MessageRole.ASSISTANT -> "HERMES"
                MessageRole.SYSTEM -> "CHECKPOINT"
                MessageRole.TOOL -> "TOOL"
            }
            appendLine("[$role] ${msg.content.take(700)}")
            msg.toolTraces.take(4).forEach { trace ->
                appendLine("  -> tool ${trace.name} (${trace.status}): ${trace.output.take(180).replace('\n', ' ')}")
            }
        }
    }

    fun buildLocalFallbackSummary(olderMessages: List<UiMessage>): String = buildString {
        appendLine("Ringkasan konteks (${olderMessages.size} pesan dikompresi):")
        olderMessages
            .filter { it.role == MessageRole.USER || it.role == MessageRole.ASSISTANT }
            .takeLast(12)
            .forEach { msg ->
                val who = if (msg.role == MessageRole.USER) "User" else "Hermes"
                val line = msg.content.lineSequence().firstOrNull { it.isNotBlank() }?.take(140).orEmpty()
                if (line.isNotBlank()) appendLine("- $who: $line")
            }
    }.trim()

    fun splitForCompression(
        messages: List<UiMessage>,
        keepRecent: Int = DEFAULT_KEEP_RECENT
    ): Pair<List<UiMessage>, List<UiMessage>> {
        if (messages.size <= keepRecent) return emptyList<UiMessage>() to messages
        val cut = (messages.size - keepRecent).coerceAtLeast(1)
        return messages.subList(0, cut) to messages.subList(cut, messages.size)
    }

    fun formatTokenCount(tokens: Int): String = when {
        tokens >= 1_000 -> "${"%.1f".format(tokens / 1000.0)}k"
        else -> "$tokens"
    }
}
