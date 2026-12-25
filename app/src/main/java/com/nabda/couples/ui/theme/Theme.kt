package com.nabda.couples.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// OLED-friendly, high-contrast Material 3 dark palette (per mobile-color-system.md & ui-ux-pro-max)
val RosePrimary = Color(0xFFFF6B9D)
val RoseSecondary = Color(0xFFFFAAC6)
val RoseSoft = Color(0x28FF6B9D)
val PlumBackground = Color(0xFF0E0A12)
val PlumSurface = Color(0xFF17111E)
val PlumCard = Color(0xFF21182A)
val PlumCardElevated = Color(0xFF2C2038)
val PlumBorder = Color(0xFF3E2D4D)
val TextPrimary = Color(0xFFF6EEF4)     // Soft off-white (>13:1 on background)
val TextSecondary = Color(0xFFC5B3CA)   // >= 7:1 contrast on cards
val MintSuccess = Color(0xFF4ADE80)
val AmberWarning = Color(0xFFFBBF24)
val CyanInfo = Color(0xFF5BC8FA)
val CoralAlert = Color(0xFFFB7185)
val VioletAccent = Color(0xFFB69DFF)

private val NabdaDarkColorScheme = darkColorScheme(
    primary = RosePrimary,
    onPrimary = Color(0xFF2B0315),
    primaryContainer = Color(0xFF4C1732),
    onPrimaryContainer = Color(0xFFFFDCE8),
    secondary = VioletAccent,
    onSecondary = Color(0xFF1D0E3D),
    secondaryContainer = Color(0xFF332158),
    onSecondaryContainer = Color(0xFFEDE4FF),
    tertiary = CyanInfo,
    background = PlumBackground,
    onBackground = TextPrimary,
    surface = PlumSurface,
    onSurface = TextPrimary,
    surfaceVariant = PlumCard,
    onSurfaceVariant = TextSecondary,
    outline = PlumBorder,
    error = CoralAlert
)

private val NabdaTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 30.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 38.sp,
        color = TextPrimary
    ),
    headlineMedium = TextStyle(
        fontSize = 23.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 30.sp,
        color = TextPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 25.sp,
        color = TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 22.sp,
        color = TextPrimary
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 22.sp,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 19.sp,
        color = TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 16.sp,
        color = TextSecondary
    )
)

@Composable
fun NabdaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NabdaDarkColorScheme,
        typography = NabdaTypography,
        content = content
    )
}
