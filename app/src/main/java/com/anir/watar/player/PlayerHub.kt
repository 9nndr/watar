package com.anir.watar.player

import com.anir.watar.ui.i18n.fmtMinutes
import com.anir.watar.ui.i18n.fmtPlayError
import com.anir.watar.ui.i18n.t
import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.dash.manifest.DashManifestParser
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.MediaSession
import com.anir.watar.data.Downloads
import com.anir.watar.data.Library
import com.anir.watar.data.Music
import com.anir.watar.data.Net
import com.anir.watar.data.Prefs
import com.anir.watar.data.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream

/** One player for the whole app: the UI and the service share this process. */
object PlayerHub {

    data class Ui(
        val track: Track? = null,
        val isPlaying: Boolean = false,
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        val buffering: Boolean = false,
        val error: String? = null,
        val shuffle: Boolean = false,
        val repeat: Int = 0,
        val index: Int = 0,
        val queueSize: Int = 0,
        val radio: Boolean = false,
        val quality: String = "",
        val availableKbps: List<Int> = emptyList(),
        val qualityNote: String = "",
        val sleepAtMs: Long = 0L,
        val sleepLabel: String = "",
        val downloading: Boolean = false,
        val offline: Boolean = false,
        val video: Boolean = false,
    )

    val state = MutableStateFlow(Ui())
    val queueState = MutableStateFlow<List<Track>>(emptyList())
    var queue: List<Track>
        get() = queueState.value
        private set(value) {
            queueState.value = value
            state.update { it.copy(queueSize = value.size) }
        }

    private var exo: ExoPlayer? = null
    private var session: MediaSession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var loadJob: Job? = null
    private var sleepJob: Job? = null
    private var currentIndex = 0
    private var loadingMore = false
    private var retriedFresh = false
    private var shuffledOrder: List<Int> = emptyList()
    private val resolved = LinkedHashMap<String, Music.AudioSource>()

    private fun cacheKey(track: Track): String =
        "${track.key}|${Prefs.qualityKbps}|${Prefs.canvas && track.video}"

    val player: ExoPlayer? get() = exo
    val mediaSession: MediaSession? get() = session

    private val dataSourceFactory by lazy {
        OkHttpDataSource.Factory(Net.client).setUserAgent(Net.UA)
    }

    fun attachSession(mediaSession: MediaSession) {
        session = mediaSession
    }

