package com.anir.watar.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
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
import com.anir.watar.ui.screens.EqualizerScreen
import com.anir.watar.ui.screens.HomeScreen
import com.anir.watar.ui.screens.LibraryScreen
import com.anir.watar.ui.screens.PlayerScreen
import com.anir.watar.ui.screens.PlaylistScreen
import com.anir.watar.ui.screens.SearchScreen
import com.anir.watar.ui.screens.SettingsScreen
import com.anir.watar.ui.screens.TrackActionsSheet
import com.anir.watar.ui.theme.WatarTheme

object DebugNav {
    /** Set from an adb extra so CI can open a screen directly. */
    var start: String? = null
}

sealed interface Route {
    data object Home : Route
    data class Search(val query: String = "") : Route
    data object Library : Route
    data object Settings : Route
    data object Equalizer : Route
    data class Artist(val name: String) : Route
    data class Album(val album: AlbumRef) : Route
    data class Playlist(val id: String) : Route
}

@Composable
fun WatarApp() {
    var accentIndex by remember { mutableIntStateOf(Prefs.accent) }
    WatarTheme(accentIndex) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            val first = when (DebugNav.start) {
                "equalizer" -> Route.Equalizer
                "settings" -> Route.Settings
                "library" -> Route.Library
                "search" -> Route.Search()
                else -> Route.Home
            }
            val stack = remember { mutableStateListOf<Route>(first) }
            val route = stack.last()
            var playerOpen by remember { mutableStateOf(false) }
            var sheetTrack by remember { mutableStateOf<Track?>(null) }
            val state by PlayerHub.state.collectAsState()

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
                else -> -1
            }

            Box(Modifier.fillMaxSize()) {
                AppBackground()

                Box(Modifier.fillMaxSize()) {
                    when (val current = route) {
                        is Route.Home -> HomeScreen(
                            onSearch = { push(Route.Search()) },
                            onQuery = { push(Route.Search(it)) },
                            onSettings = { push(Route.Settings) },
                            onArtist = { push(Route.Artist(it)) },
                            onAlbum = { push(Route.Album(it)) },
                            onPlay = { tracks, index -> play(tracks, index) },
                            onMore = { sheetTrack = it },
                        )
                        is Route.Search -> SearchScreen(
                            initialQuery = current.query,
                            onArtist = { push(Route.Artist(it)) },
                            onAlbum = { push(Route.Album(it)) },
                            onPlay = { tracks, index -> play(tracks, index) },
                            onMore = { sheetTrack = it },
                        )
                        is Route.Library -> LibraryScreen(
                            onPlay = { tracks, index -> play(tracks, index) },
                            onMore = { sheetTrack = it },
                            onPlaylist = { push(Route.Playlist(it)) },
                        )
                        is Route.Settings -> SettingsScreen(
                            accentIndex = accentIndex,
                            onAccent = {
                                accentIndex = it
                                Prefs.accent = it
                            },
                            onBack = { pop() },
                            onEqualizer = { push(Route.Equalizer) },
                        )
                        is Route.Equalizer -> EqualizerScreen(onBack = { pop() })
                        is Route.Artist -> ArtistScreen(
                            name = current.name,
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
                    }
                }

                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(220.dp)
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
                                    else -> Route.Library
                                }
                                if (stack.size > 1) {
                                    while (stack.size > 1) stack.removeAt(stack.lastIndex)
                                }
                                if (stack.last() != next) stack[stack.lastIndex] = next
                            },
                        )
                    }
                }

                AnimatedVisibility(
                    visible = playerOpen,
                    enter = slideInVertically { it },
                    exit = slideOutVertically { it },
                ) {
                    PlayerScreen(
                        onClose = { playerOpen = false },
                        onEqualizer = { push(Route.Equalizer) },
                        onMore = { sheetTrack = it },
                    )
                }
            }

            sheetTrack?.let { track ->
                TrackActionsSheet(
                    track = track,
                    onDismiss = { sheetTrack = null },
                    onPlay = { tracks, index -> play(tracks, index) },
                )
            }
        }
    }
}
