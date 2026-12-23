package com.anir.watar.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.anir.watar.data.AlbumRef
import com.anir.watar.data.Prefs
import com.anir.watar.data.Track
import com.anir.watar.player.PlayerHub
import com.anir.watar.ui.components.AppBackground
import com.anir.watar.ui.components.BottomBar
import com.anir.watar.ui.components.MiniPlayer
import com.anir.watar.ui.screens.AlbumScreen
import com.anir.watar.ui.screens.ArtistScreen
import com.anir.watar.ui.screens.CreditsSheet
import com.anir.watar.ui.screens.DjScreen
import com.anir.watar.ui.screens.EqualizerScreen
import com.anir.watar.ui.screens.HomeScreen
import com.anir.watar.ui.screens.LibraryScreen
import com.anir.watar.ui.screens.LyricsScreen
import com.anir.watar.ui.screens.PlayerScreen
import com.anir.watar.ui.screens.PlaylistScreen
import com.anir.watar.ui.screens.PodcastScreen
import com.anir.watar.ui.screens.ProfileScreen
import com.anir.watar.ui.screens.SearchScreen
import com.anir.watar.ui.screens.SpotifyScreen
import com.anir.watar.ui.screens.SettingsScreen
import com.anir.watar.ui.screens.StartScreen
import com.anir.watar.ui.i18n.Strings
import com.anir.watar.ui.screens.TrackActionsSheet
import com.anir.watar.ui.theme.WatarTheme

object DebugNav {
    /** Set from an adb extra so CI can open a screen directly. */
    var start: String? = null
        private set

    private val listeners = mutableListOf<(String) -> Unit>()

    fun set(screen: String?) {
        start = screen
        if (screen != null) listeners.toList().forEach { it(screen) }
    }

    fun observe(block: (String) -> Unit) {
        listeners.add(block)
    }

    fun clearObservers() {
        listeners.clear()
    }
}

sealed interface Route {
    data object Home : Route
    data class Search(val query: String = "") : Route
    data object Library : Route
    data object Profile : Route
    data object Settings : Route
    data object Equalizer : Route
    data object Dj : Route
    data object Spotify : Route
    data object Lyrics : Route
    data class Artist(val name: String, val url: String = "") : Route
    data class Album(val album: AlbumRef) : Route
    data class Playlist(val id: String) : Route
    data class Podcast(val query: String = "") : Route
}

