package com.anir.watar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/** Lyrics from LRCLIB: synced where it exists, plain otherwise. */
object Lyrics {

    private val cache = mutableMapOf<String, LyricsDoc>()

    suspend fun load(track: Track): LyricsDoc = withContext(Dispatchers.IO) {
        cache[track.key]?.let { return@withContext it }
        val artist = track.artist
        val title = cleanTitle(track.title)
        val found = runCatching { query(title, artist) }.getOrNull()
            ?: runCatching { query(title, "") }.getOrNull()
            ?: LyricsDoc()
        if (found.lines.isNotEmpty() || found.plain.isNotBlank()) cache[track.key] = found
        found
    }

    private fun cleanTitle(raw: String): String {
        var title = raw
        for (token in listOf("(Official Video)", "(Official Audio)", "[Official Video]", "(Lyrics)", "(Audio)", "Official Music Video")) {
            title = title.replace(token, "", ignoreCase = true)
        }
        return title.substringBefore('(').substringBefore('[').trim().ifBlank { raw.trim() }
    }

    private fun query(title: String, artist: String): LyricsDoc? {
        val url = okhttp3.HttpUrl.Builder()
            .scheme("https")
            .host("lrclib.net")
            .addPathSegment("api")
            .addPathSegment("search")
            .addQueryParameter("track_name", title)
            .addQueryParameter("artist_name", artist)
            .build()
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", Net.UA)
            .build()
        Net.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body.string()
            val array = JSONArray(body)
            if (array.length() == 0) return null
            var best: JSONObject? = null
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                if (item.optString("syncedLyrics").isNotBlank()) {
                    best = item
                    break
                }
                if (best == null && item.optString("plainLyrics").isNotBlank()) best = item
            }
            val item = best ?: return null
            val synced = item.optString("syncedLyrics")
            if (synced.isNotBlank()) {
                val lines = parseLrc(synced)
                if (lines.isNotEmpty()) return LyricsDoc(synced = true, lines = lines, source = "LRCLIB")
            }
            val plain = item.optString("plainLyrics")
            if (plain.isBlank()) return null
            return LyricsDoc(
                synced = false,
                lines = plain.lines().mapIndexed { index, text -> LyricsLine(index * 4000L, text) },
                plain = plain,
                source = "LRCLIB",
            )
        }
    }

    private fun parseLrc(raw: String): List<LyricsLine> {
        val out = mutableListOf<LyricsLine>()
        val pattern = Regex("\\[(\\d{1,2}):(\\d{1,2})(?:[.:](\\d{1,3}))?]")
        for (line in raw.lines()) {
            val match = pattern.find(line) ?: continue
            val minutes = match.groupValues[1].toLongOrNull() ?: continue
            val seconds = match.groupValues[2].toLongOrNull() ?: continue
            val fraction = match.groupValues[3]
            val millis = when (fraction.length) {
                0 -> 0L
                1 -> fraction.toLong() * 100
                2 -> fraction.toLong() * 10
                else -> fraction.take(3).toLong()
            }
            val text = line.substring(match.range.last + 1).trim()
            out.add(LyricsLine(minutes * 60000L + seconds * 1000L + millis, text))
        }
        return out.sortedBy { it.atMs }
    }
}
