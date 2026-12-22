package com.anir.watar.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.util.UUID

object Library {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private lateinit var store: android.content.SharedPreferences

    private val _favorites = MutableStateFlow<List<Track>>(emptyList())
    val favorites: StateFlow<List<Track>> = _favorites

    private val _recents = MutableStateFlow<List<Track>>(emptyList())
    val recents: StateFlow<List<Track>> = _recents

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists

    fun init(context: Context) {
        if (::store.isInitialized) return
        store = context.applicationContext.getSharedPreferences("watar_library", Context.MODE_PRIVATE)
        _favorites.value = read("favorites", ListSerializer(Track.serializer())) ?: emptyList()
        _recents.value = read("recents", ListSerializer(Track.serializer())) ?: emptyList()
        _playlists.value = read("playlists", ListSerializer(Playlist.serializer())) ?: emptyList()
    }

    private fun <T> read(key: String, serializer: kotlinx.serialization.KSerializer<T>): T? {
        val raw = store.getString(key, null) ?: return null
        return runCatching { json.decodeFromString(serializer, raw) }.getOrNull()
    }

    private fun saveFavorites() {
        store.edit().putString("favorites", json.encodeToString(ListSerializer(Track.serializer()), _favorites.value)).apply()
    }

    private fun saveRecents() {
        store.edit().putString("recents", json.encodeToString(ListSerializer(Track.serializer()), _recents.value)).apply()
    }

    private fun savePlaylists() {
        store.edit().putString("playlists", json.encodeToString(ListSerializer(Playlist.serializer()), _playlists.value)).apply()
    }

    fun isFavorite(id: String): Boolean = _favorites.value.any { it.id == id }

    fun toggleFavorite(track: Track) {
        val current = _favorites.value
        _favorites.value = if (current.any { it.id == track.id }) current.filterNot { it.id == track.id }
        else listOf(track) + current
        saveFavorites()
    }

    fun addRecent(track: Track) {
        val current = _recents.value
        _recents.value = (listOf(track) + current.filterNot { it.id == track.id }).take(60)
        saveRecents()
    }

    fun createPlaylist(name: String): Playlist {
        val playlist = Playlist(id = UUID.randomUUID().toString(), name = name)
        _playlists.value = _playlists.value + playlist
        savePlaylists()
        return playlist
    }

    fun deletePlaylist(id: String) {
        _playlists.value = _playlists.value.filterNot { it.id == id }
        savePlaylists()
    }

    fun renamePlaylist(id: String, name: String) {
        _playlists.value = _playlists.value.map { if (it.id == id) it.copy(name = name) else it }
        savePlaylists()
    }

    fun addToPlaylist(id: String, track: Track) {
        _playlists.value = _playlists.value.map { playlist ->
            if (playlist.id == id && playlist.tracks.none { it.id == track.id }) {
                playlist.copy(tracks = playlist.tracks + track)
            } else playlist
        }
        savePlaylists()
    }

    fun removeFromPlaylist(id: String, trackId: String) {
        _playlists.value = _playlists.value.map { playlist ->
            if (playlist.id == id) playlist.copy(tracks = playlist.tracks.filterNot { it.id == trackId }) else playlist
        }
        savePlaylists()
    }

    fun playlist(id: String): Playlist? = _playlists.value.firstOrNull { it.id == id }
}
