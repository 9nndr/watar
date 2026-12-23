package com.anir.watar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.anir.watar.data.Lang
import com.anir.watar.data.Prefs
import com.anir.watar.data.SpotifyAuth
import com.anir.watar.ui.components.glass
import com.anir.watar.ui.i18n.t
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette

/**
 * The first screen: one decision, two clear roads. Spotify brings the account and its playlists,
 * YouTube Music needs nothing at all. Reachable again from settings so he can switch later.
 */
@Composable
fun StartScreen(
    onSpotify: () -> Boolean,
    onYouTube: () -> Boolean,
    onSkip: (() -> Unit)? = null,
    autoClick: String = "",
) {
    val accent = LocalAccent.current
    val signedIn = SpotifyAuth.isSignedIn()
    var message by remember { mutableStateOf("") }
    // CI drives the two cards without a finger; the transition is the same one a tap makes.
    LaunchedEffect(autoClick) {
        when (autoClick) {
            "spotify" -> if (!onSpotify()) message = t("تعذر فتح صفحة Spotify")
            "youtube" -> onYouTube()
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 26.dp),
    ) {
        Spacer(Modifier.height(26.dp))
        Text(t(t("وتر")), style = MaterialTheme.typography.displaySmall, color = Palette.text)
        Spacer(Modifier.height(8.dp))
        Text(
            t(t("موسيقاك كلها في مكان واحد. اختار تبدأ إزاي، وتقدر تغيّر في أي وقت من الإعدادات.")),
            style = MaterialTheme.typography.bodyLarge,
            color = Palette.textDim,
        )
        Spacer(Modifier.height(26.dp))

        ChoiceCard(
            title = t(t("التسجيل بحساب Spotify")),
            body = t(t("قوائمك وأغانيك المحفوظة والفنانين اللي بتتابعهم، وكلها تتشغل من يوتيوب ميوزيك.")),
            badge = if (signedIn) t(t("متصل بالفعل")) else null,
            primary = true,
            accent = accent.light,
            onClick = {
                message = ""
                if (!onSpotify()) message = t("تعذر فتح صفحة Spotify")
            },
        )
        Spacer(Modifier.height(14.dp))
        ChoiceCard(
            title = t(t("المتابعة من غير تسجيل")),
            body = t(t("يوتيوب ميوزيك مباشرة: بحث وتشغيل وتحميل من غير أي حساب.")),
            badge = null,
            primary = false,
            accent = accent.light,
            onClick = {
                message = ""
                onYouTube()
            },
        )

        if (onSkip != null) {
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier.fillMaxWidth().clickable { onSkip() }.padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(t(t("إلغاء")), style = MaterialTheme.typography.labelLarge, color = Palette.textFaint)
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(t(t("اللغة")), style = MaterialTheme.typography.titleMedium, color = Palette.text)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LangChips(accent.light)
        }
        Spacer(Modifier.height(40.dp))
    }
}

/** Language chooser: "device language" first, then the four the app carries. */
@Composable
fun LangChips(accent: Color) {
    val system = Prefs.langCode.isBlank()
    Box(
        Modifier
            .glass(radius = 50.dp)
            .background(if (system) accent.copy(alpha = 0.18f) else Color.Transparent)
            .clickable { Prefs.langCode = "" }
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(
            t(t("لغة الجهاز")),
            style = MaterialTheme.typography.labelLarge,
            color = if (system) Palette.text else Palette.textDim,
        )
    }
    Lang.entries.forEach { lang ->
        val selected = !system && Prefs.lang == lang
        Box(
            Modifier
                .glass(radius = 50.dp)
                .background(if (selected) accent.copy(alpha = 0.18f) else Color.Transparent)
                .clickable { Prefs.langCode = lang.code }
                .padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            Text(
                lang.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Palette.text else Palette.textDim,
            )
        }
    }
}

@Composable
private fun ChoiceCard(
    title: String,
    body: String,
    badge: String?,
    primary: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .glass(radius = 22.dp)
            .background(
                if (primary) Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.20f), accent.copy(alpha = 0.04f)),
                ) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)),
            )
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (primary) Icons.Rounded.PlayCircle else Icons.Rounded.Headphones,
            contentDescription = null,
            tint = if (primary) accent else Palette.textDim,
            modifier = Modifier.size(34.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Palette.text)
                if (badge != null) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(badge, style = MaterialTheme.typography.labelSmall, color = accent)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = Palette.textDim)
        }
    }
}
