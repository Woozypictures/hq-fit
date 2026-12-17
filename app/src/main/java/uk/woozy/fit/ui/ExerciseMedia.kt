package uk.woozy.fit.ui

import androidx.compose.ui.Alignment
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import uk.woozy.fit.designsystem.formatWhole
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.launch
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.tickable

/**
 * Exercise stills from free-exercise-db (Unlicense), loaded from GitHub the first time and then cached on the
 * phone by Coil. The mapping from our exercise names to its folders is assets/exercise_images.tsv
 * (tools/build_exercise_images.py). Exercises without a match simply show no picture.
 */
object ExerciseMedia {
    private const val BASE = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/"
    @Volatile private var map: Map<String, String>? = null

    fun norm(name: String): String =
        name.lowercase().replace('-', ' ').replace(Regex("[^a-z0-9 ]"), "").split(' ').filter { it.isNotEmpty() }
            .joinToString(" ") { if (it.length > 3 && it.endsWith("s") && !it.endsWith("ss")) it.dropLast(1) else it }

    fun idFor(context: Context, name: String): String? {
        val m = map ?: context.applicationContext.assets.open("exercise_images.tsv").bufferedReader().useLines { lines ->
            lines.mapNotNull { l -> l.split('\t').takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
        }.also { map = it }
        return m[norm(name)]
    }

    fun urls(id: String): List<String> = listOf("${BASE}$id/0.jpg", "${BASE}$id/1.jpg")
}

@Composable
private fun rememberImageId(name: String): String? {
    val context = LocalContext.current
    val id by produceState<String?>(null, name) { value = withContext(Dispatchers.IO) { ExerciseMedia.idFor(context, name) } }
    return id
}

/**
 * One picture type for every exercise, everywhere (17 Dec): the moving line drawing, or, where there is no drawing,
 * the body figure with the muscles it works. Photos are no longer shown, so a hero, a list row and the how-to sheet
 * always agree. A small square for lists; nothing when the exercise has neither.
 */
@Composable
fun ExerciseThumb(name: String, size: Dp = 48.dp, modifier: Modifier = Modifier) {
    ExerciseVisual(name, "", size, modifier, hideBlank = true)
}

/** Across the top of an exercise page: the drawing moving through the rep (or the muscle figure). Tap (i) for the steps. */
@Composable
fun ExerciseHero(name: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = HqTheme.colors
    val context = LocalContext.current
    val art = remember(name) { ExerciseArt.has(context, name) }
    val shares = rememberShares(name, "")
    if (!art && shares.isEmpty()) return
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(14.dp)).background(c.track.copy(alpha = 0.55f))) {
        if (art) ExerciseArtView(name, Modifier.fillMaxSize().padding(14.dp), live = true)
        else ExerciseVisual(name, "", maxHeight, Modifier.align(Alignment.Center))
        // Everfit's small (i): a little dark disc with an italic i. The picture stays quiet so a swipe never opens it.
        Box(
            Modifier.align(Alignment.BottomEnd).padding(8.dp).size(22.dp).clip(androidx.compose.foundation.shape.CircleShape)
                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f))
                .tickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "How to do $name", onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { androidx.compose.material3.Text("i", color = androidx.compose.ui.graphics.Color.White, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic) }
    }
}

/** Where the how-to sheet sends you: the exercise's history page, and the edit page for your own exercises. */
class ExerciseNav(val history: (Long) -> Unit, val edit: (Long) -> Unit)
val LocalExerciseNav = androidx.compose.runtime.staticCompositionLocalOf<ExerciseNav?> { null }

