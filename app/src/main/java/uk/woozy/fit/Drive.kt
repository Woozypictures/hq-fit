package uk.woozy.fit

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Tasks
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Google Drive sign-in for the nightly backup. Woozy Fit asks Google for a short-lived access token each time it needs
 * one, so no password, refresh token or key is stored in the app.
 */
object DriveAuth {
    const val SCOPE = "https://www.googleapis.com/auth/drive"
    /** Set by MainActivity: starts Google's consent screen. */
    var launch: ((IntentSender) -> Unit)? = null
    private var onDone: ((Boolean, String) -> Unit)? = null
    private var cached: String? = null
    private var cachedAt = 0L

    private fun prefs(c: Context) = c.getSharedPreferences("backup", Context.MODE_PRIVATE)
    private fun req() = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(SCOPE))).build()

    fun enabled(c: Context): Boolean = prefs(c).getBoolean("drive_on", false)

    /** A token when consent was already given, else null. Blocks, so call it off the main thread. */
    fun token(c: Context): String? {
        cached?.let { if (System.currentTimeMillis() - cachedAt < 45 * 60_000L) return it }
        val r = try { Tasks.await(Identity.getAuthorizationClient(c).authorize(req()), 20, TimeUnit.SECONDS) } catch (e: Exception) { throw IOException("Google sign-in: " + (e.cause?.message ?: e.message ?: "failed")) }
        if (r.hasResolution()) return null
        return r.accessToken?.also { cached = it; cachedAt = System.currentTimeMillis() }
    }

    fun signIn(c: Context, done: (Boolean, String) -> Unit) {
        Identity.getAuthorizationClient(c).authorize(req())
            .addOnSuccessListener { r ->
                if (r.hasResolution()) {
                    val sender = r.pendingIntent?.intentSender
                    val l = launch
                    if (sender == null || l == null) { done(false, "Couldn't open Google's sign-in"); return@addOnSuccessListener }
                    onDone = done
                    l(sender)
                } else {
                    cached = r.accessToken; cachedAt = System.currentTimeMillis()
                    prefs(c).edit().putBoolean("drive_on", true).apply()
                    done(true, "")
                }
            }
            .addOnFailureListener { done(false, it.message ?: "Sign-in failed") }
    }

    /** The result of Google's consent screen (called from MainActivity). */
    fun finish(c: Context, data: Intent?) {
        val cb = onDone; onDone = null
        try {
            val r = Identity.getAuthorizationClient(c).getAuthorizationResultFromIntent(data)
            cached = r.accessToken; cachedAt = System.currentTimeMillis()
            prefs(c).edit().putBoolean("drive_on", true).apply()
            cb?.invoke(true, "")
        } catch (e: Exception) { cb?.invoke(false, e.message ?: "Sign-in was cancelled") }
    }

    fun signOut(c: Context) { cached = null; prefs(c).edit().putBoolean("drive_on", false).apply() }
}

/** Uploads the encrypted backup to HQ / Fit Backups in My Drive (the folder HQ already uses), keeping the newest few. */
internal object DriveBackup {
    private const val API = "https://www.googleapis.com/drive/v3"
    private const val UP = "https://www.googleapis.com/upload/drive/v3"
    private const val KEEP = 14

    private fun q(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun esc(s: String) = s.replace("\\", "\\\\").replace("'", "\\'")

    private fun fail(code: Int, txt: String): Nothing = throw IOException(when (code) {
        401 -> "Drive sign-in expired. Sign in again."
        403 -> if (txt.contains("has not been used") || txt.contains("is disabled")) "Drive API is switched off in the Google project." else "Drive refused access (403)."
        else -> "Drive error $code"
    })

    private fun call(token: String, method: String, url: String, body: ByteArray? = null): String {
        val c = URL(url).openConnection() as HttpURLConnection
        if (method == "PATCH") { c.requestMethod = "POST"; c.setRequestProperty("X-HTTP-Method-Override", "PATCH") } else c.requestMethod = method
        c.connectTimeout = 15000; c.readTimeout = 30000
        c.setRequestProperty("Authorization", "Bearer $token")
        if (body != null) { c.doOutput = true; c.setRequestProperty("Content-Type", "application/json; charset=UTF-8"); c.outputStream.use { it.write(body) } }
        val code = c.responseCode
        val txt = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
        if (code !in 200..299) fail(code, txt)
        return txt
    }

    private fun findFolder(token: String, name: String, parent: String): String? {
        val query = "name='${esc(name)}' and mimeType='application/vnd.google-apps.folder' and '$parent' in parents and trashed=false"
        val r = JSONObject(call(token, "GET", "$API/files?q=${q(query)}&orderBy=createdTime&pageSize=5&fields=files(id)"))
        return r.optJSONArray("files")?.takeIf { it.length() > 0 }?.getJSONObject(0)?.getString("id")
    }

    private fun folder(token: String, name: String, parent: String): String = findFolder(token, name, parent) ?: run {
        val meta = JSONObject().put("name", name).put("mimeType", "application/vnd.google-apps.folder").put("parents", JSONArray().put(parent))
        JSONObject(call(token, "POST", "$API/files?fields=id", meta.toString().toByteArray())).getString("id")
    }

    /** Uploads [file] as [name]; returns how many older backups were tidied away. */
    fun upload(token: String, file: File, name: String): Int {
        val hq = folder(token, "HQ", "root")
        val dir = folder(token, "Fit Backups", hq)
        val len = file.length()
        val meta = JSONObject().put("name", name).put("parents", JSONArray().put(dir)).put("mimeType", "application/octet-stream")
        val start = URL("$UP/files?uploadType=resumable&fields=id").openConnection() as HttpURLConnection
        start.requestMethod = "POST"; start.connectTimeout = 15000; start.readTimeout = 30000; start.doOutput = true
        start.setRequestProperty("Authorization", "Bearer $token")
        start.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        start.setRequestProperty("X-Upload-Content-Type", "application/octet-stream")
        start.setRequestProperty("X-Upload-Content-Length", len.toString())
        start.outputStream.use { it.write(meta.toString().toByteArray()) }
        if (start.responseCode !in 200..299) fail(start.responseCode, start.errorStream?.bufferedReader()?.use { it.readText() } ?: "")
        val where = start.getHeaderField("Location") ?: throw IOException("Drive gave no upload address")
        val put = URL(where).openConnection() as HttpURLConnection
        put.requestMethod = "PUT"; put.doOutput = true; put.connectTimeout = 15000; put.readTimeout = 120000
        put.setFixedLengthStreamingMode(len)
        put.setRequestProperty("Content-Type", "application/octet-stream")
        file.inputStream().use { i -> put.outputStream.use { o -> i.copyTo(o) } }
        if (put.responseCode !in 200..299) fail(put.responseCode, put.errorStream?.bufferedReader()?.use { it.readText() } ?: "")
        // Keep the newest few; older ones go to Drive's bin (30 days) rather than being deleted outright.
        val list = JSONObject(call(token, "GET", "$API/files?q=${q("'$dir' in parents and trashed=false")}&orderBy=createdTime%20desc&pageSize=100&fields=files(id,name)"))
        val a = list.optJSONArray("files") ?: return 0
        var n = 0
        for (i in KEEP until a.length()) {
            val f = a.getJSONObject(i)
            if (!f.optString("name").endsWith(".hqfitbak")) continue
            call(token, "PATCH", "$API/files/${f.getString("id")}", JSONObject().put("trashed", true).toString().toByteArray()); n++
        }
        return n
    }
}
