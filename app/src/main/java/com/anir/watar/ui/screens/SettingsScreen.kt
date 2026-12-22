package com.anir.watar.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.anir.watar.data.Prefs
import com.anir.watar.player.Eq
import com.anir.watar.ui.components.GlassIconButton
import com.anir.watar.ui.components.GlassPanel
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette
import com.anir.watar.ui.theme.accentOptions

@Composable
fun SettingsScreen(
    accentIndex: Int,
    onAccent: (Int) -> Unit,
    onBack: () -> Unit,
    onEqualizer: () -> Unit,
) {
    val accent = LocalAccent.current
    var autoRadio by remember { androidx.compose.runtime.mutableStateOf(Prefs.autoRadio) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 180.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(Icons.Rounded.KeyboardArrowRight, "رجوع", onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Text("الإعدادات", style = MaterialTheme.typography.headlineMedium, color = Palette.text)
        }

        Column(Modifier.padding(horizontal = 18.dp)) {
            Text("المظهر", style = MaterialTheme.typography.titleMedium, color = Palette.text)
            Spacer(Modifier.height(10.dp))
            GlassPanel(Modifier.fillMaxWidth(), radius = 24.dp, padding = 16.dp) {
                Text("لون التطبيق", style = MaterialTheme.typography.bodyMedium, color = Palette.textDim)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    accentOptions.forEachIndexed { index, option ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onAccent(index) },
                        ) {
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(option.light),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (index == accentIndex) {
                                    Box(
                                        Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.92f)),
                                    ) {
                                        Box(
                                            Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(option.deep)
                                                .align(Alignment.Center),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                option.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (index == accentIndex) accent.light else Palette.textFaint,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text("التشغيل", style = MaterialTheme.typography.titleMedium, color = Palette.text)
            Spacer(Modifier.height(10.dp))
            GlassPanel(Modifier.fillMaxWidth(), radius = 24.dp, padding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("استمرار التشغيل", style = MaterialTheme.typography.titleMedium, color = Palette.text)
                        Text(
                            "يُكمل أغاني مشابهة عندما تنتهي القائمة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Palette.textDim,
                        )
                    }
                    Switch(
                        checked = autoRadio,
                        onCheckedChange = {
                            autoRadio = it
                            Prefs.autoRadio = it
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF15121F),
                            checkedTrackColor = accent.light,
                            uncheckedTrackColor = Color.White.copy(alpha = 0.16f),
                            uncheckedThumbColor = Palette.textDim,
                        ),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onEqualizer),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.GraphicEq, null, tint = accent.light, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("المعادل والمؤثرات", style = MaterialTheme.typography.titleMedium, color = Palette.text)
                        Text(Eq.describe(), style = MaterialTheme.typography.bodyMedium, color = Palette.textDim)
                    }
                    Icon(Icons.Rounded.KeyboardArrowLeft, null, tint = Palette.textFaint, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(18.dp))
            Text("عن التطبيق", style = MaterialTheme.typography.titleMedium, color = Palette.text)
            Spacer(Modifier.height(10.dp))
            GlassPanel(Modifier.fillMaxWidth(), radius = 24.dp, padding = 16.dp) {
                Text("وتر 1.0.0", style = MaterialTheme.typography.titleMedium, color = Palette.text)
                Spacer(Modifier.height(4.dp))
                Text(
                    "مشغل موسيقى عربي بواجهة زجاجية. يبحث ويشغّل من مكتبة يوتيوب ميوزيك.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.textDim,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "مكتبة استخراج الصوت NewPipeExtractor برخصة GPLv3",
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.textFaint,
                )
            }
        }
    }
}
