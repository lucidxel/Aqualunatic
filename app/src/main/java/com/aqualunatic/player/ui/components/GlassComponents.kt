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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.aqualunatic.player.ui.AmbientColors
import com.aqualunatic.player.ui.AppSettings
import com.aqualunatic.player.ui.GlassLevel
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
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
        accent = Color.White,
        onAccent = Color(0xFF101218),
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
        background = if (isDark) Color(0xFF07080D) else Color(0xFFF7F8FC),
        textPrimary = if (isDark) Color.White else Color(0xFF101218),
        textSecondary = if (isDark) Color.White.copy(alpha = 0.68f) else Color(0xFF101218).copy(alpha = 0.62f),
        cardFallback = if (isDark) Color(0xFF161822) else Color.White.copy(alpha = 0.88f)
    )
    CompositionLocalProvider(
        LocalAquaColors provides colors,
        LocalAppSettings provides settings,
        content = content
    )
}

fun Modifier.bounceClick(scaleOnPress: Float = 1.04f, onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleOnPress else 1f,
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
    val topTarget = when {
        theme.isDark && dynamicEnabled -> colors.primary.copy(alpha = 0.18f)
        theme.isDark && !dynamicEnabled -> theme.accent.copy(alpha = 0.10f)
        !theme.isDark && dynamicEnabled -> lerp(colors.secondary, Color.White, 0.72f)
        else -> Color(0xFFE4EDFF)
    }
    val topColor by animateColorAsState(topTarget, tween(650), label = "topTint")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = listOf(topColor, baseBg, baseBg)))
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

    val surfaceModifier = if (level == GlassLevel.FROSTED) {
        val blurBg = if (theme.isDark) Color(0xFF14161D).copy(alpha = 0.45f) else Color(0xFFF6F7FB).copy(alpha = 0.55f)
        val blurTint = if (theme.isDark) Color(0xFF1C1E26).copy(alpha = 0.52f) else Color.White.copy(alpha = 0.62f)
        val fallbackTint = if (theme.isDark) Color(0xFF181A22).copy(alpha = 0.86f) else Color(0xFFF5F6FA).copy(alpha = 0.90f)
        val blurStyle = remember(theme.isDark, blurBg, blurTint, fallbackTint) {
            HazeBlurStyle {
                blurEnabled(true)
                blurRadius(18.dp)
                noiseFactor(0.03f)
                backgroundColor(blurBg)
                colorEffects(listOf(HazeColorEffect.tint(blurTint)))
                fallbackColorEffect(HazeColorEffect.tint(fallbackTint))
            }
        }
        Modifier.hazeBlur(input = HazeInput.Sources(hazeState), style = blurStyle)
    } else {
        val tintColor = when {
            theme.isDark && level == GlassLevel.TRANSPARENT -> Color(0xFF0A0C12).copy(alpha = 0.28f)
            theme.isDark -> Color(0xFF101218).copy(alpha = 0.34f)
            level == GlassLevel.TRANSPARENT -> Color.White.copy(alpha = 0.46f)
            else -> Color.White.copy(alpha = 0.56f)
        }

        val bgColor = when {
            theme.isDark && level == GlassLevel.STANDARD -> Color(0xFF090B10).copy(alpha = 0.16f)
            !theme.isDark && level == GlassLevel.STANDARD -> Color.White.copy(alpha = 0.22f)
            else -> Color.Transparent
        }

        val baseStyle = if (level == GlassLevel.TRANSPARENT) GlassStyle.clear else GlassStyle.regular
        val specular = when {
            level == GlassLevel.TRANSPARENT && theme.isDark -> 0.58f
            level == GlassLevel.TRANSPARENT -> 0.80f
            theme.isDark -> 0.42f
            else -> 0.60f
        }
        val glassStyle = remember(shape, tintColor, bgColor, theme.isDark, level, specular) {
            baseStyle.then {
                shape(shape)
                tint(tintColor)
                backgroundColor(bgColor)
                edgeShadow(Color.Transparent)
                specularIntensity(specular)
            }
        }
        Modifier.hazeGlass(input = HazeInput.Sources(hazeState), style = glassStyle)
    }

    val borderColor = if (theme.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)

    Box(
        modifier = modifier
            .clip(shape)
            .then(surfaceModifier)
            .then(if (showBorder) Modifier.border(1.dp, borderColor, shape) else Modifier),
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
    val fill = if (theme.isDark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.78f)
    val borderColor = if (theme.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .border(1.dp, borderColor, shape),
        content = content
    )
}

fun formatDuration(ms: Long): String {
    val sec = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(sec / 60, sec % 60)
}
