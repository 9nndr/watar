package com.anir.watar.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/** Updates come from this app's GitHub releases, the same way Rustify's do. */
object Update {

    private const val API = "https://api.github.com/repos/9nndr/watar/releases/latest"

    data class Info(
        val version: String,
        val url: String,
        val notes: String,
        val size: Long,
    )

    suspend fun check(): Info? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder().url(API).header("User-Agent", Net.UA).build()
            Net.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val json = JSONObject(response.body.string())
                val tag = json.optString("tag_name").removePrefix("v")
                val notes = json.optString("body")
                val assets = json.optJSONArray("assets") ?: return@withContext null
                var url = ""
                var size = 0L
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    if (name.endsWith(".apk")) {
                        url = asset.optString("browser_download_url")
                        size = asset.optLong("size")
                        break
                    }
                }
                if (url.isBlank()) return@withContext null
                Info(version = tag, url = url, notes = notes, size = size)
            }
        }.getOrNull()
    }

    fun isNewer(remote: String, current: String): Boolean {
        val a = remote.split('.').mapNotNull { it.toIntOrNull() }
        val b = current.split('.').mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    suspend fun download(context: Context, info: Info, onProgress: (Int) -> Unit): File? =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder().url(info.url).header("User-Agent", Net.UA).build()
                val target = File(context.cacheDir, "update-${info.version}.apk")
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
                                if (total > 0) onProgress(((read * 100) / total).toInt())
                            }
                        }
                    }
                }
                target.takeIf { it.exists() && it.length() > 100_000 }
            }.getOrNull()
        }

    fun install(context: Context, file: File) {
        runCatching {
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
