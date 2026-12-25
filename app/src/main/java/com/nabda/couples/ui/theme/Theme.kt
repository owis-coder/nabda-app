package com.nabda.couples.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Blush Rose & Ivory Light Palette — matching all 7 reference images in `تصميم التطبيق/`
val BlushBackground = Color(0xFFFDF5F7)
val BlushSurface = Color(0xFFFCF0F4)
val PureCard = Color(0xFFFFFFFF)
val BlushTint = Color(0xFFFDE4EC)
val BlushTintStrong = Color(0xFFFBD2E0)
val RoseBorder = Color(0xFFF1DCE3)
val RosePrimary = Color(0xFFE84D76)
val RosePrimaryDark = Color(0xFFC9355E)
val RoseSoft = Color(0x1FE84D76)

val InkPrimary = Color(0xFF231921)      // >12:1 contrast on white
val InkSecondary = Color(0xFF6E5C6B)    // >5.5:1 contrast on white
val InkMuted = Color(0xFF938191)

val OnlineGreen = Color(0xFF19B368)
val OnlineGreenSoft = Color(0xFFE7F8EF)
val OfflineCoral = Color(0xFFE5485D)
val OfflineCoralSoft = Color(0xFFFCEBEF)
val InfoBlue = Color(0xFF2E86DE)
val InfoBlueSoft = Color(0xFFEAF3FC)
val AmberTag = Color(0xFFD9822B)
val AmberTagSoft = Color(0xFFFFF3E4)
val LavenderTag = Color(0xFF7B5CD6)
val LavenderTagSoft = Color(0xFFF2EDFC)

// Semantic aliases kept for backward compatibility
val PlumBackground = BlushBackground
val PlumSurface = PureCard
val PlumCard = PureCard
val PlumCardElevated = BlushTint
val PlumBorder = RoseBorder
val TextPrimary = InkPrimary
val TextSecondary = InkSecondary
val RoseSecondary = RosePrimaryDark
val MintSuccess = OnlineGreen
val AmberWarning = AmberTag
val CyanInfo = InfoBlue
val CoralAlert = OfflineCoral
val VioletAccent = LavenderTag

private val NabdaLightColorScheme = lightColorScheme(
    primary = RosePrimary,
    onPrimary = Color.White,
    primaryContainer = BlushTint,
    onPrimaryContainer = RosePrimaryDark,
    secondary = LavenderTag,
    onSecondary = Color.White,
    secondaryContainer = LavenderTagSoft,
    onSecondaryContainer = InkPrimary,
    tertiary = InfoBlue,
    onTertiary = Color.White,
    background = BlushBackground,
    onBackground = InkPrimary,
    surface = PureCard,
    onSurface = InkPrimary,
    surfaceVariant = BlushSurface,
    onSurfaceVariant = InkSecondary,
    outline = RoseBorder,
    outlineVariant = RoseBorder.copy(alpha = 0.7f),
    error = OfflineCoral,
    onError = Color.White,
    errorContainer = OfflineCoralSoft,
    onErrorContainer = OfflineCoral
)

private val NabdaTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 30.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 38.sp,
        color = InkPrimary
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 29.sp,
        color = InkPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 24.sp,
        color = InkPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 21.sp,
        color = InkPrimary
    ),
    bodyLarge = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 21.sp,
        color = InkPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 18.sp,
        color = InkSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 15.sp,
        color = InkSecondary
    )
)

@Composable
fun NabdaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NabdaLightColorScheme,
        typography = NabdaTypography,
        content = content
    )
}
