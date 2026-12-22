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
    val folderName: String = "Музыка",
    val mimeType: String = "",
    val displayName: String = "",
    val sizeBytes: Long = 0L,
    val bitrateBps: Int = 0
) {
    val formatLabel: String
        get() {
            val ext = displayName.substringAfterLast('.', "").lowercase()
            val mime = mimeType.lowercase()
            return when {
                ext == "flac" || mime.contains("flac") -> "FLAC"
                ext == "wav" || mime.contains("wav") -> "WAV"
                ext == "alac" || mime.contains("alac") -> "ALAC"
                ext == "ape" || mime.contains("ape") -> "APE"
                ext == "dsf" || ext == "dff" -> "DSD"
                ext == "aiff" || ext == "aif" || mime.contains("aiff") -> "AIFF"
                ext == "opus" || mime.contains("opus") -> "OPUS"
                ext == "ogg" || mime.contains("ogg") -> "OGG"
                ext == "m4a" || mime.contains("mp4") || mime.contains("aac") -> "AAC"
                ext == "mp3" || mime.contains("mpeg") -> "MP3"
                ext.isNotBlank() -> ext.uppercase()
                else -> "AUDIO"
            }
        }

    val isLossless: Boolean
        get() = formatLabel in setOf("FLAC", "WAV", "ALAC", "APE", "DSD", "AIFF")

    val bitrateKbps: Int
        get() = if (bitrateBps > 0) bitrateBps / 1000 else if (sizeBytes > 0L && durationMs > 0L) {
            ((sizeBytes * 8L) / durationMs).toInt()
        } else 0
}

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
