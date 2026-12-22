package com.anir.watar.data

/** One static DASH manifest for audio only, so ExoPlayer reads small byte ranges. */
object Dash {

    data class AudioTrack(
        val url: String,
        val itag: Int,
        val mime: String,
        val codec: String,
        val bitrate: Int,
        val sampleRate: Int,
        val channels: Int,
        val initStart: Int,
        val initEnd: Int,
        val indexStart: Int,
        val indexEnd: Int,
    )

    fun audio(durationSec: Long, tracks: List<AudioTrack>): String? {
        if (tracks.isEmpty()) return null
        val dur = if (durationSec > 0) "PT${durationSec}S" else "PT0S"
        val sb = StringBuilder(2048)
        sb.append("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.append("""<MPD xmlns="urn:mpeg:dash:schema:mpd:2011" profiles="urn:mpeg:dash:profile:full:2011" type="static" minBufferTime="PT1.5S" mediaPresentationDuration="$dur">""")
        sb.append("<Period>")
        var setId = 0
        tracks.groupBy { it.mime }.forEach { (mime, group) ->
            sb.append("""<AdaptationSet id="${setId++}" contentType="audio" mimeType="${esc(mime)}" subsegmentAlignment="true" startWithSAP="1">""")
            group.sortedByDescending { it.bitrate }.forEach { t ->
                sb.append("""<Representation id="a${t.itag}-$setId" codecs="${esc(t.codec)}" bandwidth="${t.bitrate.coerceAtLeast(1)}" audioSamplingRate="${t.sampleRate}">""")
                sb.append("""<AudioChannelConfiguration schemeIdUri="urn:mpeg:dash:23003:3:audio_channel_configuration:2011" value="${t.channels}"/>""")
                sb.append("<BaseURL>").append(esc(t.url)).append("</BaseURL>")
                sb.append("""<SegmentBase indexRange="${t.indexStart}-${t.indexEnd}"><Initialization range="${t.initStart}-${t.initEnd}"/></SegmentBase>""")
                sb.append("</Representation>")
            }
            sb.append("</AdaptationSet>")
        }
        sb.append("</Period></MPD>")
        return sb.toString()
    }

    private fun esc(s: String): String {
        val out = StringBuilder(s.length + 16)
        for (ch in s) when (ch) {
            '&' -> out.append("&amp;")
            '<' -> out.append("&lt;")
            '>' -> out.append("&gt;")
            '"' -> out.append("&quot;")
            '\'' -> out.append("&apos;")
            else -> out.append(ch)
        }
        return out.toString()
    }
}
