package com.hermes.nativeagent.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.data.model.AccentSwatch
import com.hermes.nativeagent.data.model.SkinPreset

data class HermesExtendedColors(
    val border: Color,
    val borderStrong: Color,
    val codeBg: Color,
    val cardElevated: Color,
    val cardSubtle: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val userBubble: Color,
    val userBubbleBorder: Color,
    val assistantSurface: Color,
    val textMuted: Color,
    val textDim: Color,
    val accentGlow: Color
)

private val NousDarkExt = HermesExtendedColors(
    border = Color(0xFF30363D),
    borderStrong = Color(0xFF424A53),
    codeBg = Color(0xFF0A0D12),
    cardElevated = Color(0xFF161B22),
    cardSubtle = Color(0xFF11161D),
    success = Color(0xFF3FB950),
    successSoft = Color(0xFF0F2618),
    warning = Color(0xFFD29922),
    warningSoft = Color(0xFF2B210B),
    danger = Color(0xFFF85149),
    dangerSoft = Color(0xFF2D1417),
    userBubble = Color(0xFF16243A),
    userBubbleBorder = Color(0xFF294670),
    assistantSurface = Color(0xFF0D1117),
    textMuted = Color(0xFF8B949E),
    textDim = Color(0xFF636E7B),
    accentGlow = Color(0x332F81F7)
)

private val NoirOledExt = HermesExtendedColors(
    border = Color(0xFF1F2329),
    borderStrong = Color(0xFF313742),
    codeBg = Color(0xFF060709),
    cardElevated = Color(0xFF0D0F13),
    cardSubtle = Color(0xFF080A0D),
    success = Color(0xFF34D399),
    successSoft = Color(0xFF0B221B),
    warning = Color(0xFFFBBF24),
    warningSoft = Color(0xFF251D0A),
    danger = Color(0xFFF87171),
    dangerSoft = Color(0xFF271115),
    userBubble = Color(0xFF141820),
    userBubbleBorder = Color(0xFF2C3444),
    assistantSurface = Color(0xFF000000),
    textMuted = Color(0xFF8B95A5),
    textDim = Color(0xFF5D6675),
    accentGlow = Color(0x2E2F81F7)
)

private val CatppuccinExt = HermesExtendedColors(
    border = Color(0xFF313244),
    borderStrong = Color(0xFF45475A),
    codeBg = Color(0xFF11111B),
    cardElevated = Color(0xFF1E1E2E),
    cardSubtle = Color(0xFF181825),
    success = Color(0xFFA6E3A1),
    successSoft = Color(0xFF1E2D24),
    warning = Color(0xFFF9E2AF),
    warningSoft = Color(0xFF2D271E),
    danger = Color(0xFFF38BA8),
    dangerSoft = Color(0xFF301E28),
    userBubble = Color(0xFF26273B),
    userBubbleBorder = Color(0xFF45475A),
    assistantSurface = Color(0xFF181825),
    textMuted = Color(0xFFA6ADC8),
    textDim = Color(0xFF7F849C),
    accentGlow = Color(0x33CBA6F7)
)

private val ClassicAmberExt = HermesExtendedColors(
    border = Color(0xFF1F2734),
    borderStrong = Color(0xFF2E3A4E),
    codeBg = Color(0xFF0A0E14),
    cardElevated = Color(0xFF121721),
    cardSubtle = Color(0xFF0F141C),
    success = Color(0xFF34D399),
    successSoft = Color(0xFF0D261F),
    warning = Color(0xFFFBBF24),
    warningSoft = Color(0xFF29200F),
    danger = Color(0xFFF87171),
    dangerSoft = Color(0xFF2B1418),
    userBubble = Color(0xFF241C10),
    userBubbleBorder = Color(0xFF4F3B1A),
    assistantSurface = Color(0xFF0D1118),
    textMuted = Color(0xFF94A1B5),
    textDim = Color(0xFF667389),
    accentGlow = Color(0x33F0B443)
)

private val GitHubLightExt = HermesExtendedColors(
    border = Color(0xFFD0D7DE),
    borderStrong = Color(0xFFAFB8C1),
    codeBg = Color(0xFFF6F8FA),
    cardElevated = Color(0xFFFFFFFF),
    cardSubtle = Color(0xFFF6F8FA),
    success = Color(0xFF1A7F37),
    successSoft = Color(0xFFDAFBE1),
    warning = Color(0xFF9A6700),
    warningSoft = Color(0xFFFFF8C5),
    danger = Color(0xFFCF222E),
    dangerSoft = Color(0xFFFFEBE9),
    userBubble = Color(0xFFEBF2FC),
    userBubbleBorder = Color(0xFFC2D7F8),
    assistantSurface = Color(0xFFFFFFFF),
    textMuted = Color(0xFF57606A),
    textDim = Color(0xFF8C959F),
    accentGlow = Color(0x220053FD)
)

