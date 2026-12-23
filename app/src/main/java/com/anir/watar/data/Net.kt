package com.anir.watar.data

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.downloader.Request as NpRequest
import java.util.concurrent.TimeUnit

/** Shared HTTP stack and the bridge NewPipeExtractor needs. */
object Net {

    const val UA = "Mozilla/5.0 (Linux; Android 11; Infinix X659B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    private var started = false

    fun init() {
        if (started) return
        started = true
        NewPipe.init(DownloaderBridge())
        // YouTube refuses stream URLs without a playback attestation token; the extractor
        // appends &pot=<token> to stream URLs when a provider is registered.
        runCatching {
            org.schabi.newpipe.extractor.services.youtube.YoutubeStreamExtractor
                .setPoTokenProvider(com.anir.watar.player.potoken.PoTokenProviderImpl)
        }.onFailure { android.util.Log.e("Watar", "poToken provider not registered", it) }
    }

    private class DownloaderBridge : Downloader() {
        override fun execute(request: NpRequest): Response {
            val method = request.httpMethod()
            val data = request.dataToSend()
            val body = when {
                data != null -> data.toRequestBody()
                method == "POST" || method == "PUT" -> ByteArray(0).toRequestBody()
                else -> null
            }
            val builder = Request.Builder()
                .url(request.url())
                .method(method, body)
                .header("User-Agent", UA)
            for ((name, values) in request.headers()) {
                builder.removeHeader(name)
                values.forEach { builder.addHeader(name, it) }
            }
            client.newCall(builder.build()).execute().use { response ->
                if (response.code == 429) throw ReCaptchaException("rate limited", request.url())
                val text = response.body.string()
                return Response(
                    response.code,
                    response.message,
                    response.headers.toMultimap(),
                    text,
                    response.request.url.toString(),
                )
            }
        }
    }
}
