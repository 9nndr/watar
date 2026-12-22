package com.anir.watar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
    trailing: @Composable (() -> Unit)? = null,
) {
    val accent = LocalAccent.current
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .then(
                if (isCurrent) Modifier.background(accent.light.copy(alpha = 0.10f)) else Modifier,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
            Spacer(Modifier.height(2.dp))
            Text(
                track.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.textDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            formatDuration(track.durationSec),
            style = MaterialTheme.typography.labelSmall,
            color = Palette.textFaint,
        )
        Box(
            Modifier.size(36.dp).clickable(onClick = onFavorite),
            contentAlignment = Alignment.Center,
        ) {
            val fav = com.anir.watar.data.Library.isFavorite(track.id)
            Icon(
                if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "مفضلة",
                tint = if (fav) accent.light else Palette.textFaint,
                modifier = Modifier.size(19.dp),
            )
        }
        if (trailing != null) trailing()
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
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, "تشغيل", tint = accent.light, modifier = Modifier.size(17.dp))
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
                    if (state.buffering) "جارٍ التحميل…" else track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.textDim,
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
                    if (state.isPlaying) "إيقاف" else "تشغيل",
                    tint = accent.light,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier.size(40.dp).clickable { PlayerHub.next() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.SkipNext, "التالي", tint = Palette.textDim, modifier = Modifier.size(22.dp))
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
        Triple("الرئيسية", androidx.compose.material.icons.Icons.Rounded.Home, 0),
        Triple("بحث", androidx.compose.material.icons.Icons.Rounded.Search, 1),
        Triple("المكتبة", androidx.compose.material.icons.Icons.Rounded.LibraryMusic, 2),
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
                    .then(
                        if (active) Modifier.background(accent.light.copy(alpha = 0.14f)) else Modifier,
                    )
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
        Icon(Icons.Rounded.MoreVert, "المزيد", tint = Palette.textFaint, modifier = Modifier.size(19.dp))
    }
}
