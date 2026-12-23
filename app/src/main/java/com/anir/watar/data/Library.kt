package com.anir.watar.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.util.UUID

/** Everything the user keeps: liked songs, playlists and folders, history, follows, downloads. */
object Library {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private lateinit var store: android.content.SharedPreferences

    private val _favorites = MutableStateFlow<List<Track>>(emptyList())
    val favorites: StateFlow<List<Track>> = _favorites

    private val _recents = MutableStateFlow<List<Track>>(emptyList())
    val recents: StateFlow<List<Track>> = _recents

    private val _history = MutableStateFlow<List<RecentEntry>>(emptyList())
    val history: StateFlow<List<RecentEntry>> = _history

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists

    private val _folders = MutableStateFlow<List<Folder>>(emptyList())
    val folders: StateFlow<List<Folder>> = _folders

    private val _follows = MutableStateFlow<List<String>>(emptyList())
    val follows: StateFlow<List<String>> = _follows

    private val _blocked = MutableStateFlow<List<String>>(emptyList())
    val blocked: StateFlow<List<String>> = _blocked

    private val _savedAlbums = MutableStateFlow<List<AlbumRef>>(emptyList())
    val savedAlbums: StateFlow<List<AlbumRef>> = _savedAlbums

    private val _downloads = MutableStateFlow<List<DownloadEntry>>(emptyList())
    val downloads: StateFlow<List<DownloadEntry>> = _downloads

    fun init(context: Context) {
        if (::store.isInitialized) return
        store = context.applicationContext.getSharedPreferences("watar_library", Context.MODE_PRIVATE)
        _favorites.value = read("favorites", ListSerializer(Track.serializer())) ?: emptyList()
        _history.value = read("history", ListSerializer(RecentEntry.serializer())) ?: emptyList()
        _playlists.value = read("playlists", ListSerializer(Playlist.serializer())) ?: emptyList()
        _folders.value = read("folders", ListSerializer(Folder.serializer())) ?: emptyList()
        _follows.value = read("follows", ListSerializer(String.serializer())) ?: emptyList()
        _blocked.value = read("blocked", ListSerializer(String.serializer())) ?: emptyList()
        _downloads.value = read("downloads", ListSerializer(DownloadEntry.serializer())) ?: emptyList()
        _savedAlbums.value = read("albums", ListSerializer(AlbumRef.serializer())) ?: emptyList()
        _recents.value = _history.value.map { it.track }
    }

    private fun <T> read(key: String, serializer: kotlinx.serialization.KSerializer<T>): T? {
        val raw = store.getString(key, null) ?: return null
        return runCatching { json.decodeFromString(serializer, raw) }.getOrNull()
    }

    private fun saveFavorites() {
        store.edit().putString("favorites", json.encodeToString(ListSerializer(Track.serializer()), _favorites.value)).apply()
    }

    private fun saveHistory() {
        store.edit().putString("history", json.encodeToString(ListSerializer(RecentEntry.serializer()), _history.value)).apply()
    }

    private fun savePlaylists() {
        store.edit().putString("playlists", json.encodeToString(ListSerializer(Playlist.serializer()), _playlists.value)).apply()
    }

    private fun saveFolders() {
        store.edit().putString("folders", json.encodeToString(ListSerializer(Folder.serializer()), _folders.value)).apply()
    }

    private fun saveFollows() {
        store.edit().putString("follows", json.encodeToString(ListSerializer(String.serializer()), _follows.value)).apply()
    }

    private fun saveBlocked() {
        store.edit().putString("blocked", json.encodeToString(ListSerializer(String.serializer()), _blocked.value)).apply()
    }

    private fun saveDownloads() {
        store.edit().putString("downloads", json.encodeToString(ListSerializer(DownloadEntry.serializer()), _downloads.value)).apply()
    }

    // ------------------------------------------------------------- liked

    fun isFavorite(id: String): Boolean = _favorites.value.any { it.key == id }

    fun toggleFavorite(track: Track) {
        val current = _favorites.value
        _favorites.value = if (current.any { it.key == track.key }) current.filterNot { it.key == track.key }
        else listOf(track) + current
        saveFavorites()
    }

    // ------------------------------------------------------------ history

    fun addRecent(track: Track) {
        val entry = RecentEntry(track = track, at = System.currentTimeMillis())
        val next = (listOf(entry) + _history.value.filterNot { it.track.key == track.key }).take(300)
        _history.value = next
        _recents.value = next.map { it.track }
        saveHistory()
    }

    fun clearHistory() {
        _history.value = emptyList()
        _recents.value = emptyList()
        saveHistory()
    }

    // ---------------------------------------------------------- playlists

    fun createPlaylist(name: String, folder: String = ""): Playlist {
        val now = System.currentTimeMillis()
        val playlist = Playlist(
            id = UUID.randomUUID().toString(),
            name = name,
            folder = folder,
            created = now,
            updated = now,
        )
        _playlists.value = _playlists.value + playlist
        savePlaylists()
        return playlist
    }

