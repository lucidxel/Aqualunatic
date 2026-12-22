package com.aqualunatic.player

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.

Предыдущий ответ оборвался на пятом файле — вот готовый **`app/src/main/java/com/aqualunatic/player/MainActivity.kt`**, чтобы комплект был полным:

```kotlin
package com.aqualunatic.player

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons

Вот готовый **`app/src/main/java/com/aqualunatic/player/MainActivity.kt`** (импорты сгруппированы компактнее, функционал полностью тот же):

```kotlin
package com.aqualunatic.player

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.aqualunatic.player.model.Track
import com.aqualunatic.player.ui.AppTab
import com.aqualunatic.player.ui.LibrarySubPage
import com.aqualunatic.player.ui.PlayerViewModel
import com.aqualunatic.player.ui.components.*
import com.aqualunatic.player.ui.screens.*
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: PlayerViewModel = viewModel()
            AqualunaticRoot(vm)
        }
    }
}

private class ArtAnchor {
    var rect: Rect = Rect.Zero
}

@Composable
private fun AqualunaticRoot(vm: PlayerViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val audioPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.loadLibrary()
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, audioPerm) == PackageManager.PERMISSION_GRANTED
        if (granted) vm.loadLibrary() else permLauncher.launch(audioPerm)
    }

    val expandAnim = remember { Animatable(0f) }
    var nowPlayingMounted by remember { mutableStateOf(false) }
    val miniArtAnchor = remember { ArtAnchor() }
    val fullArtAnchor = remember { ArtAnchor() }
    val hazeState = remember { HazeState() }

    val openNowPlaying: () -> Unit = {
        if (state.currentTrack != null) {
            nowPlayingMounted = true
            scope.launch {
                expandAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)
                )
            }
        }
    }

    val closeNowPlaying: () -> Unit = {
        scope.launch {
            expandAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.92f, stiffness = 420f)
            )
            nowPlayingMounted = false
        }
    }

    BackHandler(enabled = nowPlayingMounted || state.activeSubPage != LibrarySubPage.NONE || state.activeTab != AppTab.HOME) {
        when {
            nowPlayingMounted -> closeNowPlaying()
            state.activeSubPage != LibrarySubPage.NONE -> vm.openSubPage(LibrarySubPage.NONE)
            state.activeTab != AppTab.HOME -> vm.selectTab(AppTab.HOME)
        }
    }

    ProvideAqualunaticTheme(
        settings = state.settings,
        ambientColors = state.ambientColors
    ) {
        val theme = LocalAquaColors.current
        val statusPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val contentBottomPad = navPad + 148.dp

        Box(modifier = Modifier.fillMaxSize()) {
            // Main background + tab content blurred by hazeSource
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState)
            ) {
                LiquidAmbientBackground(
                    colors = state.ambientColors,
                    dynamicEnabled = state.currentTrack != null
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = statusPad)
                        .graphicsLayer {
                            val p = expandAnim.value
                            val s = 1f - 0.04f * p
                            scaleX = s
                            scaleY = s
                            alpha = 1f - 0.25f * p
                        }
                ) {
                    AnimatedContent(
                        targetState = state.activeTab,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                        },
                        label = "tabSwitch"
                    ) { tab ->
                        when (tab) {
                            AppTab.HOME -> HomeScreen(
                                state = state,
                                bottomPadding = contentBottomPad,
                                onPlayFromList = vm::playFromList,
                                onPlayShuffle = vm::playShuffleMix,
                                onOpenSettings = {
                                    vm.selectTab(AppTab.LIBRARY)
                                    vm.openSubPage(LibrarySubPage.SETTINGS)
                                },
                                onTogglePinAlbum = vm::togglePinAlbum
                            )
                            AppTab.QUEUE -> QueueScreen(
                                state = state,
                                bottomPadding = contentBottomPad,
                                onPlayFromList = vm::playFromList,
                                onOpenSettings = {
                                    vm.selectTab(AppTab.LIBRARY)
                                    vm.openSubPage(LibrarySubPage.SETTINGS)
                                }
                            )
                            AppTab.LIBRARY -> LibraryScreen(
                                state = state,
                                bottomPadding = contentBottomPad,
                                onOpenSubPage = vm::openSubPage,
                                onBackSubPage = { vm.openSubPage(LibrarySubPage.NONE) },
                                onPlayFromList = vm::playFromList,
                                onPlayShuffle = vm::playShuffleMix,
                                onCreateEmptyPlaylist = vm::createEmptyPlaylist,
                                onAddTracksToPlaylist = vm::addTracksToPlaylist,
                                onDeletePlaylist = vm::deletePlaylist,
                                onTogglePinAlbum = vm::togglePinAlbum,
                                onTogglePinFolder = vm::togglePinFolder,
                                onTogglePinPlaylist = vm::togglePinPlaylist,
                                onRemovePinnedItem = vm::removePinnedItem,
                                onUpdateSettings = vm::updateSettings
                            )
                            AppTab.SEARCH -> SearchScreen(
                                state = state,
                                bottomPadding = contentBottomPad,
                                onQueryChange = vm::updateSearch,
                                onPlayFromList = vm::playFromList,
                                onOpenSettings = {
                                    vm.selectTab(AppTab.LIBRARY)
                                    vm.openSubPage(LibrarySubPage.SETTINGS)
                                }
                            )
                        }
                    }
                }
            }

            // Floating mini-player + narrow bottom capsule nav bar
            val chromeAlpha = (1f - expandAnim.value * 1.4f).coerceIn(0f, 1f)
            if (chromeAlpha > 0.01f) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .padding(bottom = navPad + 10.dp)
                        .graphicsLayer {
                            alpha = chromeAlpha
                            translationY = expandAnim.value * 60f
                        },
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val activeTrack = state.currentTrack
                    if (activeTrack != null) {
                        MiniPlayerCapsule(
                            track = activeTrack,
                            isPlaying = state.isPlaying,
                            hazeState = hazeState,
                            hideArt = expandAnim.value > 0.005f,
                            onArtPositioned = { rect ->
                                if (expandAnim.value < 0.005f) miniArtAnchor.rect = rect
                            },
                            onClick = openNowPlaying,
                            onTogglePlayPause = vm::togglePlayPause,
                            onNext = vm::next,
                            onSwipeUp = openNowPlaying
                        )
                    }

                    FloatingBottomBar(
                        activeTab = state.activeTab,
                        hazeState = hazeState,
                        onSelectTab = vm::selectTab
                    )
                }
            }

            // Fullscreen Now Playing overlay (only mounted while opening/open/closing)
            if (state.currentTrack != null && nowPlayingMounted) {
                val p = expandAnim.value
                val screenHeightPx = with(LocalDensity.current) { 800.dp.toPx() }
                NowPlayingScreen(
                    state = state,
                    progress = progress,
                    expandProgress = p,
                    onTargetArtPositioned = { fullArtAnchor.rect = it },
                    onDismiss = closeNowPlaying,
                    onTogglePlayPause = vm::togglePlayPause,
                    onNext = vm::next,
                    onPrevious = vm::previous,
                    onSeek = vm::seekTo,
                    onToggleFavorite = vm::toggleFavorite,
                    onToggleShuffle = vm::toggleShuffle,
                    onCycleRepeat = vm::cycleRepeat,
                    onOpenQueue = {
                        closeNowPlaying()
                        vm.selectTab(AppTab.QUEUE)
                    },
                    onDragDelta = { delta ->
                        val next = (expandAnim.value - delta / screenHeightPx).coerceIn(0f, 1f)
                        scope.launch { expandAnim.snapTo(next) }
                    },
                    onDragEnd = { totalDrag ->
                        if (totalDrag > 140f || expandAnim.value < 0.72f) closeNowPlaying()
                        else scope.launch {
                            expandAnim.animateTo(
                                1f,
                                spring(dampingRatio = 0.85f, stiffness = 380f)
                            )
                        }
                    },
                    modifier = Modifier.graphicsLayer {
                        translationY = (1f - p) * screenHeightPx * 0.25f
                        alpha = (p * 1.15f).coerceIn(0f, 1f)
                    }
                )

                // Shared artwork flight during open/close transition (prevents flash & duplicate ghost)
                val track = state.currentTrack!!
                if (p in 0.005f..0.995f && miniArtAnchor.rect.width > 1f && fullArtAnchor.rect.width > 1f) {
                    val density = LocalDensity.current
                    val src = miniArtAnchor.rect
                    val dst = fullArtAnchor.rect
                    val curLeft = src.left + (dst.left - src.left) * p
                    val curTop = src.top + (dst.top - src.top) * p
                    val curW = src.width + (dst.width - src.width) * p
                    val curH = src.height + (dst.height - src.height) * p
                    val corner: Dp = lerp(8.dp, if (theme.isM3) 28.dp else 18.dp, p)

                    Box(
                        modifier = Modifier
                            .offset {
                                androidx.compose.ui.unit.IntOffset(curLeft.toInt(), curTop.toInt())
                            }
                            .size(
                                width = with(density) { curW.toDp() },
                                height = with(density) { curH.toDp() }
                            )
                            .clip(RoundedCornerShape(corner))
                            .background(Color(0xFF202024))
                    ) {
                        if (track.albumArtUri != null) {
                            AsyncImage(
                                model = track.albumArtUri,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerCapsule(
    track: Track,
    isPlaying: Boolean,
    hazeState: HazeState,
    hideArt: Boolean,
    onArtPositioned: (Rect) -> Unit,
    onClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onSwipeUp: () -> Unit
) {
    val theme = LocalAquaColors.current
    LiquidGlassSurface(
        hazeState = hazeState,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .pointerInput(Unit) {
                var dyTotal = 0f
                detectVerticalDragGestures(
                    onDragStart = { dyTotal = 0f },
                    onVerticalDrag = { _, dy -> dyTotal += dy },
                    onDragEnd = { if (dyTotal < -36f) onSwipeUp() }
                )
            }
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 7.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .onGloballyPositioned { onArtPositioned(it.boundsInWindow()) }
                    .graphicsLayer { alpha = if (hideArt) 0f else 1f }
                    .clip(RoundedCornerShape(if (theme.isM3) 12.dp else 9.dp))
                    .background(theme.surfaceContainerHighest)
                    .border(theme.borderWidth, theme.hairlineBorder, RoundedCornerShape(if (theme.isM3) 12.dp else 9.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (track.albumArtUri != null) {
                    AsyncImage(
                        model = track.albumArtUri,
                        contentDescription = track.album,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.MusicNote, null, tint = theme.textSecondary, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = theme.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = theme.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .bounceClick(0.88f, onTogglePlayPause),
                contentAlignment = Alignment.Center
            ) {
                if (isPlaying) {
                    ApplePauseIcon(tint = theme.textPrimary, modifier = Modifier.size(20.dp))
                } else {
                    ApplePlayIcon(tint = theme.textPrimary, modifier = Modifier.size(22.dp))
                }
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .bounceClick(0.88f, onNext),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.FastForward,
                    contentDescription = "Далее",
                    tint = theme.textPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun FloatingBottomBar(
    activeTab: AppTab,
    hazeState: HazeState,
    onSelectTab: (AppTab) -> Unit
) {
    val theme = LocalAquaColors.current
    val items = listOf(
        Triple(AppTab.HOME, "Главная", Icons.Rounded.Home),
        Triple(AppTab.QUEUE, "Очередь", Icons.AutoMirrored.Rounded.QueueMusic),
        Triple(AppTab.LIBRARY, "Медиа", Icons.Rounded.LibraryMusic),
        Triple(AppTab.SEARCH, "Поиск", Icons.Rounded.Search)
    )

    LiquidGlassSurface(
        hazeState = hazeState,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (tab, label, icon) ->
                val selected = tab == activeTab
                val tint = when {
                    selected && theme.isM3 -> theme.onAccentContainer
                    selected -> if (theme.isDark) Color.White else Color(0xFF111114)
                    else -> theme.textPrimary.copy(alpha = 0.56f)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected && theme.isM3) theme.accentContainer
                            else Color.Transparent
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectTab(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = tint,
                            modifier = Modifier.size(27.dp)
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                lineHeight = 10.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = tint.copy(alpha = if (selected) 0.92f else 0.58f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
