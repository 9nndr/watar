package com.anir.watar.ui.i18n

import androidx.compose.runtime.compositionLocalOf
import com.anir.watar.data.Lang
import com.anir.watar.data.Prefs

/**
 * Text lookup. Arabic is the source language and the key: every string in the app is written in
 * Arabic and [t] swaps it for the chosen language. A missing translation falls back to the Arabic
 * so a half-filled table can never blank a screen.
 */
object Strings {
    @Volatile
    var current: Lang = Lang.AR
        private set

    fun set(lang: Lang) {
        current = lang
    }

    fun t(ar: String): String {
        val lang = current
        if (lang == Lang.AR) return ar
        return Tables.lookup(lang, ar) ?: ar
    }
}

/** The language chosen right now, for direction and for anything that needs the tag. */
val LocalLang = compositionLocalOf { Prefs.lang }

fun t(ar: String): String = Strings.t(ar)
