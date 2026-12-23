package com.anir.watar.ui.screens

import com.anir.watar.ui.i18n.fmtFollowers
import com.anir.watar.ui.i18n.fmtSongs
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PersonAdd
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.anir.watar.data.AlbumRef
import com.anir.watar.data.ArtistRef
import com.anir.watar.data.Downloads
import com.anir.watar.data.Library
import com.anir.watar.data.Music
import com.anir.watar.data.Track
import com.anir.watar.ui.components.ArtCard
import com.anir.watar.ui.components.EmptyBlock
import com.anir.watar.ui.components.GlassIconButton
import com.anir.watar.ui.components.LabelPill
import com.anir.watar.ui.components.LoadingBlock
import com.anir.watar.ui.components.SectionTitle
import com.anir.watar.ui.components.TrackRow
import com.anir.watar.ui.components.formatDuration
import com.anir.watar.ui.components.glass
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette
import kotlinx.coroutines.launch

@Composable
fun AlbumScreen(
    album: AlbumRef,
    onBack: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onMore: (Track) -> Unit,
) {
    val accent = LocalAccent.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var tracks by remember { mutableStateOf<List<Track>>(emptyList()) }

    LaunchedEffect(album.url) {
        loading = true
        tracks = Library.filterBlocked(runCatching { Music.albumTracks(album) }.getOrDefault(emptyList()))
        loading = false
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(Icons.Rounded.ArrowForward, t("رجوع"), onClick = onBack)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (album.thumb.isNotBlank()) {
                    AsyncImage(
                        model = album.thumb,
                        contentDescription = null,
                        modifier = Modifier.size(190.dp).background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(24.dp)),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    album.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Palette.text,
                    textAlign = TextAlign.Center,
                )
                Text(
                    album.artist.ifBlank { t("ألبوم") },
                    style = MaterialTheme.typography.bodyLarge,
                    color = Palette.textDim,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LabelPill(if (tracks.isNotEmpty()) fmtSongs(tracks.size) else t("ألبوم"))
                    Spacer(Modifier.width(8.dp))
                    LabelPill("${formatDuration(tracks.sumOf { it.durationSec })}")
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionPill(t("تشغيل"), Icons.Rounded.PlayArrow, filled = true) {
                        if (tracks.isNotEmpty()) onPlay(tracks, 0)
                    }
                    ActionPill(t("عشوائي"), Icons.Rounded.Shuffle, filled = false) {
                        if (tracks.isNotEmpty()) {
                            val shuffled = tracks.shuffled()
                            onPlay(shuffled, 0)
                        }
                    }
                    ActionPill(t("تنزيل"), Icons.Rounded.Download, filled = false) {
                        scope.launch { tracks.take(12).forEach { Downloads.start(it) } }
                    }
                    ActionPill(
                        if (Library.isAlbumSaved(album.url)) t("محفوظ") else t("حفظ"),
                        if (Library.isAlbumSaved(album.url)) Icons.Rounded.Check else Icons.Rounded.Add,
                        filled = false,
                    ) {
                        Library.toggleAlbum(album)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        if (loading) item { LoadingBlock() }
        if (!loading && tracks.isEmpty()) {
            item { EmptyBlock(title = t("لا أغاني"), subtitle = t("لم نجد مقاطع لهذا الألبوم على المصدر")) }
        }
        items(tracks) { track ->
            TrackRow(
                track = track,
                index = tracks.indexOf(track),
                onClick = { onPlay(tracks, tracks.indexOf(track)) },
                onFavorite = { Library.toggleFavorite(track) },
                onMore = { onMore(track) },
                showArtist = false,
            )
        }
        item { Spacer(Modifier.height(130.dp)) }
    }
}

@Composable
fun ArtistScreen(
    name: String,
    url: String,
    onBack: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onAlbum: (AlbumRef) -> Unit,
    onMore: (Track) -> Unit,
) {
    val accent = LocalAccent.current
    var loading by remember { mutableStateOf(true) }
    var songs by remember { mutableStateOf<List<Track>>(emptyList()) }
    var albums by remember { mutableStateOf<List<AlbumRef>>(emptyList()) }
    var info by remember { mutableStateOf(ArtistRef(name)) }
    val following = Library.isFollowing(name)
    val blocked = Library.isBlocked(name)

    LaunchedEffect(name) {
        loading = true
        info = runCatching { Music.artistInfo(name, url) }.getOrDefault(ArtistRef(name))
        songs = Library.filterBlocked(runCatching { Music.artistSongs(name, 30) }.getOrDefault(emptyList()))
        albums = runCatching { Music.artistAlbums(name, 12) }.getOrDefault(emptyList())
        loading = false
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(Icons.Rounded.ArrowForward, t("رجوع"), onClick = onBack)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(150.dp).background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(75.dp))) {
                    if (info.thumb.isNotBlank()) {
                        AsyncImage(
                            model = info.thumb,
                            contentDescription = null,
                            modifier = Modifier.size(150.dp),
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(name, style = MaterialTheme.typography.headlineMedium, color = Palette.text, textAlign = TextAlign.Center)
                if (info.subscribers.isNotBlank()) {
                    Text(
                        fmtFollowers(info.subscribers),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.textDim,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionPill(if (following) t("متابع") else t("متابعة"), if (following) Icons.Rounded.Check else Icons.Rounded.PersonAdd, filled = !following) {
                        Library.toggleFollow(name)
                    }
                    ActionPill(if (blocked) t("محظور") else t("حظر"), Icons.Rounded.Block, filled = false) {
                        Library.toggleBlocked(name)
                    }
                    ActionPill(t("راديو"), Icons.Rounded.PlayArrow, filled = false) {
                        // radio of the artist
                        if (songs.isNotEmpty()) onPlay(songs, 0)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        if (loading) item { LoadingBlock() }
        if (songs.isNotEmpty()) {
            item { SectionTitle(t("أفضل الأغاني")) }
            items(songs.take(10)) { track ->
                TrackRow(
                    track = track,
                    index = songs.indexOf(track),
                    onClick = { onPlay(songs, songs.indexOf(track)) },
                    onFavorite = { Library.toggleFavorite(track) },
                    onMore = { onMore(track) },
                    showArtist = false,
                )
            }
        }
        if (albums.isNotEmpty()) {
            item { SectionTitle(t("ألبومات")) }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(albums) { album ->
                        ArtCard(
                            thumb = album.thumb,
                            title = album.name,
                            subtitle = album.artist,
                            size = 132.dp,
                            onClick = { onAlbum(album) },
                        )
                    }
                }
            }
        }
        if (!loading && songs.isEmpty() && albums.isEmpty()) {
            item { EmptyBlock(title = t("لا نتائج"), subtitle = t("لم نجد أغاني لهذا الفنان على المصدر")) }
        }
        item { Spacer(Modifier.height(130.dp)) }
    }
}

@Composable
fun PodcastScreen(
    query: String,
    onBack: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onMore: (Track) -> Unit,
) {
    var loading by remember { mutableStateOf(true) }
    var episodes by remember { mutableStateOf<List<Track>>(emptyList()) }
    var term by remember { mutableStateOf(query) }

    LaunchedEffect(term) {
        loading = true
        episodes = Library.filterBlocked(runCatching { Music.podcasts(term, 24) }.getOrDefault(emptyList()))
        loading = false
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(Icons.Rounded.ArrowForward, t("رجوع"), onClick = onBack)
                Spacer(Modifier.width(12.dp))
                Text(t("بودكاست"), style = MaterialTheme.typography.headlineMedium, color = Palette.text)
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).glass(radius = 50.dp).padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.material3.OutlinedTextField(
                    value = term,
                    onValueChange = { term = it },
                    placeholder = { Text(t("ابحث عن بودكاست"), color = Palette.textFaint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = Palette.text,
                        unfocusedTextColor = Palette.text,
                        cursorColor = Palette.text,
                    ),
                )
            }
        }
        if (loading) item { LoadingBlock() }
        if (!loading && episodes.isEmpty()) {
            item { EmptyBlock(title = t("لا حلقات"), subtitle = t("جرّب كلمة أخرى، البودكاست يأتي من يوتيوب")) }
        }
        items(episodes) { episode ->
            TrackRow(
                track = episode,
                onClick = { onPlay(episodes, episodes.indexOf(episode)) },
                onFavorite = { Library.toggleFavorite(episode) },
                onMore = { onMore(episode) },
            )
        }
        item { Spacer(Modifier.height(130.dp)) }
    }
}

@Composable
fun ActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    filled: Boolean,
    onClick: () -> Unit,
) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .then(
                if (filled) Modifier
                    .background(Brush.horizontalGradient(listOf(accent.light, accent.deep)), shape)
                else Modifier.glass(radius = 50.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            null,
            tint = if (filled) Color(0xFF15121F) else Palette.text,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (filled) Color(0xFF15121F) else Palette.text,
        )
    }
}
