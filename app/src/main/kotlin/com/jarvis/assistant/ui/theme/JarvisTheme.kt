package com.jarvis.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object JarvisColors {
    val DeepNavy = Color(0xFF050A14)
    val SurfaceNavy = Color(0xFF0A1526)
    val CardNavy = Color(0xFF0F1E36)
    val CardElevated = Color(0xFF142744)
    val CyanGlow = Color(0xFF00E5FF)
    val ElectricBlue = Color(0xFF2563EB)
    val SkyAccent = Color(0xFF38BDF8)
    val BorderCyan = Color(0xFF164E63)
    val BorderBright = Color(0xFF0891B2)
    val EmeraldOk = Color(0xFF10B981)
    val AmberWarn = Color(0xFFF59E0B)
    val RoseAlert = Color(0xFFF43F5E)
    val TextPrimary = Color(0xFFE2E8F0)
    val TextMuted = Color(0xFF94A3B8)
}

private val JarvisDarkScheme = darkColorScheme(
    primary = JarvisColors.CyanGlow,
    onPrimary = JarvisColors.DeepNavy,
    secondary = JarvisColors.ElectricBlue,
    onSecondary = Color.White,
    tertiary = JarvisColors.SkyAccent,
    background = JarvisColors.DeepNavy,
    onBackground = JarvisColors.TextPrimary,
    surface = JarvisColors.SurfaceNavy,
    onSurface = JarvisColors.TextPrimary,
    surfaceVariant = JarvisColors.CardNavy,
    onSurfaceVariant = JarvisColors.TextMuted,
    outline = JarvisColors.BorderCyan,
    error = JarvisColors.RoseAlert
)

private val JarvisTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        letterSpacing = 1.2.sp,
        color = JarvisColors.TextPrimary
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        letterSpacing = 0.6.sp,
        color = JarvisColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = 0.3.sp,
        color = JarvisColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = JarvisColors.TextPrimary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.8.sp,
        color = JarvisColors.CyanGlow
    )
)

@Composable
fun JarvisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JarvisDarkScheme,
        typography = JarvisTypography,
        content = content
    )
}
