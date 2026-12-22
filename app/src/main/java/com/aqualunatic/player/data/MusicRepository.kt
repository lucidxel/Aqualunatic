package com.aqualunatic.player.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.aqualunatic.player.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MusicRepository(private val context: Context) {
    suspend fun loadTracks(): List<Track> = withContext(Dispatchers.IO) {
        val list = mutableListOf<Track>()
        val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val pathCol = if (Build.VERSION.SDK_INT >= 29) {
            MediaStore.Audio.Media.RELATIVE_PATH
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Audio.Media.DATA
        }
        val cols = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.SIZE)
            if (Build.VERSION.SDK_INT >= 30) {
                add(MediaStore.Audio.Media.BITRATE)
            }
            add(pathCol)
        }.toTypedArray()

        // Include lossless formats explicitly because some devices index FLAC/WAV with IS_MUSIC = 0.
        val filter = buildString {
            append("(")
            append("${MediaStore.Audio.Media.IS_MUSIC} != 0")
            append(" OR ${MediaStore.Audio.Media.MIME_TYPE} IN (")
            append("'audio/flac','audio/x-flac','audio/wav','audio/x-wav','audio/alac','audio/aiff','audio/x-aiff','audio/ogg','audio/opus'")
            append(")")
            append(") AND ${MediaStore.Audio.Media.DURATION} > 5000")
        }

        runCatching {
            context.contentResolver.query(uri, cols, filter, null, "${MediaStore.Audio.Media.TITLE} ASC")?.use { c ->
                val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val iTitle = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val iArtist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val iAlbum = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val iDur = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val iArt = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val iMime = c.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val iName = c.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val iSize = c.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val iBitrate = if (Build.VERSION.SDK_INT >= 30) c.getColumnIndex(MediaStore.Audio.Media.BITRATE) else -1
                val iPath = c.getColumnIndex(pathCol)
                val artBase = Uri.parse("content://media/external/audio/albumart")

                while (c.moveToNext()) {
                    val id = c.getLong(iId)
                    val rawPath = if (iPath >= 0) c.getString(iPath).orEmpty() else ""
                    val normalized = rawPath.trimEnd('/')
                    val folderPath = if (Build.VERSION.SDK_INT >= 29) {
                        normalized.ifBlank { "Корневая папка" }
                    } else {
                        normalized.substringBeforeLast('/', "Корневая папка")
                    }
                    val folderName = folderPath.substringAfterLast('/').ifBlank { "Музыка" }

                    list += Track(
                        id = id,
                        title = c.getString(iTitle)?.takeIf { it.isNotBlank() } ?: "Без названия",
                        artist = c.getString(iArtist)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Неизвестный исполнитель",
                        album = c.getString(iAlbum)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Альбом",
                        durationMs = c.getLong(iDur),
                        contentUri = ContentUris.withAppendedId(uri, id),
                        albumArtUri = ContentUris.withAppendedId(artBase, c.getLong(iArt)),
                        folderPath = folderPath,
                        folderName = folderName,
                        mimeType = if (iMime >= 0) c.getString(iMime).orEmpty() else "",
                        displayName = if (iName >= 0) c.getString(iName).orEmpty() else "",
                        sizeBytes = if (iSize >= 0) c.getLong(iSize) else 0L,
                        bitrateBps = if (iBitrate >= 0) c.getInt(iBitrate) else 0
                    )
                }
            }
        }
        list
    }
}
