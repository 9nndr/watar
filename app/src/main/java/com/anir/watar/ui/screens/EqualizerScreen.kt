package com.anir.watar.ui.screens

import com.anir.watar.ui.i18n.t
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anir.watar.player.Eq
import com.anir.watar.ui.components.Chip
import com.anir.watar.ui.components.GlassIconButton
import com.anir.watar.ui.components.SectionTitle
import com.anir.watar.ui.components.glass
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(onBack: () -> Unit) {
    val accent = LocalAccent.current
    val enabled by Eq.enabled.collectAsState()
    val preset by Eq.preset.collectAsState()
    val effect by Eq.effect.collectAsState()
    val levels by Eq.levels.collectAsState()
    val bands by Eq.bands.collectAsState()
    val available by Eq.available.collectAsState()
    val spectrum by Eq.spectrum.collectAsState()
    val preamp by Eq.preamp.collectAsState()

    DisposableEffect(Unit) {
        Eq.startSpectrum()
        onDispose { Eq.stopSpectrum() }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 120.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(Icons.Rounded.ArrowForward, t("رجوع"), onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Text(t("المعادل"), style = MaterialTheme.typography.headlineMedium, color = Palette.text)
            Spacer(Modifier.weight(1f))
            Switch(
                checked = enabled,
                onCheckedChange = { Eq.setEnabled(it) },
                colors = SwitchDefaults.colors(checkedTrackColor = accent.deep, checkedThumbColor = accent.light),
            )
        }

        // live spectrum
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .glass(radius = 20.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (spectrum.isEmpty()) {
                    Text(
                        t("شغّل أغنية ليظهر الطيف"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.textFaint,
                    )
                } else {
                    Canvas(Modifier.fillMaxSize()) {
                        val bars = spectrum.size.coerceAtLeast(1)
                        val gap = size.width / (bars * 4f)
                        val barWidth = (size.width - gap * (bars - 1)) / bars
                        spectrum.forEachIndexed { index, value ->
                            val height = (size.height * value.coerceIn(0.02f, 1f))
                            val x = index * (barWidth + gap)
                            drawRoundRect(
                                brush = Brush.verticalGradient(listOf(accent.light, accent.deep)),
                                topLeft = Offset(x, size.height - height),
                                size = Size(barWidth, height),
                                cornerRadius = CornerRadius(barWidth / 2f),
                            )
                        }
                    }
                }
            }
        }

        SectionTitle(t("قوائم جاهزة"))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Eq.presets.forEach { name ->
                Chip(name, preset == name && enabled) { Eq.setPreset(name) }
            }
        }

        SectionTitle(t("الأحزمة"))
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .glass(radius = 22.dp)
                .padding(16.dp),
        ) {
            if (!available || bands.isEmpty()) {
                Text(
                    t("معادل الجهاز غير متاح على هذا الهاتف، لكن المؤثرات وقوائم الصوت تعمل."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.textFaint,
                )
            } else {
                Row(
                    Modifier.fillMaxWidth().height(190.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    bands.forEachIndexed { index, band ->
                        val level = levels.getOrElse(index) { 0 }
                        val range = (band.max - band.min).coerceAtLeast(1)
                        val fraction = (level - band.min).toFloat() / range
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Fader(
                                fraction = fraction,
                                enabled = enabled,
                                onChange = { value ->
                                    val mapped = (band.min + (band.max - band.min) * value).roundToInt()
                                    Eq.setLevel(index, mapped)
                                },
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (band.hz >= 1000) "${band.hz / 1000}k" else "${band.hz}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Palette.textFaint,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(t("الرفع الكلي"), style = MaterialTheme.typography.labelLarge, color = Palette.textDim)
            Slider(
                value = preamp.toFloat(),
                onValueChange = { Eq.setPreamp(it.roundToInt()) },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(thumbColor = accent.light, activeTrackColor = accent.deep),
            )
        }

        SectionTitle(t("المؤثرات"))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Eq.effects.forEach { name ->
                Chip(name, effect == name && enabled) { Eq.setEffect(name) }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .clickable { Eq.reset() }
                    .glass(radius = 50.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Refresh, null, tint = Palette.textDim, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(t("إعادة الضبط"), style = MaterialTheme.typography.labelLarge, color = Palette.textDim)
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                if (enabled) t("يعمل") else t("متوقف"),
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) accent.light else Palette.textFaint,
            )
        }
        Text(
            t("عدد الأحزمة يتبع معادل الجهاز. المؤثرات مبنية من المعادل والصدى والرفع، لا يوجد limiter في مسار صوت أندرويد."),
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.textFaint,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}

@Composable
private fun Fader(fraction: Float, enabled: Boolean, onChange: (Float) -> Unit) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .width(26.dp)
            .height(150.dp)
            .background(Color.White.copy(alpha = 0.06f), shape)
            .pointerInput(enabled) {
                detectTapGestures { offset ->
                    if (enabled) onChange((1f - offset.y / size.height).coerceIn(0f, 1f))
                }
            }
            .pointerInput(enabled) {
                detectDragGestures { change, _ ->
                    if (enabled) onChange((1f - change.position.y / size.height).coerceIn(0f, 1f))
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val fill = size.height * fraction.coerceIn(0f, 1f)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(accent.light, accent.deep)),
                topLeft = Offset(0f, size.height - fill),
                size = Size(size.width, fill),
                cornerRadius = CornerRadius(size.width / 2f),
            )
            drawCircle(
                color = if (enabled) accent.light else Color.White.copy(alpha = 0.5f),
                radius = size.width * 0.42f,
                center = Offset(size.width / 2f, (size.height - fill).coerceIn(size.width * 0.42f, size.height - size.width * 0.42f)),
            )
        }
    }
}
