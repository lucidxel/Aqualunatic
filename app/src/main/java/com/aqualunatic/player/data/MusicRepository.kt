package com.aqualunatic.player.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.aqualunatic.player.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MusicRepository(private val context: Context) {
    suspend fun loadTracks(): List<Track> = withContext(Dispatchers.IO) {
        val list = mutableListOf<Track>()
        val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val cols = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID
        )
        val filter = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 5000"
        context.contentResolver.query(uri, cols, filter, null, "${MediaStore.Audio.Media.TITLE} ASC")?.use { c ->
            val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val iTitle = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val iArtist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val iAlbum = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val iDur = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val iArt = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val artBase = Uri.parse("content://media/external/audio/albumart")
            while (c.moveToNext()) {
                val id = c.getLong(iId)
                list += Track(
                    id = id,
                    title = c.getString(iTitle) ?: "Без названия",
                    artist = c.getString(iArtist)?.takeIf { it != "<unknown>" } ?: "Неизвестный исполнитель",
                    album = c.getString(iAlbum) ?: "Альбом",
                    durationMs = c.getLong(iDur),
                    contentUri = ContentUris.withAppendedId(uri, id),
                    albumArtUri = ContentUris.withAppendedId(artBase, c.getLong(iArt))
                )
            }
        }
        list
    }
}
