package com.aqualunatic.player.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import com.aqualunatic.player.data.MusicRepository
import com.aqualunatic.player.model.FolderInfo
import com.aqualunatic.player.model.Playlist
import com.aqualunatic.player.model.Track
import com.aqualunatic.player.service.PlaybackService
import com.aqualunatic.player.ui.components.ACCENT_MONOCHROME
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class GlassLevel(val label: String) {
    TRANSPARENT("Прозрачный"),
    STANDARD("Стандартный"),
    FROSTED("Матовый")
}

enum class NowPlayingStyle(val label: String) {
    NEW("Новый"),
    CLASSIC("Классик")
}

enum class AppTab {
    QUEUE, PLAYLISTS, ARTISTS, ALBUMS, EXPLORER, SETTINGS
}

data class AppSettings(
    val isDarkTheme: Boolean = true,
    val glassLevel: GlassLevel = GlassLevel.TRANSPARENT,
    val nowPlayingStyle: NowPlayingStyle = NowPlayingStyle.NEW,
    val accentColorHex: Long = ACCENT_MONOCHROME,
    val dynamicBackground: Boolean = false,
    val swipeGestures: Boolean = false,
    val showVolumeSlider: Boolean = false
)

data class AmbientColors(
    val primary: Color = Color(0xFF0A4D68),
    val secondary: Color = Color(0xFF05BFDB),
    val tertiary: Color = Color(0xFF1B1A55),
    val artworkTop: Color = Color(0xFF101522),
    val artworkBottom: Color = Color(0xFF121826)
)

