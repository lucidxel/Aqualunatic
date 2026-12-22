```kotlin
package com.aqualunatic.player.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aqualunatic.player.ui.AmbientColors
import com.aqualunatic.player.ui.AppSettings
import com.aqualunatic.player.ui.GlassIntensity
import com.aqualunatic.player.ui.GlassStyleMode
import com.aqualunatic.player.ui.UiStyle
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

data class AqualunaticColors(
    val isDark: Boolean,
    val isM3: Boolean,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val background: Color,
    val surfaceContainerHigh: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val cardFallback: Color,
    val hairlineBorder: Color,
    val borderWidth: Dp
)

val LocalAquaColors = compositionLocalOf {
    AqualunaticColors(
        isDark = true,
        isM3 = false,
        accent = Color.White,
        onAccent = Color(0xFF000000),
        accentContainer = Color(0xFF28282C),
        onAccentContainer = Color.White,
        background = Color(0xFF000000),
        surfaceContainerHigh = Color(0xFF1C1C1E),
        textPrimary = Color.White,
        textSecondary = Color.White.copy(alpha = 0.62f),
        cardFallback = Color(0xFF1C1C1E),
        hairlineBorder = Color.White.copy(alpha = 0.14f),
        borderWidth = 0.55.dp
    )
}

val LocalAppSettings = compositionLocalOf { AppSettings() }

val AquaTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 33.sp,
        lineHeight = 37.sp,
        letterSpacing = (-0.75).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.35).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.25).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.15).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.1).sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = (-0.05).sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 9.sp,
        lineHeight = 10.sp,
        letterSpacing = 0.sp
    )
)

@Composable
fun ProvideAqualunaticTheme(
    settings: AppSettings,
    ambientColors: AmbientColors = AmbientColors(),
    content: @Composable () -> Unit
) {
    val isDark = settings.isDarkTheme
    val isM3 = settings.uiStyle == UiStyle.M3_EXPRESSIVE

    val seed = remember(ambientColors.primary, ambientColors.secondary) {
        val base = if (ambientColors.secondary.luminance() > 0.08f) ambientColors.secondary else ambientColors.primary
        if (base == Color(0xFF1C1C1E) || base == Color(0xFF2C2C2E)) Color(0xFF7C8CFF) else base
    }
    val m3Primary by animateColorAsState(
        targetValue = if (isDark) lerp(seed, Color.White, 0.42f) else lerp(seed, Color(0xFF1A1A26), 0.30f),
        animationSpec = tween(550),
        label = "m3Primary"
    )
    val m3Container by animateColorAsState(
        targetValue = if (isDark) lerp(seed, Color(0xFF14141B), 0.56f) else lerp(seed, Color.White, 0.72f),
        animationSpec = tween(550),
        label = "m3Container"
    )
    val m3Bg by animateColorAsState(
        targetValue = if (isDark) lerp(seed, Color(0xFF0E0E13), 0.90f) else lerp(seed, Color(0xFFFBF8FF), 0.92f),
        animationSpec = tween(550),
        label = "m3Bg"
    )
    val m3Card by animateColorAsState(
        targetValue = if (isDark) lerp(seed, Color(0xFF1B1B24), 0.84f) else lerp(seed, Color(0xFFEEE8F7), 0.86f),
        animationSpec = tween(550),
        label = "m3Card"
    )

    val colors = if (isM3) {
        AqualunaticColors(
            isDark = isDark,
            isM3 = true,
            accent = m3Primary,
            onAccent = if (isDark) Color(0xFF14131D) else Color.White,
            accentContainer = m3Container,
            onAccentContainer = if (isDark) lerp(seed, Color.White, 0.80f) else lerp(seed, Color(0xFF12101A), 0.65f),
            background = m3Bg,
            surfaceContainerHigh = m3Card,
            textPrimary = if (isDark) Color(0xFFF5F3FA) else Color(0xFF1A1822),
            textSecondary = if (isDark) Color(0xFFE5E1F0).copy(alpha = 0.65f) else Color(0xFF2A2635).copy(alpha = 0.64f),
            cardFallback = m3Card,
            hairlineBorder = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f),
            borderWidth = 0.65.dp
        )
    } else {
        AqualunaticColors(
            isDark = isDark,
            isM3 = false,
            accent = if (isDark) Color.White else Color(0xFF111114),
            onAccent = if (isDark) Color(0xFF000000) else Color.White,
            accentContainer = if (isDark) Color(0xFF262629) else Color(0xFFE9E9EE),
            onAccentContainer = if (isDark) Color.White else Color(0xFF111114),
            background = if (isDark) Color(0xFF000000) else Color(0xFFF2F2F7),
            surfaceContainerHigh = if (isDark) Color(0xFF1C1C1E) else Color.White,
            textPrimary = if (isDark) Color.White else Color(0xFF111114),
            textSecondary = if (isDark) Color.White.copy(alpha = 0.60f) else Color(0xFF111114).copy(alpha = 0.56f),
            cardFallback = if (isDark) Color(0xFF1C1C1E) else Color.White,
            hairlineBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.09f),
            borderWidth = 0.55.dp
        )
    }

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
    if (theme.isM3 && dynamicEnabled) {
        val topTint = if (theme.isDark) lerp(colors.primary, theme.background, 0.76f) else lerp(colors.primary, theme.background, 0.85f)
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0f to topTint, 0.45f to theme.background, 1f to theme.background))
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(theme.background)
        )
    }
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

    val surfaceModifier = if (theme.isM3) {
        val isStrong = intensity == GlassIntensity.HIGH
        val radius = if (isStrong) 36.dp else 26.dp
        val bg = theme.surfaceContainerHigh.copy(alpha = if (isStrong) 0.94f else 0.84f)
        val blurStyle = remember(theme.isDark, radius, bg) {
            HazeBlurStyle {
                blurEnabled(true)
                blurRadius(radius)
                noiseFactor(0.02f)
                backgroundColor(bg)
                colorEffects(listOf(HazeColorEffect.tint(bg)))
                fallbackColorEffect(HazeColorEffect.tint(theme.surfaceContainerHigh.copy(alpha = 0.96f)))
            }
        }
        Modifier.hazeBlur(input = HazeInput.Sources(hazeState), style = blurStyle)
    } else if (mode == GlassStyleMode.BLUR) {
        val isStrong = intensity == GlassIntensity.HIGH
        // HIGH softened from 42.dp -> 39.dp; LOW strengthened to 28.dp
        val radius = if (isStrong) 39.dp else 28.dp
        val blurBg = if (theme.isDark) {
            if (isStrong) Color(0xFF141418).copy(alpha = 0.82f) else Color(0xFF1E1E24).copy(alpha = 0.66f)
        } else {
            if (isStrong) Color(0xFFF4F5F8).copy(alpha = 0.84f) else Color.White.copy(alpha = 0.72f)
        }
        val blurTint = if (theme.isDark) {
            if (isStrong) Color(0xFF1B1B20).copy(alpha = 0.78f) else Color(0xFF26262C).copy(alpha = 0.56f)
        } else {
            if (isStrong) Color.White.copy(alpha = 0.80f) else Color.White.copy(alpha = 0.60f)
        }
        val fallbackTint = if (theme.isDark) {
            Color(0xFF181A20).copy(alpha = if (isStrong) 0.92f else 0.84f)
        } else {
            Color(0xFFF5F6FA).copy(alpha = if (isStrong) 0.92f else 0.86f)
        }
        val blurStyle = remember(theme.isDark, radius, blurBg, blurTint, fallbackTint) {
            HazeBlurStyle {
                blurEnabled(true)
                blurRadius(radius)
                noiseFactor(if (isStrong) 0.025f else 0.02f)
                backgroundColor(blurBg)
                colorEffects(listOf(HazeColorEffect.tint(blurTint)))
                fallbackColorEffect(HazeColorEffect.tint(fallbackTint))
            }
        }
        Modifier.hazeBlur(input = HazeInput.Sources(hazeState), style = blurStyle)
    } else {
        val isHighClear = intensity == GlassIntensity.HIGH
        val tintColor = when {
            theme.isDark && isHighClear -> Color(0xFF0A0C12).copy(alpha = 0.22f)
            theme.isDark -> Color(0xFF1A1C22).copy(alpha = 0.56f)
            isHighClear -> Color.White.copy(alpha = 0.34f)
            else -> Color.White.copy(alpha = 0.70f)
        }
        val bgColor = when {
            theme.isDark && !isHighClear -> Color(0xFF101218).copy(alpha = 0.26f)
            !theme.isDark && !isHighClear -> Color.White.copy(alpha = 0.30f)
            else -> Color.Transparent
        }
        val baseStyle = if (isHighClear) GlassStyle.clear else GlassStyle.regular
        val specular = when {
            isHighClear && theme.isDark -> 0.65f
            isHighClear -> 0.84f
            theme.isDark -> 0.40f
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

    Box(
        modifier = modifier
            .clip(shape)
            .then(surfaceModifier)
            .then(if (showBorder) Modifier.border(theme.borderWidth, theme.hairlineBorder, shape) else Modifier),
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
    val fill = if (theme.isM3) theme.surfaceContainerHigh else theme.cardFallback
    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .border(theme.borderWidth, theme.hairlineBorder, shape),
        content = content
    )
}

@Composable
fun ApplePauseIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val barWidth = size.width * 0.28f
        val barHeight = size.height * 0.78f
        val gap = size.width * 0.14f
        val startX = (size.width - (barWidth * 2 + gap)) / 2f
        val topY = (size.height - barHeight) / 2f
        val radius = CornerRadius(size.width * 0.085f, size.width * 0.085f)
        drawRoundRect(color = tint, topLeft = Offset(startX, topY), size = Size(barWidth, barHeight), cornerRadius = radius)
        drawRoundRect(color = tint, topLeft = Offset(startX + barWidth + gap, topY), size = Size(barWidth, barHeight), cornerRadius = radius)
    }
}

@Composable
fun ApplePlayIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.16f)
            lineTo(w * 0.84f, h * 0.50f)
            lineTo(w * 0.24f, h * 0.84f)
            close()
        }
        drawPath(color = tint, path = path)
        drawPath(color = tint, path = path, style = Stroke(width = w * 0.12f, join = StrokeJoin.Round, cap = StrokeCap.Round))
    }
}

@Composable
fun M3PlayPauseButton(
    isPlaying: Boolean,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val corner by animateDpAsState(
        targetValue = if (isPlaying) 24.dp else 44.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "m3PlayCorner"
    )
    Box(
        modifier = modifier
            .size(84.dp)
            .clip(RoundedCornerShape(corner))
            .background(containerColor)
            .bounceClick(0.92f, onClick),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isPlaying,
            transitionSpec = {
                (scaleIn(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)) + fadeIn(tween(140))) togetherWith
                    (scaleOut(tween(110)) + fadeOut(tween(110)))
            },
            label = "m3PlayIcon"
        ) { playing ->
            if (playing) ApplePauseIcon(tint = contentColor, modifier = Modifier.size(34.dp))
            else ApplePlayIcon(tint = contentColor, modifier = Modifier.size(36.dp))
        }
    }
}

fun formatDuration(ms: Long): String {
    val sec = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(sec / 60, sec % 60)
}
```
