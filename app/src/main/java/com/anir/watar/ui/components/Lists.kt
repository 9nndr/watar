package com.anir.watar.ui.components

import com.anir.watar.ui.i18n.t
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.anir.watar.data.Downloads
import com.anir.watar.data.Track
import com.anir.watar.player.PlayerHub
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette

fun formatDuration(seconds: Long): String {
    if (seconds <= 0) return "--:--"
    val m = seconds / 60
    val s = seconds % 60
    return "%d:%02d".format(m, s)
}

fun formatTime(ms: Long): String {
    if (ms <= 0) return "0:00"
    val total = ms / 1000
    return "%d:%02d".format(total / 60, total % 60)
}

@Composable
fun CoverArt(thumb: String, size: Dp, radius: Dp = 14.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.03f)),
                ),
            ),
    ) {
        if (thumb.isNotBlank()) {
            AsyncImage(
                model = thumb,
                contentDescription = null,
                modifier = Modifier.size(size).clip(RoundedCornerShape(radius)),
            )
        } else {
            Box(Modifier.size(size), contentAlignment = Alignment.Center) {
                EqualizerMark(height = size * 0.35f, barWidth = size * 0.05f, animated = false)
            }
        }
    }
}

@Composable
fun TrackRow(
    track: Track,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    isCurrent: Boolean = false,
    index: Int = -1,
    onMore: (() -> Unit)? = null,
    showArtist: Boolean = true,
) {
    val accent = LocalAccent.current
    val favorite = com.anir.watar.data.Library.isFavorite(track.key)
    val downloaded = Downloads.isDownloaded(track)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .then(if (isCurrent) Modifier.background(accent.light.copy(alpha = 0.10f)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (index >= 0) {
            Text(
                "${index + 1}",
                style = MaterialTheme.typography.labelSmall,
                color = Palette.textFaint,
                modifier = Modifier.width(20.dp),
            )
        }
        CoverArt(track.thumb, 52.dp, 14.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) accent.light else Palette.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showArtist) {
                    Text(
                        track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.textDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                } else if (track.album.isNotBlank()) {
                    Text(
                        track.album,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.textDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                if (downloaded) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.Rounded.DownloadDone,
                        t("منزّل"),
                        tint = accent.light,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(
            formatDuration(track.durationSec),
            style = MaterialTheme.typography.labelSmall,
            color = Palette.textFaint,
        )
        Box(
            Modifier.size(36.dp).clickable(onClick = onFavorite),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                t("مفضلة"),
                tint = if (favorite) accent.light else Palette.textFaint,
                modifier = Modifier.size(19.dp),
            )
        }
        if (onMore != null) RowActionMore(onMore)
    }
}

@Composable
fun ArtCard(
    thumb: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 152.dp,
    round: Boolean = false,
    badge: String? = null,
    onPlay: (() -> Unit)? = null,
) {
    val accent = LocalAccent.current
    Column(modifier.width(size).clickable(onClick = onClick)) {
        Box(
            Modifier
                .size(size)
                .clip(if (round) RoundedCornerShape(50) else RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.06f)),
        ) {
            if (thumb.isNotBlank()) {
                AsyncImage(
                    model = thumb,
                    contentDescription = null,
                    modifier = Modifier
                        .size(size)
                        .clip(if (round) RoundedCornerShape(50) else RoundedCornerShape(20.dp)),
                )
            } else {
                Box(Modifier.size(size), contentAlignment = Alignment.Center) {
                    EqualizerMark(height = size * 0.28f, barWidth = size * 0.04f, animated = false)
                }
            }
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .size(30.dp)
                    .glassCircle(fill = 0.22f)
                    .clickable { onPlay?.invoke() ?: onClick() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, t("تشغيل"), tint = accent.light, modifier = Modifier.size(17.dp))
            }
            if (badge != null) {
                Box(Modifier.align(Alignment.TopStart).padding(8.dp)) {
                    LabelPill(badge)
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = Palette.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.textDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun MiniPlayer(
    state: PlayerHub.Ui,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = state.track ?: return
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Palette.bg.copy(alpha = 0.80f))
            .glass(radius = 24.dp, fill = 0.18f)
            .clickable(onClick = onOpen),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverArt(track.thumb, 44.dp, 12.dp)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Palette.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    when {
                        state.error != null -> state.error
                        state.buffering -> t("جارٍ التحميل…")
                        else -> track.artist
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.error != null) Palette.danger else Palette.textDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                Modifier.size(40.dp).glassCircle(fill = 0.16f).clickable { PlayerHub.toggle() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    if (state.isPlaying) t("إيقاف") else t("تشغيل"),
                    tint = accent.light,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier.size(40.dp).clickable { PlayerHub.next() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.SkipNext, t("التالي"), tint = Palette.textDim, modifier = Modifier.size(22.dp))
            }
        }
        ThinProgress(
            progress = if (state.durationMs > 0) state.positionMs.toFloat() / state.durationMs else 0f,
            modifier = Modifier.padding(horizontal = 14.dp).padding(bottom = 10.dp),
        )
    }
}

@Composable
fun BottomBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccent.current
    val items = listOf(
        Triple(t("الرئيسية"), Icons.Rounded.Home, 0),
        Triple(t("بحث"), Icons.Rounded.Search, 1),
        Triple(t("المكتبة"), Icons.Rounded.LibraryMusic, 2),
        Triple(t("ملفي"), Icons.Rounded.Person, 3),
    )
    val barShape = RoundedCornerShape(26.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(barShape)
            .background(Palette.bg.copy(alpha = 0.80f))
            .glass(radius = 26.dp, fill = 0.16f)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        items.forEach { (label, icon, index) ->
            val active = selected == index
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .then(if (active) Modifier.background(accent.light.copy(alpha = 0.14f)) else Modifier)
                    .clickable { onSelect(index) }
                    .padding(vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    icon,
                    label,
                    tint = if (active) accent.light else Palette.textFaint,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) accent.light else Palette.textFaint,
                )
            }
        }
    }
}

@Composable
fun RowActionMore(onClick: () -> Unit) {
    Box(Modifier.size(34.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.MoreVert, t("المزيد"), tint = Palette.textFaint, modifier = Modifier.size(19.dp))
    }
}

/** The app's only bottom sheet, so every menu looks the same. */
@Composable
fun WatarSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Palette.bgSoft,
        contentColor = Palette.text,
        dragHandle = null,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            content = content,
        )
    }
}

@Composable
fun QueueButton(onClick: () -> Unit) {
    Box(Modifier.size(38.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.PlaylistPlay, t("الطابور"), tint = Palette.textDim, modifier = Modifier.size(21.dp))
    }
}
