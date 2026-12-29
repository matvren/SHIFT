package com.shift.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val ShiftLime = Color(0xFFA3F36B)
val ShiftBg = Color(0xFF101418)
val ShiftSurface = Color(0xFF171D22)
val ShiftElevated = Color(0xFF20282E)
val ShiftText = Color(0xFFF5F7F5)
val ShiftMuted = Color(0xFF929CA3)
val ShiftStroke = Color(0xFF2A343B)
val ShiftError = Color(0xFFFF6B6B)
val ShiftAmber = Color(0xFFFFB454)

private val DarkColors = darkColorScheme(
    primary = ShiftLime,
    onPrimary = Color(0xFF0D1A06),
    primaryContainer = Color(0xFF27381C),
    onPrimaryContainer = Color(0xFFD8FFC2),
    secondary = ShiftLime,
    onSecondary = Color(0xFF0D1A06),
    background = ShiftBg,
    onBackground = ShiftText,
    surface = ShiftSurface,
    onSurface = ShiftText,
    surfaceVariant = ShiftElevated,
    onSurfaceVariant = ShiftMuted,
    outline = ShiftStroke,
    outlineVariant = Color(0xFF222B32),
    error = ShiftError,
    onError = Color(0xFF2B0808),
    errorContainer = Color(0xFF3A1A1A),
    onErrorContainer = Color(0xFFFFD5D5),
    surfaceContainerLowest = ShiftBg,
    surfaceContainerLow = ShiftSurface,
    surfaceContainer = ShiftSurface,
    surfaceContainerHigh = ShiftElevated,
    surfaceContainerHighest = Color(0xFF28323A),
    scrim = Color(0xCC000000)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF3B8510),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F7C1),
    onPrimaryContainer = Color(0xFF10240A),
    secondary = Color(0xFF3B8510),
    onSecondary = Color.White,
    background = Color(0xFFF4F6F2),
    onBackground = Color(0xFF101418),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF101418),
    surfaceVariant = Color(0xFFE8EEE6),
    onSurfaceVariant = Color(0xFF56626A),
    outline = Color(0xFFCBD4CB),
    outlineVariant = Color(0xFFE0E7DF),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F6F2),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE8EEE6),
    surfaceContainerHighest = Color(0xFFDCE4DB),
    scrim = Color(0x99000000)
)

private val ShiftTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 21.sp, lineHeight = 27.sp, letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp, lineHeight = 21.sp, letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.1.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp, lineHeight = 19.sp, letterSpacing = 0.1.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp, lineHeight = 14.sp, letterSpacing = 1.3.sp
    )
)

private val ShiftShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

fun isDarkTheme(mode: String): Boolean = when (mode) {
    "LIGHT" -> false
    "DARK" -> true
    else -> false
}

@Composable
fun ShiftTheme(mode: String, content: @Composable () -> Unit) {
    val dark = when (mode) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = ShiftTypography,
        shapes = ShiftShapes,
        content = content
    )
}
