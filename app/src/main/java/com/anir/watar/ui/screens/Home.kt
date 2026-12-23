package com.anir.watar.ui.screens

import com.anir.watar.ui.i18n.t
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anir.watar.data.AlbumRef
import com.anir.watar.data.ArtistRef
import com.anir.watar.data.Library
import com.anir.watar.data.Music
import com.anir.watar.data.Track
import com.anir.watar.ui.components.ArtCard
import com.anir.watar.ui.components.Chip
import com.anir.watar.ui.components.EmptyBlock
import com.anir.watar.ui.components.GlassIconButton
import com.anir.watar.ui.components.LoadingBlock
import com.anir.watar.ui.components.SectionTitle
import com.anir.watar.ui.components.TrackRow
import com.anir.watar.ui.components.glass
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette

private fun FILTERS() = listOf(t("الكل"), t("عربي"), t("أجنبي"), t("جديد"), t("فنانين"), t("ألبومات"), t("بودكاست"))

@Composable
fun HomeScreen(
    onSearch: () -> Unit,
    onQuery: (String) -> Unit,
    onSettings: () -> Unit,
    onArtist: (String) -> Unit,
    onAlbum: (AlbumRef) -> Unit,
    onPodcasts: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onMore: (Track) -> Unit,
) {
    val accent = LocalAccent.current
    var filter by remember { mutableStateOf(t("الكل")) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var trending by remember { mutableStateOf<List<Track>>(emptyList()) }
    var arabic by remember { mutableStateOf<List<Track>>(emptyList()) }
    var foreign by remember { mutableStateOf<List<Track>>(emptyList()) }
    var fresh by remember { mutableStateOf<List<Track>>(emptyList()) }
    var forYou by remember { mutableStateOf<List<Track>>(emptyList()) }
    var artists by remember { mutableStateOf<List<ArtistRef>>(emptyList()) }
    var albums by remember { mutableStateOf<List<AlbumRef>>(emptyList()) }
    var podcasts by remember { mutableStateOf<List<Track>>(emptyList()) }
    val recents by Library.recents.collectAsState()
    val favorites by Library.favorites.collectAsState()

    suspend fun load() {
        loading = true
        error = null
        runCatching {
            val hot = Music.trending()
            trending = hot
            arabic = Music.row(t("أغاني عربية 2026"), 20)
            foreign = Music.row("top hits 2026", 20)
            fresh = Music.row(t("جديد الأغاني 2026"), 20)
            val seed = favorites.firstOrNull() ?: recents.firstOrNull() ?: hot.firstOrNull()
            forYou = if (seed != null) Music.related(seed).take(20) else emptyList()
            artists = Music.artists(t("مطربين عرب"), 10)
            albums = Music.albums(t("ألبومات عربية 2026"), 10)
            podcasts = Music.podcasts("", 8)
        }.onFailure { error = t("تعذر تحميل الرئيسية، تحقق من الاتصال") }
        loading = false
    }

    LaunchedEffect(filter) {
        if (trending.isEmpty()) load()
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        t("وتر"),
                        style = MaterialTheme.typography.displayLarge,
                        color = Palette.text,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        t("موسيقى من يوتيوب ميوزيك"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.textFaint,
                    )
                }
                GlassIconButton(Icons.Rounded.Podcasts, t("بودكاست"), onClick = onPodcasts)
                Spacer(Modifier.width(8.dp))
                GlassIconButton(Icons.Rounded.Search, t("بحث"), onClick = onSearch)
                Spacer(Modifier.width(8.dp))
                GlassIconButton(Icons.Rounded.Settings, t("الإعدادات"), onClick = onSettings)
            }
        }

        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FILTERS().forEach { name ->
                    Chip(name, filter == name) { filter = name }
                }
            }
        }

        if (loading) {
            item { LoadingBlock(text = t("جارٍ تجهيز الموسيقى")) }
        }
        if (error != null && !loading) {
            item {
                EmptyBlock(
                    title = t("لا يوجد اتصال"),
                    subtitle = error ?: "",
                    modifier = Modifier.clickable { },
                )
            }
        }

        fun show(section: String): Boolean = filter == t("الكل") || filter == section

        if (filter == t("فنانين") || filter == t("الكل")) {
            if (artists.isNotEmpty()) {
                item { SectionTitle(t("فنانون"), action = t("بحث")) { onQuery(t("مطربين")) } }
                item {
                    LazyRow(
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(artists) { artist ->
                            ArtCard(
                                thumb = artist.thumb,
                                title = artist.name,
                                subtitle = t("فنان"),
                                round = true,
                                size = 118.dp,
                                onClick = { onArtist(artist.name) },
                            )
                        }
                    }
                }
            }
        }

        if (filter == t("ألبومات") || filter == t("الكل")) {
            if (albums.isNotEmpty()) {
                item { SectionTitle(t("ألبومات")) }
                item {
                    LazyRow(
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(albums) { album ->
                            ArtCard(
                                thumb = album.thumb,
                                title = album.name,
                                subtitle = album.artist,
                                onClick = { onAlbum(album) },
                                onPlay = { onAlbum(album) },
                            )
                        }
                    }
                }
            }
        }

        if (filter == t("بودكاست") || filter == t("الكل")) {
            if (podcasts.isNotEmpty()) {
                item { SectionTitle(t("بودكاست"), action = t("الكل")) { onPodcasts() } }
                items(podcasts) { track ->
                    TrackRow(
                        track = track,
                        onClick = { onPlay(podcasts, podcasts.indexOf(track)) },
                        onFavorite = { Library.toggleFavorite(track) },
                        onMore = { onMore(track) },
                    )
                }
            }
        }

        if (show(t("عربي"))) {
            if (trending.isNotEmpty()) {
                item { SectionTitle(t("شائع الآن")) }
                item { TrackStrip(trending) { index -> onPlay(trending, index) } }
            }
            if (arabic.isNotEmpty()) {
                item { SectionTitle(t("عربي")) }
                items(arabic.take(6)) { track ->
                    TrackRow(
                        track = track,
                        onClick = { onPlay(arabic, arabic.indexOf(track)) },
                        onFavorite = { Library.toggleFavorite(track) },
                        onMore = { onMore(track) },
                    )
                }
            }
        }

        if (show(t("أجنبي")) && foreign.isNotEmpty()) {
            item { SectionTitle(t("أجنبي")) }
            items(foreign.take(6)) { track ->
                TrackRow(
                    track = track,
                    onClick = { onPlay(foreign, foreign.indexOf(track)) },
                    onFavorite = { Library.toggleFavorite(track) },
                    onMore = { onMore(track) },
                )
            }
        }

        if (show(t("جديد")) && fresh.isNotEmpty()) {
            item { SectionTitle(t("جديد")) }
            items(fresh.take(6)) { track ->
                TrackRow(
                    track = track,
                    onClick = { onPlay(fresh, fresh.indexOf(track)) },
                    onFavorite = { Library.toggleFavorite(track) },
                    onMore = { onMore(track) },
                )
            }
        }

        if (show(t("الكل")) && forYou.isNotEmpty()) {
            item { SectionTitle(t("لك")) }
            items(forYou.take(6)) { track ->
                TrackRow(
                    track = track,
                    onClick = { onPlay(forYou, forYou.indexOf(track)) },
                    onFavorite = { Library.toggleFavorite(track) },
                    onMore = { onMore(track) },
                )
            }
        }

        item { Spacer(Modifier.height(120.dp)) }
    }
}

@Composable
private fun TrackStrip(tracks: List<Track>, onPlay: (Int) -> Unit) {
    val accent = LocalAccent.current
    LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(tracks) { track ->
            Column(
                Modifier
                    .width(140.dp)
                    .glass(radius = 20.dp)
                    .clickable { onPlay(tracks.indexOf(track)) }
                    .padding(10.dp),
            ) {
                ArtCard(
                    thumb = track.thumb,
                    title = track.title,
                    subtitle = track.artist,
                    size = 120.dp,
                    onClick = { onPlay(tracks.indexOf(track)) },
                )
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth().height(2.dp).background(accent.light.copy(alpha = 0.35f)))
                Spacer(Modifier.height(4.dp))
                Text(
                    t("تشغيل"),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.light,
                    fontSize = 10.sp,
                )
            }
        }
    }
}
