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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anir.watar.data.AlbumRef
import com.anir.watar.data.Library
import com.anir.watar.data.Music
import com.anir.watar.data.Track
import com.anir.watar.ui.components.AccentButton
import com.anir.watar.ui.components.ArtCard
import com.anir.watar.ui.components.CoverArt
import com.anir.watar.ui.components.EmptyBlock
import com.anir.watar.ui.components.GlassIconButton
import com.anir.watar.ui.components.LoadingBlock
import com.anir.watar.ui.components.RowActionMore
import com.anir.watar.ui.components.SectionTitle
import com.anir.watar.ui.components.TrackRow
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette

@Composable
fun ArtistScreen(
    name: String,
    onBack: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onAlbum: (AlbumRef) -> Unit,
    onMore: (Track) -> Unit,
) {
    var songs by remember { mutableStateOf<List<Track>?>(null) }
    var albums by remember { mutableStateOf<List<AlbumRef>>(emptyList()) }
    var photo by remember { mutableStateOf("") }

    LaunchedEffect(name) {
        val result = runCatching { Music.songs(name, 30) }
        songs = result.getOrDefault(emptyList())
        photo = songs?.firstOrNull { it.artist.contains(name, ignoreCase = true) }?.thumb
            ?: songs?.firstOrNull()?.thumb.orEmpty()
        albums = runCatching { Music.albums(name, 10) }.getOrDefault(emptyList())
    }

    val accent = LocalAccent.current
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 140.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                GlassIconButton(Icons.Rounded.KeyboardArrowRight, "رجوع", onClick = onBack)
            }
        }
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(150.dp)) {
                    CoverArt(photo, 150.dp, 75.dp)
                }
                Spacer(Modifier.height(14.dp))
                Text("فنان", style = MaterialTheme.typography.labelSmall, color = accent.light)
                Spacer(Modifier.height(4.dp))
                Text(
                    name,
                    style = MaterialTheme.typography.displayLarge,
                    color = Palette.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccentButton("تشغيل", Icons.Rounded.PlayArrow) {
                        songs?.let { if (it.isNotEmpty()) onPlay(it, 0) }
                    }
                    AccentButton("خلط", Icons.Rounded.Shuffle, filled = false) {
                        songs?.let { if (it.isNotEmpty()) onPlay(it.shuffled(), 0) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
        item { SectionTitle("الأكثر استماعًا") }
        item {
            val list = songs
            if (list == null) LoadingBlock() else if (list.isEmpty()) EmptyBlock("لا أغاني", "لم نجد أغاني لهذا الفنان")
        }
        val list = songs
        if (list != null && list.isNotEmpty()) {
            items(list) { track ->
                TrackRow(
                    track = track,
                    onClick = { onPlay(list, list.indexOf(track)) },
                    onFavorite = { Library.toggleFavorite(track) },
                    modifier = Modifier.padding(horizontal = 10.dp),
                    trailing = { RowActionMore { onMore(track) } },
                )
            }
        }
        if (albums.isNotEmpty()) {
            item { Spacer(Modifier.height(10.dp)) }
            item { SectionTitle("ألبومات") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(albums) { album ->
                        ArtCard(album.thumb, album.name, album.artist, onClick = { onAlbum(album) }, size = 140.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun AlbumScreen(
    album: AlbumRef,
    onBack: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onMore: (Track) -> Unit,
) {
    var tracks by remember { mutableStateOf<List<Track>?>(null) }
    LaunchedEffect(album.url) {
        tracks = runCatching { Music.albumTracks(album) }.getOrDefault(emptyList())
    }
    val accent = LocalAccent.current
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 140.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                GlassIconButton(Icons.Rounded.KeyboardArrowRight, "رجوع", onClick = onBack)
            }
        }
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                CoverArt(album.thumb, 190.dp, 26.dp)
                Spacer(Modifier.height(16.dp))
                Text(
                    album.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Palette.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    listOf(album.artist, tracks?.size?.let { "$it أغنية" } ?: "").filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.textDim,
                )
                Spacer(Modifier.height(16.dp))
                AccentButton("تشغيل", Icons.Rounded.PlayArrow) {
                    tracks?.let { if (it.isNotEmpty()) onPlay(it, 0) }
                }
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
        val list = tracks
        if (list == null) {
            item { LoadingBlock() }
        } else if (list.isEmpty()) {
            item { EmptyBlock("لا أغاني", "تعذر جلب أغاني هذا الألبوم") }
        } else {
            items(list) { track ->
                TrackRow(
                    track = track,
                    onClick = { onPlay(list, list.indexOf(track)) },
                    onFavorite = { Library.toggleFavorite(track) },
                    modifier = Modifier.padding(horizontal = 10.dp),
                    trailing = { RowActionMore { onMore(track) } },
                )
            }
        }
    }
}

@Composable
fun PlaylistScreen(
    id: String,
    onBack: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onMore: (Track) -> Unit,
) {
    val playlists by Library.playlists.collectAsState()
    val playlist = playlists.firstOrNull { it.id == id }
    val accent = LocalAccent.current
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
            GlassIconButton(Icons.Rounded.KeyboardArrowRight, "رجوع", onClick = onBack)
        }
        if (playlist == null) {
            EmptyBlock("القائمة غير موجودة", "ربما حُذفت")
            return@Column
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp)) {
            Text(playlist.name, style = MaterialTheme.typography.displayLarge, color = Palette.text)
            Spacer(Modifier.height(4.dp))
            Text("${playlist.tracks.size} أغنية", style = MaterialTheme.typography.bodyMedium, color = Palette.textDim)
            Spacer(Modifier.height(14.dp))
            AccentButton("تشغيل", Icons.Rounded.PlayArrow) {
                if (playlist.tracks.isNotEmpty()) onPlay(playlist.tracks, 0)
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(contentPadding = PaddingValues(bottom = 140.dp)) {
            if (playlist.tracks.isEmpty()) {
                item { EmptyBlock("القائمة فارغة", "أضف أغاني من زر النقاط بجانب أي أغنية") }
            }
            items(playlist.tracks) { track ->
                TrackRow(
                    track = track,
                    onClick = { onPlay(playlist.tracks, playlist.tracks.indexOf(track)) },
                    onFavorite = { Library.toggleFavorite(track) },
                    modifier = Modifier.padding(horizontal = 10.dp),
                    trailing = {
                        Box(
                            Modifier.size(34.dp).clickable { Library.removeFromPlaylist(playlist.id, track.id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("إزالة", style = MaterialTheme.typography.labelSmall, color = accent.light)
                        }
                    },
                )
            }
        }
    }
}
