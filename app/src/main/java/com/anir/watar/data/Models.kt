package com.anir.watar.data

import kotlinx.serialization.Serializable

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String = "",
    val thumb: String = "",
    val durationSec: Long = 0L,
    val artistId: String = "",
    val album: String = "",
    val albumId: String = "",
    val year: Int = 0,
    val video: Boolean = false,
    val local: Boolean = false,
    val localUri: String = "",
) {
    val url: String
        get() = if (local) localUri else "https://www.youtube.com/watch?v=$id"

    val key: String
        get() = if (local) "local:$id" else id
}

@Serializable
data class ArtistRef(
    val name: String,
    val id: String = "",
    val thumb: String = "",
    val subscribers: String = "",
    val description: String = "",
)

@Serializable
data class AlbumRef(
    val name: String,
    val url: String,
    val artist: String = "",
    val thumb: String = "",
    val year: Int = 0,
    val trackCount: Int = 0,
)

@Serializable
data class Playlist(
    val id: String,
    val name: String,
    val tracks: List<Track> = emptyList(),
    val description: String = "",
    val cover: String = "",
    val folder: String = "",
    val created: Long = 0L,
    val updated: Long = 0L,
)

@Serializable
data class Folder(
    val id: String,
    val name: String,
    val created: Long = 0L,
)

@Serializable
data class RecentEntry(
    val track: Track,
    val at: Long = 0L,
)

@Serializable
data class DownloadEntry(
    val track: Track,
    val path: String,
    val bytes: Long = 0L,
    val at: Long = 0L,
)

@Serializable
data class SearchResults(
    val songs: List<Track> = emptyList(),
    val videos: List<Track> = emptyList(),
    val albums: List<AlbumRef> = emptyList(),
    val artists: List<ArtistRef> = emptyList(),
    val playlists: List<AlbumRef> = emptyList(),
)

@Serializable
data class LyricsLine(
    val atMs: Long,
    val text: String,
)

@Serializable
data class LyricsDoc(
    val synced: Boolean = false,
    val lines: List<LyricsLine> = emptyList(),
    val plain: String = "",
    val source: String = "",
)
