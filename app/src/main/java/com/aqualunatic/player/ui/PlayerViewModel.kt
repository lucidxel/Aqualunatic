package com.aqualunatic.player.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.SystemClock
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import com.aqualunatic.player.data.MusicRepository
import com.aqualunatic.player.model.FolderInfo
import com.aqualunatic.player.model.Playlist
import com.aqualunatic.player.model.Track
import com.aqualunatic.player.service.PlaybackService
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val PIN_SEPARATOR = '\t'
private const val PLAYLIST_SEPARATOR = '|'

enum class UiStyle(val label: String) {
    APPLE("Apple Music"),
    M3_EXPRESSIVE("Material 3 Expressive")
}

enum class GlassStyleMode(val label: String) {
    BLUR("Матовый (Blur)"),
    LIQUID_GLASS("Liquid Glass")
}

enum class GlassIntensity(val label: String) {
    LOW("Лёгкий"),
    HIGH("Сильный")
}

enum class NowPlayingStyle(val label: String) {
    NEW("Новый"),
    CLASSIC("Классик")
}

enum class AppTab {
    HOME, QUEUE, LIBRARY, SEARCH
}

enum class LibrarySubPage {
    NONE, PLAYLISTS, ARTISTS, ALBUMS, SONGS, EXPLORER, SETTINGS
}

data class PinnedItem(
    val type: String,
    val key: String,
    val title: String
)

data class AppSettings(
    val uiStyle: UiStyle = UiStyle.APPLE,
    val isDarkTheme: Boolean = true,
    val glassMode: GlassStyleMode = GlassStyleMode.BLUR,
    val glassIntensity: GlassIntensity = GlassIntensity.HIGH,
    val nowPlayingStyle: NowPlayingStyle = NowPlayingStyle.NEW,
    val swipeGestures: Boolean = false,
    val showVolumeSlider: Boolean = false,
    val losslessPriority: Boolean = true,
    val gaplessPlayback: Boolean = true,
    val showFormatBadge: Boolean = true
)

data class AmbientColors(
    val primary: Color = Color(0xFF1C1C1E),
    val secondary: Color = Color(0xFF2C2C2E),
    val tertiary: Color = Color(0xFF141416),
    val artworkTop: Color = Color(0xFF111114),
    val artworkBottom: Color = Color(0xFF0A0A0C)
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
    val recentTrackIds: List<Long> = emptyList(),
    val pinnedItems: List<PinnedItem> = emptyList(),
    val homeGradientSeed: Int = Random.nextInt(),
    val folders: List<FolderInfo> = emptyList(),
    val artists: Map<String, List<Track>> = emptyMap(),
    val albums: Map<String, List<Track>> = emptyMap(),
    val activeTab: AppTab = AppTab.HOME,
    val activeSubPage: LibrarySubPage = LibrarySubPage.NONE,
    val searchQuery: String = "",
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val ambientColors: AmbientColors = AmbientColors(),
    val settings: AppSettings = AppSettings(),
    val isLoading: Boolean = false
)

class PlayerViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("aqualunatic_prefs", Context.MODE_PRIVATE)
    private val repo = MusicRepository(app)
    private val _uiState = MutableStateFlow(
        PlayerUiState(
            settings = loadSettings(),
            favoriteIds = loadFavorites(),
            playlists = loadPlaylists(),
            recentTrackIds = loadRecentIds(),
            pinnedItems = loadPinnedItems(),
            homeGradientSeed = Random.nextInt()
        )
    )
    val uiState = _uiState.asStateFlow()

    private val _progress = MutableStateFlow(PlaybackProgress())
    val progress = _progress.asStateFlow()

    private var future: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var lastSeekAtMs: Long = 0L

    private fun isEffectivelyPlaying(ctrl: MediaController): Boolean {
        return ctrl.isPlaying || (ctrl.playWhenReady && ctrl.playbackState == Player.STATE_BUFFERING)
    }

    init {
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        future = MediaController.Builder(app, token).buildAsync()
        future?.addListener({
            runCatching { future?.get() }.getOrNull()?.let { ctrl ->
                controller = ctrl
                applyAudioSettings(ctrl, _uiState.value.settings)
                val savedShuffle = prefs.getBoolean("shuffle_enabled", false)
                val savedRepeat = prefs.getInt("repeat_mode", Player.REPEAT_MODE_OFF)
                if (!ctrl.isPlaying && ctrl.currentMediaItem == null) {
                    ctrl.shuffleModeEnabled = savedShuffle
                    ctrl.repeatMode = savedRepeat
                }
                val activeId = ctrl.currentMediaItem?.mediaId?.toLongOrNull()
                    ?: prefs.getLong("last_track_id", -1L).takeIf { it > 0L }
                val activeTrack = _uiState.value.allTracks.find { it.id == activeId }
                _uiState.update { s ->
                    s.copy(
                        isPlaying = isEffectivelyPlaying(ctrl),
                        shuffleEnabled = if (ctrl.isPlaying || ctrl.currentMediaItem != null) ctrl.shuffleModeEnabled else savedShuffle,
                        repeatMode = if (ctrl.isPlaying || ctrl.currentMediaItem != null) ctrl.repeatMode else savedRepeat,
                        currentTrack = s.currentTrack ?: activeTrack
                    )
                }
                if (activeTrack != null) {
                    _progress.value = PlaybackProgress(
                        positionMs = ctrl.currentPosition.coerceAtLeast(0L),
                        durationMs = ctrl.duration.coerceAtLeast(activeTrack.durationMs)
                    )
                    extractPalette(activeTrack)
                }
                ctrl.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _uiState.update { it.copy(isPlaying = isEffectivelyPlaying(ctrl)) }
                    }
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        _uiState.update { it.copy(isPlaying = isEffectivelyPlaying(ctrl)) }
                    }
                    override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
                        val id = item?.mediaId?.toLongOrNull()
                        val track = _uiState.value.allTracks.find { it.id == id }
                        if (track != null) {
                            prefs.edit().putLong("last_track_id", track.id).apply()
                            recordRecent(track.id)
                        }
                        _uiState.update { it.copy(currentTrack = track) }
                        _progress.value = PlaybackProgress(
                            positionMs = ctrl.currentPosition.coerceAtLeast(0L),
                            durationMs = ctrl.duration.coerceAtLeast(track?.durationMs ?: 0L)
                        )
                        track?.let(::extractPalette)
                    }
                    override fun onShuffleModeEnabledChanged(enabled: Boolean) {
                        prefs.edit().putBoolean("shuffle_enabled", enabled).apply()
                        _uiState.update { it.copy(shuffleEnabled = enabled) }
                    }
                    override fun onRepeatModeChanged(mode: Int) {
                        prefs.edit().putInt("repeat_mode", mode).apply()
                        _uiState.update { it.copy(repeatMode = mode) }
                    }
                })
            }
        }, MoreExecutors.directExecutor())

        viewModelScope.launch {
            while (true) {
                controller?.let { ctrl ->
                    val sinceSeek = SystemClock.elapsedRealtime() - lastSeekAtMs
                    if (ctrl.isPlaying && sinceSeek > 450L) {
                        val pos = ctrl.currentPosition.coerceAtLeast(0L)
                        val dur = ctrl.duration.coerceAtLeast(_uiState.value.currentTrack?.durationMs ?: 0L)
                        val prev = _progress.value
                        if (pos != prev.positionMs || dur != prev.durationMs) {
                            _progress.value = PlaybackProgress(positionMs = pos, durationMs = dur)
                        }
                    }
                }
                delay(200)
            }
        }
    }

    fun loadLibrary() = viewModelScope.launch {
        _uiState.update { it.copy(isLoading = true) }
        val loaded = repo.loadTracks()
        val folders = loaded.groupBy { it.folderPath }.map { (path, list) ->
            FolderInfo(path = path, name = list.first().folderName, tracks = list)
        }.sortedBy { it.name.lowercase() }
        val artists = loaded.groupBy { it.artist }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
        val albums = loaded.groupBy { it.album }.toSortedMap(String.CASE_INSENSITIVE_ORDER)

        _uiState.update { s ->
            val activeId = controller?.currentMediaItem?.mediaId?.toLongOrNull()
                ?: prefs.getLong("last_track_id", -1L).takeIf { it > 0L }
            val q = if (s.queueTracks.isEmpty()) loaded else s.queueTracks
            val current = s.currentTrack ?: loaded.find { it.id == activeId }
            current?.let(::extractPalette)
            s.copy(
                allTracks = loaded,
                queueTracks = q,
                folders = folders,
                artists = artists,
                albums = albums,
                currentTrack = current,
                isLoading = false
            )
        }
    }

    fun selectTab(tab: AppTab) = _uiState.update {
        it.copy(activeTab = tab, activeSubPage = LibrarySubPage.NONE)
    }

    fun openSubPage(page: LibrarySubPage) = _uiState.update {
        it.copy(activeSubPage = page)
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
        applyAudioSettings(ctrl, _uiState.value.settings)
        ctrl.setMediaItems(items, idx, 0L)
        ctrl.prepare()
        ctrl.play()
        prefs.edit().putLong("last_track_id", track.id).apply()
        recordRecent(track.id)
        _uiState.update { it.copy(queueTracks = list, queueTitle = title, currentTrack = track) }
        _progress.value = PlaybackProgress(0L, track.durationMs)
        extractPalette(track)
    }

    fun playShuffleMix(title: String = "Случайный микс", source: List<Track> = _uiState.value.allTracks) {
        if (source.isEmpty()) return
        val shuffled = source.shuffled()
        playFromList(shuffled.first(), shuffled, title)
    }

    private fun recordRecent(trackId: Long) {
        _uiState.update { s ->
            val updated = (listOf(trackId) + s.recentTrackIds.filterNot { it == trackId }).take(25)
            prefs.edit().putString("recent_ids", updated.joinToString(",")).apply()
            s.copy(recentTrackIds = updated)
        }
    }

    fun isAlbumPinned(albumName: String): Boolean =
        _uiState.value.pinnedItems.any { it.type == "ALBUM" && it.key == albumName }

    fun isFolderPinned(folderPath: String): Boolean =
        _uiState.value.pinnedItems.any { it.type == "FOLDER" && it.key == folderPath }

    fun isPlaylistPinned(playlistId: String): Boolean =
        _uiState.value.pinnedItems.any { it.type == "PLAYLIST" && it.key == playlistId }

    fun togglePinAlbum(albumName: String) {
        togglePinItem(PinnedItem(type = "ALBUM", key = albumName, title = albumName))
    }

    fun togglePinFolder(folder: FolderInfo) {
        togglePinItem(PinnedItem(type = "FOLDER", key = folder.path, title = folder.name))
    }

    fun togglePinPlaylist(playlist: Playlist) {
        togglePinItem(PinnedItem(type = "PLAYLIST", key = playlist.id, title = playlist.name))
    }

    fun removePinnedItem(item: PinnedItem) {
        _uiState.update { s ->
            val updated = s.pinnedItems.filterNot { it.type == item.type && it.key == item.key }
            savePinnedItems(updated)
            s.copy(pinnedItems = updated)
        }
    }

    private fun togglePinItem(item: PinnedItem) {
        _uiState.update { s ->
            val exists = s.pinnedItems.any { it.type == item.type && it.key == item.key }
            val updated = if (exists) {
                s.pinnedItems.filterNot { it.type == item.type && it.key == item.key }
            } else {
                s.pinnedItems + item
            }
            savePinnedItems(updated)
            s.copy(pinnedItems = updated)
        }
    }

    fun toggleFavorite(trackId: Long) {
        _uiState.update { state ->
            val next = if (trackId in state.favoriteIds) state.favoriteIds - trackId else state.favoriteIds + trackId
            prefs.edit().putStringSet("favorites", next.map { it.toString() }.toSet()).apply()
            state.copy(favoriteIds = next)
        }
    }

    fun createEmptyPlaylist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        _uiState.update { state ->
            if (state.playlists.any { it.name.equals(trimmed, ignoreCase = true) }) state
            else {
                val updated = state.playlists + Playlist(
                    id = System.currentTimeMillis().toString(),
                    name = trimmed,
                    trackIds = emptyList()
                )
                savePlaylists(updated)
                state.copy(playlists = updated)
            }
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
            val updatedPins = state.pinnedItems.filterNot { it.type == "PLAYLIST" && it.key == playlistId }
            savePlaylists(updated)
            savePinnedItems(updatedPins)
            state.copy(playlists = updated, pinnedItems = updatedPins)
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _uiState.update { state ->
            val next = transform(state.settings)
            prefs.edit()
                .putString("ui_style", next.uiStyle.name)
                .putBoolean("dark_theme", next.isDarkTheme)
                .putString("glass_mode", next.glassMode.name)
                .putString("glass_intensity", next.glassIntensity.name)
                .putString("np_style", next.nowPlayingStyle.name)
                .putBoolean("swipe_gestures", next.swipeGestures)
                .putBoolean("show_volume", next.showVolumeSlider)
                .putBoolean("lossless_priority", next.losslessPriority)
                .putBoolean("gapless_playback", next.gaplessPlayback)
                .putBoolean("show_format_badge", next.showFormatBadge)
                .apply()
            controller?.let { applyAudioSettings(it, next) }
            state.copy(settings = next)
        }
    }

    private fun applyAudioSettings(ctrl: MediaController, settings: AppSettings) {
        val offloadMode = if (settings.losslessPriority) {
            TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
        } else {
            TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED
        }
        val offloadPrefs = TrackSelectionParameters.AudioOffloadPreferences.Builder()
            .setAudioOffloadMode(offloadMode)
            .setIsGaplessSupportRequired(settings.gaplessPlayback)
            .build()
        runCatching {
            ctrl.trackSelectionParameters = ctrl.trackSelectionParameters.buildUpon()
                .setAudioOffloadPreferences(offloadPrefs)
                .build()
        }
    }

    fun togglePlayPause() { controller?.let { if (it.isPlaying) it.pause() else it.play() } }
    fun next() { controller?.seekToNextMediaItem() }
    fun previous() { controller?.let { if (it.currentPosition > 3000) it.seekTo(0L) else it.seekToPreviousMediaItem() } }
    fun seekTo(ms: Long) {
        lastSeekAtMs = SystemClock.elapsedRealtime()
        _progress.update { it.copy(positionMs = ms.coerceAtLeast(0L)) }
        controller?.seekTo(ms.coerceAtLeast(0L))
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
    fun setRepeatMode(mode: Int) {
        controller?.repeatMode = mode
    }

    private fun extractPalette(track: Track) {
        val uri = track.albumArtUri ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val resolver = getApplication<Application>().contentResolver
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
                var sample = 1
                while (maxDim / sample > 160) sample *= 2

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@launch

                try {
                    val p = Palette.from(bmp).maximumColorCount(12).generate()
                    val topColor = averageStripColor(bmp, 0, (bmp.height * 0.1f).toInt().coerceAtLeast(1))
                    val bottomStart = (bmp.height * 0.90f).toInt().coerceIn(0, (bmp.height - 1).coerceAtLeast(0))
                    val bottomColor = averageStripColor(bmp, bottomStart, (bmp.height - bottomStart).coerceAtLeast(1))

                    _uiState.update {
                        it.copy(
                            ambientColors = AmbientColors(
                                primary = Color(p.getDominantColor(0xFF1C1C1E.toInt())),
                                secondary = Color(p.getVibrantColor(0xFF2C2C2E.toInt())),
                                tertiary = Color(p.getDarkMutedColor(0xFF141416.toInt())),
                                artworkTop = Color(topColor),
                                artworkBottom = Color(bottomColor)
                            )
                        )
                    }
                } finally {
                    bmp.recycle()
                }
            }
        }
    }

    private fun averageStripColor(bmp: Bitmap, startY: Int, height: Int): Int {
        val endY = (startY + height).coerceAtMost(bmp.height)
        var r = 0L; var g = 0L; var b = 0L; var count = 0L
        val stepX = (bmp.width / 16).coerceAtLeast(1)
        val stepY = ((endY - startY) / 6).coerceAtLeast(1)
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
        if (count == 0L) return 0xFF111114.toInt()
        return android.graphics.Color.rgb((r / count).toInt(), (g / count).toInt(), (b / count).toInt())
    }

    private fun loadSettings() = AppSettings(
        uiStyle = runCatching {
            UiStyle.valueOf(prefs.getString("ui_style", UiStyle.APPLE.name)!!)
        }.getOrDefault(UiStyle.APPLE),
        isDarkTheme = prefs.getBoolean("dark_theme", true),
        glassMode = runCatching {
            GlassStyleMode.valueOf(prefs.getString("glass_mode", GlassStyleMode.BLUR.name)!!)
        }.getOrDefault(GlassStyleMode.BLUR),
        glassIntensity = runCatching {
            GlassIntensity.valueOf(prefs.getString("glass_intensity", GlassIntensity.HIGH.name)!!)
        }.getOrDefault(GlassIntensity.HIGH),
        nowPlayingStyle = runCatching {
            NowPlayingStyle.valueOf(prefs.getString("np_style", NowPlayingStyle.NEW.name)!!)
        }.getOrDefault(NowPlayingStyle.NEW),
        swipeGestures = prefs.getBoolean("swipe_gestures", false),
        showVolumeSlider = prefs.getBoolean("show_volume", false),
        losslessPriority = prefs.getBoolean("lossless_priority", true),
        gaplessPlayback = prefs.getBoolean("gapless_playback", true),
        showFormatBadge = prefs.getBoolean("show_format_badge", true)
    )

    private fun loadFavorites(): Set<Long> =
        prefs.getStringSet("favorites", emptySet())?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()

    private fun loadRecentIds(): List<Long> =
        prefs.getString("recent_ids", "")
            ?.split(",")
            ?.mapNotNull { it.toLongOrNull() }
            ?: emptyList()

    private fun loadPinnedItems(): List<PinnedItem> {
        val raw = prefs.getString("pinned_v1", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val parts = line.split(PIN_SEPARATOR)
            if (parts.size < 3) null else PinnedItem(parts[0], parts[1], parts[2])
        }
    }

    private fun savePinnedItems(items: List<PinnedItem>) {
        val sep = PIN_SEPARATOR.toString()
        val serialized = items.joinToString(System.lineSeparator()) { item ->
            listOf(
                item.type,
                item.key.replace(PIN_SEPARATOR, ' '),
                item.title.replace(PIN_SEPARATOR, ' ')
            ).joinToString(sep)
        }
        prefs.edit().putString("pinned_v1", serialized).apply()
    }

    private fun loadPlaylists(): List<Playlist> {
        val raw = prefs.getString("playlists_v1", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val parts = line.split(PLAYLIST_SEPARATOR)
            if (parts.size < 3) null else Playlist(
                id = parts[0],
                name = parts[1],
                trackIds = parts[2].split(",").mapNotNull { it.toLongOrNull() }
            )
        }
    }

    private fun savePlaylists(list: List<Playlist>) {
        val sep = PLAYLIST_SEPARATOR.toString()
        val serialized = list.joinToString(System.lineSeparator()) { p ->
            listOf(
                p.id,
                p.name.replace(PLAYLIST_SEPARATOR, ' '),
                p.trackIds.joinToString(",")
            ).joinToString(sep)
        }
        prefs.edit().putString("playlists_v1", serialized).apply()
    }

    override fun onCleared() {
        future?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
