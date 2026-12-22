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
) {
    val url: String get() = "https://www.youtube.com/watch?v=$id"
}

@Serializable
data class ArtistRef(
    val name: String,
    val id: String = "",
    val thumb: String = "",
)

@Serializable
data class AlbumRef(
    val name: String,
    val url: String,
    val artist: String = "",
    val thumb: String = "",
)

@Serializable
data class Playlist(
    val id: String,
    val name: String,
    val tracks: List<Track> = emptyList(),
)
