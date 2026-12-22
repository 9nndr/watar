package com.anir.watar.ui.screens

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anir.watar.data.AlbumRef
import com.anir.watar.data.ArtistRef
import com.anir.watar.data.Library
import com.anir.watar.data.Music
import com.anir.watar.data.Track
import com.anir.watar.ui.components.ArtCard
import com.anir.watar.ui.components.CoverArt
import com.anir.watar.ui.components.Chip
import com.anir.watar.ui.components.EmptyBlock
import com.anir.watar.ui.components.LoadingBlock
import com.anir.watar.ui.components.RowActionMore
import com.anir.watar.ui.components.TrackRow
import com.anir.watar.ui.components.glass
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette
import kotlinx.coroutines.delay

private val tabs = listOf("أغاني", "فنانون", "ألبومات")

@Composable
fun SearchScreen(
    initialQuery: String,
    onArtist: (String) -> Unit,
    onAlbum: (AlbumRef) -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onMore: (Track) -> Unit,
) {
    var query by remember { mutableStateOf(initialQuery) }
    var tab by remember { mutableStateOf(0) }
    var songs by remember { mutableStateOf<List<Track>>(emptyList()) }
    var artists by remember { mutableStateOf<List<ArtistRef>>(emptyList()) }
    var albums by remember { mutableStateOf<List<AlbumRef>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var searched by remember { mutableStateOf(false) }
    val accent = LocalAccent.current

    LaunchedEffect(query, tab) {
        if (query.isBlank()) {
            songs = emptyList(); artists = emptyList(); albums = emptyList()
            searched = false; error = null
            return@LaunchedEffect
        }
        delay(420)
        loading = true
        error = null
        val result = runCatching {
            when (tab) {
                1 -> artists = Music.artists(query)
                2 -> albums = Music.albums(query)
                else -> songs = Music.songs(query)
            }
        }
        loading = false
        searched = true
        error = result.exceptionOrNull()?.let { "تعذر البحث، جرّب مرة أخرى" }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .glass(radius = 50.dp, fill = 0.10f)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, null, tint = accent.light, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text("اسم الأغنية أو الفنان", style = MaterialTheme.typography.bodyLarge, color = Palette.textFaint)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Palette.text),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(accent.light),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {}),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    Modifier.size(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        "مسح",
                        tint = Palette.textFaint,
                        modifier = Modifier.size(18.dp).clickableClear { query = "" },
                    )
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tabs.forEachIndexed { index, label ->
                Chip(label, tab == index) { tab = index }
            }
        }

        Spacer(Modifier.height(6.dp))

        when {
            query.isBlank() -> EmptyBlock("ابحث عن أي شيء", "اكتب اسم أغنية أو فنان وستجده هنا")
            loading -> LoadingBlock()
            error != null -> EmptyBlock("حدث خطأ", error!!)
            tab == 0 -> LazyColumn(contentPadding = PaddingValues(bottom = 180.dp)) {
                if (songs.isEmpty() && searched) {
                    item { EmptyBlock("لا نتائج", "جرّب كلمات أخرى") }
                }
                items(songs) { track ->
                    TrackRow(
                        track = track,
                        onClick = { onPlay(songs, songs.indexOf(track)) },
                        onFavorite = { Library.toggleFavorite(track) },
                        modifier = Modifier.padding(horizontal = 10.dp),
                        trailing = { RowActionMore { onMore(track) } },
                    )
                }
            }
            tab == 1 -> LazyColumn(contentPadding = PaddingValues(bottom = 180.dp)) {
                if (artists.isEmpty() && searched) {
                    item { EmptyBlock("لا نتائج", "جرّب اسمًا آخر") }
                }
                items(artists) { artist ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .glass(radius = 18.dp, fill = 0.07f)
                            .clickableRow { onArtist(artist.name) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CoverArt(artist.thumb, 54.dp, 27.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                artist.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Palette.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text("فنان", style = MaterialTheme.typography.bodyMedium, color = Palette.textDim)
                        }
                    }
                }
            }
            else -> LazyColumn(contentPadding = PaddingValues(bottom = 180.dp)) {
                if (albums.isEmpty() && searched) {
                    item { EmptyBlock("لا نتائج", "جرّب اسم ألبوم آخر") }
                }
                items(albums) { album ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .clickableRow { onAlbum(album) }
                            .padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CoverArt(album.thumb, 58.dp, 16.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                album.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Palette.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                album.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Palette.textDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.clickableClear(block: () -> Unit): Modifier = this.clickable(onClick = block)

private fun Modifier.clickableRow(block: () -> Unit): Modifier = this.clickable(onClick = block)
