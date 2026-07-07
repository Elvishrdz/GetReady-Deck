package com.kochbananenchips.getreadydeck.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val DarkBgStart = Color(0xFF0D1117)
val DarkBgEnd = Color(0xFF161B22)

val TranslucentCardBg = Color(0xFF1F232B) // Solid background to prevent overlap
val TranslucentCardBorder = Color(0x1FFFFFFF) // 12% white

val NeonCyan = Color(0xFF00F2FE)
val NeonMagenta = Color(0xFFD946EF)
val NeonBlue = Color(0xFF3B82F6)
val NeonOrange = Color(0xFFFF9800)

val CorrectGreen = Color(0xFF10B981)
val CorrectGreenBg = Color(0x2610B981)

val IncorrectRed = Color(0xFFEF4444)
val IncorrectRedBg = Color(0x26EF4444)

val TextPrimary = Color(0xFFF3F4F6)
val TextSecondary = Color(0xFF9CA3AF)

private val DarkColorScheme = darkColorScheme(
    primary = NeonBlue,
    secondary = NeonCyan,
    background = DarkBgStart,
    surface = TranslucentCardBg,
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

val AppTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        color = TextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TextSecondary
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TextPrimary
    )
)

@Composable
fun GetReadyDeckTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = AppTypography,
        content = content
    )
}
