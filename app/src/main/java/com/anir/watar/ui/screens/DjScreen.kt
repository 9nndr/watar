package com.anir.watar.ui.screens

import com.anir.watar.ui.i18n.fmtPicked
import com.anir.watar.ui.i18n.fmtSet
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.anir.watar.data.Library
import com.anir.watar.data.Music
import com.anir.watar.data.Prefs
import com.anir.watar.data.Track
import com.anir.watar.player.PlayerHub
import com.anir.watar.ui.components.Chip
import com.anir.watar.ui.components.EmptyBlock
import com.anir.watar.ui.components.GlassIconButton
import com.anir.watar.ui.components.LoadingBlock
import com.anir.watar.ui.components.TrackRow
import com.anir.watar.ui.components.glass
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette
import kotlinx.coroutines.launch

@Composable
fun DjScreen(
    onBack: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onMore: (Track) -> Unit,
) {
    val accent = LocalAccent.current
    val scope = rememberCoroutineScope()
    val state by PlayerHub.state.collectAsState()
    var request by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<List<Track>>(emptyList()) }
    var lastLine by remember { mutableStateOf("") }
    val suggestions = listOf(t("مزاج هادي"), t("راب عربي"), t("أغاني الثمانينات"), t("موسيقى للعمل"), t("أجدد الأغاني"))

    Column(Modifier.fillMaxSize().padding(bottom = 120.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(Icons.Rounded.ArrowForward, t("رجوع"), onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(t("الدي جي"), style = MaterialTheme.typography.headlineMedium, color = Palette.text)
                Text(
                    t("اطلب مجموعة، وهو يبنيها ويشغلها"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.textFaint,
                )
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .glass(radius = 22.dp)
                .padding(14.dp),
        ) {
            Text(
                t("اطلب من الدي جي"),
                style = MaterialTheme.typography.titleMedium,
                color = Palette.text,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = request,
                onValueChange = { request = it },
                placeholder = { Text(t("مثال: حاجة رايقة للطريق"), color = Palette.textFaint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Palette.text,
                    unfocusedTextColor = Palette.text,
                    focusedBorderColor = accent.deep,
                    unfocusedBorderColor = Palette.textFaint,
                    cursorColor = accent.light,
                ),
                trailingIcon = {
                    Icon(
                        Icons.Rounded.Send,
                        t("أرسل"),
                        tint = accent.light,
                        modifier = Modifier.clickable {
                            if (request.isNotBlank()) {
                                loading = true
                                scope.launch {
                                    found = Library.filterBlocked(
                                        runCatching { Music.songs(request, 20) }.getOrDefault(emptyList()),
                                    )
                                    loading = false
                                    lastLine = fmtPicked(found.size)
                                }
                            }
                        },
                    )
                },
            )
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                suggestions.forEach { suggestion ->
                    Chip(suggestion, false) {
                        request = suggestion
                        loading = true
                        scope.launch {
                            found = Library.filterBlocked(
                                runCatching { Music.songs(suggestion, 20) }.getOrDefault(emptyList()),
                            )
                            loading = false
                        }
                    }
                }
            }
        }

        if (lastLine.isNotBlank()) {
            Text(
                lastLine,
                style = MaterialTheme.typography.bodyLarge,
                color = accent.light,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
            )
        }

        if (loading) {
            LoadingBlock(text = t("الدي جي يختار"))
        }

        if (found.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(t("مجموعة الدي جي"), style = MaterialTheme.typography.titleMedium, color = Palette.text)
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.glass(radius = 50.dp).clickable {
                        onPlay(found, 0)
                        lastLine = fmtSet(found.size)
                    }.padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(t("شغّل الكل"), style = MaterialTheme.typography.labelLarge, color = accent.light)
                }
            }
            LazyColumn {
                items(found) { track ->
                    TrackRow(
                        track = track,
                        onClick = { onPlay(found, found.indexOf(track)) },
                        onFavorite = { Library.toggleFavorite(track) },
                        onMore = { onMore(track) },
                    )
                }
            }
        } else if (!loading) {
            EmptyBlock(
                title = t("الدي جي جاهز"),
                subtitle = t("اكتب طلبًا أو اختر اقتراحًا، وهو يبني لك مجموعة متصلة"),
            )
        }
    }
}