data class PlaybackProgress(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

data class PlayerUiState(
    val allTracks: List<Track> = emptyList(),
    val queueTracks: List<Track> = emptyList(),
    val queueTitle: String = "Очередь",
    val playlists: List<Playlist> = emptyList(),
    val favoriteIds: Set<Long> = emptySet(),
    val activeTab: AppTab = AppTab.QUEUE,
    val searchVisible: Boolean = false,
    val searchQuery: String = "",
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val ambientColors: AmbientColors = AmbientColors(),
    val settings: AppSettings = AppSettings(),
    val isLoading: Boolean = false
) {
    val filteredQueue: List<Track>
        get() = if (searchQuery.isBlank()) queueTracks else queueTracks.filter {
            it.title.contains(searchQuery, true) ||
                it.artist.contains(searchQuery, true) ||
                it.album.contains(searchQuery, true)
        }

    val folders: List<FolderInfo>
        get() = allTracks.groupBy { it.folderPath }.map { (path, list) ->
            FolderInfo(path = path, name = list.first().folderName, tracks = list)
        }.sortedBy { it.name.lowercase() }

    val artists: Map<String, List<Track>>
        get() = allTracks.groupBy { it.artist }.toSortedMap(String.CASE_INSENSITIVE_ORDER)

    val albums: Map<String, List<Track>>
        get() = allTracks.groupBy { it.album }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
}

class PlayerViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("aqualunatic_prefs", Context.MODE_PRIVATE)
    private val repo = MusicRepository(app)
    private val _uiState = MutableStateFlow(PlayerUiState(settings = loadSettings(), favoriteIds = loadFavorites(), playlists = loadPlaylists()))
    val uiState = _uiState.asStateFlow()

    private val _progress = MutableStateFlow(PlaybackProgress())
    val progress = _progress.asStateFlow()

    private var future: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    init {
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        future = MediaController.Builder(app, token).buildAsync()
        future?.addListener({
            controller = future?.get()?.also { ctrl ->
                ctrl.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _uiState.update { it.copy(isPlaying = isPlaying) }
                    }
                    override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
                        val id = item?.mediaId?.toLongOrNull()
                        val track = _uiState.value.allTracks.find { it.id == id }
                        _uiState.update { it.copy(currentTrack = track) }
                        _progress.value = PlaybackProgress(
                            positionMs = ctrl.currentPosition.coerceAtLeast(0L),
                            durationMs = ctrl.duration.coerceAtLeast(track?.durationMs ?: 0L)
                        )
                        track?.let(::extractPalette)
                    }
                    override fun onShuffleModeEnabledChanged(enabled: Boolean) {
                        _uiState.update { it.copy(shuffleEnabled = enabled) }
                    }
                    override fun onRepeatModeChanged(mode: Int) {
                        _uiState.update { it.copy(repeatMode = mode) }
                    }
                })
            }
        }, MoreExecutors.directExecutor())

        viewModelScope.launch {
            while (true) {
                controller?.let { ctrl ->
                    if (ctrl.isPlaying) {
                        _progress.value = PlaybackProgress(
                            positionMs = ctrl.currentPosition.coerceAtLeast(0L),
                            durationMs = ctrl.duration.coerceAtLeast(_uiState.value.currentTrack?.durationMs ?: 0L)
                        )
                    }
                }
                delay(250)
            }
        }
    }

    fun loadLibrary() = viewModelScope.launch {
        _uiState.update { it.copy(isLoading = true) }
        val loaded = repo.loadTracks()
        _uiState.update { s ->
            val activeId = controller?.currentMediaItem?.mediaId?.toLongOrNull()
            val q = if (s.queueTracks.isEmpty()) loaded else s.queueTracks
            s.copy(
                allTracks = loaded,
                queueTracks = q,
                currentTrack = s.currentTrack ?: loaded.find { it.id == activeId },
                isLoading = false
            )
        }
    }

    fun selectTab(tab: AppTab) = _uiState.update {
        it.copy(
            activeTab = tab,
            searchVisible = if (tab != AppTab.QUEUE) false else it.searchVisible,
            searchQuery = if (tab != AppTab.QUEUE) "" else it.searchQuery
        )
    }

    fun toggleSearch() = _uiState.update {
        it.copy(searchVisible = !it.searchVisible, searchQuery = if (it.searchVisible) "" else it.searchQuery)
    }

    fun updateSearch(q: String) = _uiState.update { it.copy(searchQuery = q) }

    fun playFromList(track: Track, list: List<Track>, title: String = "Очередь") {
        val ctrl = controller ?: return
        val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        val items = list.map { t ->
            MediaItem.Builder().setMediaId(t.id.toString()).setUri(t.contentUri).setMediaMetadata(
                MediaMetadata.Builder().setTitle(t.title).setArtist(t.artist)
                    .setAlbumTitle(t.album).setArtworkUri(t.albumArtUri).build()
            ).build()
        }
        ctrl.setMediaItems(items, idx, 0L)
        ctrl.prepare()
        ctrl.play()
        _uiState.update { it.copy(queueTracks = list, queueTitle = title, currentTrack = track) }
        _progress.value = PlaybackProgress(0L, track.durationMs)
        extractPalette(track)
    }

    fun toggleFavorite(trackId: Long) {
        _uiState.update { state ->
            val next = if (trackId in state.favoriteIds) state.favoriteIds - trackId else state.favoriteIds + trackId
            prefs.edit().putStringSet("favorites", next.map { it.toString() }.toSet()).apply()
            state.copy(favoriteIds = next)
        }
    }

    fun addTracksToPlaylist(playlistName: String, tracks: List<Track>) {
        if (playlistName.isBlank() || tracks.isEmpty()) return
        val ids = tracks.map { it.id }
        _uiState.update { state ->
            val existing = state.playlists.find { it.name.equals(playlistName.trim(), ignoreCase = true) }
            val updated = if (existing != null) {
                state.playlists.map {
                    if (it.id == existing.id) it.copy(trackIds = (it.trackIds + ids).distinct()) else it
                }
            } else {
                state.playlists + Playlist(id = System.currentTimeMillis().toString(), name = playlistName.trim(), trackIds = ids)
            }
            savePlaylists(updated)
            state.copy(playlists = updated)
        }
    }

    fun deletePlaylist(playlistId: String) {
        _uiState.update { state ->
            val updated = state.playlists.filterNot { it.id == playlistId }
            savePlaylists(updated)
            state.copy(playlists = updated)
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _uiState.update { state ->
            val next = transform(state.settings)
            prefs.edit()
                .putBoolean("dark_theme", next.isDarkTheme)
                .putString("glass_level", next.glassLevel.name)
                .putString("np_style", next.nowPlayingStyle.name)
                .putLong("accent_hex", next.accentColorHex)
                .putBoolean("dynamic_bg", next.dynamicBackground)
                .putBoolean("swipe_gestures", next.swipeGestures)
                .putBoolean("show_volume", next.showVolumeSlider)
                .apply()
            state.copy(settings = next)
        }
    }

    fun togglePlayPause() { controller?.let { if (it.isPlaying) it.pause() else it.play() } }
    fun next() { controller?.seekToNextMediaItem() }
    fun previous() { controller?.let { if (it.currentPosition > 3000) it.seekTo(0L) else it.seekToPreviousMediaItem() } }
    fun seekTo(ms: Long) {
        controller?.seekTo(ms)
        _progress.update { it.copy(positionMs = ms) }
    }
    fun toggleShuffle() { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } }
    fun cycleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    private fun extractPalette(track: Track) {
        val uri = track.albumArtUri ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                    val bmp = BitmapFactory.decodeStream(stream) ?: return@use
                    val p = Palette.from(bmp).generate()
                    val topColor = averageStripColor(bmp, 0, (bmp.height * 0.1f).toInt().coerceAtLeast(1))
                    val bottomStart = (bmp.height * 0.90f).toInt().coerceIn(0, (bmp.height - 1).coerceAtLeast(0))
                    val bottomColor = averageStripColor(bmp, bottomStart, (bmp.height - bottomStart).coerceAtLeast(1))

                    _uiState.update {
                        it.copy(
                            ambientColors = AmbientColors(
                                primary = Color(p.getDominantColor(0xFF0A4D68.toInt())),
                                secondary = Color(p.getVibrantColor(0xFF05BFDB.toInt())),
                                tertiary = Color(p.getDarkMutedColor(0xFF1B1A55.toInt())),
                                artworkTop = Color(topColor),
                                artworkBottom = Color(bottomColor)
                            )
                        )
                    }
                }
            }
        }
    }

    private fun averageStripColor(bmp: Bitmap, startY: Int, height: Int): Int {
        val endY = (startY + height).coerceAtMost(bmp.height)
        var r = 0L; var g = 0L; var b = 0L; var count = 0L
        val stepX = (bmp.width / 24).coerceAtLeast(1)
        val stepY = ((endY - startY) / 8).coerceAtLeast(1)
        var y = startY
        while (y < endY) {
            var x = 0
            while (x < bmp.width) {
                val px = bmp.getPixel(x, y)
                r += android.graphics.Color.red(px)
                g += android.graphics.Color.green(px)
                b += android.graphics.Color.blue(px)
                count++
                x += stepX
            }
            y += stepY
        }
        if (count == 0L) return 0xFF121826.toInt()
        return android.graphics.Color.rgb((r / count).toInt(), (g / count).toInt(), (b / count).toInt())
    }

    private fun loadSettings() = AppSettings(
        isDarkTheme = prefs.getBoolean("dark_theme", true),
        glassLevel = runCatching { GlassLevel.valueOf(prefs.getString("glass_level", GlassLevel.TRANSPARENT.name)!!) }.getOrDefault(GlassLevel.TRANSPARENT),
        nowPlayingStyle = runCatching { NowPlayingStyle.valueOf(prefs.getString("np_style", NowPlayingStyle.NEW.name)!!) }.getOrDefault(NowPlayingStyle.NEW),
        accentColorHex = prefs.getLong("accent_hex", ACCENT_MONOCHROME),
        dynamicBackground = prefs.getBoolean("dynamic_bg", false),
        swipeGestures = prefs.getBoolean("swipe_gestures", false),
        showVolumeSlider = prefs.getBoolean("show_volume", false)
    )

    private fun loadFavorites(): Set<Long> =
        prefs.getStringSet("favorites", emptySet())?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()

    private fun loadPlaylists(): List<Playlist> {
        val raw = prefs.getString("playlists_v1", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 3) null else Playlist(
                id = parts[0],
                name = parts[1],
                trackIds = parts[2].split(",").mapNotNull { it.toLongOrNull() }
            )
        }
    }

    private fun savePlaylists(list: List<Playlist>) {
        val serialized = list.joinToString(System.lineSeparator()) { p ->
            "${p.id}|${p.name.replace("|", " ")}|${p.trackIds.joinToString(",")}"
        }
        prefs.edit().putString("playlists_v1", serialized).apply()
    }

    override fun onCleared() {
        future?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
