package com.aqualunatic.player.ui.screens

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.aqualunatic.player.model.Track
import com.aqualunatic.player.ui.NowPlayingStyle
import com.aqualunatic.player.ui.PlaybackProgress
import com.aqualunatic.player.ui.PlayerUiState
import com.aqualunatic.player.ui.components.LocalAquaColors
import com.aqualunatic.player.ui.components.bounceClick
import com.aqualunatic.player.ui.components.formatDuration
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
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
    onSetRepeatMode: (Int) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onAddToPlaylist: (String, List<Track>) -> Unit
) {
    val track = state.currentTrack ?: return
    val theme = LocalAquaColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var dragH by remember { mutableFloatStateOf(0f) }
    var showTrackMenu by remember { mutableStateOf(false) }
    var showTrackInfo by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }

    val topColor by animateColorAsState(state.ambientColors.artworkTop, tween(650), label = "topColor")
    val bottomColor by animateColorAsState(state.ambientColors.artworkBottom, tween(650), label = "bottomColor")
    val lowerEndColor = lerp(bottomColor, Color(0xFF07070A), 0.28f)

    val isBright = bottomColor.luminance() > 0.56f
    val fgPrimary = if (isBright) Color(0xFF101218) else Color.White
    val fgSecondary = if (isBright) Color(0xFF101218).copy(0.68f) else Color.White.copy(0.72f)
    val circleBtnBg = if (isBright) Color.Black.copy(0.10f) else Color.White.copy(0.16f)
    val isFav = track.id in state.favoriteIds
    val isClassic = state.settings.nowPlayingStyle == NowPlayingStyle.CLASSIC

    val artworkPlayScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.87f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "artworkPlayScale"
    )
    val artworkShadow by animateDpAsState(
        targetValue = if (state.isPlaying) 30.dp else 12.dp,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 260f),
        label = "artworkShadow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = expandProgress.value.coerceIn(0f, 1f)
                translationY = (1f - p) * screenHeightPx * 0.85f
                alpha = (p * 3.2f).coerceIn(0f, 1f)
            }
            .background(
                Brush.verticalGradient(
                    0.0f to topColor,
                    0.52f to bottomColor,
                    1.0f to lowerEndColor
                )
            )
            .pointerInput(screenHeightPx) {
                val velocityTracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = { velocityTracker.resetTracking() },
                    onDragEnd = {
                        val velY = velocityTracker.calculateVelocity().y
                        if (velY > 420f || expandProgress.value < 0.80f) onCollapse() else onExpand()
                    },
                    onDragCancel = { onExpand() },
                    onVerticalDrag = { change, amount ->
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        change.consume()
                        scope.launch {
                            val delta = amount / screenHeightPx.coerceAtLeast(1f)
                            expandProgress.snapTo((expandProgress.value - delta).coerceIn(0f, 1f))
                        }
                    }
                )
            }
    ) {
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
                        .padding(top = 12.dp, bottom = 26.dp)
                        .width(44.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(fgPrimary.copy(0.32f))
                        .bounceClick(1.08f, onCollapse)
                )

                val p = expandProgress.value.coerceIn(0f, 1f)
                val morphCorner = lerp(120.dp, 22.dp, p)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .graphicsLayer {
                            val dragScale = 0.24f + 0.76f * p
                            val s = artworkPlayScale * dragScale
                            scaleX = s
                            scaleY = s
                            translationY = (1f - p) * screenHeightPx * 0.36f
                            translationX = -(1f - p) * 140f
                        }
                        .shadow(artworkShadow, RoundedCornerShape(morphCorner))
                        .clip(RoundedCornerShape(morphCorner))
                        .background(Color.Black.copy(0.2f))
                        .pointerInput(track.id, state.settings.swipeGestures) {
                            if (!state.settings.swipeGestures) return@pointerInput
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (dragH < -75f) onNext() else if (dragH > 75f) onPrevious()
                                    dragH = 0f
                                },
                                onDragCancel = { dragH = 0f },
                                onHorizontalDrag = { _, amount -> dragH += amount }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MusicNote, null, tint = fgSecondary, modifier = Modifier.size(84.dp))
                    AsyncImage(model = track.albumArtUri, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }

                Spacer(Modifier.height(34.dp))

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
                    onCollapse = onCollapse,
                    modifier = Modifier.weight(1f).padding(bottom = 12.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.06f)
                        .pointerInput(track.id, state.settings.swipeGestures) {
                            if (!state.settings.swipeGestures) return@pointerInput
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (dragH < -75f) onNext() else if (dragH > 75f) onPrevious()
                                    dragH = 0f
                                },
                                onDragCancel = { dragH = 0f },
                                onHorizontalDrag = { _, amount -> dragH += amount }
                            )
                        }
                ) {
                    val p = expandProgress.value.coerceIn(0f, 1f)
                    val morphCorner = lerp(180.dp, 0.dp, p)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val s = (0.28f + 0.72f * p) * (if (state.isPlaying) 1.0f else 0.97f)
                                scaleX = s
                                scaleY = s
                                translationY = (1f - p) * screenHeightPx * 0.42f
                                translationX = -(1f - p) * 140f
                            }
                            .clip(RoundedCornerShape(morphCorner)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MusicNote, null, tint = fgSecondary, modifier = Modifier.size(88.dp))
                        AsyncImage(model = track.albumArtUri, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 12.dp)
                            .width(44.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(0.55f))
                            .bounceClick(1.08f, onCollapse)
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(120.dp)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, bottomColor)))
                    )
                }

                Spacer(Modifier.height(10.dp))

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
                    onCollapse = onCollapse,
                    modifier = Modifier
                        .weight(0.96f)
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 14.dp)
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
            contentColor = fgPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(theme.cardFallback),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MusicNote, null, tint = fgSecondary)
                        AsyncImage(model = track.albumArtUri, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(track.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = fgPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${track.artist} • ${track.album}", fontSize = 13.sp, color = fgSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                HorizontalDivider(color = if (theme.isDark) Color.White.copy(0.09f) else Color.Black.copy(0.08f))
                Spacer(Modifier.height(6.dp))

                TrackMenuRow(Icons.Rounded.Info, "Информация о треке", fgPrimary) {
                    showTrackMenu = false
                    showTrackInfo = true
                }
                TrackMenuRow(Icons.Rounded.Share, "Поделиться", fgPrimary) {
                    showTrackMenu = false
                    shareTrack(context, track)
                }
                TrackMenuRow(Icons.Rounded.PlaylistAdd, "Добавить в плейлист", fgPrimary) {
                    showTrackMenu = false
                    showPlaylistDialog = true
                }
                TrackMenuRow(
                    if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    if (isFav) "Убрать из избранного" else "В избранное",
                    fgPrimary
                ) {
                    onToggleFavorite(track.id)
                    showTrackMenu = false
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = if (theme.isDark) Color.White.copy(0.09f) else Color.Black.copy(0.08f))
                Spacer(Modifier.height(12.dp))

                Text("Режим повтора", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = fgSecondary, letterSpacing = 0.4.sp)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Player.REPEAT_MODE_OFF to "Выкл",
                        Player.REPEAT_MODE_ALL to "Все",
                        Player.REPEAT_MODE_ONE to "Один"
                    ).forEach { (mode, label) ->
                        val active = state.repeatMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) theme.accent
                                    else if (theme.isDark) Color.White.copy(0.08f) else Color.Black.copy(0.06f)
                                )
                                .bounceClick(1.04f) {
                                    onSetRepeatMode(mode)
                                    showTrackMenu = false
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (active) theme.onAccent else fgPrimary
                            )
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
            titleContentColor = fgPrimary,
            textContentColor = fgSecondary,
            title = { Text("Информация о треке", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoLine("Название", track.title, fgPrimary, fgSecondary)
                    InfoLine("Исполнитель", track.artist, fgPrimary, fgSecondary)
                    InfoLine("Альбом", track.album, fgPrimary, fgSecondary)
                    InfoLine("Формат", qualityLabel, fgPrimary, fgSecondary)
                    InfoLine("Битрейт", bitrateText, fgPrimary, fgSecondary)
                    InfoLine("Длительность", formatDuration(track.durationMs), fgPrimary, fgSecondary)
                    InfoLine("Размер", sizeMb, fgPrimary, fgSecondary)
                    if (track.displayName.isNotBlank()) InfoLine("Файл", track.displayName, fgPrimary, fgSecondary)
                    if (track.folderPath.isNotBlank()) InfoLine("Папка", track.folderPath, fgPrimary, fgSecondary)
                }
            },
            confirmButton = {
                TextButton(onClick = { showTrackInfo = false }) {
                    Text("Закрыть", color = fgPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showPlaylistDialog) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPlaylistDialog = false },
            containerColor = if (theme.isDark) Color(0xFF1C1C1E) else Color.White,
            titleContentColor = fgPrimary,
            textContentColor = fgSecondary,
            title = { Text("Добавить в плейлист", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Новый плейлист") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    state.playlists.forEach { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onAddToPlaylist(pl.name, listOf(track))
                                    showPlaylistDialog = false
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = fgPrimary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(pl.name, color = fgPrimary, fontSize = 15.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        onAddToPlaylist(newName, listOf(track))
                        showPlaylistDialog = false
                    }
                ) { Text("Создать", color = fgPrimary, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showPlaylistDialog = false }) {
                    Text("Отмена", color = fgSecondary)
                }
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
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Поделиться треком"))
    }
}

