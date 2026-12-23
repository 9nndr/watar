package com.anir.watar.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Music already on the phone: the mobile counterpart of Rustify's music folders. */
object LocalFiles {

    suspend fun scan(context: Context): List<Track> = withContext(Dispatchers.IO) {
        val out = mutableListOf<Track>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.YEAR,
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                null,
                "${MediaStore.Audio.Media.TITLE} ASC",
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val yearColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                while (cursor.moveToNext()) {
                    val durationMs = cursor.getLong(durationColumn)
                    if (durationMs < 30_000) continue
                    val id = cursor.getLong(idColumn)
                    val albumId = cursor.getLong(albumIdColumn)
                    val uri: Uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    out.add(
                        Track(
                            id = "local-$id",
                            title = cursor.getString(titleColumn).orEmpty(),
                            artist = Music.cleanArtist(cursor.getString(artistColumn).orEmpty().takeUnless { it == "<unknown>" }.orEmpty()),
                            album = cursor.getString(albumColumn).orEmpty(),
                            durationSec = durationMs / 1000,
                            year = cursor.getInt(yearColumn),
                            thumb = albumArt(albumId),
                            local = true,
                            localUri = uri.toString(),
                        ),
                    )
                }
            }
        }
        out
    }

    private fun albumArt(albumId: Long): String =
        "content://media/external/audio/albumart/$albumId"
}
