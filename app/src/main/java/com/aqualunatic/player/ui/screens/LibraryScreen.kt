package com.aqualunatic.player.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aqualunatic.player.model.FolderInfo
import com.aqualunatic.player.model.Playlist
import com.aqualunatic.player.model.Track
import com.aqualunatic.player.ui.AppSettings
import com.aqualunatic.player.ui.GlassIntensity
import com.aqualunatic.player.ui.GlassStyleMode
import com.aqualunatic.player.ui.LibrarySubPage
import com.aqualunatic.player.ui.NowPlayingStyle
import com.aqualunatic.player.ui.PinnedItem
import com.aqualunatic.player.ui.PlayerUiState
import com.aqualunatic.player.ui.UiStyle
import com.aqualunatic.player.ui.components.GlassCard
import com.aqualunatic.player.ui.components.LocalAquaColors
import com.aqualunatic.player.ui.components.bounceClick
import com.aqualunatic.player.ui.components.formatDuration
import kotlin.math.abs
import kotlin.random.Random

@Composable
fun HomeScreen(
    state: PlayerUiState,
    bottomPadding: Dp,
    onPlayFromList: (Track, List<Track>, String) -> Unit,
    onPlayShuffle: (String, List<Track>) -> Unit,
    onOpenSettings: () -> Unit,
    onTogglePinAlbum: (String) -> Unit
) {
    val theme = LocalAquaColors.current
    val recentTracks = remember(state.recentTrackIds, state.allTracks) {
        state.recentTrackIds.mapNotNull { id -> state.allTracks.find { it.id == id } }
    }
    val favoriteTracks = remember(state.favoriteIds, state.allTracks) {
        state.allTracks.filter { it.id in state.favoriteIds }
    }
    val albumEntries = remember(state.albums) { state.albums.entries.toList().take(14) }
    val artistEntries = remember(state.artists) { state.artists.entries.toList().take(14) }

    val heroCards = remember(state.homeGradientSeed) {
        val rng = Random(state.homeGradientSeed)
        val palettes = listOf(
            listOf(Color(0xFFFF4D00), Color(0xFFFFC300), Color(0xFFFF006E)),
            listOf(Color(0xFF00C2FF), Color(0xFF4F46E5), Color(0xFF9333EA)),
            listOf(Color(0xFF10B981), Color(0xFF06B6D4), Color(0xFF3B82F6)),
            listOf(Color(0xFFEC4899), Color(0xFFF97316), Color(0xFFFACC15)),
            listOf(Color(0xFF6366F1), Color(0xFF0EA5E9), Color(0xFF22D3EE)),
            listOf(Color(0xFFEF4444), Color(0xFFF59E0B), Color(0xFF8B5CF6))
        ).shuffled(rng)
        listOf(
            Triple("Бодрый микс", "Случайная подборка из библиотеки", palettes[0]),
            Triple("Любимое", "${favoriteTracks.size} треков", palettes[1]),
            Triple("В дорогу", "Непрерывное воспроизведение", palettes[2])
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Главная",
                    style = MaterialTheme.typography.displaySmall,
                    color = theme.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                TopCircleIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = "Настройки",
                    onClick = onOpenSettings
                )
            }
        }

        item {
            Text(
                text = "Подборки для вас",
                style = MaterialTheme.typography.titleLarge,
                color = theme.textPrimary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(heroCards) { (title, subtitle, colors) ->
                    Box(
                        modifier = Modifier
                            .size(width = 236.dp, height = 290.dp)
                            .clip(RoundedCornerShape(if (theme.isM3) 28.dp else 20.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = colors,
                                    start = Offset(0f, 0f),
                                    end = Offset(620f, 780f)
                                )
                            )
                            .border(theme.borderWidth, Color.White.copy(alpha = 0.22f), RoundedCornerShape(if (theme.isM3) 28.dp else 20.dp))
                            .bounceClick(0.96f) {
                                if (title == "Любимое" && favoriteTracks.isNotEmpty()) {
                                    onPlayShuffle("Любимое", favoriteTracks)
                                } else {
                                    onPlayShuffle(title, state.allTracks)
                                }
                            }
                            .padding(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.CenterStart)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                        Column(modifier = Modifier.align(Alignment.BottomStart)) {
                            Text(
                                text = "Собрано для вас",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }

        if (recentTracks.isNotEmpty()) {
            item {
                Spacer(Modifier.height(22.dp))
                SectionHeader("Недавно прослушано")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentTracks.take(15), key = { it.id }) { track ->
                        Column(
                            modifier = Modifier
                                .width(138.dp)
                                .bounceClick(0.96f) {
                                    onPlayFromList(track, recentTracks, "Недавно прослушано")
                                }
                        ) {
                            SquareArtwork(track = track, size = 138.dp, radius = if (theme.isM3) 22.dp else 14.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = theme.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = theme.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (albumEntries.isNotEmpty()) {
            item {
                Spacer(Modifier.height(22.dp))
                SectionHeader("Альбомы")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(albumEntries, key = { it.key }) { (albumName, tracks) ->
                        AlbumShelfCard(
                            albumName = albumName,
                            tracks = tracks,
                            isPinned = state.pinnedItems.any { it.type == "ALBUM" && it.key == albumName },
                            onPlay = { onPlayFromList(tracks.first(), tracks, albumName) },
                            onShuffle = { onPlayShuffle(albumName, tracks) },
                            onTogglePin = { onTogglePinAlbum(albumName) }
                        )
                    }
                }
            }
        }

        if (artistEntries.isNotEmpty()) {
            item {
                Spacer(Modifier.height(22.dp))
                SectionHeader("Исполнители")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(artistEntries, key = { it.key }) { (artistName, tracks) ->
                        Column(
                            modifier = Modifier
                                .width(106.dp)
                                .bounceClick(0.95f) {
                                    onPlayFromList(tracks.first(), tracks, artistName)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                                    .background(theme.surfaceContainerHighest)
                                    .border(theme.borderWidth, theme.hairlineBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                val art = tracks.firstOrNull { it.albumArtUri != null }?.albumArtUri
                                if (art != null) {
                                    AsyncImage(
                                        model = art,
                                        contentDescription = artistName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.Person, null, tint = theme.textSecondary, modifier = Modifier.size(38.dp))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = artistName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = theme.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QueueScreen(
    state: PlayerUiState,
    bottomPadding: Dp,
    onPlayFromList: (Track, List<Track>, String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val theme = LocalAquaColors.current
    val tracks = state.queueTracks.ifEmpty { state.allTracks }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Очередь",
                        style = MaterialTheme.typography.displaySmall,
                        color = theme.textPrimary
                    )
                    Text(
                        text = "${state.queueTitle} • ${tracks.size} треков",
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textSecondary
                    )
                }
                TopCircleIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = "Настройки",
                    onClick = onOpenSettings
                )
            }
        }
        items(tracks, key = { "${it.id}_${state.queueTitle}" }) { track ->
            TrackListRow(
                track = track,
                isCurrent = state.currentTrack?.id == track.id,
                onClick = { onPlayFromList(track, tracks, state.queueTitle) }
            )
        }
    }
}

@Composable
fun SearchScreen(
    state: PlayerUiState,
    bottomPadding: Dp,
    onQueryChange: (String) -> Unit,
    onPlayFromList: (Track, List<Track>, String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val theme = LocalAquaColors.current
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    val q = state.searchQuery.trim()
    val filtered = remember(q, state.allTracks) {
        if (q.isEmpty()) emptyList()
        else state.allTracks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Поиск",
                    style = MaterialTheme.typography.displaySmall,
                    color = theme.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                TopCircleIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = "Настройки",
                    onClick = onOpenSettings
                )
            }
        }
        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Треки, артисты, альбомы") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Очистить",
                            modifier = Modifier.clickable { onQueryChange("") }
                        )
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .focusRequester(focusRequester)
            )
        }
        if (q.isNotEmpty()) {
            items(filtered, key = { it.id }) { track ->
                TrackListRow(
                    track = track,
                    isCurrent = state.currentTrack?.id == track.id,
                    onClick = { onPlayFromList(track, filtered, "Поиск: $q") }
                )
            }
        }
    }
}

@Composable
fun LibraryScreen(
    state: PlayerUiState,
    bottomPadding: Dp,
    onOpenSubPage: (LibrarySubPage) -> Unit,
    onBackSubPage: () -> Unit,
    onPlayFromList: (Track, List<Track>, String) -> Unit,
    onPlayShuffle: (String, List<Track>) -> Unit,
    onCreateEmptyPlaylist: (String) -> Unit,
    onAddTracksToPlaylist: (String, List<Track>) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onTogglePinAlbum: (String) -> Unit,
    onTogglePinFolder: (FolderInfo) -> Unit,
    onTogglePinPlaylist: (Playlist) -> Unit,
    onRemovePinnedItem: (PinnedItem) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val theme = LocalAquaColors.current
    AnimatedContent(
        targetState = state.activeSubPage,
        transitionSpec = {
            if (targetState != LibrarySubPage.NONE) {
                (slideInHorizontally(tween(280)) { it / 3 } + fadeIn(tween(240))) togetherWith
                    (slideOutHorizontally(tween(240)) { -it / 6 } + fadeOut(tween(180)))
            } else {
                (slideInHorizontally(tween(260)) { -it / 6 } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(280)) { it / 2 } + fadeOut(tween(200)))
            }
        },
        label = "librarySubPage"
    ) { subPage ->
        val swipeBackMod = if (subPage != LibrarySubPage.NONE) {
            Modifier.pointerInput(subPage) {
                var totalDx = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDx = 0f },
                    onHorizontalDrag = { _, dx -> totalDx += dx },
                    onDragEnd = { if (totalDx > 110f) onBackSubPage() }
                )
            }
        } else Modifier

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (subPage != LibrarySubPage.NONE) {
                        Modifier
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                            .background(theme.background)
                    } else Modifier
                )
                .then(swipeBackMod)
        ) {
            when (subPage) {
                LibrarySubPage.NONE -> LibraryRootContent(
                    state = state,
                    bottomPadding = bottomPadding,
                    onOpenSubPage = onOpenSubPage,
                    onPlayFromList = onPlayFromList,
                    onPlayShuffle = onPlayShuffle,
                    onTogglePinAlbum = onTogglePinAlbum,
                    onRemovePinnedItem = onRemovePinnedItem
                )
                LibrarySubPage.PLAYLISTS -> PlaylistsSubPage(
                    state = state,
                    bottomPadding = bottomPadding,
                    onBack = onBackSubPage,
                    onPlayFromList = onPlayFromList,
                    onPlayShuffle = onPlayShuffle,
                    onCreateEmptyPlaylist = onCreateEmptyPlaylist,
                    onAddTracksToPlaylist = onAddTracksToPlaylist,
                    onDeletePlaylist = onDeletePlaylist,
                    onTogglePinPlaylist = onTogglePinPlaylist
                )
                LibrarySubPage.ARTISTS -> ArtistsSubPage(
                    state = state,
                    bottomPadding = bottomPadding,
                    onBack = onBackSubPage,
                    onPlayFromList = onPlayFromList
                )
                LibrarySubPage.ALBUMS -> AlbumsSubPage(
                    state = state,
                    bottomPadding = bottomPadding,
                    onBack = onBackSubPage,
                    onPlayFromList = onPlayFromList,
                    onPlayShuffle = onPlayShuffle,
                    onTogglePinAlbum = onTogglePinAlbum
                )
                LibrarySubPage.SONGS -> SongsSubPage(
                    state = state,
                    bottomPadding = bottomPadding,
                    onBack = onBackSubPage,
                    onPlayFromList = onPlayFromList
                )
                LibrarySubPage.EXPLORER -> ExplorerSubPage(
                    state = state,
                    bottomPadding = bottomPadding,
                    onBack = onBackSubPage,
                    onPlayFromList = onPlayFromList,
                    onPlayShuffle = onPlayShuffle,
                    onTogglePinFolder = onTogglePinFolder
                )
                LibrarySubPage.SETTINGS -> SettingsSubPage(
                    settings = state.settings,
                    bottomPadding = bottomPadding,
                    onBack = onBackSubPage,
                    onUpdateSettings = onUpdateSettings
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryRootContent(
    state: PlayerUiState,
    bottomPadding: Dp,
    onOpenSubPage: (LibrarySubPage) -> Unit,
    onPlayFromList: (Track, List<Track>, String) -> Unit,
    onPlayShuffle: (String, List<Track>) -> Unit,
    onTogglePinAlbum: (String) -> Unit,
    onRemovePinnedItem: (PinnedItem) -> Unit
) {
    val theme = LocalAquaColors.current
    val albumEntries = remember(state.albums) { state.albums.entries.toList() }
    val favTracks = remember(state.favoriteIds, state.allTracks) {
        state.allTracks.filter { it.id in state.favoriteIds }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Библиотека",
                    style = MaterialTheme.typography.displaySmall,
                    color = theme.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                TopCircleIconButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Настройки",
                    onClick = { onOpenSubPage(LibrarySubPage.SETTINGS) }
                )
            }
        }

        // Compact pinned strip ONLY when user pinned items (giant "+ Закрепить" square removed!)
        if (state.pinnedItems.isNotEmpty()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.pinnedItems, key = { "${it.type}_${it.key}" }) { item ->
                        var menuOpen by remember { mutableStateOf(false) }
                        val tracks = when (item.type) {
                            "ALBUM" -> state.albums[item.key].orEmpty()
                            "FOLDER" -> state.folders.find { it.path == item.key }?.tracks.orEmpty()
                            "PLAYLIST" -> state.playlists.find { it.id == item.key }?.trackIds?.mapNotNull { id ->
                                state.allTracks.find { it.id == id }
                            }.orEmpty()
                            else -> emptyList()
                        }
                        Box {
                            Column(
                                modifier = Modifier
                                    .width(104.dp)
                                    .combinedClickable(
                                        onClick = {
                                            if (tracks.isNotEmpty()) onPlayFromList(tracks.first(), tracks, item.title)
                                        },
                                        onLongClick = { menuOpen = true }
                                    )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(104.dp)
                                        .clip(RoundedCornerShape(if (theme.isM3) 20.dp else 14.dp))
                                        .background(theme.surfaceContainerHighest)
                                        .border(theme.borderWidth, theme.hairlineBorder, RoundedCornerShape(if (theme.isM3) 20.dp else 14.dp))
                                ) {
                                    CollageArt(tracks = tracks)
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = theme.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                if (tracks.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Воспроизвести") },
                                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                                        onClick = {
                                            menuOpen = false
                                            onPlayFromList(tracks.first(), tracks, item.title)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Открепить") },
                                    leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                                    onClick = {
                                        menuOpen = false
                                        onRemovePinnedItem(item)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Apple Music category rows
        val categories = listOf(
            Triple(Icons.Rounded.Star, "Избранное", favTracks.size.toString()),
            Triple(Icons.AutoMirrored.Rounded.PlaylistPlay, "Плейлисты", state.playlists.size.toString()),
            Triple(Icons.Rounded.Person, "Артисты", state.artists.size.toString()),
            Triple(Icons.Rounded.Album, "Альбомы", state.albums.size.toString()),
            Triple(Icons.Rounded.MusicNote, "Песни", state.allTracks.size.toString()),
            Triple(Icons.Rounded.Folder, "Папки", state.folders.size.toString())
        )
        items(categories.size) { idx ->
            val (icon, title, count) = categories[idx]
            val iconTint = if (title == "Избранное") Color(0xFFFF375F) else theme.accent
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        when (title) {
                            "Избранное" -> if (favTracks.isNotEmpty()) onPlayFromList(favTracks.first(), favTracks, "Избранное")
                            "Плейлисты" -> onOpenSubPage(LibrarySubPage.PLAYLISTS)
                            "Артисты" -> onOpenSubPage(LibrarySubPage.ARTISTS)
                            "Альбомы" -> onOpenSubPage(LibrarySubPage.ALBUMS)
                            "Песни" -> onOpenSubPage(LibrarySubPage.SONGS)
                            "Папки" -> onOpenSubPage(LibrarySubPage.EXPLORER)
                        }
                    }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (theme.isM3) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(theme.accentContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, null, tint = if (title == "Избранное") Color(0xFFFF375F) else theme.onAccentContainer, modifier = Modifier.size(21.dp))
                    }
                } else {
                    Icon(icon, null, tint = iconTint, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                    color = theme.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = count,
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textSecondary
                )
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Rounded.ChevronRight, null, tint = theme.textSecondary.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
            }
            if (idx < categories.lastIndex && !theme.isM3) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 58.dp, end = 20.dp),
                    thickness = theme.borderWidth,
                    color = theme.hairlineBorder
                )
            }
        }

        if (albumEntries.isNotEmpty()) {
            item {
                Spacer(Modifier.height(18.dp))
                SectionHeader("Недавно добавленные")
            }
            val rows = albumEntries.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { (albumName, tracks) ->
                        AlbumGridItem(
                            albumName = albumName,
                            tracks = tracks,
                            isPinned = state.pinnedItems.any { it.type == "ALBUM" && it.key == albumName },
                            onPlay = { onPlayFromList(tracks.first(), tracks, albumName) },
                            onShuffle = { onPlayShuffle(albumName, tracks) },
                            onTogglePin = { onTogglePinAlbum(albumName) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaylistsSubPage(
    state: PlayerUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayFromList: (Track, List<Track>, String) -> Unit,
    onPlayShuffle: (String, List<Track>) -> Unit,
    onCreateEmptyPlaylist: (String) -> Unit,
    onAddTracksToPlaylist: (String, List<Track>) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onTogglePinPlaylist: (Playlist) -> Unit
) {
    val theme = LocalAquaColors.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }

    if (selectedPlaylist != null) {
        val pl = selectedPlaylist!!
        val tracks = pl.trackIds.mapNotNull { id -> state.allTracks.find { it.id == id } }
        val isPinned = state.pinnedItems.any { it.type == "PLAYLIST" && it.key == pl.id }
        var menuOpen by remember { mutableStateOf(false) }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding)
        ) {
            item {
                SubPageTopBar(
                    title = pl.name,
                    onBack = { selectedPlaylist = null },
                    trailing = {
                        Box {
                            TopCircleIconButton(
                                icon = Icons.Rounded.MoreHoriz,
                                contentDescription = "Действия",
                                onClick = { menuOpen = true }
                            )
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                if (tracks.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Воспроизвести") },
                                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                                        onClick = {
                                            menuOpen = false
                                            onPlayFromList(tracks.first(), tracks, pl.name)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Перемешать") },
                                        leadingIcon = { Icon(Icons.Rounded.Shuffle, null) },
                                        onClick = {
                                            menuOpen = false
                                            onPlayShuffle(pl.name, tracks)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(if (isPinned) "Открепить" else "Закрепить") },
                                    leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                                    onClick = {
                                        menuOpen = false
                                        onTogglePinPlaylist(pl)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Удалить плейлист") },
                                    leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                                    onClick = {
                                        menuOpen = false
                                        onDeletePlaylist(pl.id)
                                        selectedPlaylist = null
                                    }
                                )
                            }
                        }
                    }
                )
            }
            items(tracks, key = { it.id }) { track ->
                TrackListRow(
                    track = track,
                    isCurrent = state.currentTrack?.id == track.id,
                    onClick = { onPlayFromList(track, tracks, pl.name) }
                )
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubPageTopBar(
            title = "Плейлисты",
            onBack = onBack,
            trailing = {
                TopCircleIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Создать плейлист",
                    onClick = { showCreateDialog = true }
                )
            }
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(state.playlists, key = { it.id }) { pl ->
                val tracks = pl.trackIds.mapNotNull { id -> state.allTracks.find { it.id == id } }
                val isPinned = state.pinnedItems.any { it.type == "PLAYLIST" && it.key == pl.id }
                var menuOpen by remember { mutableStateOf(false) }

                Box {
                    Column(
                        modifier = Modifier.combinedClickable(
                            onClick = { selectedPlaylist = pl },
                            onLongClick = { menuOpen = true }
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(if (theme.isM3) 22.dp else 14.dp))
                                .background(theme.surfaceContainerHighest)
                                .border(theme.borderWidth, theme.hairlineBorder, RoundedCornerShape(if (theme.isM3) 22.dp else 14.dp))
                        ) {
                            CollageArt(tracks = tracks)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = pl.name,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = theme.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${tracks.size} треков",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textSecondary
                        )
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        if (tracks.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Воспроизвести") },
                                leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                                onClick = {
                                    menuOpen = false
                                    onPlayFromList(tracks.first(), tracks, pl.name)
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(if (isPinned) "Открепить" else "Закрепить") },
                            leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                            onClick = {
                                menuOpen = false
                                onTogglePinPlaylist(pl)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Удалить") },
                            leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                            onClick = {
                                menuOpen = false
                                onDeletePlaylist(pl.id)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var pickedFolder by remember { mutableStateOf<FolderInfo?>(null) }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Новый плейлист") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Название") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (state.folders.isNotEmpty()) {
                        Text("Или добавить всю папку:", style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary)
                        LazyColumn(modifier = Modifier.height(140.dp)) {
                            items(state.folders, key = { it.path }) { folder ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (pickedFolder?.path == folder.path) theme.accentContainer else Color.Transparent
                                        )
                                        .clickable {
                                            pickedFolder = if (pickedFolder?.path == folder.path) null else folder
                                            if (name.isBlank()) name = folder.name
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Folder, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text("${folder.tracks.size}", style = MaterialTheme.typography.labelMedium, color = theme.textSecondary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val finalName = name.trim().ifBlank { pickedFolder?.name ?: "" }
                    if (finalName.isNotBlank()) {
                        if (pickedFolder != null) onAddTracksToPlaylist(finalName, pickedFolder!!.tracks)
                        else onCreateEmptyPlaylist(finalName)
                    }
                    showCreateDialog = false
                }) { Text("Создать") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun AlbumsSubPage(
    state: PlayerUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayFromList: (Track, List<Track>, String) -> Unit,
    onPlayShuffle: (String, List<Track>) -> Unit,
    onTogglePinAlbum: (String) -> Unit
) {
    var selectedAlbum by remember { mutableStateOf<String?>(null) }
    if (selectedAlbum != null) {
        val albumName = selectedAlbum!!
        val tracks = state.albums[albumName].orEmpty()
        val isPinned = state.pinnedItems.any { it.type == "ALBUM" && it.key == albumName }
        var menuOpen by remember { mutableStateOf(false) }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding)
        ) {
            item {
                SubPageTopBar(
                    title = albumName,
                    onBack = { selectedAlbum = null },
                    trailing = {
                        Box {
                            TopCircleIconButton(Icons.Rounded.MoreHoriz, "Действия") { menuOpen = true }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                if (tracks.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Воспроизвести") },
                                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                                        onClick = {
                                            menuOpen = false
                                            onPlayFromList(tracks.first(), tracks, albumName)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Перемешать") },
                                        leadingIcon = { Icon(Icons.Rounded.Shuffle, null) },
                                        onClick = {
                                            menuOpen = false
                                            onPlayShuffle(albumName, tracks)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(if (isPinned) "Открепить" else "Закрепить") },
                                    leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                                    onClick = {
                                        menuOpen = false
                                        onTogglePinAlbum(albumName)
                                    }
                                )
                            }
                        }
                    }
                )
            }
            items(tracks, key = { it.id }) { track ->
                TrackListRow(
                    track = track,
                    isCurrent = state.currentTrack?.id == track.id,
                    onClick = { onPlayFromList(track, tracks, albumName) }
                )
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubPageTopBar(title = "Альбомы", onBack = onBack)
        val entries = remember(state.albums) { state.albums.entries.toList() }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(entries, key = { it.key }) { (albumName, tracks) ->
                AlbumGridItem(
                    albumName = albumName,
                    tracks = tracks,
                    isPinned = state.pinnedItems.any { it.type == "ALBUM" && it.key == albumName },
                    onPlay = { selectedAlbum = albumName },
                    onShuffle = { onPlayShuffle(albumName, tracks) },
                    onTogglePin = { onTogglePinAlbum(albumName) }
                )
            }
        }
    }
}

@Composable
private fun ArtistsSubPage(
    state: PlayerUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayFromList: (Track, List<Track>, String) -> Unit
) {
    val theme = LocalAquaColors.current
    val entries = remember(state.artists) { state.artists.entries.toList() }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item { SubPageTopBar(title = "Артисты", onBack = onBack) }
        items(entries, key = { it.key }) { (artist, tracks) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPlayFromList(tracks.first(), tracks, artist) }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(theme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    val art = tracks.firstOrNull { it.albumArtUri != null }?.albumArtUri
                    if (art != null) {
                        AsyncImage(model = art, contentDescription = artist, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Icon(Icons.Rounded.Person, null, tint = theme.textSecondary)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(artist, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${tracks.size} треков", style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun SongsSubPage(
    state: PlayerUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayFromList: (Track, List<Track>, String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item { SubPageTopBar(title = "Песни", onBack = onBack) }
        items(state.allTracks, key = { it.id }) { track ->
            TrackListRow(
                track = track,
                isCurrent = state.currentTrack?.id == track.id,
                onClick = { onPlayFromList(track, state.allTracks, "Все песни") }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExplorerSubPage(
    state: PlayerUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayFromList: (Track, List<Track>, String) -> Unit,
    onPlayShuffle: (String, List<Track>) -> Unit,
    onTogglePinFolder: (FolderInfo) -> Unit
) {
    val theme = LocalAquaColors.current
    var selectedFolder by remember { mutableStateOf<FolderInfo?>(null) }

    if (selectedFolder != null) {
        val folder = selectedFolder!!
        val isPinned = state.pinnedItems.any { it.type == "FOLDER" && it.key == folder.path }
        var menuOpen by remember { mutableStateOf(false) }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding)
        ) {
            item {
                SubPageTopBar(
                    title = folder.name,
                    onBack = { selectedFolder = null },
                    trailing = {
                        Box {
                            TopCircleIconButton(Icons.Rounded.MoreHoriz, "Действия") { menuOpen = true }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Воспроизвести папку") },
                                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                                    onClick = {
                                        menuOpen = false
                                        if (folder.tracks.isNotEmpty()) onPlayFromList(folder.tracks.first(), folder.tracks, folder.name)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Перемешать папку") },
                                    leadingIcon = { Icon(Icons.Rounded.Shuffle, null) },
                                    onClick = {
                                        menuOpen = false
                                        onPlayShuffle(folder.name, folder.tracks)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isPinned) "Открепить" else "Закрепить") },
                                    leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                                    onClick = {
                                        menuOpen = false
                                        onTogglePinFolder(folder)
                                    }
                                )
                            }
                        }
                    }
                )
            }
            items(folder.tracks, key = { it.id }) { track ->
                TrackListRow(
                    track = track,
                    isCurrent = state.currentTrack?.id == track.id,
                    onClick = { onPlayFromList(track, folder.tracks, folder.name) }
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item { SubPageTopBar(title = "Папки", onBack = onBack) }
        items(state.folders, key = { it.path }) { folder ->
            val isPinned = state.pinnedItems.any { it.type == "FOLDER" && it.key == folder.path }
            var menuOpen by remember { mutableStateOf(false) }

            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { selectedFolder = folder },
                            onLongClick = { menuOpen = true }
                        )
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Folder, null, tint = theme.accent, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(folder.name, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${folder.tracks.size} треков", style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary)
                    }
                    if (isPinned) {
                        Icon(Icons.Rounded.PushPin, null, tint = theme.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Воспроизвести папку") },
                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                        onClick = {
                            menuOpen = false
                            if (folder.tracks.isNotEmpty()) onPlayFromList(folder.tracks.first(), folder.tracks, folder.name)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isPinned) "Открепить" else "Закрепить") },
                        leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                        onClick = {
                            menuOpen = false
                            onTogglePinFolder(folder)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSubPage(
    settings: AppSettings,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val theme = LocalAquaColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SubPageTopBar(title = "Настройки", onBack = onBack) }

        item {
            SettingsGroupHeader("ИНТЕРФЕЙС")
            GlassCard(
                modifier = Modifier.padding(horizontal = 20.dp),
                shape = RoundedCornerShape(if (theme.isM3) 26.dp else 18.dp)
            ) {
                Column {
                    SettingsDropdownRow(
                        icon = Icons.Rounded.Palette,
                        title = "Стиль интерфейса",
                        valueLabel = settings.uiStyle.label,
                        options = UiStyle.entries.map { it.label to { onUpdateSettings { s -> s.copy(uiStyle = it) } } }
                    )
                    SettingsDivider()
                    SettingsDropdownRow(
                        icon = Icons.Rounded.Contrast,
                        title = "Тема",
                        valueLabel = if (settings.isDarkTheme) "Тёмная" else "Светлая",
                        options = listOf(
                            "Тёмная" to { onUpdateSettings { it.copy(isDarkTheme = true) } },
                            "Светлая" to { onUpdateSettings { it.copy(isDarkTheme = false) } }
                        )
                    )
                    SettingsDivider()
                    SettingsDropdownRow(
                        icon = Icons.Rounded.Layers,
                        title = "Поверхности",
                        valueLabel = settings.glassMode.label,
                        options = GlassStyleMode.entries.map { it.label to { onUpdateSettings { s -> s.copy(glassMode = it) } } }
                    )
                    SettingsDivider()
                    SettingsDropdownRow(
                        icon = Icons.Rounded.Tune,
                        title = "Сила размытия",
                        valueLabel = settings.glassIntensity.label,
                        options = GlassIntensity.entries.map { it.label to { onUpdateSettings { s -> s.copy(glassIntensity = it) } } }
                    )
                    SettingsDivider()
                    SettingsDropdownRow(
                        icon = Icons.Rounded.Album,
                        title = "Экран Now Playing",
                        valueLabel = settings.nowPlayingStyle.label,
                        options = NowPlayingStyle.entries.map { it.label to { onUpdateSettings { s -> s.copy(nowPlayingStyle = it) } } }
                    )
                }
            }
        }

        item {
            SettingsGroupHeader("ЗВУК И КАЧЕСТВО")
            GlassCard(
                modifier = Modifier.padding(horizontal = 20.dp),
                shape = RoundedCornerShape(if (theme.isM3) 26.dp else 18.dp)
            ) {
                Column {
                    SettingsToggleRow(
                        icon = Icons.Rounded.GraphicEq,
                        title = "Оригинальное качество (Lossless)",
                        subtitle = "Приоритет FLAC/WAV/ALAC и отключение DSP",
                        checked = settings.losslessPriority,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(losslessPriority = it) } }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.PlayArrow,
                        title = "Бесшовное воспроизведение",
                        subtitle = "Переход между треками без пауз",
                        checked = settings.gaplessPlayback,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(gaplessPlayback = it) } }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.HighQuality,
                        title = "Бейдж формата",
                        subtitle = "Показывать Hi-Res / MP3 / FLAC в плеере",
                        checked = settings.showFormatBadge,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(showFormatBadge = it) } }
                    )
                }
            }
        }

        item {
            SettingsGroupHeader("УПРАВЛЕНИЕ")
            GlassCard(
                modifier = Modifier.padding(horizontal = 20.dp),
                shape = RoundedCornerShape(if (theme.isM3) 26.dp else 18.dp)
            ) {
                Column {
                    SettingsToggleRow(
                        icon = Icons.Rounded.VolumeUp,
                        title = "Регулятор громкости",
                        subtitle = "Показывать ползунок громкости в Now Playing",
                        checked = settings.showVolumeSlider,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(showVolumeSlider = it) } }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Swipe,
                        title = "Свайп влево/вправо по обложке",
                        subtitle = "Переключение треков жестом",
                        checked = settings.swipeGestures,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(swipeGestures = it) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupHeader(text: String) {
    val theme = LocalAquaColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.6.sp),
        color = theme.textSecondary,
        modifier = Modifier.padding(horizontal = 32.dp, vertical = 6.dp)
    )
}

@Composable
private fun SettingsDivider() {
    val theme = LocalAquaColors.current
    HorizontalDivider(
        modifier = Modifier.padding(start = 62.dp, end = 16.dp),
        thickness = theme.borderWidth,
        color = theme.hairlineBorder
    )
}

@Composable
private fun SettingsDropdownRow(
    icon: ImageVector,
    title: String,
    valueLabel: String,
    options: List<Pair<String, () -> Unit>>
) {
    val theme = LocalAquaColors.current
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = true }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(if (theme.isM3) 10.dp else 8.dp))
                .background(if (theme.isM3) theme.accentContainer else theme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = if (theme.isM3) theme.onAccentContainer else theme.textPrimary, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = theme.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Box {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textSecondary
                )
                Spacer(Modifier.width(2.dp))
                Icon(Icons.Rounded.UnfoldMore, null, tint = theme.textSecondary, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (label, action) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            expanded = false
                            action()
                        }
                    )
                }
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
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(if (theme.isM3) 10.dp else 8.dp))
                .background(if (theme.isM3) theme.accentContainer else theme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = if (theme.isM3) theme.onAccentContainer else theme.textPrimary, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = theme.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = theme.textSecondary)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = theme.onAccent,
                checkedTrackColor = theme.accent
            )
        )
    }
}

@Composable
private fun SubPageTopBar(
    title: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val theme = LocalAquaColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, "Назад", tint = theme.textPrimary, modifier = Modifier.size(18.dp))
                Text("Назад", style = MaterialTheme.typography.bodyLarge, color = theme.textPrimary)
            }
            Spacer(Modifier.weight(1f))
            trailing?.invoke()
        }
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            color = theme.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun TopCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val theme = LocalAquaColors.current
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(theme.surfaceContainerHighest)
            .border(theme.borderWidth, theme.hairlineBorder, CircleShape)
            .bounceClick(0.9f, onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = theme.textPrimary, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SectionHeader(title: String) {
    val theme = LocalAquaColors.current
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = theme.textPrimary,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumShelfCard(
    albumName: String,
    tracks: List<Track>,
    isPinned: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onTogglePin: () -> Unit
) {
    val theme = LocalAquaColors.current
    var menuOpen by remember { mutableStateOf(false) }

    Box {
        Column(
            modifier = Modifier
                .width(138.dp)
                .combinedClickable(
                    onClick = onPlay,
                    onLongClick = { menuOpen = true }
                )
        ) {
            SquareArtwork(track = tracks.first(), size = 138.dp, radius = if (theme.isM3) 22.dp else 14.dp)
            Spacer(Modifier.height(6.dp))
            Text(albumName, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(tracks.first().artist, style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(text = { Text("Воспроизвести") }, leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) }, onClick = { menuOpen = false; onPlay() })
            DropdownMenuItem(text = { Text("Перемешать") }, leadingIcon = { Icon(Icons.Rounded.Shuffle, null) }, onClick = { menuOpen = false; onShuffle() })
            DropdownMenuItem(text = { Text(if (isPinned) "Открепить" else "Закрепить") }, leadingIcon = { Icon(Icons.Rounded.PushPin, null) }, onClick = { menuOpen = false; onTogglePin() })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumGridItem(
    albumName: String,
    tracks: List<Track>,
    isPinned: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onTogglePin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalAquaColors.current
    var menuOpen by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier.combinedClickable(
                onClick = onPlay,
                onLongClick = { menuOpen = true }
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(if (theme.isM3) 22.dp else 14.dp))
                    .background(theme.surfaceContainerHighest)
                    .border(theme.borderWidth, theme.hairlineBorder, RoundedCornerShape(if (theme.isM3) 22.dp else 14.dp))
            ) {
                val art = tracks.firstOrNull { it.albumArtUri != null }?.albumArtUri
                if (art != null) {
                    AsyncImage(model = art, contentDescription = albumName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.Album, null, tint = theme.textSecondary, modifier = Modifier.align(Alignment.Center).size(42.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(albumName, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(tracks.firstOrNull()?.artist ?: "", style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(text = { Text("Воспроизвести") }, leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) }, onClick = { menuOpen = false; onPlay() })
            DropdownMenuItem(text = { Text("Перемешать") }, leadingIcon = { Icon(Icons.Rounded.Shuffle, null) }, onClick = { menuOpen = false; onShuffle() })
            DropdownMenuItem(text = { Text(if (isPinned) "Открепить" else "Закрепить") }, leadingIcon = { Icon(Icons.Rounded.PushPin, null) }, onClick = { menuOpen = false; onTogglePin() })
        }
    }
}

@Composable
private fun TrackListRow(
    track: Track,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val theme = LocalAquaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SquareArtwork(track = track, size = 48.dp, radius = if (theme.isM3) 14.dp else 10.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium),
                color = if (isCurrent) theme.accent else theme.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = theme.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = formatDuration(track.durationMs),
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = theme.textSecondary
        )
    }
}

@Composable
private fun SquareArtwork(track: Track, size: Dp, radius: Dp) {
    val theme = LocalAquaColors.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(theme.surfaceContainerHighest)
            .border(theme.borderWidth, theme.hairlineBorder, RoundedCornerShape(radius)),
        contentAlignment = Alignment.Center
    ) {
        if (track.albumArtUri != null) {
            AsyncImage(model = track.albumArtUri, contentDescription = track.album, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Rounded.MusicNote, null, tint = theme.textSecondary, modifier = Modifier.size(size * 0.42f))
        }
    }
}

@Composable
private fun CollageArt(tracks: List<Track>) {
    val arts = remember(tracks) { tracks.mapNotNull { it.albumArtUri }.distinct().take(4) }
    val theme = LocalAquaColors.current
    if (arts.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.MusicNote, null, tint = theme.textSecondary, modifier = Modifier.size(36.dp))
        }
    } else if (arts.size < 4) {
        AsyncImage(model = arts.first(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.weight(1f)) {
                AsyncImage(model = arts[0], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
                AsyncImage(model = arts[1], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
            }
            Row(modifier = Modifier.weight(1f)) {
                AsyncImage(model = arts[2], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
                AsyncImage(model = arts[3], contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
            }
        }
    }
}
