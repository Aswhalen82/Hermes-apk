package com.hermes.nativeagent.core.tools

/**
 * Friendly human-readable labels for Hermes tools (parity with upstream `tools/tool_labels.py`).
 */
object ToolLabels {
    private val known = mapOf(
        "memory_read" to ("Memori" to "baca"),
        "memory_append" to ("Memori" to "simpan"),
        "memory_replace" to ("Memori" to "perbarui"),
        "memory_remove" to ("Memori" to "hapus"),
        "memory_search" to ("Memori" to "cari"),
        "skill_list" to ("Skill" to "daftar"),
        "skill_read" to ("Skill" to "baca"),
        "skill_save" to ("Skill" to "simpan"),
        "file_list" to ("File" to "daftar"),
        "file_read" to ("File" to "baca"),
        "file_write" to ("File" to "tulis"),
        "file_patch" to ("File" to "patch"),
        "file_delete" to ("File" to "hapus"),
        "shell_exec" to ("Terminal" to "jalankan"),
        "root_shell_exec" to ("Root" to "jalankan"),
        "web_search" to ("Web" to "cari"),
        "web_fetch" to ("Web" to "buka"),
        "device_info" to ("Perangkat" to "cek status"),
        "clipboard_read" to ("Clipboard" to "baca"),
        "clipboard_write" to ("Clipboard" to "salin"),
        "android_open_url" to ("Android" to "buka tautan"),
        "cron_list" to ("Cron" to "daftar"),
        "cron_schedule" to ("Cron" to "jadwalkan"),
        "cron_delete" to ("Cron" to "hapus"),
        "todo_write" to ("Todo" to "perbarui rencana"),
        "todo_read" to ("Todo" to "lihat rencana"),
        "clarify" to ("Klarifikasi" to "tanya pengguna"),
        "session_search" to ("Sesi" to "cari riwayat"),
        "delegate_task" to ("Sub-Agent" to "delegasikan tugas"),
        "shell_bg_start" to ("Proses" to "mulai background"),
        "process_list" to ("Proses" to "daftar"),
        "process_log" to ("Proses" to "baca log"),
        "process_kill" to ("Proses" to "hentikan"),
        "file_search" to ("File" to "cari nama"),
        "file_grep" to ("File" to "cari isi")
    )

    fun format(toolName: String): Pair<String, String> {
        known[toolName]?.let { return it }
        if (toolName.startsWith("mcp_")) {
            val rest = toolName.removePrefix("mcp_")
            val server = rest.substringBefore('_').replaceFirstChar { it.uppercase() }
            val action = rest.substringAfter('_', rest).replace('_', ' ')
            return "MCP · $server" to action
        }
        val words = toolName.split('_').filter { it.isNotBlank() }
        return if (words.size >= 2) {
            words.first().replaceFirstChar { it.uppercase() } to words.drop(1).joinToString(" ")
        } else {
            toolName to "eksekusi"
        }
    }
}
