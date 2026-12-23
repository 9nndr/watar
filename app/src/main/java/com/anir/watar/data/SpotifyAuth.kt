package com.anir.watar.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.anir.watar.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64

/**
 * Spotify sign-in for a public client: authorization code with PKCE, no secret in the app.
 * Tokens live in this app's private storage and are wiped on sign-out.
 */
object SpotifyAuth {

    private const val AUTHORIZE = "https://accounts.spotify.com/authorize"
    private const val TOKEN = "https://accounts.spotify.com/api/token"
    const val REDIRECT = "watar://callback"
    private const val SCOPES = "user-library-read user-read-recently-played user-follow-read user-read-private " +
        "playlist-read-private playlist-read-collaborative"

    data class Session(
        val access: String,
        val refresh: String,
        val expiresAt: Long,
        val account: String = "",
    )

    val session = MutableStateFlow<Session?>(null)

    private lateinit var store: android.content.SharedPreferences

    fun init(context: Context) {
        if (::store.isInitialized) return
        store = context.applicationContext.getSharedPreferences("spotify", Context.MODE_PRIVATE)
        val access = store.getString("access", "").orEmpty()
        val refresh = store.getString("refresh", "").orEmpty()
        val expires = store.getLong("expires", 0L)
        val account = store.getString("account", "").orEmpty()
        if (access.isNotBlank() && refresh.isNotBlank()) {
            session.value = Session(access, refresh, expires, account)
        }
    }

    fun clientId(): String = BuildConfig.SPOTIFY_CLIENT_ID

    fun isConfigured(): Boolean = clientId().isNotBlank()

    fun isSignedIn(): Boolean = session.value != null

    /** Opens Spotify's consent page in the browser. */
    fun begin(context: Context): Boolean {
        if (!isConfigured()) return false
        val verifier = randomString(64)
        val challenge = base64Url(sha256(verifier.toByteArray(Charsets.US_ASCII)))
        val stateValue = randomString(16)
        store.edit().putString("verifier", verifier).putString("state", stateValue).apply()
        val url = Uri.parse(AUTHORIZE).buildUpon()
            .appendQueryParameter("client_id", clientId())
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", REDIRECT)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("state", stateValue)
            .appendQueryParameter("scope", SCOPES)
            .build()
        android.util.Log.i(
            "WatarSpotify",
            "authorize host=" + url.host + " path=" + url.path + " client_id=" + clientId() +
                " redirect=" + url.getQueryParameter("redirect_uri") +
                " method=" + url.getQueryParameter("code_challenge_method") +
                " challenge_len=" + (url.getQueryParameter("code_challenge")?.length ?: 0),
        )
        val intent = Intent(Intent.ACTION_VIEW, url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    /** Handles watar://callback from the browser. Returns true when a session was established. */
    suspend fun complete(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        if (uri.scheme != "watar") return@withContext false
        val error = uri.getQueryParameter("error")
        if (error != null) return@withContext false
        val code = uri.getQueryParameter("code") ?: return@withContext false
        val expected = store.getString("state", "").orEmpty()
        val got = uri.getQueryParameter("state").orEmpty()
        if (expected.isNotBlank() && got.isNotBlank() && expected != got) return@withContext false
        val verifier = store.getString("verifier", "").orEmpty()
        if (verifier.isBlank()) return@withContext false

        val body = FormBody.Builder()
            .add("grant_type", "authorization_code")
            .add("code", code)
            .add("redirect_uri", REDIRECT)
            .add("client_id", clientId())
            .add("code_verifier", verifier)
            .build()
        val request = Request.Builder().url(TOKEN).post(body).build()
        runCatching {
            Net.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext false
                val json = JSONObject(response.body.string())
                val access = json.optString("access_token")
                val refresh = json.optString("refresh_token")
                val expires = System.currentTimeMillis() + json.optLong("expires_in", 3600) * 1000
                if (access.isBlank() || refresh.isBlank()) return@withContext false
                save(Session(access, refresh, expires, ""))
                true
            }
        }.getOrDefault(false)
    }

    fun save(value: Session) {
        session.value = value
        store.edit()
            .putString("access", value.access)
            .putString("refresh", value.refresh)
            .putLong("expires", value.expiresAt)
            .putString("account", value.account)
            .apply()
    }

    /** A usable access token, refreshed when it is about to expire. */
    suspend fun token(): String? = withContext(Dispatchers.IO) {
        val current = session.value ?: return@withContext null
        if (current.expiresAt > System.currentTimeMillis() + 60_000) return@withContext current.access
        val body = FormBody.Builder()
            .add("grant_type", "refresh_token")
            .add("refresh_token", current.refresh)
            .add("client_id", clientId())
            .build()
        val request = Request.Builder().url(TOKEN).post(body).build()
        runCatching {
            Net.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val json = JSONObject(response.body.string())
                val access = json.optString("access_token")
                if (access.isBlank()) return@withContext null
                val refresh = json.optString("refresh_token").ifBlank { current.refresh }
                val expires = System.currentTimeMillis() + json.optLong("expires_in", 3600) * 1000
                val next = current.copy(access = access, refresh = refresh, expiresAt = expires)
                save(next)
                next.access
            }
        }.getOrNull()
    }

    fun setAccount(name: String) {
        val current = session.value ?: return
        save(current.copy(account = name))
    }

    fun signOut() {
        session.value = null
        if (::store.isInitialized) store.edit().clear().apply()
    }

    private fun randomString(length: Int): String {
        val bytes = ByteArray(length)
        SecureRandom().nextBytes(bytes)
        val alphabet = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-._~"
        return buildString { bytes.forEach { b -> append(alphabet[(b.toInt() and 0x7f) % alphabet.length]) } }
    }

    private fun sha256(input: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(input)

    private fun base64Url(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
}
