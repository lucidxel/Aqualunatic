package com.aqualunatic.player.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.aqualunatic.player.ui.PlaybackProgress
import com.aqualunatic.player.ui.PlayerUiState
import com.aqualunatic.player.ui.components.LocalAquaColors
import com.aqualunatic.player.ui.components.bounceClick
import com.aqualunatic.player.ui.components.formatDuration
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Composable
fun NowPlayingScreen(
    state: PlayerUiState,
    progressFlow: StateFlow<PlaybackProgress>,
    expandProgress: Animatable<Float, AnimationVector1D>,
    screenHeightPx: Float,
    onCollapse: () -> Unit,
    onExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Long) -> Unit
) {
    val track = state.currentTrack ?: return
    val theme = LocalAquaColors.current
    val scope = rememberCoroutineScope()

    var dragH by remember { mutableFloatStateOf(0f) }

    val topColor by animateColorAsState(state.ambientColors.artworkTop, tween(600), label = "topColor")
    val bottomColor by animateColorAsState(state.ambientColors.artworkBottom, tween(600), label = "bottomColor")
    val lowerEndColor = lerp(bottomColor, Color(0xFF0A0B10), 0.18f)

    val isBright = bottomColor.luminance() > 0.58f
    val fgPrimary = if (isBright) Color(0xFF101218) else Color.White
    val fgSecondary = if (isBright) Color(0xFF101218).copy(0.68f) else Color.White.copy(0.72f)
    val isFav = track.id in state.favoriteIds

    val artScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.92f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "artScale"
    )
    val artCorner by animateDpAsState(
        targetValue = if (state.isPlaying) 0.dp else 22.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "artCorner"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = expandProgress.value.coerceIn(0f, 1f)
                translationY = (1f - p) * screenHeightPx
                val s = 0.88f + 0.12f * p
                scaleX = s
                scaleY = s
                alpha = (p * 4f).coerceIn(0f, 1f)
            }
            .background(
                Brush.verticalGradient(
                    0.0f to topColor,
                    0.55f to bottomColor,
                    1.0f to lowerEndColor
                )
            )
            .pointerInput(screenHeightPx) {
                val velocityTracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = { velocityTracker.resetTracking() },
                    onDragEnd = {
                        val velY = velocityTracker.calculateVelocity().y
                        if (velY > 650f || expandProgress.value < 0.78f) onCollapse() else onExpand()
                    },
                    onDragCancel = { onExpand() },
                    onVerticalDrag = { change, amount ->
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        scope.launch {
                            val delta = amount / screenHeightPx.coerceAtLeast(1f)
                            expandProgress.snapTo((expandProgress.value - delta).coerceIn(0f, 1f))
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 10.dp)
                    .width(42.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(fgPrimary.copy(alpha = 0.35f))
                    .bounceClick(0.9f, onCollapse)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.02f)
                    .graphicsLayer { scaleX = artScale; scaleY = artScale }
                    .clip(RoundedCornerShape(artCorner.coerceAtLeast(0.dp)))
                    .pointerInput(track.id, state.settings.swipeGestures) {
                        if (!state.settings.swipeGestures) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (dragH < -85f) onNext() else if (dragH > 85f) onPrevious()
                                dragH = 0f
                            },
                            onHorizontalDrag = { _, amount -> dragH += amount }
                        )
                    }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.MusicNote, null, tint = fgSecondary, modifier = Modifier.size(84.dp))
                    AsyncImage(
                        model = track.albumArtUri,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(24.dp)
                        .background(Brush.verticalGradient(listOf(topColor, Color.Transparent)))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(84.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, bottomColor)))
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = fgPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(3.dp))
                        Text("${track.artist} — ${track.album}", fontSize = 15.sp, color = fgSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onToggleFavorite(track.id) }) {
                        Icon(
                            if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            null,
                            tint = if (isFav) theme.accent else fgSecondary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                ProgressSliderSection(
                    progressFlow = progressFlow,
                    fallbackDurationMs = track.durationMs,
                    fgPrimary = fgPrimary,
                    fgSecondary = fgSecondary,
                    onSeek = onSeek
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Shuffle, null, tint = if (state.shuffleEnabled) theme.accent else fgSecondary, modifier = Modifier.size(24.dp))
                    }
                    Box(Modifier.size(72.dp).clip(CircleShape).bounceClick(0.84f, onPrevious), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.SkipPrevious, null, tint = fgPrimary, modifier = Modifier.size(50.dp))
                    }
                    Box(Modifier.size(76.dp).clip(CircleShape).bounceClick(0.82f, onPlayPause), contentAlignment = Alignment.Center) {
                        Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = fgPrimary, modifier = Modifier.size(68.dp))
                    }
                    Box(Modifier.size(72.dp).clip(CircleShape).bounceClick(0.84f, onNext), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.SkipNext, null, tint = fgPrimary, modifier = Modifier.size(50.dp))
                    }
                    IconButton(onClick = onCycleRepeat, modifier = Modifier.size(48.dp)) {
                        Icon(
                            if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            null,
                            tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) theme.accent else fgSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun ProgressSliderSection(
    progressFlow: StateFlow<PlaybackProgress>,
    fallbackDurationMs: Long,
    fgPrimary: Color,
    fgSecondary: Color,
    onSeek: (Long) -> Unit
) {
    val prog by progressFlow.collectAsStateWithLifecycle()
    var draggingSlider by remember { mutableStateOf(false) }
    var sliderPos by remember { mutableFloatStateOf(0f) }

    val dur = prog.durationMs.coerceAtLeast(fallbackDurationMs).coerceAtLeast(1L).toFloat()
    val value = if (draggingSlider) sliderPos else prog.positionMs.toFloat().coerceIn(0f, dur)

    Column {
        Slider(
            value = value,
            onValueChange = { draggingSlider = true; sliderPos = it },
            onValueChangeFinished = { draggingSlider = false; onSeek(sliderPos.toLong()) },
            valueRange = 0f..dur,
            colors = SliderDefaults.colors(
                thumbColor = fgPrimary,
                activeTrackColor = fgPrimary,
                inactiveTrackColor = fgPrimary.copy(0.24f)
            )
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDuration(value.toLong()), fontSize = 12.sp, color = fgSecondary)
            Text(formatDuration(dur.toLong()), fontSize = 12.sp, color = fgSecondary)
        }
    }
}