    fun deletePlaylist(id: String) {
        _playlists.value = _playlists.value.filterNot { it.id == id }
        savePlaylists()
    }

    fun renamePlaylist(id: String, name: String) {
        update(id) { it.copy(name = name) }
    }

    fun setPlaylistDescription(id: String, text: String) {
        update(id) { it.copy(description = text) }
    }

    fun setPlaylistCover(id: String, url: String) {
        update(id) { it.copy(cover = url) }
    }

    fun movePlaylistToFolder(id: String, folder: String) {
        update(id) { it.copy(folder = folder) }
    }

    private fun update(id: String, block: (Playlist) -> Playlist) {
        _playlists.value = _playlists.value.map { if (it.id == id) block(it).copy(updated = System.currentTimeMillis()) else it }
        savePlaylists()
    }

    fun addToPlaylist(id: String, track: Track) {
        update(id) { playlist ->
            if (playlist.tracks.any { it.key == track.key }) playlist else playlist.copy(tracks = playlist.tracks + track)
        }
    }

    fun addAllToPlaylist(id: String, tracks: List<Track>) {
        update(id) { playlist ->
            val existing = playlist.tracks.map { it.key }.toSet()
            playlist.copy(tracks = playlist.tracks + tracks.filterNot { it.key in existing })
        }
    }

    fun removeFromPlaylist(id: String, trackId: String) {
        update(id) { playlist -> playlist.copy(tracks = playlist.tracks.filterNot { it.key == trackId }) }
    }

    fun movePlaylistTrack(id: String, from: Int, to: Int) {
        update(id) { playlist ->
            val list = playlist.tracks.toMutableList()
            if (from !in list.indices || to !in list.indices) return@update playlist
            val item = list.removeAt(from)
            list.add(to, item)
            playlist.copy(tracks = list)
        }
    }

    fun playlist(id: String): Playlist? = _playlists.value.firstOrNull { it.id == id }

    // ------------------------------------------------------------ folders

    fun createFolder(name: String): Folder {
        val folder = Folder(id = UUID.randomUUID().toString(), name = name, created = System.currentTimeMillis())
        _folders.value = _folders.value + folder
        saveFolders()
        return folder
    }

    fun renameFolder(id: String, name: String) {
        _folders.value = _folders.value.map { if (it.id == id) it.copy(name = name) else it }
        saveFolders()
    }

    fun deleteFolder(id: String) {
        _folders.value = _folders.value.filterNot { it.id == id }
        _playlists.value = _playlists.value.map { if (it.folder == id) it.copy(folder = "") else it }
        saveFolders()
        savePlaylists()
    }

    // ------------------------------------------------------------ artists

    fun isFollowing(name: String): Boolean = _follows.value.any { it.equals(name, ignoreCase = true) }

    fun toggleFollow(name: String) {
        if (name.isBlank()) return
        _follows.value = if (isFollowing(name)) _follows.value.filterNot { it.equals(name, ignoreCase = true) }
        else _follows.value + name
        saveFollows()
    }

    fun isBlocked(name: String): Boolean = _blocked.value.any { it.equals(name, ignoreCase = true) }

    fun toggleBlocked(name: String) {
        if (name.isBlank()) return
        _blocked.value = if (isBlocked(name)) _blocked.value.filterNot { it.equals(name, ignoreCase = true) }
        else _blocked.value + name
        saveBlocked()
    }

    fun filterBlocked(tracks: List<Track>): List<Track> {
        val blocked = _blocked.value
        if (blocked.isEmpty()) return tracks
        return tracks.filterNot { track -> blocked.any { it.equals(track.artist, ignoreCase = true) } }
    }

    // ------------------------------------------------------- saved albums

    fun isAlbumSaved(url: String): Boolean = _savedAlbums.value.any { it.url == url }

    fun toggleAlbum(album: AlbumRef) {
        _savedAlbums.value = if (isAlbumSaved(album.url)) _savedAlbums.value.filterNot { it.url == album.url }
        else listOf(album) + _savedAlbums.value
        store.edit()
            .putString("albums", json.encodeToString(ListSerializer(AlbumRef.serializer()), _savedAlbums.value))
            .apply()
    }

    // ---------------------------------------------------------- downloads

    fun download(trackId: String): DownloadEntry? = _downloads.value.firstOrNull { it.track.key == trackId }

    fun putDownload(entry: DownloadEntry) {
        _downloads.value = listOf(entry) + _downloads.value.filterNot { it.track.key == entry.track.key }
        saveDownloads()
    }

    fun removeDownload(trackId: String) {
        _downloads.value = _downloads.value.filterNot { it.track.key == trackId }
        saveDownloads()
    }

    // -------------------------------------------------------------- stats

    fun listenedSeconds(): Long = _history.value.size * 210L
}
