package com.anir.watar.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Palette {
    val bg = Color(0xFF08090D)
    val bgSoft = Color(0xFF0D0F15)
    val text = Color(0xFFF3F4F8)
    val textDim = Color(0xFFA4A9B8)
    val textFaint = Color(0xFF6D7382)
    val danger = Color(0xFFFF8A9B)
    val good = Color(0xFF8DE6C0)
}

data class AccentOption(val label: String, val light: Color, val deep: Color)

val accentOptions = listOf(
    AccentOption("بنفسجي", Color(0xFFBFB0FF), Color(0xFF6C5CE7)),
    AccentOption("نعناعي", Color(0xFF8FEBD1), Color(0xFF1E9E82)),
    AccentOption("عنبري", Color(0xFFFFD399), Color(0xFFD08A2C)),
    AccentOption("وردي", Color(0xFFFFB0C2), Color(0xFFBE4C68)),
)

val LocalAccent = staticCompositionLocalOf { accentOptions[0] }

private val typography = Typography(
    displayLarge = TextStyle(fontSize = 34.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 19.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun WatarTheme(accentIndex: Int, content: @Composable () -> Unit) {
    val accent = accentOptions[accentIndex.coerceIn(0, accentOptions.lastIndex)]
    val scheme = darkColorScheme(
        primary = accent.light,
        onPrimary = Color(0xFF14101F),
        secondary = accent.deep,
        background = Palette.bg,
        onBackground = Palette.text,
        surface = Palette.bgSoft,
        onSurface = Palette.text,
        surfaceVariant = Color(0xFF161923),
        onSurfaceVariant = Palette.textDim,
        error = Palette.danger,
    )
    CompositionLocalProvider(LocalAccent provides accent) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
