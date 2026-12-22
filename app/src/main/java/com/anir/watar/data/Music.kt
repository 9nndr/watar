package com.anir.watar.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.StreamingService
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.kiosk.KioskInfo
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem

/** Everything the app reads comes through here. NewPipeExtractor parses; this maps it to the app. */
object Music {

    private val service: StreamingService get() = ServiceList.YouTube

    private const val SONGS = "music_songs"
    private const val ARTISTS = "music_artists"
    private const val ALBUMS = "music_albums"

    fun configure(language: String = "ar", country: String = "EG") {
        runCatching {
            NewPipe.setupLocalization(
                Localization.fromLocalizationCode(language).orElse(Localization.DEFAULT),
                ContentCountry(country),
            )
        }
    }

    private suspend fun <T> io(block: suspend () -> T): T = withContext(Dispatchers.IO) { block() }

    // ------------------------------------------------------------------ search

    suspend fun songs(query: String, limit: Int = 40): List<Track> = io {
        if (query.isBlank()) return@io emptyList()
        val handler = service.searchQHFactory.fromQuery(query, listOf(SONGS), "")
        val info = SearchInfo.getInfo(service, handler)
        info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull(::toTrack).take(limit)
    }

    suspend fun artists(query: String, limit: Int = 12): List<ArtistRef> = io {
        if (query.isBlank()) return@io emptyList()
        val handler = service.searchQHFactory.fromQuery(query, listOf(ARTISTS), "")
        val info = SearchInfo.getInfo(service, handler)
        info.relatedItems.filterIsInstance<ChannelInfoItem>().mapNotNull { item ->
            val thumb = best(item.thumbnails) ?: return@mapNotNull null
            ArtistRef(name = item.name.orEmpty(), id = item.url.orEmpty(), thumb = thumb)
        }.filter { it.name.isNotBlank() }.take(limit)
    }

    suspend fun albums(query: String, limit: Int = 20): List<AlbumRef> = io {
        if (query.isBlank()) return@io emptyList()
        val handler = service.searchQHFactory.fromQuery(query, listOf(ALBUMS), "")
        val info = SearchInfo.getInfo(service, handler)
        info.relatedItems.filterIsInstance<PlaylistInfoItem>().mapNotNull { item ->
            AlbumRef(
                name = item.name.orEmpty(),
                url = item.url.orEmpty(),
                artist = item.uploaderName.orEmpty(),
                thumb = best(item.thumbnails).orEmpty(),
            )
        }.filter { it.name.isNotBlank() && it.url.isNotBlank() }.take(limit)
    }

    suspend fun suggestions(query: String): List<String> = io {
        if (query.isBlank()) emptyList()
        else runCatching { service.suggestionExtractor.suggestionList(query).take(8) }.getOrDefault(emptyList())
    }

    // ------------------------------------------------------------------- home

    suspend fun trending(): List<Track> = io {
        val fromKiosk = try {
            val url = service.kioskList.getListLinkHandlerFactoryByType("trending_music")
                .fromId("trending_music").url
            val info = KioskInfo.getInfo(service, url)
            info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull(::toTrack)
        } catch (error: Exception) {
            emptyList()
        }
        if (fromKiosk.isNotEmpty()) fromKiosk else songs("أفضل الأغاني العربية 2026", 24)
    }

    suspend fun related(track: Track): List<Track> = io {
        val query = track.artist.ifBlank { track.title }
        try {
            songs(query, 24).filter { it.id != track.id }
        } catch (error: Exception) {
            emptyList()
        }
    }

    // ------------------------------------------------------------------ album

    suspend fun albumTracks(album: AlbumRef): List<Track> = io {
        val direct = try {
            val info = PlaylistInfo.getInfo(service, album.url)
            info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull(::toTrack)
        } catch (error: Exception) {
            emptyList()
        }
        if (direct.isNotEmpty()) direct
        else songs("${album.artist} ${album.name}".trim(), 30)
    }

    // ----------------------------------------------------------------- stream

    data class AudioSource(
        val dash: String? = null,
        val direct: String? = null,
        val mime: String? = null,
        val durationMs: Long = 0L,
    )

    suspend fun resolve(track: Track): AudioSource = io {
        val info = try {
            StreamInfo.getInfo(service, track.url)
        } catch (error: Exception) {
            android.util.Log.e("Watar", "StreamInfo failed for ${track.id}", error)
            throw error
        }
        val durationMs = (info.duration.coerceAtLeast(0L)) * 1000L
        val audio = info.audioStreams.filter {
            it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && !it.content.isNullOrBlank()
        }
        val mapped = audio.mapNotNull(::toAudio)
        android.util.Log.i("Watar", "audio streams=${audio.size} mapped=${mapped.size} muxed=${info.videoStreams.size}")
        if (mapped.isNotEmpty()) {
            val manifest = Dash.audio(durationMs / 1000L, mapped)
            if (manifest != null) return@io AudioSource(dash = manifest, durationMs = durationMs)
            val first = mapped.firstOrNull()
            if (first != null) return@io AudioSource(direct = first.url, mime = first.mime, durationMs = durationMs)
        }
        val muxed = info.videoStreams.firstOrNull {
            it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && !it.content.isNullOrBlank()
        } ?: throw IllegalStateException("لا يوجد بث صوتي متاح لهذا المقطع")
        AudioSource(direct = muxed.content, mime = muxed.format?.mimeType ?: "video/mp4", durationMs = durationMs)
    }

    // ----------------------------------------------------------------- mapping

    private fun toTrack(item: StreamInfoItem): Track? {
        val id = idOf(item.url) ?: return null
        return Track(
            id = id,
            title = item.name.orEmpty(),
            artist = item.uploaderName.orEmpty(),
            thumb = best(item.thumbnails).orEmpty(),
            durationSec = item.duration.coerceAtLeast(0L),
            artistId = item.uploaderUrl.orEmpty(),
        )
    }

    private fun toAudio(s: AudioStream): Dash.AudioTrack? {
        val url = s.content ?: return null
        val itag = s.itagItem
        val initStart = s.initStart
        val initEnd = s.initEnd
        val indexStart = s.indexStart
        val indexEnd = s.indexEnd
        if (initStart < 0 || indexEnd < 0) return null
        return Dash.AudioTrack(
            url = url,
            itag = s.itag,
            mime = s.format?.mimeType ?: "audio/mp4",
            codec = s.codec ?: "mp4a.40.2",
            bitrate = itag?.bitrate ?: (s.averageBitrate * 1000).coerceAtLeast(64000),
            sampleRate = itag?.sampleRate ?: 44100,
            channels = itag?.audioChannels?.takeIf { it > 0 } ?: 2,
            initStart = initStart,
            initEnd = initEnd,
            indexStart = indexStart,
            indexEnd = indexEnd,
        )
    }

    private fun idOf(url: String?): String? {
        val raw = url ?: return null
        val m = Regex("[?&]v=([A-Za-z0-9_-]{6,})").find(raw)
        if (m != null) return m.groupValues[1]
        return raw.substringAfterLast('/').takeIf { it.length in 6..20 }
    }

    private fun best(images: List<Image>?): String? =
        images?.maxByOrNull { it.height }?.url
}