/**
 * How to do an exercise (GymMane's preview): the moving drawing, the name, what it works and the equipment in one
 * row, your note, then the steps. Records, history and the next target live on the exercise's history page, so this
 * stays short. Opens from a workout's picture or menu and from the library.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailSheet(
    db: HqFitDatabase,
    name: String,
    onDismiss: () -> Unit,
    note: String? = null,
    onEditNote: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") repsMin: Int? = null,
    @Suppress("UNUSED_PARAMETER") repsMax: Int? = null,
    @Suppress("UNUSED_PARAMETER") timed: Boolean = false,
    onHistory: ((Long) -> Unit)? = null,
) {
    val c = HqTheme.colors
    val exNav = LocalExerciseNav.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var askDelete by remember(name) { androidx.compose.runtime.mutableStateOf(false) }
    val context = LocalContext.current
    val entity by produceState<uk.woozy.fit.data.db.ExerciseEntity?>(null, name) { value = db.exercises().findByName(name) }
    @Composable fun Label(t: String) = HqText(t, 11.sp, FontWeight.SemiBold, c.muted, letterSpacing = 0.1.em, maxLines = 1)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.card,
    ) {
        Column(
            Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Everfit's header: a chevron that closes the sheet, the name centred.
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.align(Alignment.CenterStart).size(40.dp).clip(androidx.compose.foundation.shape.CircleShape)
                        .tickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "Close", onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = c.ink) }
                HqText(name, 18.sp, FontWeight.SemiBold, maxLines = 2, modifier = Modifier.padding(horizontal = 48.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
            // The moving line drawing when there is one; the muscle figure otherwise.
            if (ExerciseArt.has(context, name)) {
                Box(Modifier.fillMaxWidth().aspectRatio(1.4f).clip(RoundedCornerShape(20.dp)).background(c.track.copy(alpha = 0.55f))) {
                    ExerciseArtView(name, Modifier.fillMaxSize().padding(20.dp), live = true)
                }
            } else if (rememberShares(name, "").isNotEmpty()) {
                // No drawing: the same muscle figure as the lists, so every exercise uses the one picture type.
                Box(Modifier.fillMaxWidth().aspectRatio(1.4f).clip(RoundedCornerShape(20.dp)).background(c.track.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                    ExerciseVisual(name, "", 200.dp)
                }
            }
            val e = entity
            if (onEditNote != null || !note.isNullOrBlank()) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.track.copy(alpha = 0.5f))
                        .then(if (onEditNote != null) Modifier.tickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "Edit note", onClick = onEditNote) else Modifier)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HqText(note?.takeIf { it.isNotBlank() } ?: "Add a note", 15.sp, color = if (note.isNullOrBlank()) c.muted else c.ink, modifier = Modifier.weight(1f), maxLines = 3)
                }
            }
            val steps = e?.instructions.orEmpty().split(Regex("\\n+|(?<=[.!?])\\s+(?=[A-Z])")).map { it.trim() }.filter { it.length > 2 }
            val info = ExerciseInfo.of(name, e?.instructions.orEmpty(), e?.muscle.orEmpty())
            if (steps.size >= 2) {
                var all by remember(name) { androidx.compose.runtime.mutableStateOf(false) }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HqText("Instructions", 17.sp, FontWeight.SemiBold)
                    (if (all) steps else steps.take(4)).forEachIndexed { i, step ->
                        HqText("${i + 1}. $step", 15.sp, color = c.ink.copy(alpha = 0.85f))
                    }
                    if (steps.size > 4 && !all) HqText("Show all ${steps.size} steps", 14.sp, FontWeight.SemiBold, c.primary, Modifier.clip(RoundedCornerShape(10.dp)).tickable { all = true }.padding(vertical = 6.dp))
                }
            } else if (info != null && info.what.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HqText("Instructions", 17.sp, FontWeight.SemiBold)
                    HqText(info.what, 15.sp, color = c.ink.copy(alpha = 0.85f))
                }
            }
            if (e != null) {
                val shares = rememberShares(name, e.muscle)
                val helpers = shares.filter { it.value < 1f }.keys.mapNotNull { uk.woozy.fit.data.Muscles.NAMES[it] }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HqText("Primary focus", 17.sp, FontWeight.SemiBold)
                    if (e.muscle.isNotBlank()) Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { Label("MUSCLE GROUP"); HqText(e.muscle.replaceFirstChar { it.uppercase() }, 15.sp, FontWeight.Medium) }
                    if (helpers.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { Label("ALSO WORKS"); HqText(helpers.take(3).joinToString(", "), 15.sp, FontWeight.Medium) }
                    if (e.equipment.isNotBlank()) Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { Label("EQUIPMENT"); HqText(e.equipment.replaceFirstChar { it.uppercase() }, 15.sp, FontWeight.Medium) }
                }
            }
            // History for every exercise; Edit and Delete for the ones you made (GymMane).
            val hist = onHistory ?: exNav?.history
            if (e != null && (hist != null || (e.custom && exNav != null))) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hist != null) uk.woozy.fit.designsystem.HqPillButton("History", style = uk.woozy.fit.designsystem.PillStyle.Tonal, modifier = Modifier.weight(1f), onClick = { onDismiss(); hist(e.id) })
                    if (e.custom && exNav != null) {
                        uk.woozy.fit.designsystem.HqPillButton("Edit", style = uk.woozy.fit.designsystem.PillStyle.Tonal, modifier = Modifier.weight(1f), onClick = { onDismiss(); exNav.edit(e.id) })
                        uk.woozy.fit.designsystem.HqPillButton("Delete", style = uk.woozy.fit.designsystem.PillStyle.Danger, modifier = Modifier.weight(1f), onClick = { askDelete = true })
                    }
                }
            }
        }
    }
    val e = entity
    if (askDelete && e != null) {
        val uses by produceState<Int?>(null, e.id) { value = db.exercises().planUses(e.id) }
        val n = uses
        SheetDialog(
            onDismissRequest = { askDelete = false },
            title = if (n != null && n > 0) "It's in a workout" else "Delete ${e.name}?",
            message = when {
                n == null -> null
                n > 0 -> "Take it out of the workout${if (n == 1) "" else "s"} it is in first. Sets you have logged stay in your history either way."
                else -> "It goes from your library. Sets you have logged with it stay in your history."
            },
            confirm = if (n != null && n > 0) "OK" else "Delete",
            danger = n == 0,
            confirmEnabled = n != null,
            onConfirm = {
                askDelete = false
                if (n == 0) scope.launch { db.exercises().deleteCustom(e.id); onDismiss() }
            },
        )
    }
}

/** Region shares for an exercise (main muscle 1, helpers 0.5), with the helpers from the bundled catalogue. */
@Composable
fun rememberShares(name: String, muscle: String): Map<String, Float> {
    val context = LocalContext.current
    val shares by produceState(uk.woozy.fit.data.Muscles.shares(muscle, emptyList()).mapValues { it.value.toFloat() }, name, muscle) {
        value = withContext(Dispatchers.IO) {
            val key = name.trim().lowercase()
            val main = muscle.ifBlank { MuscleCatalog.primary(context)[key].orEmpty() }
            uk.woozy.fit.data.Muscles.shares(main, MuscleCatalog.get(context)[key].orEmpty()).mapValues { it.value.toFloat() }
        }
    }
    return shares
}

