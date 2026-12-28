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
    val drawerBg: Color,
    val composerFill: Color,
    val spectrumStart: Color,
    val spectrumEnd: Color,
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

// Exact official NousResearch/hermes-agent Portal palette (apps/desktop/src/app/redesign/tokens/).
private val NousDarkExt = HermesExtendedColors(
    border = Color(0xFF222244),
    borderStrong = Color(0xFF343461),
    codeBg = Color(0xFF08081B),
    cardElevated = Color(0xFF14142E),
    cardSubtle = Color(0xFF101026),
    drawerBg = Color(0xFF0D0D1E),
    composerFill = Color(0xFF171635),
    spectrumStart = Color(0xFFAA1515),
    spectrumEnd = Color(0xFFDDD61C),
    success = Color(0xFF00F279),
    successSoft = Color(0xFF06281A),
    warning = Color(0xFFF2C230),
    warningSoft = Color(0xFF2A2107),
    danger = Color(0xFFFF6B6B),
    dangerSoft = Color(0xFF2D1218),
    userBubble = Color(0xFF171635),
    userBubbleBorder = Color(0xFF2E2D5A),
    assistantSurface = Color(0xFF0B0B24),
    textMuted = Color(0xFFB0B0C8),
    textDim = Color(0xFF8C8CA6),
    accentGlow = Color(0x338585FF)
)

private val NoirOledExt = HermesExtendedColors(
    border = Color(0xFF1D1F28),
    borderStrong = Color(0xFF303545),
    codeBg = Color(0xFF050508),
    cardElevated = Color(0xFF0D0F14),
    cardSubtle = Color(0xFF08090C),
    drawerBg = Color(0xFF060609),
    composerFill = Color(0xFF11131A),
    spectrumStart = Color(0xFFAA1515),
    spectrumEnd = Color(0xFFDDD61C),
    success = Color(0xFF00F279),
    successSoft = Color(0xFF072116),
    warning = Color(0xFFF2C230),
    warningSoft = Color(0xFF241D08),
    danger = Color(0xFFFF6B6B),
    dangerSoft = Color(0xFF271115),
    userBubble = Color(0xFF13151D),
    userBubbleBorder = Color(0xFF272C3D),
    assistantSurface = Color(0xFF000000),
    textMuted = Color(0xFF9BA3B5),
    textDim = Color(0xFF717A8C),
    accentGlow = Color(0x2E8585FF)
)

private val CatppuccinExt = HermesExtendedColors(
    border = Color(0xFF313244),
    borderStrong = Color(0xFF45475A),
    codeBg = Color(0xFF11111B),
    cardElevated = Color(0xFF1E1E2E),
    cardSubtle = Color(0xFF181825),
    drawerBg = Color(0xFF141420),
    composerFill = Color(0xFF222236),
    spectrumStart = Color(0xFFF38BA8),
    spectrumEnd = Color(0xFFF9E2AF),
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
    textDim = Color(0xFF8388A3),
    accentGlow = Color(0x33CBA6F7)
)

private val ClassicAmberExt = HermesExtendedColors(
    border = Color(0xFF24242F),
    borderStrong = Color(0xFF383440),
    codeBg = Color(0xFF090A10),
    cardElevated = Color(0xFF13141C),
    cardSubtle = Color(0xFF0F1017),
    drawerBg = Color(0xFF0C0C12),
    composerFill = Color(0xFF191822),
    spectrumStart = Color(0xFFAA1515),
    spectrumEnd = Color(0xFFF2C230),
    success = Color(0xFF3FD68A),
    successSoft = Color(0xFF0D261F),
    warning = Color(0xFFF2C230),
    warningSoft = Color(0xFF29200F),
    danger = Color(0xFFFF6B6B),
    dangerSoft = Color(0xFF2B1418),
    userBubble = Color(0xFF211C13),
    userBubbleBorder = Color(0xFF4C3C1C),
    assistantSurface = Color(0xFF0B0C11),
    textMuted = Color(0xFFA6A39B),
    textDim = Color(0xFF7D7970),
    accentGlow = Color(0x33F2C230)
)

