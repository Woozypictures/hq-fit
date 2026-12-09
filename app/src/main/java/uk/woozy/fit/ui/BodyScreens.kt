package uk.woozy.fit.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.data.db.Measure
import uk.woozy.fit.data.db.MeasurementEntity
import uk.woozy.fit.data.db.PhotoThumb
import uk.woozy.fit.data.db.ProgressPhotoEntity
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqChip
import uk.woozy.fit.designsystem.HqPillButton
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.PillStyle
import uk.woozy.fit.designsystem.SectionLabel
import uk.woozy.fit.designsystem.tickable
import uk.woozy.fit.model.DayValue
import uk.woozy.fit.model.NumberEntry
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.UK)
private fun dayOf(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
private fun cm(v: Double) = NumberEntry.format(Math.round(v * 10.0) / 10.0)

/** On a Sunday, saving a measurement or a photo ticks the matching check-in item. */
private suspend fun tickCheckIn(db: HqFitDatabase, item: String) {
    val today = LocalDate.now()
    if (today.dayOfWeek == java.time.DayOfWeek.SUNDAY) db.checkIns().put(uk.woozy.fit.data.db.CheckInEntity(today.toString(), item, true))
}

// ------------------------------------------------------------------ measurements

/** Body measurements in centimetres: add one, see each part's trend, delete with Undo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeasurementsScreen(db: HqFitDatabase, onBack: () -> Unit) {
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    val undo = LocalUndo.current
    val all by remember(db) { db.measurements().observeAll() }.collectAsState(initial = null)
    var part by remember { mutableStateOf("waist") }
    var value by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { BackBar("Measurements", onBack) }
        val rows = all
        if (rows == null) { uk.woozy.fit.designsystem.SkeletonBlock(c.track, lines = 6); return@Column }
        val byPart = rows.groupBy { it.part }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("Add a measurement")
            HqCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Measure.PARTS.forEach { p -> HqChip(Measure.NAMES.getValue(p), part == p) { part = p } }
                    }
                    NumberField("${Measure.NAMES.getValue(part)} (cm)", value) { value = it }
                    val v = value.toDoubleOrNull()
                    HqPillButton("Save", enabled = v != null && v in 10.0..300.0, onClick = {
                        val row = MeasurementEntity(epochMs = System.currentTimeMillis(), part = part, cm = Math.round(v!! * 10.0) / 10.0)
                        scope.launch { db.measurements().add(row); tickCheckIn(db, "metrics") }
                        value = ""
                    })
                }
            }

            SectionLabel("Latest")
            HqCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (rows.isEmpty()) HqText("Nothing measured yet. Measure in the morning, on bare skin, at the same spots each time.", 14.sp, color = c.muted)
                    Measure.PARTS.filter { byPart[it] != null }.forEach { p ->
                        val list = byPart.getValue(p)
                        val last = list.last(); val first = list.first()
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            HqText(Measure.NAMES.getValue(p), 15.sp, modifier = Modifier.weight(1f))
                            HqText("${cm(last.cm)} cm", 15.sp, FontWeight.SemiBold)
                            if (list.size > 1) {
                                val d = last.cm - first.cm
                                HqText("  " + (if (d > 0) "+" else "") + cm(d), 13.sp, FontWeight.Medium, if (d <= 0) c.ok else c.warn)
                            }
                        }
                    }
                    if (rows.isNotEmpty()) HqText("Change is since your first measurement of each.", 12.sp, color = c.muted)
                }
            }

            val mine = byPart[part].orEmpty()
            SectionLabel(Measure.NAMES.getValue(part))
            HqCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (mine.size >= 2) LineChart(mine.map { DayValue(dayOf(it.epochMs).toEpochDay().toDouble(), it.cm) }, null, "cm")
                    if (mine.isEmpty()) HqText("No ${Measure.NAMES.getValue(part).lowercase()} measurements yet.", 14.sp, color = c.muted)
                    mine.asReversed().take(12).forEach { m ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                HqText("${cm(m.cm)} cm", 15.sp, FontWeight.SemiBold)
                                HqText(dayOf(m.epochMs).format(DAY), 12.sp, color = c.muted)
                            }
                            HqPillButton("Delete", style = PillStyle.Danger, onClick = {
                                scope.launch {
                                    db.measurements().delete(m.id)
                                    undo.offer("${cm(m.cm)} cm deleted") { db.measurements().add(m.copy(id = 0)) }
                                }
                            })
                        }
                    }
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))
        }
    }
}

// ------------------------------------------------------------------ progress photos

/** Shrinks a picture to [maxSide] on its long side, turned the right way up (ImageDecoder reads the rotation). */
private fun decodeScaled(ctx: android.content.Context, uri: Uri, maxSide: Int): Bitmap {
    val src = ImageDecoder.createSource(ctx.contentResolver, uri)
    return ImageDecoder.decodeBitmap(src) { dec, info, _ ->
        val w = info.size.width; val h = info.size.height
        val s = minOf(1.0, maxSide.toDouble() / maxOf(w, h))
        dec.setTargetSize(maxOf(1, (w * s).toInt()), maxOf(1, (h * s).toInt()))
        dec.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }
}

private fun jpeg(b: Bitmap, quality: Int): ByteArray = ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()

/** Saves a photo into the encrypted database: about 1,440 px and under 900 KB, plus a small copy for lists. */
private suspend fun savePhoto(ctx: android.content.Context, db: HqFitDatabase, uri: Uri, pose: String) = withContext(Dispatchers.IO) {
    val big = decodeScaled(ctx, uri, 1440)
    var q = 85
    var full = jpeg(big, q)
    while (full.size > 900_000 && q > 50) { q -= 10; full = jpeg(big, q) }
    val s = 320.0 / maxOf(big.width, big.height)
    val small = Bitmap.createScaledBitmap(big, maxOf(1, (big.width * s).toInt()), maxOf(1, (big.height * s).toInt()), true)
    db.photos().add(ProgressPhotoEntity(epochMs = System.currentTimeMillis(), pose = pose, thumb = jpeg(small, 75), jpeg = full))
}

private fun bitmapOf(bytes: ByteArray): ImageBitmap? = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()

private val POSES = listOf("front" to "Front", "side" to "Side", "back" to "Back")

/**
 * Progress photos. Taken here or picked from the gallery, then kept only inside Woozy Fit's encrypted database:
 * not in the gallery, not in Health Connect, not sent to the desktop. They are in every Woozy Fit backup.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressPhotosScreen(db: HqFitDatabase, onBack: () -> Unit) {
    val c = HqTheme.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val undo = LocalUndo.current
    val thumbs by remember(db) { db.photos().observeThumbs() }.collectAsState(initial = null)
    var pose by remember { mutableStateOf("front") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var open by remember { mutableStateOf<PhotoThumb?>(null) }

    // The camera writes into a private cache file, which is read into the database and deleted straight away.
    val shot = remember { File(ctx.cacheDir, "photos/shot.jpg") }
    fun shotUri(): Uri { shot.parentFile?.mkdirs(); return FileProvider.getUriForFile(ctx, ctx.packageName + ".photos", shot) }
    fun store(uri: Uri, cleanup: Boolean) {
        busy = true; error = null
        scope.launch {
            runCatching { savePhoto(ctx, db, uri, pose); tickCheckIn(db, "photo"); uk.woozy.fit.TrainingReminders.markPhoto(ctx) }.onFailure { error = "That photo could not be saved." }
            if (cleanup) withContext(Dispatchers.IO) { shot.delete() }
            busy = false
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) store(Uri.fromFile(shot), true) else shot.delete() }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) store(uri, false) }
    // Woozy Fit already asks for the camera for barcodes; Android needs it granted before another app's camera can be used.
    val askCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) camera.launch(shotUri()) else error = "Camera access is off. Use From gallery, or allow the camera in Android settings."
    }
    fun takePhoto() {
        if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) camera.launch(shotUri())
        else askCamera.launch(android.Manifest.permission.CAMERA)
    }

    open?.let { t -> PhotoViewer(db, t, onClose = { open = null }, onDelete = {
        scope.launch {
            val bytes = db.photos().full(t.id)
            db.photos().delete(t.id)
            open = null
            if (bytes != null) undo.offer("Photo deleted") { db.photos().add(ProgressPhotoEntity(epochMs = t.epochMs, pose = t.pose, thumb = t.thumb, jpeg = bytes)) }
        }
    }); return }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { BackBar("Progress photos", onBack) }
        val list = thumbs
        if (list == null) { uk.woozy.fit.designsystem.SkeletonBlock(c.track, lines = 6); return@Column }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HqCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { POSES.forEach { (k, n) -> HqChip(n, pose == k) { pose = k } } }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HqPillButton(if (busy) "Saving" else "Take photo", enabled = !busy, onClick = { takePhoto() })
                        HqPillButton("From gallery", style = PillStyle.Outline, enabled = !busy, onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
                    }
                    error?.let { HqText(it, 13.sp, color = c.warn) }
                    HqText("Same light, same spot, same time of day makes the comparison fair. Photos stay inside Woozy Fit, encrypted, and are in its backups.", 12.sp, color = c.muted)
                }
            }

            val ofPose = list.filter { it.pose == pose }
            if (ofPose.size >= 2) {
                SectionLabel("First and latest")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(ofPose.last(), ofPose.first()).forEach { t ->
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FullPhoto(db, t, Modifier.fillMaxWidth().aspectRatio(0.75f).clip(RoundedCornerShape(18.dp)).background(c.track))
                            HqText(dayOf(t.epochMs).format(DAY), 12.sp, color = c.muted)
                        }
                    }
                }
            }

            SectionLabel(if (list.isEmpty()) "No photos yet" else "All photos")
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 3) {
                list.forEach { t ->
                    val img = remember(t.id) { bitmapOf(t.thumb) }
                    Column(Modifier.weight(1f)) {
                        Box(Modifier.fillMaxWidth().aspectRatio(0.75f).clip(RoundedCornerShape(14.dp)).background(c.track)
                            .tickable(onClickLabel = "Open photo") { open = t }
                            .semantics { contentDescription = "${POSES.firstOrNull { it.first == t.pose }?.second ?: t.pose} photo, ${dayOf(t.epochMs).format(DAY)}" }) {
                            img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                        }
                        HqText(dayOf(t.epochMs).format(DateTimeFormatter.ofPattern("d MMM", Locale.UK)), 11.sp, color = c.muted)
                    }
                }
                // Keep the last row's tiles the same size.
                repeat((3 - list.size % 3) % 3) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))
        }
    }
}

/** Loads the full picture for [t] off the main thread; the thumbnail shows until it is ready. */
@Composable
private fun FullPhoto(db: HqFitDatabase, t: PhotoThumb, modifier: Modifier) {
    val img by produceState(bitmapOf(t.thumb), t.id) { value = withContext(Dispatchers.IO) { db.photos().full(t.id)?.let { bitmapOf(it) } } ?: value }
    Box(modifier) { img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
}

@Composable
private fun PhotoViewer(db: HqFitDatabase, t: PhotoThumb, onClose: () -> Unit, onDelete: () -> Unit) {
    val c = HqTheme.colors
    androidx.activity.compose.BackHandler { onClose() }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.padding(vertical = 8.dp)) { BackBar(dayOf(t.epochMs).format(DAY), onClose) }
        val img by produceState(bitmapOf(t.thumb), t.id) { value = withContext(Dispatchers.IO) { db.photos().full(t.id)?.let { bitmapOf(it) } } ?: value }
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.track), contentAlignment = Alignment.Center) {
            img?.let { Image(it, (POSES.firstOrNull { p -> p.first == t.pose }?.second ?: "Progress") + " photo", Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
        }
        HqPillButton("Delete photo", style = PillStyle.Danger, onClick = onDelete)
    }
}

