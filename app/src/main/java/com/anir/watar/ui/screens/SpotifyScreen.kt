package com.anir.watar.ui.screens

import com.anir.watar.ui.i18n.fmtFoundNoMatch
import com.anir.watar.ui.i18n.fmtMatched
import com.anir.watar.ui.i18n.fmtSongsWithOwner
import com.anir.watar.ui.i18n.t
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.anir.watar.data.Library
import com.anir.watar.data.SpotifyApi
import com.anir.watar.data.SpotifyApi.SpotAlbum as SpotApiAlbum
import com.anir.watar.data.SpotifyApi.SpotArtist as SpotApiArtist
import com.anir.watar.data.SpotifyApi.SpotTrack as SpotTrack
import com.anir.watar.data.SpotifyAuth
import com.anir.watar.data.Track
import com.anir.watar.ui.components.Chip
import com.anir.watar.ui.components.CoverArt
import com.anir.watar.ui.components.EmptyBlock
import com.anir.watar.ui.components.GlassIconButton
import com.anir.watar.ui.components.LoadingBlock
import com.anir.watar.ui.components.TrackRow
import com.anir.watar.ui.components.glass
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette
import kotlinx.coroutines.launch

private fun SPOTIFY_TABS() = listOf(t("استكشف"), t("قوائمي"), t("أعجبني"), t("آخر ما سمعت"), t("فنانون"))

/** Seeds for the explore tab: each one is a Spotify search, never a YouTube one. */
private fun SEEDS() = listOf(
    t("عمرو دياب") to "Amr Diab",
    t("فيروز") to "Fairuz",
    t("عبد الحليم") to "Abdel Halim Hafez",
    t("هيت عربي") to "arabic hits",
    t("راب") to "arabic rap",
    t("هادي") to "chill",
    t("للتمرين") to "workout",
    t("الثمانينات") to "80s",
    t("جديد") to "new releases",
)

