package com.anir.watar.player

import com.anir.watar.ui.i18n.fmtGain
import com.anir.watar.ui.i18n.t
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.media.audiofx.Visualizer
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The equalizer screen's engine. Android exposes a device equalizer with a fixed band count,
 * so the app draws the bands the phone actually has and applies presets and effects on top.
 */
object Eq {

    data class Band(val index: Short, val hz: Int, val min: Short, val max: Short)

    val enabled = MutableStateFlow(false)
    val preset = MutableStateFlow(t("مسطح"))
    val effect = MutableStateFlow(t("بدون"))
    val levels = MutableStateFlow<List<Int>>(emptyList())
    val preamp = MutableStateFlow(0)
    val bands = MutableStateFlow<List<Band>>(emptyList())
    val available = MutableStateFlow(false)
    val spectrum = MutableStateFlow<List<Float>>(emptyList())

    private var equalizer: Equalizer? = null
    private var bass: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var reverb: PresetReverb? = null
    private var loudness: LoudnessEnhancer? = null
    private var visualizer: Visualizer? = null
    private var sessionId = 0

    val presets: List<String> = listOf(
        t("مسطح"), t("صوت"), t("باص"), t("رقص"), t("إلكتروني"), t("هيب هوب"), t("جاز"), t("كلاسيكي"), t("صاخب"), t("مخصص"),
    )

    val effects: List<String> = listOf(
        t("بدون"), t("تحت الماء"), t("تحت الماء الموجة"), t("لو-فاي"), t("تليفون"), t("صدى"), t("كورس"), t("ريفييرب"),
    )

    fun attach(audioSessionId: Int) {
        if (audioSessionId == 0 || audioSessionId == sessionId && equalizer != null) return
        sessionId = audioSessionId
        release()
        runCatching {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            val range = eq.bandLevelRange
            val list = mutableListOf<Band>()
            for (i in 0 until eq.numberOfBands) {
                val band = eq.getBand(i)
                val hz = eq.getCenterFreq(band) / 1000
                list.add(Band(i.toShort(), hz, range[0], range[1]))
            }
            bands.value = list
            available.value = true
            if (levels.value.size != list.size) levels.value = List(list.size) { 0 }
        }.onFailure { available.value = false }
        runCatching { bass = BassBoost(0, audioSessionId) }
        runCatching { virtualizer = Virtualizer(0, audioSessionId) }
        runCatching { reverb = PresetReverb(0, audioSessionId) }
        runCatching { loudness = LoudnessEnhancer(audioSessionId) }
        apply()
    }

    fun setEnabled(value: Boolean) {
        enabled.value = value
        apply()
    }

    fun setPreset(name: String) {
        preset.value = name
        val table = PRESETS[name]
        if (table != null) {
            levels.value = scale(table)
        }
        apply()
    }

    fun setEffect(name: String) {
        effect.value = name
        apply()
    }

    fun setLevel(index: Int, value: Int) {
        val current = levels.value.toMutableList()
        if (index !in current.indices) return
        current[index] = value
        levels.value = current
        preset.value = t("مخصص")
        apply()
    }

    fun setPreamp(value: Int) {
        preamp.value = value
        apply()
    }

    fun reset() {
        levels.value = List(bands.value.size) { 0 }
        preset.value = t("مسطح")
        effect.value = t("بدون")
        preamp.value = 0
        apply()
    }

    private fun scale(table: List<Int>): List<Int> {
        val count = bands.value.size
        if (count == 0) return emptyList()
        if (table.size == count) return table
        return List(count) { i ->
            val position = if (count == 1) 0f else i.toFloat() / (count - 1) * (table.size - 1)
            val low = position.toInt().coerceIn(0, table.lastIndex)
            val high = (low + 1).coerceAtMost(table.lastIndex)
            val fraction = position - low
            (table[low] * (1 - fraction) + table[high] * fraction).toInt()
        }
    }

    fun apply() {
        val eq = equalizer ?: return
        runCatching {
            eq.enabled = enabled.value
            val list = levels.value
            if (enabled.value && list.isNotEmpty()) {
                val range = eq.bandLevelRange
                for (i in list.indices) {
                    val level = list[i].coerceIn(range[0].toInt(), range[1].toInt())
                    eq.setBandLevel(i.toShort(), level.toShort())
                }
            }
            val extra = EFFECTS[effect.value] ?: Effect(0, 0, 0, 0, 0, 0)
            runCatching {
                val b = bass ?: return@runCatching
                b.enabled = enabled.value && extra.bass > 0
                if (extra.bass > 0) b.setStrength(extra.bass.toShort())
            }
            runCatching {
                val v = virtualizer ?: return@runCatching
                v.enabled = enabled.value && extra.virtual > 0
                if (extra.virtual > 0) v.setStrength(extra.virtual.toShort())
            }
            runCatching {
                val r = reverb ?: return@runCatching
                r.enabled = enabled.value && extra.reverb > 0
                if (extra.reverb > 0) r.preset = extra.reverb.toShort()
            }
            runCatching {
                val l = loudness ?: return@runCatching
                l.enabled = enabled.value && preamp.value > 0
                if (preamp.value > 0) l.setTargetGain(preamp.value * 100)
            }
        }
    }