@Composable
private fun TrackMenuRow(icon: ImageVector, label: String, fgPrimary: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .bounceClick(1.03f, onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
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
    val theme = LocalAquaColors.current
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
                Text(track.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = fgPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(track.artist, fontSize = 16.sp, color = fgSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(circleBtnBg).bounceClick(1.10f, onToggleFavorite),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        null,
                        tint = if (isFav) accent else fgPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(circleBtnBg).bounceClick(1.10f, onOpenMenu),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MoreHoriz, null, tint = fgPrimary, modifier = Modifier.size(21.dp))
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showFormatBadge) {
                val badgeText = buildString {
                    append(track.formatLabel)
                    if (track.isLossless) append(" • Lossless")
                    else if (track.bitrateKbps > 0) append(" • ${track.bitrateKbps} kbps")
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isBright) Color.Black.copy(0.08f) else Color.White.copy(0.12f))
                        .border(0.8.dp, if (isBright) Color.Black.copy(0.10f) else Color.White.copy(0.16f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (track.isLossless) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = fgPrimary, modifier = Modifier.size(12.dp))
                    }
                    Text(badgeText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = fgPrimary, letterSpacing = 0.2.sp)
                }
            }
            ProgressSliderSection(
                progressFlow = progressFlow,
                fallbackDurationMs = fallbackDurationMs,
                fgPrimary = fgPrimary,
                fgSecondary = fgSecondary,
                onSeek = onSeek
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(68.dp).clip(CircleShape).bounceClick(1.12f, onPrevious), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.FastRewind, null, tint = fgPrimary, modifier = Modifier.size(48.dp))
            }
            Box(Modifier.size(82.dp).clip(CircleShape).bounceClick(1.15f, onPlayPause), contentAlignment = Alignment.Center) {
                Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = fgPrimary, modifier = Modifier.size(60.dp))
            }
            Box(Modifier.size(68.dp).clip(CircleShape).bounceClick(1.12f, onNext), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.FastForward, null, tint = fgPrimary, modifier = Modifier.size(48.dp))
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
