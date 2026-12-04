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
        val cols = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            pathCol
        )
        val filter = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 5000"
        context.contentResolver.query(uri, cols, filter, null, "${MediaStore.Audio.Media.TITLE} ASC")?.use { c ->
            val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val iTitle = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val iArtist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val iAlbum = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val iDur = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val iArt = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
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
                    title = c.getString(iTitle) ?: "Без названия",
                    artist = c.getString(iArtist)?.takeIf { it != "<unknown>" } ?: "Неизвестный исполнитель",
                    album = c.getString(iAlbum) ?: "Альбом",
                    durationMs = c.getLong(iDur),
                    contentUri = ContentUris.withAppendedId(uri, id),
                    albumArtUri = ContentUris.withAppendedId(artBase, c.getLong(iArt)),
                    folderPath = folderPath,
                    folderName = folderName
                )
            }
        }
        list
    }
}
