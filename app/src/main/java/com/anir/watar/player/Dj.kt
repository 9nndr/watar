package com.anir.watar.player

import android.content.Context
import android.speech.tts.TextToSpeech
import com.anir.watar.data.Prefs
import java.util.Locale

/** Rustify's DJ, on a phone: short spoken intros from the system voice. */
object Dj {

    private var tts: TextToSpeech? = null
    private var ready = false
    var lastLine: String = ""
        private set

    fun init(context: Context) {
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                runCatching {
                    tts?.language = Locale("ar")
                    tts?.setSpeechRate(0.98f)
                }
            }
        }
    }

    fun announce(title: String, artist: String) {
        if (!Prefs.djVoice) return
        val engine = tts ?: return
        if (!ready) return
        val line = buildString {
            append("الآن")
            append("، ")
            append(title)
            if (artist.isNotBlank()) {
                append("، ")
                append(artist)
            }
        }
        lastLine = line
        runCatching { engine.speak(line, TextToSpeech.QUEUE_FLUSH, null, "dj-${System.currentTimeMillis()}") }
    }

    fun stop() {
        runCatching { tts?.stop() }
    }
}
