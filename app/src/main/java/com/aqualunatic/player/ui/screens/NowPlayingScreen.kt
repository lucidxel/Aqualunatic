package com.aqualunatic.player.ui.screens

import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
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
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.aqualunatic.player.ui.NowPlayingStyle
import com.aqualunatic.player.ui.PlaybackProgress
import com.aqualunatic.player.ui.PlayerUiState
import com.aqualunatic.player.ui.components.LocalAquaColors
import com.aqualunatic.player.ui.components.bounceClick
import com.aqualunatic.player.ui.components.formatDuration
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
    val lowerEndColor = lerp(bottomColor, Color(0xFF0A0B10), 0.20f)

    val isBright = bottomColor.luminance() > 0.58f
    val fgPrimary = if (isBright) Color(0xFF101218) else Color.White
    val fgSecondary = if (isBright) Color(0xFF101218).copy(0.68f) else Color.White.copy(0.72f)
    val circleBtnBg = if (isBright) Color.Black.copy(0.08f) else Color.White.copy(0.16f)
    val isFav = track.id in state.favoriteIds
    val isClassic = state.settings.nowPlayingStyle == NowPlayingStyle.CLASSIC

    val classicArtScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.90f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "classicArtScale"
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
        if (isClassic) {
            // Классический стиль (как на 1-м скриншоте)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 18.dp)
                        .width(42.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(fgPrimary.copy(0.36f))
                        .bounceClick(1.08f, onCollapse)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .graphicsLayer { scaleX = classicArtScale; scaleY = classicArtScale }
                        .shadow(24.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(0.2f))
                        .pointerInput(track.id, state.settings.swipeGestures) {
                            if (!state.settings.swipeGestures) return@pointerInput
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (dragH < -85f) onNext() else if (dragH > 85f) onPrevious()
                                    dragH = 0f
                                },
                                onHorizontalDrag = { _, amount -> dragH += amount }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MusicNote, null, tint = fgSecondary, modifier = Modifier.size(84.dp))
                    AsyncImage(model = track.albumArtUri, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }

                Spacer(Modifier.height(22.dp))

                ControlsBlock(
                    trackTitle = track.title,
                    trackSubtitle = track.artist,
                    isFav = isFav,
                    isPlaying = state.isPlaying,
                    shuffleEnabled = state.shuffleEnabled,
                    repeatMode = state.repeatMode,
                    showVolumeSlider = state.settings.showVolumeSlider,
                    progressFlow = progressFlow,
                    fallbackDurationMs = track.durationMs,
                    fgPrimary = fgPrimary,
                    fgSecondary = fgSecondary,
                    circleBtnBg = circleBtnBg,
                    accent = theme.accent,
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onSeek = onSeek,
                    onPrevious = onPrevious,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    onCollapse = onCollapse,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            // Новый стиль (как на 2-м скриншоте: обложка на весь верх с плавным переходом)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.12f)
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
                        Icon(Icons.Rounded.MusicNote, null, tint = fgSecondary, modifier = Modifier.size(88.dp))
                        AsyncImage(model = track.albumArtUri, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 10.dp)
                            .width(42.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(0.55f))
                            .bounceClick(1.08f, onCollapse)
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(110.dp)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, bottomColor)))
                    )
                }

                ControlsBlock(
                    trackTitle = track.title,
                    trackSubtitle = track.artist,
                    isFav = isFav,
                    isPlaying = state.isPlaying,
                    shuffleEnabled = state.shuffleEnabled,
                    repeatMode = state.repeatMode,
                    showVolumeSlider = state.settings.showVolumeSlider,
                    progressFlow = progressFlow,
                    fallbackDurationMs = track.durationMs,
                    fgPrimary = fgPrimary,
                    fgSecondary = fgSecondary,
                    circleBtnBg = circleBtnBg,
                    accent = theme.accent,
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onSeek = onSeek,
                    onPrevious = onPrevious,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    onCollapse = onCollapse,
                    modifier = Modifier
                        .weight(0.92f)
                        .padding(horizontal = 24.dp)
                )
            }
        }
    }
}

@Composable
private fun ControlsBlock(
    trackTitle: String,
    trackSubtitle: String,
    isFav: Boolean,
    isPlaying: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    showVolumeSlider: Boolean,
    progressFlow: StateFlow<PlaybackProgress>,
    fallbackDurationMs: Long,
    fgPrimary: Color,
    fgSecondary: Color,
    circleBtnBg: Color,
    accent: Color,
    onToggleFavorite: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(trackTitle, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = fgPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(trackSubtitle, fontSize = 16.sp, color = fgSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(34.dp).clip(CircleShape).background(circleBtnBg).bounceClick(1.10f, onToggleFavorite),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        null,
                        tint = if (isFav) accent else fgPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Box(
                    modifier = Modifier.size(34.dp).clip(CircleShape).background(circleBtnBg).bounceClick(1.10f, onCycleRepeat),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MoreHoriz, null, tint = fgPrimary, modifier = Modifier.size(19.dp))
                }
            }
        }

        ProgressSliderSection(
            progressFlow = progressFlow,
            fallbackDurationMs = fallbackDurationMs,
            fgPrimary = fgPrimary,
            fgSecondary = fgSecondary,
            onSeek = onSeek
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(64.dp).clip(CircleShape).bounceClick(1.12f, onPrevious), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.FastRewind, null, tint = fgPrimary, modifier = Modifier.size(44.dp))
            }
            Box(Modifier.size(74.dp).clip(CircleShape).bounceClick(1.15f, onPlayPause), contentAlignment = Alignment.Center) {
                Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = fgPrimary, modifier = Modifier.size(56.dp))
            }
            Box(Modifier.size(64.dp).clip(CircleShape).bounceClick(1.12f, onNext), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.FastForward, null, tint = fgPrimary, modifier = Modifier.size(44.dp))
            }
        }

        if (showVolumeSlider) {
            VolumeSliderRow(fgPrimary = fgPrimary, fgSecondary = fgSecondary)
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleShuffle) {
                Icon(Icons.Rounded.Shuffle, null, tint = if (shuffleEnabled) accent else fgSecondary, modifier = Modifier.size(22.dp))
            }
            IconButton(onClick = onCycleRepeat) {
                Icon(
                    if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    null,
                    tint = if (repeatMode != Player.REPEAT_MODE_OFF) accent else fgSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(onClick = onCollapse) {
                Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = fgSecondary, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun VolumeSliderRow(fgPrimary: Color, fgSecondary: Color) {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol) }

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.AutoMirrored.Rounded.VolumeDown, null, tint = fgSecondary, modifier = Modifier.size(18.dp))
        Slider(
            value = vol,
            onValueChange = {
                vol = it
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (it * maxVol).roundToInt(), 0)
            },
            modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
            colors = SliderDefaults.colors(
                thumbColor = fgPrimary,
                activeTrackColor = fgPrimary,
                inactiveTrackColor = fgPrimary.copy(0.24f)
            )
        )
        Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = fgSecondary, modifier = Modifier.size(18.dp))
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
    val remaining = (dur.toLong() - value.toLong()).coerceAtLeast(0L)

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
            Text("-${formatDuration(remaining)}", fontSize = 12.sp, color = fgSecondary)
        }
    }
}
