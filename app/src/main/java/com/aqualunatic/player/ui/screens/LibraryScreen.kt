package com.aqualunatic.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aqualunatic.player.model.FolderInfo
import com.aqualunatic.player.model.Track
import com.aqualunatic.player.ui.AppSettings
import com.aqualunatic.player.ui.AppTab
import com.aqualunatic.player.ui.GlassLevel
import com.aqualunatic.player.ui.NowPlayingStyle
import com.aqualunatic.player.ui.PlayerUiState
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

@Composable
fun LibraryScreen(
    state: PlayerUiState,
    hazeState: HazeState,
    isNowPlayingOpen: Boolean,
    modifier: Modifier = Modifier,
    onTabSelect: (AppTab) -> Unit,
    onToggleSearch: () -> Unit,
    onSearchChange: (String) -> Unit,
    onPlayFromList: (Track, List<Track>, String) -> Unit,
    onMiniPlayerClick: () -> Unit,
    onMiniPlayerDragDelta: (Float) -> Unit,
    onMiniPlayerDragEnd: (Float) -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onPrevClick: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onAddFolderToPlaylist: (String, List<Track>) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val theme = LocalAquaColors.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }
    var menuExpanded by remember { mutableStateOf(false) }
    var folderDialogTarget by remember { mutableStateOf<FolderInfo?>(null) }
    var selectedGroupTitle by remember { mutableStateOf<String?>(null) }
    var selectedGroupTracks by remember { mutableStateOf<List<Track>>(emptyList()) }

    val filteredQueue = remember(state.queueTracks, state.searchQuery) {
        if (state.searchQuery.isBlank()) state.queueTracks
        else state.queueTracks.filter {
            it.title.contains(state.searchQuery, true) ||
                it.artist.contains(state.searchQuery, true) ||
                it.album.contains(state.searchQuery, true)
        }
    }

    LaunchedEffect(state.searchVisible) {
        if (state.searchVisible) {
            delay(80)
            runCatching {
                searchFocusRequester.requestFocus()
                keyboardController?.show()
            }
        } else {
            keyboardController?.hide()
        }
    }

    val canGoBack = !isNowPlayingOpen && (menuExpanded || selectedGroupTitle != null || state.searchVisible || state.activeTab != AppTab.QUEUE)
    BackHandler(enabled = canGoBack) {
        when {
            menuExpanded -> menuExpanded = false
            selectedGroupTitle != null -> selectedGroupTitle = null
            state.searchVisible -> onToggleSearch()
            state.activeTab != AppTab.QUEUE -> onTabSelect(AppTab.QUEUE)
        }
    }

    val bottomPadding = when {
        state.currentTrack != null && state.searchVisible -> 248.dp
        state.currentTrack != null -> 186.dp
        state.searchVisible -> 170.dp
        else -> 104.dp
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = Pair(state.activeTab, selectedGroupTitle),
            transitionSpec = {
                val forward = targetState.second != null ||
                    (initialState.second == null && targetState.first != AppTab.QUEUE && initialState.first == AppTab.QUEUE)
                val offsetDivisor = 12
                val animSpec = tween<IntOffset>(durationMillis = 260, easing = FastOutSlowInEasing)
                val fadeSpec = tween<Float>(durationMillis = 200, easing = FastOutSlowInEasing)
                (fadeIn(fadeSpec) + slideInHorizontally(animSpec) { if (forward) it / offsetDivisor else -it / offsetDivisor }) togetherWith
                    (fadeOut(fadeSpec) + slideOutHorizontally(animSpec) { if (forward) -it / offsetDivisor else it / offsetDivisor })
            },
            label = "tabs",
            modifier = Modifier.fillMaxSize().hazeSource(hazeState)
        ) { (tab, groupTitle) ->
            if (groupTitle != null) {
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
            } else {
                when (tab) {
                    AppTab.QUEUE -> TrackListPage(
                        title = state.queueTitle,
                        subtitle = "${filteredQueue.size} треков",
                        tracks = filteredQueue,
                        currentId = state.currentTrack?.id,
                        favoriteIds = state.favoriteIds,
                        bottomPadding = bottomPadding,
                        onBack = null,
                        onTrackClick = { onPlayFromList(it, state.queueTracks, state.queueTitle) },
                        onToggleFavorite = onToggleFavorite
                    )
                    AppTab.PLAYLISTS -> PlaylistsPage(state, bottomPadding, { t, l -> selectedGroupTitle = t; selectedGroupTracks = l }, onDeletePlaylist)
                    AppTab.ARTISTS -> GroupListPage("Артисты", state.artists, bottomPadding, onBack = { onTabSelect(AppTab.QUEUE) }) { t, l -> selectedGroupTitle = t; selectedGroupTracks = l }
                    AppTab.ALBUMS -> AlbumsGridPage(state.albums, bottomPadding, onBack = { onTabSelect(AppTab.QUEUE) }) { t, l -> selectedGroupTitle = t; selectedGroupTracks = l }
                    AppTab.EXPLORER -> ExplorerPage(state.folders, bottomPadding, onBack = { onTabSelect(AppTab.QUEUE) }, onOpenFolder = { f -> selectedGroupTitle = f.name; selectedGroupTracks = f.tracks }) { folderDialogTarget = it }
                    AppTab.SETTINGS -> SettingsPage(state.settings, bottomPadding, onBack = { onTabSelect(AppTab.QUEUE) }, onUpdateSettings = onUpdateSettings)
                }
            }
        }

        AnimatedVisibility(
            visible = menuExpanded,
            enter = fadeIn() + scaleIn(
                initialScale = 0.55f,
                transformOrigin = TransformOrigin(0.92f, 1f),
                animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow)
            ),
            exit = fadeOut() + scaleOut(
                targetScale = 0.55f,
                transformOrigin = TransformOrigin(0.92f, 1f),
                animationSpec = spring(stiffness = Spring.StiffnessMedium)
            ),
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 16.dp, bottom = 84.dp)
        ) {
            LiquidGlassSurface(hazeState, Modifier.width(230.dp), RoundedCornerShape(26.dp)) {
                Column(Modifier.padding(10.dp)) {
                    MenuRow(Icons.Rounded.Settings, "Настройки", state.activeTab == AppTab.SETTINGS) {
                        selectedGroupTitle = null; onTabSelect(AppTab.SETTINGS); menuExpanded = false
                    }
                    MenuRow(Icons.Rounded.FolderOpen, "Проводник", state.activeTab == AppTab.EXPLORER) {
                        selectedGroupTitle = null; onTabSelect(AppTab.EXPLORER); menuExpanded = false
                    }
                    HorizontalDivider(Modifier.padding(vertical = 6.dp, horizontal = 8.dp), color = theme.textSecondary.copy(0.18f))
                    MenuRow(Icons.Rounded.Person, "Артисты", state.activeTab == AppTab.ARTISTS) {
                        selectedGroupTitle = null; onTabSelect(AppTab.ARTISTS); menuExpanded = false
                    }
                    MenuRow(Icons.Rounded.Album, "Альбомы", state.activeTab == AppTab.ALBUMS) {
                        selectedGroupTitle = null; onTabSelect(AppTab.ALBUMS); menuExpanded = false
                    }
                }
            }
        }

        Column(
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            state.currentTrack?.let { current ->
                var dragX by remember { mutableFloatStateOf(0f) }
                var verticalActive by remember { mutableStateOf(false) }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val targetW = if (menuExpanded) 114.dp else maxWidth
                    val targetH = if (menuExpanded) 56.dp else 68.dp
                    val miniW by animateDpAsState(targetW, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow), label = "miniW")
                    val miniH by animateDpAsState(targetH, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow), label = "miniH")

                    LiquidGlassSurface(
                        hazeState = hazeState,
                        shape = RoundedCornerShape(34.dp),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(miniW)
                            .height(miniH)
                            .pointerInput(current.id, state.settings.swipeGestures, menuExpanded) {
                                if (menuExpanded) return@pointerInput
                                val velocityTracker = VelocityTracker()
                                detectDragGestures(
                                    onDragStart = { velocityTracker.resetTracking() },
                                    onDragEnd = {
                                        val velY = velocityTracker.calculateVelocity().y
                                        if (verticalActive) onMiniPlayerDragEnd(velY)
                                        else if (state.settings.swipeGestures && abs(dragX) > 75f) {
                                            if (dragX < 0f) onNextClick() else onPrevClick()
                                        }
                                        dragX = 0f; verticalActive = false
                                    },
                                    onDragCancel = {
                                        if (verticalActive) onMiniPlayerDragEnd(0f)
                                        dragX = 0f; verticalActive = false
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
                            .bounceClick(1.03f) {
                                if (menuExpanded) menuExpanded = false else onMiniPlayerClick()
                            }
                    ) {
                        Row(
                            Modifier.fillMaxSize().padding(horizontal = if (menuExpanded) 8.dp else 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = if (menuExpanded) Modifier else Modifier.weight(1f)) {
                                Box(Modifier.size(if (menuExpanded) 40.dp else 46.dp).clip(CircleShape).background(theme.cardFallback), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.MusicNote, null, tint = theme.textSecondary)
                                    AsyncImage(model = current.albumArtUri, contentDescription = current.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                                if (!menuExpanded) {
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(current.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(current.artist, fontSize = 13.sp, color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = onPlayPauseClick) {
                                    Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = theme.textPrimary, modifier = Modifier.size(if (menuExpanded) 24.dp else 28.dp))
                                }
                                if (!menuExpanded) {
                                    IconButton(onClick = onNextClick) {
                                        Icon(Icons.Rounded.SkipNext, null, tint = theme.textPrimary, modifier = Modifier.size(28.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = state.searchVisible && !menuExpanded,
                enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium), expandFrom = Alignment.Bottom) +
                    scaleIn(initialScale = 0.96f, transformOrigin = TransformOrigin(0.5f, 1f)) + fadeIn(tween(180)),
                exit = shrinkVertically(shrinkTowards = Alignment.Bottom) +
                    scaleOut(targetScale = 0.96f, transformOrigin = TransformOrigin(0.5f, 1f)) + fadeOut(tween(150))
            ) {
                LiquidGlassSurface(hazeState, Modifier.fillMaxWidth().height(54.dp), RoundedCornerShape(28.dp)) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Search, null, tint = theme.accent, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f)) {
                            if (state.searchQuery.isEmpty()) Text("Поиск по текущей очереди...", color = theme.textSecondary, fontSize = 15.sp)
                            BasicTextField(
                                value = state.searchQuery,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                textStyle = TextStyle(color = theme.textPrimary, fontSize = 15.sp),
                                cursorBrush = SolidColor(theme.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(searchFocusRequester)
                            )
                        }
                        IconButton(onClick = onToggleSearch) { Icon(Icons.Rounded.Close, null, tint = theme.textSecondary) }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                val isOnQueue = state.activeTab == AppTab.QUEUE && selectedGroupTitle == null
                val targetIndex = if (state.activeTab == AppTab.PLAYLISTS) 1f else 0f
                val dropletPos = remember { Animatable(targetIndex) }
                var pillWidthPx by remember { mutableFloatStateOf(1f) }
                var isDraggingPill by remember { mutableStateOf(false) }

                LaunchedEffect(targetIndex) {
                    if (!isDraggingPill) {
                        dropletPos.animateTo(targetIndex, spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow))
                    }
                }

                LiquidGlassSurface(
                    hazeState = hazeState,
                    shape = RoundedCornerShape(32.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .onSizeChanged { pillWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                        .pointerInput(Unit) {
                            val vt = VelocityTracker()
                            detectHorizontalDragGestures(
                                onDragStart = { isDraggingPill = true; vt.resetTracking() },
                                onDragEnd = {
                                    isDraggingPill = false
                                    val vx = vt.calculateVelocity().x
                                    val snapTo = when {
                                        vx > 450f -> 1f
                                        vx < -450f -> 0f
                                        dropletPos.value >= 0.5f -> 1f
                                        else -> 0f
                                    }
                                    scope.launch {
                                        dropletPos.animateTo(snapTo, spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow))
                                    }
                                    selectedGroupTitle = null
                                    onTabSelect(if (snapTo == 1f) AppTab.PLAYLISTS else AppTab.QUEUE)
                                },
                                onDragCancel = { isDraggingPill = false },
                                onHorizontalDrag = { change, delta ->
                                    vt.addPosition(change.uptimeMillis, change.position)
                                    scope.launch {
                                        val half = (pillWidthPx / 2f).coerceAtLeast(1f)
                                        dropletPos.snapTo((dropletPos.value + delta / half).coerceIn(0f, 1f))
                                    }
                                }
                            )
                        }
                ) {
                    Box(Modifier.fillMaxSize().padding(5.dp)) {
                        val halfWidthPx = (pillWidthPx - 10f) / 2f
                        val dropletFill = if (theme.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.78f)
                        val dropletBorderColor = if (theme.isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.10f)
                        val stretch by animateFloatAsState(if (isDraggingPill) 1.07f else 1f, spring(), label = "stretch")

                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(0.5f)
                                .offset { IntOffset((dropletPos.value * halfWidthPx).roundToInt(), 0) }
                                .graphicsLayer { scaleX = stretch; scaleY = if (isDraggingPill) 1.03f else 1f }
                                .clip(RoundedCornerShape(26.dp))
                                .background(dropletFill)
                                .border(1.dp, dropletBorderColor, RoundedCornerShape(26.dp))
                        )

                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(26.dp))
                                    .bounceClick(1.05f) {
                                        if (isOnQueue) onToggleSearch()
                                        else {
                                            selectedGroupTitle = null
                                            onTabSelect(AppTab.QUEUE)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedContent(
                                    targetState = isOnQueue,
                                    transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.85f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.85f)) },
                                    label = "searchOrQueue"
                                ) { onQueue ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            if (onQueue) Icons.Rounded.Search else Icons.Rounded.GraphicEq,
                                            null,
                                            tint = if ((onQueue && state.searchVisible) || !onQueue) theme.accent else theme.textPrimary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            if (onQueue) "Поиск" else "Очередь",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (onQueue && state.searchVisible) theme.accent else theme.textPrimary
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(26.dp))
                                    .bounceClick(1.05f) {
                                        selectedGroupTitle = null
                                        onTabSelect(if (state.activeTab == AppTab.PLAYLISTS) AppTab.QUEUE else AppTab.PLAYLISTS)
                                    },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.QueueMusic, null, tint = if (state.activeTab == AppTab.PLAYLISTS) theme.accent else theme.textPrimary, modifier = Modifier.size(21.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("Плейлисты", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (state.activeTab == AppTab.PLAYLISTS) theme.accent else theme.textPrimary)
                            }
                        }
                    }
                }

                LiquidGlassSurface(
                    hazeState,
                    Modifier.size(58.dp).bounceClick(1.08f) {
                        val next = !menuExpanded
                        if (next && state.searchVisible) onToggleSearch()
                        menuExpanded = next
                    },
                    CircleShape
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(if (menuExpanded) Icons.Rounded.Close else Icons.Rounded.Menu, null, tint = if (menuExpanded) theme.accent else theme.textPrimary, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }

    folderDialogTarget?.let { folder ->
        var newName by remember { mutableStateOf(folder.name) }
        AlertDialog(
            onDismissRequest = { folderDialogTarget = null },
            title = { Text("Добавить папку в плейлист") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Папка «${folder.name}» (${folder.tracks.size} треков)")
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Название плейлиста") }, singleLine = true)
                    state.playlists.forEach { pl ->
                        TextButton(onClick = { onAddFolderToPlaylist(pl.name, folder.tracks); folderDialogTarget = null }) {
                            Text("Добавить в «${pl.name}»")
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { onAddFolderToPlaylist(newName, folder.tracks); folderDialogTarget = null }) { Text("Сохранить") } },
            dismissButton = { TextButton(onClick = { folderDialogTarget = null }) { Text("Отмена") } }
        )
    }
}

@Composable
private fun BackHeader(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null) {
    val theme = LocalAquaColors.current
    Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp)) {
        if (onBack != null) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clip(RoundedCornerShape(12.dp)).bounceClick(1.06f, onBack).padding(vertical = 4.dp)) {
                Icon(Icons.Rounded.ArrowBackIosNew, null, tint = theme.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Назад", color = theme.accent, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(6.dp))
        } else {
            Text("AQUALUNATIC", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = theme.accent, letterSpacing = 2.sp)
            Spacer(Modifier.height(4.dp))
        }
        Text(title, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = theme.textPrimary, letterSpacing = (-0.5).sp)
        if (subtitle != null) Text(subtitle, fontSize = 14.sp, color = theme.textSecondary)
    }
}

@Composable
private fun MenuRow(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val theme = LocalAquaColors.current
    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).bounceClick(1.04f, onClick).padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (selected) theme.accent else theme.textPrimary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 15.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, color = if (selected) theme.accent else theme.textPrimary)
    }
}

@Composable
private fun TrackListPage(title: String, subtitle: String, tracks: List<Track>, currentId: Long?, favoriteIds: Set<Long>, bottomPadding: androidx.compose.ui.unit.Dp, onBack: (() -> Unit)?, onTrackClick: (Track) -> Unit, onToggleFavorite: (Long) -> Unit) {
    val theme = LocalAquaColors.current
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding)) {
        item { BackHeader(title, subtitle, onBack) }
        if (tracks.isEmpty()) {
            item { Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { Text("Треки не найдены", color = theme.textSecondary) } }
        } else {
            items(tracks, key = { it.id }) { track ->
                val active = currentId == track.id
                val fav = track.id in favoriteIds
                Row(modifier = Modifier.fillMaxWidth().bounceClick(1.02f) { onTrackClick(track) }.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(theme.cardFallback), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MusicNote, null, tint = theme.textSecondary)
                        AsyncImage(model = track.albumArtUri, contentDescription = track.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        if (active) Box(Modifier.fillMaxSize().background(Color.Black.copy(0.45f)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.GraphicEq, null, tint = theme.accent) }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(track.title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = if (active) theme.accent else theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${track.artist} • ${formatDuration(track.durationMs)}", fontSize = 13.sp, color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onToggleFavorite(track.id) }) {
                        Icon(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null, tint = if (fav) theme.accent else theme.textSecondary.copy(0.5f), modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistsPage(state: PlayerUiState, bottomPadding: androidx.compose.ui.unit.Dp, onOpenGroup: (String, List<Track>) -> Unit, onDeletePlaylist: (String) -> Unit) {
    val theme = LocalAquaColors.current
    val favTracks = state.allTracks.filter { it.id in state.favoriteIds }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding)) {
        item { BackHeader("Плейлисты") }
        item {
            PlaylistCard("Все треки", "${state.allTracks.size} треков", Icons.Rounded.LibraryMusic) { onOpenGroup("Все треки", state.allTracks) }
            PlaylistCard("Избранное", "${favTracks.size} треков", Icons.Rounded.Favorite) { onOpenGroup("Избранное", favTracks) }
        }
        items(state.playlists, key = { it.id }) { pl ->
            val tracks = state.allTracks.filter { it.id in pl.trackIds }
            PlaylistCard(pl.name, "${tracks.size} треков", Icons.Rounded.QueueMusic, onDelete = { onDeletePlaylist(pl.id) }) { onOpenGroup(pl.name, tracks) }
        }
    }
}

@Composable
private fun PlaylistCard(title: String, subtitle: String, icon: ImageVector, onDelete: (() -> Unit)? = null, onClick: () -> Unit) {
    val theme = LocalAquaColors.current
    GlassCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp).bounceClick(1.03f, onClick)) {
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
private fun GroupListPage(title: String, groups: Map<String, List<Track>>, bottomPadding: androidx.compose.ui.unit.Dp, onBack: () -> Unit, onOpenGroup: (String, List<Track>) -> Unit) {
    val theme = LocalAquaColors.current
    val keys = groups.keys.toList()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding)) {
        item { BackHeader(title, onBack = onBack) }
        items(keys) { key ->
            val list = groups[key].orEmpty()
            Row(modifier = Modifier.fillMaxWidth().bounceClick(1.02f) { onOpenGroup(key, list) }.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(theme.cardFallback), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Person, null, tint = theme.accent) }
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
private fun AlbumsGridPage(albums: Map<String, List<Track>>, bottomPadding: androidx.compose.ui.unit.Dp, onBack: () -> Unit, onOpenAlbum: (String, List<Track>) -> Unit) {
    val theme = LocalAquaColors.current
    val entries = albums.entries.toList()
    Column(Modifier.fillMaxSize()) {
        BackHeader("Альбомы", onBack = onBack)
        LazyVerticalGrid(columns = GridCells.Fixed(2), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPadding), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            items(entries) { (albumName, tracks) ->
                Column(Modifier.bounceClick(1.04f) { onOpenAlbum(albumName, tracks) }) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(18.dp)).background(theme.cardFallback), contentAlignment = Alignment.Center) {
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
private fun ExplorerPage(folders: List<FolderInfo>, bottomPadding: androidx.compose.ui.unit.Dp, onBack: () -> Unit, onOpenFolder: (FolderInfo) -> Unit, onAddToPlaylist: (FolderInfo) -> Unit) {
    val theme = LocalAquaColors.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding)) {
        item { BackHeader("Проводник", "Выберите папку для прослушивания или добавления в плейлист", onBack) }
        items(folders, key = { it.path }) { folder ->
            GlassCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp).bounceClick(1.03f) { onOpenFolder(folder) }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Folder, null, tint = theme.accent, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(folder.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = theme.textPrimary)
                        Text("${folder.tracks.size} треков • ${folder.path}", fontSize = 12.sp, color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onAddToPlaylist(folder) }) { Icon(Icons.Rounded.PlaylistAdd, "В плейлист", tint = theme.accent) }
                }
            }
        }
    }
}

@Composable
private fun SettingsPage(
    settings: AppSettings,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val theme = LocalAquaColors.current
    val dividerColor = if (theme.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding)
    ) {
        item { BackHeader("Настройки", onBack = onBack) }

        item {
            SettingsSectionHeader("ОФОРМЛЕНИЕ")
            GlassCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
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
                            GlassLevel.FROSTED to "Матовый",
                            GlassLevel.STANDARD to "Стандартный",
                            GlassLevel.TRANSPARENT to "Прозрачный"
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
            GlassCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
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
                        icon = Icons.Rounded.QueueMusic,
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
            GlassCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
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
            GlassCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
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
            shape = RoundedCornerShape(18.dp)
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                DropdownMenuItem(
                    text = {
                        Text(
                            label,
                            color = theme.textPrimary,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    trailingIcon = if (isSelected) {
                        { Icon(Icons.Rounded.Check, null, tint = theme.textPrimary, modifier = Modifier.size(18.dp)) }
                    } else null,
                    onClick = {
                        onSelect(value)
                        expanded = false
                    }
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(7.dp))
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
