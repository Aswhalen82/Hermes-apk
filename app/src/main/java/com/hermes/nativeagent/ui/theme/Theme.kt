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
    val codeBg: Color,
    val cardElevated: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val userBubble: Color,
    val assistantSurface: Color,
    val textMuted: Color
)

private val DarkExtended = HermesExtendedColors(
    border = Color(0xFF232A36),
    codeBg = Color(0xFF0D1117),
    cardElevated = Color(0xFF171C25),
    success = Color(0xFF34D399),
    successSoft = Color(0xFF102A22),
    warning = Color(0xFFFBBF24),
    warningSoft = Color(0xFF2B2211),
    danger = Color(0xFFF87171),
    dangerSoft = Color(0xFF2D1619),
    userBubble = Color(0xFF231D13),
    assistantSurface = Color(0xFF11151C),
    textMuted = Color(0xFF8B95A7)
)

private val LightExtended = HermesExtendedColors(
    border = Color(0xFFDDE2EB),
    codeBg = Color(0xFFF1F4F8),
    cardElevated = Color(0xFFFFFFFF),
    success = Color(0xFF059669),
    successSoft = Color(0xFFECFDF5),
    warning = Color(0xFFD97706),
    warningSoft = Color(0xFFFFFBEB),
    danger = Color(0xFFDC2626),
    dangerSoft = Color(0xFFFEF2F2),
    userBubble = Color(0xFFFDF3DF),
    assistantSurface = Color(0xFFFFFFFF),
    textMuted = Color(0xFF5D6778)
)

val LocalHermesColors = staticCompositionLocalOf { DarkExtended }

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFE5A93C),
    onPrimary = Color(0xFF151006),
    primaryContainer = Color(0xFF2C2211),
    onPrimaryContainer = Color(0xFFF7D58A),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF081426),
    secondaryContainer = Color(0xFF17243A),
    onSecondaryContainer = Color(0xFFBFDBFE),
    background = Color(0xFF0B0D11),
    onBackground = Color(0xFFEBF0F7),
    surface = Color(0xFF11151C),
    onSurface = Color(0xFFEBF0F7),
    surfaceVariant = Color(0xFF191F2A),
    onSurfaceVariant = Color(0xFFA2ACC0),
    outline = Color(0xFF2A3242),
    error = Color(0xFFF87171),
    onError = Color(0xFF220707)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFB47812),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFDECC8),
    onPrimaryContainer = Color(0xFF3E2800),
    secondary = Color(0xFF2563EB),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E3A8A),
    background = Color(0xFFF6F7FA),
    onBackground = Color(0xFF131720),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF131720),
    surfaceVariant = Color(0xFFECEFF4),
    onSurfaceVariant = Color(0xFF4F596B),
    outline = Color(0xFFCFD6E2),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

private val HermesTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.5.sp,
        lineHeight = 21.sp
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
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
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
