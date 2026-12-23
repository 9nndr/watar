package com.anir.watar

import com.anir.watar.ui.i18n.t
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.anir.watar.player.PlaybackService
import com.anir.watar.player.PlayerHub
import com.anir.watar.ui.WatarApp

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        PlayerHub.ensure(this)
        runCatching { startService(Intent(this, PlaybackService::class.java)) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 11)
        }

        intent?.getStringExtra("watar_debug_lang")?.let { com.anir.watar.data.Prefs.langCode = it }
        intent?.getStringExtra("watar_debug_start")?.let { com.anir.watar.data.Prefs.debugStart = it }
        handleSpotify(intent)
        val debugScreen = intent.getStringExtra("watar_debug_screen")
        if (debugScreen != null) com.anir.watar.data.Prefs.debugScreen = debugScreen
        com.anir.watar.ui.DebugNav.set(debugScreen ?: com.anir.watar.data.Prefs.debugScreen.takeIf { it.isNotBlank() })
        handleDebugAudio(intent)
        handleDebugProbe(intent)
        setContent { WatarApp() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleSpotify(intent)
        val debugScreen = intent.getStringExtra("watar_debug_screen")
        if (debugScreen != null) com.anir.watar.data.Prefs.debugScreen = debugScreen
        com.anir.watar.ui.DebugNav.set(debugScreen ?: com.anir.watar.data.Prefs.debugScreen.takeIf { it.isNotBlank() })
        handleDebugAudio(intent)
        handleDebugProbe(intent)
    }


    /**
     * CI proof of real playback: search, resolve through the extractor (po_token included),
     * then fetch the first bytes of the audio stream so the log shows the HTTP code the
     * player would get. Run with: am start ... --es watar_debug_probe "<query>"
     */
    private fun handleDebugProbe(intent: Intent?) {
        val query = intent?.getStringExtra("watar_debug_probe") ?: return
        lifecycleScope.launch {
            val tag = "WatarProof"
            try {
                val found = com.anir.watar.data.Music.songs(query, 3)
                android.util.Log.i(tag, "query=$query found=${found.size}")
                val track = found.firstOrNull()
                if (track == null) {
                    android.util.Log.e(tag, "no track for query=$query")
                    return@launch
                }
                android.util.Log.i(tag, "track=${track.title} id=${track.id} url=${track.url}")
                val source = com.anir.watar.data.Music.resolve(
                    track,
                    com.anir.watar.data.Prefs.qualityKbps,
                    false,
                )
                val direct = source.direct
                if (direct.isNullOrBlank()) {
                    android.util.Log.e(tag, "no direct url for ${track.id} note=${source.note}")
                    return@launch
                }
                val pot = direct.contains("pot=")
                android.util.Log.i(
                    tag,
                    "resolved mime=${source.mime} kbps=${source.bitrate / 1000} pot=$pot host=${android.net.Uri.parse(direct).host}",
                )
                val request = okhttp3.Request.Builder()
                    .url(direct)
                    .header("User-Agent", com.anir.watar.data.Net.UA)
                    .header("Range", "bytes=0-4095")
                    .build()
                com.anir.watar.data.Net.client.newCall(request).execute().use { response ->
                    val bytes = response.body.bytes()
                    android.util.Log.i(
                        tag,
                        "http=${response.code} type=${response.header("Content-Type")} bytes=${bytes.size} pot=$pot",
                    )
                }
            } catch (t: Throwable) {
                android.util.Log.e(tag, "probe failed: ${t.message}", t)
            }
        }
    }

    /** Hardware and headset keys, the phone counterpart of Rustify's keyboard shortcuts. */
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> {
                PlayerHub.toggle()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                PlayerHub.toggle()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                PlayerHub.toggle()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_NEXT -> {
                PlayerHub.next()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                PlayerHub.previous()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                PlayerHub.seekTo(PlayerHub.state.value.positionMs + 10_000)
                return true
            }
            KeyEvent.KEYCODE_MEDIA_REWIND -> {
                PlayerHub.seekTo((PlayerHub.state.value.positionMs - 10_000).coerceAtLeast(0))
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun handleSpotify(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme != "watar") return
        lifecycleScope.launch {
            com.anir.watar.data.SpotifyAuth.complete(data)
        }
    }

    private fun handleDebugAudio(intent: Intent?) {
        val url = intent?.getStringExtra("watar_debug_audio") ?: return
        PlayerHub.playUrl(url, intent.getStringExtra("watar_debug_title") ?: t("اختبار الصوت"))
    }
}
