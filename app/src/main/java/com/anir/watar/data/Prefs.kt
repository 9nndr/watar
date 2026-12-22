package com.anir.watar.data

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences("watar", Context.MODE_PRIVATE)
    }

    var accent: Int
        get() = prefs.getInt("accent", 0)
        set(value) = prefs.edit().putInt("accent", value).apply()

    var autoRadio: Boolean
        get() = prefs.getBoolean("auto_radio", true)
        set(value) = prefs.edit().putBoolean("auto_radio", value).apply()

    var shuffleOnStart: Boolean
        get() = prefs.getBoolean("shuffle_start", false)
        set(value) = prefs.edit().putBoolean("shuffle_start", value).apply()

    var eqEnabled: Boolean
        get() = prefs.getBoolean("eq_enabled", false)
        set(value) = prefs.edit().putBoolean("eq_enabled", value).apply()

    var eqPreset: String
        get() = prefs.getString("eq_preset", "مسطح").orEmpty()
        set(value) = prefs.edit().putString("eq_preset", value).apply()

    var eqEffect: String
        get() = prefs.getString("eq_effect", "بدون").orEmpty()
        set(value) = prefs.edit().putString("eq_effect", value).apply()

    var eqLevels: String
        get() = prefs.getString("eq_levels", "").orEmpty()
        set(value) = prefs.edit().putString("eq_levels", value).apply()
}
