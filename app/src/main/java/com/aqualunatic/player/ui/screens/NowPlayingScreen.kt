package com.aqualunatic.player.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.aqualunatic.player.model.Track
import com.aqualunatic.player.ui.AmbientColors
import com.aqualunatic.player.ui.NowPlayingStyle
import com.aqualunatic.player.ui.PlaybackProgress
import com.aqualunatic.player.ui.PlayerUiState
import com.aqualunatic.player.ui.components.ApplePauseIcon
import com.aqualunatic.player.ui.components.ApplePlayIcon
import com.aqualunatic.player.ui.components.InteractiveHiResBadge
import com.aqualunatic.player.ui.components.LocalAquaColors
import com.aqualunatic.player.ui.components.M3PlayPauseButton
import com.aqualunatic.player.ui.components.bounceClick
import com.aqualunatic.player.ui.components.formatDuration
import kotlin.math.abs

@Composable
fun NowPlayingScreen(
    state: PlayerUiState,
    progress: PlaybackProgress,
    expandProgress: Float,
    onTargetArtPositioned: (Rect) -> Unit,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenQueue: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.currentTrack ?: return
    val theme = LocalAquaColors.current
    val isM3 = theme.isM3
    val isClassic = state.settings.nowPlayingStyle == NowPlayingStyle.CLASSIC
    val isFav = track.id in state.favoriteIds

    val statusPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val baseBg = remember(state.ambientColors, theme.isDark, isM3) {
        if (isM3) {
            if (theme.isDark) lerp(state.ambientColors.primary, Color(0xFF0E0E14), 0.72f)
            else lerp(state.ambientColors.primary, Color(0xFFF6F2FC), 0.78f)
        } else {
            lerp(state.ambientColors.artworkBottom, Color(0xFF1A1A1E), 0.38f)
        }
    }
    val topBg = remember(state.ambientColors, theme.isDark, isM3) {
        if (isM3) {
            if (theme.isDark) lerp(state.ambientColors.secondary, Color(0xFF14141D), 0.62f)
            else lerp(state.ambientColors.secondary, Color(0xFFFAF7FF), 0.72f)
        } else {
            lerp(state.ambientColors.artworkTop, Color(0xFF1A1A1E), 0.30f)
        }
    }
    val fgPrimary = if (isM3 && !theme.isDark) Color(0xFF1A1822) else Color.White
    val fgSecondary = fgPrimary.copy(alpha = 0.66f)
    val pillBg = fgPrimary.copy(alpha = if (isM3 && !theme.isDark) 0.10f else 0.15f)
    val pillBorder = fgPrimary.copy(alpha = if (isM3) 0.12f else 0.16f)

    var showMoreMenu by remember { mutableStateOf(false) }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    val contentAlpha = ((expandProgress - 0.18f) / 0.82f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to topBg,
                    0.52f to baseBg,
                    1f to baseBg
                )
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragAccumulator = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccumulator += dragAmount
                        onDragDelta(dragAmount)
                    },
                    onDragEnd = {
                        onDragEnd(dragAccumulator)
                        dragAccumulator = 0f
                    },
                    onDragCancel = {
                        onDragEnd(0f)
                        dragAccumulator = 0f
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusPad, bottom = navPad + 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Grabber handle
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 10.dp)
                    .size(width = 38.dp, height = 4.5.dp)
                    .clip(CircleShape)
                    .background(fgPrimary.copy(alpha = 0.28f))
                    .alpha(contentAlpha)
                    .bounceClick(0.9f, onDismiss)
            )

            if (isClassic) {
                // Classic layout: framed artwork with margins
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val artScale by animateFloatAsState(
                        targetValue = if (state.isPlaying) 1f else 0.90f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
                        label = "classicArtScale"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .graphicsLayer {
                                scaleX = artScale
                                scaleY = artScale
                            }
                            .onGloballyPositioned { coords ->
                                if (expandProgress > 0.98f) onTargetArtPositioned(coords.boundsInWindow())
                            }
                            .clip(RoundedCornerShape(if (isM3) 28.dp else 18.dp))
                            .border(theme.borderWidth, pillBorder, RoundedCornerShape(if (isM3) 28.dp else 18.dp))
                            .then(
                                if (state.settings.swipeGestures) {
                                    Modifier.pointerInput(track.id) {
                                        var totalDx = 0f
                                        detectHorizontalDragGestures(
                                            onDragStart = { totalDx = 0f },
                                            onHorizontalDrag = { _, dx -> totalDx += dx },
                                            onDragEnd = {
                                                if (abs(totalDx) > 90f) {
                                                    if (totalDx < 0f) onNext() else onPrevious()
                                                }
                                            }
                                        )
                                    }
                                } else Modifier
                            )
                    ) {
                        ArtworkImage(track = track)
                    }
                }
            } else {
                // New layout: edge-to-edge top artwork fading seamlessly into background
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .onGloballyPositioned { coords ->
                            if (expandProgress > 0.98f) onTargetArtPositioned(coords.boundsInWindow())
                        }
                        .then(
                            if (state.settings.swipeGestures) {
                                Modifier.pointerInput(track.id) {
                                    var totalDx = 0f
                                    detectHorizontalDragGestures(
                                        onDragStart = { totalDx = 0f },
                                        onHorizontalDrag = { _, dx -> totalDx += dx },
                                        onDragEnd = {
                                            if (abs(totalDx) > 90f) {
                                                if (totalDx < 0f) onNext() else onPrevious()
                                            }
                                        }
                                    )
                                }
                            } else Modifier
                        )
                ) {
                    ArtworkImage(
                        track = track,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = if (expandProgress > 0.02f) 1f else 0f }
                    )
                    // Bottom fade strictly inside the artwork box so it never covers content during swipe
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(120.dp)
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    1f to baseBg
                                )
                            )
                    )
                }
            }

            // Bottom controls section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = contentAlpha }
                    .padding(horizontal = 26.dp)
                    .padding(top = 6.dp)
            ) {
                // Title + Artist + Star + More
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp
                            ),
                            color = fgPrimary,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(
                                iterations = Int.MAX_VALUE,
                                velocity = 28.dp
                            )
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = (-0.25).sp
                            ),
                            color = fgSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(12.dp))

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isFav) fgPrimary else pillBg)
                            .border(theme.borderWidth, pillBorder, CircleShape)
                            .bounceClick(0.9f) { onToggleFavorite(track.id) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = "Избранное",
                            tint = if (isFav) baseBg else fgPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))

                    Box {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(pillBg)
                                .border(theme.borderWidth, pillBorder, CircleShape)
                                .bounceClick(0.9f) { showMoreMenu = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Ещё",
                                tint = fgPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (state.shuffleEnabled) "Выключить перемешивание" else "Перемешать") },
                                onClick = {
                                    onToggleShuffle()
                                    showMoreMenu = false
                                },
                                leadingIcon = { Icon(Icons.Rounded.Shuffle, null) }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        when (state.repeatMode) {
                                            Player.REPEAT_MODE_ALL -> "Повтор: все треки"
                                            Player.REPEAT_MODE_ONE -> "Повтор: один трек"
                                            else -> "Повтор: выкл."
                                        }
                                    )
                                },
                                onClick = {
                                    onCycleRepeat()
                                    showMoreMenu = false
                                },
                                leadingIcon = {
                                    Icon(
                                        if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                        null
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Очередь") },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenQueue()
                                },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, null) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Thick Apple Music / M3 Expressive Progress Slider
                val duration = progress.durationMs.coerceAtLeast(1L)
                var isDragging by remember { mutableStateOf(false) }
                var dragFraction by remember { mutableFloatStateOf(0f) }
                val liveFraction = (progress.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                val shownFraction = if (isDragging) dragFraction else liveFraction
                val shownMs = if (isDragging) (dragFraction * duration).toLong() else progress.positionMs
                val remainingMs = (duration - shownMs).coerceAtLeast(0L)

                if (isM3) {
                    M3ExpressiveSeekBar(
                        fraction = shownFraction,
                        activeColor = theme.accent,
                        inactiveColor = fgPrimary.copy(alpha = 0.22f),
                        onSeekChange = { f ->
                            isDragging = true
                            dragFraction = f
                        },
                        onSeekFinished = { f ->
                            isDragging = false
                            onSeek((f * duration).toLong())
                        }
                    )
                } else {
                    AppleSeekBar(
                        fraction = shownFraction,
                        isDragging = isDragging,
                        activeColor = Color.White,
                        inactiveColor = Color.White.copy(alpha = 0.24f),
                        onSeekChange = { f ->
                            isDragging = true
                            dragFraction = f
                        },
                        onSeekFinished = { f ->
                            isDragging = false
                            onSeek((f * duration).toLong())
                        }
                    )
                }

                Spacer(Modifier.height(6.dp))

                // Timestamps + Fixed Centered Interactive Hi-Res Badge
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = formatDuration(shownMs),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = fgSecondary,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )

                    if (state.settings.showFormatBadge) {
                        val isHiRes = track.isLossless || track.bitrateKbps >= 300
                        InteractiveHiResBadge(
                            isLossless = isHiRes,
                            fallbackLabel = track.formatLabel,
                            tint = fgPrimary.copy(alpha = 0.88f),
                            containerBg = pillBg,
                            borderColor = pillBorder,
                            borderWidth = theme.borderWidth,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    Text(
                        text = "-${formatDuration(remainingMs)}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = fgSecondary,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }

                Spacer(Modifier.height(if (isClassic) 20.dp else 22.dp))

                // Transport controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .bounceClick(0.86f, onPrevious),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FastRewind,
                            contentDescription = "Назад",
                            tint = fgPrimary,
                            modifier = Modifier.size(44.dp)
                        )
                    }

                    Spacer(Modifier.width(if (isM3) 22.dp else 26.dp))

                    if (isM3) {
                        M3PlayPauseButton(
                            isPlaying = state.isPlaying,
                            containerColor = theme.accentContainer,
                            contentColor = theme.onAccentContainer,
                            onClick = onTogglePlayPause
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .bounceClick(0.88f, onTogglePlayPause),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = state.isPlaying,
                                transitionSpec = {
                                    (scaleIn(spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)) + fadeIn(tween(130))) togetherWith
                                        (scaleOut(tween(100)) + fadeOut(tween(100)))
                                },
                                label = "npPlayPause"
                            ) { playing ->
                                if (playing) {
                                    ApplePauseIcon(tint = fgPrimary, modifier = Modifier.size(44.dp))
                                } else {
                                    ApplePlayIcon(tint = fgPrimary, modifier = Modifier.size(46.dp))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.width(if (isM3) 22.dp else 26.dp))

                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .bounceClick(0.86f, onNext),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FastForward,
                            contentDescription = "Вперёд",
                            tint = fgPrimary,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                if (state.settings.showVolumeSlider) {
                    Spacer(Modifier.height(14.dp))
                    var vol by remember { mutableFloatStateOf(0.75f) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeDown,
                            contentDescription = null,
                            tint = fgSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Slider(
                            value = vol,
                            onValueChange = { vol = it },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = fgPrimary,
                                activeTrackColor = fgPrimary,
                                inactiveTrackColor = fgPrimary.copy(alpha = 0.22f)
                            )
                        )
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = fgSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.height(26.dp))
                }

                // Bottom utility bar (Quote, Cast, Queue)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FormatQuote,
                        contentDescription = "Текст",
                        tint = fgPrimary.copy(alpha = 0.45f),
                        modifier = Modifier.size(22.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Cast,
                        contentDescription = "Устройства",
                        tint = fgPrimary.copy(alpha = 0.52f),
                        modifier = Modifier.size(21.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .bounceClick(0.9f, onOpenQueue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = "Очередь",
                            tint = fgPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleSeekBar(
    fraction: Float,
    isDragging: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    onSeekChange: (Float) -> Unit,
    onSeekFinished: (Float) -> Unit
) {
    val barHeight by animateDpAsState(
        targetValue = if (isDragging) 11.dp else 6.5.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "appleSeekHeight"
    )
    var latestFraction by remember { mutableFloatStateOf(fraction) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val f = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        latestFraction = f
                        onSeekChange(f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val f = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        latestFraction = f
                        onSeekChange(f)
                    },
                    onDragEnd = { onSeekFinished(latestFraction) },
                    onDragCancel = { onSeekFinished(latestFraction) }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(CircleShape)
                .background(inactiveColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(barHeight)
                    .clip(CircleShape)
                    .background(activeColor)
            )
        }
    }
}

@Composable
private fun M3ExpressiveSeekBar(
    fraction: Float,
    activeColor: Color,
    inactiveColor: Color,
    onSeekChange: (Float) -> Unit,
    onSeekFinished: (Float) -> Unit
) {
    var latestFraction by remember { mutableFloatStateOf(fraction) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val f = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        latestFraction = f
                        onSeekChange(f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val f = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        latestFraction = f
                        onSeekChange(f)
                    },
                    onDragEnd = { onSeekFinished(latestFraction) },
                    onDragCancel = { onSeekFinished(latestFraction) }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val leftWeight = fraction.coerceIn(0.001f, 0.999f)
            val rightWeight = (1f - leftWeight).coerceIn(0.001f, 0.999f)
            Box(
                modifier = Modifier
                    .weight(leftWeight)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(activeColor)
            )
            Spacer(Modifier.width(5.dp))
            Box(
                modifier = Modifier
                    .size(width = 5.dp, height = 24.dp)
                    .clip(CircleShape)
                    .background(activeColor)
            )
            Spacer(Modifier.width(5.dp))
            Box(
                modifier = Modifier
                    .weight(rightWeight)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(inactiveColor)
            )
        }
    }
}

@Composable
private fun ArtworkImage(track: Track, modifier: Modifier = Modifier) {
    if (track.albumArtUri != null) {
        AsyncImage(
            model = track.albumArtUri,
            contentDescription = track.album,
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxSize()
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF232327)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(72.dp)
            )
        }
    }
}
