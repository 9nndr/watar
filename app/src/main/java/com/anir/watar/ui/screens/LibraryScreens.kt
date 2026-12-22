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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anir.watar.data.Library
import com.anir.watar.data.Playlist
import com.anir.watar.data.Track
import com.anir.watar.ui.components.Chip
import com.anir.watar.ui.components.CoverArt
import com.anir.watar.ui.components.EmptyBlock
import com.anir.watar.ui.components.EqualizerMark
import com.anir.watar.ui.components.RowActionMore
import com.anir.watar.ui.components.SectionTitle
import com.anir.watar.ui.components.TrackRow
import com.anir.watar.ui.components.glass
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette

private val libraryTabs = listOf("المفضلة", "مؤخرًا", "قوائم التشغيل")

@Composable
fun LibraryScreen(
    onPlay: (List<Track>, Int) -> Unit,
    onMore: (Track) -> Unit,
    onPlaylist: (String) -> Unit,
) {
    var tab by remember { mutableStateOf(0) }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    val favorites by Library.favorites.collectAsState()
    val recents by Library.recents.collectAsState()
    val playlists by Library.playlists.collectAsState()
    val accent = LocalAccent.current

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("المكتبة", style = MaterialTheme.typography.displayLarge, color = Palette.text, modifier = Modifier.weight(1f))
            EqualizerMark(height = 20.dp, barWidth = 3.5.dp, color = accent.light)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            libraryTabs.forEachIndexed { index, label -> Chip(label, tab == index) { tab = index } }
        }
        Spacer(Modifier.height(10.dp))

        when (tab) {
            0 -> LazyColumn(contentPadding = PaddingValues(bottom = 140.dp)) {
                if (favorites.isEmpty()) {
                    item { EmptyBlock("لا مفضلات بعد", "اضغط القلب بجانب أي أغنية لتظهر هنا") }
                } else {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${favorites.size} أغنية", style = MaterialTheme.typography.bodyMedium, color = Palette.textDim)
                            Spacer(Modifier.weight(1f))
                            Box(
                                Modifier.glass(radius = 50.dp).clickable { onPlay(favorites, 0) }.padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = accent.light, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تشغيل الكل", style = MaterialTheme.typography.labelLarge, color = Palette.text)
                                }
                            }
                        }
                    }
                    items(favorites) { track ->
                        TrackRow(
                            track = track,
                            onClick = { onPlay(favorites, favorites.indexOf(track)) },
                            onFavorite = { Library.toggleFavorite(track) },
                            modifier = Modifier.padding(horizontal = 10.dp),
                            trailing = { RowActionMore { onMore(track) } },
                        )
                    }
                }
            }
            1 -> LazyColumn(contentPadding = PaddingValues(bottom = 140.dp)) {
                if (recents.isEmpty()) {
                    item { EmptyBlock("لم تستمع لشيء بعد", "شغّل أغنية وسنحفظها هنا") }
                }
                items(recents) { track ->
                    TrackRow(
                        track = track,
                        onClick = { onPlay(recents, recents.indexOf(track)) },
                        onFavorite = { Library.toggleFavorite(track) },
                        modifier = Modifier.padding(horizontal = 10.dp),
                        trailing = { RowActionMore { onMore(track) } },
                    )
                }
            }
            else -> LazyColumn(contentPadding = PaddingValues(bottom = 140.dp)) {
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .glass(radius = 20.dp, fill = 0.08f)
                            .clickable { showCreate = true }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(40.dp).glass(radius = 50.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, "إنشاء", tint = accent.light, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("قائمة تشغيل جديدة", style = MaterialTheme.typography.titleMedium, color = Palette.text)
                    }
                }
                if (playlists.isEmpty()) {
                    item { EmptyBlock("لا قوائم بعد", "أنشئ قائمة واجمع فيها ما تحب") }
                }
                items(playlists) { playlist ->
                    PlaylistRow(playlist, onPlaylist)
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) Library.createPlaylist(newName.trim())
                    newName = ""
                    showCreate = false
                }) { Text("إنشاء") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("إلغاء") } },
            title = { Text("قائمة جديدة") },
            text = {
                BasicTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Palette.text),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
        )
    }
}

@Composable
private fun PlaylistRow(playlist: Playlist, onOpen: (String) -> Unit) {
    val accent = LocalAccent.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .clickable { onOpen(playlist.id) }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(52.dp).glass(radius = 16.dp), contentAlignment = Alignment.Center) {
            EqualizerMark(height = 18.dp, barWidth = 3.dp, animated = false, color = accent.light)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(playlist.name, style = MaterialTheme.typography.titleMedium, color = Palette.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${playlist.tracks.size} أغنية", style = MaterialTheme.typography.bodyMedium, color = Palette.textDim)
        }
        Box(
            Modifier.size(34.dp).clickable { Library.deletePlaylist(playlist.id) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Delete, "حذف", tint = Palette.textFaint, modifier = Modifier.size(18.dp))
        }
    }
}
