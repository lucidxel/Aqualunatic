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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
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
import androidx.compose.ui.text.style.TextAlign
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
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val background: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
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
        onAccent = Color.Black,
        accentContainer = Color(0xFF2C2C2E),
        onAccentContainer = Color.White,
        secondaryContainer = Color(0xFF2C2C2E),
        onSecondaryContainer = Color.White,
        background = Color.Black,
        surfaceContainer = Color(0xFF161618),
        surfaceContainerHigh = Color(0xFF1C1C1E),
        surfaceContainerHighest = Color(0xFF2C2C2E),
        textPrimary = Color.White,
        textSecondary = Color.White.copy(alpha = 0.58f),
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
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 30.sp,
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
        fontSize = 9.5.sp,
        lineHeight = 11.sp,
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
        if (base == Color(0xFF1C1C1E) || base == Color(0xFF2C2C2E)) Color(0xFF7B8AFF) else base
    }

    val m3Primary by animateColorAsState(
        targetValue = if (isDark) lerp(seed, Color.White, 0.42f) else lerp(seed, Color(0xFF1B1B24), 0.32f),
        animationSpec = tween(600),
        label = "m3Primary"
    )
    val m3PrimaryContainer by animateColorAsState(
        targetValue = if (isDark) lerp(seed, Color(0xFF141418), 0.56f) else lerp(seed, Color.White, 0.72f),
        animationSpec = tween(600),
        label = "m3PrimaryContainer"
    )
    val m3Bg by animateColorAsState(
        targetValue = if (isDark) lerp(seed, Color(0xFF0E0E13), 0.90f) else lerp(seed, Color(0xFFFBF8FF), 0.92f),
        animationSpec = tween(600),
        label = "m3Bg"
    )
    val m3Surface by animateColorAsState(
        targetValue = if (isDark) lerp(seed, Color(0xFF17171E), 0.85f) else lerp(seed, Color(0xFFF3EFFA), 0.88f),
        animationSpec = tween(600),
        label = "m3Surface"
    )
    val m3SurfaceHigh by animateColorAsState(
        targetValue = if (isDark) lerp(seed, Color(0xFF21212B), 0.82f) else lerp(seed, Color(0xFFECE6F6), 0.84f),
        animationSpec = tween(600),
        label = "m3SurfaceHigh"
    )
    val m3SurfaceHighest by animateColorAsState(
        targetValue = if (isDark) lerp(seed, Color(0xFF2B2B38), 0.78f) else lerp(seed, Color(0xFFE3DCF0), 0.80f),
        animationSpec = tween(600),
        label = "m3SurfaceHighest"
    )

    val colors = if (isM3) {
        AqualunaticColors(
            isDark = isDark,
            isM3 = true,
            accent = m3Primary,
            onAccent = if (isDark) Color(0xFF14131D) else Color.White,
            accentContainer = m3PrimaryContainer,
            onAccentContainer = if (isDark) lerp(seed, Color.White, 0.80f) else lerp(seed, Color(0xFF111018), 0.65f),
            secondaryContainer = m3SurfaceHighest,
            onSecondaryContainer = if (isDark) Color(0xFFEAE6F5) else Color(0xFF1F1B2C),
            background = m3Bg,
            surfaceContainer = m3Surface,
            surfaceContainerHigh = m3SurfaceHigh,
            surfaceContainerHighest = m3SurfaceHighest,
            textPrimary = if (isDark) Color(0xFFF5F3FA) else Color(0xFF1A1822),
            textSecondary = if (isDark) Color(0xFFE5E1F0).copy(alpha = 0.66f) else Color(0xFF2A2635).copy(alpha = 0.66f),
            cardFallback = m3SurfaceHigh,
            hairlineBorder = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f),
            borderWidth = 0.7.dp
        )
    } else {
        AqualunaticColors(
            isDark = isDark,
            isM3 = false,
            accent = if (isDark) Color.White else Color(0xFF111114),
            onAccent = if (isDark) Color.Black else Color.White,
            accentContainer = if (isDark) Color(0xFF242426) else Color(0xFFE8E8ED),
            onAccentContainer = if (isDark) Color.White else Color(0xFF111114),
            secondaryContainer = if (isDark) Color(0xFF1F1F22) else Color(0xFFECECF1),
            onSecondaryContainer = if (isDark) Color.White else Color(0xFF111114),
            background = if (isDark) Color(0xFF000000) else Color(0xFFF2F2F7),
            surfaceContainer = if (isDark) Color(0xFF141416) else Color.White,
            surfaceContainerHigh = if (isDark) Color(0xFF1C1C1E) else Color.White,
            surfaceContainerHighest = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA),
            textPrimary = if (isDark) Color.White else Color(0xFF111114),
            textSecondary = if (isDark) Color.White.copy(alpha = 0.58f) else Color(0xFF111114).copy(alpha = 0.54f),
            cardFallback = if (isDark) Color(0xFF1C1C1E) else Color.White,
            hairlineBorder = if (isDark) Color.White.copy(alpha = 0.13f) else Color.Black.copy(alpha = 0.09f),
            borderWidth = 0.55.dp
        )
    }

    val m3Scheme = if (isDark) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accentContainer,
            onPrimaryContainer = colors.onAccentContainer,
            secondaryContainer = colors.secondaryContainer,
            onSecondaryContainer = colors.onSecondaryContainer,
            background = colors.background,
            surface = colors.surfaceContainerHigh,
            onSurface = colors.textPrimary,
            onBackground = colors.textPrimary
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.accentContainer,
            onPrimaryContainer = colors.onAccentContainer,
            secondaryContainer = colors.secondaryContainer,
            onSecondaryContainer = colors.onSecondaryContainer,
            background = colors.background,
            surface = colors.surfaceContainerHigh,
            onSurface = colors.textPrimary,
            onBackground = colors.textPrimary
        )
    }

    CompositionLocalProvider(
        LocalAquaColors provides colors,
        LocalAppSettings provides settings
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = AquaTypography,
            content = content
        )
    }
}

