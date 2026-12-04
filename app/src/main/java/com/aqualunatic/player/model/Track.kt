package com.aqualunatic.player.model

import android.net.Uri

data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val contentUri: Uri,
    val albumArtUri: Uri?,
    val folderPath: String = "",
    val folderName: String = "Музыка"
)

data class Playlist(
    val id: String,
    val name: String,
    val trackIds: List<Long>
)

data class FolderInfo(
    val path: String,
    val name: String,
    val tracks: List<Track>
)
