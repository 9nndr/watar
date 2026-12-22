package com.anir.watar.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.anir.watar.player.Eq
import com.anir.watar.ui.components.Chip
import com.anir.watar.ui.components.GlassIconButton
import com.anir.watar.ui.components.GlassPanel
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette

@Composable
fun EqualizerScreen(onBack: () -> Unit) {
    val accent = LocalAccent.current
    val enabled by Eq.enabled.collectAsState()
    val levels by Eq.levels.collectAsState()
    val bands by Eq.bandLabels.collectAsState()
    val preset by Eq.preset.collectAsState()
    val effect by Eq.effect.collectAsState()
    val bass by Eq.bassLevel.collectAsState()
    val available by Eq.available.collectAsState()
    val bassSteps = listOf(
        0f to "بدون",
        0.35f to "خفيف",
        0.65f to "متوسط",
        1f to "قوي",
    )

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
            Text("المعادل", style = MaterialTheme.typography.headlineMedium, color = Palette.text)
            Spacer(Modifier.weight(1f))
            Switch(
                checked = enabled,
                onCheckedChange = { Eq.setEnabled(it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF15121F),
                    checkedTrackColor = accent.light,
                    uncheckedTrackColor = Color.White.copy(alpha = 0.16f),
                    uncheckedThumbColor = Palette.textDim,
                ),
            )
        }

        Column(Modifier.padding(horizontal = 18.dp)) {
            GlassPanel(Modifier.fillMaxWidth(), radius = 26.dp, padding = 16.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (preset == "مخصص") "مخصص" else preset,
                        style = MaterialTheme.typography.titleMedium,
                        color = Palette.text,
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier.size(32.dp).clickable { Eq.reset() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            "تصفير",
                            tint = Palette.textDim,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                EqCurve(
                    levels = levels,
                    labels = bands,
                    enabled = enabled,
                    onChange = { index, level -> Eq.setBand(index, level) },
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    bands.reversed().forEach { label ->
                        Text(label, style = MaterialTheme.typography.labelSmall, color = Palette.textFaint)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("الباص", style = MaterialTheme.typography.bodyMedium, color = Palette.textDim)
                    Spacer(Modifier.width(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(bassSteps) { step ->
                            Chip(step.second, kotlin.math.abs(bass - step.first) < 0.05f) { Eq.setBass(step.first) }
                        }
                    }
                }
                if (!available) {
                    Text(
                        "المعادل غير مدعوم على هذا الجهاز، لكن المؤثرات ستُطبق عند توفرها.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Palette.textFaint,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("أنماط جاهزة", style = MaterialTheme.typography.titleMedium, color = Palette.text)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(end = 8.dp)) {
                items(Eq.presets) { name ->
                    Chip(name, preset == name) { Eq.setPreset(name) }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("مؤثرات", style = MaterialTheme.typography.titleMedium, color = Palette.text)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(end = 8.dp)) {
                items(Eq.effects) { name ->
                    Chip(name, effect == name) { Eq.setEffect(name) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "المؤثرات تُطبَّق على الصوت مباشرة أثناء التشغيل.",
                style = MaterialTheme.typography.labelSmall,
                color = Palette.textFaint,
            )
        }
    }
}

@Composable
private fun EqCurve(
    levels: List<Float>,
    labels: List<String>,
    enabled: Boolean,
    onChange: (Int, Float) -> Unit,
) {
    val accent = LocalAccent.current
    var activeIndex by remember { mutableStateOf(-1) }
    val count = levels.size.coerceAtLeast(2)

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(190.dp)
            .pointerInput(count, levels.size) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val step = size.width / (count - 1).coerceAtLeast(1)
                        val index = ((offset.x / step).toInt()).coerceIn(0, count - 1)
                        activeIndex = index
                        val level = (0.5f - offset.y / size.height.toFloat()) * 2f
                        onChange(index, level.coerceIn(-1f, 1f))
                    },
                    onDrag = { change, _ ->
                        val step = size.width / (count - 1).coerceAtLeast(1)
                        val index = ((change.position.x / step).toInt()).coerceIn(0, count - 1)
                        activeIndex = index
                        val level = (0.5f - change.position.y / size.height.toFloat()) * 2f
                        onChange(index, level.coerceIn(-1f, 1f))
                    },
                    onDragEnd = { activeIndex = -1 },
                    onDragCancel = { activeIndex = -1 },
                )
            },
    ) {
        val w = size.width
        val h = size.height
        val step = w / (count - 1).coerceAtLeast(1)

        // grid
        listOf(0.15f, 0.5f, 0.85f).forEach { fraction ->
            drawLine(
                color = Color.White.copy(alpha = if (fraction == 0.5f) 0.18f else 0.08f),
                start = Offset(0f, h * fraction),
                end = Offset(w, h * fraction),
                strokeWidth = 1f,
            )
        }
        for (i in 0 until count) {
            drawLine(
                color = Color.White.copy(alpha = 0.06f),
                start = Offset(step * i, 0f),
                end = Offset(step * i, h),
                strokeWidth = 1f,
            )
        }

        val points = levels.mapIndexed { index, level ->
            Offset(step * index, h * (0.5f - level.coerceIn(-1f, 1f) * 0.45f))
        }

        if (points.size >= 2) {
            val path = Path()
            path.moveTo(points.first().x, points.first().y)
            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val midX = (p0.x + p1.x) / 2f
                path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF6FE3D0), accent.light, Color(0xFFFF9BC0)),
                ),
                style = Stroke(width = 4f, cap = StrokeCap.Round),
            )
        }

        points.forEachIndexed { index, point ->
            val active = index == activeIndex
            drawCircle(
                color = Color.White.copy(alpha = if (active) 1f else 0.92f),
                radius = if (active) 10f else 7f,
                center = point,
            )
            drawCircle(
                color = accent.deep.copy(alpha = 0.35f),
                radius = if (active) 16f else 12f,
                center = point,
                style = Stroke(width = 2f),
            )
        }
    }
}
