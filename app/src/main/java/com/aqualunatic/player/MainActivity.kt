```kotlin
package com.aqualunatic.player

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aqualunatic.player.ui.PlayerViewModel
import com.aqualunatic.player.ui.components.LiquidAmbientBackground
import com.aqualunatic.player.ui.components.LiquidGlassSurface
import com.aqualunatic.player.ui.components.LocalAquaColors
import com.aqualunatic.player.ui.components.AquaTypography
import com.aqualunatic.player.ui.components.ProvideAqualunaticTheme
import com.aqualunatic.player.ui.screens.ArtAnchor
import com.aqualunatic.player.ui.screens.LibraryScreen
import com.aqualunatic.player.ui.screens.NowPlayingScreen
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: PlayerViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(state.settings.isDarkTheme) {
                val style = if (state.settings.isDarkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            ProvideAqualunaticTheme(settings = state.settings, ambientColors = state.ambientColors) {
                val theme = LocalAquaColors.current
                val scheme = if (theme.isDark) {
                    darkColorScheme(primary = theme.accent, background = theme.background)
                } else {
                    lightColorScheme(primary = theme.accent, background = theme.background)
                }
                MaterialTheme(colorScheme = scheme, typography = AquaTypography) {
                    AqualunaticRoot(vm)
                }
            }
        }
    }
}

@Composable
private fun AqualunaticRoot(vm: PlayerViewModel) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val state by vm.uiState.collectAsStateWithLifecycle()
    val theme = LocalAquaColors.current
    val hazeState = rememberHazeState()
    val scope = rememberCoroutineScope()
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }.coerceAtLeast(1f)
    val sheetCornerPx = remember(density) { with(density) { 28.dp.toPx() } }

    val expandProgress = remember { Animatable(0f) }
    val miniArtAnchor = remember { ArtAnchor() }
    val isNowPlayingVisible by remember { derivedStateOf { expandProgress.value > 0.005f } }

    val iosSpring = remember { spring<Float>(dampingRatio = 0.88f, stiffness = 400f) }

    val openNowPlaying: (Float) -> Unit = { velY ->
        scope.launch {
            expandProgress.animateTo(
                targetValue = 1f,
                animationSpec = iosSpring,
                initialVelocity = (-velY / screenHeightPx).coerceIn(-10f, 10f)
            )
        }
    }
    val closeNowPlaying: (Float) -> Unit = { velY ->
        scope.launch {
            expandProgress.animateTo(
                targetValue = 0f,
                animationSpec = iosSpring,
                initialVelocity = (-velY / screenHeightPx).coerceIn(-10f, 10f)
            )
        }
    }

    BackHandler(enabled = isNowPlayingVisible) {
        closeNowPlaying(0f)
    }

    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        if (granted) vm.loadLibrary()
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) vm.loadLibrary() else launcher.launch(permission)
    }

    Box(Modifier.fillMaxSize()) {
        LiquidAmbientBackground(
            colors = state.ambientColors,
            dynamicEnabled = state.currentTrack != null,
            modifier = Modifier.hazeSource(hazeState)
        )

        if (!hasPermission) {
            LiquidGlassSurface(hazeState, Modifier.align(Alignment.Center).padding(24.dp), RoundedCornerShape(30.dp)) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Доступ к музыке", fontWeight = FontWeight.Bold, color = theme.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text("Разрешите чтение аудиофайлов, чтобы Aqualunatic нашёл треки на устройстве.", color = theme.textSecondary)
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { launcher.launch(permission) },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
                    ) {
                        Text("Разрешить", color = theme.onAccent)
                    }
                }
            }
        } else {
            LibraryScreen(
                state = state,
                hazeState = hazeState,
                isNowPlayingOpen = isNowPlayingVisible,
                expandProgress = expandProgress,
                miniArtAnchor = miniArtAnchor,
                modifier = Modifier.graphicsLayer {
                    val p = expandProgress.value.coerceIn(0f, 1f)
                    val s = 1f - 0.055f * p
                    scaleX = s
                    scaleY = s
                    alpha = 1f - 0.28f * p
                    if (p > 0.001f) {
                        shape = RoundedCornerShape(sheetCornerPx * p)
                        clip = true
                    }
                },
                onTabSelect = vm::selectTab,
                onOpenSubPage = vm::openSubPage,
                onSearchChange = vm::updateSearch,
                onPlayFromList = { track, list, title -> vm.playFromList(track, list, title) },
                onPlayShuffleMix = { title, list -> vm.playShuffleMix(title, list) },
                onMiniPlayerClick = { openNowPlaying(0f) },
                onMiniPlayerDragDelta = { dy ->
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        expandProgress.snapTo((expandProgress.value - dy / screenHeightPx).coerceIn(0f, 1f))
                    }
                },
                onMiniPlayerDragEnd = { velY ->
                    val shouldOpen = velY < -240f || (velY <= 240f && expandProgress.value > 0.14f)
                    if (shouldOpen) openNowPlaying(velY) else closeNowPlaying(velY)
                },
                onPlayPauseClick = vm::togglePlayPause,
                onNextClick = vm::next,
                onPrevClick = vm::previous,
                onToggleFavorite = vm::toggleFavorite,
                onTogglePinAlbum = vm::togglePinAlbum,
                onTogglePinFolder = vm::togglePinFolder,
                onTogglePinPlaylist = vm::togglePinPlaylist,
                onRemovePinned = vm::removePinnedItem,
                onCreatePlaylist = vm::createEmptyPlaylist,
                onAddFolderToPlaylist = vm::addTracksToPlaylist,
                onDeletePlaylist = vm::deletePlaylist,
                onRefreshLibrary = vm::loadLibrary,
                onUpdateSettings = vm::updateSettings
            )

            if (state.currentTrack != null && isNowPlayingVisible) {
                NowPlayingScreen(
                    state = state,
                    progressFlow = vm.progress,
                    expandProgress = expandProgress,
                    screenHeightPx = screenHeightPx,
                    miniArtAnchor = miniArtAnchor,
                    onCollapse = closeNowPlaying,
                    onExpand = openNowPlaying,
                    onPlayPause = vm::togglePlayPause,
                    onNext = vm::next,
                    onPrevious = vm::previous,
                    onSeek = vm::seekTo,
                    onToggleShuffle = vm::toggleShuffle,
                    onCycleRepeat = vm::cycleRepeat,
                    onSetRepeatMode = vm::setRepeatMode,
                    onToggleFavorite = vm::toggleFavorite,
                    onAddToPlaylist = vm::addTracksToPlaylist
                )
            }
        }
    }
}
```