private val BACK_FIRST = setOf("upperback", "lats", "lowerback", "triceps", "glutes", "hamstrings")
private val LOWER = setOf("glutes", "quads", "hamstrings", "calves", "adductors")

/**
 * The list picture for an exercise: the half of the body it works (front or back, top or bottom), with the main
 * muscle in the accent colour and helpers lighter. Every exercise gets one, so the list looks the same all the way down.
 */
@Composable
fun ExerciseVisual(name: String, muscle: String, size: Dp, modifier: Modifier = Modifier, hideBlank: Boolean = false) {
    val c = HqTheme.colors
    val context = LocalContext.current
    if (remember(name) { ExerciseArt.has(context, name) }) {
        Box(modifier.size(size).clip(RoundedCornerShape(14.dp)).background(c.track.copy(alpha = 0.55f))) {
            ExerciseArtView(name, Modifier.fillMaxSize().padding(6.dp))
        }
        return
    }
    val shares = rememberShares(name, muscle)
    if (hideBlank && shares.isEmpty()) return
    val main = shares.entries.firstOrNull { it.value >= 1f }?.key
    val back = main in BACK_FIRST
    val lower = main in LOWER
    val skin = androidx.compose.ui.graphics.lerp(c.card, c.track, 0.35f)
    Box(modifier.size(size).clip(RoundedCornerShape(14.dp)).background(c.track.copy(alpha = 0.55f))) {
        androidx.compose.foundation.Canvas(Modifier.size(size)) {
            // Show 110 of the figure's 200 units: the top half or the bottom half, scaled to fill the tile.
            val y0 = if (lower) 92f else 4f
            val span = 108f
            val u = this.size.height / span
            val ox = (this.size.width - 100f * u) / 2f
            val fig = if (back) BodyShapes.back else BodyShapes.front
            val line = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.7f)
            translate(ox, -y0 * u) {
                scale(u, u, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                    BodyShapes.skin.forEach { drawPath(it, skin) }
                    fig.forEach { (region, paths) ->
                        val v = shares[region] ?: 0f
                        val col = if (v <= 0f) c.track else androidx.compose.ui.graphics.lerp(c.track, c.primary, if (v >= 1f) 1f else 0.45f)
                        paths.forEach { drawPath(it, col); drawPath(it, c.card, style = line) }
                    }
                }
            }
        }
    }
}