    private data class Effect(
        val bass: Int,
        val virtual: Int,
        val reverb: Int,
        val lowCut: Int,
        val midBoost: Int,
        val highCut: Int,
    )

    private val EFFECTS: Map<String, Effect> = mapOf(
        t("بدون") to Effect(0, 0, 0, 0, 0, 0),
        t("تحت الماء") to Effect(300, 0, PresetReverb.PRESET_SMALLROOM.toInt(), 300, 200, -900),
        t("تحت الماء الموجة") to Effect(400, 200, PresetReverb.PRESET_LARGEHALL.toInt(), 400, 300, -1200),
        t("لو-فاي") to Effect(500, 0, 0, 200, 400, -800),
        t("تليفون") to Effect(0, 0, 0, -1200, 700, -1100),
        t("صدى") to Effect(0, 0, PresetReverb.PRESET_LARGEHALL.toInt(), 0, 100, -200),
        t("كورس") to Effect(0, 900, PresetReverb.PRESET_MEDIUMROOM.toInt(), 0, 200, 0),
        t("ريفييرب") to Effect(0, 300, PresetReverb.PRESET_MEDIUMHALL.toInt(), 0, 0, -300),
    )

    /** Frequency curves per preset, in millibels, from low to high. */
    private val PRESETS: Map<String, List<Int>> = mapOf(
        t("مسطح") to listOf(0, 0, 0, 0, 0),
        t("صوت") to listOf(-150, -50, 100, 300, 250),
        t("باص") to listOf(600, 400, 100, -50, -100),
        t("رقص") to listOf(500, 200, 0, 300, 400),
        t("إلكتروني") to listOf(400, 100, -100, 200, 500),
        t("هيب هوب") to listOf(550, 300, 50, 150, 200),
        t("جاز") to listOf(300, 150, 0, 200, 250),
        t("كلاسيكي") to listOf(350, 200, -50, 250, 300),
        t("صاخب") to listOf(500, 250, 0, 250, 400),
        t("مخصص") to listOf(0, 0, 0, 0, 0),
    )

    // ------------------------------------------------------------ spectrum

    fun startSpectrum() {
        if (visualizer != null || sessionId == 0) return
        runCatching {
            val v = Visualizer(sessionId)
            v.captureSize = Visualizer.getCaptureSizeRange()[0]
            v.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(visualizer: Visualizer?, waveform: ByteArray?, samplingRate: Int) = Unit
                    override fun onFftDataCapture(visualizer: Visualizer?, fft: ByteArray?, samplingRate: Int) {
                        val data = fft ?: return
                        val bars = 28
                        val out = MutableList(bars) { 0f }
                        val half = data.size / 2
                        for (i in 1 until half) {
                            val real = data[i * 2].toInt()
                            val imag = data[i * 2 + 1].toInt()
                            val magnitude = kotlin.math.sqrt((real * real + imag * imag).toFloat())
                            val index = (i.toFloat() / half * bars).toInt().coerceIn(0, bars - 1)
                            if (magnitude > out[index]) out[index] = magnitude
                        }
                        val peak = out.maxOrNull() ?: 1f
                        spectrum.value = out.map { (it / if (peak > 0f) peak else 1f) }
                    }
                },
                Visualizer.getMaxCaptureRate() / 2,
                false,
                true,
            )
            v.enabled = true
            visualizer = v
        }
    }

    fun stopSpectrum() {
        runCatching { visualizer?.enabled = false }
        runCatching { visualizer?.release() }
        visualizer = null
        spectrum.value = emptyList()
    }

    /** One line for a settings row. */
    fun describe(): String {
        if (!enabled.value) return t("متوقف")
        val parts = mutableListOf<String>()
        if (preset.value.isNotBlank() && preset.value != t("مسطح")) parts.add(preset.value)
        if (effect.value.isNotBlank() && effect.value != t("بدون")) parts.add(effect.value)
        if (preamp.value > 0) parts.add(fmtGain(preamp.value))
        return if (parts.isEmpty()) t("مسطح") else parts.joinToString(" · ")
    }

    fun release() {
        stopSpectrum()
        runCatching { equalizer?.release() }
        runCatching { bass?.release() }
        runCatching { virtualizer?.release() }
        runCatching { reverb?.release() }
        runCatching { loudness?.release() }
        equalizer = null
        bass = null
        virtualizer = null
        reverb = null
        loudness = null
        sessionId = 0
    }
}
