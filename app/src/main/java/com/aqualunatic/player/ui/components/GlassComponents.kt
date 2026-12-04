package com.aqualunatic.player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.aqualunatic.player.ui.AmbientColors
import com.aqualunatic.player.ui.AppSettings
import com.aqualunatic.player.ui.GlassLevel
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur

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

fun Modifier.bounceClick(scaleDown: Float = 0.96f, onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "bounce"
    )
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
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
                    colors = listOf(topTint.copy(alpha = tintAlpha), baseBg, baseBg)
                )
            )
    )
}

// Быстрый Liquid Glass: аппаратный blur + глянцевый блик iOS 26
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

    val blurDp = when (level) {
        GlassLevel.TRANSPARENT -> 14.dp
        GlassLevel.STANDARD -> 24.dp
        GlassLevel.FROSTED -> 34.dp
    }

    val topGlowAlpha = when {
        theme.isDark && level == GlassLevel.TRANSPARENT -> 0.14f
        theme.isDark && level == GlassLevel.STANDARD -> 0.20f
        theme.isDark && level == GlassLevel.FROSTED -> 0.24f
        !theme.isDark && level == GlassLevel.TRANSPARENT -> 0.55f
        !theme.isDark && level == GlassLevel.STANDARD -> 0.72f
        else -> 0.88f
    }

    val baseAlpha = when {
        theme.isDark && level == GlassLevel.TRANSPARENT -> 0.24f
        theme.isDark && level == GlassLevel.STANDARD -> 0.46f
        theme.isDark && level == GlassLevel.FROSTED -> 0.72f
        !theme.isDark && level == GlassLevel.TRANSPARENT -> 0.34f
        !theme.isDark && level == GlassLevel.STANDARD -> 0.58f
        else -> 0.82f
    }

    val glassFill = if (theme.isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = topGlowAlpha * 0.45f),
                Color(0xFF141824).copy(alpha = baseAlpha),
                Color(0xFF0E111A).copy(alpha = baseAlpha)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = topGlowAlpha),
                Color(0xFFF6F8FC).copy(alpha = baseAlpha)
            )
        )
    }

    val blurStyle = remember(blurDp) { HazeBlurStyle { blurRadius(blurDp) } }

    val borderBrush = if (theme.isDark) {
        Brush.linearGradient(listOf(Color.White.copy(0.46f), Color.White.copy(0.10f), Color.White.copy(0.24f)))
    } else {
        Brush.linearGradient(listOf(Color.White, Color.Black.copy(0.08f), Color.White.copy(0.85f)))
    }

    Box(
        modifier = modifier
            .clip(shape)
            .hazeBlur(input = HazeInput.Sources(hazeState), style = blurStyle)
            .background(glassFill)
            .then(if (showBorder) Modifier.border(0.9.dp, borderBrush, shape) else Modifier),
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(22.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val theme = LocalAquaColors.current
    val fill = if (theme.isDark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.72f)
    val border = if (theme.isDark) {
        Brush.linearGradient(listOf(Color.White.copy(0.22f), Color.White.copy(0.05f)))
    } else {
        Brush.linearGradient(listOf(Color.White, Color.Black.copy(0.06f)))
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .border(0.7.dp, border, shape),
        content = content
    )
}

fun formatDuration(ms: Long): String {
    val sec = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(sec / 60, sec % 60)
}
