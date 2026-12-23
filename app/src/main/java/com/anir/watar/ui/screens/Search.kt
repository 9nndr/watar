package com.anir.watar.ui.screens

import com.anir.watar.ui.i18n.t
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.anir.watar.data.AlbumRef
import com.anir.watar.data.Library
import com.anir.watar.data.Music
import com.anir.watar.data.Prefs
import com.anir.watar.data.SearchResults
import com.anir.watar.data.Track
import com.anir.watar.ui.components.ArtCard
import com.anir.watar.ui.components.Chip
import com.anir.watar.ui.components.EmptyBlock
import com.anir.watar.ui.components.LoadingBlock
import com.anir.watar.ui.components.SectionTitle
import com.anir.watar.ui.components.TrackRow
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette
import kotlinx.coroutines.delay

private fun TABS() = listOf(t("أفضل نتيجة"), t("أغاني"), t("فيديوهات"), t("ألبومات"), t("فنانون"), t("قوائم"))

@Composable
fun SearchScreen(
    initialQuery: String,
    onArtist: (String) -> Unit,
    onAlbum: (AlbumRef) -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onMore: (Track) -> Unit,
    onPodcasts: (String) -> Unit,
) {
    val accent = LocalAccent.current
    var query by remember { mutableStateOf(initialQuery) }
    var submitted by remember { mutableStateOf(initialQuery) }
    var tab by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<SearchResults?>(null) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var trigger by remember { mutableStateOf(0) }
    val history = remember {
        mutableListOf<String>().apply {
            Prefs.searchHistory.split("|").filter { it.isNotBlank() }.forEach { add(it) }
        }
    }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    suspend fun runSearch(text: String) {
        if (text.isBlank()) return
        loading = true
        submitted = text
        results = runCatching { Music.searchAll(text) }.getOrNull()
        loading = false
        if (history.none { it.equals(text, ignoreCase = true) }) {
            history.add(0, text)
            while (history.size > 10) history.removeAt(history.lastIndex)
            Prefs.searchHistory = history.joinToString("|")
        }
    }

    LaunchedEffect(Unit) {
        if (initialQuery.isNotBlank()) runSearch(initialQuery)
    }

    LaunchedEffect(trigger) {
        if (trigger > 0) runSearch(query)
    }

    LaunchedEffect(query) {
        if (query.isBlank() || query == submitted) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(280)
        suggestions = runCatching { Music.suggestions(query) }.getOrDefault(emptyList())
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    placeholder = { Text(t("ابحث عن أغنية أو فنان أو ألبوم"), color = Palette.textFaint) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Search,
                            null,
                            tint = accent.light,
                            modifier = Modifier.clickable { keyboard?.hide() },
                        )
                    },
                    trailingIcon = {
                        if (query.isNotBlank()) {
                            Icon(
                                Icons.Rounded.Close,
                                t("مسح"),
                                tint = Palette.textFaint,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable {
                                        query = ""
                                        results = null
                                        submitted = ""
                                    },
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent.deep,
                        unfocusedBorderColor = Palette.textFaint.copy(alpha = 0.4f),
                        focusedContainerColor = Palette.bgSoft.copy(alpha = 0.6f),
                        unfocusedContainerColor = Palette.bgSoft.copy(alpha = 0.6f),
                        focusedTextColor = Palette.text,
                        unfocusedTextColor = Palette.text,
                        cursorColor = accent.light,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        keyboard?.hide()
                        trigger = trigger + 1
                    }),
                )
            }
        }

        if (suggestions.isNotEmpty() && results == null) {
            items(suggestions) { suggestion ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            query = suggestion
                            suggestions = emptyList()
                            keyboard?.hide()
                        }
                        .padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Search, null, tint = Palette.textFaint, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(suggestion, style = MaterialTheme.typography.bodyLarge, color = Palette.textDim)
                }
            }
        }

        if (results == null && suggestions.isEmpty()) {
            if (history.isNotEmpty()) {
                item { SectionTitle(t("بحث أخير"), action = t("مسح")) {
                    history.clear()
                    Prefs.searchHistory = ""
                } }
                item {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        history.forEach { term -> Chip(term, false) { query = term } }
                    }
                }
            }
            item { SectionTitle(t("فئات")) }
            item {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(t("عربي"), t("راب"), t("كلاسيكيات"), t("مهرجانات"), t("أجنبي"), t("بودكاست")).forEach { term ->
                        Chip(term, false) {
                            if (term == t("بودكاست")) {
                                onPodcasts("")
                            } else {
                                query = term
                                trigger = trigger + 1
                            }
                        }
                    }
                }
            }
            item {
                EmptyBlock(
                    title = t("ابحث في يوتيوب ميوزيك"),
                    subtitle = t("اكتب اسم أغنية أو فنان، أو اختر من بحثك الأخير"),
                )
            }
        }

        if (loading) {
            item { LoadingBlock() }
        }

        val data = results
        if (data != null && !loading) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TABS().forEachIndexed { index, name -> Chip(name, tab == index) { tab = index } }
                }
            }

            val songs = Library.filterBlocked(data.songs)
            if (songs.isEmpty() && data.albums.isEmpty() && data.artists.isEmpty()) {
                item { EmptyBlock(title = t("لا نتائج"), subtitle = t("جرّب كلمة أخرى أو تحقق من الإملاء")) }
            }

            if (tab == 0) {
                val best = songs.firstOrNull()
                if (best != null) {
                    item {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            Text(
                                t("أفضل نتيجة"),
                                style = MaterialTheme.typography.titleLarge,
                                color = Palette.text,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { onPlay(songs, 0) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                com.anir.watar.ui.components.CoverArt(best.thumb, 96.dp, 18.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        best.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Palette.text,
                                        maxLines = 2,
                                    )
                                    Text(
                                        best.artist,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Palette.textDim,
                                    )
                                }
                            }
                        }
                    }
                }
                items(songs.take(10)) { track ->
                    TrackRow(
                        track = track,
                        onClick = { onPlay(songs, songs.indexOf(track)) },
                        onFavorite = { Library.toggleFavorite(track) },
                        onMore = { onMore(track) },
                    )
                }
                if (data.artists.isNotEmpty()) {
                    item { SectionTitle(t("فنانون")) }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(data.artists) { artist ->
                                ArtCard(
                                    thumb = artist.thumb,
                                    title = artist.name,
                                    subtitle = t("فنان"),
                                    round = true,
                                    size = 110.dp,
                                    onClick = { onArtist(artist.name) },
                                )
                            }
                        }
                    }
                }
                if (data.albums.isNotEmpty()) {
                    item { SectionTitle(t("ألبومات")) }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(data.albums) { album ->
                                ArtCard(
                                    thumb = album.thumb,
                                    title = album.name,
                                    subtitle = album.artist,
                                    size = 130.dp,
                                    onClick = { onAlbum(album) },
                                )
                            }
                        }
                    }
                }
            }

            if (tab == 1) {
                items(songs) { track ->
                    TrackRow(
                        track = track,
                        onClick = { onPlay(songs, songs.indexOf(track)) },
                        onFavorite = { Library.toggleFavorite(track) },
                        onMore = { onMore(track) },
                    )
                }
            }

            if (tab == 2) {
                items(data.videos) { track ->
                    TrackRow(
                        track = track,
                        onClick = { onPlay(data.videos, data.videos.indexOf(track)) },
                        onFavorite = { Library.toggleFavorite(track) },
                        onMore = { onMore(track) },
                    )
                }
            }

            if (tab == 3) {
                items(data.albums) { album ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onAlbum(album) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        com.anir.watar.ui.components.CoverArt(album.thumb, 56.dp, 14.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(album.name, style = MaterialTheme.typography.titleMedium, color = Palette.text, maxLines = 1)
                            Text(album.artist, style = MaterialTheme.typography.bodyMedium, color = Palette.textDim, maxLines = 1)
                        }
                    }
                }
            }

            if (tab == 4) {
                items(data.artists) { artist ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onArtist(artist.name) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        com.anir.watar.ui.components.CoverArt(artist.thumb, 56.dp, 28.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(artist.name, style = MaterialTheme.typography.titleMedium, color = Palette.text, maxLines = 1)
                            Text(t("فنان"), style = MaterialTheme.typography.bodyMedium, color = Palette.textDim)
                        }
                    }
                }
            }

            if (tab == 5) {
                items(data.playlists) { playlist ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onAlbum(playlist) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        com.anir.watar.ui.components.CoverArt(playlist.thumb, 56.dp, 14.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(playlist.name, style = MaterialTheme.typography.titleMedium, color = Palette.text, maxLines = 1)
                            Text(playlist.artist, style = MaterialTheme.typography.bodyMedium, color = Palette.textDim, maxLines = 1)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(120.dp)) }
    }
}
