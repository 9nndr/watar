package com.anir.watar.player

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
    )

    val state = MutableStateFlow(Ui())
    var queue: List<Track> = emptyList()
        private set

    private var exo: ExoPlayer? = null
    private var session: MediaSession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var loadJob: Job? = null
    private var currentIndex = 0
    private var loadingMore = false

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
                state.update { it.copy(buffering = false, error = "تعذر تشغيل هذا المقطع") }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                Eq.attach(audioSessionId)
            }
        })
        exo = p
        Eq.enabled.value = Prefs.eqEnabled
        Eq.preset.value = Prefs.eqPreset
        Eq.effect.value = Prefs.eqEffect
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
        if (tracks.isEmpty()) return
        queue = tracks
        state.update { it.copy(queueSize = tracks.size, shuffle = it.shuffle) }
        load(startIndex.coerceIn(0, tracks.lastIndex))
    }

    fun playSingle(track: Track) = play(listOf(track), 0)

    /** Plays a plain audio URL. Used by the CI smoke test to verify the player without YouTube. */
    fun playUrl(url: String, title: String = "اختبار الصوت") {
        val p = exo ?: return
        val track = Track(id = "debug-audio", title = title, artist = "اختبار", thumb = "", durationSec = 0L)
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
                queueSize = 1,
            )
        }
        runCatching {
            val item = MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(url)
                .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist("اختبار").build())
                .build()
            p.setMediaSource(ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(item))
            p.prepare()
            p.play()
        }.onFailure { error ->
            android.util.Log.e("Watar", "debug url playback failed", error)
            state.update { it.copy(buffering = false, error = "تعذر تشغيل المقطع") }
        }
    }

    fun enqueueNext(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        queue = queue + tracks
        state.update { it.copy(queueSize = queue.size) }
    }

    private fun load(index: Int, autoPlay: Boolean = true) {
        val list = queue
        if (index !in list.indices) return
        currentIndex = index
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
                queueSize = list.size,
            )
        }
        loadJob?.cancel()
        loadJob = scope.launch {
            val result = runCatching { Music.resolve(track) }
            val source = result.getOrNull()
            if (source == null) {
                android.util.Log.e("Watar", "resolve failed for ${track.id}", result.exceptionOrNull())
                state.update {
                    it.copy(
                        buffering = false,
                        error = "تعذر تشغيل هذا المقطع: " + (result.exceptionOrNull()?.message ?: ""),
                    )
                }
                return@launch
            }
            android.util.Log.i("Watar", "resolved ${track.id} dash=" + (source.dash != null) + " direct=" + (source.direct != null))
            val p = exo ?: return@launch
            runCatching {
                val item = buildMediaItem(track, source)
                p.setMediaSource(item.first, false)
                p.prepare()
                if (autoPlay) p.play()
                state.update {
                    it.copy(
                        buffering = false,
                        durationMs = if (source.durationMs > 0) source.durationMs else it.durationMs,
                    )
                }
            }.onFailure { error ->
                android.util.Log.e("Watar", "playback setup failed for ${track.id}", error)
                state.update { s -> s.copy(buffering = false, error = "تعذر تشغيل هذا المقطع") }
            }
        }
    }

    private fun buildMediaItem(
        track: Track,
        source: Music.AudioSource,
    ): Pair<androidx.media3.exoplayer.source.MediaSource, MediaItem> {
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.artist)
            .setArtworkUri(track.thumb.takeIf { it.isNotBlank() }?.let(Uri::parse))
            .build()
        val base = MediaItem.Builder()
            .setMediaId(track.id)
            .setMediaMetadata(metadata)

        val dash = source.dash
        if (dash != null) {
            val uri = Uri.parse(track.url)
            val manifest = DashManifestParser().parse(uri, ByteArrayInputStream(dash.toByteArray()))
            val item = base.setUri(uri).setMimeType(MimeTypes.APPLICATION_MPD).build()
            val mediaSource = DashMediaSource.Factory(dataSourceFactory).createMediaSource(manifest, item)
            return mediaSource to item
        }

        val direct = source.direct ?: throw IllegalStateException("لا يوجد بث متاح")
        val item = base.setUri(direct).build()
        val mediaSource = ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(item)
        return mediaSource to item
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

    fun setShuffle(value: Boolean) {
        state.update { it.copy(shuffle = value) }
    }

    fun setRepeat(mode: Int) {
        state.update { it.copy(repeat = mode) }
        exo?.repeatMode = if (mode == 2) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    private fun advance(auto: Boolean) {
        val list = queue
        if (list.isEmpty()) return
        if (state.value.repeat == 2) {
            load(currentIndex)
            return
        }
        if (state.value.shuffle && list.size > 1) {
            var next = currentIndex
            while (next == currentIndex) next = list.indices.random()
            load(next)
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
                    queue = queue + more
                    state.update { it.copy(queueSize = queue.size, radio = false) }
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
