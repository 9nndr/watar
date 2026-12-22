package com.anir.watar

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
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

        com.anir.watar.ui.DebugNav.start = intent.getStringExtra("watar_debug_screen")
        handleDebugAudio(intent)
        setContent { WatarApp() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        com.anir.watar.ui.DebugNav.start = intent.getStringExtra("watar_debug_screen")
        handleDebugAudio(intent)
    }

    private fun handleDebugAudio(intent: Intent?) {
        val url = intent?.getStringExtra("watar_debug_audio") ?: return
        PlayerHub.playUrl(url, intent.getStringExtra("watar_debug_title") ?: "اختبار الصوت")
    }
}
