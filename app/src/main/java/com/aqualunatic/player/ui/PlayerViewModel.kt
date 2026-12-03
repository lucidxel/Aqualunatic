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
import kotlinx.coroutines.flow.StateFlow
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
        get() = if (searchQuery.isBlank()) tracks else {
            tracks.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                    it.artist.contains(searchQuery, ignoreCase = true) ||
                    it.album.contains(searchQuery, ignoreCase = true)
            }
        }
}

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MusicRepository(application)
    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    init {
        connectToService()
        startProgressUpdater()
    }

    private fun connectToService() {
        val context = getApplication<Application>()
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(context, token).buildAsync()
        controllerFuture?.addListener({
            val controller = controllerFuture?.get() ?: return@addListener
            mediaController = controller
            controller.addListener(playerListener)
            syncStateFromController(controller)
        }, MoreExecutors.directExecutor())
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId?.toLongOrNull()
            val matched = _uiState.value.tracks.find { it.id == id }
            _uiState.update {
                it.copy(
                    currentTrack = matched,
                    durationMs = mediaController?.duration?.coerceAtLeast(0L) ?: matched?.durationMs ?: 0L
                )
            }
            matched?.let { extractAmbientColors(it) }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _uiState.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _uiState.update { it.copy(repeatMode = repeatMode) }
        }
    }

    private fun syncStateFromController(controller: MediaController) {
        val currentId = controller.currentMediaItem?.mediaId?.toLongOrNull()
        val matched = _uiState.value.tracks.find { it.id == currentId }
        _uiState.update {
            it.copy(
                currentTrack = matched,
                isPlaying = controller.isPlaying,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode,
                durationMs = controller.duration.coerceAtLeast(0L),
                positionMs = controller.currentPosition.coerceAtLeast(0L)
            )
        }
    }

    private fun startProgressUpdater() {
        viewModelScope.launch {
            while (true) {
                mediaController?.let { controller ->
                    if (controller.isPlaying) {
                        _uiState.update {
                            it.copy(
                                positionMs = controller.currentPosition.coerceAtLeast(0L),
                                durationMs = controller.duration.coerceAtLeast(it.currentTrack?.durationMs ?: 0L)
                            )
                        }
                    }
                }
                delay(400)
            }
        }
    }

    fun loadLibrary() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val loaded = repository.loadTracks()
            _uiState.update { state ->
                val currentId = mediaController?.currentMediaItem?.mediaId?.toLongOrNull()
                val active = state.currentTrack ?: loaded.find { it.id == currentId }
                state.copy(tracks = loaded, currentTrack = active, isLoading = false)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun playTrack(track: Track) {
        val controller = mediaController ?: return
        val list = _uiState.value.tracks
        val startIndex = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)

        val mediaItems = list.map { item ->
            MediaItem.Builder()
                .setMediaId(item.id.toString())
                .setUri(item.contentUri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(item.title)
                        .setArtist(item.artist)
                        .setAlbumTitle(item.album)
                        .setArtworkUri(item.albumArtUri)
                        .build()
                )
                .build()
        }

        controller.setMediaItems(mediaItems, startIndex, 0L)
        controller.prepare()
        controller.play()
        _uiState.update { it.copy(currentTrack = track, durationMs = track.durationMs) }
        extractAmbientColors(track)
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    fun nextTrack() {
        mediaController?.seekToNextMediaItem()
    }

    fun previousTrack() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3000) {
            controller.seekTo(0L)
        } else {
            controller.seekToPreviousMediaItem()
        }
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs)
        _uiState.update { it.copy(positionMs = positionMs) }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    private fun extractAmbientColors(track: Track) {
        val artUri = track.albumArtUri ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                getApplication<Application>().contentResolver.openInputStream(artUri)?.use { stream ->
                    val bitmap = BitmapFactory.decodeStream(stream) ?: return@use
                    val palette = Palette.from(bitmap).generate()
                    val dominant = palette.getDominantColor(0xFF0A4D68.toInt())
                    val vibrant = palette.getVibrantColor(0xFF05BFDB.toInt())
                    val darkMuted = palette.getDarkMutedColor(0xFF1B1A55.toInt())
                    _uiState.update {
                        it.copy(
                            ambientColors = AmbientColors(
                                primary = Color(dominant),
                                secondary = Color(vibrant),
                                tertiary = Color(darkMuted)
                            )
                        )
                    }
                }
            }
        }
    }

    override fun onCleared() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