/** Progress tab card: latest measurements and photos, with the ways in. */
@Composable
fun BodyCard(db: HqFitDatabase, onMeasure: () -> Unit, onPhotos: () -> Unit) {
    val c = HqTheme.colors
    val rows by remember(db) { db.measurements().observeAll() }.collectAsState(initial = emptyList())
    val thumbs by remember(db) { db.photos().observeThumbs() }.collectAsState(initial = emptyList())
    SectionLabel("Body")
    HqCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val byPart = rows.groupBy { it.part }
            if (byPart.isEmpty()) HqText("No measurements yet.", 14.sp, color = c.muted)
            Measure.PARTS.filter { byPart[it] != null }.take(4).forEach { p ->
                val list = byPart.getValue(p)
                Row(Modifier.fillMaxWidth()) {
                    HqText(Measure.NAMES.getValue(p), 14.sp, modifier = Modifier.weight(1f))
                    HqText("${cm(list.last().cm)} cm", 14.sp, FontWeight.SemiBold)
                    if (list.size > 1) { val d = list.last().cm - list.first().cm; HqText("  " + (if (d > 0) "+" else "") + cm(d), 13.sp, FontWeight.Medium, if (d <= 0) c.ok else c.warn) }
                }
            }
            if (thumbs.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                thumbs.take(4).forEach { t ->
                    val img = remember(t.id) { bitmapOf(t.thumb) }
                    Box(Modifier.weight(1f).aspectRatio(0.75f).clip(RoundedCornerShape(12.dp)).background(c.track)) {
                        img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                    }
                }
                repeat(4 - minOf(4, thumbs.size)) { Box(Modifier.weight(1f)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HqPillButton("Measurements", style = PillStyle.Outline, onClick = onMeasure)
                HqPillButton("Progress photos", style = PillStyle.Outline, onClick = onPhotos)
            }
        }
    }
}
