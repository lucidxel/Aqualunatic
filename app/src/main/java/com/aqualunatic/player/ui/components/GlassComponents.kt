package com.aqualunatic.player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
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
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

val AppleRed = Color(0xFFFA2D48)
val AquaAccent = Color(0xFF64D2FF)

@Composable
fun LiquidAmbientBackground(colors: AmbientColors, modifier: Modifier = Modifier) {
    val c1 by animateColorAsState(colors.primary, tween(1100), label = "c1")
    val c2 by animateColorAsState(colors.secondary, tween(1100), label = "c2")
    val c3 by animateColorAsState(colors.tertiary, tween(1100), label = "c3")
    val drift by rememberInfiniteTransition(label = "mesh").animateFloat(
        0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse), label = "drift"
    )
    Canvas(modifier = modifier.fillMaxSize().background(Color(0xFF07080D))) {
        drawCircle(Brush.radialGradient(listOf(c1.copy(0.55f), Color.Transparent), Offset(size.width * (0.25f + 0.25f * drift), size.height * 0.2f), size.width * 0.95f))
        drawCircle(Brush.radialGradient(listOf(c2.copy(0.42f), Color.Transparent), Offset(size.width * (0.85f - 0.3f * drift), size.height * 0.48f), size.width * 0.85f))
        drawCircle(Brush.radialGradient(listOf(c3.copy(0.5f), Color.Transparent), Offset(size.width * 0.45f, size.height * (0.85f - 0.15f * drift)), size.width * 0.9f))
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
    val borderBrush = Brush.linearGradient(listOf(Color.White.copy(0.45f), Color.White.copy(0.10f), Color.White.copy(0.25f)))
    Box(
        modifier = modifier
            .clip(shape)
            .hazeGlass(input = HazeInput.Sources(hazeState), style = if (clear) GlassStyle.clear else GlassStyle.regular)
            .border(0.8.dp, borderBrush, shape),
        content = content
    )
}

fun formatDuration(ms: Long): String {
    val sec = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(sec / 60, sec % 60)
}
