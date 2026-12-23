package com.anir.watar

import android.app.Application
import com.anir.watar.data.Downloads
import com.anir.watar.data.Library
import com.anir.watar.data.Music
import com.anir.watar.data.Net
import com.anir.watar.data.Prefs
import com.anir.watar.data.SpotifyAuth
import com.anir.watar.player.PlayerHub

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        Prefs.init(this)
        SpotifyAuth.init(this)
        Library.init(this)
        Downloads.init(this)
        Net.init()
        Music.configure()
        PlayerHub.ensure(this)
    }

    companion object {
        lateinit var instance: App
            private set
    }
}