@Composable
fun WatarApp() {
    var accentIndex by remember { mutableIntStateOf(Prefs.accent) }
    val revision by Prefs.revision.collectAsState()
    // Read here as well: the first-run screen has to recompose when the choice is stored,
    // otherwise answering it leaves the app sitting on it.
    @Suppress("UNUSED_EXPRESSION")
    revision
    Strings.set(Prefs.lang)
    val appContext = LocalContext.current
    val signedIn = com.anir.watar.data.SpotifyAuth.isSignedIn()
    if (!Prefs.onboarded && !signedIn && DebugNav.start == null && Prefs.debugScreen.isBlank()) {
        WatarTheme(accentIndex) {
            val baseDensity = LocalDensity.current
            val startScale = (Prefs.uiScale / 100f).coerceIn(0.7f, 1.3f)
            CompositionLocalProvider(
                LocalLayoutDirection provides if (Prefs.lang.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
                LocalDensity provides Density(baseDensity.density * startScale, baseDensity.fontScale),
            ) {
                Box(Modifier.fillMaxSize()) {
                    AppBackground()
                    Box(Modifier.fillMaxSize().statusBarsPadding()) {
                        StartScreen(
                            autoClick = Prefs.debugStart,
                            onSpotify = {
                                val opened = runCatching {
                                    com.anir.watar.data.SpotifyAuth.begin(appContext)
                                }.getOrDefault(false)
                                if (opened) {
                                    Prefs.source = "spotify"
                                    Prefs.pendingRoute = "spotify"
                                    Prefs.onboarded = true
                                }
                                opened
                            },
                            onYouTube = {
                                Prefs.source = "youtube"
                                Prefs.onboarded = true
                                true
                            },
                        )
                    }
                }
            }
        }
        return
    }
    WatarTheme(accentIndex) {
        val baseDensity = LocalDensity.current
        val scale = (Prefs.uiScale / 100f).coerceIn(0.7f, 1.3f)
        CompositionLocalProvider(
            LocalLayoutDirection provides if (Prefs.lang.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            LocalDensity provides Density(baseDensity.density * scale, baseDensity.fontScale),
        ) {
            @Suppress("UNUSED_EXPRESSION")
            revision
            val debugTarget = DebugNav.start ?: Prefs.debugScreen.takeIf { it.isNotBlank() }
            val first = when (debugTarget) {
                "equalizer" -> Route.Equalizer
                "settings" -> Route.Settings
                "library" -> Route.Library
                "search" -> Route.Search()
                "profile" -> Route.Profile
                "lyrics" -> Route.Lyrics
                "dj" -> Route.Dj
                "spotify" -> Route.Spotify
                "player" -> Route.Home
                else -> Route.Home
            }
            val pending = remember { Prefs.pendingRoute.also { if (it.isNotBlank()) Prefs.pendingRoute = "" } }
            val stack = remember {
                mutableStateListOf<Route>(
                    if (pending == "spotify") Route.Spotify else first,
                )
            }
            val openPlayer = remember { mutableStateOf(debugTarget == "player") }
            androidx.compose.runtime.DisposableEffect(Unit) {
                DebugNav.observe { screen ->
                    val target: Route? = when (screen) {
                        "equalizer" -> Route.Equalizer
                        "settings" -> Route.Settings
                        "library" -> Route.Library
                        "search" -> Route.Search()
                        "profile" -> Route.Profile
                        "lyrics" -> Route.Lyrics
                        "dj" -> Route.Dj
                "spotify" -> Route.Spotify
                        "home" -> Route.Home
                        else -> null
                    }
                    if (target != null) {
                        stack.clear()
                        stack.add(target)
                    }
                    if (screen == "player") openPlayer.value = true
                }
                onDispose { DebugNav.clearObservers() }
            }
            val route = stack.last()
            var playerOpen by openPlayer
            var sheetTrack by remember { mutableStateOf<Track?>(null) }
            var creditsTrack by remember { mutableStateOf<Track?>(null) }
            val state by PlayerHub.state.collectAsState()
            val queue by PlayerHub.queueState.collectAsState()

            fun push(next: Route) {
                stack.add(next)
            }

            fun pop() {
                if (stack.size > 1) stack.removeAt(stack.lastIndex)
            }

            fun play(tracks: List<Track>, index: Int) {
                PlayerHub.play(tracks, index)
                playerOpen = true
            }

            BackHandler(enabled = playerOpen || stack.size > 1) {
                if (playerOpen) playerOpen = false else pop()
            }

            val tabIndex = when (route) {
                is Route.Home -> 0
                is Route.Search -> 1
                is Route.Library -> 2
                is Route.Profile -> 3
                else -> -1
            }

            Box(Modifier.fillMaxSize()) {
                AppBackground()

                Box(Modifier.fillMaxSize().statusBarsPadding()) {
                    when (val current = route) {
                        is Route.Home -> HomeScreen(
                            onSearch = { push(Route.Search()) },
                            onQuery = { push(Route.Search(it)) },
                            onSettings = { push(Route.Settings) },
                            onArtist = { push(Route.Artist(it)) },
                            onAlbum = { push(Route.Album(it)) },
                            onPodcasts = { push(Route.Podcast()) },
                            onPlay = { tracks, index -> play(tracks, index) },
                            onMore = { sheetTrack = it },
                        )
                        is Route.Search -> SearchScreen(
                            initialQuery = current.query,
                            onArtist = { push(Route.Artist(it)) },
                            onAlbum = { push(Route.Album(it)) },
                            onPlay = { tracks, index -> play(tracks, index) },
                            onMore = { sheetTrack = it },
                            onPodcasts = { push(Route.Podcast(it)) },
                        )
                        is Route.Library -> LibraryScreen(
                            onPlay = { tracks, index -> play(tracks, index) },
                            onMore = { sheetTrack = it },
                            onPlaylist = { push(Route.Playlist(it)) },
                            onFiles = { push(Route.Podcast("")) },
                            onArtist = { push(Route.Artist(it)) },
                        )
                        is Route.Profile -> ProfileScreen(
                            onSettings = { push(Route.Settings) },
                            onEqualizer = { push(Route.Equalizer) },
                            onDj = { push(Route.Dj) },
                            onSpotify = { push(Route.Spotify) },
                            onHistory = { push(Route.Library) },
                            onPlaylist = { push(Route.Playlist(it)) },
                            onPlay = { tracks, index -> play(tracks, index) },
                        )
                        is Route.Settings -> SettingsScreen(
                            accentIndex = accentIndex,
                            onAccent = {
                                accentIndex = it
                                Prefs.accent = it
                            },
                            onBack = { pop() },
                            onEqualizer = { push(Route.Equalizer) },
                            onSpotify = { push(Route.Spotify) },
                        )
                        is Route.Equalizer -> EqualizerScreen(onBack = { pop() })
                        is Route.Spotify -> SpotifyScreen(
                            onBack = { pop() },
                            onPlay = { tracks, index -> play(tracks, index) },
                            onMore = { sheetTrack = it },
                        )
                        is Route.Dj -> DjScreen(
                            onBack = { pop() },
                            onPlay = { tracks, index -> play(tracks, index) },
                            onMore = { sheetTrack = it },
                        )
                        is Route.Lyrics -> LyricsScreen(onBack = { pop() })
                        is Route.Artist -> ArtistScreen(
                            name = current.name,
                            url = current.url,
                            onBack = { pop() },
                            onPlay = { tracks, index -> play(tracks, index) },
                            onAlbum = { push(Route.Album(it)) },
                            onMore = { sheetTrack = it },
                        )
                        is Route.Album -> AlbumScreen(
                            album = current.album,
                            onBack = { pop() },
                            onPlay = { tracks, index -> play(tracks, index) },
                            onMore = { sheetTrack = it },
                        )
                        is Route.Playlist -> PlaylistScreen(
                            id = current.id,
                            onBack = { pop() },
                            onPlay = { tracks, index -> play(tracks, index) },
                            onMore = { sheetTrack = it },
                        )
                        is Route.Podcast -> PodcastScreen(
                            query = current.query,
                            onBack = { pop() },
                            onPlay = { tracks, index -> play(tracks, index) },
                            onMore = { sheetTrack = it },
                        )
                    }
                }

                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(230.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xFF08090D).copy(alpha = 0.92f), Color(0xFF08090D)),
                            ),
                        ),
                )

                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    if (state.track != null) {
                        MiniPlayer(state = state, onOpen = { playerOpen = true })
                        Spacer(Modifier.height(8.dp))
                    }
                    if (tabIndex >= 0) {
                        BottomBar(
                            selected = tabIndex,
                            onSelect = { index ->
                                val next = when (index) {
                                    0 -> Route.Home
                                    1 -> Route.Search()
                                    2 -> Route.Library
                                    else -> Route.Profile
                                }
                                while (stack.size > 1) stack.removeAt(stack.lastIndex)
                                if (stack.last() != next) stack[stack.lastIndex] = next
                                Prefs.lastTab = index
                            },
                        )
                    }
                }

                if (Prefs.reduceMotion) {
                    if (playerOpen) {
                        PlayerScreen(
                            onClose = { playerOpen = false },
                            onEqualizer = { push(Route.Equalizer) },
                            onLyrics = { push(Route.Lyrics) },
                            onDj = { push(Route.Dj) },
                            onCredits = { creditsTrack = state.track },
                            onMore = { sheetTrack = it },
                        )
                    }
                } else {
                    AnimatedVisibility(
                        visible = playerOpen,
                        enter = slideInVertically { it },
                        exit = slideOutVertically { it },
                    ) {
                        PlayerScreen(
                            onClose = { playerOpen = false },
                            onEqualizer = { push(Route.Equalizer) },
                            onLyrics = { push(Route.Lyrics) },
                            onDj = { push(Route.Dj) },
                            onCredits = { creditsTrack = state.track },
                            onMore = { sheetTrack = it },
                        )
                    }
                }
            }

            sheetTrack?.let { track ->
                TrackActionsSheet(
                    track = track,
                    onDismiss = { sheetTrack = null },
                    onPlay = { tracks, index -> play(tracks, index) },
                    onCredits = { creditsTrack = track },
                    onArtist = { name -> push(Route.Artist(name)) },
                    onAlbum = { album -> push(Route.Album(album)) },
                )
            }

            creditsTrack?.let { track ->
                CreditsSheet(track = track, onDismiss = { creditsTrack = null })
            }

            @Suppress("UNUSED_VARIABLE")
            val unusedQueue = queue
        }
    }
}
