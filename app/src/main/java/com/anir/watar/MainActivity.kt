package com.anir.watar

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

        handleSpotify(intent)
        val debugScreen = intent.getStringExtra("watar_debug_screen")
        if (debugScreen != null) com.anir.watar.data.Prefs.debugScreen = debugScreen
        com.anir.watar.ui.DebugNav.set(debugScreen ?: com.anir.watar.data.Prefs.debugScreen.takeIf { it.isNotBlank() })
        handleDebugAudio(intent)
        setContent { WatarApp() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleSpotify(intent)
        val debugScreen = intent.getStringExtra("watar_debug_screen")
        if (debugScreen != null) com.anir.watar.data.Prefs.debugScreen = debugScreen
        com.anir.watar.ui.DebugNav.set(debugScreen ?: com.anir.watar.data.Prefs.debugScreen.takeIf { it.isNotBlank() })
        handleDebugAudio(intent)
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
        PlayerHub.playUrl(url, intent.getStringExtra("watar_debug_title") ?: "اختبار الصوت")
    }
}
