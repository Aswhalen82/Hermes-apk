package com.hermes.nativeagent.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.data.model.ThemeMode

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
    val amberGlow: Color
)

private val DarkExtended = HermesExtendedColors(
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
    amberGlow = Color(0x33F2B94E)
)

private val LightExtended = HermesExtendedColors(
    border = Color(0xFFE3E7EF),
    borderStrong = Color(0xFFCBD2DF),
    codeBg = Color(0xFFF2F4F8),
    cardElevated = Color(0xFFFFFFFF),
    cardSubtle = Color(0xFFF4F6FA),
    success = Color(0xFF059669),
    successSoft = Color(0xFFECFDF5),
    warning = Color(0xFFD97706),
    warningSoft = Color(0xFFFFFBEB),
    danger = Color(0xFFDC2626),
    dangerSoft = Color(0xFFFEF2F2),
    userBubble = Color(0xFFFDF3DC),
    userBubbleBorder = Color(0xFFEED398),
    assistantSurface = Color(0xFFFFFFFF),
    textMuted = Color(0xFF5A6577),
    textDim = Color(0xFF8390A3),
    amberGlow = Color(0x22C78318)
)

val LocalHermesColors = staticCompositionLocalOf { DarkExtended }

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFF0B443),
    onPrimary = Color(0xFF171104),
    primaryContainer = Color(0xFF2C210E),
    onPrimaryContainer = Color(0xFFF8DA99),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF081426),
    secondaryContainer = Color(0xFF16243A),
    onSecondaryContainer = Color(0xFFBFDBFE),
    background = Color(0xFF07090D),
    onBackground = Color(0xFFF1F5FB),
    surface = Color(0xFF0C1016),
    onSurface = Color(0xFFF1F5FB),
    surfaceVariant = Color(0xFF161C27),
    onSurfaceVariant = Color(0xFFA7B3C6),
    outline = Color(0xFF283244),
    error = Color(0xFFF87171),
    onError = Color(0xFF220707)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFBC7B10),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFBEAC3),
    onPrimaryContainer = Color(0xFF3E2600),
    secondary = Color(0xFF2563EB),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E3A8A),
    background = Color(0xFFF6F7FA),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEEF1F6),
    onSurfaceVariant = Color(0xFF4F5B6E),
    outline = Color(0xFFCFD6E3),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

private val HermesTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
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

@Composable
fun HermesTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val extended = if (useDark) DarkExtended else LightExtended
    val scheme = if (useDark) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalHermesColors provides extended) {
        MaterialTheme(
            colorScheme = scheme,
            typography = HermesTypography,
            content = content
        )
    }
}

object HermesTokens {
    val colors: HermesExtendedColors
        @Composable get() = LocalHermesColors.current
}
