package com.anir.watar.data

import com.anir.watar.ui.i18n.t
import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow

/** Every user setting in one place. Rustify's settings screen, mapped to a phone. */
object Prefs {
    private lateinit var prefs: SharedPreferences

    /** Bumped on every change so screens recompose without a setting-specific flow each. */
    val revision = MutableStateFlow(0)

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences("watar", Context.MODE_PRIVATE)
    }

    private fun bump() {
        revision.value = revision.value + 1
    }

    private fun putInt(key: String, value: Int) = prefs.edit().putInt(key, value).apply().also { bump() }
    private fun putBool(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply().also { bump() }
    private fun putString(key: String, value: String) = prefs.edit().putString(key, value).apply().also { bump() }
    private fun putLong(key: String, value: Long) = prefs.edit().putLong(key, value).apply().also { bump() }


    // ------------------------------------------------------------ language

    /** Empty means "follow the phone". */
    var langCode: String
        get() = prefs.getString("lang", "") ?: ""
        set(value) = putString("lang", value)

    val lang: Lang
        get() = if (langCode.isBlank()) Lang.deviceDefault() else Lang.from(langCode)

    /** Which catalogue the first screen chose: "spotify" or "youtube". */
    var source: String
        get() = prefs.getString("source", "") ?: ""
        set(value) = putString("source", value)

    /** CI only: pretend the first screen was answered with this choice. */
    var debugStart: String
        get() = prefs.getString("debug_start", "") ?: ""
        set(value) = putString("debug_start", value)

    /** A screen to open once on the next composition, then cleared. */
    var pendingRoute: String
        get() = prefs.getString("pending_route", "") ?: ""
        set(value) = putString("pending_route", value)

    /** False until the first screen has been answered once. */
    var onboarded: Boolean
        get() = prefs.getBoolean("onboarded", false)
        set(value) = putBool("onboarded", value)

    // ---------------------------------------------------------------- look

    var accent: Int
        get() = prefs.getInt("accent", 0)
        set(value) = putInt("accent", value)

    var artworkQuality: Int
        get() = prefs.getInt("art_quality", 1)
        set(value) = putInt("art_quality", value)

    var uiScale: Int
        get() = prefs.getInt("ui_scale", 80)
        set(value) = putInt("ui_scale", value.coerceIn(70, 130))

    var reduceMotion: Boolean
        get() = prefs.getBoolean("reduce_motion", false)
        set(value) = putBool("reduce_motion", value)

    var blurArtwork: Boolean
        get() = prefs.getBoolean("blur_art", true)
        set(value) = putBool("blur_art", value)

    var frameCap: Boolean
        get() = prefs.getBoolean("frame_cap", false)
        set(value) = putBool("frame_cap", value)

    var canvas: Boolean
        get() = prefs.getBoolean("canvas", false)
        set(value) = putBool("canvas", value)

    // ------------------------------------------------------------ playback

    /** Target bitrate in kbps, 0 meaning the best the track offers. */
    var qualityKbps: Int
        get() = prefs.getInt("quality_kbps", 0)
        set(value) = putInt("quality_kbps", value)

    var autoRadio: Boolean
        get() = prefs.getBoolean("auto_radio", true)
        set(value) = putBool("auto_radio", value)

    var shuffleOnStart: Boolean
        get() = prefs.getBoolean("shuffle_start", false)
        set(value) = putBool("shuffle_start", value)

    var fade: Boolean
        get() = prefs.getBoolean("fade", true)
        set(value) = putBool("fade", value)

    var repeat: Int
        get() = prefs.getInt("repeat", 0)
        set(value) = putInt("repeat", value)

    // -------------------------------------------------------------- library

    var libraryView: Int
        get() = prefs.getInt("lib_view", 1)
        set(value) = putInt("lib_view", value)

    var librarySort: Int
        get() = prefs.getInt("lib_sort", 0)
        set(value) = putInt("lib_sort", value)

    var librarySearch: Boolean
        get() = prefs.getBoolean("lib_search", true)
        set(value) = putBool("lib_search", value)

    var coversOnly: Boolean
        get() = prefs.getBoolean("lib_covers", false)
        set(value) = putBool("lib_covers", value)

    // -------------------------------------------------------------- storage

    var cacheLimitMb: Int
        get() = prefs.getInt("cache_mb", 512)
        set(value) = putInt("cache_mb", value)

    // ------------------------------------------------------- equalizer

    var eqEnabled: Boolean
        get() = prefs.getBoolean("eq_enabled", false)
        set(value) = putBool("eq_enabled", value)

    var eqPreset: String
        get() = prefs.getString("eq_preset", t("مسطح")).orEmpty()
        set(value) = putString("eq_preset", value)

    var eqEffect: String
        get() = prefs.getString("eq_effect", t("بدون")).orEmpty()
        set(value) = putString("eq_effect", value)

    var eqLevels: String
        get() = prefs.getString("eq_levels", "").orEmpty()
        set(value) = putString("eq_levels", value)

    var eqPreamp: Int
        get() = prefs.getInt("eq_preamp", 0)
        set(value) = putInt("eq_preamp", value)

    var eqCustomPresets: String
        get() = prefs.getString("eq_custom", "").orEmpty()
        set(value) = putString("eq_custom", value)

    // --------------------------------------------------------------- misc

    var lastTab: Int
        get() = prefs.getInt("last_tab", 0)
        set(value) = putInt("last_tab", value)

    var searchHistory: String
        get() = prefs.getString("search_history", "").orEmpty()
        set(value) = putString("search_history", value)

    /** CI helper: the screen a test launch should open, kept across process restarts. */
    var debugScreen: String
        get() = prefs.getString("debug_screen", "").orEmpty()
        set(value) = putString("debug_screen", value)

    var installPromptShown: Boolean
        get() = prefs.getBoolean("install_prompt", false)
        set(value) = putBool("install_prompt", value)

    var listenedSeconds: Long
        get() = prefs.getLong("listened", 0L)
        set(value) = putLong("listened", value)
}
