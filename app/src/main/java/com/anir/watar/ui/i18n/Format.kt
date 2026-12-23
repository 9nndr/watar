package com.anir.watar.ui.i18n

/**
 * Strings with a number or a name inside them. Each one is a template in [Tables] with a {name}
 * placeholder, so word order can change between languages instead of being glued together.
 */
private fun fill(template: String, vararg args: Pair<String, Any?>): String {
    var out = t(template)
    for ((key, value) in args) out = out.replace("{$key}", value.toString())
    return out
}

fun fmtSongs(n: Int) = fill("{n} أغنية", "n" to n)
fun fmtTracks(n: Int) = fill("{n} مقطع", "n" to n)
fun fmtFavorites(n: Int) = fill("{n} أغنية في المفضلة", "n" to n)
fun fmtMinutes(n: Long) = fill("{n} دقيقة", "n" to n)
fun fmtMix(name: String) = fill("ميكس {name}", "name" to name)
fun fmtPodcast(query: String) = fill("بودكاست {q}", "q" to query)
fun fmtFollowers(n: String) = fill("{n} متابع على يوتيوب", "n" to n)
fun fmtPlaylistCount(n: Int) = fill("{n} قائمة", "n" to n)
fun fmtNearestBelow(kbps: Int) = fill("المتاح لهذا المقطع حتى {k} kbps، شغّلنا الأقرب", "k" to kbps)
fun fmtNearestAbove(kbps: Int) = fill("المتاح لهذا المقطع يبدأ من {k} kbps، شغّلنا الأقرب", "k" to kbps)
fun fmtGain(value: Int) = fill("رفع {v}%", "v" to value)
fun fmtPlayError(code: Int) = fill("تعذر تشغيل هذا المقطع (خطأ {code})", "code" to code)
fun fmtPicked(n: Int) = fill("اخترت لك {n} مقطع", "n" to n)
fun fmtSet(n: Int) = fill("شغّلنا مجموعة من {n} مقطع", "n" to n)
fun fmtUsedMb(mb: Long) = fill("محتل {mb} م.ب", "mb" to mb)
fun fmtCacheLimit(mb: Int) = fill("{mb} م.ب", "mb" to mb)
fun fmtLyricsFrom(source: String) = fill("الكلمات من {src}", "src" to source)
fun fmtSleepTimer(label: String) = fill("مؤقت النوم: {label}", "label" to label)
fun fmtSongsWithDuration(n: Int, duration: String) = fill("{n} أغنية · {dur}", "n" to n, "dur" to duration)
fun fmtMoveTo(name: String) = fill("انقل إلى: {name}", "name" to name)
fun fmtStorage(downloadsMb: Long, cacheMb: Long) =
    fill("التنزيلات {dl} م.ب · الكاش {cache} م.ب", "dl" to downloadsMb, "cache" to cacheMb)
fun fmtUsage(cacheMb: Long, downloadsMb: Long) =
    fill("المستخدم الآن {cache} م.ب من الكاش، و{dl} م.ب تنزيلات.", "cache" to cacheMb, "dl" to downloadsMb)
fun fmtUpdate(version: String) = fill("تحديث {v}", "v" to version)
fun fmtDownloading(percent: Int) = fill("جارٍ التنزيل {p}%", "p" to percent)
fun fmtFoundNoMatch(n: Int) = fill("لقينا {n} أغنية بس مفيش مقابل ليها على يوتيوب", "n" to n)
fun fmtMatched(a: Int, b: Int) = fill("{a} من {b} لها مقابل", "a" to a, "b" to b)
fun fmtSongsWithOwner(n: Int, owner: String) = fill("{n} أغنية · {owner}", "n" to n, "owner" to owner)
