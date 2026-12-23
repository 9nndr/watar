package com.anir.watar.ui.screens

import com.anir.watar.ui.i18n.fmtCacheLimit
import com.anir.watar.ui.i18n.fmtDownloading
import com.anir.watar.ui.i18n.fmtTracks
import com.anir.watar.ui.i18n.fmtUpdate
import com.anir.watar.ui.i18n.fmtUsage
import com.anir.watar.ui.i18n.t
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anir.watar.BuildConfig
import com.anir.watar.data.Downloads
import com.anir.watar.data.Library
import com.anir.watar.data.Prefs
import com.anir.watar.data.Update
import com.anir.watar.player.Eq
import com.anir.watar.ui.components.Chip
import com.anir.watar.ui.components.GlassIconButton
import com.anir.watar.ui.components.WatarSheet
import com.anir.watar.ui.components.glass
import com.anir.watar.ui.theme.LocalAccent
import com.anir.watar.ui.theme.Palette
import com.anir.watar.ui.theme.accentOptions
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    accentIndex: Int,
    onAccent: (Int) -> Unit,
    onBack: () -> Unit,
    onEqualizer: () -> Unit,
    onSpotify: () -> Unit,
) {
    val accent = LocalAccent.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val revision by Prefs.revision.collectAsState()
    var updateInfo by remember { mutableStateOf<Update.Info?>(null) }
    var checking by remember { mutableStateOf(false) }
    var upToDate by remember { mutableStateOf(false) }
    var updateError by remember { mutableStateOf(false) }
    var downloadPercent by remember { mutableStateOf(-1) }
    var readyFile by remember { mutableStateOf<java.io.File?>(null) }

    @Suppress("UNUSED_EXPRESSION")
    revision

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 130.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(Icons.Rounded.ArrowForward, t("رجوع"), onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Text(t("الإعدادات"), style = MaterialTheme.typography.headlineMedium, color = Palette.text)
        }

        Group(t("التشغيل"))
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Text(t("جودة الصوت"), style = MaterialTheme.typography.bodyLarge, color = Palette.text)
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Chip("تلقائي", Prefs.qualityKbps == 0) {
                    Prefs.qualityKbps = 0
                }
                com.anir.watar.data.Music.LADDER.forEach { kbps ->
                    Chip("$kbps", Prefs.qualityKbps == kbps) {
                        Prefs.qualityKbps = kbps
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                t("من أقل بث متاح لأعلى واحد. لو المستوى المطلوب مش موجود للمقطع، بنشغّل الأقرب ونقولك."),
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.textFaint,
            )
        }
        ToggleRow(t("التشغيل التلقائي"), t("يُكمل بمقاطع مشابهة لما ينتهي الطابور"), Prefs.autoRadio) { Prefs.autoRadio = it }
        ToggleRow(t("عشوائي عند البدء"), t("يبدأ التشغيل عشوائيًا"), Prefs.shuffleOnStart) { Prefs.shuffleOnStart = it }
        ToggleRow(t("انتقال ناعم"), t("خفض ورفع الصوت بين المقاطع"), Prefs.fade) { Prefs.fade = it }
        SegmentedRow(
            label = t("إعادة"),
            options = listOf(t("بلا"), t("الكل"), t("واحدة")),
            selected = Prefs.repeat,
            onSelect = { Prefs.repeat = it },
        )
        ToggleRow(t("كانفس"), t("تشغيل فيديو المقطع بدل الغلاف الثابت"), Prefs.canvas) { Prefs.canvas = it }

        Group(t("الحساب"))
        NavRow(
            Icons.Rounded.AccountCircle,
            t("حساب Spotify"),
            com.anir.watar.data.SpotifyAuth.session.value?.account?.ifBlank { t("متصل") } ?: t("غير متصل"),
            onClick = onSpotify,
        )

        Group(t("اللغة"))
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Text(
                t("الافتراضي إن التطبيق يتبع لغة الجهاز، وتقدر تثبّت لغة هنا."),
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.textFaint,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LangChips(LocalAccent.current.light)
            }
        }
        NavRow(
            Icons.Rounded.Language,
            t("شاشة البداية"),
            t("اختار تسجيل Spotify أو المتابعة من غير حساب"),
            onClick = { Prefs.onboarded = false },
        )

        Group(t("المعادل"))
        NavRow(Icons.Rounded.Equalizer, t("المعادل والمؤثرات"), Eq.describe(), onEqualizer)

        Group(t("المظهر"))
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Text(t("لون الواجهة"), style = MaterialTheme.typography.labelLarge, color = Palette.textDim)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                accentOptions.forEachIndexed { index, option ->
                    Chip(option.label, accentIndex == index) { onAccent(index) }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("حجم الواجهة"), style = MaterialTheme.typography.labelLarge, color = Palette.textDim)
                Spacer(Modifier.weight(1f))
                Text("${Prefs.uiScale}%", style = MaterialTheme.typography.labelLarge, color = accent.light)
            }
            Slider(
                value = Prefs.uiScale.toFloat(),
                onValueChange = { Prefs.uiScale = it.toInt() },
                valueRange = 70f..130f,
                steps = 5,
                colors = SliderDefaults.colors(thumbColor = accent.light, activeTrackColor = accent.deep),
            )
        }
        SegmentedRow(
            label = t("جودة الأغلفة"),
            options = listOf(t("منخفضة"), t("افتراضية"), t("عالية")),
            selected = Prefs.artworkQuality,
            onSelect = { Prefs.artworkQuality = it },
        )
        ToggleRow(t("ضبابية خلف الغلاف"), t("خلفية ضبابية من صورة المقطع"), Prefs.blurArtwork) { Prefs.blurArtwork = it }
        ToggleRow(t("تقليل الحركة"), t("بلا حركات انتقال"), Prefs.reduceMotion) { Prefs.reduceMotion = it }
        ToggleRow(t("تقييد الإطارات"), t("يقلل استهلاك البطارية"), Prefs.frameCap) { Prefs.frameCap = it }

        Group(t("المكتبة"))
        SegmentedRow(
            label = t("طريقة العرض"),
            options = listOf(t("قائمة"), t("قائمة"), t("شبكة"), t("شبكة")),
            selected = Prefs.libraryView,
            onSelect = { Prefs.libraryView = it },
        )
        SegmentedRow(
            label = t("الترتيب"),
            options = listOf(t("الأحدث"), t("أُضيف"), t("أبجدي"), t("المنشئ")),
            selected = Prefs.librarySort,
            onSelect = { Prefs.librarySort = it },
        )
        ToggleRow(t("بحث في المكتبة"), t("أظهر حقل البحث أعلى المكتبة"), Prefs.librarySearch) { Prefs.librarySearch = it }
        ToggleRow(t("الأغلفة فقط"), t("اعرض المكتبة كأغلفة"), Prefs.coversOnly) { Prefs.coversOnly = it }

        Group(t("التخزين"))
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("حد الكاش"), style = MaterialTheme.typography.labelLarge, color = Palette.textDim)
                Spacer(Modifier.weight(1f))
                Text(fmtCacheLimit(Prefs.cacheLimitMb), style = MaterialTheme.typography.labelLarge, color = accent.light)
            }
            Slider(
                value = Prefs.cacheLimitMb.toFloat(),
                onValueChange = { Prefs.cacheLimitMb = it.toInt() },
                valueRange = 128f..2048f,
                colors = SliderDefaults.colors(thumbColor = accent.light, activeTrackColor = accent.deep),
            )
            Text(
                fmtUsage(Downloads.cacheBytes() / (1024 * 1024), Downloads.totalBytes() / (1024 * 1024)),
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.textFaint,
            )
        }
        NavRow(Icons.Rounded.Delete, t("مسح الكاش"), t("الصوت المنزّل يبقى"), onClick = {
            Downloads.clearCache()
        })
        NavRow(Icons.Rounded.CloudDownload, t("مسح كل التنزيلات"), fmtTracks(Library.downloads.value.size), onClick = {
            Downloads.clearAll()
        })

        Group(t("عن التطبيق"))
        InfoLine(t("الإصدار"), BuildConfig.VERSION_NAME)
        NavRow(
            Icons.Rounded.Refresh,
            if (checking) t("جارٍ التحقق…") else t("التحقق من التحديث"),
            when {
                upToDate -> t("أنت على أحدث إصدار")
                updateError -> t("تعذر الاتصال، جرّب مرة أخرى")
                else -> t("من GitHub Releases")
            },
        ) {
            if (!checking) {
                checking = true
                upToDate = false
                updateError = false
                scope.launch {
                    val info = Update.check()
                    checking = false
                    when {
                        info == null -> updateError = true
                        Update.isNewer(info.version, BuildConfig.VERSION_NAME) -> updateInfo = info
                        else -> upToDate = true
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }

    updateInfo?.let { info ->
        WatarSheet(onDismiss = { updateInfo = null }) {
            Text(fmtUpdate(info.version), style = MaterialTheme.typography.titleLarge, color = Palette.text)
            Spacer(Modifier.height(8.dp))
            Text(
                info.notes.take(600).ifBlank { t("إصدار جديد من وتر.") },
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.textDim,
            )
            Spacer(Modifier.height(14.dp))
            if (downloadPercent >= 0) {
                Text(fmtDownloading(downloadPercent), style = MaterialTheme.typography.labelLarge, color = accent.light)
            }
            Box(
                Modifier.fillMaxWidth().glass(radius = 50.dp).clickable {
                    scope.launch {
                        downloadPercent = 0
                        val file = Update.download(context, info) { downloadPercent = it }
                        downloadPercent = -1
                        readyFile = file
                        if (file != null) Update.install(context, file)
                    }
                }.padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (readyFile != null) "تثبيت" else "تنزيل وتثبيت",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent.light,
                )
            }
        }
    }
}

@Composable
private fun Group(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        color = Palette.textDim,
        modifier = Modifier.padding(start = 18.dp, top = 18.dp, bottom = 4.dp),
    )
}

@Composable
private fun ToggleRow(label: String, hint: String, value: Boolean, onChange: (Boolean) -> Unit) {
    val accent = LocalAccent.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = Palette.text)
            Text(hint, style = MaterialTheme.typography.bodyMedium, color = Palette.textFaint)
        }
        Switch(
            checked = value,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = accent.deep, checkedThumbColor = accent.light),
        )
    }
}

@Composable
private fun SegmentedRow(
    label: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    hint: String = "",
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = Palette.text)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { index, option ->
                Chip(option, selected == index) { onSelect(index) }
            }
        }
        if (hint.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(hint, style = MaterialTheme.typography.bodyMedium, color = Palette.textFaint)
        }
    }
}

@Composable
private fun NavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).glass(radius = 12.dp), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Palette.textDim, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = Palette.text)
            if (value.isNotBlank()) {
                Text(value, style = MaterialTheme.typography.bodyMedium, color = Palette.textFaint)
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = Palette.text, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = Palette.textFaint, fontSize = 13.sp)
    }
}
