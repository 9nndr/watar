package com.anir.watar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject

/** Reads the signed-in Spotify account: playlists, liked songs, recents, followed artists. */
object SpotifyApi {

    private const val BASE = "https://api.spotify.com/v1"

    data class SpotTrack(
        val id: String,
        val title: String,
        val artist: String,
        val album: String = "",
        val thumb: String = "",
        val durationMs: Long = 0L,
    )

    data class SpotPlaylist(
        val id: String,
        val name: String,
        val owner: String = "",
        val thumb: String = "",
        val count: Int = 0,
        val description: String = "",
    )

    data class SpotAlbum(
        val id: String,
        val name: String,
        val artist: String = "",
        val thumb: String = "",
        val count: Int = 0,
    )

    data class SpotArtist(
        val id: String,
        val name: String,
        val thumb: String = "",
        val followers: Int = 0,
    )

    /** Last HTTP status from Spotify, so a refusal can be told apart from "no results". */
    @Volatile
    var lastStatus: Int = 0
        private set

    private suspend fun get(path: String): JSONObject? = withContext(Dispatchers.IO) {
        val token = SpotifyAuth.token() ?: return@withContext null
        val request = Request.Builder()
            .url(if (path.startsWith("http")) path else "$BASE$path")
            .header("Authorization", "Bearer $token")
            .header("User-Agent", Net.UA)
            .build()
        runCatching {
            Net.client.newCall(request).execute().use { response ->
                lastStatus = response.code
                if (response.code == 401) {
                    SpotifyAuth.signOut()
                    return@withContext null
                }
                if (!response.isSuccessful) return@withContext null
                JSONObject(response.body.string())
            }
        }.getOrNull()
    }

    /** Spotify search, tracks only. Everything shown on the Spotify side comes from here. */
    suspend fun searchTracks(query: String, limit: Int = 20): List<SpotTrack> {
        val json = get("/search?type=track&limit=" + limit + "&q=" + enc(query)) ?: return emptyList()
        val items = json.optJSONObject("tracks")?.optJSONArray("items") ?: return emptyList()
        val out = mutableListOf<SpotTrack>()
        for (i in 0 until items.length()) {
            val track = items.optJSONObject(i) ?: continue
            toTrack(track)?.let { out.add(it) }
        }
        return out
    }

    /** Spotify search, albums only. */
    suspend fun searchAlbums(query: String, limit: Int = 12): List<SpotAlbum> {
        val json = get("/search?type=album&limit=" + limit + "&q=" + enc(query)) ?: return emptyList()
        val items = json.optJSONObject("albums")?.optJSONArray("items") ?: return emptyList()
        val out = mutableListOf<SpotAlbum>()
        for (i in 0 until items.length()) {
            val album = items.optJSONObject(i) ?: continue
            out.add(
                SpotAlbum(
                    id = album.optString("id"),
                    name = album.optString("name"),
                    artist = album.optJSONArray("artists")?.optJSONObject(0)?.optString("name").orEmpty(),
                    thumb = album.optJSONArray("images")?.optJSONObject(0)?.optString("url").orEmpty(),
                    count = album.optInt("total_tracks", 0),
                ),
            )
        }
        return out.filter { it.id.isNotBlank() }
    }

    /** Spotify search, artists only. */
    suspend fun searchArtists(query: String, limit: Int = 12): List<SpotArtist> {
        val json = get("/search?type=artist&limit=" + limit + "&q=" + enc(query)) ?: return emptyList()
        val items = json.optJSONObject("artists")?.optJSONArray("items") ?: return emptyList()
        val out = mutableListOf<SpotArtist>()
        for (i in 0 until items.length()) {
            val artist = items.optJSONObject(i) ?: continue
            out.add(
                SpotArtist(
                    id = artist.optString("id"),
                    name = artist.optString("name"),
                    thumb = artist.optJSONArray("images")?.optJSONObject(0)?.optString("url").orEmpty(),
                    followers = artist.optJSONObject("followers")?.optInt("total", 0) ?: 0,
                ),
            )
        }
        return out.filter { it.id.isNotBlank() }
    }

    /** An artist's top tracks on Spotify, used by the explore tab. */
    suspend fun artistTopTracks(id: String, market: String = "EG"): List<SpotTrack> {
        val json = get("/artists/" + id + "/top-tracks?market=" + market) ?: return emptyList()
        val items = json.optJSONArray("tracks") ?: return emptyList()
        val out = mutableListOf<SpotTrack>()
        for (i in 0 until items.length()) {
            val track = items.optJSONObject(i) ?: continue
            toTrack(track)?.let { out.add(it) }
        }
        return out
    }

    /** Spotify's new releases. Unavailable to apps created after 27 Nov 2024; returns null then. */
    suspend fun newReleases(limit: Int = 12): List<SpotAlbum>? {
        val json = get("/browse/new-releases?limit=" + limit) ?: return null
        val items = json.optJSONObject("albums")?.optJSONArray("items") ?: return null
        val out = mutableListOf<SpotAlbum>()
        for (i in 0 until items.length()) {
            val album = items.optJSONObject(i) ?: continue
            out.add(
                SpotAlbum(
                    id = album.optString("id"),
                    name = album.optString("name"),
                    artist = album.optJSONArray("artists")?.optJSONObject(0)?.optString("name").orEmpty(),
                    thumb = album.optJSONArray("images")?.optJSONObject(0)?.optString("url").orEmpty(),
                    count = album.optInt("total_tracks", 0),
                ),
            )
        }
        return out
    }

