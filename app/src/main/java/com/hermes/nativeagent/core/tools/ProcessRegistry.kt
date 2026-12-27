package com.hermes.nativeagent.core.tools

import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

data class ManagedProcessInfo(
    val id: String,
    val command: String,
    val startedAt: Long,
    val alive: Boolean,
    val exitCode: Int?,
    val isRoot: Boolean
)

/**
 * Tracks long-running background shell jobs (parity with upstream `tools/process_registry.py`).
 */
class ProcessRegistry {
    private class Entry(
        val id: String,
        val command: String,
        val startedAt: Long,
        val isRoot: Boolean,
        val process: Process,
        val logBuffer: StringBuffer = StringBuffer()
    )

    private val entries = ConcurrentHashMap<String, Entry>()

    fun start(
        commandLabel: String,
        commandList: List<String>,
        workDir: File,
        isRoot: Boolean
    ): ManagedProcessInfo {
        val id = "bg_${UUID.randomUUID().toString().take(6)}"
        val proc = ProcessBuilder(commandList)
            .directory(workDir)
            .redirectErrorStream(true)
            .start()
        val entry = Entry(id, commandLabel, System.currentTimeMillis(), isRoot, proc)
        entries[id] = entry

        thread(isDaemon = true, name = "hermes-$id") {
            runCatching {
                proc.inputStream.bufferedReader().useLines { lines ->
                    lines.forEach { line ->
                        if (entry.logBuffer.length > MAX_LOG_CHARS) {
                            entry.logBuffer.delete(0, entry.logBuffer.length - MAX_LOG_CHARS / 2)
                        }
                        entry.logBuffer.append(line).append('\n')
                    }
                }
            }
        }
        return toInfo(entry)
    }

    fun list(): List<ManagedProcessInfo> =
        entries.values.sortedByDescending { it.startedAt }.map(::toInfo)

    fun readLog(id: String, tailLines: Int = 80): String? {
        val entry = entries[id] ?: return null
        val text = entry.logBuffer.toString()
        if (text.isBlank()) return "(belum ada output)"
        return text.lines().takeLast(tailLines.coerceIn(5, 300)).joinToString("\n")
    }

    fun kill(id: String): Boolean {
        val entry = entries[id] ?: return false
        if (entry.process.isAlive) {
            entry.process.destroy()
            Thread.sleep(120)
            if (entry.process.isAlive) entry.process.destroyForcibly()
        }
        return true
    }

    private fun toInfo(e: Entry): ManagedProcessInfo = ManagedProcessInfo(
        id = e.id,
        command = e.command,
        startedAt = e.startedAt,
        alive = e.process.isAlive,
        exitCode = if (e.process.isAlive) null else runCatching { e.process.exitValue() }.getOrNull(),
        isRoot = e.isRoot
    )

    companion object {
        private const val MAX_LOG_CHARS = 32_000
    }
}
