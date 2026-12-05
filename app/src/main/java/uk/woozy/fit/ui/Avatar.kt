package uk.woozy.fit.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The profile picture: a small square JPEG in app-private storage. One picture is shared by Woozy Fit, HQ, the
 * desktop and the Notion DASHBOARD icon, and the newest change wins. A picture chosen here is kept with its time;
 * HQ takes it on its next refresh (provider call `avatar_get`) and passes it on. Otherwise Fit copies HQ's.
 */
object Avatar {
    private fun prefs(c: Context) = c.getSharedPreferences("avatar", Context.MODE_PRIVATE)
    /** When the picture last changed (here, or the time HQ's copy carried). */
    fun at(c: Context): Long = prefs(c).getLong("at", 0L)
    private fun setAt(c: Context, v: Long) = prefs(c).edit().putLong("at", v).apply()

    /** A picture chosen in Fit's Settings: centre-cropped to 384 px and kept as the newest. */
    fun pick(c: Context, bytes: ByteArray): Boolean = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 384) sample *= 2
        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return@runCatching false
        val side = minOf(raw.width, raw.height)
        val sq = Bitmap.createBitmap(raw, (raw.width - side) / 2, (raw.height - side) / 2, side, side)
        val out = Bitmap.createScaledBitmap(sq, 384, 384, true)
        val tmp = File(c.filesDir, "avatar.tmp")
        tmp.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        tmp.renameTo(file(c))
        setAt(c, System.currentTimeMillis())
        true
    }.getOrDefault(false)

    /** For HQ: Fit's picture as base64 when it is newer than HQ's ([hqAt]). */
    fun newerThan(c: Context, hqAt: Long): Pair<Long, String?> {
        val mine = at(c)
        if (mine <= hqAt || !file(c).exists()) return mine to null
        return mine to android.util.Base64.encodeToString(file(c).readBytes(), android.util.Base64.NO_WRAP)
    }

    private val SOURCE: Uri = Uri.parse("content://uk.woozy.hq.avatar/avatar")
    private fun file(c: Context) = File(c.filesDir, "avatar.jpg")
    private fun stampFile(c: Context) = File(c.filesDir, "avatar.stamp")
    fun stamp(c: Context): Long = file(c).takeIf { it.exists() }?.lastModified() ?: 0L

    @Volatile private var lastTry = 0L

    /**
     * Copies HQ's picture when it has a newer one. Returns true when the stored picture changed. HQ not installed,
     * no permission or no picture there: nothing happens and the stored picture (if any) stays. Tries at most once a minute.
     */
    fun syncFromHq(c: Context): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastTry < 60_000) return false
        lastTry = now
        return runCatching {
            var remoteAt = 0L
            val remote = c.contentResolver.query(SOURCE, null, null, null, null)?.use {
                if (it.moveToFirst()) { if (it.columnCount > 1) remoteAt = it.getLong(1); it.getLong(0) } else null
            } ?: return@runCatching false
            // A picture chosen here that HQ has not taken yet stays.
            if (remoteAt in 1 until at(c)) return@runCatching false
            val seen = stampFile(c).takeIf { it.exists() }?.readText()?.toLongOrNull()
            if (seen == remote && file(c).exists()) return@runCatching false
            val tmp = File(c.filesDir, "avatar.tmp")
            c.contentResolver.openInputStream(SOURCE)!!.use { input -> tmp.outputStream().use { input.copyTo(it) } }
            if (BitmapFactory.decodeFile(tmp.path) == null) { tmp.delete(); return@runCatching false }
            tmp.renameTo(file(c))
            stampFile(c).writeText(remote.toString())
            if (remoteAt > 0) setAt(c, remoteAt)
            true
        }.getOrDefault(false)
    }

    fun load(c: Context): Bitmap? = file(c).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }
}

/** The photo in a circle, or [initial] on the accent colour when there is none. */
@Composable
fun AvatarCircle(initial: String, size: Dp, modifier: Modifier = Modifier) {
    val c = HqTheme.colors
    val context = LocalContext.current
    val synced = remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        if (withContext(Dispatchers.IO) { Avatar.syncFromHq(context) }) synced.value++
    }
    val stamp = Avatar.stamp(context)
    val bitmap = remember(stamp, synced.value) { Avatar.load(context) }
    Box(modifier.size(size).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) {
        if (bitmap != null) Image(bitmap.asImageBitmap(), contentDescription = "Profile picture", contentScale = ContentScale.Crop, modifier = Modifier.size(size))
        else HqText(initial.take(1).uppercase(), (size.value * 0.4f).sp, FontWeight.Bold, c.onPrimary)
    }
}
