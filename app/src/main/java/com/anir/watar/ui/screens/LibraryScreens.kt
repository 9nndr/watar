package com.anir.watar.ui.screens

import com.anir.watar.ui.i18n.fmtPlaylistCount
import com.anir.watar.ui.i18n.fmtFavorites
import com.anir.watar.ui.i18n.fmtSongs
import com.anir.watar.ui.i18n.fmtUsedMb
import com.anir.watar.ui.i18n.t
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.anir.watar.data.Downloads
import com.anir.watar.data.Folder
import com.anir.watar.data.Library
import com.anir.watar.data.LocalFiles
import com.anir.watar.data.Playlist
import com.anir.watar.data.Prefs
import com.anir.watar.data.Track
import com.anir.watar.ui.components.ArtCard
import com.anir.watar.ui.components.Chip
import com.anir.watar.ui.components.CoverArt
import com.anir.watar.ui.components.EmptyBlock
import com.anir.watar.ui.components.GlassIconButton
import com.anir.watar.ui.components.SectionTitle
import com.anir.watar.ui.components.TrackRow
import com.anir.watar.ui.components.WatarSheet
import com.anir.watar.ui.components.glass
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette
import kotlinx.coroutines.launch

private fun LIB_TABS() = listOf(t("قوائم"), t("مفضلة"), t("ألبومات"), t("سجل"), t("تنزيلات"), t("ملفات"), t("متابعون"))
private fun SORTS() = listOf(t("الأحدث"), t("أُضيف"), t("أبجدي"), t("المنشئ"))

