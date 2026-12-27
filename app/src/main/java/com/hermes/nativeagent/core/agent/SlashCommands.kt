package com.hermes.nativeagent.core.agent

/**
 * Registry of built-in Hermes slash commands for autocomplete and instant local execution.
 */
data class SlashCommandSpec(
    val command: String,
    val description: String,
    val usage: String = "/$command",
    val category: String = "Perintah"
)

object SlashCommands {
    val builtIns: List<SlashCommandSpec> = listOf(
        SlashCommandSpec("new", "Mulai sesi obrolan baru", "/new", "Sesi"),
        SlashCommandSpec("sessions", "Buka daftar & cari riwayat sesi", "/sessions", "Sesi"),
        SlashCommandSpec("fork", "Gandakan sesi saat ini ke cabang baru", "/fork", "Sesi"),
        SlashCommandSpec("rename", "Ubah judul sesi aktif", "/rename <judul>", "Sesi"),
        SlashCommandSpec("retry", "Ulangi jawaban terakhir dari Hermes", "/retry", "Sesi"),
        SlashCommandSpec("compress", "Kompres konteks lama menjadi ringkasan checkpoint", "/compress", "Memori"),
        SlashCommandSpec("todo", "Tampilkan atau bersihkan daftar rencana tugas", "/todo [clear]", "Agen"),
        SlashCommandSpec("goal", "Mode target otonom langkah panjang", "/goal <target>", "Agen"),
        SlashCommandSpec("model", "Ganti provider / model aktif", "/model", "Konfigurasi"),
        SlashCommandSpec("skin", "Ubah skin tema (nous, oled, catppuccin, amber, light)", "/skin <nama>", "Tampilan"),
        SlashCommandSpec("accent", "Ubah warna aksen (nous, amber, green, cyan, violet, pink, red, orange, mono)", "/accent <nama>", "Tampilan"),
        SlashCommandSpec("export", "Salin sesi aktif sebagai Markdown", "/export", "Sesi"),
        SlashCommandSpec("help", "Tampilkan semua perintah & cara pakai", "/help", "Info")
    )

    fun parseCommandName(input: String): String? {
        val t = input.trim()
        if (!t.startsWith("/")) return null
        return t.removePrefix("/").substringBefore(" ").lowercase().ifBlank { null }
    }

    fun parseCommandArgs(input: String): String {
        val t = input.trim()
        return if (t.contains(" ")) t.substringAfter(" ").trim() else ""
    }
}
