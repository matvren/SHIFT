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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shift.app.R

// Palette: near-black like Mochy Music, dot-matrix type like Nothing OS,
// one warm yellow accent from mochy.fun.
val ShiftYellow = Color(0xFFF5E27A)
val ShiftBg = Color(0xFF0A0A0B)
val ShiftSurface = Color(0xFF131315)
val ShiftElevated = Color(0xFF1C1C20)
val ShiftText = Color(0xFFF2F2F3)
val ShiftMuted = Color(0xFF8E8E96)
val ShiftStroke = Color(0xFF26262B)
val ShiftError = Color(0xFFFF5E57)
val ShiftAmber = Color(0xFFFFB340)
// kept for older references
val ShiftBlue = ShiftYellow

/** Dot-matrix display font (Doto, OFL). */
val DotFont = FontFamily(Font(R.font.doto))

private fun dot(size: Int, line: Int, spacing: Double = 0.6) = TextStyle(
    fontFamily = DotFont,
    fontWeight = FontWeight.Bold,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.sp
)

private val DarkColors = darkColorScheme(
    primary = ShiftYellow,
    onPrimary = Color(0xFF0A0A0B),
    primaryContainer = Color(0xFF2B2814),
    onPrimaryContainer = ShiftYellow,
    secondary = Color(0xFFE6E6E8),
    onSecondary = Color(0xFF0A0A0B),
    background = ShiftBg,
    onBackground = ShiftText,
    surface = ShiftSurface,
    onSurface = ShiftText,
    surfaceVariant = ShiftElevated,
    onSurfaceVariant = ShiftMuted,
    outline = Color(0xFF3A3A41),
    outlineVariant = ShiftStroke,
    error = ShiftError,
    onError = Color(0xFF1A0605),
    errorContainer = Color(0xFF3A1614),
    onErrorContainer = Color(0xFFFFD4D1),
    surfaceContainerLowest = ShiftBg,
    surfaceContainerLow = ShiftSurface,
    surfaceContainer = ShiftSurface,
    surfaceContainerHigh = ShiftElevated,
    surfaceContainerHighest = Color(0xFF24242A),
    scrim = Color(0xCC000000)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF111113),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6E6E2),
    onPrimaryContainer = Color(0xFF111113),
    secondary = Color(0xFF3A3A3F),
    onSecondary = Color.White,
    background = Color(0xFFF3F3F0),
    onBackground = Color(0xFF0B0B0C),
    surface = Color.White,
    onSurface = Color(0xFF0B0B0C),
    surfaceVariant = Color(0xFFEAEAE5),
    onSurfaceVariant = Color(0xFF5C5C64),
    outline = Color(0xFFC7C7C2),
    outlineVariant = Color(0xFFDEDEDA),
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF3F3F0),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFEAEAE5),
    surfaceContainerHighest = Color(0xFFDDDDD8),
    scrim = Color(0x99000000)
)

private val ShiftTypography = Typography(
    displaySmall = dot(40, 46, 1.0),
    headlineMedium = dot(30, 36, 0.8),
    headlineSmall = dot(24, 30, 0.6),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = (-0.3).sp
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
        fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp, lineHeight = 19.sp, letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.1.sp
    ),
    labelLarge = dot(14, 18, 1.2),
    labelMedium = dot(12, 16, 1.0),
    labelSmall = dot(12, 16, 1.2)
)

private val ShiftShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
