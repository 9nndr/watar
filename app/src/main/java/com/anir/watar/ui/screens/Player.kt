package com.anir.watar.ui.screens

import com.anir.watar.ui.i18n.fmtMinutes
import com.anir.watar.ui.i18n.fmtSleepTimer
import com.anir.watar.ui.i18n.fmtTracks
import com.anir.watar.ui.i18n.t
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.anir.watar.data.Downloads
import com.anir.watar.data.Library
import com.anir.watar.data.Lyrics
import com.anir.watar.data.LyricsDoc
import com.anir.watar.data.Prefs
import com.anir.watar.data.Track
import com.anir.watar.player.PlayerHub
import com.anir.watar.ui.components.EqualizerMark
import com.anir.watar.ui.components.GlassIconButton
import com.anir.watar.ui.components.WatarSheet
import com.anir.watar.ui.components.formatTime
import com.anir.watar.ui.components.glass
import com.anir.watar.ui.components.glassCircle
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette
import kotlinx.coroutines.launch

@Composable
fun PlayerScreen(
    onClose: () -> Unit,
    onEqualizer: () -> Unit,
    onLyrics: () -> Unit,
    onDj: () -> Unit,
    onCredits: () -> Unit,
    onMore: (Track) -> Unit,
) {
    val accent = LocalAccent.current
    val scope = rememberCoroutineScope()
    val state by PlayerHub.state.collectAsState()
    val queue by PlayerHub.queueState.collectAsState()
    var showQueue by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    var showQuality by remember { mutableStateOf(false) }
    val track = state.track
    var lyrics by remember { mutableStateOf<LyricsDoc?>(null) }
    var downloading by remember { mutableStateOf(false) }

    LaunchedEffect(track?.key) {
        val current = track ?: return@LaunchedEffect
        lyrics = runCatching { Lyrics.load(current) }.getOrNull()
    }

    val cover = track?.thumb.orEmpty()
    val currentLine = remember(lyrics, state.positionMs) {
        val doc = lyrics ?: return@remember ""
        if (!doc.synced || doc.lines.isEmpty()) return@remember ""
        doc.lines.lastOrNull { it.atMs <= state.positionMs }?.text.orEmpty()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Palette.bg)
            .background(
                Brush.verticalGradient(
                    listOf(accent.deep.copy(alpha = 0.55f), Palette.bg, Color(0xFF05060A)),
                ),
            ),
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(Icons.Rounded.ArrowDownward, t("إغلاق"), onClick = onClose)
                Spacer(Modifier.weight(1f))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { showQuality = true },
                ) {
                    Text(
                        t("يُشغَّل الآن"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Palette.textFaint,
                    )
                    Text(
                        if (state.quality.isNotBlank()) state.quality else t("الجودة"),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.light,
                    )
                }
                Spacer(Modifier.weight(1f))
                GlassIconButton(Icons.Rounded.MoreVert, t("المزيد"), onClick = { track?.let(onMore) })
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 26.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (state.video && PlayerHub.player != null) {
                    AndroidView(
                        factory = { context ->
                            PlayerView(context).apply {
                                useController = false
                                player = PlayerHub.player
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .background(Color.Black, RoundedCornerShape(24.dp)),
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .glass(radius = 30.dp)
                            .pointerInput(Unit) {
                                var total = 0f
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (total > 90f) PlayerHub.previous()
                                        if (total < -90f) PlayerHub.next()
                                        total = 0f
                                    },
                                ) { _, delta ->
                                    total += delta
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (cover.isNotBlank()) {
                            AsyncImage(
                                model = cover,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            EqualizerMark(height = 90.dp, barWidth = 10.dp)
                        }
                    }
                }
            }

            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                Text(
                    track?.title ?: t("لا شيء يعمل"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Palette.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track?.artist.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Palette.textDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { },
                )
                if (state.buffering && state.error == null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        t("جارٍ تجهيز الصوت…"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.textDim,
                    )
                }
                if (state.error != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(state.error ?: "", style = MaterialTheme.typography.bodyMedium, color = Palette.danger)
                }
                Spacer(Modifier.height(10.dp))
                if (currentLine.isNotBlank()) {
                    Text(
                        currentLine,
                        style = MaterialTheme.typography.titleMedium,
                        color = accent.light,
                        maxLines = 2,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onLyrics),
                    )
                    Spacer(Modifier.height(6.dp))
                }
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr,
                ) {
                    Slider(
                        value = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f,
                        onValueChange = { fraction -> PlayerHub.seekTo((fraction * state.durationMs).toLong()) },
                        colors = SliderDefaults.colors(
                            thumbColor = accent.light,
                            activeTrackColor = accent.light,
                            inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                        ),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatTime(state.positionMs), style = MaterialTheme.typography.labelSmall, color = Palette.textFaint)
                        Text(formatTime(state.durationMs), style = MaterialTheme.typography.labelSmall, color = Palette.textFaint)
                    }
                }

                Row(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        t("عشوائي"),
                        tint = if (state.shuffle) accent.light else Palette.textDim,
                        modifier = Modifier.size(24.dp).clickable { PlayerHub.setShuffle(!state.shuffle) },
                    )
                    Icon(
                        Icons.Rounded.SkipPrevious,
                        t("السابق"),
                        tint = Palette.text,
                        modifier = Modifier.size(34.dp).clickable { PlayerHub.previous() },
                    )
                    Box(
                        Modifier.size(68.dp).glassCircle(fill = 0.18f).clickable { PlayerHub.toggle() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            t("تشغيل"),
                            tint = accent.light,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                    Icon(
                        Icons.Rounded.SkipNext,
                        t("التالي"),
                        tint = Palette.text,
                        modifier = Modifier.size(34.dp).clickable { PlayerHub.next() },
                    )
                    Icon(
                        if (state.repeat == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        t("إعادة"),
                        tint = if (state.repeat != 0) accent.light else Palette.textDim,
                        modifier = Modifier.size(24.dp).clickable { PlayerHub.setRepeat((state.repeat + 1) % 3) },
                    )
                }

                Row(
                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val favorite = track != null && Library.isFavorite(track.key)
                    Icon(
                        if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        t("مفضلة"),
                        tint = if (favorite) accent.light else Palette.textDim,
                        modifier = Modifier.size(24.dp).clickable { track?.let { Library.toggleFavorite(it) } },
                    )
                    Icon(
                        Icons.Rounded.Lyrics,
                        t("الكلمات"),
                        tint = Palette.textDim,
                        modifier = Modifier.size(24.dp).clickable(onClick = onLyrics),
                    )
                    Icon(
                        Icons.Rounded.PlaylistPlay,
                        t("الطابور"),
                        tint = Palette.textDim,
                        modifier = Modifier.size(24.dp).clickable { showQueue = true },
                    )
                    Icon(
                        Icons.Rounded.GraphicEq,
                        t("المعادل"),
                        tint = Palette.textDim,
                        modifier = Modifier.size(24.dp).clickable(onClick = onEqualizer),
                    )
                    Icon(
                        Icons.Rounded.Timer,
                        t("مؤقت النوم"),
                        tint = if (state.sleepLabel.isNotBlank()) accent.light else Palette.textDim,
                        modifier = Modifier.size(24.dp).clickable { showSleep = true },
                    )
                    Icon(
                        if (track != null && Downloads.isDownloaded(track)) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                        t("تنزيل"),
                        tint = if (track != null && Downloads.isDownloaded(track)) accent.light else Palette.textDim,
                        modifier = Modifier.size(24.dp).clickable {
                            val current = track ?: return@clickable
                            if (Downloads.isDownloaded(current)) {
                                Downloads.delete(current)
                            } else {
                                downloading = true
                                scope.launch {
                                    Downloads.start(current)
                                    downloading = false
                                }
                            }
                        },
                    )
                }
                if (state.sleepLabel.isNotBlank()) {
                    Text(
                        fmtSleepTimer(state.sleepLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.light,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showQueue) {
        WatarSheet(onDismiss = { showQueue = false }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("الطابور"), style = MaterialTheme.typography.titleLarge, color = Palette.text)
                Spacer(Modifier.weight(1f))
                Text(
                    fmtTracks(queue.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.textFaint,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    t("تفريغ"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.danger,
                    modifier = Modifier.clickable { PlayerHub.clearQueue() },
                )
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.height(380.dp)) {
                itemsIndexed(queue) { index, item ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (index == state.index) accent.light else Palette.textFaint,
                            modifier = Modifier.width(22.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (index == state.index) accent.light else Palette.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                item.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Palette.textDim,
                                maxLines = 1,
                            )
                        }
                        Icon(
                            Icons.Rounded.ArrowUpward,
                            t("أعلى"),
                            tint = Palette.textFaint,
                            modifier = Modifier.size(18.dp).clickable { PlayerHub.moveInQueue(index, index - 1) },
                        )
                        Spacer(Modifier.width(10.dp))
                        Icon(
                            Icons.Rounded.ArrowDownward,
                            t("أسفل"),
                            tint = Palette.textFaint,
                            modifier = Modifier.size(18.dp).clickable { PlayerHub.moveInQueue(index, index + 1) },
                        )
                        Spacer(Modifier.width(10.dp))
                        Icon(
                            Icons.Rounded.Delete,
                            t("حذف"),
                            tint = Palette.textFaint,
                            modifier = Modifier.size(18.dp).clickable { PlayerHub.removeFromQueue(index) },
                        )
                    }
                }
            }
        }
    }

    if (showQuality) {
        WatarSheet(onDismiss = { showQuality = false }) {
            Text(t("جودة الصوت"), style = MaterialTheme.typography.titleLarge, color = Palette.text)
            if (state.availableKbps.isNotEmpty()) {
                Text(
                    t("المتاح لهذا المقطع: ") + state.availableKbps.joinToString(" · ") { "$it kbps" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.textFaint,
                )
            }
            Spacer(Modifier.height(6.dp))
            SheetRow(Icons.Rounded.GraphicEq, if (Prefs.qualityKbps == 0) "✓ تلقائي (أعلى متاح)" else "تلقائي (أعلى متاح)") {
                PlayerHub.setQuality(0)
                showQuality = false
            }
            com.anir.watar.data.Music.LADDER.forEach { kbps ->
                SheetRow(
                    Icons.Rounded.GraphicEq,
                    (if (Prefs.qualityKbps == kbps) "✓ " else "") + "$kbps kbps",
                ) {
                    PlayerHub.setQuality(kbps)
                    showQuality = false
                }
            }
            if (state.qualityNote.isNotBlank()) {
                Text(
                    state.qualityNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = accent.light,
                )
            }
        }
    }

    if (showSleep) {
        WatarSheet(onDismiss = { showSleep = false }) {
            Text(t("مؤقت النوم"), style = MaterialTheme.typography.titleLarge, color = Palette.text)
            Spacer(Modifier.height(6.dp))
            listOf(5, 10, 15, 30, 45, 60).forEach { minutes ->
                SheetRow(Icons.Rounded.Timer, fmtMinutes(minutes)) {
                    PlayerHub.setSleepTimer(minutes)
                    showSleep = false
                }
            }
            SheetRow(Icons.Rounded.Timer, t("نهاية المقطع")) {
                PlayerHub.setSleepAtTrackEnd()
                showSleep = false
            }
            SheetRow(Icons.Rounded.Close, t("إلغاء المؤقت"), danger = true) {
                PlayerHub.clearSleepTimer()
                showSleep = false
            }
        }
    }
}
