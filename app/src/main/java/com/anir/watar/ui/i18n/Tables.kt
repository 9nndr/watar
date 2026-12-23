package com.anir.watar.ui.i18n

import com.anir.watar.data.Lang

/**
 * Translations keyed by the Arabic source string. Generated and reviewed by hand; a key that is
 * missing here shows the Arabic instead, which is why the tables can be filled in over time.
 */
object Tables {
    fun lookup(lang: Lang, ar: String): String? = when (lang) {
        Lang.AR -> ar
        Lang.EN -> EN[ar]
        Lang.FR -> FR[ar]
        Lang.DE -> DE[ar]
    }

    val EN: Map<String, String> = mapOf()
    val FR: Map<String, String> = mapOf()
    val DE: Map<String, String> = mapOf()
}
