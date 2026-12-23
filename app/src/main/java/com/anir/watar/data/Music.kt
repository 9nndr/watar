package com.anir.watar.data

import com.anir.watar.ui.i18n.fmtMix
import com.anir.watar.ui.i18n.fmtNearestAbove
import com.anir.watar.ui.i18n.fmtNearestBelow
import com.anir.watar.ui.i18n.fmtPodcast
import com.anir.watar.ui.i18n.t
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.exceptions.AgeRestrictedContentException
import org.schabi.newpipe.extractor.exceptions.GeographicRestrictionException
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.StreamingService
import org.schabi.newpipe.extractor.channel.ChannelInfo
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

    const val SONGS = "music_songs"
    const val VIDEOS = "music_videos"
    const val ARTISTS = "music_artists"
    const val ALBUMS = "music_albums"
    const val PLAYLISTS = "music_playlists"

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

    private suspend fun items(query: String, filter: String, limit: Int): List<StreamInfoItem> = io {
        if (query.isBlank()) return@io emptyList()
        runCatching {
            val handler = service.searchQHFactory.fromQuery(query, listOf(filter), "")
            val info = SearchInfo.getInfo(service, handler)
            info.relatedItems.filterIsInstance<StreamInfoItem>().take(limit)
        }.getOrDefault(emptyList())
    }

    suspend fun songs(query: String, limit: Int = 40): List<Track> =
        items(query, SONGS, limit).mapNotNull(::toTrack)

    suspend fun videos(query: String, limit: Int = 20): List<Track> =
        items(query, VIDEOS, limit).mapNotNull { toTrack(it)?.copy(video = true) }

    suspend fun artists(query: String, limit: Int = 12): List<ArtistRef> = io {
        if (query.isBlank()) return@io emptyList()
        runCatching {
            val handler = service.searchQHFactory.fromQuery(query, listOf(ARTISTS), "")
            val info = SearchInfo.getInfo(service, handler)
            info.relatedItems.filterIsInstance<ChannelInfoItem>().mapNotNull { item ->
                val name = item.name.orEmpty()
                if (name.isBlank()) return@mapNotNull null
                ArtistRef(
                    name = name,
                    id = item.url.orEmpty(),
                    thumb = best(item.thumbnails).orEmpty(),
                    subscribers = item.subscriberCount.toString().takeIf { it != "-1" }.orEmpty(),
                )
            }.take(limit)
        }.getOrDefault(emptyList())
    }

    private suspend fun albumItems(query: String, filter: String, limit: Int): List<AlbumRef> = io {
        if (query.isBlank()) return@io emptyList()
        runCatching {
            val handler = service.searchQHFactory.fromQuery(query, listOf(filter), "")
            val info = SearchInfo.getInfo(service, handler)
            info.relatedItems.filterIsInstance<PlaylistInfoItem>().mapNotNull { item ->
                val name = item.name.orEmpty()
                val url = item.url.orEmpty()
                if (name.isBlank() || url.isBlank()) return@mapNotNull null
                AlbumRef(
                    name = name,
                    url = url,
                    artist = item.uploaderName.orEmpty(),
                    thumb = best(item.thumbnails).orEmpty(),
                    trackCount = item.streamCount.toInt(),
                )
            }.take(limit)
        }.getOrDefault(emptyList())
    }

    suspend fun albums(query: String, limit: Int = 20): List<AlbumRef> = albumItems(query, ALBUMS, limit)

    suspend fun playlists(query: String, limit: Int = 20): List<AlbumRef> = albumItems(query, PLAYLISTS, limit)

    suspend fun searchAll(query: String): SearchResults = io {
        if (query.isBlank()) return@io SearchResults()
        SearchResults(
            songs = songs(query, 24),
            videos = videos(query, 12),
            albums = albums(query, 10),
            artists = artists(query, 6),
            playlists = playlists(query, 10),
        )
    }

    suspend fun suggestions(query: String): List<String> = io {
        if (query.isBlank()) emptyList()
        else runCatching { service.suggestionExtractor.suggestionList(query).take(8) }.getOrDefault(emptyList())
    }

    // ------------------------------------------------------------------- home

    suspend fun trending(): List<Track> = io {
        val fromKiosk = runCatching {
            val url = service.kioskList.getListLinkHandlerFactoryByType("trending_music")
                .fromId("trending_music").url
            val info = KioskInfo.getInfo(service, url)
            info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull(::toTrack)
        }.getOrDefault(emptyList())
        if (fromKiosk.isNotEmpty()) fromKiosk else songs(t("أفضل الأغاني العربية 2026"), 24)
    }

    suspend fun row(query: String, limit: Int = 20): List<Track> = songs(query, limit)

    suspend fun related(track: Track): List<Track> = io {
        val query = track.artist.ifBlank { track.title }
        runCatching { songs(query, 24).filter { it.id != track.id } }.getOrDefault(emptyList())
    }

    suspend fun artistRadio(name: String): List<Track> = io {
        runCatching { songs(fmtMix(name), 30) }.getOrDefault(emptyList())
    }

    suspend fun podcasts(query: String, limit: Int = 12): List<Track> = io {
        val base = if (query.isBlank()) t("بودكاست") else fmtPodcast(query)
        runCatching {
            items(base, VIDEOS, 40).mapNotNull(::toTrack).filter { it.durationSec >= 600 }.take(limit)
        }.getOrDefault(emptyList())
    }

    // ------------------------------------------------------------------ album

    suspend fun albumTracks(album: AlbumRef): List<Track> = io {
        val direct = runCatching {
            val info = PlaylistInfo.getInfo(service, album.url)
            info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull(::toTrack)
        }.getOrDefault(emptyList())
        if (direct.isNotEmpty()) direct else songs("${album.artist} ${album.name}".trim(), 30)
    }

    suspend fun playlistTracks(url: String): List<Track> = io {
        runCatching {
            val info = PlaylistInfo.getInfo(service, url)
            info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull(::toTrack)
        }.getOrDefault(emptyList())
    }

    // ----------------------------------------------------------------- artist

    suspend fun artistSongs(name: String, limit: Int = 30): List<Track> = songs(name, limit)

    suspend fun artistAlbums(name: String, limit: Int = 12): List<AlbumRef> = albums(name, limit)

    suspend fun artistInfo(name: String, channelUrl: String = ""): ArtistRef = io {
        val fromSearch = artists(name, 1).firstOrNull()
        if (channelUrl.isBlank()) return@io fromSearch ?: ArtistRef(name)
        val channel = runCatching {
            val info = ChannelInfo.getInfo(service, channelUrl)
            ArtistRef(
                name = info.name.orEmpty().ifBlank { name },
                id = channelUrl,
                thumb = best(info.avatars).orEmpty(),
                subscribers = runCatching { info.subscriberCount.toString() }.getOrDefault(""),
                description = runCatching { info.description.orEmpty() }.getOrDefault(""),
            )
        }.getOrNull()
        channel ?: fromSearch ?: ArtistRef(name, channelUrl)
    }

    // ----------------------------------------------------------------- stream

    data class AudioSource(
        val dash: String? = null,
        val direct: String? = null,
        val mime: String? = null,
        val durationMs: Long = 0L,
        val bitrate: Int = 0,
        val qualityLabel: String = "",
        val hasVideo: Boolean = false,
        val availableKbps: List<Int> = emptyList(),
        val note: String = "",
    )

    /** The ladder the setting offers, in kbps. */
    val LADDER = listOf(48, 64, 96, 128, 160, 192, 256, 320)

    /** A refusal from the source itself, with text the player shows as-is. */
    class BlockedException(message: String) : Exception(message)

    /**
     * Asks the extractor for the stream, retrying once. YouTube answers some networks with
     * "Sign in to confirm that you're not a bot" or a region/age refusal; those are not broken
     * tracks, so they get their own message instead of the generic failure.
     */
    private fun fetchInfo(track: Track): StreamInfo {
        var last: Throwable? = null
        for (attempt in 1..2) {
            try {
                return StreamInfo.getInfo(service, track.url)
            } catch (error: Throwable) {
                android.util.Log.e("Watar", "StreamInfo failed for ${track.id} (attempt $attempt)", error)
                last = error
                val retryable = error is SignInConfirmNotBotException ||
                    error is AgeRestrictedContentException ||
                    error is GeographicRestrictionException
                if (!retryable) throw error
            }
        }
        throw when (last) {
            is SignInConfirmNotBotException -> BlockedException(
                t("يوتيوب رفض الطلب من الشبكة الحالية (تحقق أنك لست روبوت). جرّب شبكة أخرى أو VPN ثم أعد المحاولة."),
            )
            is AgeRestrictedContentException -> BlockedException(t("المقطع مقيّد بالعمر على يوتيوب"))
            is GeographicRestrictionException -> BlockedException(t("المقطع محجوب في منطقتك على يوتيوب"))
            else -> BlockedException(t("تعذر تشغيل هذا المقطع، جرّب أغنية أخرى"))
        }
    }

    /** Resolves a playable source. [high] picks the best audio bitrate, otherwise the lowest. */
    suspend fun resolve(track: Track, targetKbps: Int = 0, withVideo: Boolean = false): AudioSource = io {
        val info = fetchInfo(track)
        val durationMs = info.duration.coerceAtLeast(0L) * 1000L

        if (withVideo) {
            val muxed = info.videoStreams.filter {
                it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && !it.content.isNullOrBlank()
            }.maxByOrNull { it.resolution?.substringBefore('p')?.toIntOrNull() ?: 0 }
            val url = muxed?.content
            if (url != null) {
                return@io AudioSource(
                    direct = url,
                    mime = muxed.format?.mimeType ?: "video/mp4",
                    durationMs = durationMs,
                    qualityLabel = t("فيديو"),
                    hasVideo = true,
                )
            }
        }

        val audio = info.audioStreams.filter {
            it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && !it.content.isNullOrBlank()
        }
        val mapped = audio.mapNotNull(::toAudio).sortedBy { it.bitrate }
        val availableKbps = mapped.map { (it.bitrate / 1000).coerceAtLeast(1) }.distinct()
        val ordered = mapped.reversed()
        val chosen = if (targetKbps <= 0) mapped.lastOrNull() else mapped.minByOrNull {
            kotlin.math.abs(it.bitrate / 1000 - targetKbps)
        }
        val actualKbps = (chosen?.bitrate ?: 0) / 1000
        val note = when {
            targetKbps <= 0 || chosen == null -> ""
            actualKbps == targetKbps -> ""
            actualKbps < targetKbps -> fmtNearestBelow(actualKbps)
            else -> fmtNearestAbove(actualKbps)
        }

        if (mapped.isNotEmpty() && chosen != null) {
            val best = chosen
            val manifest = Dash.audio(durationMs / 1000L, ordered)
            if (manifest != null) {
                return@io AudioSource(
                    dash = manifest,
                    durationMs = durationMs,
                    bitrate = best.bitrate,
                    qualityLabel = "$actualKbps kbps",
                    availableKbps = availableKbps,
                    note = note,
                )
            }
            return@io AudioSource(
                direct = best.url,
                mime = best.mime,
                durationMs = durationMs,
                bitrate = best.bitrate,
                qualityLabel = "$actualKbps kbps",
                availableKbps = availableKbps,
                note = note,
            )
        }

        val muxed = info.videoStreams.firstOrNull {
            it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && !it.content.isNullOrBlank()
        } ?: throw IllegalStateException(t("لا يوجد بث صوتي متاح لهذا المقطع"))
        AudioSource(
            direct = muxed.content,
            mime = muxed.format?.mimeType ?: "video/mp4",
            durationMs = durationMs,
            qualityLabel = t("مدمج"),
            hasVideo = true,
        )
    }

    /** A progressive audio URL for downloading, without DASH range tricks. */
    suspend fun downloadUrl(track: Track, targetKbps: Int = 0): Pair<String, String>? = io {
        val info = runCatching { StreamInfo.getInfo(service, track.url) }.getOrNull() ?: return@io null
        val audio = info.audioStreams.filter {
            !it.content.isNullOrBlank()
        }.let { streams ->
            if (targetKbps <= 0) streams.maxByOrNull { it.averageBitrate }
            else streams.minByOrNull { kotlin.math.abs(it.averageBitrate - targetKbps) }
        }
        if (audio != null) {
            return@io (audio.content ?: return@io null) to (audio.format?.mimeType ?: "audio/mp4")
        }
        val muxed = info.videoStreams.firstOrNull {
            it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && !it.content.isNullOrBlank()
        } ?: return@io null
        (muxed.content ?: return@io null) to (muxed.format?.mimeType ?: "video/mp4")
    }



    // ----------------------------------------------------------------- mapping

    private fun toTrack(item: StreamInfoItem): Track? {
        val id = idOf(item.url) ?: return null
        val uploader = item.uploaderName.orEmpty()
        return Track(
            id = id,
            title = item.name.orEmpty(),
            artist = cleanArtist(uploader),
            thumb = best(item.thumbnails).orEmpty(),
            durationSec = item.duration.coerceAtLeast(0L),
            artistId = item.uploaderUrl.orEmpty(),
            video = item.streamType == org.schabi.newpipe.extractor.stream.StreamType.VIDEO_STREAM,
        )
    }

    /** YouTube channel names carry suffixes that no artist page would show. */
    fun cleanArtist(raw: String): String {
        var name = raw
        for (suffix in listOf(" - Topic", t(" - موضوع"), "Topic", "VEVO", "Official", "official")) {
            if (name.endsWith(suffix, ignoreCase = true)) name = name.dropLast(suffix.length).trim()
        }
        name = name.removeSuffix("-").trim()
        return name.ifBlank { raw }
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

    private fun best(images: List<Image>?): String? = images?.maxByOrNull { it.height }?.url
}
