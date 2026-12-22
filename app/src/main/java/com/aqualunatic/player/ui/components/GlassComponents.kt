package com.aqualunatic.player.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.aqualunatic.player.ui.AmbientColors
import com.aqualunatic.player.ui.AppSettings
import com.aqualunatic.player.ui.GlassIntensity
import com.aqualunatic.player.ui.GlassStyleMode
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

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
        onAccent = Color(0xFF000000),
        background = Color(0xFF000000),
        textPrimary = Color.White,
        textSecondary = Color.White.copy(alpha = 0.62f),
        cardFallback = Color(0xFF1C1C1E)
    )
}

val LocalAppSettings = compositionLocalOf { AppSettings() }

@Composable
fun ProvideAqualunaticTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val isDark = settings.isDarkTheme
    val accent = if (isDark) Color.White else Color(0xFF111114)
    val onAccent = if (isDark) Color(0xFF000000) else Color.White

    val colors = AqualunaticColors(
        isDark = isDark,
        accent = accent,
        onAccent = onAccent,
        background = if (isDark) Color(0xFF000000) else Color(0xFFF2F2F7),
        textPrimary = if (isDark) Color.White else Color(0xFF111114),
        textSecondary = if (isDark) Color.White.copy(alpha = 0.60f) else Color(0xFF111114).copy(alpha = 0.56f),
        cardFallback = if (isDark) Color(0xFF1C1C1E) else Color.White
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
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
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
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.background)
    )
}

@Composable
fun LiquidGlassSurface(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(30.dp),
    showBorder: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val theme = LocalAquaColors.current
    val settings = LocalAppSettings.current
    val mode = settings.glassMode
    val intensity = settings.glassIntensity

    val surfaceModifier = if (mode == GlassStyleMode.BLUR) {
        val radius = if (intensity == GlassIntensity.HIGH) 16.dp else 7.dp
        val blurBg = if (theme.isDark) {
            Color(0xFF161619).copy(alpha = if (intensity == GlassIntensity.HIGH) 0.44f else 0.52f)
        } else {
            Color(0xFFF6F7FB).copy(alpha = if (intensity == GlassIntensity.HIGH) 0.50f else 0.62f)
        }
        val blurTint = if (theme.isDark) {
            Color(0xFF1F1F24).copy(alpha = if (intensity == GlassIntensity.HIGH) 0.42f else 0.34f)
        } else {
            Color.White.copy(alpha = if (intensity == GlassIntensity.HIGH) 0.52f else 0.42f)
        }
        val fallbackTint = if (theme.isDark) Color(0xFF181A20).copy(alpha = 0.88f) else Color(0xFFF5F6FA).copy(alpha = 0.92f)
        val blurStyle = remember(theme.isDark, radius, blurBg, blurTint, fallbackTint) {
            HazeBlurStyle {
                blurEnabled(true)
                blurRadius(radius)
                noiseFactor(0.02f)
                backgroundColor(blurBg)
                colorEffects(listOf(HazeColorEffect.tint(blurTint)))
                fallbackColorEffect(HazeColorEffect.tint(fallbackTint))
            }
        }
        Modifier.hazeBlur(input = HazeInput.Sources(hazeState), style = blurStyle)
    } else {
        val isHighClear = intensity == GlassIntensity.HIGH
        val tintColor = when {
            theme.isDark && isHighClear -> Color(0xFF0A0C12).copy(alpha = 0.24f)
            theme.isDark -> Color(0xFF14161C).copy(alpha = 0.52f)
            isHighClear -> Color.White.copy(alpha = 0.38f)
            else -> Color.White.copy(alpha = 0.68f)
        }
        val bgColor = when {
            theme.isDark && !isHighClear -> Color(0xFF0C0E14).copy(alpha = 0.22f)
            !theme.isDark && !isHighClear -> Color.White.copy(alpha = 0.28f)
            else -> Color.Transparent
        }
        val baseStyle = if (isHighClear) GlassStyle.clear else GlassStyle.regular
        val specular = when {
            isHighClear && theme.isDark -> 0.62f
            isHighClear -> 0.82f
            theme.isDark -> 0.38f
            else -> 0.56f
        }
        val glassStyle = remember(shape, tintColor, bgColor, theme.isDark, intensity, specular) {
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
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val theme = LocalAquaColors.current
    val fill = if (theme.isDark) Color(0xFF1C1C1E) else Color.White
    val borderColor = if (theme.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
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