val LocalHermesColors = staticCompositionLocalOf { NousDarkExt }

private val HermesTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.5).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.5.sp,
        lineHeight = 22.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.5.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

private fun resolveAccent(preset: SkinPreset, swatch: AccentSwatch): Color {
    if (swatch == AccentSwatch.THEME) {
        return when (preset) {
            SkinPreset.NOUS_DARK -> Color(0xFF2F81F7)
            SkinPreset.NOIR_OLED -> Color(0xFF3B82F6)
            SkinPreset.CATPPUCCIN -> Color(0xFFCBA6F7)
            SkinPreset.CLASSIC_AMBER -> Color(0xFFF0B443)
            SkinPreset.GITHUB_LIGHT -> Color(0xFF0053FD)
        }
    }
    return Color(if (preset.isDark) swatch.darkHex else swatch.lightHex)
}

@Composable
fun HermesTheme(
    skinPreset: SkinPreset = SkinPreset.NOUS_DARK,
    accentSwatch: AccentSwatch = AccentSwatch.NOUS,
    content: @Composable () -> Unit
) {
    val accent = resolveAccent(skinPreset, accentSwatch)
    val onAccent = if (accent.luminance() > 0.55f) Color(0xFF0E1117) else Color(0xFFFFFFFF)

    val (bg, surface, surfaceVar, onBg, onMuted, baseExt) = when (skinPreset) {
        SkinPreset.NOUS_DARK -> ThemeTuple(
            Color(0xFF0D1117), Color(0xFF010409), Color(0xFF161B22),
            Color(0xFFE6EDF3), Color(0xFF8B949E), NousDarkExt
        )
        SkinPreset.NOIR_OLED -> ThemeTuple(
            Color(0xFF000000), Color(0xFF050608), Color(0xFF0D0F13),
            Color(0xFFF1F5F9), Color(0xFF8B95A5), NoirOledExt
        )
        SkinPreset.CATPPUCCIN -> ThemeTuple(
            Color(0xFF1E1E2E), Color(0xFF181825), Color(0xFF242438),
            Color(0xFFCDD6F4), Color(0xFFA6ADC8), CatppuccinExt
        )
        SkinPreset.CLASSIC_AMBER -> ThemeTuple(
            Color(0xFF07090D), Color(0xFF0C1016), Color(0xFF161C27),
            Color(0xFFF1F5FB), Color(0xFFA7B3C6), ClassicAmberExt
        )
        SkinPreset.GITHUB_LIGHT -> ThemeTuple(
            Color(0xFFFFFFFF), Color(0xFFF6F8FA), Color(0xFFEAEEF2),
            Color(0xFF1F2328), Color(0xFF57606A), GitHubLightExt
        )
    }

    val containerAlpha = if (skinPreset.isDark) 0.18f else 0.12f
    val accentContainer = blendOver(surface, accent, containerAlpha)
    val ext = baseExt.copy(
        accentGlow = accent.copy(alpha = if (skinPreset.isDark) 0.24f else 0.15f),
        userBubble = blendOver(bg, accent, if (skinPreset.isDark) 0.14f else 0.09f),
        userBubbleBorder = blendOver(baseExt.border, accent, if (skinPreset.isDark) 0.35f else 0.28f)
    )

    val scheme = if (skinPreset.isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = Color(0xFFF1F5FB),
            secondary = accent.copy(alpha = 0.85f),
            onSecondary = onAccent,
            background = bg,
            onBackground = onBg,
            surface = surface,
            onSurface = onBg,
            surfaceVariant = surfaceVar,
            onSurfaceVariant = onMuted,
            outline = baseExt.border,
            error = baseExt.danger,
            onError = Color(0xFF1A0608)
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = onBg,
            secondary = accent.copy(alpha = 0.85f),
            onSecondary = onAccent,
            background = bg,
            onBackground = onBg,
            surface = surface,
            onSurface = onBg,
            surfaceVariant = surfaceVar,
            onSurfaceVariant = onMuted,
            outline = baseExt.border,
            error = baseExt.danger,
            onError = Color.White
        )
    }

    CompositionLocalProvider(LocalHermesColors provides ext) {
        MaterialTheme(
            colorScheme = scheme,
            typography = HermesTypography,
            content = content
        )
    }
}

private data class ThemeTuple(
    val bg: Color,
    val surface: Color,
    val surfaceVar: Color,
    val onBg: Color,
    val onMuted: Color,
    val ext: HermesExtendedColors
)

private fun blendOver(base: Color, overlay: Color, alpha: Float): Color {
    val inv = 1f - alpha
    return Color(
        red = base.red * inv + overlay.red * alpha,
        green = base.green * inv + overlay.green * alpha,
        blue = base.blue * inv + overlay.blue * alpha,
        alpha = 1f
    )
}

object HermesTokens {
    val colors: HermesExtendedColors
        @Composable get() = LocalHermesColors.current
}
