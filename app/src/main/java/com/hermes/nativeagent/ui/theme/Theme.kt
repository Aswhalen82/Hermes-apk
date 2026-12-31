package com.hermes.nativeagent.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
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

// Default Slate Teal — inspired by Hy4ri/hermes-mobile (Apache-2.0)
private val SlateTealExt = HermesExtendedColors(
    border = Color(0xFF252B2D),
    borderStrong = Color(0xFF363E41),
    codeBg = Color(0xFF0A0E10),
    cardElevated = Color(0xFF1B2022),
    cardSubtle = Color(0xFF171C1E),
    drawerBg = Color(0xFF121719),
    composerFill = Color(0xFF1F2528),
    spectrumStart = Color(0xFF80D5D2),
    spectrumEnd = Color(0xFFA3C9EC),
    success = Color(0xFF81D692),
    successSoft = Color(0xFF132A1A),
    warning = Color(0xFFECC248),
    warningSoft = Color(0xFF2E250C),
    danger = Color(0xFFFFB4AB),
    dangerSoft = Color(0xFF341819),
    userBubble = Color(0xFF21292C),
    userBubbleBorder = Color(0xFF334247),
    assistantSurface = Color(0xFF0F1416),
    textMuted = Color(0xFFBEC8CA),
    textDim = Color(0xFF889294),
    accentGlow = Color(0x2E80D5D2)
)

private val SlateLightExt = HermesExtendedColors(
    border = Color(0xFFD5DCE0),
    borderStrong = Color(0xFFB8C2C7),
    codeBg = Color(0xFFE9EEF0),
    cardElevated = Color(0xFFFFFFFF),
    cardSubtle = Color(0xFFEFF4F6),
    drawerBg = Color(0xFFF2F6F8),
    composerFill = Color(0xFFE7ECEF),
    spectrumStart = Color(0xFF006A68),
    spectrumEnd = Color(0xFF2B6CB0),
    success = Color(0xFF1E7B3B),
    successSoft = Color(0xFFE3F4E7),
    warning = Color(0xFF8A5A00),
    warningSoft = Color(0xFFFFF3D4),
    danger = Color(0xFFB3261E),
    dangerSoft = Color(0xFFFBE9E7),
    userBubble = Color(0xFFE3EBEE),
    userBubbleBorder = Color(0xFFC5D4D8),
    assistantSurface = Color(0xFFF5FAFC),
    textMuted = Color(0xFF3F484A),
    textDim = Color(0xFF647074),
    accentGlow = Color(0x22006A68)
)

private val MonochromeExt = HermesExtendedColors(
    border = Color(0xFF2E2E2E),
    borderStrong = Color(0xFF474747),
    codeBg = Color(0xFF0A0A0A),
    cardElevated = Color(0xFF1E1E1E),
    cardSubtle = Color(0xFF171717),
    drawerBg = Color(0xFF121212),
    composerFill = Color(0xFF222222),
    spectrumStart = Color(0xFFCCCCCC),
    spectrumEnd = Color(0xFF808080),
    success = Color(0xFFD0D0D0),
    successSoft = Color(0xFF242424),
    warning = Color(0xFFB8B8B8),
    warningSoft = Color(0xFF242424),
    danger = Color(0xFFF2F2F2),
    dangerSoft = Color(0xFF2C2C2C),
    userBubble = Color(0xFF242424),
    userBubbleBorder = Color(0xFF3B3B3B),
    assistantSurface = Color(0xFF121212),
    textMuted = Color(0xFFB3B3B3),
    textDim = Color(0xFF808080),
    accentGlow = Color(0x24FFFFFF)
)

