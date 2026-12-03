package com.aqualunatic.player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.aqualunatic.player.ui.AmbientColors
import com.aqualunatic.player.ui.theme.DeepObsidian
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

@Composable
fun LiquidAmbientBackground(
    colors: AmbientColors,
    modifier: Modifier = Modifier
) {
    val primary by animateColorAsState(colors.primary, tween(1200), label = "primary")
    val secondary by animateColorAsState(colors.secondary, tween(1200), label = "secondary")
    val tertiary by animateColorAsState(colors.tertiary, tween(1200), label = "tertiary")

    val transition = rememberInfiniteTransition(label = "mesh")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(DeepObsidian)
    ) {
        val w = size.width
        val h = size.height

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(w * (0.25f + 0.25f * drift), h * 0.2f),
                radius = w * 0.95f
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = 0.42f), Color.Transparent),
                center = Offset(w * (0.85f - 0.3f * drift), h * 0.48f),
                radius = w * 0.85f
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tertiary.copy(alpha = 0.5f), Color.Transparent),
                center = Offset(w * 0.45f, h * (0.85f - 0.15f * drift)),
                radius = w * 0.9f
            )
        )
    }
}

@Composable
fun LiquidGlassSurface(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    clear: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val glassStyle = if (clear) GlassStyle.clear else GlassStyle.regular
    val specularBorder = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.45f),
            Color.White.copy(alpha = 0.12f),
            Color.White.copy(alpha = 0.25f)
        )
    )

    Box(
        modifier = modifier
            .clip(shape)
            .hazeGlass(
                input = HazeInput.Sources(hazeState),
                style = glassStyle
            )
            .border(width = 0.8.dp, brush = specularBorder, shape = shape),
        content = content
    )
}

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