@Composable
fun SpotifyScreen(
    onBack: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onMore: (Track) -> Unit,
) {
    val accent = LocalAccent.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val session by SpotifyAuth.session.collectAsState()
    var tab by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var playlists by remember { mutableStateOf<List<SpotifyApi.SpotPlaylist>>(emptyList()) }
    var liked by remember { mutableStateOf<List<Track>>(emptyList()) }
    var recents by remember { mutableStateOf<List<Track>>(emptyList()) }
    var artists by remember { mutableStateOf<List<SpotifyApi.SpotArtist>>(emptyList()) }
    var openPlaylist by remember { mutableStateOf<SpotifyApi.SpotPlaylist?>(null) }
    var exploreSeed by remember { mutableStateOf("") }
    var explorePairs by remember { mutableStateOf<List<Pair<SpotTrack, Track?>>>(emptyList()) }
    var exploreAlbums by remember { mutableStateOf<List<SpotApiAlbum>>(emptyList()) }
    var exploreArtists by remember { mutableStateOf<List<SpotApiArtist>>(emptyList()) }
    var exploring by remember { mutableStateOf(false) }
    var exploreNote by remember { mutableStateOf("") }
    var playlistTracks by remember { mutableStateOf<List<Pair<SpotifyApi.SpotTrack, Track?>>>(emptyList()) }

    suspend fun loadAll() {
        loading = true
        message = ""
        SpotifyApi.me()
        playlists = SpotifyApi.playlists()
        val likedRaw = SpotifyApi.liked()
        liked = likedRaw.mapNotNull { SpotifyApi.match(it) }
        recents = SpotifyApi.recentlyPlayed().mapNotNull { SpotifyApi.match(it) }
        artists = SpotifyApi.followedArtists()
        if (likedRaw.isNotEmpty() && liked.isEmpty()) message = fmtFoundNoMatch(likedRaw.size)
        if (playlists.isEmpty() && likedRaw.isEmpty() && SpotifyApi.lastStatus == 403) {
            message = t("Spotify رفض الطلبات: حساب صاحب التطبيق لازم يكون Premium")
        }
        loading = false
    }

    suspend fun explore(query: String) {
        if (query.isBlank()) return
        exploreSeed = query
        exploring = true
        exploreNote = ""
        val found = SpotifyApi.searchTracks(query, 30)
        exploreAlbums = SpotifyApi.searchAlbums(query, 10)
        exploreArtists = SpotifyApi.searchArtists(query, 10)
        // Match once here, not in the list: matching is a YouTube search per track.
        explorePairs = found.map { it to SpotifyApi.match(it) }
        if (found.isEmpty() && exploreAlbums.isEmpty() && exploreArtists.isEmpty()) {
            exploreNote = when (SpotifyApi.lastStatus) {
                403 -> t("Spotify رفض البحث: حساب صاحب التطبيق لازم يكون Premium")
                401 -> t("انتهت صلاحية تسجيل الدخول، سجّل تاني")
                else -> t("مفيش نتايج للكلمة دي، جرّب مقترح تاني من اللي فوق")
            }
        }
        exploring = false
    }

    LaunchedEffect(session?.access) {
        if (session != null && playlists.isEmpty() && !loading) loadAll()
        if (session != null && explorePairs.isEmpty() && exploreSeed.isBlank()) {
            explore(SEEDS().first().second)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(Icons.Rounded.ArrowForward, t("رجوع"), onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t("حساب Spotify"), style = MaterialTheme.typography.headlineMedium, color = Palette.text)
                Text(
                    session?.account?.ifBlank { t("متصل") } ?: t("غير متصل"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.textFaint,
                )
            }
            if (session != null) {
                Box(
                    Modifier.glass(radius = 50.dp).clickable {
                        SpotifyAuth.signOut()
                        playlists = emptyList()
                        liked = emptyList()
                        recents = emptyList()
                        artists = emptyList()
                    }.padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(t("خروج"), style = MaterialTheme.typography.labelLarge, color = Palette.danger)
                }
            }
        }

        if (!SpotifyAuth.isConfigured()) {
            EmptyBlock(
                title = t("التسجيل غير مهيأ"),
                subtitle = t("هذا البناء من غير معرّف تطبيق Spotify، فالتسجيل مقفول."),
            )
            return@Column
        }

        if (session == null) {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text(
                    t("سجّل بحساب Spotify وهنجيب قوائمك وأغانيك المحفوظة والفنانين اللي بتتابعهم، ونشغّلهم من يوتيوب ميوزيك."),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Palette.textDim,
                )
                Spacer(Modifier.height(16.dp))
                Box(
                    Modifier.fillMaxWidth().glass(radius = 50.dp).clickable {
                        val opened = SpotifyAuth.begin(context)
                        if (!opened) message = t("تعذر فتح صفحة Spotify")
                    }.padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(t("تسجيل الدخول إلى Spotify"), style = MaterialTheme.typography.labelLarge, color = accent.light)
                }
                if (message.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(message, style = MaterialTheme.typography.bodyMedium, color = Palette.danger)
                }
            }
            return@Column
        }

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SPOTIFY_TABS().forEachIndexed { index, name -> Chip(name, tab == index) { tab = index } }
        }

        if (loading) {
            LoadingBlock(text = t("جارٍ قراءة حسابك"))
        }

        val picked = openPlaylist
        if (picked != null) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "→ ${picked.name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = accent.light,
                    modifier = Modifier.clickable {
                        openPlaylist = null
                        playlistTracks = emptyList()
                    },
                )
                Spacer(Modifier.weight(1f))
                Text(
                    fmtMatched(playlistTracks.count { it.second != null }, playlistTracks.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.textFaint,
                )
            }
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).glass(radius = 50.dp).clickable {
                    val matched = playlistTracks.mapNotNull { it.second }
                    if (matched.isNotEmpty()) onPlay(matched, 0)
                }.padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(t("شغّل اللي له مقابل"), style = MaterialTheme.typography.labelLarge, color = accent.light)
            }
            androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize()) {
                items(playlistTracks.size) { index ->
                    val (spot, match) = playlistTracks[index]
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { match?.let { onPlay(playlistTracks.mapNotNull { p -> p.second }, playlistTracks.mapNotNull { p -> p.second }.indexOf(it)) } }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CoverArt(match?.thumb ?: spot.thumb, 50.dp, 12.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                spot.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (match != null) Palette.text else Palette.textFaint,
                                maxLines = 1,
                            )
                            Text(
                                if (match != null) match.artist else "لا يوجد مقابل على يوتيوب",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (match != null) Palette.textDim else Palette.danger,
                                maxLines = 1,
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(130.dp)) }
            }
            return@Column
        }

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            if (message.isNotBlank()) {
                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.danger,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                )
            }

            when (tab) {
                0 -> {
                    Text(
                        t("القوائم والبيانات من Spotify، والتشغيل من يوتيوب ميوزيك."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.textFaint,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                    )
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            Modifier.glass(radius = 50.dp).clickable {
                                val pick = SEEDS().random()
                                scope.launch { explore(pick.second) }
                            }.padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(t("عشوائي"), style = MaterialTheme.typography.labelLarge, color = accent.light)
                        }
                        SEEDS().forEach { seed ->
                            Chip(seed.first, exploreSeed == seed.second) {
                                scope.launch { explore(seed.second) }
                            }
                        }
                    }
                    if (exploring) LoadingBlock(text = t("بنقرأ من Spotify"))
                    if (exploreNote.isNotBlank()) {
                        Text(
                            exploreNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Palette.danger,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        )
                    }
                    if (exploreArtists.isNotEmpty()) {
                        Text(
                            t("فنانون"),
                            style = MaterialTheme.typography.titleMedium,
                            color = Palette.text,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                        )
                        androidx.compose.foundation.lazy.LazyRow(
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(exploreArtists.size) { index ->
                                val artist = exploreArtists[index]
                                Column(
                                    Modifier.width(104.dp).clickable {
                                        scope.launch {
                                            explore(artist.name)
                                        }
                                    },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    CoverArt(artist.thumb, 92.dp, 46.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        artist.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Palette.text,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                    if (exploreAlbums.isNotEmpty()) {
                        Text(
                            t("ألبومات"),
                            style = MaterialTheme.typography.titleMedium,
                            color = Palette.text,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                        )
                        androidx.compose.foundation.lazy.LazyRow(
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(exploreAlbums.size) { index ->
                                val album = exploreAlbums[index]
                                Column(Modifier.width(132.dp)) {
                                    CoverArt(album.thumb, 132.dp, 14.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(album.name, style = MaterialTheme.typography.labelMedium, color = Palette.text, maxLines = 1)
                                    Text(album.artist, style = MaterialTheme.typography.labelSmall, color = Palette.textDim, maxLines = 1)
                                }
                            }
                        }
                    }
                    if (explorePairs.isNotEmpty()) {
                        Text(
                            t("أغاني من Spotify"),
                            style = MaterialTheme.typography.titleMedium,
                            color = Palette.text,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                        )
                        val playable = explorePairs.mapNotNull { it.second }
                        if (playable.isNotEmpty()) {
                            Box(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                                    .glass(radius = 50.dp)
                                    .clickable { onPlay(playable, 0) }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(t("شغّل اللي له مقابل"), style = MaterialTheme.typography.labelLarge, color = accent.light)
                            }
                        }
                        explorePairs.forEach { (spot, match) ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .clickable { match?.let { m -> onPlay(listOf(m), 0) } }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CoverArt(match?.thumb ?: spot.thumb, 50.dp, 12.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(spot.title, style = MaterialTheme.typography.titleMedium, color = Palette.text, maxLines = 1)
                                    Text(
                                        if (match != null) spot.artist else t("غير متاحة للتشغيل"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (match != null) Palette.textDim else Palette.danger,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }

                1 -> {
                    if (playlists.isEmpty() && !loading) {
                        EmptyBlock(title = t("لا قوائم"), subtitle = t("الحساب متصل لكن مفيش قوائم محفوظة"))
                    }
                    playlists.forEach { playlist ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                openPlaylist = playlist
                                playlistTracks = emptyList()
                                scope.launch {
                                    loading = true
                                    val raw = SpotifyApi.playlistTracks(playlist.id)
                                    playlistTracks = raw.map { it to SpotifyApi.match(it) }
                                    loading = false
                                }
                            }.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CoverArt(playlist.thumb, 54.dp, 14.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(playlist.name, style = MaterialTheme.typography.titleMedium, color = Palette.text, maxLines = 1)
                                Text(
                                    fmtSongsWithOwner(playlist.count, playlist.owner),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Palette.textDim,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                2 -> {
                    if (liked.isEmpty() && !loading) {
                        EmptyBlock(title = t("لا أغاني محفوظة"), subtitle = t("أو مفيش مقابل ليها على يوتيوب"))
                    }
                    liked.forEach { track ->
                        TrackRow(
                            track = track,
                            onClick = { onPlay(liked, liked.indexOf(track)) },
                            onFavorite = { Library.toggleFavorite(track) },
                            onMore = { onMore(track) },
                        )
                    }
                }

                3 -> {
                    if (recents.isEmpty() && !loading) {
                        EmptyBlock(title = t("لا سجل"), subtitle = t("آخر ما سمعته على Spotify يظهر هنا"))
                    }
                    recents.forEach { track ->
                        TrackRow(
                            track = track,
                            onClick = { onPlay(recents, recents.indexOf(track)) },
                            onFavorite = { Library.toggleFavorite(track) },
                            onMore = { onMore(track) },
                        )
                    }
                }

                else -> {
                    if (artists.isEmpty() && !loading) {
                        EmptyBlock(title = t("لا فنانين"), subtitle = t("الفنانين اللي بتتابعهم على Spotify"))
                    }
                    artists.forEach { artist ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CoverArt(artist.thumb, 50.dp, 25.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(artist.name, style = MaterialTheme.typography.titleMedium, color = Palette.text)
                        }
                    }
                }
            }
            Spacer(Modifier.height(140.dp))
        }
    }
}
