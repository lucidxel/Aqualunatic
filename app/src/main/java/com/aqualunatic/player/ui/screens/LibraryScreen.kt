```kotlin
package com.aqualunatic.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aqualunatic.player.model.FolderInfo
import com.aqualunatic.player.model.Playlist
import com.aqualunatic.player.model.Track
import com.aqualunatic.player.ui.AppSettings
import com.aqualunatic.player.ui.AppTab
import com.aqualunatic.player.ui.GlassIntensity
import com.aqualunatic.player.ui.GlassStyleMode
import com.aqualunatic.player.ui.LibrarySubPage
import com.aqualunatic.player.ui.NowPlayingStyle
import com.aqualunatic.player.ui.PinnedItem
import com.aqualunatic.player.ui.PlayerUiState
import com.aqualunatic.player.ui.UiStyle
import com.aqualunatic.player.ui.components.GlassCard
import com.aqualunatic.player.ui.components.LiquidGlassSurface
import com.aqualunatic.player.ui.components.LocalAquaColors
import com.aqualunatic.player.ui.components.bounceClick
import com.aqualunatic.player.ui.components.formatDuration
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private val AppleRed = Color(0xFFFA2D48)
private val AppleNavEasing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

@Composable
fun LibraryScreen(
    state: PlayerUiState,
    hazeState: HazeState,
    isNowPlayingOpen: Boolean,
    expandProgress: Animatable<Float, AnimationVector1D>,
    miniArtAnchor: ArtAnchor,
    modifier: Modifier = Modifier,
    onTabSelect: (AppTab) -> Unit,
    onOpenSubPage: (LibrarySubPage) -> Unit,
    onSearchChange: (String) -> Unit,
    onPlayFromList: (Track, List<Track>, String) -> Unit,
    onPlayShuffleMix: (String, List<Track>) -> Unit,
    onMiniPlayerClick: () -> Unit,
    onMiniPlayerDragDelta: (Float) -> Unit,
    onMiniPlayerDragEnd: (Float) -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onPrevClick: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onTogglePinAlbum: (String) -> Unit,
    onTogglePinFolder: (FolderInfo) -> Unit,
    onTogglePinPlaylist: (Playlist) -> Unit,
    onRemovePinned: (PinnedItem) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onAddFolderToPlaylist: (String, List<Track>) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRefreshLibrary: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val theme = LocalAquaColors.current
    var topMenuExpanded by remember { mutableStateOf(false) }
    var showPinSheet by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var folderDialogTarget by remember { mutableStateOf<FolderInfo?>(null) }
    var selectedGroupTitle by remember { mutableStateOf<String?>(null) }
    var selectedGroupTracks by remember { mutableStateOf<List<Track>>(emptyList()) }

    val canGoBack = !isNowPlayingOpen && (
        topMenuExpanded ||
            showPinSheet ||
            showCreatePlaylistDialog ||
            selectedGroupTitle != null ||
            state.activeSubPage != LibrarySubPage.NONE ||
            state.activeTab != AppTab.HOME
        )
    BackHandler(enabled = canGoBack) {
        when {
            topMenuExpanded -> topMenuExpanded = false
            showPinSheet -> showPinSheet = false
            showCreatePlaylistDialog -> showCreatePlaylistDialog = false
            selectedGroupTitle != null -> selectedGroupTitle = null
            state.activeSubPage != LibrarySubPage.NONE -> onOpenSubPage(LibrarySubPage.NONE)
            state.activeTab != AppTab.HOME -> onTabSelect(AppTab.HOME)
        }
    }

    val bottomPadding = if (state.currentTrack != null) 158.dp else 92.dp

    val openGroup: (String, List<Track>) -> Unit = { title, list ->
        selectedGroupTitle = title
        selectedGroupTracks = list
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Apple-style push/pop page transitions
        AnimatedContent(
            targetState = Triple(state.activeTab, state.activeSubPage, selectedGroupTitle),
            transitionSpec = {
                val depthInitial = if (initialState.third != null) 2 else if (initialState.second != LibrarySubPage.NONE) 1 else 0
                val depthTarget = if (targetState.third != null) 2 else if (targetState.second != LibrarySubPage.NONE) 1 else 0
                val isTabSwitch = depthInitial == 0 && depthTarget == 0 && initialState.first != targetState.first
                if (isTabSwitch) {
                    fadeIn(tween(180, easing = AppleNavEasing)) togetherWith
                        fadeOut(tween(140, easing = AppleNavEasing))
                } else {
                    val forward = depthTarget >= depthInitial
                    val slideSpec = tween<IntOffset>(280, easing = AppleNavEasing)
                    val fadeSpec = tween<Float>(220, easing = AppleNavEasing)
                    if (forward) {
                        (slideInHorizontally(slideSpec) { it } + fadeIn(tween(140))) togetherWith
                            (slideOutHorizontally(slideSpec) { -it / 4 } + fadeOut(fadeSpec))
                    } else {
                        (slideInHorizontally(slideSpec) { -it / 4 } + fadeIn(fadeSpec)) togetherWith
                            (slideOutHorizontally(slideSpec) { it } + fadeOut(tween(180)))
                    }
                }
            },
            label = "navContent",
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
        ) { (tab, subPage, groupTitle) ->
            when {
                groupTitle != null -> {
                    val matchedAlbum = state.albums.containsKey(groupTitle)
                    val matchedPlaylist = state.playlists.find { it.name == groupTitle }
                    val matchedFolder = state.folders.find { it.name == groupTitle }
                    val isPinned = when {
                        matchedAlbum -> state.pinnedItems.any { it.type == "ALBUM" && it.key == groupTitle }
                        matchedPlaylist != null -> state.pinnedItems.any { it.type == "PLAYLIST" && it.key == matchedPlaylist.id }
                        matchedFolder != null -> state.pinnedItems.any { it.type == "FOLDER" && it.key == matchedFolder.path }
                        else -> false
                    }
                    val canPin = matchedAlbum || matchedPlaylist != null || matchedFolder != null
                    TrackListPage(
                        title = groupTitle,
                        subtitle = "${selectedGroupTracks.size} треков",
                        tracks = selectedGroupTracks,
                        currentId = state.currentTrack?.id,
                        favoriteIds = state.favoriteIds,
                        bottomPadding = bottomPadding,
                        onBack = { selectedGroupTitle = null },
                        onTrackClick = { onPlayFromList(it, selectedGroupTracks, groupTitle) },
                        onToggleFavorite = onToggleFavorite,
                        trailingAction = if (canPin) {
                            {
                                var menuOpen by remember { mutableStateOf(false) }
                                Box {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(theme.cardFallback)
                                            .border(theme.borderWidth, theme.hairlineBorder, CircleShape)
                                            .bounceClick(1.06f) { menuOpen = true },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.MoreHoriz, "Меню", tint = theme.textPrimary, modifier = Modifier.size(20.dp))
                                    }
                                    DropdownMenu(
                                        expanded = menuOpen,
                                        onDismissRequest = { menuOpen = false },
                                        containerColor = if (theme.isDark) Color(0xFF222226) else Color.White,
                                        shape = RoundedCornerShape(20.dp)
                                    ) {
                                        if (selectedGroupTracks.isNotEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text("Воспроизвести", color = theme.textPrimary) },
                                                leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = theme.textPrimary) },
                                                onClick = { menuOpen = false; onPlayFromList(selectedGroupTracks.first(), selectedGroupTracks, groupTitle) }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Перемешать", color = theme.textPrimary) },
                                                leadingIcon = { Icon(Icons.Rounded.Shuffle, null, tint = theme.textPrimary) },
                                                onClick = { menuOpen = false; onPlayShuffleMix(groupTitle, selectedGroupTracks) }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(if (isPinned) "Открепить" else "Закрепить", color = theme.textPrimary) },
                                            leadingIcon = { Icon(Icons.Rounded.PushPin, null, tint = theme.textPrimary) },
                                            onClick = {
                                                menuOpen = false
                                                when {
                                                    matchedAlbum -> onTogglePinAlbum(groupTitle)
                                                    matchedPlaylist != null -> onTogglePinPlaylist(matchedPlaylist)
                                                    matchedFolder != null -> onTogglePinFolder(matchedFolder)
                                                }
                                            }
                                        )
                                        if (matchedFolder != null) {
                                            DropdownMenuItem(
                                                text = { Text("В плейлист", color = theme.textPrimary) },
                                                leadingIcon = { Icon(Icons.Rounded.PlaylistAdd, null, tint = theme.textPrimary) },
                                                onClick = { menuOpen = false; folderDialogTarget = matchedFolder }
                                            )
                                        }
                                    }
                                }
                            }
                        } else null
                    )
                }
                subPage != LibrarySubPage.NONE -> {
                    when (subPage) {
                        LibrarySubPage.PLAYLISTS -> PlaylistsPage(
                            state = state,
                            hazeState = hazeState,
                            bottomPadding = bottomPadding,
                            onBack = { onOpenSubPage(LibrarySubPage.NONE) },
                            onCreateClick = { showCreatePlaylistDialog = true },
                            onOpenGroup = openGroup,
                            onTogglePinPlaylist = onTogglePinPlaylist,
                            onDeletePlaylist = onDeletePlaylist
                        )
                        LibrarySubPage.ARTISTS -> GroupListPage(
                            title = "Артисты",
                            groups = state.artists,
                            bottomPadding = bottomPadding,
                            onBack = { onOpenSubPage(LibrarySubPage.NONE) },
                            onOpenGroup = openGroup
                        )
                        LibrarySubPage.ALBUMS -> AlbumsGridPage(
                            albums = state.albums,
                            pinnedItems = state.pinnedItems,
                            bottomPadding = bottomPadding,
                            onBack = { onOpenSubPage(LibrarySubPage.NONE) },
                            onOpenAlbum = openGroup,
                            onTogglePinAlbum = onTogglePinAlbum
                        )
                        LibrarySubPage.SONGS -> TrackListPage(
                            title = "Песни",
                            subtitle = "${state.allTracks.size} треков",
                            tracks = state.allTracks,
                            currentId = state.currentTrack?.id,
                            favoriteIds = state.favoriteIds,
                            bottomPadding = bottomPadding,
                            onBack = { onOpenSubPage(LibrarySubPage.NONE) },
                            onTrackClick = { onPlayFromList(it, state.allTracks, "Все треки") },
                            onToggleFavorite = onToggleFavorite
                        )
                        LibrarySubPage.EXPLORER -> ExplorerPage(
                            folders = state.folders,
                            pinnedItems = state.pinnedItems,
                            bottomPadding = bottomPadding,
                            onBack = { onOpenSubPage(LibrarySubPage.NONE) },
                            onOpenFolder = { f -> openGroup(f.name, f.tracks) },
                            onTogglePinFolder = onTogglePinFolder,
                            onAddToPlaylist = { folderDialogTarget = it }
                        )
                        LibrarySubPage.SETTINGS -> SettingsPage(
                            settings = state.settings,
                            bottomPadding = bottomPadding,
                            onBack = { onOpenSubPage(LibrarySubPage.NONE) },
                            onUpdateSettings = onUpdateSettings
                        )
                        LibrarySubPage.NONE -> Unit
                    }
                }
                else -> {
                    when (tab) {
                        AppTab.HOME -> HomeTabPage(
                            state = state,
                            hazeState = hazeState,
                            bottomPadding = bottomPadding,
                            onOpenMenu = { topMenuExpanded = true },
                            onPlayShuffleMix = onPlayShuffleMix,
                            onOpenGroup = openGroup,
                            onPlayTrack = { track, list, title -> onPlayFromList(track, list, title) },
                            onOpenQueue = { onTabSelect(AppTab.QUEUE) }
                        )
                        AppTab.QUEUE -> QueueTabPage(
                            state = state,
                            hazeState = hazeState,
                            bottomPadding = bottomPadding,
                            onOpenMenu = { topMenuExpanded = true },
                            onTrackClick = { onPlayFromList(it, state.queueTracks, state.queueTitle) },
                            onToggleFavorite = onToggleFavorite
                        )
                        AppTab.LIBRARY -> LibraryTabPage(
                            state = state,
                            hazeState = hazeState,
                            bottomPadding = bottomPadding,
                            onOpenMenu = { topMenuExpanded = true },
                            onOpenPinSheet = { showPinSheet = true },
                            onRemovePinned = onRemovePinned,
                            onTogglePinAlbum = onTogglePinAlbum,
                            onOpenSubPage = onOpenSubPage,
                            onOpenGroup = openGroup
                        )
                        AppTab.SEARCH -> SearchTabPage(
                            state = state,
                            hazeState = hazeState,
                            bottomPadding = bottomPadding,
                            onOpenMenu = { topMenuExpanded = true },
                            onSearchChange = onSearchChange,
                            onTrackClick = { onPlayFromList(it, state.allTracks, "Поиск") },
                            onToggleFavorite = onToggleFavorite,
                            onOpenGroup = openGroup,
                            onOpenSubPage = { page ->
                                onTabSelect(AppTab.LIBRARY)
                                onOpenSubPage(page)
                            }
                        )
                    }
                }
            }
        }

        // Top-right dropdown menu
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 56.dp, end = 16.dp)
        ) {
            DropdownMenu(
                expanded = topMenuExpanded,
                onDismissRequest = { topMenuExpanded = false },
                containerColor = if (theme.isDark) Color(0xFF222226) else Color.White,
                shape = RoundedCornerShape(22.dp)
            ) {
                TopMenuItem(Icons.Rounded.Settings, "Настройки", theme.textPrimary) {
                    topMenuExpanded = false
                    selectedGroupTitle = null
                    onOpenSubPage(LibrarySubPage.SETTINGS)
                }
                TopMenuItem(Icons.Rounded.FolderOpen, "Папки (Проводник)", theme.textPrimary) {
                    topMenuExpanded = false
                    selectedGroupTitle = null
                    onOpenSubPage(LibrarySubPage.EXPLORER)
                }
                TopMenuItem(Icons.Rounded.PushPin, "Закрепить в библиотеке", theme.textPrimary) {
                    topMenuExpanded = false
                    showPinSheet = true
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    color = theme.textSecondary.copy(alpha = 0.16f)
                )
                TopMenuItem(Icons.Rounded.Refresh, "Обновить медиатеку", theme.textPrimary) {
                    topMenuExpanded = false
                    onRefreshLibrary()
                }
            }
        }

        // Bottom floating Apple Music stack: mini-player + single 4-tab capsule
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.currentTrack?.let { current ->
                var dragX by remember { mutableFloatStateOf(0f) }
                var verticalActive by remember { mutableStateOf(false) }

                LiquidGlassSurface(
                    hazeState = hazeState,
                    shape = RoundedCornerShape(30.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .pointerInput(current.id, state.settings.swipeGestures) {
                            val velocityTracker = VelocityTracker()
                            detectDragGestures(
                                onDragStart = {
                                    velocityTracker.resetTracking()
                                    verticalActive = false
                                    dragX = 0f
                                },
                                onDragEnd = {
                                    val velY = velocityTracker.calculateVelocity().y
                                    if (verticalActive) onMiniPlayerDragEnd(velY)
                                    else if (state.settings.swipeGestures && abs(dragX) > 75f) {
                                        if (dragX < 0f) onNextClick() else onPrevClick()
                                    }
                                    dragX = 0f
                                    verticalActive = false
                                },
                                onDragCancel = {
                                    if (verticalActive) onMiniPlayerDragEnd(0f)
                                    dragX = 0f
                                    verticalActive = false
                                },
                                onDrag = { change, amount ->
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    if (!verticalActive && amount.y < -2f && abs(amount.y) > abs(amount.x) * 0.7f) {
                                        verticalActive = true
                                    }
                                    if (verticalActive) {
                                        change.consume()
                                        onMiniPlayerDragDelta(amount.y)
                                    } else {
                                        dragX += amount.x
                                    }
                                }
                            )
                        }
                        .bounceClick(1.02f, onMiniPlayerClick)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(start = 10.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Record anchor ONLY when collapsed & hide IMMEDIATELY during expansion (no duplicate cover!)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .onGloballyPositioned { coords ->
                                    if (expandProgress.value < 0.005f) {
                                        miniArtAnchor.rect = coords.boundsInRoot()
                                    }
                                }
                                .graphicsLayer {
                                    alpha = if (expandProgress.value > 0.001f) 0f else 1f
                                }
                                .clip(RoundedCornerShape(10.dp))
                                .background(theme.cardFallback),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.MusicNote, null, tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                            AsyncImage(
                                model = current.albumArtUri,
                                contentDescription = current.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(Modifier.width(10.dp))

                        Column(Modifier.weight(1f)) {
                            Text(
                                current.title,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = theme.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                current.artist,
                                fontSize = 12.sp,
                                color = theme.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(onClick = onPlayPauseClick, modifier = Modifier.size(40.dp)) {
                            Icon(
                                if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                null,
                                tint = theme.textPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        IconButton(onClick = onNextClick, modifier = Modifier.size(40.dp)) {
                            Icon(
                                Icons.Rounded.FastForward,
                                null,
                                tint = theme.textPrimary,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }
                }
            }

            AppleTabBar(
                hazeState = hazeState,
                activeTab = state.activeTab,
                onSelectTab = { tab ->
                    selectedGroupTitle = null
                    onTabSelect(tab)
                }
            )
        }
    }

    if (showPinSheet) {
        PinItemsDialog(
            state = state,
            onDismiss = { showPinSheet = false },
            onToggleAlbum = onTogglePinAlbum,
            onToggleFolder = onTogglePinFolder
        )
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            folders = state.folders,
            onDismiss = { showCreatePlaylistDialog = false },
            onCreateEmpty = { name ->
                onCreatePlaylist(name)
                showCreatePlaylistDialog = false
            },
            onCreateFromFolder = { name, folder ->
                onAddFolderToPlaylist(name, folder.tracks)
                showCreatePlaylistDialog = false
            }
        )
    }

    folderDialogTarget?.let { folder ->
        var newName by remember { mutableStateOf(folder.name) }
        AlertDialog(
            onDismissRequest = { folderDialogTarget = null },
            containerColor = if (theme.isDark) Color(0xFF1C1C1E) else Color.White,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Добавить папку в плейлист", color = theme.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Папка «${folder.name}» (${folder.tracks.size} треков)", color = theme.textSecondary)
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Название плейлиста") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp)
                    )
                    state.playlists.forEach { pl ->
                        TextButton(onClick = { onAddFolderToPlaylist(pl.name, folder.tracks); folderDialogTarget = null }) {
                            Text("Добавить в «${pl.name}»", color = theme.accent)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = theme.accent),
                    onClick = { onAddFolderToPlaylist(newName, folder.tracks); folderDialogTarget = null }
                ) { Text("Сохранить", color = theme.onAccent) }
            },
            dismissButton = {
                TextButton(onClick = { folderDialogTarget = null }) { Text("Отмена", color = theme.textSecondary) }
            }
        )
    }
}

@Composable
private fun AppleTabBar(
    hazeState: HazeState,
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    val theme = LocalAquaColors.current
    val scope = rememberCoroutineScope()
    val tabs = remember {
        listOf(
            Triple(AppTab.HOME, "Главная", Icons.Rounded.Home),
            Triple(AppTab.QUEUE, "Очередь", Icons.AutoMirrored.Rounded.QueueMusic),
            Triple(AppTab.LIBRARY, "Библиотека", Icons.Rounded.LibraryMusic),
            Triple(AppTab.SEARCH, "Поиск", Icons.Rounded.Search)
        )
    }
    val activeIdx = tabs.indexOfFirst { it.first == activeTab }.coerceAtLeast(0).toFloat()
    val dropletPos = remember { Animatable(activeIdx) }
    var barWidthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(activeIdx) {
        if (!isDragging) {
            dropletPos.animateTo(
                activeIdx,
                spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
            )
        }
    }

    LiquidGlassSurface(
        hazeState = hazeState,
        shape = RoundedCornerShape(32.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                val vt = VelocityTracker()
                detectHorizontalDragGestures(
                    onDragStart = { isDragging = true; vt.resetTracking() },
                    onDragEnd = {
                        isDragging = false
                        val vx = vt.calculateVelocity().x
                        val base = dropletPos.value
                        val snapped = when {
                            vx > 450f -> (base + 0.45f).roundToInt()
                            vx < -450f -> (base - 0.45f).roundToInt()
                            else -> base.roundToInt()
                        }.coerceIn(0, tabs.lastIndex)
                        scope.launch {
                            dropletPos.animateTo(snapped.toFloat(), spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium))
                        }
                        onSelectTab(tabs[snapped].first)
                    },
                    onDragCancel = { isDragging = false },
                    onHorizontalDrag = { change, delta ->
                        vt.addPosition(change.uptimeMillis, change.position)
                        val slotW = (barWidthPx / tabs.size).coerceAtLeast(1f)
                        scope.launch {
                            dropletPos.snapTo((dropletPos.value + delta / slotW).coerceIn(0f, tabs.lastIndex.toFloat()))
                        }
                    }
                )
            }
    ) {
        Box(Modifier.fillMaxSize().padding(4.dp)) {
            val innerW = (barWidthPx - 8f).coerceAtLeast(1f)
            val slotW = innerW / tabs.size
            val dropletFill = when {
                theme.isM3 -> theme.accentContainer
                theme.isDark -> Color.White.copy(alpha = 0.14f)
                else -> Color.Black.copy(alpha = 0.08f)
            }
            val stretch by animateFloatAsState(if (isDragging) 1.06f else 1f, spring(), label = "tabStretch")

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(1f / tabs.size)
                    .offset { IntOffset((dropletPos.value * slotW).roundToInt(), 0) }
                    .graphicsLayer { scaleX = stretch; scaleY = if (isDragging) 1.02f else 1f }
                    .clip(RoundedCornerShape(26.dp))
                    .background(dropletFill)
            )

            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEach { (tab, label, icon) ->
                    val selected = tab == activeTab
                    val iconTint = when {
                        selected && theme.isM3 -> theme.onAccentContainer
                        selected -> theme.accent
                        else -> theme.textPrimary.copy(alpha = 0.60f)
                    }
                    val labelTint = iconTint.copy(alpha = if (selected) 0.90f else 0.50f)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(26.dp))
                            .bounceClick(1.06f) { onSelectTab(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(27.dp))
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = label,
                            fontSize = 8.5.sp,
                            lineHeight = 9.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = labelTint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBarHeader(
    title: String,
    hazeState: HazeState,
    onOpenMenu: () -> Unit,
    extraActionIcon: ImageVector? = null,
    onExtraAction: (() -> Unit)? = null
) {
    val theme = LocalAquaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = theme.textPrimary,
            letterSpacing = (-0.8).sp
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (extraActionIcon != null && onExtraAction != null) {
                LiquidGlassSurface(
                    hazeState = hazeState,
                    shape = CircleShape,
                    modifier = Modifier.size(38.dp).bounceClick(1.08f, onExtraAction)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(extraActionIcon, null, tint = theme.textPrimary, modifier = Modifier.size(20.dp))
                    }
                }
            }
            LiquidGlassSurface(
                hazeState = hazeState,
                shape = CircleShape,
                modifier = Modifier.size(38.dp).bounceClick(1.08f, onOpenMenu)
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.MoreVert, null, tint = theme.textPrimary, modifier = Modifier.size(21.dp))
                }
            }
        }
    }
}

@Composable
private fun TopMenuItem(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    DropdownMenuItem(
        leadingIcon = { Icon(icon, null, tint = color, modifier = Modifier.size(20.dp)) },
        text = { Text(label, color = color, fontWeight = FontWeight.Medium) },
        onClick = onClick
    )
}

@Composable
private fun HomeTabPage(
    state: PlayerUiState,
    hazeState: HazeState,
    bottomPadding: Dp,
    onOpenMenu: () -> Unit,
    onPlayShuffleMix: (String, List<Track>) -> Unit,
    onOpenGroup: (String, List<Track>) -> Unit,
    onPlayTrack: (Track, List<Track>, String) -> Unit,
    onOpenQueue: () -> Unit
) {
    val theme = LocalAquaColors.current
    val favTracks = remember(state.allTracks, state.favoriteIds) {
        state.allTracks.filter { it.id in state.favoriteIds }
    }
    val recentTracks = remember(state.recentTrackIds, state.allTracks) {
        val byId = state.allTracks.associateBy { it.id }
        state.recentTrackIds.mapNotNull { byId[it] }
    }
    val albumEntries = remember(state.albums) { state.albums.entries.toList() }
    val artistSample = remember(state.allTracks) {
        state.allTracks.map { it.artist }.distinct().take(4).joinToString(", ")
    }

    // Fresh radial-ramp & edgy gradient palettes generated every app launch
    val heroPalettes = remember(state.homeGradientSeed) {
        val rng = Random(state.homeGradientSeed)
        val presets = listOf(
            listOf(Color(0xFFFFD600), Color(0xFFFF5E00), Color(0xFFD90429)),
            listOf(Color(0xFF00F5D4), Color(0xFF00BBF9), Color(0xFF7B2CBF)),
            listOf(Color(0xFFFF4D8D), Color(0xFFC850C0), Color(0xFF3A0CA3)),
            listOf(Color(0xFF00E676), Color(0xFF00B0FF), Color(0xFF1A237E)),
            listOf(Color(0xFFFF9A8B), Color(0xFFFF6A88), Color(0xFF8E2DE2)),
            listOf(Color(0xFFFA709A), Color(0xFFFEE140), Color(0xFFFF3D00)),
            listOf(Color(0xFF38F9D7), Color(0xFF43E97B), Color(0xFF0F2027)),
            listOf(Color(0xFF8E2DE2), Color(0xFF4A00E0), Color(0xFF00D2FF))
        ).shuffled(rng)
        presets.take(3)
    }
    val heroStyles = remember(state.homeGradientSeed) {
        val rng = Random(state.homeGradientSeed + 7)
        List(3) { rng.nextBoolean() } // true = radial ramp (hemispherical), false = edgy mesh
    }

    val infinite = rememberInfiniteTransition(label = "heroShimmer")
    val shift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Reverse),
        label = "gradientShift"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item { TopBarHeader("Главная", hazeState, onOpenMenu) }

        item {
            Text(
                "Подборка для вас",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = theme.textPrimary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    HeroMeshCard(
                        title = "Включай!",
                        eyebrow = "Сделано для вас",
                        subtitle = artistSample.ifBlank { "Случайный микс из медиатеки" },
                        colors = heroPalettes[0],
                        isRadialRamp = heroStyles[0],
                        shift = shift,
                        onClick = { onPlayShuffleMix("Включай!", state.allTracks) }
                    )
                }
                item {
                    HeroFavoritesCard(count = favTracks.size) { onOpenGroup("Избранное", favTracks) }
                }
                item {
                    HeroMeshCard(
                        title = "Поток дня",
                        eyebrow = "Перемешанный микс",
                        subtitle = "${state.allTracks.size} треков • Без повторов",
                        colors = heroPalettes[1],
                        isRadialRamp = heroStyles[1],
                        shift = 1f - shift,
                        onClick = { onPlayShuffleMix("Поток дня", state.allTracks) }
                    )
                }
                item {
                    HeroMeshCard(
                        title = "Ночной звук",
                        eyebrow = "Специальный микс",
                        subtitle = if (albumEntries.isNotEmpty()) "${albumEntries.size} альбомов" else "Ваши треки",
                        colors = heroPalettes[2],
                        isRadialRamp = heroStyles[2],
                        shift = shift,
                        onClick = { onPlayShuffleMix("Ночной звук", state.allTracks) }
                    )
                }
            }
        }

        if (recentTracks.isNotEmpty()) {
            item {
                SectionChevronHeader("Недавно играли", onClick = onOpenQueue)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentTracks, key = { "rec_${it.id}" }) { track ->
                        SquareMediaCard(track.title, track.artist, track.albumArtUri) {
                            onPlayTrack(track, recentTracks, "Недавно играли")
                        }
                    }
                }
            }
        }

        if (albumEntries.isNotEmpty()) {
            item {
                SectionChevronHeader("Ваши альбомы", onClick = null)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(albumEntries.take(12), key = { "home_alb_${it.key}" }) { (album, tracks) ->
                        SquareMediaCard(album, tracks.firstOrNull()?.artist.orEmpty(), tracks.firstOrNull()?.albumArtUri) {
                            onOpenGroup(album, tracks)
                        }
                    }
                }
            }
        }

        if (state.artists.isNotEmpty()) {
            item {
                SectionChevronHeader("Артисты", onClick = null)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(state.artists.entries.take(12).toList(), key = { "home_art_${it.key}" }) { (artist, tracks) ->
                        Column(
                            modifier = Modifier.width(102.dp).bounceClick(1.04f) { onOpenGroup(artist, tracks) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.size(94.dp).clip(CircleShape).background(theme.cardFallback),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Person, null, tint = theme.textSecondary, modifier = Modifier.size(34.dp))
                                AsyncImage(
                                    model = tracks.firstOrNull()?.albumArtUri,
                                    contentDescription = artist,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(artist, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMeshCard(
    title: String,
    eyebrow: String,
    subtitle: String,
    colors: List<Color>,
    isRadialRamp: Boolean,
    shift: Float,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(218.dp)
            .height(276.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.last())
            .bounceClick(1.03f, onClick)
    ) {
        if (isRadialRamp) {
            // Hemispherical curved radial ramp
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(colors[0], colors[1], colors[2]),
                            center = Offset(x = 120f + 320f * shift, y = 140f + 220f * (1f - shift)),
                            radius = 680f
                        )
                    )
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(colors[1].copy(alpha = 0.72f), Color.Transparent),
                            center = Offset(x = 520f - 280f * shift, y = 660f - 240f * shift),
                            radius = 520f
                        )
                    )
            )
        } else {
            // Edgy sharp diagonal mesh
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            0.0f to colors[0],
                            0.44f + 0.14f * shift to colors[1],
                            0.48f + 0.14f * shift to colors[2],
                            1.0f to colors[0].copy(alpha = 0.85f),
                            start = Offset(0f, 0f),
                            end = Offset(620f, 780f)
                        )
                    )
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(x = 460f * shift + 60f, y = 180f),
                            radius = 380f
                        )
                    )
            )
        }

        Box(Modifier.fillMaxSize().padding(16.dp)) {
            Text(
                "aqualunatic",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.88f),
                modifier = Modifier.align(Alignment.TopEnd)
            )
            Text(
                title,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = (-0.5).sp,
                modifier = Modifier.align(Alignment.Center)
            )
            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(eyebrow, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.82f))
                Text(subtitle, fontSize = 13.sp, color = Color.White.copy(alpha = 0.94f), maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 17.sp)
            }
        }
    }
}

@Composable
private fun HeroFavoritesCard(count: Int, onClick: () -> Unit) {
    val theme = LocalAquaColors.current
    Column(
        modifier = Modifier
            .width(218.dp)
            .height(276.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (theme.isDark) Color(0xFF2C2C30) else Color(0xFFE5E5EA))
            .bounceClick(1.03f, onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFFF5F5F7)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Star, null, tint = AppleRed, modifier = Modifier.size(90.dp))
        }
        Spacer(Modifier.height(12.dp))
        Column {
            Text("Ваша коллекция", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = theme.textSecondary)
            Text("Избранное • $count", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = theme.textPrimary)
        }
    }
}

@Composable
private fun SectionChevronHeader(title: String, onClick: (() -> Unit)?) {
    val theme = LocalAquaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = theme.textPrimary)
        if (onClick != null) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.ChevronRight, null, tint = theme.textSecondary, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun SquareMediaCard(title: String, subtitle: String, artUri: android.net.Uri?, onClick: () -> Unit) {
    val theme = LocalAquaColors.current
    Column(modifier = Modifier.width(142.dp).bounceClick(1.04f, onClick)) {
        Box(
            modifier = Modifier.size(142.dp).clip(RoundedCornerShape(18.dp)).background(theme.cardFallback),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Album, null, tint = theme.textSecondary, modifier = Modifier.size(40.dp))
            AsyncImage(model = artUri, contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(6.dp))
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, fontSize = 12.sp, color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryTabPage(
    state: PlayerUiState,
    hazeState: HazeState,
    bottomPadding: Dp,
    onOpenMenu: () -> Unit,
    onOpenPinSheet: () -> Unit,
    onRemovePinned: (PinnedItem) -> Unit,
    onTogglePinAlbum: (String) -> Unit,
    onOpenSubPage: (LibrarySubPage) -> Unit,
    onOpenGroup: (String, List<Track>) -> Unit
) {
    val theme = LocalAquaColors.current
    val dividerColor = if (theme.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)
    val favTracks = remember(state.allTracks, state.favoriteIds) { state.allTracks.filter { it.id in state.favoriteIds } }
    val albumEntries = remember(state.albums) { state.albums.entries.toList() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item {
            TopBarHeader(
                title = "Библиотека",
                hazeState = hazeState,
                onOpenMenu = onOpenMenu,
                extraActionIcon = Icons.Rounded.PushPin,
                onExtraAction = onOpenPinSheet
            )
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier.width(116.dp).bounceClick(1.04f) { onOpenGroup("Избранное", favTracks) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.size(116.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFFF5F5F7)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Star, null, tint = AppleRed, modifier = Modifier.size(56.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Избранное", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                items(state.pinnedItems, key = { "${it.type}_${it.key}" }) { pin ->
                    val tracks = when (pin.type) {
                        "ALBUM" -> state.albums[pin.key].orEmpty()
                        "PLAYLIST" -> state.playlists.find { it.id == pin.key }?.trackIds?.mapNotNull { id -> state.allTracks.find { it.id == id } }.orEmpty()
                        else -> state.folders.find { it.path == pin.key }?.tracks.orEmpty()
                    }
                    val art = tracks.firstOrNull()?.albumArtUri
                    var pinMenuOpen by remember { mutableStateOf(false) }
                    Box {
                    Column(
                        modifier = Modifier
                            .width(116.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .combinedClickable(
                                onClick = { onOpenGroup(pin.title, tracks) },
                                onLongClick = { pinMenuOpen = true }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.size(116.dp).clip(RoundedCornerShape(18.dp)).background(theme.cardFallback),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(if (pin.type == "FOLDER") Icons.Rounded.Folder else Icons.Rounded.Album, null, tint = theme.textSecondary, modifier = Modifier.size(44.dp))
                            if (art != null) {
                                AsyncImage(model = art, contentDescription = pin.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PushPin, null, tint = Color.White, modifier = Modifier.size(12.dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(pin.title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    DropdownMenu(
                        expanded = pinMenuOpen,
                        onDismissRequest = { pinMenuOpen = false },
                        containerColor = if (theme.isDark) Color(0xFF222226) else Color.White,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Открыть", color = theme.textPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = theme.textPrimary) },
                            onClick = { pinMenuOpen = false; onOpenGroup(pin.title, tracks) }
                        )
                        DropdownMenuItem(
                            text = { Text("Открепить", color = theme.textPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.PushPin, null, tint = theme.textPrimary) },
                            onClick = { pinMenuOpen = false; onRemovePinned(pin) }
                        )
                    }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxWidth()) {
                LibraryCategoryRow(Icons.AutoMirrored.Rounded.QueueMusic, "Плейлисты") { onOpenSubPage(LibrarySubPage.PLAYLISTS) }
                HorizontalDivider(Modifier.padding(start = 62.dp, end = 20.dp), color = dividerColor)
                LibraryCategoryRow(Icons.Rounded.Person, "Артисты") { onOpenSubPage(LibrarySubPage.ARTISTS) }
                HorizontalDivider(Modifier.padding(start = 62.dp, end = 20.dp), color = dividerColor)
                LibraryCategoryRow(Icons.Rounded.Album, "Альбомы") { onOpenSubPage(LibrarySubPage.ALBUMS) }
                HorizontalDivider(Modifier.padding(start = 62.dp, end = 20.dp), color = dividerColor)
                LibraryCategoryRow(Icons.Rounded.MusicNote, "Песни") { onOpenSubPage(LibrarySubPage.SONGS) }
                HorizontalDivider(Modifier.padding(start = 62.dp, end = 20.dp), color = dividerColor)
                LibraryCategoryRow(Icons.Rounded.FolderOpen, "Папки") { onOpenSubPage(LibrarySubPage.EXPLORER) }
                HorizontalDivider(Modifier.padding(start = 62.dp, end = 20.dp), color = dividerColor)
            }
        }

        if (albumEntries.isNotEmpty()) {
            item {
                Text(
                    "Недавно добавленные",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textPrimary,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp)
                )
            }
            items(albumEntries.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    pair.forEach { (album, tracks) ->
                        var albumMenu by remember { mutableStateOf(false) }
                        val isPinned = state.pinnedItems.any { it.type == "ALBUM" && it.key == album }
                        Box(modifier = Modifier.weight(1f)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { onOpenGroup(album, tracks) },
                                        onLongClick = { albumMenu = true }
                                    )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(if (theme.isM3) 22.dp else 18.dp))
                                        .background(theme.cardFallback)
                                        .border(theme.borderWidth, theme.hairlineBorder, RoundedCornerShape(if (theme.isM3) 22.dp else 18.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Album, null, tint = theme.textSecondary, modifier = Modifier.size(44.dp))
                                    AsyncImage(
                                        model = tracks.firstOrNull()?.albumArtUri,
                                        contentDescription = album,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(album, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(tracks.firstOrNull()?.artist.orEmpty(), fontSize = 12.sp, color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            DropdownMenu(
                                expanded = albumMenu,
                                onDismissRequest = { albumMenu = false },
                                containerColor = if (theme.isDark) Color(0xFF222226) else Color.White,
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Открыть", color = theme.textPrimary) },
                                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = theme.textPrimary) },
                                    onClick = { albumMenu = false; onOpenGroup(album, tracks) }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isPinned) "Открепить" else "Закрепить", color = theme.textPrimary) },
                                    leadingIcon = { Icon(Icons.Rounded.PushPin, null, tint = theme.textPrimary) },
                                    onClick = { albumMenu = false; onTogglePinAlbum(album) }
                                )
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun LibraryCategoryRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    val theme = LocalAquaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = theme.textPrimary, modifier = Modifier.size(25.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.Normal, color = theme.textPrimary, modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.ChevronRight, null, tint = theme.textSecondary.copy(alpha = 0.6f), modifier = Modifier.size(21.dp))
    }
}

@Composable
private fun PinItemsDialog(
    state: PlayerUiState,
    onDismiss: () -> Unit,
    onToggleAlbum: (String) -> Unit,
    onToggleFolder: (FolderInfo) -> Unit
) {
    val theme = LocalAquaColors.current
    val albums = remember(state.albums) { state.albums.keys.toList() }
    var tab by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (theme.isDark) Color(0xFF1C1C1E) else Color.White,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Закрепить в библиотеке", color = theme.textPrimary, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Альбомы", "Папки").forEachIndexed { i, title ->
                        val active = tab == i
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (active) theme.accent else theme.textSecondary.copy(0.14f))
                                .clickable { tab = i }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (active) theme.onAccent else theme.textPrimary)
                        }
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (tab == 0) {
                        items(albums) { album ->
                            val pinned = state.pinnedItems.any { it.type == "ALBUM" && it.key == album }
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onToggleAlbum(album) }.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Album, null, tint = theme.textSecondary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(album, color = theme.textPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Icon(if (pinned) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, tint = if (pinned) theme.accent else theme.textSecondary)
                            }
                        }
                    } else {
                        items(state.folders, key = { it.path }) { folder ->
                            val pinned = state.pinnedItems.any { it.type == "FOLDER" && it.key == folder.path }
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onToggleFolder(folder) }.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Folder, null, tint = theme.textSecondary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(folder.name, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${folder.tracks.size} треков", color = theme.textSecondary, fontSize = 11.sp)
                                }
                                Icon(if (pinned) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, tint = if (pinned) theme.accent else theme.textSecondary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Готово", color = theme.textPrimary, fontWeight = FontWeight.SemiBold) }
        }
    )
}

@Composable
private fun CreatePlaylistDialog(
    folders: List<FolderInfo>,
    onDismiss: () -> Unit,
    onCreateEmpty: (String) -> Unit,
    onCreateFromFolder: (String, FolderInfo) -> Unit
) {
    val theme = LocalAquaColors.current
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (theme.isDark) Color(0xFF1C1C1E) else Color.White,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Новый плейлист", color = theme.textPrimary, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название плейлиста") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (folders.isNotEmpty()) {
                    Text("Или добавить папку целиком:", fontSize = 12.sp, color = theme.textSecondary, fontWeight = FontWeight.Medium)
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(folders, key = { it.path }) { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        val plName = name.trim().ifBlank { folder.name }
                                        onCreateFromFolder(plName, folder)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Folder, null, tint = theme.accent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(folder.name, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${folder.tracks.size} треков", color = theme.textSecondary, fontSize = 11.sp)
                                }
                                Icon(Icons.Rounded.Add, null, tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent),
                onClick = { onCreateEmpty(name) }
            ) { Text("Создать", color = theme.onAccent) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = theme.textSecondary) }
        }
    )
}

@Composable
private fun QueueTabPage(
    state: PlayerUiState,
    hazeState: HazeState,
    bottomPadding: Dp,
    onOpenMenu: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onToggleFavorite: (Long) -> Unit
) {
    val theme = LocalAquaColors.current
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomPadding)) {
        item {
            TopBarHeader("Очередь", hazeState, onOpenMenu)
            Text(
                "${state.queueTitle} • ${state.queueTracks.size} треков",
                fontSize = 14.sp,
                color = theme.textSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }
        if (state.queueTracks.isEmpty()) {
            item { Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { Text("Очередь пуста", color = theme.textSecondary) } }
        } else {
            items(state.queueTracks, key = { "q_${it.id}" }) { track ->
                TrackRowItem(track, state.currentTrack?.id == track.id, track.id in state.favoriteIds, { onTrackClick(track) }, { onToggleFavorite(track.id) })
            }
        }
    }
}

@Composable
private fun SearchTabPage(
    state: PlayerUiState,
    hazeState: HazeState,
    bottomPadding: Dp,
    onOpenMenu: () -> Unit,
    onSearchChange: (String) -> Unit,
    onTrackClick: (Track) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onOpenGroup: (String, List<Track>) -> Unit,
    onOpenSubPage: (LibrarySubPage) -> Unit
) {
    val theme = LocalAquaColors.current
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val q = state.searchQuery.trim()

    // Automatically open keyboard when entering Search tab
    LaunchedEffect(Unit) {
        delay(90)
        runCatching {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    val filteredTracks = remember(state.allTracks, q) {
        if (q.isEmpty()) emptyList()
        else state.allTracks.filter { it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true) }
    }
    val filteredAlbums = remember(state.albums, q) {
        if (q.isEmpty()) emptyList()
        else state.albums.entries.filter { it.key.contains(q, true) }.take(6)
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomPadding)) {
        item {
            TopBarHeader("Поиск", hazeState, onOpenMenu)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .height(46.dp)
                    .clip(CircleShape)
                    .background(if (theme.isDark) Color(0xFF1C1C1E) else Color.White)
                    .border(1.dp, if (theme.isDark) Color.White.copy(0.10f) else Color.Black.copy(0.08f), CircleShape)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Search, null, tint = theme.textSecondary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (state.searchQuery.isEmpty()) {
                            Text("Треки, артисты, альбомы...", color = theme.textSecondary, fontSize = 15.sp)
                        }
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = TextStyle(color = theme.textPrimary, fontSize = 15.sp),
                            cursorBrush = SolidColor(theme.accent),
                            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
                        )
                    }
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, null, tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        if (q.isEmpty()) {
            item {
                Text("Обзор", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = theme.textPrimary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BrowseTile("Артисты", Icons.Rounded.Person, Color(0xFF3A3A8C), Modifier.weight(1f)) { onOpenSubPage(LibrarySubPage.ARTISTS) }
                        BrowseTile("Альбомы", Icons.Rounded.Album, Color(0xFF7D2E5E), Modifier.weight(1f)) { onOpenSubPage(LibrarySubPage.ALBUMS) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BrowseTile("Плейлисты", Icons.AutoMirrored.Rounded.QueueMusic, Color(0xFF1F6E5C), Modifier.weight(1f)) { onOpenSubPage(LibrarySubPage.PLAYLISTS) }
                        BrowseTile("Папки", Icons.Rounded.FolderOpen, Color(0xFF8C5327), Modifier.weight(1f)) { onOpenSubPage(LibrarySubPage.EXPLORER) }
                    }
                }
            }
        } else {
            if (filteredAlbums.isNotEmpty()) {
                item {
                    Text("Альбомы", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = theme.textPrimary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filteredAlbums, key = { "s_alb_${it.key}" }) { (album, tracks) ->
                            SquareMediaCard(album, tracks.firstOrNull()?.artist.orEmpty(), tracks.firstOrNull()?.albumArtUri) { onOpenGroup(album, tracks) }
                        }
                    }
                }
            }
            if (filteredTracks.isNotEmpty()) {
                item {
                    Text("Треки", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = theme.textPrimary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                }
                items(filteredTracks, key = { "s_${it.id}" }) { track ->
                    TrackRowItem(track, state.currentTrack?.id == track.id, track.id in state.favoriteIds, { onTrackClick(track) }, { onToggleFavorite(track.id) })
                }
            } else if (filteredAlbums.isEmpty()) {
                item { Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { Text("Ничего не найдено", color = theme.textSecondary) } }
            }
        }
    }
}

@Composable
private fun BrowseTile(title: String, icon: ImageVector, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(90.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.72f))))
            .bounceClick(1.03f, onClick)
            .padding(14.dp)
    ) {
        Icon(icon, null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(42.dp).align(Alignment.TopEnd))
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.align(Alignment.BottomStart))
    }
}

@Composable
private fun TrackRowItem(track: Track, active: Boolean, fav: Boolean, onClick: () -> Unit, onToggleFavorite: () -> Unit) {
    val theme = LocalAquaColors.current
    Row(
        modifier = Modifier.fillMaxWidth().bounceClick(1.02f, onClick).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(theme.cardFallback), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.MusicNote, null, tint = theme.textSecondary)
            AsyncImage(model = track.albumArtUri, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (active) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(0.45f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.GraphicEq, null, tint = Color.White)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = if (active) theme.accent else theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${track.artist} • ${formatDuration(track.durationMs)}", fontSize = 12.sp, color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(if (fav) Icons.Rounded.Star else Icons.Rounded.StarBorder, null, tint = if (fav) AppleRed else theme.textSecondary.copy(0.45f), modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun BackHeader(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null, trailingAction: (@Composable () -> Unit)? = null) {
    val theme = LocalAquaColors.current
    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
        if (onBack != null || trailingAction != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (onBack != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clip(CircleShape).bounceClick(1.06f, onBack).padding(vertical = 4.dp, horizontal = 2.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowBackIosNew, null, tint = theme.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Назад", color = theme.accent, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                trailingAction?.invoke()
            }
            Spacer(Modifier.height(4.dp))
        }
        Text(title, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = theme.textPrimary, letterSpacing = (-0.6).sp)
        if (subtitle != null) Text(subtitle, fontSize = 14.sp, color = theme.textSecondary)
    }
}

@Composable
private fun TrackListPage(
    title: String,
    subtitle: String,
    tracks: List<Track>,
    currentId: Long?,
    favoriteIds: Set<Long>,
    bottomPadding: Dp,
    onBack: (() -> Unit)?,
    onTrackClick: (Track) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val theme = LocalAquaColors.current
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding)) {
        item { BackHeader(title, subtitle, onBack, trailingAction) }
        if (tracks.isEmpty()) {
            item { Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { Text("Треки не найдены", color = theme.textSecondary) } }
        } else {
            items(tracks, key = { it.id }) { track ->
                TrackRowItem(track, currentId == track.id, track.id in favoriteIds, { onTrackClick(track) }, { onToggleFavorite(track.id) })
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaylistsPage(
    state: PlayerUiState,
    hazeState: HazeState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onCreateClick: () -> Unit,
    onOpenGroup: (String, List<Track>) -> Unit,
    onTogglePinPlaylist: (Playlist) -> Unit,
    onDeletePlaylist: (String) -> Unit
) {
    val theme = LocalAquaColors.current
    val favTracks = remember(state.allTracks, state.favoriteIds) { state.allTracks.filter { it.id in state.favoriteIds } }
    var deleteTarget by remember { mutableStateOf<Playlist?>(null) }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clip(CircleShape).bounceClick(1.06f, onBack).padding(vertical = 2.dp)
                ) {
                    Icon(Icons.Rounded.ArrowBackIosNew, null, tint = theme.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Назад", color = theme.accent, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(4.dp))
                Text("Плейлисты", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = theme.textPrimary, letterSpacing = (-0.6).sp)
            }
            LiquidGlassSurface(
                hazeState = hazeState,
                shape = CircleShape,
                modifier = Modifier.size(38.dp).bounceClick(1.08f, onCreateClick)
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, "Создать плейлист", tint = theme.textPrimary, modifier = Modifier.size(22.dp))
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomPadding),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(Modifier.bounceClick(1.03f) { onOpenGroup("Избранное", favTracks) }) {
                    Box(
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(20.dp)).background(Color(0xFFF5F5F7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Star, null, tint = AppleRed, modifier = Modifier.size(64.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Избранное", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${favTracks.size} треков", fontSize = 12.sp, color = theme.textSecondary)
                }
            }

            items(state.playlists, key = { it.id }) { pl ->
                val tracks = remember(state.allTracks, pl.trackIds) { state.allTracks.filter { it.id in pl.trackIds } }
                val coverUris = remember(tracks) { tracks.mapNotNull { it.albumArtUri }.distinct().take(4) }
                val isPinned = state.pinnedItems.any { it.type == "PLAYLIST" && it.key == pl.id }
                var menuOpen by remember { mutableStateOf(false) }

                Box {
                    Column(
                        modifier = Modifier.combinedClickable(
                            onClick = { onOpenGroup(pl.name, tracks) },
                            onLongClick = { menuOpen = true }
                        )
                    ) {
                        PlaylistCollageCover(coverUris)
                        Spacer(Modifier.height(6.dp))
                        Text(pl.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${tracks.size} треков", fontSize = 12.sp, color = theme.textSecondary)
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = if (theme.isDark) Color(0xFF222226) else Color.White,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Открыть", color = theme.textPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = theme.textPrimary) },
                            onClick = { menuOpen = false; onOpenGroup(pl.name, tracks) }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isPinned) "Открепить" else "Закрепить", color = theme.textPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.PushPin, null, tint = theme.textPrimary) },
                            onClick = { menuOpen = false; onTogglePinPlaylist(pl) }
                        )
                        DropdownMenuItem(
                            text = { Text("Удалить", color = AppleRed) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = AppleRed) },
                            onClick = { menuOpen = false; deleteTarget = pl }
                        )
                    }
                }
            }
        }
    }

    deleteTarget?.let { pl ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = if (theme.isDark) Color(0xFF1C1C1E) else Color.White,
            shape = RoundedCornerShape(26.dp),
            title = { Text("Удалить «${pl.name}»?", color = theme.textPrimary) },
            confirmButton = {
                TextButton(onClick = { onDeletePlaylist(pl.id); deleteTarget = null }) {
                    Text("Удалить", color = AppleRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Отмена", color = theme.textSecondary) }
            }
        )
    }
}

@Composable
private fun PlaylistCollageCover(uris: List<android.net.Uri?>) {
    val theme = LocalAquaColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(theme.cardFallback),
        contentAlignment = Alignment.Center
    ) {
        when {
            uris.isEmpty() -> Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = theme.textSecondary, modifier = Modifier.size(48.dp))
            uris.size < 4 -> AsyncImage(model = uris.first(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else -> Column(Modifier.fillMaxSize()) {
                Row(Modifier.weight(1f)) {
                    AsyncImage(model = uris[0], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                    AsyncImage(model = uris[1], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                }
                Row(Modifier.weight(1f)) {
                    AsyncImage(model = uris[2], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                    AsyncImage(model = uris[3], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun GroupListPage(title: String, groups: Map<String, List<Track>>, bottomPadding: Dp, onBack: () -> Unit, onOpenGroup: (String, List<Track>) -> Unit) {
    val theme = LocalAquaColors.current
    val keys = groups.keys.toList()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding)) {
        item { BackHeader(title, onBack = onBack) }
        items(keys) { key ->
            val list = groups[key].orEmpty()
            Row(
                modifier = Modifier.fillMaxWidth().bounceClick(1.02f) { onOpenGroup(key, list) }.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(theme.cardFallback), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Person, null, tint = theme.accent)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(key, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = theme.textPrimary)
                    Text("${list.size} треков", fontSize = 13.sp, color = theme.textSecondary)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumsGridPage(
    albums: Map<String, List<Track>>,
    pinnedItems: List<PinnedItem>,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onOpenAlbum: (String, List<Track>) -> Unit,
    onTogglePinAlbum: (String) -> Unit
) {
    val theme = LocalAquaColors.current
    val entries = albums.entries.toList()
    Column(Modifier.fillMaxSize()) {
        BackHeader("Альбомы", onBack = onBack)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomPadding),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(entries) { (albumName, tracks) ->
                val isPinned = pinnedItems.any { it.type == "ALBUM" && it.key == albumName }
                var menuOpen by remember { mutableStateOf(false) }
                Box {
                    Column(
                        Modifier.combinedClickable(
                            onClick = { onOpenAlbum(albumName, tracks) },
                            onLongClick = { menuOpen = true }
                        )
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(if (theme.isM3) 24.dp else 20.dp))
                                .background(theme.cardFallback)
                                .border(theme.borderWidth, theme.hairlineBorder, RoundedCornerShape(if (theme.isM3) 24.dp else 20.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Album, null, tint = theme.textSecondary, modifier = Modifier.size(44.dp))
                            AsyncImage(model = tracks.firstOrNull()?.albumArtUri, contentDescription = albumName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(albumName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${tracks.size} треков", fontSize = 12.sp, color = theme.textSecondary)
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = if (theme.isDark) Color(0xFF222226) else Color.White,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Открыть", color = theme.textPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = theme.textPrimary) },
                            onClick = { menuOpen = false; onOpenAlbum(albumName, tracks) }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isPinned) "Открепить" else "Закрепить", color = theme.textPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.PushPin, null, tint = theme.textPrimary) },
                            onClick = { menuOpen = false; onTogglePinAlbum(albumName) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExplorerPage(
    folders: List<FolderInfo>,
    pinnedItems: List<PinnedItem>,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onOpenFolder: (FolderInfo) -> Unit,
    onTogglePinFolder: (FolderInfo) -> Unit,
    onAddToPlaylist: (FolderInfo) -> Unit
) {
    val theme = LocalAquaColors.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding)) {
        item { BackHeader("Папки", "Зажмите папку для закрепления или действий", onBack) }
        items(folders, key = { it.path }) { folder ->
            val isPinned = pinnedItems.any { it.type == "FOLDER" && it.key == folder.path }
            var menuOpen by remember { mutableStateOf(false) }
            Box {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .combinedClickable(
                            onClick = { onOpenFolder(folder) },
                            onLongClick = { menuOpen = true }
                        ),
                    shape = RoundedCornerShape(if (theme.isM3) 26.dp else 24.dp)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Folder, null, tint = theme.accent, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(folder.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = theme.textPrimary)
                            Text("${folder.tracks.size} треков • ${folder.path}", fontSize = 12.sp, color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (isPinned) {
                            Icon(Icons.Rounded.PushPin, null, tint = theme.textSecondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        IconButton(onClick = { onAddToPlaylist(folder) }) {
                            Icon(Icons.Rounded.PlaylistAdd, "В плейлист", tint = theme.accent)
                        }
                    }
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = if (theme.isDark) Color(0xFF222226) else Color.White,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    DropdownMenuItem(
                        text = { Text("Открыть", color = theme.textPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = theme.textPrimary) },
                        onClick = { menuOpen = false; onOpenFolder(folder) }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isPinned) "Открепить" else "Закрепить", color = theme.textPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.PushPin, null, tint = theme.textPrimary) },
                        onClick = { menuOpen = false; onTogglePinFolder(folder) }
                    )
                    DropdownMenuItem(
                        text = { Text("В плейлист", color = theme.textPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.PlaylistAdd, null, tint = theme.textPrimary) },
                        onClick = { menuOpen = false; onAddToPlaylist(folder) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsPage(
    settings: AppSettings,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val theme = LocalAquaColors.current
    val dividerColor = if (theme.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding)) {
        item { BackHeader("Настройки", onBack = onBack) }

        item {
            SettingsSectionHeader("ОФОРМЛЕНИЕ")
            GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(if (theme.isM3) 28.dp else 26.dp)) {
                Column(Modifier.fillMaxWidth()) {
                    AppleMenuRow(
                        icon = Icons.Rounded.Palette,
                        title = "Интерфейс",
                        options = UiStyle.entries.map { it to it.label },
                        selected = settings.uiStyle,
                        onSelect = { style -> onUpdateSettings { it.copy(uiStyle = style) } }
                    )
                    HorizontalDivider(Modifier.padding(start = 52.dp), color = dividerColor, thickness = theme.borderWidth)
                    AppleMenuRow(
                        icon = Icons.Rounded.Contrast,
                        title = "Тема",
                        options = listOf(true to "Тёмная", false to "Светлая"),
                        selected = settings.isDarkTheme,
                        onSelect = { dark -> onUpdateSettings { it.copy(isDarkTheme = dark) } }
                    )
                    HorizontalDivider(Modifier.padding(start = 52.dp), color = dividerColor)
                    AppleMenuRow(
                        icon = Icons.Rounded.BlurOn,
                        title = "Стиль поверхностей",
                        options = GlassStyleMode.entries.map { it to it.label },
                        selected = settings.glassMode,
                        onSelect = { mode -> onUpdateSettings { it.copy(glassMode = mode) } }
                    )
                    HorizontalDivider(Modifier.padding(start = 52.dp), color = dividerColor)
                    AppleMenuRow(
                        icon = Icons.Rounded.Opacity,
                        title = if (settings.glassMode == GlassStyleMode.BLUR) "Сила размытия" else "Прозрачность",
                        options = if (settings.glassMode == GlassStyleMode.BLUR) {
                            listOf(GlassIntensity.LOW to "Лёгкое", GlassIntensity.HIGH to "Сильное")
                        } else {
                            listOf(GlassIntensity.HIGH to "Прозрачный", GlassIntensity.LOW to "Плотнее")
                        },
                        selected = settings.glassIntensity,
                        onSelect = { intensity -> onUpdateSettings { it.copy(glassIntensity = intensity) } }
                    )
                    HorizontalDivider(Modifier.padding(start = 52.dp), color = dividerColor)
                    AppleMenuRow(
                        icon = Icons.Rounded.Album,
                        title = "Экран Now Playing",
                        options = NowPlayingStyle.entries.map { it to it.label },
                        selected = settings.nowPlayingStyle,
                        onSelect = { style -> onUpdateSettings { it.copy(nowPlayingStyle = style) } }
                    )
                }
            }

            SettingsSectionHeader("ЗВУК И КАЧЕСТВО")
            GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(26.dp)) {
                Column(Modifier.fillMaxWidth()) {
                    SettingsToggleRow(
                        icon = Icons.Rounded.GraphicEq,
                        title = "Оригинальное качество (Lossless)",
                        subtitle = "Приоритет FLAC/WAV/ALAC и отключение DSP-обработки",
                        checked = settings.losslessPriority,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(losslessPriority = v) } }
                    )
                    HorizontalDivider(Modifier.padding(start = 52.dp), color = dividerColor)
                    SettingsToggleRow(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        title = "Бесшовное воспроизведение",
                        subtitle = "Переход между треками альбома без пауз",
                        checked = settings.gaplessPlayback,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(gaplessPlayback = v) } }
                    )
                    HorizontalDivider(Modifier.padding(start = 52.dp), color = dividerColor)
                    SettingsToggleRow(
                        icon = Icons.Rounded.HighQuality,
                        title = "Бейдж формата",
                        subtitle = "Показывать Hi-Res / Lossless / MP3 под ползунком",
                        checked = settings.showFormatBadge,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showFormatBadge = v) } }
                    )
                }
            }

            SettingsSectionHeader("УПРАВЛЕНИЕ")
            GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(26.dp)) {
                Column(Modifier.fillMaxWidth()) {
                    SettingsToggleRow(
                        icon = Icons.Rounded.VolumeUp,
                        title = "Ползунок громкости",
                        subtitle = "Показывать регулятор громкости в Now Playing",
                        checked = settings.showVolumeSlider,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showVolumeSlider = v) } }
                    )
                    HorizontalDivider(Modifier.padding(start = 52.dp), color = dividerColor)
                    SettingsToggleRow(
                        icon = Icons.Rounded.Swipe,
                        title = "Жесты переключения",
                        subtitle = "Свайп влево/вправо по обложке и мини-плееру",
                        checked = settings.swipeGestures,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(swipeGestures = v) } }
                    )
                }
            }

            SettingsSectionHeader("О ПРИЛОЖЕНИИ")
            GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(26.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Aqualunatic", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = theme.textPrimary)
                        Text("Hi-Res & Lossless Audio Player", fontSize = 12.sp, color = theme.textSecondary)
                    }
                    Text("v1.0.0", fontSize = 13.sp, color = theme.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(text: String) {
    val theme = LocalAquaColors.current
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = theme.textSecondary,
        letterSpacing = 0.6.sp,
        modifier = Modifier.padding(start = 32.dp, end = 20.dp, top = 22.dp, bottom = 8.dp)
    )
}

@Composable
private fun <T> AppleMenuRow(icon: ImageVector, title: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    val theme = LocalAquaColors.current
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.find { it.first == selected }?.second.orEmpty()

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().bounceClick(1.02f) { expanded = true }.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(if (theme.isM3) 10.dp else 9.dp)).background(if (theme.isM3) theme.accentContainer else if (theme.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.07f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = theme.textPrimary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = theme.textPrimary, modifier = Modifier.weight(1f))
            Box {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(selectedLabel, fontSize = 14.sp, color = theme.textSecondary)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.UnfoldMore, null, tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    containerColor = if (theme.isDark) Color(0xFF2C2C2E) else Color.White,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    options.forEach { (value, label) ->
                        val isSelected = value == selected
                        DropdownMenuItem(
                            text = { Text(label, color = theme.textPrimary, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal) },
                            trailingIcon = if (isSelected) { { Icon(Icons.Rounded.Check, null, tint = theme.textPrimary, modifier = Modifier.size(18.dp)) } } else null,
                            onClick = { onSelect(value); expanded = false }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val theme = LocalAquaColors.current
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(28.dp).clip(RoundedCornerShape(if (theme.isM3) 10.dp else 8.dp)).background(if (theme.isM3) theme.accentContainer else if (theme.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.07f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = theme.textPrimary, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = theme.textPrimary)
            Text(subtitle, fontSize = 12.sp, color = theme.textSecondary, lineHeight = 16.sp)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = theme.onAccent,
                checkedTrackColor = theme.accent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = if (theme.isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.18f),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}
```