    private fun enc(text: String): String = java.net.URLEncoder.encode(text, "UTF-8")

    suspend fun me(): String? {
        val json = get("/me") ?: return null
        val name = json.optString("display_name").ifBlank { json.optString("id") }
        if (name.isNotBlank()) SpotifyAuth.setAccount(name)
        return name.ifBlank { null }
    }

    suspend fun playlists(limit: Int = 50): List<SpotPlaylist> {
        val json = get("/me/playlists?limit=$limit") ?: return emptyList()
        val items = json.optJSONArray("items") ?: return emptyList()
        val out = mutableListOf<SpotPlaylist>()
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            out.add(
                SpotPlaylist(
                    id = item.optString("id"),
                    name = item.optString("name"),
                    owner = item.optJSONObject("owner")?.optString("display_name").orEmpty(),
                    thumb = item.optJSONArray("images")?.optJSONObject(0)?.optString("url").orEmpty(),
                    count = item.optJSONObject("tracks")?.optInt("total", 0) ?: 0,
                    description = item.optString("description"),
                ),
            )
        }
        return out.filter { it.id.isNotBlank() }
    }

    suspend fun playlistTracks(id: String, limit: Int = 100): List<SpotTrack> {
        val json = get("/playlists/$id/tracks?limit=$limit") ?: return emptyList()
        return readTracks(json)
    }

    suspend fun liked(limit: Int = 100): List<SpotTrack> {
        val json = get("/me/tracks?limit=$limit") ?: return emptyList()
        return readTracks(json)
    }

    suspend fun recentlyPlayed(limit: Int = 50): List<SpotTrack> {
        val json = get("/me/player/recently-played?limit=$limit") ?: return emptyList()
        val items = json.optJSONArray("items") ?: return emptyList()
        val out = mutableListOf<SpotTrack>()
        for (i in 0 until items.length()) {
            val track = items.optJSONObject(i)?.optJSONObject("track") ?: continue
            toTrack(track)?.let { out.add(it) }
        }
        return out
    }

    suspend fun followedArtists(limit: Int = 50): List<SpotArtist> {
        val json = get("/me/following?type=artist&limit=$limit") ?: return emptyList()
        val items = json.optJSONObject("artists")?.optJSONArray("items") ?: return emptyList()
        val out = mutableListOf<SpotArtist>()
        for (i in 0 until items.length()) {
            val artist = items.optJSONObject(i) ?: continue
            out.add(
                SpotArtist(
                    id = artist.optString("id"),
                    name = artist.optString("name"),
                    thumb = artist.optJSONArray("images")?.optJSONObject(0)?.optString("url").orEmpty(),
                    followers = artist.optJSONObject("followers")?.optInt("total", 0) ?: 0,
                ),
            )
        }
        return out
    }

    private fun readTracks(json: JSONObject): List<SpotTrack> {
        val items = json.optJSONArray("items") ?: return emptyList()
        val out = mutableListOf<SpotTrack>()
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val track = item.optJSONObject("track") ?: item
            toTrack(track)?.let { out.add(it) }
        }
        return out
    }

    private fun toTrack(track: JSONObject): SpotTrack? {
        if (track.optBoolean("is_local")) return null
        val id = track.optString("id")
        val title = track.optString("name")
        if (id.isBlank() || title.isBlank()) return null
        val artists = track.optJSONArray("artists")
        val artist = if (artists != null && artists.length() > 0) {
            artists.optJSONObject(0)?.optString("name").orEmpty()
        } else ""
        return SpotTrack(
            id = id,
            title = title,
            artist = artist,
            album = track.optJSONObject("album")?.optString("name").orEmpty(),
            thumb = track.optJSONObject("album")?.optJSONArray("images")?.optJSONObject(0)?.optString("url").orEmpty(),
            durationMs = track.optLong("duration_ms", 0L),
        )
    }

    /**
     * Finds the same song on YouTube Music. Returns null rather than a different song:
     * the title has to match closely and the artist has to appear in the result.
     */
    suspend fun match(track: SpotTrack): Track? {
        val query = "${track.title} ${track.artist}".trim()
        val candidates = runCatching { Music.songs(query, 8) }.getOrDefault(emptyList())
        if (candidates.isEmpty()) return null
        val wantedTitle = normalise(track.title)
        val wantedArtist = normalise(track.artist)
        var best: Track? = null
        var bestScore = 0.0
        for (candidate in candidates) {
            val title = normalise(candidate.title)
            val artist = normalise(candidate.artist)
            var score = 0.0
            if (title == wantedTitle) score += 0.6
            else if (title.contains(wantedTitle) || wantedTitle.contains(title)) score += 0.35
            else continue
            if (wantedArtist.isNotBlank() && artist.contains(wantedArtist)) score += 0.35
            else if (wantedArtist.isNotBlank() && artist.split(' ').any { it.length > 3 && wantedArtist.contains(it) }) score += 0.15
            if (track.durationMs > 0 && candidate.durationSec > 0) {
                val diff = kotlin.math.abs(candidate.durationSec - track.durationMs / 1000)
                if (diff <= 8) score += 0.1 else if (diff > 45) score -= 0.2
            }
            if (score > bestScore) {
                bestScore = score
                best = candidate
            }
        }
        return if (bestScore >= 0.7) best else null
    }

    private fun normalise(raw: String): String = raw.lowercase()
        .replace(Regex("\\([^)]*\\)"), " ")
        .replace(Regex("\\[[^]]*]"), " ")
        .replace(Regex("(?i)official|video|audio|lyrics|remaster(ed)?|feat\\.?|ft\\."), " ")
        .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}
