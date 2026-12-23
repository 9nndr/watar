package com.anir.watar.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

/** Offline copies of tracks, kept inside the app so they survive a reboot. */
object Downloads {

    private lateinit var dir: File
    val progress = MutableStateFlow<Map<String, Int>>(emptyMap())
    val busy = MutableStateFlow<Set<String>>(emptySet())

    fun init(context: Context) {
        dir = File(context.applicationContext.filesDir, "audio")
        if (!dir.exists()) dir.mkdirs()
    }

    fun file(track: Track): File? {
        val entry = Library.download(track.key) ?: return null
        val file = File(entry.path)
        return if (file.exists() && file.length() > 40_000) file else null
    }

    fun isDownloaded(track: Track): Boolean = file(track) != null

    fun totalBytes(): Long = Library.downloads.value.sumOf { it.bytes }

    suspend fun start(track: Track): DownloadEntry? = withContext(Dispatchers.IO) {
        if (busy.value.contains(track.key)) return@withContext null
        busy.value = busy.value + track.key
        progress.value = progress.value + (track.key to 0)
        try {
            val source = Music.downloadUrl(track, Prefs.qualityKbps) ?: return@withContext null
            val (url, mime) = source
            val ext = when {
                mime.contains("webm") -> "webm"
                mime.contains("mp4") -> "m4a"
                mime.contains("mpeg") -> "mp3"
                else -> "m4a"
            }
            val target = File(dir, "${track.id}.$ext")
            val request = Request.Builder().url(url).header("User-Agent", Net.UA).build()
            Net.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val total = response.body.contentLength()
                var read = 0L
                response.body.byteStream().use { input ->
                    FileOutputStream(target).use { output ->
                        val buffer = ByteArray(128 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            read += count
                            if (total > 0) {
                                val percent = ((read * 100) / total).toInt().coerceIn(0, 100)
                                progress.value = progress.value + (track.key to percent)
                            }
                        }
                    }
                }
            }
            if (!target.exists() || target.length() < 40_000) {
                target.delete()
                return@withContext null
            }
            val entry = DownloadEntry(track, target.absolutePath, target.length(), System.currentTimeMillis())
            Library.putDownload(entry)
            entry
        } finally {
            busy.value = busy.value - track.key
            progress.value = progress.value - track.key
        }
    }

    fun delete(track: Track) {
        Library.download(track.key)?.let { entry -> runCatching { File(entry.path).delete() } }
        Library.removeDownload(track.key)
    }

    fun clearAll() {
        Library.downloads.value.forEach { entry -> runCatching { File(entry.path).delete() } }
        Library.downloads.value.forEach { Library.removeDownload(it.track.key) }
    }

    fun cacheBytes(): Long {
        val cacheDir = File(dir.parentFile, "cache")
        return if (cacheDir.exists()) cacheDir.walkBottomUp().filter { it.isFile }.sumOf { it.length() } else 0L
    }

    fun clearCache() {
        val cacheDir = File(dir.parentFile, "cache")
        if (cacheDir.exists()) cacheDir.walkBottomUp().filter { it.isFile }.forEach { it.delete() }
    }
}