fun Modifier.bounceClick(scaleOnPress: Float = 0.96f, onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleOnPress else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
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
        val topTint = if (theme.isDark) lerp(colors.primary, theme.background, 0.78f) else lerp(colors.primary, theme.background, 0.86f)
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to topTint,
                        0.45f to theme.background,
                        1f to theme.background
                    )
                )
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
    forceClear: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val theme = LocalAquaColors.current
    val settings = LocalAppSettings.current
    val effectiveMode = if (forceClear) GlassStyleMode.LIQUID_GLASS else settings.glassMode
    val effectiveIntensity = settings.glassIntensity

    val surfaceModifier = if (theme.isM3 && !forceClear) {
        val bg = theme.surfaceContainerHigh.copy(alpha = if (effectiveIntensity == GlassIntensity.HIGH) 0.94f else 0.84f)
        val blurRadius = if (effectiveIntensity == GlassIntensity.HIGH) 36.dp else 24.dp
        val blurStyle = remember(theme.isDark, bg, blurRadius) {
            HazeBlurStyle {
                blurEnabled(true)
                blurRadius(blurRadius)
                noiseFactor(0.02f)
                backgroundColor(bg)
                colorEffects(listOf(HazeColorEffect.tint(bg)))
                fallbackColorEffect(HazeColorEffect.tint(theme.surfaceContainerHigh.copy(alpha = 0.96f)))
            }
        }
        Modifier.hazeBlur(input = HazeInput.Sources(hazeState), style = blurStyle)
    } else if (effectiveMode == GlassStyleMode.BLUR) {
        val blurRadius = if (effectiveIntensity == GlassIntensity.HIGH) 39.dp else 28.dp
        val bgAlpha = if (effectiveIntensity == GlassIntensity.HIGH) {
            if (theme.isDark) 0.72f else 0.78f
        } else {
            if (theme.isDark) 0.56f else 0.64f
        }
        val tintAlpha = if (effectiveIntensity == GlassIntensity.HIGH) {
            if (theme.isDark) 0.76f else 0.82f
        } else {
            if (theme.isDark) 0.60f else 0.68f
        }
        val blurBg = if (theme.isDark) Color(0xFF14151A).copy(alpha = bgAlpha) else Color(0xFFF6F6FA).copy(alpha = bgAlpha)
        val blurTint = if (theme.isDark) Color(0xFF1C1D24).copy(alpha = tintAlpha) else Color.White.copy(alpha = tintAlpha)
        val fallbackTint = if (theme.isDark) Color(0xFF191A20).copy(alpha = 0.94f) else Color(0xFFF5F5F9).copy(alpha = 0.95f)
        val blurStyle = remember(theme.isDark, effectiveIntensity, blurBg, blurTint, fallbackTint, blurRadius) {
            HazeBlurStyle {
                blurEnabled(true)
                blurRadius(blurRadius)
                noiseFactor(0.025f)
                backgroundColor(blurBg)
                colorEffects(listOf(HazeColorEffect.tint(blurTint)))
                fallbackColorEffect(HazeColorEffect.tint(fallbackTint))
            }
        }
        Modifier.hazeBlur(input = HazeInput.Sources(hazeState), style = blurStyle)
    } else {
        val isHighClear = forceClear || effectiveIntensity == GlassIntensity.HIGH
        val tintColor = when {
            theme.isDark && isHighClear -> Color(0xFF0A0C12).copy(alpha = 0.24f)
            theme.isDark -> Color(0xFF101218).copy(alpha = 0.42f)
            isHighClear -> Color.White.copy(alpha = 0.42f)
            else -> Color.White.copy(alpha = 0.60f)
        }
        val bgColor = when {
            theme.isDark && !isHighClear -> Color(0xFF0A0C12).copy(alpha = 0.22f)
            !theme.isDark && !isHighClear -> Color.White.copy(alpha = 0.28f)
            else -> Color.Transparent
        }
        val baseStyle = if (isHighClear) GlassStyle.clear else GlassStyle.regular
        val specular = when {
            isHighClear && theme.isDark -> 0.54f
            isHighClear -> 0.78f
            theme.isDark -> 0.36f
            else -> 0.54f
        }
        val glassStyle = remember(shape, tintColor, bgColor, theme.isDark, isHighClear, specular) {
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

/**
 * Square-ish bold rounded Pause bars matching the Apple Music reference screenshot.
 */
@Composable
fun ApplePauseIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val barWidth = size.width * 0.28f
        val barHeight = size.height * 0.80f
        val gap = size.width * 0.14f
        val startX = (size.width - (barWidth * 2 + gap)) / 2f
        val topY = (size.height - barHeight) / 2f
        val radius = CornerRadius(size.width * 0.085f, size.width * 0.085f)

        drawRoundRect(
            color = tint,
            topLeft = Offset(startX, topY),
            size = Size(barWidth, barHeight),
            cornerRadius = radius
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(startX + barWidth + gap, topY),
            size = Size(barWidth, barHeight),
            cornerRadius = radius
        )
    }
}

