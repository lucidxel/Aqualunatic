package com.aqualunatic.player

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aqualunatic.player.ui.PlayerViewModel
import com.aqualunatic.player.ui.components.LiquidAmbientBackground
import com.aqualunatic.player.ui.components.LiquidGlassSurface
import com.aqualunatic.player.ui.components.LocalAquaColors
import com.aqualunatic.player.ui.components.ProvideAqualunaticTheme
import com.aqualunatic.player.ui.screens.LibraryScreen
import com.aqualunatic.player.ui.screens.NowPlayingScreen
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: PlayerViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            ProvideAqualunaticTheme(settings = state.settings) {
                val theme = LocalAquaColors.current
                val scheme = if (theme.isDark) {
                    darkColorScheme(primary = theme.accent, background = theme.background)
                } else {
                    lightColorScheme(primary = theme.accent, background = theme.background)
                }
                MaterialTheme(colorScheme = scheme) {
                    AqualunaticRoot(vm)
                }
            }
        }
    }
}

@Composable
private fun AqualunaticRoot(vm: PlayerViewModel) {
    val context = LocalContext.current
    val state by vm.uiState.collectAsStateWithLifecycle()
    val theme = LocalAquaColors.current
    val hazeState = rememberHazeState()
    var showNowPlaying by remember { mutableStateOf(false) }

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
            dynamicEnabled = state.settings.dynamicBackground,
            modifier = Modifier.hazeSource(hazeState)
        )

        if (!hasPermission) {
            LiquidGlassSurface(hazeState, Modifier.align(Alignment.Center).padding(24.dp), RoundedCornerShape(28.dp)) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Доступ к музыке", fontWeight = FontWeight.Bold, color = theme.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text("Разрешите чтение аудиофайлов, чтобы Aqualunatic нашёл треки на устройстве.", color = theme.textSecondary)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { launcher.launch(permission) }, colors = ButtonDefaults.buttonColors(containerColor = theme.accent)) {
                        Text("Разрешить", color = Color.White)
                    }
                }
            }
        } else {
            AnimatedContent(
                targetState = showNowPlaying && state.currentTrack != null,
                transitionSpec = {
                    if (targetState) (slideInVertically { it / 2 } + fadeIn()) togetherWith fadeOut()
                    else fadeIn() togetherWith (slideOutVertically { it / 2 } + fadeOut())
                },
                label = "nav"
            ) { expanded ->
                if (expanded) {
                    NowPlayingScreen(
                        state = state,
                        hazeState = hazeState,
                        onCollapse = { showNowPlaying = false },
                        onPlayPause = vm::togglePlayPause,
                        onNext = vm::next,
                        onPrevious = vm::previous,
                        onSeek = vm::seekTo,
                        onToggleShuffle = vm::toggleShuffle,
                        onCycleRepeat = vm::cycleRepeat,
                        onToggleFavorite = vm::toggleFavorite
                    )
                } else {
                    LibraryScreen(
                        state = state,
                        hazeState = hazeState,
                        onTabSelect = vm::selectTab,
                        onToggleSearch = vm::toggleSearch,
                        onSearchChange = vm::updateSearch,
                        onPlayFromList = { track, list, title -> vm.playFromList(track, list, title) },
                        onMiniPlayerClick = { showNowPlaying = true },
                        onPlayPauseClick = vm::togglePlayPause,
                        onNextClick = vm::next,
                        onPrevClick = vm::previous,
                        onToggleFavorite = vm::toggleFavorite,
                        onAddFolderToPlaylist = vm::addTracksToPlaylist,
                        onDeletePlaylist = vm::deletePlaylist,
                        onUpdateSettings = vm::updateSettings
                    )
                }
            }
        }
    }
}