private val GruvboxExt = HermesExtendedColors(
    border = Color(0xFF4A443F),
    borderStrong = Color(0xFF665C54),
    codeBg = Color(0xFF1D2021),
    cardElevated = Color(0xFF3C3836),
    cardSubtle = Color(0xFF32302F),
    drawerBg = Color(0xFF22201F),
    composerFill = Color(0xFF3C3836),
    spectrumStart = Color(0xFFFE8019),
    spectrumEnd = Color(0xFFFABD2F),
    success = Color(0xFFB8BB26),
    successSoft = Color(0xFF2C311B),
    warning = Color(0xFFFABD2F),
    warningSoft = Color(0xFF372C16),
    danger = Color(0xFFFF5F4F),
    dangerSoft = Color(0xFF3A1E1B),
    userBubble = Color(0xFF403A35),
    userBubbleBorder = Color(0xFF5D534A),
    assistantSurface = Color(0xFF282828),
    textMuted = Color(0xFFD5C4A1),
    textDim = Color(0xFFA89984),
    accentGlow = Color(0x2EFE8019)
)

private val NordExt = HermesExtendedColors(
    border = Color(0xFF3F485A),
    borderStrong = Color(0xFF4C566A),
    codeBg = Color(0xFF242933),
    cardElevated = Color(0xFF3B4252),
    cardSubtle = Color(0xFF343B49),
    drawerBg = Color(0xFF292E39),
    composerFill = Color(0xFF3B4252),
    spectrumStart = Color(0xFF88C0D0),
    spectrumEnd = Color(0xFF81A1C1),
    success = Color(0xFFA3BE8C),
    successSoft = Color(0xFF2D382B),
    warning = Color(0xFFEBCB8B),
    warningSoft = Color(0xFF3D3526),
    danger = Color(0xFFDE858F),
    dangerSoft = Color(0xFF3F2830),
    userBubble = Color(0xFF3E4657),
    userBubbleBorder = Color(0xFF525D73),
    assistantSurface = Color(0xFF2E3440),
    textMuted = Color(0xFFD8DEE9),
    textDim = Color(0xFF9AA5B8),
    accentGlow = Color(0x2E88C0D0)
)

private val GarnetExt = HermesExtendedColors(
    border = Color(0xFF2B2E30),
    borderStrong = Color(0xFF443536),
    codeBg = Color(0xFF0A0E10),
    cardElevated = Color(0xFF1B2022),
    cardSubtle = Color(0xFF171C1E),
    drawerBg = Color(0xFF121719),
    composerFill = Color(0xFF1F2426),
    spectrumStart = Color(0xFF990000),
    spectrumEnd = Color(0xFFFFB4AB),
    success = Color(0xFF81D692),
    successSoft = Color(0xFF132A1A),
    warning = Color(0xFFECC248),
    warningSoft = Color(0xFF2E250C),
    danger = Color(0xFFFFB4AB),
    dangerSoft = Color(0xFF3A1617),
    userBubble = Color(0xFF2A1C1D),
    userBubbleBorder = Color(0xFF5A2A2C),
    assistantSurface = Color(0xFF0F1416),
    textMuted = Color(0xFFBEC8CA),
    textDim = Color(0xFF889294),
    accentGlow = Color(0x2EFFB4AB)
)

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
    border = Color(0xFF262626),
    borderStrong = Color(0xFF3B3B3B),
    codeBg = Color(0xFF000000),
    cardElevated = Color(0xFF141414),
    cardSubtle = Color(0xFF0D0D0D),
    drawerBg = Color(0xFF050505),
    composerFill = Color(0xFF181818),
    spectrumStart = Color(0xFF80D5D2),
    spectrumEnd = Color(0xFFA3C9EC),
    success = Color(0xFF81D692),
    successSoft = Color(0xFF0D2416),
    warning = Color(0xFFECC248),
    warningSoft = Color(0xFF241D08),
    danger = Color(0xFFFFB4AB),
    dangerSoft = Color(0xFF2B1214),
    userBubble = Color(0xFF1A1A1A),
    userBubbleBorder = Color(0xFF333333),
    assistantSurface = Color(0xFF000000),
    textMuted = Color(0xFFB3B3B3),
    textDim = Color(0xFF808080),
    accentGlow = Color(0x28FFFFFF)
)

