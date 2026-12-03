package com.aqualunatic.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val AppleRed = Color(0xFFFA2D48)
val AquaAccent = Color(0xFF64D2FF)
val DeepObsidian = Color(0xFF07080D)

private val AqualunaticColorScheme = darkColorScheme(
    primary = AppleRed,
    secondary = AquaAccent,
    background = DeepObsidian,
    surface = Color(0xFF14161F),
    onPrimary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White
)

private val AqualunaticTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        letterSpacing = (-0.5).sp,
        color = Color.White
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        letterSpacing = (-0.2).sp,
        color = Color.White
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        color = Color.White
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        color = Color.White.copy(alpha = 0.72f)
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        color = Color.White.copy(alpha = 0.6f)
    )
)

@Composable
fun AqualunaticTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AqualunaticColorScheme,
        typography = AqualunaticTypography,
        content = content
    )
}
