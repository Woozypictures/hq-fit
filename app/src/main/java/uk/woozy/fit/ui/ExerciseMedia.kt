package uk.woozy.fit.ui

import androidx.compose.ui.Alignment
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

/** A small square still, or nothing when the exercise has no picture. */
@Composable
fun ExerciseThumb(name: String, size: Dp = 48.dp, modifier: Modifier = Modifier) {
    val id = rememberImageId(name) ?: return
    val c = HqTheme.colors
    AsyncImage(
        model = ExerciseMedia.urls(id)[0],
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.size(size).clip(RoundedCornerShape(12.dp)).background(c.track),
    )
}

/** The start-position still across the top of an exercise page; tap for both pictures and the steps. */
@Composable
fun ExerciseHero(name: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val id = rememberImageId(name) ?: return
    val c = HqTheme.colors
    AsyncImage(
        model = ExerciseMedia.urls(id)[0],
        contentDescription = "$name. Tap for how to do it",
        contentScale = ContentScale.Crop,
        modifier = modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(14.dp)).background(c.track)
            .tickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
    )
}

/**
 * The exercise page, all in one sheet (GymMane style): pictures, main muscle and equipment, your note, the next
 * target with its settings, how to do it as numbered steps, what it works and why, your recent history and
 * similar exercises (tap one to look at it here). Opens from a workout's picture or ⋮ menu and from the library.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailSheet(
    db: HqFitDatabase,
    name: String,
    onDismiss: () -> Unit,
    note: String? = null,
    onEditNote: (() -> Unit)? = null,
    repsMin: Int? = null,
    repsMax: Int? = null,
    /** Timed sets (cardio, stretches) have no weight target, so NEXT is left out. */
    timed: Boolean = false,
) {
    val c = HqTheme.colors
    val context = LocalContext.current
    var current by androidx.compose.runtime.saveable.rememberSaveable(name) { androidx.compose.runtime.mutableStateOf(name) }
    val isOwn = current == name
    val id = rememberImageId(current)
    val entity by produceState<uk.woozy.fit.data.db.ExerciseEntity?>(null, current) { value = db.exercises().findByName(current) }
    var settingsOpen by remember { androidx.compose.runtime.mutableStateOf(false) }
    var tick by remember { androidx.compose.runtime.mutableStateOf(0) }
    val next by produceState<uk.woozy.fit.model.Progression.Target?>(null, entity, tick) {
        val e = entity ?: return@produceState
        value = uk.woozy.fit.data.db.Coach.next(db, e.id, if (isOwn) repsMin else null, if (isOwn) repsMax else null, WorkoutPrefs.weightStep(context))
    }
    val history by produceState(emptyList<List<uk.woozy.fit.data.db.HistoryRow>>(), entity) {
        val e = entity ?: return@produceState
        value = db.sessions().exerciseHistory(e.id).groupBy { it.sessionId }.values.take(5).toList()
    }
    val similar by produceState(emptyList<uk.woozy.fit.data.db.ExerciseEntity>(), entity) {
        val e = entity ?: return@produceState
        value = if (e.muscle.isBlank()) emptyList() else db.exercises().similar(e.muscle, e.equipment, e.id, 5)
    }
    @Composable fun Label(t: String) = HqText(t, 12.sp, FontWeight.SemiBold, c.muted, letterSpacing = 0.06.em)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.card,
    ) {
        Column(
            Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!isOwn) HqText("\u2190 Back to $name", 14.sp, FontWeight.SemiBold, c.primary, Modifier.clip(RoundedCornerShape(12.dp)).tickable { current = name }.padding(vertical = 4.dp))
            HqText(current, 22.sp, FontWeight.Bold, maxLines = 3)
            // The moving line drawing when there is one (GymMane's style); the photos otherwise.
            if (ExerciseArt.has(context, current)) {
                Box(Modifier.fillMaxWidth().aspectRatio(1.3f).clip(RoundedCornerShape(20.dp)).background(c.track.copy(alpha = 0.55f))) {
                    ExerciseArtView(current, Modifier.fillMaxSize().padding(16.dp), live = true)
                }
            } else if (id != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExerciseMedia.urls(id).forEach { url ->
                        Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(c.track)) {
                            AsyncImage(model = url, contentDescription = "$current, start and end position", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(1f))
                        }
                    }
                }
            }
            val e = entity
            if (e != null && (e.muscle.isNotBlank() || e.equipment.isNotBlank())) Row(Modifier.fillMaxWidth()) {
                if (e.muscle.isNotBlank()) Column(Modifier.weight(1f)) { Label("MAIN MUSCLE"); HqText(e.muscle.replaceFirstChar { it.uppercase() }, 15.sp, FontWeight.Medium) }
                if (e.equipment.isNotBlank()) Column(Modifier.weight(1f)) { Label("EQUIPMENT"); HqText(e.equipment.replaceFirstChar { it.uppercase() }, 15.sp, FontWeight.Medium) }
            }
            if (e != null) {
                val shares = rememberShares(current, e.muscle)
                if (shares.isNotEmpty()) {
                    BodyMap(shares, c.primary, Modifier.fillMaxWidth().aspectRatio(1.6f))
                    val helpers = shares.filter { it.value < 1f }.keys.mapNotNull { uk.woozy.fit.data.Muscles.NAMES[it] }
                    if (helpers.isNotEmpty()) Column { Label("ALSO WORKS"); HqText(helpers.joinToString(", "), 15.sp, FontWeight.Medium) }
                }
            }
            if (isOwn && (onEditNote != null || !note.isNullOrBlank())) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.track.copy(alpha = 0.5f))
                        .then(if (onEditNote != null) Modifier.tickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "Edit note", onClick = onEditNote) else Modifier)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Label("YOUR NOTE")
                    HqText(note?.takeIf { it.isNotBlank() } ?: "Add a note: seat height, grip, how it felt", 15.sp, color = if (note.isNullOrBlank()) c.muted else c.ink)
                }
            }
            if (e != null && !(timed && isOwn) && !e.muscle.contains("cardio", ignoreCase = true)) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.track.copy(alpha = 0.5f))
                        .tickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "Settings for this exercise") { settingsOpen = true }
                        .padding(14.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Label("NEXT")
                        HqText(next?.let { uk.woozy.fit.model.Progression.label(it) } ?: "Log it once to get a target", 17.sp, FontWeight.Bold)
                        next?.let { HqText(it.why, 13.sp, color = c.primary) }
                    }
                    HqText("Settings", 14.sp, FontWeight.SemiBold, c.primary)
                }
            }
            val info = ExerciseInfo.of(current, e?.instructions.orEmpty(), e?.muscle.orEmpty())
            val steps = e?.instructions.orEmpty().split(Regex("\\n+|(?<=[.!?])\\s+(?=[A-Z])")).map { it.trim() }.filter { it.length > 2 }
            if (info != null || steps.size >= 2) {
                Label("HOW TO")
                if (info != null && info.what.isNotBlank() && (steps.size < 2 || info.what != e?.instructions)) HqText(info.what, 15.sp)
                if (steps.size >= 2) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    steps.forEachIndexed { i, step ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(24.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c.primary.copy(alpha = 0.14f)), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                HqText("${i + 1}", 12.sp, FontWeight.SemiBold, c.primary)
                            }
                            HqText(step, 15.sp, modifier = Modifier.weight(1f))
                        }
                    }
                }
                if (info != null && info.works.isNotBlank()) Column { Label("WORKS"); HqText(info.works, 15.sp, FontWeight.Medium) }
                if (info != null && info.why.isNotBlank()) Column { Label("WHY"); HqText(info.why, 15.sp) }
            } else if (id == null) HqText("No picture or notes for this exercise yet.", 14.sp, color = c.muted)
            // Strength curve: best estimated one-rep max per session (Epley), then the heaviest weight for each rep count.
            val all by produceState(emptyList<uk.woozy.fit.data.db.HistoryRow>(), entity) {
                val e = entity ?: return@produceState
                value = db.sessions().exerciseHistory(e.id).filter { it.weightKg > 0 && it.reps > 0 }
            }
            if (all.isNotEmpty() && !timed) {
                val zone = java.time.ZoneId.systemDefault()
                val curve = remember(all) {
                    all.groupBy { it.sessionId }.values.map { rows ->
                        val d = java.time.Instant.ofEpochMilli(rows.first().startedMs).atZone(zone).toLocalDate().toEpochDay().toDouble()
                        uk.woozy.fit.model.DayValue(d, rows.maxOf { it.weightKg * (1 + it.reps / 30.0) })
                    }.sortedBy { it.day }
                }
                Label("STRENGTH")
                Row(verticalAlignment = Alignment.Bottom) {
                    uk.woozy.fit.designsystem.RollingNumber(formatWhole(curve.last().value), 28.sp, FontWeight.Bold)
                    HqText(" kg estimated max", 14.sp, color = c.muted, modifier = Modifier.padding(bottom = 4.dp))
                }
                if (curve.size >= 2) LineChart(curve, null, "kg", Modifier.fillMaxWidth())
                // GymMane's trend: a straight line through the last 90 days of sessions, said per month.
                val recent = curve.filter { it.day >= curve.last().day - 90 }
                if (recent.size >= 3) {
                    val mx = recent.map { it.day }.average(); val my = recent.map { it.value }.average()
                    val den = recent.sumOf { (it.day - mx) * (it.day - mx) }
                    val perMonth = if (den > 0) recent.sumOf { (it.day - mx) * (it.value - my) } / den * 30 else 0.0
                    HqText(
                        when { perMonth >= 0.5 -> "Up about ${formatWhole(perMonth)} kg a month"; perMonth <= -0.5 -> "Down about ${formatWhole(-perMonth)} kg a month"; else -> "Steady over the last three months" },
                        14.sp, FontWeight.SemiBold, if (perMonth <= -0.5) c.warn else c.primary,
                    )
                }
                // A goal for this exercise: a weight to lift, by a date if you like.
                ExerciseGoalRow(current, all.maxOf { it.weightKg })
                val byReps = remember(all) { listOf(1, 3, 5, 8, 10, 12).mapNotNull { r -> all.filter { it.reps >= r }.maxOfOrNull { it.weightKg }?.let { r to it } } }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    byReps.forEach { (r, w) ->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(c.track).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            HqText(formatWhole(w), 16.sp, FontWeight.Bold)
                            HqText("$r rep${if (r == 1) "" else "s"}", 11.sp, color = c.muted)
                        }
                    }
                }
            }
            if (history.isNotEmpty()) {
                Label("HISTORY")
                val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.UK)
                history.forEach { rows ->
                    val top = rows.maxByOrNull { it.weightKg }
                    Row(Modifier.fillMaxWidth()) {
                        HqText(java.time.Instant.ofEpochMilli(rows.first().startedMs).atZone(java.time.ZoneId.systemDefault()).format(fmt), 14.sp, modifier = Modifier.weight(1f))
                        HqText("${rows.size} sets" + (top?.let { " \u00b7 ${uk.woozy.fit.model.NumberEntry.format(it.weightKg)} \u00d7 ${it.reps}" } ?: ""), 14.sp, FontWeight.Medium)
                    }
                }
            }
            if (similar.isNotEmpty()) {
                Label("SIMILAR")
                similar.forEach { s ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).tickable(role = androidx.compose.ui.semantics.Role.Button) { current = s.name }.padding(vertical = 8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        HqText(s.name, 15.sp, FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1)
                        HqText(s.equipment.replaceFirstChar { it.uppercase() }, 13.sp, color = c.muted)
                    }
                }
            }
        }
    }
    val e = entity
    if (settingsOpen && e != null) ExerciseSettingsSheet(db, e.id, e.name, if (isOwn) repsMin else null, if (isOwn) repsMax else null) { settingsOpen = false; tick++ }
}

