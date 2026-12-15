package com.rfcoffice.calculatorvault.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object RfcColors {
    val DeepBlack = Color(0xFF090A0D)
    val CharcoalSurface = Color(0xFF13161C)
    val CharcoalElevated = Color(0xFF1D222B)
    val MetallicGray = Color(0xFF2B3240)
    val MetallicSilver = Color(0xFF8C96A8)
    val CharcoalBorder = Color(0xFF282E3B)
    val Turquoise = Color(0xFF14B8A6)
    val TurquoiseBright = Color(0xFF2DD4BF)
    val TurquoiseMuted = Color(0xFF0F3F3C)
    val PureWhite = Color(0xFFF8FAFC)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val ErrorCrimson = Color(0xFFEF4444)
    val AmberWarn = Color(0xFFF59E0B)
    val EmeraldOk = Color(0xFF10B981)
}

private val RfcDarkColorScheme = darkColorScheme(
    primary = RfcColors.Turquoise,
    onPrimary = RfcColors.DeepBlack,
    primaryContainer = RfcColors.TurquoiseMuted,
    onPrimaryContainer = RfcColors.TurquoiseBright,
    secondary = RfcColors.TurquoiseBright,
    onSecondary = RfcColors.DeepBlack,
    background = RfcColors.DeepBlack,
    onBackground = RfcColors.TextPrimary,
    surface = RfcColors.CharcoalSurface,
    onSurface = RfcColors.TextPrimary,
    surfaceVariant = RfcColors.CharcoalElevated,
    onSurfaceVariant = RfcColors.TextSecondary,
    outline = RfcColors.CharcoalBorder,
    error = RfcColors.ErrorCrimson
)

private val RfcTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 48.sp,
        lineHeight = 56.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun RfcCalculatorVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RfcDarkColorScheme,
        typography = RfcTypography,
        content = content
    )
}
