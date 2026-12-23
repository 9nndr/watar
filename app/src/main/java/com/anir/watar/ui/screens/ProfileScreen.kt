package com.anir.watar.ui.screens

import com.anir.watar.ui.i18n.fmtSongs
import com.anir.watar.ui.i18n.fmtStorage
import com.anir.watar.ui.i18n.fmtTracks
import com.anir.watar.ui.i18n.t
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.anir.watar.data.Downloads
import com.anir.watar.data.Library
import com.anir.watar.data.Track
import com.anir.watar.ui.components.ArtCard
import com.anir.watar.ui.components.EqualizerMark
import com.anir.watar.ui.components.glass
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette

@Composable
fun ProfileScreen(
    onSettings: () -> Unit,
    onEqualizer: () -> Unit,
    onDj: () -> Unit,
    onSpotify: () -> Unit,
    onHistory: () -> Unit,
    onPlaylist: (String) -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
) {
    val accent = LocalAccent.current
    val favorites by Library.favorites.collectAsState()
    val playlists by Library.playlists.collectAsState()
    val history by Library.history.collectAsState()
    val downloads by Library.downloads.collectAsState()
    val follows by Library.follows.collectAsState()

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(96.dp).glass(radius = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    EqualizerMark(height = 38.dp, barWidth = 6.dp, animated = false)
                }
                Spacer(Modifier.height(12.dp))
                Text(t("ملفي"), style = MaterialTheme.typography.headlineMedium, color = Palette.text)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Verified, null, tint = accent.light, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        t("مكتبتك على هذا الجهاز"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.textFaint,
                    )
                }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatCard("${favorites.size}", t("مفضلة"), Modifier.weight(1f))
                StatCard("${playlists.size}", t("قوائم"), Modifier.weight(1f))
                StatCard("${downloads.size}", t("تنزيلات"), Modifier.weight(1f))
            }
        }

        item { Spacer(Modifier.height(12.dp)) }

        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).glass(radius = 22.dp).padding(6.dp)) {
                ProfileRow(Icons.Rounded.Settings, t("الإعدادات"), t("كل شيء قابل للتغيير"), onSettings)
                ProfileRow(Icons.Rounded.Equalizer, t("المعادل والمؤثرات"), t("أحزمة وقوائم ومؤثرات"), onEqualizer)
                ProfileRow(Icons.Rounded.GraphicEq, t("الدي جي"), t("اطلب مجموعة متصلة"), onDj)
                ProfileRow(
                    Icons.Rounded.MusicNote,
                    t("حساب Spotify"),
                    com.anir.watar.data.SpotifyAuth.session.value?.account?.ifBlank { t("متصل") } ?: t("غير متصل"),
                    onSpotify,
                )
                ProfileRow(Icons.Rounded.History, t("السجل"), fmtTracks(history.size), onHistory)
                ProfileRow(Icons.Rounded.Favorite, t("المفضلة"), fmtSongs(favorites.size)) {
                    if (favorites.isNotEmpty()) onPlay(favorites, 0)
                }
            }
        }

        if (follows.isNotEmpty()) {
            item { SectionLabel(t("فنانون تتابعهم")) }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    follows.take(4).forEach { name ->
                        Box(
                            Modifier.glass(radius = 50.dp).padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(name, style = MaterialTheme.typography.labelSmall, color = Palette.textDim)
                        }
                    }
                }
            }
        }

        if (playlists.isNotEmpty()) {
            item { SectionLabel(t("قوائمك")) }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(playlists) { playlist ->
                        ArtCard(
                            thumb = playlist.cover.ifBlank { playlist.tracks.firstOrNull()?.thumb.orEmpty() },
                            title = playlist.name,
                            subtitle = fmtSongs(playlist.tracks.size),
                            size = 136.dp,
                            onClick = { onPlaylist(playlist.id) },
                        )
                    }
                }
            }
        }

        item {
            Column(
                Modifier.fillMaxWidth().padding(20.dp).glass(radius = 20.dp).padding(16.dp),
            ) {
                Text(t("مساحة التخزين"), style = MaterialTheme.typography.titleMedium, color = Palette.text)
                Spacer(Modifier.height(4.dp))
                Text(
                    fmtStorage(Downloads.totalBytes() / (1024 * 1024), Downloads.cacheBytes() / (1024 * 1024)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.textDim,
                )
            }
        }

        item { Spacer(Modifier.height(140.dp)) }
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier.glass(radius = 18.dp).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = Palette.text)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Palette.textFaint)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = Palette.textDim,
        modifier = Modifier.padding(start = 18.dp, top = 16.dp, bottom = 8.dp),
    )
}

@Composable
private fun ProfileRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).background(Palette.bgSoft.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = LocalAccent.current.light, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = Palette.text)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = Palette.textFaint)
        }
    }
}
