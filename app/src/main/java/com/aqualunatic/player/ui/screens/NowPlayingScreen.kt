package com.aqualunatic.player.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.aqualunatic.player.ui.PlayerUiState
import com.aqualunatic.player.ui.components.LiquidGlassSurface
import com.aqualunatic.player.ui.components.LocalAquaColors
import com.aqualunatic.player.ui.components.formatDuration
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun NowPlayingScreen(
    state: PlayerUiState,
    hazeState: HazeState,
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

    val offsetY = remember { Animatable(0f) }
    var dragH by remember { mutableFloatStateOf(0f) }
    var draggingSlider by remember { mutableStateOf(false) }
    var sliderPos by remember { mutableFloatStateOf(0f) }

    val collapseProgress = (offsetY.value / 700f).coerceIn(0f, 1f)
    val cornerRadius = (collapseProgress * 36f).dp
    val scale = 1f - collapseProgress * 0.08f
    val isFav = track.id in state.favoriteIds

    val bottomMeltColor = if (theme.isDark) {
        state.ambientColors.tertiary.copy(alpha = 0.85f)
    } else {
        theme.background.copy(alpha = 0.94f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, offsetY.value.roundToInt()) }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(cornerRadius))
            .background(theme.background)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (offsetY.value > 220f) {
                                onCollapse()
                            } else {
                                offsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { offsetY.animateTo(0f, spring()) }
                    },
                    onVerticalDrag = { _, dragAmount ->
                        scope.launch {
                            val next = (offsetY.value + dragAmount).coerceAtLeast(0f)
                            offsetY.snapTo(next)
                        }
                    }
                )
            }
    ) {
        // Верхняя часть: обложка на всю ширину с размытием и плавным градиентом снизу
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.60f)
                .pointerInput(track.id, state.settings.swipeGestures) {
                    if (!state.settings.swipeGestures) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragH < -110f) onNext() else if (dragH > 110f) onPrevious()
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
                    .background(theme.cardFallback),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.MusicNote, null, tint = theme.textSecondary, modifier = Modifier.size(84.dp))
                AsyncImage(
                    model = track.albumArtUri,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Плавное размытие нижней части обложки
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.36f)
                    .hazeBlur(
                        input = HazeInput.Sources(artHaze),
                        style = remember { HazeBlurStyle { blurRadius(28.dp) } }
                    )
            )

            // Плавный градиент перехода обложки в нижнюю область
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.46f)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                bottomMeltColor.copy(alpha = 0.55f),
                                theme.background
                            )
                        )
                    )
            )

            // Верхний индикатор свайпа вниз и кнопка сворачивания
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.55f))
                        .clickable { onCollapse() }
                )
            }
        }

        // Нижняя панель управления
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 26.dp, vertical = 22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${track.artist} — ${track.album}",
                        fontSize = 15.sp,
                        color = theme.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { onToggleFavorite(track.id) }) {
                    Icon(
                        imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Избранное",
                        tint = if (isFav) theme.accent else theme.textSecondary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            val dur = state.durationMs.coerceAtLeast(1L).toFloat()
            val value = if (draggingSlider) sliderPos else state.positionMs.toFloat().coerceIn(0f, dur)
            Slider(
                value = value,
                onValueChange = { draggingSlider = true; sliderPos = it },
                onValueChangeFinished = { draggingSlider = false; onSeek(sliderPos.toLong()) },
                valueRange = 0f..dur,
                colors = SliderDefaults.colors(
                    thumbColor = theme.textPrimary,
                    activeTrackColor = theme.textPrimary,
                    inactiveTrackColor = theme.textSecondary.copy(alpha = 0.25f)
                )
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDuration(value.toLong()), fontSize = 12.sp, color = theme.textSecondary)
                Text(formatDuration(state.durationMs), fontSize = 12.sp, color = theme.textSecondary)
            }

            Spacer(Modifier.height(20.dp))

            // Крупные кнопки без обводки с закруглениями
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        null,
                        tint = if (state.shuffleEnabled) theme.accent else theme.textSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                LiquidGlassSurface(
                    hazeState = hazeState,
                    shape = RoundedCornerShape(22.dp),
                    showBorder = false,
                    modifier = Modifier.size(64.dp).clickable { onPrevious() }
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.SkipPrevious, null, tint = theme.textPrimary, modifier = Modifier.size(38.dp))
                    }
                }

                LiquidGlassSurface(
                    hazeState = hazeState,
                    shape = RoundedCornerShape(28.dp),
                    showBorder = false,
                    modifier = Modifier.size(84.dp).clickable { onPlayPause() }
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            null,
                            tint = theme.textPrimary,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                LiquidGlassSurface(
                    hazeState = hazeState,
                    shape = RoundedCornerShape(22.dp),
                    showBorder = false,
                    modifier = Modifier.size(64.dp).clickable { onNext() }
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.SkipNext, null, tint = theme.textPrimary, modifier = Modifier.size(38.dp))
                    }
                }

                IconButton(onClick = onCycleRepeat, modifier = Modifier.size(48.dp)) {
                    Icon(
                        if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        null,
                        tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) theme.accent else theme.textSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
