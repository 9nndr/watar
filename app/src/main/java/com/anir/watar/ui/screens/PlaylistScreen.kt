package com.anir.watar.ui.screens

import com.anir.watar.ui.i18n.fmtMoveTo
import com.anir.watar.ui.i18n.fmtSongsWithDuration
import com.anir.watar.ui.i18n.t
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.anir.watar.data.Downloads
import com.anir.watar.data.Library
import com.anir.watar.data.Playlist
import com.anir.watar.data.Track
import com.anir.watar.ui.components.CoverArt
import com.anir.watar.ui.components.EmptyBlock
import com.anir.watar.ui.components.GlassIconButton
import com.anir.watar.ui.components.TrackRow
import com.anir.watar.ui.components.WatarSheet
import com.anir.watar.ui.components.formatDuration
import com.anir.watar.ui.components.glass
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette
import kotlinx.coroutines.launch

private fun PL_SORTS() = listOf(t("ترتيب مخصص"), t("الاسم"), t("الفنان"), t("الألبوم"), t("أُضيف"), t("المدة"))

@Composable
fun PlaylistScreen(
    id: String,
    onBack: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onMore: (Track) -> Unit,
) {
    val accent = LocalAccent.current
    val scope = rememberCoroutineScope()
    val playlists by Library.playlists.collectAsState()
    val folders by Library.folders.collectAsState()
    var showEdit by remember { mutableStateOf(false) }
    var showSort by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var nameField by remember { mutableStateOf("") }
    var descField by remember { mutableStateOf("") }
    var coverField by remember { mutableStateOf("") }
    var sortIndex by remember { mutableStateOf(0) }

    if (id.startsWith("folder:")) {
        val folderId = id.removePrefix("folder:")
        val folder = folders.firstOrNull { it.id == folderId }
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassIconButton(Icons.Rounded.ArrowForward, t("رجوع"), onClick = onBack)
                    Spacer(Modifier.width(12.dp))
                    Text(folder?.name ?: t("مجلد"), style = MaterialTheme.typography.headlineMedium, color = Palette.text)
                }
            }
            val inside = playlists.filter { it.folder == folderId }
            if (inside.isEmpty()) {
                item { EmptyBlock(title = t("مجلد فاضي"), subtitle = t("انقل قوائم إليه من قائمتها")) }
            }
            items(inside) { playlist ->
                Row(
                    Modifier.fillMaxWidth().clickable { }.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CoverArt(playlist.cover.ifBlank { playlist.tracks.firstOrNull()?.thumb.orEmpty() }, 52.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(playlist.name, style = MaterialTheme.typography.titleMedium, color = Palette.text)
                }
            }
            item { Spacer(Modifier.height(130.dp)) }
        }
        return
    }

    val playlist = playlists.firstOrNull { it.id == id }
    if (playlist == null) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            GlassIconButton(Icons.Rounded.ArrowForward, t("رجوع"), onClick = onBack)
            EmptyBlock(title = t("القائمة غير موجودة"), subtitle = t("ربما حُذفت"))
        }
        return
    }

    val tracks = remember(playlist, sortIndex) { sortTracks(playlist.tracks, sortIndex) }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(Icons.Rounded.ArrowForward, t("رجوع"), onClick = onBack)
                Spacer(Modifier.weight(1f))
                GlassIconButton(Icons.Rounded.Sort, t("ترتيب"), onClick = { showSort = true })
                Spacer(Modifier.width(8.dp))
                GlassIconButton(Icons.Rounded.MoreVert, t("المزيد"), onClick = { showMenu = true })
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(140.dp).background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(20.dp))) {
                    val cover = playlist.cover.ifBlank { tracks.firstOrNull()?.thumb.orEmpty() }
                    if (cover.isNotBlank()) {
                        AsyncImage(model = cover, contentDescription = null, modifier = Modifier.size(140.dp))
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(playlist.name, style = MaterialTheme.typography.headlineMedium, color = Palette.text)
                    if (playlist.description.isNotBlank()) {
                        Text(
                            playlist.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Palette.textDim,
                            maxLines = 3,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        fmtSongsWithDuration(tracks.size, formatDuration(tracks.sumOf { it.durationSec })),
                        style = MaterialTheme.typography.labelSmall,
                        color = Palette.textFaint,
                    )
                }
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ActionPill(t("تشغيل"), Icons.Rounded.PlayArrow, filled = true) {
                    if (tracks.isNotEmpty()) onPlay(tracks, 0)
                }
                ActionPill(t("عشوائي"), Icons.Rounded.Shuffle, filled = false) {
                    if (tracks.isNotEmpty()) onPlay(tracks.shuffled(), 0)
                }
                ActionPill(t("تنزيل"), Icons.Rounded.Download, filled = false) {
                    scope.launch { tracks.forEach { Downloads.start(it) } }
                }
            }
        }
        if (tracks.isEmpty()) {
            item { EmptyBlock(title = t("القائمة فاضية"), subtitle = t("أضف أغاني من زر المزيد في أي أغنية")) }
        }
        items(tracks) { track ->
            TrackRow(
                track = track,
                index = tracks.indexOf(track),
                onClick = { onPlay(tracks, tracks.indexOf(track)) },
                onFavorite = { Library.toggleFavorite(track) },
                onMore = { onMore(track) },
                showArtist = true,
            )
        }
        item { Spacer(Modifier.height(130.dp)) }
    }

    if (showMenu) {
        WatarSheet(onDismiss = { showMenu = false }) {
            Text(t("القائمة"), style = MaterialTheme.typography.titleLarge, color = Palette.text)
            Spacer(Modifier.height(6.dp))
            SheetRow(Icons.Rounded.Edit, t("تعديل الاسم والوصف والغلاف")) {
                nameField = playlist.name
                descField = playlist.description
                coverField = playlist.cover
                showMenu = false
                showEdit = true
            }
            folders.forEach { folder ->
                SheetRow(Icons.Rounded.PlayArrow, fmtMoveTo(folder.name)) {
                    Library.movePlaylistToFolder(playlist.id, folder.id)
                    showMenu = false
                }
            }
            if (playlist.folder.isNotEmpty()) {
                SheetRow(Icons.Rounded.PlayArrow, t("أخرج من المجلد")) {
                    Library.movePlaylistToFolder(playlist.id, "")
                    showMenu = false
                }
            }
            SheetRow(Icons.Rounded.Delete, t("حذف القائمة"), danger = true) {
                Library.deletePlaylist(playlist.id)
                showMenu = false
                onBack()
            }
        }
    }

    if (showSort) {
        WatarSheet(onDismiss = { showSort = false }) {
            Text(t("الترتيب"), style = MaterialTheme.typography.titleLarge, color = Palette.text)
            Spacer(Modifier.height(6.dp))
            PL_SORTS().forEachIndexed { index, label ->
                Row(
                    Modifier.fillMaxWidth().clickable {
                        sortIndex = index
                        showSort = false
                    }.padding(vertical = 13.dp),
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (sortIndex == index) accent.light else Palette.text,
                    )
                }
            }
        }
    }

    if (showEdit) {
        WatarSheet(onDismiss = { showEdit = false }) {
            Text(t("تعديل القائمة"), style = MaterialTheme.typography.titleLarge, color = Palette.text)
            Spacer(Modifier.height(10.dp))
            EditField(t("الاسم"), nameField) { nameField = it }
            Spacer(Modifier.height(8.dp))
            EditField(t("الوصف"), descField) { descField = it }
            Spacer(Modifier.height(8.dp))
            EditField(t("رابط الغلاف"), coverField) { coverField = it }
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.fillMaxWidth().glass(radius = 50.dp).clickable {
                    Library.renamePlaylist(playlist.id, nameField.trim().ifBlank { playlist.name })
                    Library.setPlaylistDescription(playlist.id, descField.trim())
                    Library.setPlaylistCover(playlist.id, coverField.trim())
                    showEdit = false
                }.padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(t("حفظ"), style = MaterialTheme.typography.labelLarge, color = accent.light)
            }
        }
    }
}

@Composable
fun EditField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, color = Palette.textFaint) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Palette.text,
            unfocusedTextColor = Palette.text,
            focusedBorderColor = LocalAccent.current.deep,
            unfocusedBorderColor = Palette.textFaint,
            cursorColor = LocalAccent.current.light,
        ),
    )
}

@Composable
fun SheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            null,
            tint = if (danger) Palette.danger else Palette.textDim,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (danger) Palette.danger else Palette.text,
        )
    }
}

fun sortTracks(tracks: List<Track>, index: Int): List<Track> = when (index) {
    1 -> tracks.sortedBy { it.title.lowercase() }
    2 -> tracks.sortedBy { it.artist.lowercase() }
    3 -> tracks.sortedBy { it.album.lowercase() }
    4 -> tracks.reversed()
    5 -> tracks.sortedBy { it.durationSec }
    else -> tracks
}
