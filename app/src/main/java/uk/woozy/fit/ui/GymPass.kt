package uk.woozy.fit.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uk.woozy.fit.designsystem.HqPillButton
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.PillStyle
import java.io.File

/** A photo of the gym membership card, kept in the app's private storage (never backed up or shared). */
object GymPassStore {
    private fun file(c: Context) = File(c.filesDir, "gym_pass.jpg")
    fun exists(c: Context) = file(c).exists()
    fun load(c: Context): Bitmap? = file(c).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }
    fun delete(c: Context) { file(c).delete() }

    /** Copies the picked picture in, scaled down to a sensible size. */
    fun save(c: Context, uri: android.net.Uri): Boolean = runCatching {
        val bytes = c.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching false
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2400) sample *= 2
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return@runCatching false
        val tmp = File(c.filesDir, "gym_pass.tmp")
        tmp.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        tmp.renameTo(file(c))
    }.getOrDefault(false)
}

/**
 * Gym pass: your membership card full size, with the screen at full brightness while it is open so the barrier's
 * scanner reads it. Add it from a photo; change or remove it below.
 */
@Composable
fun GymPassScreen(onBack: () -> Unit) {
    val c = HqTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tick by remember { mutableStateOf(0) }
    var pass by remember { mutableStateOf<Bitmap?>(null) }
    androidx.compose.runtime.LaunchedEffect(tick) { pass = withContext(Dispatchers.IO) { GymPassStore.load(context) } }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { withContext(Dispatchers.IO) { GymPassStore.save(context, uri) }; tick++ }
    }
    // Full brightness while the pass is on screen, back to normal on leaving.
    val activity = context as? android.app.Activity
    DisposableEffect(pass != null) {
        val w = activity?.window
        val before = w?.attributes?.screenBrightness
        if (pass != null && w != null) w.attributes = w.attributes.apply { screenBrightness = 1f }
        onDispose { if (w != null && before != null) w.attributes = w.attributes.apply { screenBrightness = before } }
    }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BackBar("Gym pass", onBack)
        val p = pass
        if (p != null) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Image(
                    p.asImageBitmap(), contentDescription = "Gym pass", contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(androidx.compose.ui.graphics.Color.White),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HqPillButton("Change", onClick = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, style = PillStyle.Tonal, modifier = Modifier.weight(1f))
                HqPillButton("Remove", onClick = { GymPassStore.delete(context); tick++ }, style = PillStyle.Outline, modifier = Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
                HqText("Add a photo of your membership card or the barcode from your gym's app.", 16.sp, color = c.muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                HqPillButton("Choose photo", onClick = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
            }
        }
    }
}