private val CatppuccinExt = HermesExtendedColors(
    border = Color(0xFF313244),
    borderStrong = Color(0xFF45475A),
    codeBg = Color(0xFF11111B),
    cardElevated = Color(0xFF1E1E2E),
    cardSubtle = Color(0xFF181825),
    drawerBg = Color(0xFF141420),
    composerFill = Color(0xFF26263A),
    spectrumStart = Color(0xFFF38BA8),
    spectrumEnd = Color(0xFFCBA6F7),
    success = Color(0xFFA6E3A1),
    successSoft = Color(0xFF1E2D24),
    warning = Color(0xFFF9E2AF),
    warningSoft = Color(0xFF2D271E),
    danger = Color(0xFFF38BA8),
    dangerSoft = Color(0xFF301E28),
    userBubble = Color(0xFF2A2B40),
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
    composerFill = Color(0xFFECEEF3),
    spectrumStart = Color(0xFF0053FD),
    spectrumEnd = Color(0xFF006A68),
    success = Color(0xFF007A3D),
    successSoft = Color(0xFFE6F4EC),
    warning = Color(0xFF8A4B00),
    warningSoft = Color(0xFFFFF4E0),
    danger = Color(0xFFB42318),
    dangerSoft = Color(0xFFFDECEC),
    userBubble = Color(0xFFE8ECF5),
    userBubbleBorder = Color(0xFFCFD4EA),
    assistantSurface = Color(0xFFFFFFFF),
    textMuted = Color(0xFF4F5368),
    textDim = Color(0xFF6B7088),
    accentGlow = Color(0x220000F2)
)

val LocalHermesColors = staticCompositionLocalOf { SlateTealExt }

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
        fontSize = 16.sp,
        lineHeight = 22.sp,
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
    if (swatch == AccentSwatch.THEME) {
        return when (preset) {
            SkinPreset.SLATE_TEAL -> Color(0xFF80D5D2)
            SkinPreset.SLATE_LIGHT -> Color(0xFF006A68)
            SkinPreset.MONOCHROME -> Color(0xFFF2F2F2)
            SkinPreset.GRUVBOX -> Color(0xFFFE8019)
            SkinPreset.CATPPUCCIN -> Color(0xFFCBA6F7)
            SkinPreset.NORD -> Color(0xFF88C0D0)
            SkinPreset.GARNET -> Color(0xFFFFB4AB)
            SkinPreset.NOIR_OLED -> Color(0xFFFFFFFF)
            SkinPreset.NOUS_DARK -> Color(0xFF8585FF)
            SkinPreset.CLASSIC_AMBER -> Color(0xFFF2C230)
            SkinPreset.GITHUB_LIGHT -> Color(0xFF0000F2)
        }
    }
    return Color(if (preset.isDark) swatch.darkHex else swatch.lightHex)
}

