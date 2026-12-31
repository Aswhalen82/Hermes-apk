package com.hermes.nativeagent.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class TodoStatus(val symbol: String) {
    PENDING("pending"),
    IN_PROGRESS("in_progress"),
    DONE("done")
}

@Serializable
data class TodoItem(
    val id: String,
    val title: String,
    val status: TodoStatus = TodoStatus.PENDING
)

data class ClarifyRequest(
    val id: String,
    val question: String,
    val options: List<String>
)

@Serializable
enum class SkinPreset(val label: String, val subtitle: String, val isDark: Boolean) {
    SLATE_TEAL("Default (Slate Teal)", "Charcoal slate bersih dengan aksen teal khas Hermes Mobile", true),
    SLATE_LIGHT("Default Light", "Putih salju lembut dengan aksen teal kontras tinggi", false),
    MONOCHROME("Monochrome", "Abu-abu netral murni tanpa saturasi warna", true),
    GRUVBOX("Gruvbox", "Palet retro hangat bernuansa earthy", true),
    CATPPUCCIN("Catppuccin", "Mocha gelap hangat bernuansa pastel lavender", true),
    NORD("Nord", "Polar Night sejuk dengan aksen biru Frost", true),
    GARNET("Garnet", "Slate gelap dengan aksen merah garnet tegas", true),
    NOIR_OLED("AMOLED Black", "Hitam pekat murni hemat daya layar OLED", true),
    NOUS_DARK("Cosmic Navy", "Palet gelap navy resmi Hermes Desktop", true),
    CLASSIC_AMBER("Classic Amber", "Obsidian dengan aksen emas klasik", true),
    GITHUB_LIGHT("GitHub Light", "Tampilan terang bersih & kontras tinggi", false)
}

@Serializable
enum class AccentSwatch(val id: String, val label: String, val darkHex: Long, val lightHex: Long) {
    THEME("theme", "Default", 0xFF0053FD, 0xFF0053FD),
    AMBER("amber", "Amber Gold", 0xFFF0B443, 0xFFBC7B10),
    NOUS("nous", "Nous Blue", 0xFF2F81F7, 0xFF0053FD),
    GREEN("green", "GitHub Green", 0xFF2EA043, 0xFF1A7F37),
    CYAN("cyan", "Cyber Cyan", 0xFF00D5FF, 0xFF0088A8),
    VIOLET("violet", "Ultraviolet", 0xFFA371F7, 0xFF8250DF),
    PINK("pink", "Rose Pink", 0xFFE0218A, 0xFFBF1D75),
    RED("red", "Electric Red", 0xFFFF4D6D, 0xFFCF222E),
    ORANGE("orange", "Safety Orange", 0xFFFF6A00, 0xFFD95900),
    MONO("mono", "Mono", 0xFFE6EDF3, 0xFF1F2328)
}
