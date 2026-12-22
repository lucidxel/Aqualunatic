```kotlin
package com.aqualunatic.player.ui.screens

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.aqualunatic.player.model.Track
import com.aqualunatic.player.ui.NowPlayingStyle
import com.aqualunatic.player.ui.PlaybackProgress
import com.aqualunatic.player.ui.PlayerUiState
import com.aqualunatic.player.ui.components.ApplePauseIcon
import com.aqualunatic.player.ui.components.ApplePlayIcon
import com.aqualunatic.player.ui.components.LocalAquaColors
import com.aqualunatic.player.ui.components.M3PlayPauseButton
import com.aqualunatic.player.ui.components.bounceClick
import com.aqualunatic.player.ui.components.formatDuration
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class ArtAnchor {
    var rect: Rect = Rect.Zero
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    state: PlayerUiState,
    progressFlow: StateFlow<PlaybackProgress>,
    expandProgress: Animatable<Float, AnimationVector1D>,
    screenHeightPx: Float,
    miniArtAnchor: ArtAnchor,
    onCollapse: (Float) -> Unit,
    onExpand: (Float) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSetRepeatMode: (Int) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onAddToPlaylist: (String, List<Track>) -> Unit
) {
    val track = state.currentTrack ?: return
    val theme = LocalAquaColors.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val targetArtAnchor = remember { ArtAnchor() }

    var dragH by remember { mutableFloatStateOf(0f) }
    var showTrackMenu by remember { mutableStateOf(false) }
    var showTrackInfo by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }

    val topColor by animateColorAsState(state.ambientColors.artworkTop, tween(550), label = "topColor")
    val bottomColor by animateColorAsState(state.ambientColors.artworkBottom, tween(550), label = "bottomColor")
    val lowerEndColor = lerp(bottomColor, Color(0xFF07070A), 0.28f)

    val isBright = bottomColor.luminance() > 0.56f
    val fgPrimary = if (isBright) Color(0xFF101218) else Color.White
    val fgSecondary = if (isBright) Color(0xFF101218).copy(0.68f) else Color.White.copy(0.70f)
    val circleBtnBg = if (isBright) Color.Black.copy(0.10f) else Color.White.copy(0.16f)
    val btnBorder = if (isBright) Color.Black.copy(0.16f) else Color.White.copy(0.24f)
    val isFav = track.id in state.favoriteIds
    val isClassic = state.settings.nowPlayingStyle == NowPlayingStyle.CLASSIC

    val artworkPlayScale = animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.89f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f),
        label = "artworkPlayScale"
    )

    val miniCornerPx = remember(density) { with(density) { 10.dp.toPx() } }
    val classicCornerPx = remember(density) { with(density) { 20.dp.toPx() } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(screenHeightPx) {
                val velocityTracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = { velocityTracker.resetTracking() },
                    onDragEnd = {
                        val velY = velocityTracker.calculateVelocity().y
                        val shouldClose = velY > 240f || (velY >= -240f && expandProgress.value < 0.84f)
                        if (shouldClose) onCollapse(velY) else onExpand(velY)
                    },
                    onDragCancel = { onExpand(0f) },
                    onVerticalDrag = { change, amount ->
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        change.consume()
                        scope.launch(start = CoroutineStart.UNDISPATCHED) {
                            val delta = amount / screenHeightPx.coerceAtLeast(1f)
                            expandProgress.snapTo((expandProgress.value - delta).coerceIn(0f, 1f))
                        }
                    }
                )
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = expandProgress.value.coerceIn(0f, 1f)
                    alpha = (p * 1.5f).coerceIn(0f, 1f)
                    translationY = (1f - p) * screenHeightPx * 0.12f
                }
                .background(
                    Brush.verticalGradient(
                        0.0f to topColor,
                        0.52f to bottomColor,
                        1.0f to lowerEndColor
                    )
                )
        )

        if (isClassic) {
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
                        .padding(top = 12.dp, bottom = 22.dp)
                        .graphicsLayer {
                            val p = expandProgress.value.coerceIn(0f, 1f)
                            alpha = ((p - 0.3f) / 0.7f).coerceIn(0f, 1f)
                        }
                        .width(40.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(fgPrimary.copy(0.35f))
                        .bounceClick(1.08f) { onCollapse(0f) }
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .onGloballyPositioned { targetArtAnchor.rect = it.boundsInRoot() }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = expandProgress.value.coerceIn(0f, 1f)
                                val mini = miniArtAnchor.rect
                                val target = targetArtAnchor.rect
                                transformOrigin = TransformOrigin.Center
                                if (target.width > 1f && target.height > 1f && mini.width > 1f && mini.height > 1f) {
                                    val sx0 = (mini.width / target.width).coerceIn(0.05f, 1f)
                                    val sy0 = (mini.height / target.height).coerceIn(0.05f, 1f)
                                    val sx = sx0 + (1f - sx0) * p
                                    val sy = sy0 + (1f - sy0) * p
                                    val playS = 1f + (artworkPlayScale.value - 1f) * p
                                    scaleX = sx * playS
                                    scaleY = sy * playS
                                    translationX = (mini.center.x - target.center.x) * (1f - p)
                                    translationY = (mini.center.y - target.center.y) * (1f - p)
                                    val avgScale = ((sx + sy) * 0.5f).coerceAtLeast(0.05f)
                                    val startCorner = miniCornerPx / avgScale
                                    val corner = (startCorner + (classicCornerPx - startCorner) * p).coerceAtLeast(0f)
                                    shape = RoundedCornerShape(corner)
                                    clip = true
                                    shadowElevation = with(density) { (24f * p).dp.toPx() }
                                    alpha = 1f
                                } else {
                                    // Never flash full-screen before target bounds are measured
                                    alpha = 0f
                                }
                            }
                            .background(Color.Black.copy(0.22f))
                            .then(
                                if (state.settings.swipeGestures) {
                                    Modifier.pointerInput(track.id) {
                                        detectHorizontalDragGestures(
                                            onDragEnd = {
                                                if (dragH < -75f) onNext() else if (dragH > 75f) onPrevious()
                                                dragH = 0f
                                            },
                                            onDragCancel = { dragH = 0f },
                                            onHorizontalDrag = { _, amount -> dragH += amount }
                                        )
                                    }
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MusicNote, null, tint = fgSecondary, modifier = Modifier.size(84.dp))
                        AsyncImage(
                            model = track.albumArtUri,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))

                ControlsBlock(
                    track = track,
                    isFav = isFav,
                    isPlaying = state.isPlaying,
                    shuffleEnabled = state.shuffleEnabled,
                    repeatMode = state.repeatMode,
                    showVolumeSlider = state.settings.showVolumeSlider,
                    showFormatBadge = state.settings.showFormatBadge,
                    progressFlow = progressFlow,
                    fallbackDurationMs = track.durationMs,
                    fgPrimary = fgPrimary,
                    fgSecondary = fgSecondary,
                    circleBtnBg = circleBtnBg,
                    btnBorder = btnBorder,
                    accent = fgPrimary,
                    isBright = isBright,
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onOpenMenu = { showTrackMenu = true },
                    onSeek = onSeek,
                    onPrevious = onPrevious,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    onCollapse = { onCollapse(0f) },
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 18.dp)
                        .graphicsLayer {
                            val p = expandProgress.value.coerceIn(0f, 1f)
                            alpha = ((p - 0.22f) / 0.78f).coerceIn(0f, 1f)
                            translationY = (1f - p) * 90f
                        }
                )
            }
        } else {
            // NEW style lifted exactly like screenshot 2 (1000046149.png)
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
                        .onGloballyPositioned { targetArtAnchor.rect = it.boundsInRoot() }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = expandProgress.value.coerceIn(0f, 1f)
                                val mini = miniArtAnchor.rect
                                val target = targetArtAnchor.rect
                                transformOrigin = TransformOrigin.Center
                                if (target.width > 1f && target.height > 1f && mini.width > 1f && mini.height > 1f) {
                                    val sx0 = (mini.width / target.width).coerceIn(0.05f, 1f)
                                    val sy0 = (mini.height / target.height).coerceIn(0.05f, 1f)
                                    val sx = sx0 + (1f - sx0) * p
                                    val sy = sy0 + (1f - sy0) * p
                                    scaleX = sx
                                    scaleY = sy
                                    translationX = (mini.center.x - target.center.x) * (1f - p)
                                    translationY = (mini.center.y - target.center.y) * (1f - p)
                                    val avgScale = ((sx + sy) * 0.5f).coerceAtLeast(0.05f)
                                    val startCorner = miniCornerPx / avgScale
                                    val corner = (startCorner * (1f - p)).coerceAtLeast(0f)
                                    shape = RoundedCornerShape(corner)
                                    clip = true
                                    alpha = 1f
                                } else {
                                    alpha = 0f
                                }
                            }
                            .then(
                                if (state.settings.swipeGestures) {
                                    Modifier.pointerInput(track.id) {
                                        detectHorizontalDragGestures(
                                            onDragEnd = {
                                                if (dragH < -75f) onNext() else if (dragH > 75f) onPrevious()
                                                dragH = 0f
                                            },
                                            onDragCancel = { dragH = 0f },
                                            onHorizontalDrag = { _, amount -> dragH += amount }
                                        )
                                    }
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MusicNote, null, tint = fgSecondary, modifier = Modifier.size(88.dp))
                        AsyncImage(
                            model = track.albumArtUri,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(124.dp)
                                .graphicsLayer {
                                    val p = expandProgress.value.coerceIn(0f, 1f)
                                    alpha = ((p - 0.35f) / 0.65f).coerceIn(0f, 1f)
                                }
                                .background(Brush.verticalGradient(listOf(Color.Transparent, bottomColor)))
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 12.dp)
                            .graphicsLayer {
                                val p = expandProgress.value.coerceIn(0f, 1f)
                                alpha = ((p - 0.3f) / 0.7f).coerceIn(0f, 1f)
                            }
                            .width(40.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(0.55f))
                            .bounceClick(1.08f) { onCollapse(0f) }
                    )
                }

                ControlsBlock(
                    track = track,
                    isFav = isFav,
                    isPlaying = state.isPlaying,
                    shuffleEnabled = state.shuffleEnabled,
                    repeatMode = state.repeatMode,
                    showVolumeSlider = state.settings.showVolumeSlider,
                    showFormatBadge = state.settings.showFormatBadge,
                    progressFlow = progressFlow,
                    fallbackDurationMs = track.durationMs,
                    fgPrimary = fgPrimary,
                    fgSecondary = fgSecondary,
                    circleBtnBg = circleBtnBg,
                    btnBorder = btnBorder,
                    accent = fgPrimary,
                    isBright = isBright,
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onOpenMenu = { showTrackMenu = true },
                    onSeek = onSeek,
                    onPrevious = onPrevious,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    onCollapse = { onCollapse(0f) },
                    modifier = Modifier
                        .weight(0.88f)
                        .padding(horizontal = 24.dp)
                        .padding(top = 2.dp, bottom = 22.dp)
                        .graphicsLayer {
                            val p = expandProgress.value.coerceIn(0f, 1f)
                            alpha = ((p - 0.22f) / 0.78f).coerceIn(0f, 1f)
                            translationY = (1f - p) * 90f
                        }
                )
            }
        }
    }

    if (showTrackMenu) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showTrackMenu = false },
            sheetState = sheetState,
            containerColor = if (theme.isDark) Color(0xFF1C1C1E) else Color.White,
            contentColor = theme.textPrimary,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(theme.cardFallback), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MusicNote, null, tint = theme.textSecondary)
                        AsyncImage(model = track.albumArtUri, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(track.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${track.artist} • ${track.album}", fontSize = 13.sp, color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                HorizontalDivider(color = if (theme.isDark) Color.White.copy(0.09f) else Color.Black.copy(0.08f))
                Spacer(Modifier.height(6.dp))
                TrackMenuRow(Icons.Rounded.Info, "Информация о треке", theme.textPrimary) { showTrackMenu = false; showTrackInfo = true }
                TrackMenuRow(Icons.Rounded.Share, "Поделиться", theme.textPrimary) { showTrackMenu = false; shareTrack(context, track) }
                TrackMenuRow(Icons.Rounded.PlaylistAdd, "Добавить в плейлист", theme.textPrimary) { showTrackMenu = false; showPlaylistDialog = true }
                TrackMenuRow(if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder, if (isFav) "Убрать из избранного" else "В избранное", theme.textPrimary) {
                    onToggleFavorite(track.id); showTrackMenu = false
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = if (theme.isDark) Color.White.copy(0.09f) else Color.Black.copy(0.08f))
                Spacer(Modifier.height(12.dp))
                Text("Режим повтора", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = theme.textSecondary, letterSpacing = 0.4.sp)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Player.REPEAT_MODE_OFF to "Выкл", Player.REPEAT_MODE_ALL to "Все", Player.REPEAT_MODE_ONE to "Один").forEach { (mode, label) ->
                        val active = state.repeatMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (active) theme.accent else if (theme.isDark) Color.White.copy(0.10f) else Color.Black.copy(0.07f))
                                .border(theme.borderWidth, theme.hairlineBorder, CircleShape)
                                .bounceClick(1.04f) { onSetRepeatMode(mode); showTrackMenu = false }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (active) theme.onAccent else theme.textPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showTrackInfo) {
        val sizeMb = if (track.sizeBytes > 0L) String.format("%.2f МБ", track.sizeBytes / (1024f * 1024f)) else "—"
        val qualityLabel = if (track.isLossless) "${track.formatLabel} (Lossless)" else track.formatLabel
        val bitrateText = if (track.bitrateKbps > 0) "${track.bitrateKbps} kbps" else "—"

        AlertDialog(
            onDismissRequest = { showTrackInfo = false },
            containerColor = if (theme.isDark) Color(0xFF1C1C1E) else Color.White,
            titleContentColor = theme.textPrimary,
            textContentColor = theme.textSecondary,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Информация о треке", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoLine("Название", track.title, theme.textPrimary, theme.textSecondary)
                    InfoLine("Исполнитель", track.artist, theme.textPrimary, theme.textSecondary)
                    InfoLine("Альбом", track.album, theme.textPrimary, theme.textSecondary)
                    InfoLine("Формат", qualityLabel, theme.textPrimary, theme.textSecondary)
                    InfoLine("Битрейт", bitrateText, theme.textPrimary, theme.textSecondary)
                    InfoLine("Длительность", formatDuration(track.durationMs), theme.textPrimary, theme.textSecondary)
                    InfoLine("Размер", sizeMb, theme.textPrimary, theme.textSecondary)
                    if (track.displayName.isNotBlank()) InfoLine("Файл", track.displayName, theme.textPrimary, theme.textSecondary)
                    if (track.folderPath.isNotBlank()) InfoLine("Папка", track.folderPath, theme.textPrimary, theme.textSecondary)
                }
            },
            confirmButton = {
                TextButton(onClick = { showTrackInfo = false }) { Text("Закрыть", color = theme.textPrimary, fontWeight = FontWeight.SemiBold) }
            }
        )
    }

    if (showPlaylistDialog) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPlaylistDialog = false },
            containerColor = if (theme.isDark) Color(0xFF1C1C1E) else Color.White,
            titleContentColor = theme.textPrimary,
            textContentColor = theme.textSecondary,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Добавить в плейлист", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Новый плейлист") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    state.playlists.forEach { pl ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                                onAddToPlaylist(pl.name, listOf(track)); showPlaylistDialog = false
                            }.padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = theme.textPrimary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(pl.name, color = theme.textPrimary, fontSize = 15.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = newName.isNotBlank(), onClick = { onAddToPlaylist(newName, listOf(track)); showPlaylistDialog = false }) {
                    Text("Создать", color = theme.textPrimary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPlaylistDialog = false }) { Text("Отмена", color = theme.textSecondary) }
            }
        )
    }
}

private fun shareTrack(context: Context, track: Track) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = track.mimeType.ifBlank { "audio/*" }
        putExtra(Intent.EXTRA_STREAM, track.contentUri)
        putExtra(Intent.EXTRA_TEXT, "${track.artist} — ${track.title}")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "Поделиться треком")) }
}

@Composable
private fun TrackMenuRow(icon: ImageVector, label: String, fgPrimary: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).bounceClick(1.03f, onClick).padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = fgPrimary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, fontSize = 16.sp, color = fgPrimary, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun InfoLine(label: String, value: String, fgPrimary: Color, fgSecondary: Color) {
    Column {
        Text(label, fontSize = 11.sp, color = fgSecondary)
        Text(value, fontSize = 14.sp, color = fgPrimary, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ControlsBlock(
    track: Track,
    isFav: Boolean,
    isPlaying: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    showVolumeSlider: Boolean,
    showFormatBadge: Boolean,
    progressFlow: StateFlow<PlaybackProgress>,
    fallbackDurationMs: Long,
    fgPrimary: Color,
    fgSecondary: Color,
    circleBtnBg: Color,
    btnBorder: Color,
    accent: Color,
    isBright: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenMenu: () -> Unit,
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
                Text(
                    track.title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = fgPrimary,
                    maxLines = 1,
                    letterSpacing = (-0.35).sp,
                    modifier = Modifier.basicMarquee(
                        iterations = Int.MAX_VALUE,
                        velocity = 28.dp
                    )
                )
                Text(track.artist, fontSize = 16.sp, color = fgSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(circleBtnBg)
                        .border(LocalAquaColors.current.borderWidth, btnBorder, CircleShape)
                        .bounceClick(1.10f, onToggleFavorite),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        null,
                        tint = if (isFav) accent else fgPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(circleBtnBg)
                        .border(LocalAquaColors.current.borderWidth, btnBorder, CircleShape)
                        .bounceClick(1.10f, onOpenMenu),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MoreHoriz, null, tint = fgPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }

        AppleProgressSection(
            track = track,
            showFormatBadge = showFormatBadge,
            progressFlow = progressFlow,
            fallbackDurationMs = fallbackDurationMs,
            fgPrimary = fgPrimary,
            fgSecondary = fgSecondary,
            btnBorder = btnBorder,
            isBright = isBright,
            onSeek = onSeek
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(66.dp).clip(CircleShape).bounceClick(1.12f, onPrevious), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.FastRewind, null, tint = fgPrimary, modifier = Modifier.size(54.dp))
            }
            val npTheme = LocalAquaColors.current
            if (npTheme.isM3) {
                M3PlayPauseButton(
                    isPlaying = isPlaying,
                    containerColor = npTheme.accentContainer,
                    contentColor = npTheme.onAccentContainer,
                    onClick = onPlayPause
                )
            } else {
                Box(Modifier.size(76.dp).clip(CircleShape).bounceClick(1.12f, onPlayPause), contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = {
                            (scaleIn(spring(dampingRatio = 0.72f, stiffness = 420f)) + fadeIn(tween(120))) togetherWith
                                (scaleOut(tween(100)) + fadeOut(tween(100)))
                        },
                        label = "npPlayPause"
                    ) { playing ->
                        if (playing) ApplePauseIcon(tint = fgPrimary, modifier = Modifier.size(46.dp))
                        else ApplePlayIcon(tint = fgPrimary, modifier = Modifier.size(48.dp))
                    }
                }
            }
            Box(Modifier.size(66.dp).clip(CircleShape).bounceClick(1.12f, onNext), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.FastForward, null, tint = fgPrimary, modifier = Modifier.size(54.dp))
            }
        }

        if (showVolumeSlider) {
            VolumeSliderRow(fgPrimary = fgPrimary, fgSecondary = fgSecondary)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleShuffle, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.Shuffle, null, tint = if (shuffleEnabled) accent else fgSecondary, modifier = Modifier.size(21.dp))
            }
            IconButton(onClick = onCycleRepeat, modifier = Modifier.size(40.dp)) {
                Icon(
                    if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    null,
                    tint = if (repeatMode != Player.REPEAT_MODE_OFF) accent else fgSecondary,
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(onClick = onCollapse, modifier = Modifier.size(40.dp)) {
                Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = fgSecondary, modifier = Modifier.size(21.dp))
            }
        }
    }
}

/**
 * Monochrome Hi-Res Audio logo inspired by the classic stacked badge:
 * crisp "Hi-Res" top half, curved divider, "AUDIO" bottom band.
 */
@Composable
private fun HiResAudioMonoBadge(color: Color, bgColor: Color) {
    Box(
        modifier = Modifier
            .size(width = 20.dp, height = 14.dp)
            .clip(RoundedCornerShape(2.5.dp))
            .border(0.55.dp, color.copy(alpha = 0.85f), RoundedCornerShape(2.5.dp))
            .background(bgColor)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val band = Path().apply {
                moveTo(0f, h * 0.50f)
                quadraticTo(w * 0.5f, h * 0.68f, w, h * 0.50f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(band, color.copy(alpha = 0.90f))
        }
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Hi-Res",
                fontSize = 4.6.sp,
                lineHeight = 5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color,
                modifier = Modifier.padding(top = 0.8.dp)
            )
            Text(
                "AUDIO",
                fontSize = 3.8.sp,
                lineHeight = 4.2.sp,
                fontWeight = FontWeight.Bold,
                color = if (color.luminance() > 0.5f) Color(0xFF101218) else Color.White,
                letterSpacing = 0.25.sp,
                modifier = Modifier.padding(bottom = 0.8.dp)
            )
        }
    }
}

@Composable
private fun AppleProgressSection(
    track: Track,
    showFormatBadge: Boolean,
    progressFlow: StateFlow<PlaybackProgress>,
    fallbackDurationMs: Long,
    fgPrimary: Color,
    fgSecondary: Color,
    btnBorder: Color,
    isBright: Boolean,
    onSeek: (Long) -> Unit
) {
    val prog by progressFlow.collectAsStateWithLifecycle()
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    val dur = prog.durationMs.coerceAtLeast(fallbackDurationMs).coerceAtLeast(1L)
    val fraction = if (dragging) dragFraction else (prog.positionMs.toFloat() / dur).coerceIn(0f, 1f)
    val currentMs = (fraction * dur).toLong()
    val remainingMs = (dur - currentMs).coerceAtLeast(0L)

    val npTheme = LocalAquaColors.current
    val barHeight by animateDpAsState(if (dragging) 10.dp else 6.5.dp, spring(stiffness = 450f), label = "barH")
    val activeColor = fgPrimary.copy(alpha = if (dragging) 0.98f else 0.78f)
    val inactiveColor = fgPrimary.copy(alpha = 0.22f)
    val tabularStyle = remember(fgSecondary) {
        TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = fgSecondary, fontFeatureSettings = "tnum")
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(dur) {
                    detectTapGestures { offset ->
                        val f = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                        onSeek((f * dur).toLong())
                    }
                }
                .pointerInput(dur) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            dragFraction = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            dragging = false
                            onSeek((dragFraction * dur).toLong())
                        },
                        onDragCancel = { dragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (npTheme.isM3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val leftW = fraction.coerceIn(0.001f, 0.999f)
                    val rightW = (1f - leftW).coerceIn(0.001f, 0.999f)
                    Box(Modifier.weight(leftW).height(8.dp).clip(CircleShape).background(npTheme.accent))
                    Spacer(Modifier.width(5.dp))
                    Box(Modifier.size(width = 5.dp, height = 24.dp).clip(CircleShape).background(npTheme.accent))
                    Spacer(Modifier.width(5.dp))
                    Box(Modifier.weight(rightW).height(8.dp).clip(CircleShape).background(inactiveColor))
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight)
                        .clip(CircleShape)
                        .background(inactiveColor)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction.coerceIn(0f, 1f))
                            .clip(CircleShape)
                            .background(activeColor)
                    )
                }
            }
        }

        // Fixed Box layout so the center badge NEVER shifts while timestamps tick
        Box(modifier = Modifier.fillMaxWidth()) {
            Text(
                formatDuration(currentMs),
                style = tabularStyle,
                modifier = Modifier.align(Alignment.CenterStart)
            )

            if (showFormatBadge) {
                val isHighQuality = track.isLossless || track.bitrateKbps >= 300
                val label = when {
                    track.isLossless -> "Lossless"
                    track.bitrateKbps > 0 -> "${track.formatLabel} • ${track.bitrateKbps}"
                    else -> track.formatLabel
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(if (isBright) Color.Black.copy(0.08f) else Color.White.copy(0.14f))
                        .border(LocalAquaColors.current.borderWidth, btnBorder, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isHighQuality) {
                        HiResAudioMonoBadge(
                            color = fgPrimary,
                            bgColor = if (isBright) Color.White.copy(0.35f) else Color.Black.copy(0.20f)
                        )
                    }
                    Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = fgPrimary, letterSpacing = 0.1.sp)
                }
            }

            Text(
                "-${formatDuration(remainingMs)}",
                style = tabularStyle,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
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
```