@Composable
fun HermesTheme(
    skinPreset: SkinPreset = SkinPreset.SLATE_TEAL,
    accentSwatch: AccentSwatch = AccentSwatch.THEME,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val accent = resolveAccent(skinPreset, accentSwatch)
    val onAccent = if (accent.luminance() > 0.50f) Color(0xFF0F1416) else Color(0xFFFFFFFF)

    val (bg, surface, surfaceVar, onBg, onMuted, baseExt) = when (skinPreset) {
        SkinPreset.SLATE_TEAL -> ThemeTuple(Color(0xFF0F1416), Color(0xFF171C1E), Color(0xFF252B2D), Color(0xFFDEE3E5), Color(0xFFBEC8CA), SlateTealExt)
        SkinPreset.SLATE_LIGHT -> ThemeTuple(Color(0xFFF5FAFC), Color(0xFFEFF4F6), Color(0xFFE3E8EA), Color(0xFF171C1E), Color(0xFF3F484A), SlateLightExt)
        SkinPreset.MONOCHROME -> ThemeTuple(Color(0xFF121212), Color(0xFF1E1E1E), Color(0xFF2A2A2A), Color(0xFFF2F2F2), Color(0xFFB3B3B3), MonochromeExt)
        SkinPreset.GRUVBOX -> ThemeTuple(Color(0xFF282828), Color(0xFF32302F), Color(0xFF3C3836), Color(0xFFEBDBB2), Color(0xFFD5C4A1), GruvboxExt)
        SkinPreset.CATPPUCCIN -> ThemeTuple(Color(0xFF1E1E2E), Color(0xFF181825), Color(0xFF2A2B40), Color(0xFFCDD6F4), Color(0xFFA6ADC8), CatppuccinExt)
        SkinPreset.NORD -> ThemeTuple(Color(0xFF2E3440), Color(0xFF343B49), Color(0xFF3B4252), Color(0xFFECEFF4), Color(0xFFD8DEE9), NordExt)
        SkinPreset.GARNET -> ThemeTuple(Color(0xFF0F1416), Color(0xFF171C1E), Color(0xFF252B2D), Color(0xFFDEE3E5), Color(0xFFBEC8CA), GarnetExt)
        SkinPreset.NOIR_OLED -> ThemeTuple(Color(0xFF000000), Color(0xFF0D0D0D), Color(0xFF1A1A1A), Color(0xFFFFFFFF), Color(0xFFB3B3B3), NoirOledExt)
        SkinPreset.NOUS_DARK -> ThemeTuple(Color(0xFF0B0B24), Color(0xFF0D0D1E), Color(0xFF202033), Color(0xFFF2F2F2), Color(0xFFB0B0C8), NousDarkExt)
        SkinPreset.CLASSIC_AMBER -> ThemeTuple(Color(0xFF0B0C11), Color(0xFF0E0F16), Color(0xFF191822), Color(0xFFF2F2F2), Color(0xFFA6A39B), ClassicAmberExt)
        SkinPreset.GITHUB_LIGHT -> ThemeTuple(Color(0xFFF6F6FA), Color(0xFFFFFFFF), Color(0xFFECEEF8), Color(0xFF0B0B24), Color(0xFF4F5368), GitHubLightExt)
    }

    val useDyn = useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val containerAlpha = if (skinPreset.isDark) 0.22f else 0.12f
    val accentContainer = blendOver(surface, accent, containerAlpha)

    val dynamicScheme = if (useDyn) {
        runCatching {
            if (skinPreset.isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }.getOrNull()
    } else null

    val scheme = when {
        dynamicScheme != null -> dynamicScheme
        skinPreset.isDark -> darkColorScheme(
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
            outline = baseExt.borderStrong,
            error = baseExt.danger,
            onError = Color(0xFF1A0608)
        )
        else -> lightColorScheme(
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
            outline = baseExt.borderStrong,
            error = baseExt.danger,
            onError = Color.White
        )
    }

    val ext = baseExt.copy(
        accentGlow = scheme.primary.copy(alpha = if (skinPreset.isDark) 0.25f else 0.14f),
        userBubble = if (useDyn) scheme.surfaceVariant else blendOver(bg, accent, if (skinPreset.isDark) 0.14f else 0.08f),
        userBubbleBorder = if (useDyn) scheme.outline.copy(alpha = 0.45f) else blendOver(baseExt.border, accent, if (skinPreset.isDark) 0.28f else 0.22f)
    )

    CompositionLocalProvider(LocalHermesColors provides ext) {
        MaterialTheme(
            colorScheme = scheme,
            typography = HermesTypography,
            content = content
        )
    }
}

object HermesTokens {
    val colors: HermesExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalHermesColors.current
}

private data class ThemeTuple(
    val bg: Color,
    val surface: Color,
    val surfaceVar: Color,
    val onBg: Color,
    val onMuted: Color,
    val ext: HermesExtendedColors
)

private fun blendOver(base: Color, overlay: Color, alpha: Float): Color = lerp(base, overlay, alpha)
