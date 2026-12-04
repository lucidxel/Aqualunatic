package com.aqualunatic.player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aqualunatic.player.ui.AmbientColors
import com.aqualunatic.player.ui.AppSettings
import com.aqualunatic.player.ui.GlassLevel
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

const val ACCENT_MONOCHROME = -1L

data class AqualunaticColors(
    val isDark: Boolean,
    val accent: Color,
    val onAccent: Color,
    val background: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val cardFallback: Color
)

val LocalAquaColors = compositionLocalOf {
    AqualunaticColors(
        isDark = true,
        accent = Color(0xFFFA2D48),
        onAccent = Color.White,
        background = Color(0xFF07080D),
        textPrimary = Color.White,
        textSecondary = Color.White.copy(alpha = 0.7f),
        cardFallback = Color(0xFF161822)
    )
}

val LocalAppSettings = compositionLocalOf { AppSettings() }

@Composable
fun ProvideAqualunaticTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val isDark = settings.isDarkTheme
    val isMono = settings.accentColorHex == ACCENT_MONOCHROME
    val accent = when {
        isMono && isDark -> Color.White
        isMono && !isDark -> Color(0xFF101218)
        else -> Color(settings.accentColorHex)
    }
    val onAccent = when {
        isMono && isDark -> Color(0xFF101218)
        else -> Color.White
    }

    val colors = AqualunaticColors(
        isDark = isDark,
        accent = accent,
        onAccent = onAccent,
        background = if (isDark) Color(0xFF07080D) else Color(0xFFF2F4F8),
        textPrimary = if (isDark) Color.White else Color(0xFF101218),
        textSecondary = if (isDark) Color.White.copy(alpha = 0.68f) else Color(0xFF101218).copy(alpha = 0.62f),
        cardFallback = if (isDark) Color(0xFF161822) else Color.White.copy(alpha = 0.78f)
    )
    CompositionLocalProvider(
        LocalAquaColors provides colors,
        LocalAppSettings provides settings,
        content = content
    )
}

@Composable
fun LiquidAmbientBackground(
    colors: AmbientColors,
    dynamicEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val theme = LocalAquaColors.current
    val baseBg = theme.background
    val topTintTarget = if (dynamicEnabled) colors.primary else theme.accent
    val topTint by animateColorAsState(topTintTarget, tween(700), label = "topTint")
    val tintAlpha = if (theme.isDark) 0.16f else 0.10f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        topTint.copy(alpha = tintAlpha),
                        baseBg,
                        baseBg
                    )
                )
            )
    )
}

@Composable
fun LiquidGlassSurface(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(30.dp),
    showBorder: Boolean = true,
    forceClear: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val theme = LocalAquaColors.current
    val settings = LocalAppSettings.current
    val level = if (forceClear) GlassLevel.TRANSPARENT else settings.glassLevel

    val tintColor = when {
        theme.isDark && level == GlassLevel.TRANSPARENT -> Color(0xFF10131C).copy(alpha = 0.22f)
        theme.isDark && level == GlassLevel.STANDARD -> Color(0xFF141824).copy(alpha = 0.44f)
        theme.isDark && level == GlassLevel.FROSTED -> Color(0xFF141824).copy(alpha = 0.68f)
        !theme.isDark && level == GlassLevel.TRANSPARENT -> Color.White.copy(alpha = 0.35f)
        !theme.isDark && level == GlassLevel.STANDARD -> Color.White.copy(alpha = 0.58f)
        else -> Color.White.copy(alpha = 0.82f)
    }

    val bgColor = when {
        theme.isDark && level == GlassLevel.FROSTED -> Color(0xFF0E1018).copy(alpha = 0.45f)
        !theme.isDark && level == GlassLevel.FROSTED -> Color.White.copy(alpha = 0.50f)
        else -> Color.Transparent
    }

    val baseStyle = if (level == GlassLevel.TRANSPARENT) GlassStyle.clear else GlassStyle.regular
    val glassStyle = baseStyle.then {
        shape(shape)
        tint(tintColor)
        backgroundColor(bgColor)
        edgeShadow(Color.Transparent)
        specularIntensity(if (theme.isDark) 0.45f else 0.72f)
    }

    val borderBrush = if (theme.isDark) {
        Brush.linearGradient(listOf(Color.White.copy(0.36f), Color.White.copy(0.08f), Color.White.copy(0.22f)))
    } else {
        Brush.linearGradient(listOf(Color.White.copy(0.95f), Color.Black.copy(0.08f), Color.White.copy(0.85f)))
    }

    Box(
        modifier = modifier
            .clip(shape)
            .hazeGlass(input = HazeInput.Sources(hazeState), style = glassStyle)
            .then(if (showBorder) Modifier.border(0.8.dp, borderBrush, shape) else Modifier),
        content = content
    )
}

fun formatDuration(ms: Long): String {
    val sec = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(sec / 60, sec % 60)
}