/** Region shares for an exercise (main muscle 1, helpers 0.5), with the helpers from the bundled catalogue. */
@Composable
fun rememberShares(name: String, muscle: String): Map<String, Float> {
    val context = LocalContext.current
    val shares by produceState(uk.woozy.fit.data.Muscles.shares(muscle, emptyList()).mapValues { it.value.toFloat() }, name, muscle) {
        value = withContext(Dispatchers.IO) {
            uk.woozy.fit.data.Muscles.shares(muscle, MuscleCatalog.get(context)[name.trim().lowercase()].orEmpty()).mapValues { it.value.toFloat() }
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
fun ExerciseVisual(name: String, muscle: String, size: Dp, modifier: Modifier = Modifier) {
    val c = HqTheme.colors
    val context = LocalContext.current
    if (remember(name) { ExerciseArt.has(context, name) }) {
        Box(modifier.size(size).clip(RoundedCornerShape(14.dp)).background(c.track.copy(alpha = 0.55f))) {
            ExerciseArtView(name, Modifier.fillMaxSize().padding(6.dp))
        }
        return
    }
    val shares = rememberShares(name, muscle)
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
                    .map { androidx.core.graphics.PathParser.createPathFromPathData(it.trim()) }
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
private fun ExerciseGoalRow(name: String, bestKg: Double) {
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
