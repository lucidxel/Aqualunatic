package com.aqualunatic.player.ui

import android.app.Application
import android.content.ComponentName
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

data class AmbientColors(
    val primary: Color = Color(0xFF0A4D68),
    val secondary: Color = Color(0xFF05BFDB),
    val tertiary: Color = Color(0xFF1B1A55)
)

data class PlayerUiState(
    val tracks: List<Track> = emptyList(),
    val searchQuery: String = "",
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val ambientColors: AmbientColors = AmbientColors(),
    val isLoading: Boolean = false
) {
    val filteredTracks: List<Track>
        get() = if (searchQuery.isBlank()) tracks else tracks.filter {
            it.title.contains(searchQuery, true) ||
                it.artist.contains(searchQuery, true) ||
                it.album.contains(searchQuery, true)
        }
}

class PlayerViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = MusicRepository(app)
    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState = _uiState.asStateFlow()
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
                        val track = _uiState.value.tracks.find { it.id == id }
                        _uiState.update {
                            it.copy(currentTrack = track, durationMs = ctrl.duration.coerceAtLeast(track?.durationMs ?: 0L))
                        }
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
                        _uiState.update {
                            it.copy(
                                positionMs = ctrl.currentPosition.coerceAtLeast(0L),
                                durationMs = ctrl.duration.coerceAtLeast(it.currentTrack?.durationMs ?: 0L)
                            )
                        }
                    }
                }
                delay(400)
            }
        }
    }

    fun loadLibrary() = viewModelScope.launch {
        _uiState.update { it.copy(isLoading = true) }
        val loaded = repo.loadTracks()
        _uiState.update { s ->
            val activeId = controller?.currentMediaItem?.mediaId?.toLongOrNull()
            s.copy(tracks = loaded, currentTrack = s.currentTrack ?: loaded.find { it.id == activeId }, isLoading = false)
        }
    }

    fun updateSearch(q: String) = _uiState.update { it.copy(searchQuery = q) }

    fun playTrack(track: Track) {
        val ctrl = controller ?: return
        val list = _uiState.value.tracks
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
        _uiState.update { it.copy(currentTrack = track, durationMs = track.durationMs) }
        extractPalette(track)
    }

    fun togglePlayPause() { controller?.let { if (it.isPlaying) it.pause() else it.play() } }
    fun next() { controller?.seekToNextMediaItem() }
    fun previous() { controller?.let { if (it.currentPosition > 3000) it.seekTo(0L) else it.seekToPreviousMediaItem() } }
    fun seekTo(ms: Long) { controller?.seekTo(ms); _uiState.update { it.copy(positionMs = ms) } }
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
                    _uiState.update {
                        it.copy(
                            ambientColors = AmbientColors(
                                primary = Color(p.getDominantColor(0xFF0A4D68.toInt())),
                                secondary = Color(p.getVibrantColor(0xFF05BFDB.toInt())),
                                tertiary = Color(p.getDarkMutedColor(0xFF1B1A55.toInt()))
                            )
                        )
                    }
                }
            }
        }
    }

    override fun onCleared() {
        future?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
