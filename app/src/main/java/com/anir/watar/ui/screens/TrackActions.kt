package com.anir.watar.ui.screens

import com.anir.watar.ui.i18n.fmtDownloading
import com.anir.watar.ui.i18n.t
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.unit.dp
import com.anir.watar.data.AlbumRef
import com.anir.watar.data.Downloads
import com.anir.watar.data.Library
import com.anir.watar.data.Track
import com.anir.watar.player.PlayerHub
import com.anir.watar.ui.components.CoverArt
import com.anir.watar.ui.components.WatarSheet
import com.anir.watar.ui.components.formatDuration
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette
import kotlinx.coroutines.launch

@Composable
fun TrackActionsSheet(
    track: Track,
    onDismiss: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onCredits: (Track) -> Unit,
    onArtist: (String) -> Unit = {},
    onAlbum: (AlbumRef) -> Unit = {},
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val accent = LocalAccent.current
    val scope = rememberCoroutineScope()
    val playlists by Library.playlists.collectAsState()
    var showPlaylists by remember { mutableStateOf(false) }
    var newPlaylist by remember { mutableStateOf("") }
    val favorite = Library.isFavorite(track.key)
    val downloaded = Downloads.isDownloaded(track)
    val progress by Downloads.progress.collectAsState()
    val percent = progress[track.key]

    WatarSheet(onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CoverArt(track.thumb, 58.dp, 14.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Palette.text,
                    maxLines = 1,
                )
                Text(
                    "${track.artist} · ${formatDuration(track.durationSec)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.textDim,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (!showPlaylists) {
            SheetRow(Icons.Rounded.QueuePlayNext, t("شغّل التالي")) {
                PlayerHub.playNext(listOf(track))
                onDismiss()
            }
            SheetRow(Icons.Rounded.PlaylistPlay, t("أضف إلى الطابور")) {
                PlayerHub.enqueue(listOf(track))
                onDismiss()
            }
            SheetRow(Icons.Rounded.PlaylistAdd, t("أضف إلى قائمة")) {
                showPlaylists = true
            }
            SheetRow(
                if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                if (favorite) t("إزالة من المفضلة") else t("أضف إلى المفضلة"),
            ) {
                Library.toggleFavorite(track)
                onDismiss()
            }
            if (downloaded) {
                SheetRow(Icons.Rounded.DownloadDone, t("احذف التنزيل")) {
                    Downloads.delete(track)
                    onDismiss()
                }
            } else {
                SheetRow(
                    Icons.Rounded.Download,
                    if (percent != null) fmtDownloading(percent) else "نزّل للاستماع بلا اتصال",
                ) {
                    scope.launch { Downloads.start(track) }
                }
            }
            if (track.artist.isNotBlank()) {
                SheetRow(Icons.Rounded.Person, t("اذهب إلى الفنان")) {
                    onDismiss()
                    onArtist(track.artist)
                }
            }
            if (track.album.isNotBlank()) {
                SheetRow(Icons.Rounded.Album, t("اذهب إلى الألبوم")) {
                    onDismiss()
                    onAlbum(
                        AlbumRef(
                            name = track.album,
                            url = "https://www.youtube.com/results?search_query=" + java.net.URLEncoder.encode("${track.artist} ${track.album}", "UTF-8"),
                            artist = track.artist,
                            thumb = track.thumb,
                        ),
                    )
                }
            }
            SheetRow(Icons.Rounded.Info, t("معلومات المقطع")) {
                onDismiss()
                onCredits(track)
            }
            SheetRow(Icons.Rounded.Share, t("مشاركة الرابط")) {
                val link = if (track.local) track.localUri else track.url
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, "${track.title} — ${track.artist}\n$link")
                }
                runCatching {
                    context.startActivity(android.content.Intent.createChooser(intent, t("مشاركة")))
                }
                onDismiss()
            }
        } else {
            Text(t("أضف إلى قائمة"), style = MaterialTheme.typography.titleMedium, color = Palette.text)
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.height(240.dp)) {
                items(playlists) { playlist ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                Library.addToPlaylist(playlist.id, track)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            playlist.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Palette.text,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${playlist.tracks.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Palette.textFaint,
                        )
                    }
                }
            }
            OutlinedTextField(
                value = newPlaylist,
                onValueChange = { newPlaylist = it },
                placeholder = { Text(t("قائمة جديدة"), color = Palette.textFaint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Palette.text,
                    unfocusedTextColor = Palette.text,
                    focusedBorderColor = accent.deep,
                    unfocusedBorderColor = Palette.textFaint,
                    cursorColor = accent.light,
                ),
                trailingIcon = {
                    Icon(
                        Icons.Rounded.Add,
                        t("إنشاء"),
                        tint = accent.light,
                        modifier = Modifier.clickable {
                            if (newPlaylist.isNotBlank()) {
                                val created = Library.createPlaylist(newPlaylist.trim())
                                Library.addToPlaylist(created.id, track)
                                newPlaylist = ""
                                onDismiss()
                            }
                        },
                    )
                },
            )
        }
    }
}

@Composable
fun CreditsSheet(track: Track, onDismiss: () -> Unit) {
    WatarSheet(onDismiss = onDismiss) {
        Text(t("معلومات المقطع"), style = MaterialTheme.typography.titleLarge, color = Palette.text)
        Spacer(Modifier.height(10.dp))
        InfoRow(t("الاسم"), track.title)
        InfoRow(t("الفنان"), track.artist.ifBlank { t("غير معروف") })
        if (track.album.isNotBlank()) InfoRow(t("الألبوم"), track.album)
        InfoRow(t("المدة"), formatDuration(track.durationSec))
        InfoRow(t("المصدر"), if (track.local) t("ملف على الجهاز") else t("يوتيوب ميوزيك"))
        if (track.year > 0) InfoRow(t("السنة"), "${track.year}")
        if (track.id.isNotBlank() && !track.local) InfoRow(t("المعرّف"), track.id)
        Spacer(Modifier.height(10.dp))
        Text(
            t("بيانات المقطع تأتي من المصدر. لا توجد كريدتس استوديو لأن المصدر لا يوفرها."),
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.textFaint,
        )
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.textFaint,
            modifier = Modifier.width(78.dp),
        )
        Text(value, style = MaterialTheme.typography.bodyLarge, color = Palette.text)
    }
}
