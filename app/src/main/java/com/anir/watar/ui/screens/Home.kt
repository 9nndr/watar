package com.anir.watar.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anir.watar.data.AlbumRef
import com.anir.watar.data.Library
import com.anir.watar.data.Music
import com.anir.watar.data.Track
import com.anir.watar.ui.components.ArtCard
import com.anir.watar.ui.components.EmptyBlock
import com.anir.watar.ui.components.EqualizerMark
import com.anir.watar.ui.components.GlassIconButton
import com.anir.watar.ui.components.LoadingBlock
import com.anir.watar.ui.components.SectionTitle
import com.anir.watar.ui.components.TrackRow
import com.anir.watar.ui.components.glass
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette

private val mixes = listOf(
    "أغاني عربية" to "أفضل الأغاني العربية 2026",
    "مهرجانات" to "مهرجانات مصرية جديدة",
    "راب مصري" to "راب مصري",
    "هادئة" to "أغاني عربية هادئة",
    "كلاسيكيات" to "كلاسيكيات الطرب العربي",
    "أجنبي" to "top hits english 2026",
)

@Composable
fun HomeScreen(
    onSearch: () -> Unit,
    onQuery: (String) -> Unit,
    onSettings: () -> Unit,
    onArtist: (String) -> Unit,
    onAlbum: (AlbumRef) -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onMore: (Track) -> Unit,
) {
    var trending by remember { mutableStateOf<List<Track>?>(null) }
    var artists by remember { mutableStateOf<List<com.anir.watar.data.ArtistRef>>(emptyList()) }
    var albums by remember { mutableStateOf<List<AlbumRef>>(emptyList()) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val result = runCatching { Music.trending() }
        trending = result.getOrDefault(emptyList())
        failed = result.isFailure || trending.isNullOrEmpty()
        val names = trending.orEmpty().map { it.artist }.filter { it.isNotBlank() }.distinct().take(6)
        artists = names.mapNotNull { name ->
            runCatching { Music.artists(name, 1).firstOrNull() }.getOrNull()
        }
        albums = runCatching { Music.albums("ألبومات عربية 2026", 10) }.getOrDefault(emptyList())
    }

    val favorites by Library.favorites.collectAsState()
    val recents by Library.recents.collectAsState()
    val accent = LocalAccent.current

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 180.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        greeting(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.textDim,
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("وتر", style = MaterialTheme.typography.displayLarge, color = Palette.text)
                        Spacer(Modifier.width(8.dp))
                        EqualizerMark(height = 20.dp, barWidth = 3.5.dp, color = accent.light)
                    }
                }
                GlassIconButton(Icons.Rounded.Settings, "الإعدادات", onClick = onSettings)
            }
        }

        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .glass(radius = 50.dp, fill = 0.09f)
                    .clickable(onClick = onSearch)
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = Palette.textFaint, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    "ابحث عن أغنية أو فنان أو ألبوم",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Palette.textFaint,
                )
            }
        }

        item { Spacer(Modifier.height(10.dp)) }
        item { SectionTitle("الأكثر رواجًا في مصر") }
        item {
            when {
                trending == null -> LoadingBlock()
                trending!!.isEmpty() -> EmptyBlock("لا يوجد اتصال", "تأكد من الإنترنت ثم اسحب للتحديث")
                else -> LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(trending!!.take(12)) { track ->
                        ArtCard(
                            thumb = track.thumb,
                            title = track.title,
                            subtitle = track.artist,
                            onClick = { onPlay(trending!!.take(12), trending!!.take(12).indexOf(track)) },
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
        item { SectionTitle("مختارات سريعة") }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(mixes) { mix ->
                    Box(
                        Modifier
                            .size(width = 148.dp, height = 86.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .glass(radius = 20.dp, fill = 0.10f)
                            .clickable { onQuery(mix.second) }
                            .padding(14.dp),
                    ) {
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                mix.first,
                                style = MaterialTheme.typography.titleMedium,
                                color = Palette.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            EqualizerMark(height = 16.dp, barWidth = 3.dp, animated = false, color = accent.light.copy(alpha = 0.8f))
                        }
                    }
                }
            }
        }

        if (artists.isNotEmpty()) {
            item { Spacer(Modifier.height(12.dp)) }
            item { SectionTitle("فنانون") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(artists) { artist ->
                        ArtCard(
                            thumb = artist.thumb,
                            title = artist.name,
                            subtitle = "فنان",
                            size = 108.dp,
                            round = true,
                            onClick = { onArtist(artist.name) },
                        )
                    }
                }
            }
        }

        if (albums.isNotEmpty()) {
            item { Spacer(Modifier.height(12.dp)) }
            item { SectionTitle("ألبومات") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(albums) { album ->
                        ArtCard(
                            thumb = album.thumb,
                            title = album.name,
                            subtitle = album.artist,
                            size = 140.dp,
                            onClick = { onAlbum(album) },
                        )
                    }
                }
            }
        }

        if (recents.isNotEmpty()) {
            item { Spacer(Modifier.height(12.dp)) }
            item { SectionTitle("آخر ما استمعت") }
            items(recents.take(6)) { track ->
                TrackRow(
                    track = track,
                    onClick = { onPlay(recents, recents.indexOf(track)) },
                    onFavorite = { Library.toggleFavorite(track) },
                    modifier = Modifier.padding(horizontal = 10.dp),
                    trailing = {
                        com.anir.watar.ui.components.RowActionMore { onMore(track) }
                    },
                )
            }
        }

        if (favorites.isNotEmpty()) {
            item { Spacer(Modifier.height(12.dp)) }
            item { SectionTitle("مفضلاتك") }
            items(favorites.take(6)) { track ->
                TrackRow(
                    track = track,
                    onClick = { onPlay(favorites, favorites.indexOf(track)) },
                    onFavorite = { Library.toggleFavorite(track) },
                    modifier = Modifier.padding(horizontal = 10.dp),
                    trailing = {
                        com.anir.watar.ui.components.RowActionMore { onMore(track) }
                    },
                )
            }
        }

        if (failed && recents.isEmpty() && favorites.isEmpty()) {
            item { EmptyBlock("لم نجد شيئًا بعد", "جرّب البحث عن فنان تحبه") }
        }
    }
}

private fun greeting(): String {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 4..11 -> "صباح الخير"
        in 12..16 -> "نهارك سعيد"
        in 17..21 -> "مساء الخير"
        else -> "سهرة سعيدة"
    }
}