/**
 * Thick rounded Play triangle matching Apple Music's Now Playing weight.
 */
@Composable
fun ApplePlayIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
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
        drawPath(
            color = tint,
            path = path,
            style = Stroke(
                width = w * 0.12f,
                join = StrokeJoin.Round,
                cap = StrokeCap.Round
            )
        )
    }
}

/**
 * Expressive Material 3 Play/Pause button that morphs between Circle and Squircle.
 */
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
            if (playing) {
                ApplePauseIcon(tint = contentColor, modifier = Modifier.size(34.dp))
            } else {
                ApplePlayIcon(tint = contentColor, modifier = Modifier.size(36.dp))
            }
        }
    }
}

@Composable
fun HiResAudioMonoBadge(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Text(
                text = "Hi·Res",
                color = tint,
                fontSize = 8.sp,
                lineHeight = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp,
                textAlign = TextAlign.Center
            )
            Canvas(modifier = Modifier.size(width = 24.dp, height = 3.dp)) {
                val path = Path().apply {
                    moveTo(0f, 0.3f)
                    cubicTo(
                        size.width * 0.30f, size.height * 1.15f,
                        size.width * 0.70f, size.height * 1.15f,
                        size.width, 0.3f
                    )
                }
                drawPath(
                    path = path,
                    color = tint.copy(alpha = 0.9f),
                    style = Stroke(width = 1.2f, cap = StrokeCap.Round)
                )
            }
            Text(
                text = "AUDIO",
                color = tint,
                fontSize = 5.4.sp,
                lineHeight = 6.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Interactive Hi-Res badge that smoothly shrinks with blur into "HI-RES Audio" text and back.
 */
@Composable
fun InteractiveHiResBadge(
    isLossless: Boolean,
    fallbackLabel: String,
    tint: Color,
    containerBg: Color,
    borderColor: Color,
    borderWidth: Dp,
    modifier: Modifier = Modifier
) {
    var showText by remember { mutableStateOf(false) }

    val contentBlur by animateDpAsState(
        targetValue = 0.dp,
        animationSpec = tween(260),
        label = "hiResBlur"
    )

    Box(
        modifier = modifier
            .height(26.dp)
            .clip(CircleShape)
            .background(containerBg)
            .border(borderWidth, borderColor, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (isLossless) showText = !showText
            }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        if (!isLossless) {
            Text(
                text = fallbackLabel,
                color = tint,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            )
        } else {
            AnimatedContent(
                targetState = showText,
                transitionSpec = {
                    (fadeIn(tween(260)) + scaleIn(
                        initialScale = 0.58f,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                    )) togetherWith (fadeOut(tween(220)) + scaleOut(
                        targetScale = 0.58f,
                        animationSpec = tween(220)
                    ))
                },
                label = "hiResMorph"
            ) { expanded ->
                val targetBlur by animateDpAsState(
                    targetValue = if (transition.isRunning) 6.dp else contentBlur,
                    animationSpec = tween(180),
                    label = "hiResSwapBlur"
                )
                Box(
                    modifier = Modifier.blur(targetBlur),
                    contentAlignment = Alignment.Center
                ) {
                    if (expanded) {
                        Text(
                            text = "HI-RES Audio",
                            color = tint,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.1.sp,
                            maxLines = 1
                        )
                    } else {
                        HiResAudioMonoBadge(
                            tint = tint,
                            modifier = Modifier.height(20.dp)
                        )
                    }
                }
            }
        }
    }
}

fun formatDuration(ms: Long): String {
    val sec = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(sec / 60, sec % 60)
}
