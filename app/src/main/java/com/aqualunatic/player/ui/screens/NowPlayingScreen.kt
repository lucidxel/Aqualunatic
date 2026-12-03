package com.aqualunatic.player.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.aqualunatic.player.ui.PlayerUiState
import com.aqualunatic.player.ui.components.AppleRed
import com.aqualunatic.player.ui.components.LiquidGlassSurface
import com.aqualunatic.player.ui.components.formatDuration
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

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
    onCycleRepeat: () -> Unit
) {
    val track = state.currentTrack ?: return
    val artPad by animateDpAsState(if (state.isPlaying) 14.dp else 32.dp, tween(450), label = "art")
    var dragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableFloatStateOf(0f) }

    Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                LiquidGlassSurface(hazeState, Modifier.size(42.dp), CircleShape, clear = true) {
                    IconButton(onClick = onCollapse, modifier = Modifier.fillMaxSize()) {
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Color.White)
                    }
                }
                Text("СЕЙЧАС ИГРАЕТ", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.8.sp, color = Color.White.copy(0.65f))
                Spacer(Modifier.size(42.dp))
            }

            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(artPad)
                    .shadow(28.dp, RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(0.4f), modifier = Modifier.size(72.dp))
                AsyncImage(model = track.albumArtUri, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }

            LiquidGlassSurface(hazeState, Modifier.fillMaxWidth(), RoundedCornerShape(30.dp)) {
                Column(Modifier.padding(22.dp)) {
                    Text(track.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Text("${track.artist} — ${track.album}", fontSize = 15.sp, color = Color.White.copy(0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(14.dp))

                    val dur = state.durationMs.coerceAtLeast(1L).toFloat()
                    val value = if (dragging) dragPos else state.positionMs.toFloat().coerceIn(0f, dur)
                    Slider(
                        value = value,
                        onValueChange = { dragging = true; dragPos = it },
                        onValueChangeFinished = { dragging = false; onSeek(dragPos.toLong()) },
                        valueRange = 0f..dur,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(0.25f))
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatDuration(value.toLong()), fontSize = 12.sp, color = Color.White.copy(0.65f))
                        Text(formatDuration(state.durationMs), fontSize = 12.sp, color = Color.White.copy(0.65f))
                    }
                    Spacer(Modifier.height(12.dp))

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onToggleShuffle) {
                            Icon(Icons.Rounded.Shuffle, null, tint = if (state.shuffleEnabled) AppleRed else Color.White.copy(0.65f))
                        }
                        IconButton(onClick = onPrevious, modifier = Modifier.size(54.dp)) {
                            Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(40.dp))
                        }
                        LiquidGlassSurface(hazeState, Modifier.size(72.dp), CircleShape, clear = true) {
                            IconButton(onClick = onPlayPause, modifier = Modifier.fillMaxSize()) {
                                Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(40.dp))
                            }
                        }
                        IconButton(onClick = onNext, modifier = Modifier.size(54.dp)) {
                            Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(40.dp))
                        }
                        IconButton(onClick = onCycleRepeat) {
                            Icon(
                                if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                null,
                                tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) AppleRed else Color.White.copy(0.65f)
                            )
                        }
                    }
                }
            }
        }
    }
}