/**
 * Exercise line drawings: Workout Guide by Bryl Lim and Everkinetic, CC BY-SA 4.0, as packaged by GymMane (InlitX).
 * One text file per drawing in assets/art, one SVG path per line (one per pose); exercise_art.tsv maps names to files.
 */
object ExerciseArt {
    private var map: Map<String, String>? = null
    private val cache = android.util.LruCache<String, List<android.graphics.Path>>(60)

    private fun map(context: android.content.Context): Map<String, String> = map ?: runCatching {
        context.assets.open("exercise_art.tsv").bufferedReader().readLines().mapNotNull { l ->
            val p = l.split('\t'); if (p.size == 2) p[0] to p[1] else null
        }.toMap()
    }.getOrDefault(emptyMap()).also { map = it }

    fun slug(context: android.content.Context, name: String): String? = map(context)[name.trim().lowercase()]
    fun has(context: android.content.Context, name: String) = slug(context, name) != null

    suspend fun frames(context: android.content.Context, slug: String): List<android.graphics.Path> {
        cache.get(slug)?.let { return it }
        val paths = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("art/$slug.txt").bufferedReader().readLines().filter { it.isNotBlank() }
                    .map { androidx.core.graphics.PathParser.createPathFromPathData(it.trim()).apply { fillType = android.graphics.Path.FillType.EVEN_ODD } }
            }.getOrDefault(emptyList())
        }
        if (paths.isNotEmpty()) cache.put(slug, paths)
        return paths
    }
}

/** Draws an exercise's line drawing, fitted to the space. [live] cross-fades between the poses, like a slow rep. */
@Composable
fun ExerciseArtView(name: String, modifier: Modifier = Modifier, live: Boolean = false, tint: androidx.compose.ui.graphics.Color = HqTheme.colors.ink) {
    val context = LocalContext.current
    val slug = remember(name) { ExerciseArt.slug(context, name) } ?: return
    val frames by produceState(emptyList<androidx.compose.ui.graphics.Path>(), slug) {
        value = ExerciseArt.frames(context, slug).map { it.asComposePath() }
    }
    if (frames.isEmpty()) { Box(modifier); return }
    val bounds = remember(frames) { frames.map { it.getBounds() }.reduce { a, b -> a.union(b) } }
    val phase = if (live && frames.size > 1) {
        val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "art")
        inf.animateFloat(0f, frames.size.toFloat(), androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1560 * frames.size / 2, easing = androidx.compose.animation.core.LinearEasing)), label = "pose").value
    } else 0f
    androidx.compose.foundation.Canvas(modifier) {
        val sc = minOf(size.width / bounds.width, size.height / bounds.height)
        translate(size.width / 2 - bounds.center.x * sc, size.height / 2 - bounds.center.y * sc) {
            scale(sc, sc, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                val n = frames.size
                val from = phase.toInt() % n
                val to = (from + 1) % n
                // Hold each pose, then blend quickly to the next.
                val f = phase - phase.toInt()
                val blend = ((f - 0.55f) / 0.45f).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
                drawPath(frames[from], tint.copy(alpha = tint.alpha * (1f - blend)))
                if (blend > 0f) drawPath(frames[to], tint.copy(alpha = tint.alpha * blend))
            }
        }
    }
}

