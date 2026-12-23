package com.anir.watar.ui.components

import com.anir.watar.ui.i18n.t
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette

/** The translucent panel the whole app is built from. */
fun Modifier.glass(radius: Dp = 22.dp, fill: Float = 0.10f, border: Float = 0.24f): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = fill), Color.White.copy(alpha = fill * 0.38f)),
            ),
        )
        .border(
            1.dp,
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = border), Color.White.copy(alpha = border * 0.16f)),
            ),
            shape,
        )
}

fun Modifier.glassCircle(fill: Float = 0.12f, border: Float = 0.26f): Modifier = this
    .clip(CircleShape)
    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = fill), Color.White.copy(alpha = fill * 0.35f))))
    .border(1.dp, Color.White.copy(alpha = border), CircleShape)

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    radius: Dp = 22.dp,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.glass(radius).padding(padding), content = content)
}

/** Soft moving light behind everything. */
@Composable
fun AppBackground() {
    val accent = LocalAccent.current
    val transition = rememberInfiniteTransition(label = "bg")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift",
    )
    Canvas(Modifier.fillMaxSize()) {
        drawRect(
            Brush.verticalGradient(
                listOf(Palette.bgSoft, Palette.bg, Color(0xFF06070A)),
            ),
        )
        val w = size.width
        val h = size.height
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.deep.copy(alpha = 0.30f), Color.Transparent),
                center = Offset(w * (0.15f + 0.1f * drift), h * 0.08f),
                radius = w * 0.85f,
            ),
            radius = w * 0.85f,
            center = Offset(w * (0.15f + 0.1f * drift), h * 0.08f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF1C6E7A).copy(alpha = 0.22f), Color.Transparent),
                center = Offset(w * (0.9f - 0.08f * drift), h * 0.72f),
                radius = w * 0.8f,
            ),
            radius = w * 0.8f,
            center = Offset(w * (0.9f - 0.08f * drift), h * 0.72f),
        )
    }
}

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = Palette.text)
        if (action != null && onAction != null) {
            Text(
                action,
                style = MaterialTheme.typography.labelLarge,
                color = LocalAccent.current.light,
                modifier = Modifier.clickable(onClick = onAction).padding(4.dp),
            )
        }
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    tint: Color = Palette.text,
    onClick: () -> Unit,
) {
    Box(
        Modifier.size(size).glassCircle().clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun AccentButton(
    label: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    onClick: () -> Unit,
) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(50)
    val base = if (filled) {
        Modifier
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(accent.light, accent.deep)))
    } else {
        Modifier.glass(radius = 50.dp)
    }
    Row(
        modifier.then(base).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(
                icon,
                null,
                tint = if (filled) Color(0xFF15121F) else Palette.text,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (filled) Color(0xFF15121F) else Palette.text,
        )
    }
}

@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .then(
                if (selected) {
                    Modifier
                        .clip(shape)
                        .background(Brush.horizontalGradient(listOf(accent.light, accent.deep)))
                } else Modifier.glass(radius = 50.dp, fill = 0.08f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 8.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color(0xFF15121F) else Palette.textDim,
        )
    }
}

/** Three bars that breathe: the app's mark, used for loading and the splash. */
@Composable
fun EqualizerMark(
    modifier: Modifier = Modifier,
    color: Color = LocalAccent.current.light,
    barWidth: Dp = 5.dp,
    height: Dp = 34.dp,
    animated: Boolean = true,
) {
    val transition = rememberInfiniteTransition(label = "mark")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
    Canvas(modifier.size(width = barWidth * 5, height = height)) {
        val bars = 3
        val gap = (size.width - barWidth.toPx() * bars) / (bars - 1)
        repeat(bars) { index ->
            val wave = if (animated) {
                val p = (phase + index * 0.28f) % 1f
                val tri = if (p < 0.5f) p * 2f else (1f - p) * 2f
                0.45f + tri * 0.55f
            } else 1f - index * 0.18f
            val barHeight = size.height * wave
            val x = index * (barWidth.toPx() + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, (size.height - barHeight) / 2f),
                size = androidx.compose.ui.geometry.Size(barWidth.toPx(), barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth.toPx() / 2f),
            )
        }
    }
}

@Composable
fun LoadingBlock(modifier: Modifier = Modifier, text: String = t("جارٍ التحميل")) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EqualizerMark(height = 26.dp, barWidth = 4.dp)
        Spacer(Modifier.height(14.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Palette.textFaint, fontSize = 13.sp)
    }
}

@Composable
fun EmptyBlock(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(62.dp).glassCircle(),
            contentAlignment = Alignment.Center,
        ) {
            EqualizerMark(height = 22.dp, barWidth = 3.5.dp, animated = false)
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = Palette.text)
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.textFaint,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

/** A thin progress line with a soft glow, used on the mini player and the seek bar. */
@Composable
fun ThinProgress(progress: Float, modifier: Modifier = Modifier, height: Dp = 3.dp) {
    val accent = LocalAccent.current
    Canvas(modifier.fillMaxWidth().height(height)) {
        drawRoundRect(
            color = Color.White.copy(alpha = 0.14f),
            size = size,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f),
        )
        val width = size.width * progress.coerceIn(0f, 1f)
        if (width > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(accent.light, accent.deep)),
                size = androidx.compose.ui.geometry.Size(width, size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f),
            )
        }
    }
}

/** Small equalizer curve used as decoration on cards. */
@Composable
fun MiniWave(color: Color = Color.White.copy(alpha = 0.85f), modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val path = Path()
        val w = size.width
        val h = size.height
        path.moveTo(0f, h * 0.7f)
        path.cubicTo(w * 0.2f, h * 0.1f, w * 0.35f, h * 0.95f, w * 0.55f, h * 0.45f)
        path.cubicTo(w * 0.72f, h * 0.05f, w * 0.85f, h * 0.8f, w, h * 0.35f)
        drawPath(path, color = color, style = Stroke(width = 2.2f, cap = StrokeCap.Round))
    }
}

@Composable
fun LabelPill(text: String, color: Color = LocalAccent.current.light) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
