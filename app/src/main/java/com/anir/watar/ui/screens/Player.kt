package com.anir.watar.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.anir.watar.data.Library
import com.anir.watar.data.Track
import com.anir.watar.player.Eq
import com.anir.watar.player.PlayerHub
import com.anir.watar.ui.components.CoverArt
import com.anir.watar.ui.components.GlassIconButton
import com.anir.watar.ui.components.ThinProgress
import com.anir.watar.ui.components.formatDuration
import com.anir.watar.ui.components.glass
import com.anir.watar.ui.components.glassCircle
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette

@Composable
fun PlayerScreen(
    onClose: () -> Unit,
    onEqualizer: () -> Unit,
    onMore: (Track) -> Unit,
) {
    val state by PlayerHub.state.collectAsState()
    val track = state.track
    val accent = LocalAccent.current
    var showQueue by remember { mutableStateOf(false) }
    val progress = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f

    Box(Modifier.fillMaxSize()) {
        if (track != null && track.thumb.isNotBlank()) {
            AsyncImage(
                model = track.thumb,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().blur(70.dp).background(Color.Black),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.55f),
                            Color(0xFF07080C).copy(alpha = 0.90f),
                            Color(0xFF07080C),
                        ),
                    ),
                ),
        )

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(Icons.Rounded.KeyboardArrowDown, "إغلاق", onClick = onClose)
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("يُشغَّل الآن", style = MaterialTheme.typography.labelSmall, color = Palette.textDim)
                    if (state.radio) {
                        Text("راديو", style = MaterialTheme.typography.labelSmall, color = accent.light)
                    }
                }
                Spacer(Modifier.weight(1f))
                GlassIconButton(Icons.Rounded.QueueMusic, "قائمة الانتظار", onClick = { showQueue = true })
            }

            Spacer(Modifier.weight(1f))

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(286.dp)
                        .glass(radius = 30.dp, fill = 0.10f)
                        .padding(10.dp),
                ) {
                    CoverArt(track?.thumb.orEmpty(), 266.dp, 24.dp)
                }
            }

            Spacer(Modifier.height(28.dp))

            Text(
                track?.title ?: "لا شيء قيد التشغيل",
                style = MaterialTheme.typography.headlineMedium,
                color = Palette.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                track?.artist.orEmpty(),
                style = MaterialTheme.typography.bodyLarge,
                color = Palette.textDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(22.dp))
            SeekBar(progress = progress) { fraction ->
                if (state.durationMs > 0) PlayerHub.seekTo((fraction * state.durationMs).toLong())
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Text(formatDuration(state.positionMs / 1000), style = MaterialTheme.typography.labelSmall, color = Palette.textFaint)
                Spacer(Modifier.weight(1f))
                Text(formatDuration(state.durationMs / 1000), style = MaterialTheme.typography.labelSmall, color = Palette.textFaint)
            }

            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(Modifier.size(44.dp).clickable { PlayerHub.setShuffle(!state.shuffle) }, contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        "خلط",
                        tint = if (state.shuffle) accent.light else Palette.textDim,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Box(Modifier.size(48.dp).clickable { PlayerHub.previous() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.SkipNext, "السابق", tint = Palette.text, modifier = Modifier.size(32.dp))
                }
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(accent.light, accent.deep)))
                        .clickable { PlayerHub.toggle() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        if (state.isPlaying) "إيقاف" else "تشغيل",
                        tint = Color(0xFF15121F),
                        modifier = Modifier.size(36.dp),
                    )
                }
                Box(Modifier.size(48.dp).clickable { PlayerHub.next() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.SkipPrevious, "التالي", tint = Palette.text, modifier = Modifier.size(32.dp))
                }
                Box(
                    Modifier.size(44.dp).clickable {
                        PlayerHub.setRepeat((state.repeat + 1) % 3)
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (state.repeat == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        "تكرار",
                        tint = if (state.repeat != 0) accent.light else Palette.textDim,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().glass(radius = 26.dp, fill = 0.09f).padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                val fav = track != null && Library.isFavorite(track.id)
                Box(
                    Modifier.size(44.dp).clickable { track?.let { Library.toggleFavorite(it) } },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        "مفضلة",
                        tint = if (fav) accent.light else Palette.textDim,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Box(Modifier.size(44.dp).clickable(onClick = onEqualizer), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.GraphicEq, "المعادل", tint = accent.light, modifier = Modifier.size(22.dp))
                }
                Column(
                    Modifier.clickable(onClick = onEqualizer).padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(Eq.describe(), style = MaterialTheme.typography.labelSmall, color = Palette.textDim, maxLines = 1)
                    Text("المؤثرات", style = MaterialTheme.typography.labelSmall, color = Palette.textFaint)
                }
                Box(
                    Modifier.size(44.dp).clickable { track?.let(onMore) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.MoreHoriz, "المزيد", tint = Palette.textDim, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            if (state.error != null) {
                Text(state.error!!, style = MaterialTheme.typography.bodyMedium, color = Palette.danger)
            }
        }
    }

    if (showQueue) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { showQueue = false }, sheetState = sheetState) {
            Text(
                "قائمة الانتظار",
                style = MaterialTheme.typography.titleLarge,
                color = Palette.text,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            LazyColumn(Modifier.heightIn(max = 420.dp), contentPadding = PaddingValues(bottom = 40.dp)) {
                items(PlayerHub.queue) { item ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                PlayerHub.play(PlayerHub.queue, PlayerHub.queue.indexOf(item))
                                showQueue = false
                            }
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CoverArt(item.thumb, 40.dp, 10.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (item.id == state.track?.id) accent.light else Palette.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                item.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Palette.textDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SeekBar(progress: Float, onSeek: (Float) -> Unit) {
    val accent = LocalAccent.current
    var width by remember { mutableStateOf(1f) }
    Box(
        Modifier
            .fillMaxWidth()
            .height(26.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset -> onSeek((offset.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset -> onSeek((offset.x / size.width).coerceIn(0f, 1f)) },
                    onHorizontalDrag = { change, _ -> onSeek((change.position.x / size.width).coerceIn(0f, 1f)) },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        ThinProgress(progress, height = 4.dp)
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)))
            Box(
                Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(accent.light),
            )
        }
    }
}
