package com.aqualunatic.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aqualunatic.player.model.FolderInfo
import com.aqualunatic.player.model.Track
import com.aqualunatic.player.ui.AppSettings
import com.aqualunatic.player.ui.AppTab
import com.aqualunatic.player.ui.GlassLevel
import com.aqualunatic.player.ui.LibrarySubPage
import com.aqualunatic.player.ui.NowPlayingStyle
import com.aqualunatic.player.ui.PinnedItem
import com.aqualunatic.player.ui.PlayerUiState
import com.aqualunatic.player.ui.components.GlassCard
import com.aqualunatic.player.ui.components.LiquidGlassSurface
import com.aqualunatic.player.ui.components.LocalAquaColors
import com.aqualunatic.player.ui.components.bounceClick
import com.aqualunatic.player.ui.components.formatDuration
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private val AppleRed = Color(0xFFFA2D48)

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
    onRemovePinned: (PinnedItem) -> Unit,
    onAddFolderToPlaylist: (String, List<Track>) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRefreshLibrary: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val theme = LocalAquaColors.current
    val scope = rememberCoroutineScope()
    var topMenuExpanded by remember { mutableStateOf(false) }
    var showPinSheet by remember { mutableStateOf(false) }
    var folderDialogTarget by remember { mutableStateOf<FolderInfo?>(null) }
    var selectedGroupTitle by remember { mutableStateOf<String?>(null) }
    var selectedGroupTracks by remember { mutableStateOf<List<Track>>(emptyList()) }

    val canGoBack = !isNowPlayingOpen && (
        topMenuExpanded ||
            showPinSheet ||
            selectedGroupTitle != null ||
            state.activeSubPage != LibrarySubPage.NONE ||
            state.activeTab != AppTab.HOME
        )
    BackHandler(enabled = canGoBack) {
        when {
            topMenuExpanded -> topMenuExpanded = false
            showPinSheet -> showPinSheet = false
            selectedGroupTitle != null -> selectedGroupTitle = null
            state.activeSubPage != LibrarySubPage.NONE -> onOpenSubPage(LibrarySubPage.NONE)
            state.activeTab != AppTab.HOME -> onTabSelect(AppTab.HOME)
        }
    }

    val bottomPadding = if (state.currentTrack != null) 166.dp else 98.dp

    val openGroup: (String, List<Track>) -> Unit = { title, list ->
        selectedGroupTitle = title
        selectedGroupTracks = list
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Content layer (Haze source)
        AnimatedContent(
            targetState = Triple(state.activeTab, state.activeSubPage, selectedGroupTitle),
            transitionSpec = {
                val depthInitial = if (initialState.third != null) 2 else if (initialState.second != LibrarySubPage.NONE) 1 else 0
                val depthTarget = if (targetState.third != null) 2 else if (targetState.second != LibrarySubPage.NONE) 1 else 0
                val forward = depthTarget >= depthInitial
                val slideSpec = tween<IntOffset>(240, easing = FastOutSlowInEasing)
                val fadeSpec = tween<Float>(180, easing = FastOutSlowInEasing)
                (fadeIn(fadeSpec) + slideInHorizontally(slideSpec) { if (forward) it / 14 else -it / 14 }) togetherWith
                    (fadeOut(fadeSpec) + slideOutHorizontally(slideSpec) { if (forward) -it / 14 else it / 14 })
            },
            label = "navContent",
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
        ) { (tab, subPage, groupTitle) ->
            when {
                groupTitle != null -> {
                    TrackListPage(
                        title = groupTitle,
                        subtitle = "${selectedGroupTracks.size} треков",
                        tracks = selectedGroupTracks,
                        currentId = state.currentTrack?.id,
                        favoriteIds = state.favoriteIds,
                        bottomPadding = bottomPadding,
                        onBack = { selectedGroupTitle = null },
                        onTrackClick = { onPlayFromList(it, selectedGroupTracks, groupTitle) },
                        onToggleFavorite = onToggleFavorite
                    )
                }
                subPage != LibrarySubPage.NONE -> {
                    when (subPage) {
                        LibrarySubPage.PLAYLISTS -> PlaylistsPage(
                            state = state,
                            bottomPadding = bottomPadding,
                            onBack = { onOpenSubPage(LibrarySubPage.NONE) },
                            onOpenGroup = openGroup,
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
                            bottomPadding = bottomPadding,
                            onBack = { onOpenSubPage(LibrarySubPage.NONE) },
                            onOpenAlbum = openGroup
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
                            bottomPadding = bottomPadding,
                            onBack = { onOpenSubPage(LibrarySubPage.NONE) },
                            onOpenFolder = { f -> openGroup(f.name, f.tracks) },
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

        // Top-right dropdown menu (anchored cleanly near top-right circular button)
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            state.currentTrack?.let { current ->
                var dragX by remember { mutableFloatStateOf(0f) }
                var verticalActive by remember { mutableStateOf(false) }

                LiquidGlassSurface(
                    hazeState = hazeState,
                    shape = CircleShape.let { RoundedCornerShape(32.dp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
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
                                    if (!verticalActive && abs(amount.y) > 2f && abs(amount.y) > abs(amount.x) * 0.7f && amount.y < 0f) {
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
                        // Recorded exact anchor for flying artwork transition
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .onGloballyPositioned { miniArtAnchor.rect = it.boundsInRoot() }
                                .graphicsLayer {
                                    val p = expandProgress.value.coerceIn(0f, 1f)
                                    alpha = (1f - p * 4f).coerceIn(0f, 1f)
                                }
                                .clip(RoundedCornerShape(10.dp))
                                .background(theme.cardFallback),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.MusicNote, null, tint = theme.textSecondary, modifier = Modifier.size(20.dp))
                            AsyncImage(
                                model = current.albumArtUri,
                                contentDescription = current.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(Modifier.width(11.dp))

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

                        IconButton(onClick = onPlayPauseClick) {
                            Icon(
                                if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                null,
                                tint = theme.textPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        IconButton(onClick = onNextClick) {
                            Icon(
                                Icons.Rounded.FastForward,
                                null,
                                tint = theme.textPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // Single Apple Music-style 4-tab capsule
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
            Triple(AppTab.QUEUE, "Очередь", Icons.Rounded.GraphicEq),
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
                spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
            )
        }
    }

    LiquidGlassSurface(
        hazeState = hazeState,
        shape = RoundedCornerShape(34.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                val vt = VelocityTracker()
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        vt.resetTracking()
                    },
                    onDragEnd = {
                        isDragging = false
                        val vx = vt.calculateVelocity().x
                        val base = dropletPos.value
                        val snapped = when {
                            vx > 500f -> (base + 0.45f).roundToInt()
                            vx < -500f -> (base - 0.45f).roundToInt()
                            else -> base.roundToInt()
                        }.coerceIn(0, tabs.lastIndex)
                        scope.launch {
                            dropletPos.animateTo(
                                snapped.toFloat(),
                                spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                            )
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
        Box(Modifier.fillMaxSize().padding(5.dp)) {
            val innerW = (barWidthPx - 10f).coerceAtLeast(1f)
            val slotW = innerW / tabs.size
            val dropletFill = if (theme.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
            val stretch by animateFloatAsState(if (isDragging) 1.06f else 1f, spring(), label = "tabStretch")

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(1f / tabs.size)
                    .offset { IntOffset((dropletPos.value * slotW).roundToInt(), 0) }
                    .graphicsLayer { scaleX = stretch; scaleY = if (isDragging) 1.02f else 1f }
                    .clip(RoundedCornerShape(28.dp))
                    .background(dropletFill)
            )

            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEach { (tab, label, icon) ->
                    val selected = tab == activeTab
                    val tint = if (selected) theme.accent else theme.textPrimary.copy(alpha = 0.68f)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(28.dp))
                            .bounceClick(1.06f) { onSelectTab(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = tint,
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
                    modifier = Modifier.size(40.dp).bounceClick(1.08f, onExtraAction)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(extraActionIcon, null, tint = theme.textPrimary, modifier = Modifier.size(20.dp))
                    }
                }
            }
            LiquidGlassSurface(
                hazeState = hazeState,
                shape = CircleShape,
                modifier = Modifier.size(40.dp).bounceClick(1.08f, onOpenMenu)
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.MoreVert, null, tint = theme.textPrimary, modifier = Modifier.size(22.dp))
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

    // Fresh shifting gradients generated from session seed (new every app launch)
    val heroPalettes = remember(state.homeGradientSeed) {
        val rng = Random(state.homeGradientSeed)
        val presets = listOf(
            listOf(Color(0xFFFFD600), Color(0xFFFF5E00), Color(0xFFE10032)),
            listOf(Color(0xFF00C6FF), Color(0xFF0072FF), Color(0xFF7B2FF7)),
            listOf(Color(0xFFFF6B9D), Color(0xFFC850C0), Color(0xFF4158D0)),
            listOf(Color(0xFF00F260), Color(0xFF0575E6), Color(0xFF3A1C71)),
            listOf(Color(0xFFFF9A8B), Color(0xFFFF6A88), Color(0xFFFF99AC)),
            listOf(Color(0xFF43E97B), Color(0xFF38F9D7), Color(0xFF1E88E5)),
            listOf(Color(0xFFFA709A), Color(0xFFFEE140), Color(0xFFFF512F)),
            listOf(Color(0xFF8E2DE2), Color(0xFF4A00E0), Color(0xFF00B4DB))
        ).shuffled(rng)
        presets.take(3)
    }

    val infinite = rememberInfiniteTransition(label = "heroShimmer")
    val shift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "gradientShift"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item {
            TopBarHeader("Главная", hazeState, onOpenMenu)
        }

        item {
            Text(
                "Подборка для вас",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = theme.textPrimary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    HeroGradientCard(
                        title = "Включай!",
                        eyebrow = "Сделано для вас",
                        subtitle = artistSample.ifBlank { "Случайный микс из медиатеки" },
                        colors = heroPalettes[0],
                        shift = shift,
                        onClick = { onPlayShuffleMix("Включай!", state.allTracks) }
                    )
                }
                item {
                    HeroFavoritesCard(
                        count = favTracks.size,
                        onClick = { onOpenGroup("Избранное", favTracks) }
                    )
                }
                item {
                    HeroGradientCard(
                        title = "Поток дня",
                        eyebrow = "Перемешанный микс",
                        subtitle = "${state.allTracks.size} треков • Без повторов",
                        colors = heroPalettes[1],
                        shift = 1f - shift,
                        onClick = { onPlayShuffleMix("Поток дня", state.allTracks) }
                    )
                }
                item {
                    HeroGradientCard(
                        title = "Ночной звук",
                        eyebrow = "Специальный микс",
                        subtitle = if (albumEntries.isNotEmpty()) "${albumEntries.size} альбомов" else "Ваши треки",
                        colors = heroPalettes[2],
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
                        SquareMediaCard(
                            title = track.title,
                            subtitle = track.artist,
                            artUri = track.albumArtUri,
                            onClick = { onPlayTrack(track, recentTracks, "Недавно играли") }
                        )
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
                        SquareMediaCard(
                            title = album,
                            subtitle = tracks.firstOrNull()?.artist.orEmpty(),
                            artUri = tracks.firstOrNull()?.albumArtUri,
                            onClick = { onOpenGroup(album, tracks) }
                        )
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
                            modifier = Modifier.width(104.dp).bounceClick(1.04f) { onOpenGroup(artist, tracks) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                                    .background(theme.cardFallback),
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
private fun HeroGradientCard(
    title: String,
    eyebrow: String,
    subtitle: String,
    colors: List<Color>,
    shift: Float,
    onClick: () -> Unit
) {
    val brush = Brush.linearGradient(
        colors = colors,
        start = Offset(x = -80f + 220f * shift, y = -60f + 160f * shift),
        end = Offset(x = 580f + 160f * (1f - shift), y = 760f - 140f * shift)
    )
    Box(
        modifier = Modifier
            .width(220.dp)
            .height(278.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(brush)
            .bounceClick(1.03f, onClick)
            .padding(16.dp)
    ) {
        Text(
            "aqualunatic",
            fontSize = 12.sp,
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
            Text(subtitle, fontSize = 13.sp, color = Color.White.copy(alpha = 0.92f), maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun HeroFavoritesCard(count: Int, onClick: () -> Unit) {
    val theme = LocalAquaColors.current
    Column(
        modifier = Modifier
            .width(220.dp)
            .height(278.dp)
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
            Icon(Icons.Rounded.Star, null, tint = AppleRed, modifier = Modifier.size(92.dp))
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
            .padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 12.dp),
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
private fun SquareMediaCard(
    title: String,
    subtitle: String,
    artUri: android.net.Uri?,
    onClick: () -> Unit
) {
    val theme = LocalAquaColors.current
    Column(
        modifier = Modifier
            .width(142.dp)
            .bounceClick(1.04f, onClick)
    ) {
        Box(
            modifier = Modifier
                .size(142.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(theme.cardFallback),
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

        // Pinned row: Favourite Songs + pinned albums/folders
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
                            modifier = Modifier
                                .size(116.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFFF5F5F7)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Star, null, tint = AppleRed, modifier = Modifier.size(56.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Избранное", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                items(state.pinnedItems, key = { "${it.type}_${it.key}" }) { pin ->
                    val tracks = if (pin.type == "ALBUM") {
                        state.albums[pin.key].orEmpty()
                    } else {
                        state.folders.find { it.path == pin.key }?.tracks.orEmpty()
                    }
                    val art = tracks.firstOrNull()?.albumArtUri
                    Column(
                        modifier = Modifier
                            .width(116.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .combinedClickable(
                                onClick = { onOpenGroup(pin.title, tracks) },
                                onLongClick = { onRemovePinned(pin) }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(theme.cardFallback),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (pin.type == "FOLDER") Icons.Rounded.Folder else Icons.Rounded.Album,
                                null,
                                tint = theme.textSecondary,
                                modifier = Modifier.size(44.dp)
                            )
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
                }

                item {
                    Column(
                        modifier = Modifier.width(116.dp).bounceClick(1.04f, onOpenPinSheet),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (theme.isDark) Color.White.copy(0.07f) else Color.Black.copy(0.05f))
                                .border(1.dp, if (theme.isDark) Color.White.copy(0.14f) else Color.Black.copy(0.10f), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = theme.textSecondary, modifier = Modifier.size(34.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Закрепить", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = theme.textSecondary, maxLines = 1)
                    }
                }
            }
        }

        // Apple Music category rows
        item {
            Spacer(Modifier.height(10.dp))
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

        // Recently Added / Albums 2-column grid
        if (albumEntries.isNotEmpty()) {
            item {
                Text(
                    "Недавно добавленные",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textPrimary,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 14.dp)
                )
            }
            val rows = albumEntries.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    pair.forEach { (album, tracks) ->
                        Column(
                            modifier = Modifier.weight(1f).bounceClick(1.03f) { onOpenGroup(album, tracks) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(theme.cardFallback),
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
        Icon(icon, null, tint = theme.textPrimary, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, fontSize = 19.sp, fontWeight = FontWeight.Normal, color = theme.textPrimary, modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.ChevronRight, null, tint = theme.textSecondary.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onToggleAlbum(album) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Album, null, tint = theme.textSecondary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(album, color = theme.textPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Icon(
                                    if (pinned) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    null,
                                    tint = if (pinned) theme.accent else theme.textSecondary
                                )
                            }
                        }
                    } else {
                        items(state.folders, key = { it.path }) { folder ->
                            val pinned = state.pinnedItems.any { it.type == "FOLDER" && it.key == folder.path }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onToggleFolder(folder) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Folder, null, tint = theme.textSecondary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(folder.name, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${folder.tracks.size} треков", color = theme.textSecondary, fontSize = 11.sp)
                                }
                                Icon(
                                    if (pinned) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    null,
                                    tint = if (pinned) theme.accent else theme.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Готово", color = theme.textPrimary, fontWeight = FontWeight.SemiBold)
            }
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
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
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
            item {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    Text("Очередь пуста", color = theme.textSecondary)
                }
            }
        } else {
            items(state.queueTracks, key = { "q_${it.id}" }) { track ->
                TrackRowItem(
                    track = track,
                    active = state.currentTrack?.id == track.id,
                    fav = track.id in state.favoriteIds,
                    onClick = { onTrackClick(track) },
                    onToggleFavorite = { onToggleFavorite(track.id) }
                )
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
    val q = state.searchQuery.trim()
    val filteredTracks = remember(state.allTracks, q) {
        if (q.isEmpty()) emptyList()
        else state.allTracks.filter {
            it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true)
        }
    }
    val filteredAlbums = remember(state.albums, q) {
        if (q.isEmpty()) emptyList()
        else state.albums.entries.filter { it.key.contains(q, true) }.take(6)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item {
            TopBarHeader("Поиск", hazeState, onOpenMenu)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .height(48.dp)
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
                            modifier = Modifier.fillMaxWidth()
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
                Text(
                    "Обзор",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BrowseTile("Артисты", Icons.Rounded.Person, Color(0xFF3A3A8C), Modifier.weight(1f)) {
                            onOpenSubPage(LibrarySubPage.ARTISTS)
                        }
                        BrowseTile("Альбомы", Icons.Rounded.Album, Color(0xFF7D2E5E), Modifier.weight(1f)) {
                            onOpenSubPage(LibrarySubPage.ALBUMS)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BrowseTile("Плейлисты", Icons.AutoMirrored.Rounded.QueueMusic, Color(0xFF1F6E5C), Modifier.weight(1f)) {
                            onOpenSubPage(LibrarySubPage.PLAYLISTS)
                        }
                        BrowseTile("Папки", Icons.Rounded.FolderOpen, Color(0xFF8C5327), Modifier.weight(1f)) {
                            onOpenSubPage(LibrarySubPage.EXPLORER)
                        }
                    }
                }
            }
        } else {
            if (filteredAlbums.isNotEmpty()) {
                item {
                    Text(
                        "Альбомы",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredAlbums, key = { "s_alb_${it.key}" }) { (album, tracks) ->
                            SquareMediaCard(album, tracks.firstOrNull()?.artist.orEmpty(), tracks.firstOrNull()?.albumArtUri) {
                                onOpenGroup(album, tracks)
                            }
                        }
                    }
                }
            }
            if (filteredTracks.isNotEmpty()) {
                item {
                    Text(
                        "Треки",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }
                items(filteredTracks, key = { "s_${it.id}" }) { track ->
                    TrackRowItem(
                        track = track,
                        active = state.currentTrack?.id == track.id,
                        fav = track.id in state.favoriteIds,
                        onClick = { onTrackClick(track) },
                        onToggleFavorite = { onToggleFavorite(track.id) }
                    )
                }
            } else if (filteredAlbums.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        Text("Ничего не найдено", color = theme.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowseTile(title: String, icon: ImageVector, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.72f))))
            .bounceClick(1.03f, onClick)
            .padding(14.dp)
    ) {
        Icon(icon, null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(44.dp).align(Alignment.TopEnd))
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.align(Alignment.BottomStart))
    }
}

@Composable
private fun TrackRowItem(
    track: Track,
    active: Boolean,
    fav: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val theme = LocalAquaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(1.02f, onClick)
            .padding(horizontal = 20.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(theme.cardFallback),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.MusicNote, null, tint = theme.textSecondary)
            AsyncImage(model = track.albumArtUri, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (active) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(0.45f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.GraphicEq, null, tint = Color.White)
                }
            }
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = if (active) theme.accent else theme.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${track.artist} • ${formatDuration(track.durationMs)}",
                fontSize = 13.sp,
                color = theme.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                if (fav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                null,
                tint = if (fav) AppleRed else theme.textSecondary.copy(0.45f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun BackHeader(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null) {
    val theme = LocalAquaColors.current
    Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp)) {
        if (onBack != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clip(CircleShape).bounceClick(1.06f, onBack).padding(vertical = 4.dp, horizontal = 2.dp)
            ) {
                Icon(Icons.Rounded.ArrowBackIosNew, null, tint = theme.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Назад", color = theme.accent, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(6.dp))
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
    onToggleFavorite: (Long) -> Unit
) {
    val theme = LocalAquaColors.current
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)) {
        item { BackHeader(title, subtitle, onBack) }
        if (tracks.isEmpty()) {
            item { Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { Text("Треки не найдены", color = theme.textSecondary) } }
        } else {
            items(tracks, key = { it.id }) { track ->
                TrackRowItem(
                    track = track,
                    active = currentId == track.id,
                    fav = track.id in favoriteIds,
                    onClick = { onTrackClick(track) },
                    onToggleFavorite = { onToggleFavorite(track.id) }
                )
            }
        }
    }
}

@Composable
private fun PlaylistsPage(
    state: PlayerUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onOpenGroup: (String, List<Track>) -> Unit,
    onDeletePlaylist: (String) -> Unit
) {
    val favTracks = state.allTracks.filter { it.id in state.favoriteIds }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)) {
        item { BackHeader("Плейлисты", onBack = onBack) }
        item {
            PlaylistCard("Все треки", "${state.allTracks.size} треков", Icons.Rounded.LibraryMusic) { onOpenGroup("Все треки", state.allTracks) }
            PlaylistCard("Избранное", "${favTracks.size} треков", Icons.Rounded.Star) { onOpenGroup("Избранное", favTracks) }
        }
        items(state.playlists, key = { it.id }) { pl ->
            val tracks = state.allTracks.filter { it.id in pl.trackIds }
            PlaylistCard(pl.name, "${tracks.size} треков", Icons.AutoMirrored.Rounded.QueueMusic, onDelete = { onDeletePlaylist(pl.id) }) { onOpenGroup(pl.name, tracks) }
        }
    }
}

@Composable
private fun PlaylistCard(title: String, subtitle: String, icon: ImageVector, onDelete: (() -> Unit)? = null, onClick: () -> Unit) {
    val theme = LocalAquaColors.current
    GlassCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp).bounceClick(1.03f, onClick),
        shape = RoundedCornerShape(24.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = theme.accent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = theme.textPrimary)
                Text(subtitle, fontSize = 13.sp, color = theme.textSecondary)
            }
            if (onDelete != null) IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, null, tint = theme.textSecondary) }
        }
    }
}

@Composable
private fun GroupListPage(title: String, groups: Map<String, List<Track>>, bottomPadding: Dp, onBack: () -> Unit, onOpenGroup: (String, List<Track>) -> Unit) {
    val theme = LocalAquaColors.current
    val keys = groups.keys.toList()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)) {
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

@Composable
private fun AlbumsGridPage(albums: Map<String, List<Track>>, bottomPadding: Dp, onBack: () -> Unit, onOpenAlbum: (String, List<Track>) -> Unit) {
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
                Column(Modifier.bounceClick(1.04f) { onOpenAlbum(albumName, tracks) }) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(20.dp)).background(theme.cardFallback), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Album, null, tint = theme.textSecondary, modifier = Modifier.size(44.dp))
                        AsyncImage(model = tracks.firstOrNull()?.albumArtUri, contentDescription = albumName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(albumName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${tracks.size} треков", fontSize = 12.sp, color = theme.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun ExplorerPage(folders: List<FolderInfo>, bottomPadding: Dp, onBack: () -> Unit, onOpenFolder: (FolderInfo) -> Unit, onAddToPlaylist: (FolderInfo) -> Unit) {
    val theme = LocalAquaColors.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)) {
        item { BackHeader("Папки", "Выберите папку для прослушивания или добавления в плейлист", onBack) }
        items(folders, key = { it.path }) { folder ->
            GlassCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp).bounceClick(1.03f) { onOpenFolder(folder) },
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Folder, null, tint = theme.accent, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(folder.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = theme.textPrimary)
                        Text("${folder.tracks.size} треков • ${folder.path}", fontSize = 12.sp, color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onAddToPlaylist(folder) }) {
                        Icon(Icons.Rounded.PlaylistAdd, "В плейлист", tint = theme.accent)
                    }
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

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)
    ) {
        item { BackHeader("Настройки", onBack = onBack) }

        item {
            SettingsSectionHeader("ОФОРМЛЕНИЕ")
            GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(26.dp)) {
                Column(Modifier.fillMaxWidth()) {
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
                        title = "Поверхности",
                        options = listOf(
                            GlassLevel.TRANSPARENT to "Прозрачный",
                            GlassLevel.STANDARD to "Стандартный",
                            GlassLevel.FROSTED to "Матовый"
                        ),
                        selected = settings.glassLevel,
                        onSelect = { level -> onUpdateSettings { it.copy(glassLevel = level) } }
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
                        subtitle = "Показывать FLAC / Lossless / WAV в плеере",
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
private fun <T> AppleMenuRow(
    icon: ImageVector,
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val theme = LocalAquaColors.current
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.find { it.first == selected }?.second.orEmpty()

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .bounceClick(1.02f) { expanded = true }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (theme.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.07f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = theme.textPrimary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = theme.textPrimary, modifier = Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(selectedLabel, fontSize = 14.sp, color = theme.textSecondary)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Rounded.UnfoldMore, null, tint = theme.textSecondary, modifier = Modifier.size(18.dp))
            }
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
                    trailingIcon = if (isSelected) {
                        { Icon(Icons.Rounded.Check, null, tint = theme.textPrimary, modifier = Modifier.size(18.dp)) }
                    } else null,
                    onClick = { onSelect(value); expanded = false }
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val theme = LocalAquaColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (theme.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.07f)),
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