private val GitHubLightExt = HermesExtendedColors(
    border = Color(0xFFE0E2EC),
    borderStrong = Color(0xFFC5C9DA),
    codeBg = Color(0xFFF3F3F6),
    cardElevated = Color(0xFFFFFFFF),
    cardSubtle = Color(0xFFF5F5F9),
    drawerBg = Color(0xFFF3F3F6),
    composerFill = Color(0xFFFFFFFF),
    spectrumStart = Color(0xFFAA1515),
    spectrumEnd = Color(0xFFDDD61C),
    success = Color(0xFF007A3D),
    successSoft = Color(0xFFE6F4EC),
    warning = Color(0xFF8A4B00),
    warningSoft = Color(0xFFFFF4E0),
    danger = Color(0xFFB42318),
    dangerSoft = Color(0xFFFDECEC),
    userBubble = Color(0xFFECEEF8),
    userBubbleBorder = Color(0xFFCFD4EA),
    assistantSurface = Color(0xFFFFFFFF),
    textMuted = Color(0xFF4F5368),
    textDim = Color(0xFF6B7088),
    accentGlow = Color(0x220000F2)
)

val LocalHermesColors = staticCompositionLocalOf { NousDarkExt }

private val HermesTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.15).sp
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
        letterSpacing = 0.05.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

private fun resolveAccent(preset: SkinPreset, swatch: AccentSwatch): Color {
    if (swatch == AccentSwatch.THEME || swatch == AccentSwatch.NOUS) {
        return when (preset) {
            SkinPreset.NOUS_DARK -> Color(0xFF8585FF)
            SkinPreset.NOIR_OLED -> Color(0xFF8585FF)
            SkinPreset.CATPPUCCIN -> Color(0xFFCBA6F7)
            SkinPreset.CLASSIC_AMBER -> Color(0xFFF2C230)
            SkinPreset.GITHUB_LIGHT -> Color(0xFF0000F2)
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
    val onAccent = if (accent.luminance() > 0.52f) Color(0xFF0B0B24) else Color(0xFFF2F2F2)

    val (bg, surface, surfaceVar, onBg, onMuted, baseExt) = when (skinPreset) {
        SkinPreset.NOUS_DARK -> ThemeTuple(
            Color(0xFF0B0B24), Color(0xFF0D0D1E), Color(0xFF202033),
            Color(0xFFF2F2F2), Color(0xFFB0B0C8), NousDarkExt
        )
        SkinPreset.NOIR_OLED -> ThemeTuple(
            Color(0xFF000000), Color(0xFF060609), Color(0xFF14161F),
            Color(0xFFF2F2F2), Color(0xFF9BA3B5), NoirOledExt
        )
        SkinPreset.CATPPUCCIN -> ThemeTuple(
            Color(0xFF181825), Color(0xFF141420), Color(0xFF242438),
            Color(0xFFCDD6F4), Color(0xFFA6ADC8), CatppuccinExt
        )
        SkinPreset.CLASSIC_AMBER -> ThemeTuple(
            Color(0xFF0B0C11), Color(0xFF0E0F16), Color(0xFF191822),
            Color(0xFFF2F2F2), Color(0xFFA6A39B), ClassicAmberExt
        )
        SkinPreset.GITHUB_LIGHT -> ThemeTuple(
            Color(0xFFF6F6FA), Color(0xFFFFFFFF), Color(0xFFECEEF8),
            Color(0xFF0B0B24), Color(0xFF4F5368), GitHubLightExt
        )
    }

    val containerAlpha = if (skinPreset.isDark) 0.22f else 0.12f
    val accentContainer = blendOver(surface, accent, containerAlpha)
    val ext = baseExt.copy(
        accentGlow = accent.copy(alpha = if (skinPreset.isDark) 0.25f else 0.14f),
        userBubble = if (skinPreset == SkinPreset.NOUS_DARK) baseExt.composerFill
        else blendOver(bg, accent, if (skinPreset.isDark) 0.14f else 0.08f),
        userBubbleBorder = blendOver(baseExt.border, accent, if (skinPreset.isDark) 0.30f else 0.24f)
    )

    val scheme = if (skinPreset.isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            onPrimaryContainer = Color(0xFFF2F2F2),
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