private fun androidx.compose.ui.geometry.Rect.union(o: androidx.compose.ui.geometry.Rect) =
    androidx.compose.ui.geometry.Rect(minOf(left, o.left), minOf(top, o.top), maxOf(right, o.right), maxOf(bottom, o.bottom))


/** Goals per exercise (GymMane's "Set a goal"): a target weight and an optional date, kept on the phone. */
object ExerciseGoals {
    private fun p(c: android.content.Context) = c.getSharedPreferences("exercise_goals", android.content.Context.MODE_PRIVATE)
    fun get(c: android.content.Context, name: String): Pair<Double, java.time.LocalDate?>? =
        p(c).getString(name.lowercase(), null)?.split('|')?.let { v -> v[0].toDoubleOrNull()?.let { it to v.getOrNull(1)?.takeIf { d -> d.isNotBlank() }?.let(java.time.LocalDate::parse) } }
    fun set(c: android.content.Context, name: String, kg: Double?, by: java.time.LocalDate?) {
        if (kg == null) p(c).edit().remove(name.lowercase()).apply() else p(c).edit().putString(name.lowercase(), "$kg|${by ?: ""}").apply()
    }
}

@Composable
internal fun ExerciseGoalRow(name: String, bestKg: Double) {
    val c = HqTheme.colors
    val context = LocalContext.current
    var goal by remember(name) { androidx.compose.runtime.mutableStateOf(ExerciseGoals.get(context, name)) }
    var editing by remember { androidx.compose.runtime.mutableStateOf(false) }
    val g = goal
    if (g == null) {
        uk.woozy.fit.designsystem.HqPillButton("Set a goal", onClick = { editing = true }, style = uk.woozy.fit.designsystem.PillStyle.Tonal)
    } else {
        val left = g.first - bestKg
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.track.copy(alpha = 0.6f)).tickable(onClickLabel = "Change goal") { editing = true }.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HqText("Goal ${formatWhole(g.first)} kg", 15.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                HqText(
                    if (left <= 0) "Goal reached" else "${formatWhole(left)} kg to go" + (g.second?.let { d ->
                        val days = java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.now(), d)
                        if (days >= 0) " \u00b7 $days day${if (days == 1L) "" else "s"} left" else " \u00b7 past the date"
                    } ?: ""), 13.sp, color = if (left <= 0) c.ok else c.muted,
                )
            }
            uk.woozy.fit.designsystem.HqProgressBar((bestKg / g.first).toFloat().coerceIn(0f, 1f), if (left <= 0) c.ok else c.primary)
        }
    }
    if (editing) {
        var kg by remember { androidx.compose.runtime.mutableStateOf(g?.first?.let { formatWhole(it) } ?: formatWhole(bestKg + 5)) }
        var weeks by remember { androidx.compose.runtime.mutableStateOf(g?.second?.let { java.time.temporal.ChronoUnit.WEEKS.between(java.time.LocalDate.now(), it).toInt().coerceAtLeast(0) } ?: 0) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { editing = false },
            containerColor = c.card,
            title = { HqText("Goal for $name", 18.sp, FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    androidx.compose.material3.OutlinedTextField(kg, { kg = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { HqText("Weight (kg)", 13.sp) }, singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal))
                    HqText("By", 13.sp, color = c.muted)
                    val opts = listOf(0, 4, 8, 12)
                    uk.woozy.fit.designsystem.SegmentedChoice(listOf("No date", "4 weeks", "8 weeks", "12 weeks"), opts.indexOf(weeks).coerceAtLeast(0), onSelect = { weeks = opts[it] })
                }
            },
            confirmButton = {
                uk.woozy.fit.designsystem.HqPillButton("Save", onClick = {
                    val v = kg.toDoubleOrNull()
                    val by = if (weeks > 0) java.time.LocalDate.now().plusWeeks(weeks.toLong()) else null
                    ExerciseGoals.set(context, name, v, by); goal = ExerciseGoals.get(context, name); editing = false
                })
            },
            dismissButton = {
                if (g != null) uk.woozy.fit.designsystem.HqPillButton("Remove", onClick = { ExerciseGoals.set(context, name, null, null); goal = null; editing = false }, style = uk.woozy.fit.designsystem.PillStyle.Outline)
            },
        )
    }
}