    fun ensure(context: Context) {
        if (exo != null) return
        val p = ExoPlayer.Builder(context.applicationContext).build()
        p.setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .setUsage(C.USAGE_MEDIA)
                .build(),
            true,
        )
        p.setHandleAudioBecomingNoisy(true)
        p.setWakeMode(C.WAKE_MODE_NETWORK)
        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                state.update { it.copy(isPlaying = isPlaying) }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> state.update { it.copy(buffering = true) }
                    Player.STATE_READY -> state.update {
                        val duration = p.duration.takeIf { d -> d > 0 } ?: it.durationMs
                        it.copy(buffering = false, durationMs = duration)
                    }
                    Player.STATE_ENDED -> advance(auto = true)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                android.util.Log.e("Watar", "player error", error)
                val http = (error.cause as? androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException)?.responseCode
                if ((http == 403 || http == 410) && !retriedFresh) {
                    retriedFresh = true
                    resolved.clear()
                    state.update { it.copy(buffering = true, error = null, qualityNote = t("رابط البث انتهى، بنجيبه من جديد")) }
                    load(currentIndex, autoPlay = true)
                    return
                }
                state.update {
                    it.copy(
                        buffering = false,
                        error = when (http) {
                            403, 410 -> t("يوتيوب رفض رابط البث (403). المصدر محتاج توكن تشغيل، مش مشكلة في المقطع.")
                            404 -> t("المقطع مش موجود على المصدر")
                            null -> t("تعذر تشغيل هذا المقطع")
                            else -> fmtPlayError(http)
                        },
                    )
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                Eq.attach(audioSessionId)
            }
        })
        exo = p
        Eq.enabled.value = Prefs.eqEnabled
        Eq.preset.value = Prefs.eqPreset
        Eq.effect.value = Prefs.eqEffect
        Eq.preamp.value = Prefs.eqPreamp
        if (Prefs.eqLevels.isNotBlank()) {
            Eq.levels.value = Prefs.eqLevels.split(',').mapNotNull { it.trim().toIntOrNull() }
        }
        state.update { it.copy(repeat = Prefs.repeat, shuffle = Prefs.shuffleOnStart) }
        p.repeatMode = if (Prefs.repeat == 2) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        tick()
    }

    private fun tick() {
        scope.launch {
            while (true) {
                val p = exo
                if (p != null && p.isPlaying) {
                    state.update { it.copy(positionMs = p.currentPosition.coerceAtLeast(0L)) }
                }
                delay(500)
            }
        }
    }

    fun play(tracks: List<Track>, startIndex: Int = 0) {
        val list = Library.filterBlocked(tracks)
        if (list.isEmpty()) return
        queue = list
        buildShuffleOrder()
        load(startIndex.coerceIn(0, list.lastIndex))
    }

    fun playSingle(track: Track) = play(listOf(track), 0)

    /** Plays a plain audio URL. Used by the CI smoke test to verify the player without YouTube. */
    fun playUrl(url: String, title: String = t("اختبار الصوت")) {
        val p = exo ?: return
        val track = Track(id = "debug-audio", title = title, artist = t("اختبار"), thumb = "", durationSec = 0L)
        queue = listOf(track)
        currentIndex = 0
        state.update {
            it.copy(
                track = track,
                buffering = true,
                error = null,
                positionMs = 0L,
                durationMs = 0L,
                index = 0,
                quality = t("اختبار"),
            )
        }
        runCatching {
            val item = MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(url)
                .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(t("اختبار")).build())
                .build()
            p.setMediaSource(ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(item))
            p.prepare()
            p.play()
        }.onFailure { error ->
            android.util.Log.e("Watar", "debug url playback failed", error)
            state.update { it.copy(buffering = false, error = t("تعذر تشغيل المقطع")) }
        }
    }

    // ------------------------------------------------------------- queue

    fun enqueue(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val existing = queue.map { it.key }.toSet()
        queue = queue + tracks.filterNot { it.key in existing }
        buildShuffleOrder()
    }

    fun playNext(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val list = queue.toMutableList()
        val insert = (currentIndex + 1).coerceIn(0, list.size)
        list.addAll(insert, tracks)
        queue = list
        buildShuffleOrder()
    }

    fun removeFromQueue(index: Int) {
        if (index !in queue.indices) return
        val list = queue.toMutableList()
        list.removeAt(index)
        queue = list
        if (index < currentIndex) currentIndex -= 1
        buildShuffleOrder()
    }

    fun moveInQueue(from: Int, to: Int) {
        if (from !in queue.indices || to !in queue.indices) return
        val list = queue.toMutableList()
        val item = list.removeAt(from)
        list.add(to, item)
        queue = list
        if (from == currentIndex) currentIndex = to else if (from < currentIndex && to >= currentIndex) currentIndex -= 1
        else if (from > currentIndex && to <= currentIndex) currentIndex += 1
    }

    fun clearQueue() {
        val current = state.value.track
        queue = if (current != null) listOf(current) else emptyList()
        currentIndex = 0
    }

    private fun buildShuffleOrder() {
        shuffledOrder = queue.indices.shuffled()
    }

    // ---------------------------------------------------------- playback

    private fun load(index: Int, autoPlay: Boolean = true) {
        val list = queue
        if (index !in list.indices) return
        currentIndex = index
        retriedFresh = false
        val track = list[index]
        Library.addRecent(track)
        state.update {
            it.copy(
                track = track,
                buffering = true,
                error = null,
                positionMs = 0L,
                durationMs = track.durationSec * 1000L,
                index = index,
                offline = Downloads.isDownloaded(track),
                video = Prefs.canvas && track.video,
            )
        }
        fadeOutAndSwap(track, autoPlay)
    }

    private fun fadeOutAndSwap(track: Track, autoPlay: Boolean) {
        val p = exo ?: return
        loadJob?.cancel()
        val fade = Prefs.fade
        loadJob = scope.launch {
            if (fade && p.isPlaying) {
                val start = p.volume
                for (step in 1..6) {
                    p.volume = start * (1f - step / 6f)
                    delay(45)
                }
            }
            val local = Downloads.file(track)
            if (local != null) {
                runCatching {
                    val item = MediaItem.Builder()
                        .setMediaId(track.key)
                        .setUri(Uri.fromFile(local))
                        .setMediaMetadata(metadata(track))
                        .build()
                    p.setMediaSource(ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(item))
                    p.prepare()
                    if (autoPlay) p.play()
                    p.volume = 1f
                    state.update { it.copy(buffering = false, quality = t("منزّل"), offline = true) }
                }.onFailure { error ->
                    android.util.Log.e("Watar", "local playback failed", error)
                    state.update { it.copy(buffering = false, error = t("تعذر تشغيل الملف المنزّل")) }
                }
                return@launch
            }
            val key = cacheKey(track)
            val result = runCatching {
                resolved.remove(key) ?: Music.resolve(
                    track,
                    targetKbps = Prefs.qualityKbps,
                    withVideo = Prefs.canvas && track.video,
                )
            }
            val source = result.getOrNull()
            if (source == null) {
                android.util.Log.e("Watar", "resolve failed for ${track.id}", result.exceptionOrNull())
                val reason = (result.exceptionOrNull() as? Music.BlockedException)?.message
                state.update {
                    it.copy(buffering = false, error = reason ?: t("تعذر تشغيل هذا المقطع، جرّب أغنية أخرى"))
                }
                return@launch
            }
            runCatching {
                val item = buildMediaItem(track, source)
                p.setMediaSource(item.first, false)
                p.prepare()
                if (autoPlay) p.play()
                p.volume = 1f
                state.update {
                    it.copy(
                        buffering = false,
                        durationMs = if (source.durationMs > 0) source.durationMs else it.durationMs,
                        quality = source.qualityLabel,
                        availableKbps = source.availableKbps,
                        qualityNote = source.note,
                        video = source.hasVideo,
                    )
                }
                prefetchNext()
                keepRadioAhead()
            }.onFailure { error ->
                android.util.Log.e("Watar", "playback setup failed for ${track.id}", error)
                state.update { s -> s.copy(buffering = false, error = t("تعذر تشغيل هذا المقطع")) }
            }
        }
    }

    private fun metadata(track: Track): MediaMetadata = MediaMetadata.Builder()
        .setTitle(track.title)
        .setArtist(track.artist)
        .setAlbumTitle(track.album.ifBlank { track.artist })
        .setArtworkUri(track.thumb.takeIf { it.isNotBlank() }?.let(Uri::parse))
        .build()

    private fun buildMediaItem(
        track: Track,
        source: Music.AudioSource,
    ): Pair<androidx.media3.exoplayer.source.MediaSource, MediaItem> {
        val base = MediaItem.Builder()
            .setMediaId(track.id)
            .setMediaMetadata(metadata(track))

        val dash = source.dash
        if (dash != null) {
            val uri = Uri.parse(track.url)
            val manifest = DashManifestParser().parse(uri, ByteArrayInputStream(dash.toByteArray()))
            val item = base.setUri(uri).setMimeType(MimeTypes.APPLICATION_MPD).build()
            val mediaSource = DashMediaSource.Factory(dataSourceFactory).createMediaSource(manifest, item)
            return mediaSource to item
        }

        val direct = source.direct ?: throw IllegalStateException(t("لا يوجد بث متاح"))
        val item = base.setUri(direct).build()
        val mediaSource = ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(item)
        return mediaSource to item
    }

    /** Resolves the next song while this one plays, so advancing does not wait on the network. */
    private fun prefetchNext() {
        val next = queue.getOrNull(currentIndex + 1) ?: return
        if (Downloads.isDownloaded(next)) return
        val key = cacheKey(next)
        if (resolved.containsKey(key)) return
        scope.launch {
            runCatching {
                Music.resolve(next, targetKbps = Prefs.qualityKbps, withVideo = Prefs.canvas && next.video)
            }.getOrNull()?.let { source ->
                if (resolved.size > 6) resolved.clear()
                resolved[key] = source
            }
        }
    }

    /** Infinite radio: tops the queue up while two songs are still waiting, so playback never stops. */
    private fun keepRadioAhead() {
        if (!Prefs.autoRadio || loadingMore) return
        val remaining = queue.size - currentIndex - 1
        if (remaining > 2) return
        val seed = queue.lastOrNull() ?: return
        loadingMore = true
        scope.launch {
            val more = runCatching { Music.related(seed) }.getOrDefault(emptyList())
            loadingMore = false
            if (more.isNotEmpty()) {
                val existing = queue.map { it.key }.toSet()
                val fresh = more.filterNot { it.key in existing }
                if (fresh.isNotEmpty()) {
                    queue = queue + fresh
                    buildShuffleOrder()
                    prefetchNext()
                }
            }
        }
    }

    fun toggle() {
        val p = exo ?: return
        if (p.isPlaying) p.pause() else {
            if (p.playbackState == Player.STATE_IDLE || p.playbackState == Player.STATE_ENDED) {
                load(currentIndex)
            } else p.play()
        }
    }

    fun next() = advance(auto = false)

    fun previous() {
        val p = exo ?: return
        if (p.currentPosition > 4000) {
            p.seekTo(0)
            return
        }
        val index = if (currentIndex > 0) currentIndex - 1 else if (state.value.repeat == 1) queue.lastIndex else 0
        load(index)
    }

    fun seekTo(ms: Long) {
        exo?.seekTo(ms.coerceAtLeast(0L))
        state.update { it.copy(positionMs = ms) }
    }

    /** Switches the stream tier for the current song and every song after it. */
    fun setQuality(kbps: Int) {
        Prefs.qualityKbps = kbps
        val position = exo?.currentPosition ?: 0L
        val playing = exo?.isPlaying == true
        load(currentIndex, autoPlay = playing)
        scope.launch {
            delay(700)
            if (position > 0) exo?.seekTo(position)
        }
    }

    fun setShuffle(value: Boolean) {
        state.update { it.copy(shuffle = value) }
        buildShuffleOrder()
    }

    fun setRepeat(mode: Int) {
        state.update { it.copy(repeat = mode) }
        Prefs.repeat = mode
        exo?.repeatMode = if (mode == 2) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    // ------------------------------------------------------- sleep timer

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            state.update { it.copy(sleepAtMs = 0L, sleepLabel = "") }
            return
        }
        val until = System.currentTimeMillis() + minutes * 60_000L
        state.update { it.copy(sleepAtMs = until, sleepLabel = fmtMinutes(minutes)) }
        sleepJob = scope.launch {
            delay(minutes * 60_000L)
            exo?.pause()
            state.update { it.copy(sleepAtMs = 0L, sleepLabel = "") }
        }
    }

    fun setSleepAtTrackEnd() {
        sleepJob?.cancel()
        state.update { it.copy(sleepLabel = t("نهاية المقطع")) }
        scope.launch {
            val duration = state.value.durationMs
            val position = exo?.currentPosition ?: 0L
            val remaining = (duration - position).coerceAtLeast(0L)
            delay(remaining)
            exo?.pause()
            state.update { it.copy(sleepLabel = "") }
        }
    }

    fun clearSleepTimer() {
        sleepJob?.cancel()
        state.update { it.copy(sleepAtMs = 0L, sleepLabel = "") }
    }

    // --------------------------------------------------------- advancing

    private fun advance(auto: Boolean) {
        val list = queue
        if (list.isEmpty()) return
        if (state.value.repeat == 2) {
            load(currentIndex)
            return
        }
        if (state.value.shuffle && list.size > 1) {
            val order = shuffledOrder.ifEmpty { list.indices.toList() }
            val position = order.indexOf(currentIndex)
            val nextIndex = order.getOrNull(position + 1) ?: order.first()
            load(nextIndex)
            return
        }
        if (currentIndex + 1 < list.size) {
            load(currentIndex + 1)
            return
        }
        if (state.value.repeat == 1) {
            load(0)
            return
        }
        if (auto && Prefs.autoRadio && !loadingMore) {
            loadingMore = true
            state.update { it.copy(radio = true) }
            scope.launch {
                val seed = list.lastOrNull()
                val more = if (seed != null) runCatching { Music.related(seed) }.getOrDefault(emptyList()) else emptyList()
                loadingMore = false
                if (more.isEmpty()) {
                    exo?.pause()
                    state.update { it.copy(radio = false) }
                } else {
                    val existing = queue.map { it.key }.toSet()
                    queue = queue + more.filterNot { it.key in existing }
                    buildShuffleOrder()
                    state.update { it.copy(radio = false) }
                    load(currentIndex + 1)
                }
            }
            return
        }
        exo?.pause()
        exo?.seekTo(0)
    }

    fun stop() {
        exo?.pause()
        exo?.clearMediaItems()
        state.value = Ui()
        queue = emptyList()
        currentIndex = 0
    }
}