@Composable
fun LibraryScreen(
    onPlay: (List<Track>, Int) -> Unit,
    onMore: (Track) -> Unit,
    onPlaylist: (String) -> Unit,
    onFiles: () -> Unit,
    onArtist: (String) -> Unit = {},
) {
    val accent = LocalAccent.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }
    var showFolder by remember { mutableStateOf(false) }
    var showSort by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var folderName by remember { mutableStateOf("") }
    var localTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var scanning by remember { mutableStateOf(false) }
    var permissionAsked by remember { mutableStateOf(false) }

    val playlists by Library.playlists.collectAsState()
    val folders by Library.folders.collectAsState()
    val favorites by Library.favorites.collectAsState()
    val history by Library.history.collectAsState()
    val downloads by Library.downloads.collectAsState()
    val follows by Library.follows.collectAsState()
    val savedAlbums by Library.savedAlbums.collectAsState()

    val context = androidx.compose.ui.platform.LocalContext.current
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            scanning = true
            scope.launch {
                localTracks = LocalFiles.scan(context)
                scanning = false
            }
        }
    }

    fun matches(track: Track): Boolean =
        query.isBlank() || track.title.contains(query, ignoreCase = true) || track.artist.contains(query, ignoreCase = true)

    val sortedPlaylists = remember(playlists, tab) {
        when (tab) {
            0 -> playlists
            else -> playlists
        }
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(t("المكتبة"), style = MaterialTheme.typography.displayLarge, color = Palette.text)
                Spacer(Modifier.weight(1f))
                GlassIconButton(Icons.Rounded.CreateNewFolder, t("مجلد جديد"), onClick = { showFolder = true })
                Spacer(Modifier.width(8.dp))
                GlassIconButton(Icons.Rounded.Add, t("قائمة جديدة"), onClick = { showCreate = true })
            }
        }

        if (Prefs.librarySearch) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    placeholder = { Text(t("ابحث في مكتبتك"), color = Palette.textFaint) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Palette.textFaint, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent.deep,
                        unfocusedBorderColor = Palette.textFaint.copy(alpha = 0.35f),
                        focusedContainerColor = Palette.bgSoft.copy(alpha = 0.6f),
                        unfocusedContainerColor = Palette.bgSoft.copy(alpha = 0.6f),
                        focusedTextColor = Palette.text,
                        unfocusedTextColor = Palette.text,
                        cursorColor = accent.light,
                    ),
                )
            }
        }

        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LIB_TABS().forEachIndexed { index, name -> Chip(name, tab == index) { tab = index } }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (Prefs.libraryView >= 2) Icons.Rounded.GridView else Icons.Rounded.ViewList,
                    t("طريقة العرض"),
                    tint = Palette.textDim,
                    modifier = Modifier.size(20.dp).clickable {
                        Prefs.libraryView = (Prefs.libraryView + 1) % 4
                    },
                )
                Spacer(Modifier.width(16.dp))
                Icon(
                    Icons.Rounded.Sort,
                    t("ترتيب"),
                    tint = Palette.textDim,
                    modifier = Modifier.size(20.dp).clickable { showSort = true },
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    SORTS().getOrElse(Prefs.librarySort) { SORTS()[0] },
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.textFaint,
                )
            }
        }

        when (tab) {
            0 -> {
                if (folders.isNotEmpty()) {
                    items(folders) { folder ->
                        FolderRow(folder = folder, count = playlists.count { it.folder == folder.id }) {
                            onPlaylist("folder:${folder.id}")
                        }
                    }
                }
                if (sortedPlaylists.isEmpty()) {
                    item {
                        EmptyBlock(
                            title = t("لا قوائم بعد"),
                            subtitle = t("أنشئ قائمة من الزر أعلى اليمين، وأضف أغاني من قائمتها"),
                        )
                    }
                } else if (Prefs.libraryView >= 2) {
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(sortedPlaylists) { playlist ->
                                ArtCard(
                                    thumb = playlist.cover.ifBlank { playlist.tracks.firstOrNull()?.thumb.orEmpty() },
                                    title = playlist.name,
                                    subtitle = fmtSongs(playlist.tracks.size),
                                    size = 140.dp,
                                    onClick = { onPlaylist(playlist.id) },
                                )
                            }
                        }
                    }
                } else {
                    items(sortedPlaylists) { playlist ->
                        PlaylistRow(playlist) { onPlaylist(playlist.id) }
                    }
                }
            }

            1 -> {
                val list = favorites.filter { matches(it) }
                if (list.isEmpty()) {
                    item { EmptyBlock(title = t("لا مفضلة"), subtitle = t("اضغط القلب على أي أغنية لتظهر هنا")) }
                } else {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                fmtFavorites(list.size),
                                style = MaterialTheme.typography.titleMedium,
                                color = Palette.text,
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                t("تشغيل"),
                                style = MaterialTheme.typography.labelLarge,
                                color = accent.light,
                                modifier = Modifier.clickable { onPlay(list, 0) },
                            )
                        }
                    }
                    items(list) { track ->
                        TrackRow(
                            track = track,
                            onClick = { onPlay(list, list.indexOf(track)) },
                            onFavorite = { Library.toggleFavorite(track) },
                            onMore = { onMore(track) },
                        )
                    }
                }
            }

            2 -> {
                if (savedAlbums.isEmpty()) {
                    item { EmptyBlock(title = t("لا ألبومات محفوظة"), subtitle = t("احفظ ألبومًا من صفحته ليظهر هنا")) }
                } else {
                    items(savedAlbums) { album ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CoverArt(album.thumb, 54.dp, 14.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(album.name, style = MaterialTheme.typography.titleMedium, color = Palette.text, maxLines = 1)
                                Text(album.artist, style = MaterialTheme.typography.bodyMedium, color = Palette.textDim, maxLines = 1)
                            }
                        }
                    }
                }
            }

            3 -> {
                val list = history.filter { matches(it.track) }
                if (list.isEmpty()) {
                    item { EmptyBlock(title = t("لا سجل بعد"), subtitle = t("ما تشغله يظهر هنا بالأيام")) }
                } else {
                    var lastDay = ""
                    items(list) { entry ->
                        val day = dayLabel(entry.at)
                        Column {
                            if (day != lastDay) {
                                lastDay = day
                                SectionTitle(day)
                            }
                            TrackRow(
                                track = entry.track,
                                onClick = { onPlay(list.map { it.track }, list.indexOf(entry)) },
                                onFavorite = { Library.toggleFavorite(entry.track) },
                                onMore = { onMore(entry.track) },
                            )
                        }
                    }
                    item {
                        Box(
                            Modifier.fillMaxWidth().padding(16.dp).glass(radius = 50.dp)
                                .clickable { Library.clearHistory() }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(t("مسح السجل"), style = MaterialTheme.typography.labelLarge, color = Palette.danger)
                        }
                    }
                }
            }

            4 -> {
                if (downloads.isEmpty()) {
                    item { EmptyBlock(title = t("لا تنزيلات"), subtitle = t("نزّل أغنية من قائمتها لتعمل بلا اتصال")) }
                } else {
                    item {
                        Text(
                            fmtUsedMb(downloads.sumOf { it.bytes } / (1024 * 1024)),
                            style = MaterialTheme.typography.labelLarge,
                            color = Palette.textDim,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        )
                    }
                    items(downloads) { entry ->
                        TrackRow(
                            track = entry.track,
                            onClick = { onPlay(downloads.map { it.track }, downloads.indexOf(entry)) },
                            onFavorite = { Library.toggleFavorite(entry.track) },
                            onMore = { onMore(entry.track) },
                        )
                    }
                }
            }

            5 -> {
                if (localTracks.isEmpty()) {
                    item {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            EmptyBlock(
                                title = t("موسيقى الهاتف"),
                                subtitle = if (scanning) t("جارٍ المسح…") else t("امنح الإذن ليقرأ أغاني جهازك"),
                            )
                            Box(
                                Modifier.fillMaxWidth().glass(radius = 50.dp)
                                    .clickable {
                                        permissionAsked = true
                                        launcher.launch(permission)
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(t("مسح ملفات الهاتف"), style = MaterialTheme.typography.labelLarge, color = accent.light)
                            }
                        }
                    }
                } else {
                    items(localTracks.filter { matches(it) }) { track ->
                        TrackRow(
                            track = track,
                            onClick = { onPlay(localTracks, localTracks.indexOf(track)) },
                            onFavorite = { Library.toggleFavorite(track) },
                            onMore = { onMore(track) },
                        )
                    }
                }
            }

            6 -> {
                if (follows.isEmpty()) {
                    item { EmptyBlock(title = t("لا متابعين"), subtitle = t("تابع فنانًا من صفحته ليظهر هنا")) }
                } else {
                    items(follows) { name ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onArtist(name) }.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(44.dp).glass(radius = 22.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Person, null, tint = accent.light, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(name, style = MaterialTheme.typography.titleMedium, color = Palette.text)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(130.dp)) }
    }

    if (showCreate) {
        WatarSheet(onDismiss = { showCreate = false }) {
            Text(t("قائمة جديدة"), style = MaterialTheme.typography.titleLarge, color = Palette.text)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                placeholder = { Text(t("اسم القائمة"), color = Palette.textFaint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Palette.text,
                    unfocusedTextColor = Palette.text,
                    focusedBorderColor = accent.deep,
                    unfocusedBorderColor = Palette.textFaint,
                    cursorColor = accent.light,
                ),
            )
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.fillMaxWidth().glass(radius = 50.dp).clickable {
                    if (newName.isNotBlank()) {
                        Library.createPlaylist(newName.trim())
                        newName = ""
                        showCreate = false
                    }
                }.padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(t("إنشاء"), style = MaterialTheme.typography.labelLarge, color = accent.light)
            }
        }
    }

    if (showFolder) {
        WatarSheet(onDismiss = { showFolder = false }) {
            Text(t("مجلد جديد"), style = MaterialTheme.typography.titleLarge, color = Palette.text)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = folderName,
                onValueChange = { folderName = it },
                placeholder = { Text(t("اسم المجلد"), color = Palette.textFaint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Palette.text,
                    unfocusedTextColor = Palette.text,
                    focusedBorderColor = accent.deep,
                    unfocusedBorderColor = Palette.textFaint,
                    cursorColor = accent.light,
                ),
            )
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.fillMaxWidth().glass(radius = 50.dp).clickable {
                    if (folderName.isNotBlank()) {
                        Library.createFolder(folderName.trim())
                        folderName = ""
                        showFolder = false
                    }
                }.padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(t("إنشاء"), style = MaterialTheme.typography.labelLarge, color = accent.light)
            }
        }
    }

    if (showSort) {
        WatarSheet(onDismiss = { showSort = false }) {
            Text(t("الترتيب"), style = MaterialTheme.typography.titleLarge, color = Palette.text)
            Spacer(Modifier.height(8.dp))
            SORTS().forEachIndexed { index, name ->
                Row(
                    Modifier.fillMaxWidth().clickable {
                        Prefs.librarySort = index
                        showSort = false
                    }.padding(vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (Prefs.librarySort == index) accent.light else Palette.text,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistRow(playlist: Playlist, onClick: () -> Unit) {
    val accent = LocalAccent.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverArt(playlist.cover.ifBlank { playlist.tracks.firstOrNull()?.thumb.orEmpty() }, 56.dp, 14.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(playlist.name, style = MaterialTheme.typography.titleMedium, color = Palette.text, maxLines = 1)
            Text(
                fmtSongs(playlist.tracks.size),
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.textDim,
            )
        }
        Icon(Icons.Rounded.PlaylistPlay, null, tint = accent.light.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun FolderRow(folder: Folder, count: Int, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp).glass(radius = 14.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.LibraryMusic, null, tint = Palette.textDim, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(folder.name, style = MaterialTheme.typography.titleMedium, color = Palette.text)
            Text(fmtPlaylistCount(count), style = MaterialTheme.typography.bodyMedium, color = Palette.textDim)
        }
    }
}

fun dayLabel(at: Long): String {
    if (at <= 0) return t("أقدم")
    val now = System.currentTimeMillis()
    val diff = now - at
    return when {
        diff < 6 * 60 * 60 * 1000 -> t("الآن")
        diff < 24 * 60 * 60 * 1000 -> t("اليوم")
        diff < 48 * 60 * 60 * 1000 -> t("أمس")
        diff < 7 * 24 * 60 * 60 * 1000 -> t("هذا الأسبوع")
        else -> t("أقدم")
    }
}
