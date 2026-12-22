package com.anir.watar.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import com.anir.watar.data.Prefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** The 6-band style equalizer and effects, wired to the player's audio session. */
object Eq {

    val presets = listOf("مسطح", "غناء", "باص", "رقص", "راب", "صوت", "كلاسيك")
    val effects = listOf("بدون", "تحت الماء", "هاتف", "صدى", "قاعة", "ليلي")

    val bandFreqs = MutableStateFlow<List<Int>>(emptyList())
    val bandLabels = MutableStateFlow<List<String>>(emptyList())
    val levels = MutableStateFlow<List<Float>>(emptyList())
    val enabled = MutableStateFlow(false)
    val preset = MutableStateFlow("مسطح")
    val effect = MutableStateFlow("بدون")
    val bassLevel = MutableStateFlow(0f)
    val available = MutableStateFlow(false)

    private var equalizer: Equalizer? = null
    private var bass: BassBoost? = null
    private var reverb: PresetReverb? = null
    private var bandCount = 5
    private var minLevel = -1500
    private var maxLevel = 1500

    fun attach(sessionId: Int) {
        if (sessionId == 0) return
        release()
        runCatching {
            val eq = Equalizer(0, sessionId)
            equalizer = eq
            bandCount = eq.numberOfBands.toInt()
            minLevel = eq.bandLevelRange[0].toInt()
            maxLevel = eq.bandLevelRange[1].toInt()
            val freqs = (0 until bandCount).map { band ->
                val range = eq.getBandFreqRange(band.toShort())
                ((range[0] + range[1]) / 2000).toInt()
            }
            bandFreqs.value = freqs
            bandLabels.value = freqs.map(::labelFor)
            if (levels.value.size != bandCount) {
                levels.value = restoreLevels() ?: List(bandCount) { 0f }
            }
            available.value = true
            eq.enabled = enabled.value
        }
        runCatching {
            bass = BassBoost(0, sessionId).also { it.enabled = enabled.value && bassLevel.value > 0f }
        }
        runCatching {
            reverb = PresetReverb(0, sessionId)
        }
        apply()
    }

    private fun restoreLevels(): List<Float>? {
        val raw = Prefs.eqLevels
        if (raw.isBlank()) return null
        val parts = raw.split(",").mapNotNull { it.toFloatOrNull() }
        return if (parts.size == bandCount) parts else null
    }

    private fun release() {
        runCatching { equalizer?.release() }
        runCatching { bass?.release() }
        runCatching { reverb?.release() }
        equalizer = null
        bass = null
        reverb = null
        available.value = false
    }

    fun setEnabled(value: Boolean) {
        enabled.value = value
        Prefs.eqEnabled = value
        runCatching { equalizer?.let { it.enabled = value } }
        runCatching { bass?.let { b -> b.enabled = value && bassLevel.value > 0f } }
        runCatching { if (!value) reverb?.let { it.enabled = false } }
        apply()
    }

    fun setPreset(name: String) {
        preset.value = name
        Prefs.eqPreset = name
        levels.value = presetCurve(name)
        apply()
    }

    fun setEffect(name: String) {
        effect.value = name
        Prefs.eqEffect = name
        apply()
    }

    fun setBand(index: Int, value: Float) {
        val current = levels.value.toMutableList()
        if (index !in current.indices) return
        current[index] = value.coerceIn(-1f, 1f)
        levels.value = current
        preset.value = "مخصص"
        apply()
    }

    fun setBass(value: Float) {
        bassLevel.value = value.coerceIn(0f, 1f)
        runCatching {
            bass?.let { b ->
                b.setStrength((bassLevel.value * 1000).toInt().toShort())
                b.enabled = enabled.value && bassLevel.value > 0.01f
            }
        }
    }

    fun reset() {
        levels.value = List(bandCount) { 0f }
        preset.value = "مسطح"
        Prefs.eqPreset = "مسطح"
        setBass(0f)
        apply()
    }

    private fun apply() {
        val eq = equalizer ?: return
        val effectCurve = effectCurve(effect.value)
        val merged = levels.value.mapIndexed { i, level ->
            (level + effectCurve.getOrElse(i) { 0f }).coerceIn(-1f, 1f)
        }
        runCatching {
            merged.forEachIndexed { band, level ->
                val millibels = (level * (if (level >= 0) maxLevel else -minLevel)).toInt()
                eq.setBandLevel(band.toShort(), millibels.coerceIn(minLevel, maxLevel).toShort())
            }
            eq.enabled = enabled.value
        }
        runCatching {
            val r = reverb ?: return@runCatching
            when (effect.value) {
                "صدى" -> { r.preset = PresetReverb.PRESET_LARGEHALL; r.enabled = enabled.value }
                "قاعة" -> { r.preset = PresetReverb.PRESET_MEDIUMROOM; r.enabled = enabled.value }
                "تحت الماء" -> { r.preset = PresetReverb.PRESET_PLATE; r.enabled = enabled.value }
                else -> r.enabled = false
            }
        }
        Prefs.eqLevels = levels.value.joinToString(",") { it.toString() }
    }

    private fun effectCurve(name: String): List<Float> = when (name) {
        "تحت الماء" -> curve(listOf(0.5f, 0.35f, 0.1f, -0.35f, -0.6f))
        "هاتف" -> curve(listOf(-0.8f, -0.3f, 0.45f, 0.2f, -0.7f))
        "ليلي" -> curve(listOf(0.25f, 0.1f, 0f, -0.2f, -0.4f))
        "صدى", "قاعة" -> curve(listOf(0f, 0f, 0.05f, 0.1f, 0.15f))
        else -> emptyList()
    }

    private fun presetCurve(name: String): List<Float> = when (name) {
        "غناء" -> curve(listOf(-0.3f, -0.1f, 0.4f, 0.45f, 0.25f))
        "باص" -> curve(listOf(0.7f, 0.5f, 0.15f, 0f, -0.1f))
        "رقص" -> curve(listOf(0.6f, 0.35f, 0f, 0.3f, 0.45f))
        "راب" -> curve(listOf(0.65f, 0.4f, -0.05f, 0.15f, 0.3f))
        "صوت" -> curve(listOf(-0.4f, -0.15f, 0.35f, 0.5f, 0.2f))
        "كلاسيك" -> curve(listOf(0.35f, 0.2f, -0.1f, 0.25f, 0.4f))
        else -> List(bandCount) { 0f }
    }

    /** Resamples a five-point curve onto the device's band count. */
    private fun curve(points: List<Float>): List<Float> {
        if (points.isEmpty()) return emptyList()
        if (bandCount == points.size) return points
        return List(bandCount) { index ->
            val position = if (bandCount == 1) 0f else index.toFloat() / (bandCount - 1) * (points.size - 1)
            val low = position.toInt().coerceIn(0, points.size - 1)
            val high = min(low + 1, points.size - 1)
            val fraction = position - low
            points[low] * (1 - fraction) + points[high] * fraction
        }
    }

    private fun labelFor(hz: Int): String = when {
        hz >= 1000 -> (hz / 1000f).let { if (abs(it - it.toInt()) < 0.05f) "${it.toInt()}k" else String.format("%.1fk", it) }
        else -> "$hz"
    }

    fun describe(): String {
        val parts = mutableListOf<String>()
        if (preset.value != "مسطح") parts += preset.value
        if (effect.value != "بدون") parts += effect.value
        if (bassLevel.value > 0.01f) parts += "باص"
        return if (parts.isEmpty()) "بدون" else parts.joinToString(" · ")
    }

    fun clampLevel(level: Float): Float = max(-1f, min(1f, level))
}
