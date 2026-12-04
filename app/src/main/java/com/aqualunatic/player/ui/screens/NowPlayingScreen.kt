package com.aqualunatic.player.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.aqualunatic.player.ui.PlayerUiState
import com.aqualunatic.player.ui.components.LocalAquaColors
import com.aqualunatic.player.ui.components.formatDuration
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

@Composable
fun NowPlayingScreen(
    state: PlayerUiState,
    onCollapse: () -> Unit,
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
    val artHaze = rememberHazeState()
    val screenHeightPx = with(LocalDensity.current) { LocalConfiguration.current.screenHeightDp.dp.toPx() }

    val dragY = remember { Animatable(0f) }
    var dragH by remember { mutableFloatStateOf(0f) }
    var draggingSlider by remember { mutableStateOf(false) }
    var sliderPos by remember { mutableFloatStateOf(0f) }

    val bottomColor by animateColorAsState(
        targetValue = state.ambientColors.artworkBottom,
        animationSpec = tween(700),
        label = "bottomColor"
    )
    val deepBottomColor = lerp(bottomColor, Color(0xFF06070B), 0.45f)

    val progress = (dragY.value / screenHeightPx).coerceIn(0f, 1f)
    val scale = 1f - progress * 0.06f
    val corner = (progress * 32f).dp
    val isFav = track.id in state.favoriteIds

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = dragY.value
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(corner))
            .background(
                Brush.verticalGradient(
                    colors = listOf(bottomColor, deepBottomColor)
                )
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (dragY.value > 180f) {
                                dragY.animateTo(screenHeightPx, tween(220))
                                onCollapse()
                                dragY.snapTo(0f)
                            } else {
                                dragY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { dragY.animateTo(0f, spring()) }
                    },
                    onVerticalDrag = { _, amount ->
                        scope.launch {
                            dragY.snapTo((dragY.value + amount).coerceAtLeast(0f))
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
            // Индикатор свайпа вниз
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 10.dp)
                    .width(42.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.48f))
                    .clickable { onCollapse() }
            )

            // Обложка с плавным переходом нижней части в общий градиент
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.02f)
                    .pointerInput(track.id, state.settings.swipeGestures) {
                        if (!state.settings.swipeGestures) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (dragH < -100f) onNext() else if (dragH > 100f) onPrevious()
                                dragH = 0f
                            },
                            onHorizontalDrag = { _, amount -> dragH += amount }
                        )
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(artHaze)
                        .background(Color.Black.copy(0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(0.45f), modifier = Modifier.size(84.dp))
                    AsyncImage(
                        model = track.albumArtUri,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Мягкое размытие нижнего края обложки
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.28f)
                        .hazeBlur(
                            input = HazeInput.Sources(artHaze),
                            style = remember { HazeBlurStyle { blurRadius(26.dp) } }
                        )
                )

                // Плавный градиент от обложки вниз на весь экран
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.36f)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, bottomColor.copy(alpha = 0.65f), bottomColor)
                            )
                        )
                )
            }

            // Нижняя часть с информацией и крупными кнопками (выше, как в Apple Music)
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
                        Text(
                            text = track.title,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "${track.artist} — ${track.album}",
                            fontSize = 15.sp,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onToggleFavorite(track.id) }) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Избранное",
                            tint = if (isFav) theme.accent else Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Column {
                    val dur = state.durationMs.coerceAtLeast(1L).toFloat()
                    val value = if (draggingSlider) sliderPos else state.positionMs.toFloat().coerceIn(0f, dur)
                    Slider(
                        value = value,
                        onValueChange = { draggingSlider = true; sliderPos = it },
                        onValueChangeFinished = { draggingSlider = false; onSeek(sliderPos.toLong()) },
                        valueRange = 0f..dur,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                        )
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatDuration(value.toLong()), fontSize = 12.sp, color = Color.White.copy(alpha = 0.68f))
                        Text(formatDuration(state.durationMs), fontSize = 12.sp, color = Color.White.copy(alpha = 0.68f))
                    }
                }

                // Крупные кнопки без фона и без обводки
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Rounded.Shuffle,
                            null,
                            tint = if (state.shuffleEnabled) theme.accent else Color.White.copy(alpha = 0.68f),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    BounceIconButton(onClick = onPrevious) {
                        Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(50.dp))
                    }

                    BounceIconButton(onClick = onPlayPause) {
                        Icon(
                            if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            null,
                            tint = Color.White,
                            modifier = Modifier.size(68.dp)
                        )
                    }

                    BounceIconButton(onClick = onNext) {
                        Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(50.dp))
                    }

                    IconButton(onClick = onCycleRepeat, modifier = Modifier.size(48.dp)) {
                        Icon(
                            if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            null,
                            tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) theme.accent else Color.White.copy(alpha = 0.68f),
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
private fun BounceIconButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.84f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "btnScale")
    Box(
        modifier = Modifier
            .size(72.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
