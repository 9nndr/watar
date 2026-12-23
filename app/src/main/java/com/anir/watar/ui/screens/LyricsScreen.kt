package com.anir.watar.ui.screens

import com.anir.watar.ui.i18n.fmtLyricsFrom
import com.anir.watar.ui.i18n.t
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anir.watar.data.Lyrics
import com.anir.watar.data.LyricsDoc
import com.anir.watar.player.PlayerHub
import com.anir.watar.ui.components.EmptyBlock
import com.anir.watar.ui.components.GlassIconButton
import com.anir.watar.ui.components.LoadingBlock
import com.anir.watar.ui.components.glass
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette

@Composable
fun LyricsScreen(onBack: () -> Unit) {
    val accent = LocalAccent.current
    val state by PlayerHub.state.collectAsState()
    val track = state.track
    var doc by remember { mutableStateOf<LyricsDoc?>(null) }
    var loading by remember { mutableStateOf(true) }
    var sizeStep by remember { mutableIntStateOf(1) }
    var offsetMs by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    LaunchedEffect(track?.key) {
        val current = track
        if (current == null) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        doc = runCatching { Lyrics.load(current) }.getOrNull()
        loading = false
    }

    val position = state.positionMs + offsetMs
    val currentIndex = remember(doc, position) {
        val data = doc ?: return@remember -1
        if (!data.synced) return@remember -1
        data.lines.indexOfLast { it.atMs <= position }
    }

    LaunchedEffect(currentIndex) {
        if (currentIndex > 2) listState.animateScrollToItem((currentIndex - 2).coerceAtLeast(0))
    }

    val sizes = listOf(15, 18, 22, 26)

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(Icons.Rounded.ArrowForward, t("رجوع"), onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t("الكلمات"), style = MaterialTheme.typography.headlineMedium, color = Palette.text)
                Text(
                    track?.title.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.textFaint,
                    maxLines = 1,
                )
            }
            Icon(
                Icons.Rounded.Remove,
                t("أصغر"),
                tint = Palette.textDim,
                modifier = Modifier.clickable { sizeStep = (sizeStep - 1).coerceAtLeast(0) }.padding(6.dp),
            )
            Icon(
                Icons.Rounded.Add,
                t("أكبر"),
                tint = Palette.textDim,
                modifier = Modifier.clickable { sizeStep = (sizeStep + 1).coerceAtMost(sizes.lastIndex) }.padding(6.dp),
            )
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.glass(radius = 50.dp).clickable { offsetMs -= 100 }.padding(horizontal = 12.dp, vertical = 6.dp),
            ) { Text("−100ms", style = MaterialTheme.typography.labelSmall, color = Palette.textDim) }
            Text(
                if (doc?.synced == true) "متزامنة" else "نص",
                style = MaterialTheme.typography.labelSmall,
                color = accent.light,
            )
            Box(
                Modifier.glass(radius = 50.dp).clickable { offsetMs += 100 }.padding(horizontal = 12.dp, vertical = 6.dp),
            ) { Text("+100ms", style = MaterialTheme.typography.labelSmall, color = Palette.textDim) }
        }

        if (loading) {
            LoadingBlock(text = t("جارٍ جلب الكلمات"))
        } else {
            val data = doc
            if (data == null || (data.lines.isEmpty() && data.plain.isBlank())) {
                EmptyBlock(
                    title = t("لا كلمات"),
                    subtitle = t("لم نجد كلمات لهذا المقطع في LRCLIB"),
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp),
                ) {
                    item { Spacer(Modifier.height(40.dp)) }
                    itemsIndexed(data.lines) { index, line ->
                        val active = index == currentIndex
                        Text(
                            line.text.ifBlank { "…" },
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = sizes[sizeStep].sp),
                            color = if (active) accent.light else Palette.textDim,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Start,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { PlayerHub.seekTo((line.atMs - offsetMs).coerceAtLeast(0)) }
                                .padding(vertical = 7.dp),
                        )
                    }
                    item {
                        Spacer(Modifier.height(30.dp))
                        Text(
                            fmtLyricsFrom(data.source.ifBlank { "LRCLIB" }),
                            style = MaterialTheme.typography.labelSmall,
                            color = Palette.textFaint,
                        )
                        Spacer(Modifier.height(120.dp))
                    }
                }
            }
        }
    }
}
