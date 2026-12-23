package com.anir.watar.data

import java.util.Locale

/** The four languages the app ships with. Arabic is the original, the rest are translations. */
enum class Lang(val code: String, val label: String, val rtl: Boolean) {
    AR("ar", "العربية", true),
    EN("en", "English", false),
    FR("fr", "Français", false),
    DE("de", "Deutsch", false),
    ;

    companion object {
        fun from(code: String): Lang = entries.firstOrNull { it.code == code } ?: AR

        /** What the phone is set to; a language we do not have falls back to English. */
        fun deviceDefault(): Lang {
            val tag = Locale.getDefault().language
            return entries.firstOrNull { it.code == tag } ?: EN
        }
    }
}
