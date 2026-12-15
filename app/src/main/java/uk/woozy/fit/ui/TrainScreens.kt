package uk.woozy.fit.ui

import androidx.compose.animation.core.animateFloat
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import uk.woozy.fit.designsystem.formatWhole
import uk.woozy.fit.designsystem.GradientCard
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import uk.woozy.fit.designsystem.LocalGlassInset
import androidx.compose.foundation.background
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.ui.unit.em
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import uk.woozy.fit.data.db.ExerciseEntity
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.data.db.ScheduledWorkoutEntity
import uk.woozy.fit.data.db.TemplateItemRow
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqPillButton
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.PillStyle
import uk.woozy.fit.designsystem.SectionLabel
import uk.woozy.fit.designsystem.SpacedTitle
import uk.woozy.fit.model.Section
import uk.woozy.fit.model.formatDuration
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import uk.woozy.fit.designsystem.tickable

private val dayLine = DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK)

private fun ScheduledWorkoutEntity.localDate(): LocalDate = LocalDate.parse(date)

/** Train: kept short. The week card opens the full Training calendar; everything else is one tidy list. */
/** A finished workout for Train's Recent list. */
data class RecentWorkout(val id: Long, val name: String, val startedMs: Long, val minutes: Int, val kg: Double)

/**
 * Train, the gym hub: the week strip, what is up next with Start, the four places you go (programmes, library,
 * records, history) as big tiles, and the last few workouts. Short labels, no sub-lines.
 */
@Composable
fun TrainScreen(
    db: HqFitDatabase,
    calendar: List<ScheduledWorkoutEntity>,
    doneDates: Set<String> = emptySet(),
    onOpen: (Long) -> Unit,
    onLibrary: () -> Unit,
    onRecords: () -> Unit,
    onNewWorkout: () -> Unit = {},
    onNewExercise: () -> Unit = {},
    onPast: () -> Unit = {},
    onProgrammes: () -> Unit = {},
    onTraining: () -> Unit = {},
    recent: List<RecentWorkout> = emptyList(),
    onSession: (Long) -> Unit = {},
    onTools: () -> Unit = {},
    onJournal: () -> Unit = {},
) {
    val c = HqTheme.colors
    val today = rememberToday()
    val monday = remember(today) { today.with(DayOfWeek.MONDAY) }
    val byDate = calendar.groupBy { it.date }
    val next = calendar.filter { it.localDate() >= today && it.status == "planned" && it.date !in doneDates }.minByOrNull { it.date }
    val tabScroll = rememberKeptScroll()

    Box(Modifier.fillMaxSize()) {
    // Train: the workout card, the places you go as tiles, then the training cards (volume, muscles, sleep and
    // energy) that used to crowd Profile. The week strip now lives on Home.
    ProgressScreen(
        db = db, onRecords = onRecords, onScale = {}, onPast = onPast, onLibrary = onLibrary,
        scroll = tabScroll, page = "train", defaults = listOf("training", "muscles", "readiness"),
        header = {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ScreenTitle("Train")
        // Up next: the next planned workout, one tap to open it.
        if (next != null) {
            val d = next.localDate()
            val whenTxt = if (d == today) "Today" else if (d == today.plusDays(1)) "Tomorrow" else d.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK))
            val deload = WorkoutPrefs.deloadNow(androidx.compose.ui.platform.LocalContext.current)
            FocusCard(
                eyebrow = "Up next \u00b7 $whenTxt" + if (deload) " \u00b7 Deload week" else "",
                title = next.templateName, caption = null,
                button = "View workout",
                onClick = { onOpen(next.id) },
                modifier = Modifier.fillMaxWidth().riseIn("train:next", 0).scrollAway(),
            )
        }
        // The places you go, as big tiles.
        val tiles = listOf(
            Triple(Icons.Rounded.CalendarMonth, "Programmes", onProgrammes),
            Triple(Icons.Rounded.MenuBook, "Exercises", onLibrary),
            Triple(Icons.Rounded.Star, "Records", onRecords),
            Triple(Icons.Rounded.History, "History", onPast),
            Triple(Icons.Rounded.Calculate, "Tools", onTools),
            Triple(Icons.Rounded.EditNote, "Journal", onJournal),
        )
        tiles.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (icon, label, go) ->
                    HqCard(Modifier.weight(1f).riseIn("train:$label", 1 + tiles.indexOfFirst { it.second == label }).scrollAway(), onClick = go) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            Box(Modifier.size(40.dp).clip(CircleShape).background(c.primary.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(22.dp))
                            }
                            HqText(label, 16.sp, FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        }
        },
    )
    TabTopBar("Train", tabScroll)
    }
}

/** One scheduled workout, laid out by section. Start opens the workout screen; Move picks another day. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutPreviewScreen(
    db: HqFitDatabase,
    scheduledId: Long,
    onBack: () -> Unit,
    onStart: (ScheduledWorkoutEntity) -> Unit,
    onEdit: (Long) -> Unit = {},
) {
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    var reload by remember { mutableStateOf(0) }
    val scheduled by produceState<ScheduledWorkoutEntity?>(null, scheduledId, reload) { value = db.schedule().get(scheduledId) }
    val s = scheduled
    // An unfinished session for this day means the button resumes it (onStart already resumes; this fixes the label).
    val resumeId by produceState<Long?>(null, scheduledId, reload) { value = db.sessions().active()?.takeIf { it.scheduledId == scheduledId }?.id }
    val itemsFlow = remember(s?.templateId) {
        s?.let { db.templates().observeItems(it.templateId) } ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }
    val items by itemsFlow.collectAsState(initial = emptyList())
    var moving by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<String?>(null) }
    info?.let { ExerciseDetailSheet(db, it, onDismiss = { info = null }) }

    val equipment by produceState(emptyList<String>(), items) {
        value = items.map { it.exerciseId }.distinct().mapNotNull { db.exercises().findById(it)?.equipment?.takeIf { e -> e.isNotBlank() } }.distinct().sorted()
    }

    // Everfit's workout preview: a full-bleed hero with a diagonal sheen and a white Start pill, equipment chips,
    // then the plan as a timeline (section headers with an emoji, one row per exercise, sets on the right).
    // The sheens sway gently, like the blue cards; still when reduce motion is on.
    val still = uk.woozy.fit.designsystem.rememberReduceMotion()
    val sway = if (still) null else androidx.compose.animation.core.rememberInfiniteTransition(label = "sheen")
        .animateFloat(0f, (2 * Math.PI).toFloat(), androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(14_000, easing = androidx.compose.animation.core.LinearEasing)), label = "sway")
    Column(Modifier.fillMaxSize().navigationBarsPadding().verticalScroll(rememberScrollState())) {
        Box(
            Modifier.fillMaxWidth()
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(c.gradientStart, c.gradientEnd)))
                .drawBehind {
                    val w = size.width; val h = size.height
                    val d = kotlin.math.sin(sway?.value ?: 0f) * 0.05f
                    val sheen = androidx.compose.ui.graphics.Path().apply { moveTo(w * (0.35f + d), h); lineTo(w, h * (0.12f - d)); lineTo(w, h * (0.48f - d)); lineTo(w * (0.68f + d), h); close() }
                    drawPath(sheen, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.08f))
                    val sheen2 = androidx.compose.ui.graphics.Path().apply { moveTo(w * (0.55f - d), h); lineTo(w, h * (0.55f + d)); lineTo(w, h * (0.7f + d)); lineTo(w * (0.72f - d), h); close() }
                    drawPath(sheen2, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.06f))
                }
                .statusBarsPadding(),
        ) {
            Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(CircleShape).tickable(role = Role.Button, onClickLabel = "Back", onClick = onBack), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = c.onGradient, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(44.dp).clip(CircleShape).tickable(role = Role.Button, onClickLabel = "Move to another day") { moving = true }, contentAlignment = Alignment.Center) {
                        androidx.compose.material3.Icon(Icons.Rounded.EventRepeat, contentDescription = "Move to another day", tint = c.onGradient, modifier = Modifier.size(24.dp))
                    }
                    Box(Modifier.size(44.dp).clip(CircleShape).tickable(role = Role.Button, onClickLabel = "Edit workout") { s?.let { onEdit(it.templateId) } }, contentAlignment = Alignment.Center) {
                        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Edit, contentDescription = "Edit workout", tint = c.onGradient, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.height(48.dp))
                Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (s != null) {
                        HqText(LocalDate.parse(s.date).format(DateTimeFormatter.ofPattern("EEEE d MMM", Locale.UK)).uppercase(Locale.UK), 12.sp, FontWeight.SemiBold, c.onGradient.copy(alpha = 0.8f), letterSpacing = 0.04.em)
                        HqText(
                            s.templateName.uppercase(Locale.UK),
                            22.sp, FontWeight.Bold, c.onGradient, letterSpacing = 0.18.em, maxLines = 2,
                        )
                        if (s.date != s.originalDate) HqText("Moved from ${LocalDate.parse(s.originalDate).format(dayLine)}", 13.sp, color = c.onGradient.copy(alpha = 0.8f))
                    }
                    Spacer(Modifier.height(10.dp))
                    HqPillButton(if (s?.status == "done") "Train again" else if (resumeId != null) "Resume workout" else "Start workout", onClick = { s?.let(onStart) }, style = PillStyle.OnGradient, modifier = Modifier.widthIn(min = 160.dp))
                }
            }
        }
        if (equipment.isNotEmpty()) {
            HqText("Equipment", 16.sp, FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 10.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                equipment.forEach { e ->
                    Box(Modifier.clip(CircleShape).border(1.dp, c.hairline, CircleShape).padding(horizontal = 14.dp, vertical = 8.dp)) {
                        HqText(e.replaceFirstChar { it.uppercase() }, 13.sp, FontWeight.Medium)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Section.entries.forEach { section ->
            val rows = items.filter { it.section == section.key }
            if (rows.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(c.hairline))
                    Spacer(Modifier.width(12.dp))
                    HqText(section.title, 17.sp, FontWeight.Bold)
                }
                rows.forEachIndexed { i, r ->
                    val firstOfSuperset = r.supersetGroup != null && (i == 0 || rows[i - 1].supersetGroup != r.supersetGroup)
                    if (firstOfSuperset) HqText("SUPERSET", 12.sp, FontWeight.SemiBold, c.muted, letterSpacing = 0.04.em, modifier = Modifier.padding(start = 44.dp, top = 6.dp))
                    TimelineItem(r) { info = r.exerciseName }
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }

    if (moving && s != null) {
        val from = LocalDate.parse(s.date)
        val today = remember { LocalDate.now() }
        ModalBottomSheet(
            onDismissRequest = { moving = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = c.card,
        ) {
            Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { SectionLabel("Move to") }
                val undoMove = LocalUndo.current
                (0..13).map { today.plusDays(it.toLong()) }.filter { it != from }.forEach { d ->
                    ListRow(
                        icon = Icons.Rounded.EventRepeat,
                        title = d.format(dayLine),
                        onClick = {
                            scope.launch {
                                val back = s.date
                                db.schedule().move(s.id, d.toString())
                                reload++
                                moving = false
                                // Say where it went, with Undo (GymMane shows nothing, so a mis-tap was easy to miss).
                                undoMove.offer("Moved to " + d.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.UK))) {
                                    db.schedule().move(s.id, back); reload++
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

/** One exercise on the preview timeline: a rail on the left, a thumbnail tile, name and detail, sets on the right. */
@Composable
private fun TimelineItem(row: TemplateItemRow, onClick: () -> Unit = {}) {
    val c = HqTheme.colors
    Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).tickable(role = Role.Button, onClickLabel = "How to do ${row.exerciseName}", onClick = onClick).padding(start = 16.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(10.dp).height(72.dp), contentAlignment = Alignment.Center) { Box(Modifier.width(1.5.dp).fillMaxHeight().background(c.hairline)) }
        Spacer(Modifier.width(12.dp))
        // The exercise picture, with the first letter on a tint behind it when there is none.
        Box(
            Modifier.size(52.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).background(c.primary.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            HqText(row.exerciseName.take(1).uppercase(Locale.UK), 20.sp, FontWeight.Bold, c.primary)
            ExerciseThumb(row.exerciseName, 52.dp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            HqText(row.exerciseName, 15.sp, FontWeight.SemiBold, maxLines = 2)
            HqText(detail(row), 13.sp, color = c.muted, maxLines = 2)
            if (row.note.isNotBlank()) HqText(row.note, 12.sp, color = c.muted, maxLines = 2)
        }
        HqText("x${row.sets}", 14.sp, FontWeight.SemiBold, c.muted)
    }
}

@Composable
private fun ItemRow(row: TemplateItemRow) {
    val c = HqTheme.colors
    Column(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                HqText(row.exerciseName, 16.sp, FontWeight.Medium, maxLines = 2)
                HqText(detail(row), 13.sp, color = c.muted)
            }
            if (row.supersetGroup != null) HqText("Superset", 12.sp, FontWeight.SemiBold, c.primary)
        }
        if (row.note.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            HqText(row.note, 13.sp, color = c.muted)
        }
    }
}

private fun detail(r: TemplateItemRow): String {
    val parts = ArrayList<String>()
    val duration = r.durationSec
    if (duration != null) {
        parts += formatDuration(duration)
    } else {
        val reps = when {
            r.repsMin != null && r.repsMax != null && r.repsMin != r.repsMax -> "${r.repsMin}-${r.repsMax}"
            r.repsMax != null -> "${r.repsMax}"
            else -> ""
        }
        parts += if (reps.isEmpty()) (if (r.sets == 1) "1 set" else "${r.sets} sets") else "${r.sets} x $reps"
    }
    r.weightKg?.let { parts += "${if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()} kg" }
    if (r.restSec > 0) parts += "rest ${formatDuration(r.restSec)}"
    return parts.joinToString(" · ")
}

private object LibraryCache { var all: List<ExerciseEntity> = emptyList() }

/** Starred exercises, kept on the phone. */
object Favourites {
    private fun p(c: android.content.Context) = c.getSharedPreferences("library", android.content.Context.MODE_PRIVATE)
    fun all(c: android.content.Context): Set<String> = p(c).getStringSet("fav", emptySet()).orEmpty()
    fun toggle(c: android.content.Context, name: String) {
        val now = all(c).toMutableSet(); if (!now.add(name)) now.remove(name)
        p(c).edit().putStringSet("fav", now).apply()
    }
}

/**
 * The exercise library: a search pill, three chips (By area, Equipment, Favourites) and every exercise grouped by
 * area with its picture. Star to favourite; tap for the full page.
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(db: HqFitDatabase, onBack: () -> Unit, onNew: () -> Unit = {}) {
    val c = HqTheme.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    var text by rememberSaveable { mutableStateOf("") }
    var area by rememberSaveable { mutableStateOf("") }
    var areaOpen by remember { mutableStateOf(false) }
    var favOnly by rememberSaveable { mutableStateOf(false) }
    var equipment by rememberSaveable { mutableStateOf("") }
    var equipOpen by remember { mutableStateOf(false) }
    var favs by remember { mutableStateOf(Favourites.all(context)) }
    val flow = remember(db) { db.exercises().observeAll() }
    // Start from the last list we saw, so coming back draws the full list at once and the scroll position holds.
    val all by flow.collectAsState(initial = LibraryCache.all)
    LaunchedEffect(all) { if (all.isNotEmpty()) LibraryCache.all = all }
    val equipments = remember(all) { all.map { it.equipment }.filter { it.isNotBlank() }.distinct().sorted() }
    val q = text.trim()
    // Areas are the muscle map's regions (Chest, Lats, Quads...), so the groups match the body pictures.
    fun areaOf(e: ExerciseEntity) = uk.woozy.fit.data.Muscles.region(e.muscle)?.let { uk.woozy.fit.data.Muscles.NAMES[it] } ?: "Cardio and other"
    val areas = remember(all) { all.map(::areaOf).distinct().sortedWith(compareBy({ it == "Cardio and other" }, { it })) }
    // Exercises you have done come first in each group, then the rest A to Z.
    val used by produceState(emptySet<Long>(), db) { value = db.sessions().usedExerciseIds().toSet() }
    val shown = remember(all, q, equipment, favOnly, favs, area, used) {
        all.filter { e ->
            (q.isEmpty() || e.name.contains(q, ignoreCase = true) || e.muscle.contains(q, ignoreCase = true)) &&
                (equipment.isEmpty() || e.equipment == equipment) && (!favOnly || e.name in favs) && (area.isEmpty() || areaOf(e) == area)
        }.sortedWith(compareBy({ it.id !in used }, { it.name.lowercase() }))
    }
    val groups = remember(shown) { shown.groupBy(::areaOf).toSortedMap(compareBy({ it == "Cardio and other" }, { it })) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // Back to the top when the filters change (not when coming back to the page).
    val firstFilter = remember { mutableStateOf(true) }
    LaunchedEffect(area, equipment, favOnly) { if (firstFilter.value) firstFilter.value = false else listState.scrollToItem(0) }
    var open by remember { mutableStateOf<String?>(null) }
    open?.let { ExerciseDetailSheet(db, it, onDismiss = { open = null }) }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { BackBar("Exercises", onBack) }
            Icon(Icons.Rounded.Add, contentDescription = "New exercise", tint = c.ink, modifier = Modifier.size(44.dp).clip(CircleShape).background(c.track).tickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onNew).padding(10.dp))
        }
        // Search pill.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(48.dp).clip(RoundedCornerShape(24.dp)).background(c.track).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = c.muted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (text.isEmpty()) HqText("Search", 16.sp, color = c.muted)
                androidx.compose.foundation.text.BasicTextField(
                    value = text, onValueChange = { text = it }, singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = c.ink, fontSize = 16.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(c.primary),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Search exercises" },
                )
            }
            if (text.isNotEmpty()) Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = c.muted, modifier = Modifier.size(20.dp).clip(CircleShape).tickable { text = "" })
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box {
                LibChip(area.ifEmpty { "By area" }, area.isNotEmpty()) { areaOpen = true }
                uk.woozy.fit.designsystem.GlassDropdownMenu(expanded = areaOpen, onDismissRequest = { areaOpen = false }) {
                    uk.woozy.fit.designsystem.GlassDropdownItem(text = { HqText("All areas", 15.sp) }, onClick = { area = ""; areaOpen = false })
                    areas.forEach { o ->
                        uk.woozy.fit.designsystem.GlassDropdownItem(text = { HqText(o, 15.sp, if (o == area) FontWeight.SemiBold else FontWeight.Normal) }, onClick = { area = o; areaOpen = false })
                    }
                }
            }
            Box {
                LibChip(equipment.ifEmpty { "Equipment" }.replaceFirstChar { it.uppercase() }, equipment.isNotEmpty()) { equipOpen = true }
                uk.woozy.fit.designsystem.GlassDropdownMenu(expanded = equipOpen, onDismissRequest = { equipOpen = false }) {
                    uk.woozy.fit.designsystem.GlassDropdownItem(text = { HqText("Any equipment", 15.sp) }, onClick = { equipment = ""; equipOpen = false })
                    equipments.forEach { o ->
                        uk.woozy.fit.designsystem.GlassDropdownItem(text = { HqText(o.replaceFirstChar { it.uppercase() }, 15.sp, if (o == equipment) FontWeight.SemiBold else FontWeight.Normal) }, onClick = { equipment = o; equipOpen = false })
                    }
                }
            }
            LibChip("Favourites", favOnly) { favOnly = !favOnly }
        }
        LazyColumn(Modifier.weight(1f), state = listState, contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
            if (shown.isEmpty() && all.isNotEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HqText(if (favOnly && q.isEmpty() && area.isEmpty() && equipment.isEmpty()) "Star an exercise to keep it here." else "Nothing matches.", 15.sp, color = c.muted)
                    if (q.isNotEmpty() || area.isNotEmpty() || equipment.isNotEmpty() || favOnly) HqPillButton("Clear filters", onClick = { text = ""; area = ""; equipment = ""; favOnly = false }, style = PillStyle.Tonal)
                    if (q.isNotEmpty()) HqPillButton("New exercise", onClick = onNew)
                }
            }
            groups.forEach { (g, list) ->
                stickyHeader(key = "h_$g") {
                    Row(Modifier.fillMaxWidth().background(c.page).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        HqText(g.uppercase(), 13.sp, FontWeight.Bold, letterSpacing = 0.06.em, modifier = Modifier.weight(1f))
                        HqText(list.size.toString(), 13.sp, color = c.muted)
                    }
                }
                items(list, key = { it.id }) { e ->
                    val fav = e.name in favs
                    Row(
                        Modifier.fillMaxWidth().animateItem().tickable(onClickLabel = "Open ${e.name}") { open = e.name }.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExerciseVisual(e.name, e.muscle, 56.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            HqText(e.name, 16.sp, FontWeight.SemiBold, maxLines = 2)
                            if (e.equipment.isNotBlank()) HqText(e.equipment.replaceFirstChar { it.uppercase() }, 13.sp, color = c.muted)
                        }
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).tickable(onClickLabel = if (fav) "Remove from favourites" else "Add to favourites") {
                                Favourites.toggle(context, e.name); favs = Favourites.all(context)
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(if (fav) Icons.Rounded.Star else Icons.Rounded.StarBorder, contentDescription = null, tint = if (fav) c.primary else c.muted, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibChip(label: String, on: Boolean, onClick: () -> Unit) {
    val c = HqTheme.colors
    val bg by androidx.compose.animation.animateColorAsState(if (on) c.primary else c.track, androidx.compose.animation.core.spring(stiffness = 600f), label = "chip")
    Box(Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(bg).tickable(onClick = onClick).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
        HqText(label, 14.sp, FontWeight.Medium, if (on) c.onPrimary else c.ink)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChipRow(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    val c = HqTheme.colors
    val chipColors = if (c.flat) androidx.compose.material3.FilterChipDefaults.filterChipColors(
        containerColor = c.card, labelColor = c.ink, selectedContainerColor = c.primary, selectedLabelColor = c.onPrimary,
    ) else androidx.compose.material3.FilterChipDefaults.filterChipColors()
    val chipBorder = if (c.flat) null else androidx.compose.material3.FilterChipDefaults.filterChipBorder(true, false)
    LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 8.dp),
    ) {
        item {
            FilterChip(selected = selected.isEmpty(), onClick = { onSelect("") }, label = { HqText("All ${label.lowercase()}", 13.sp, color = if (c.flat && selected.isEmpty()) c.onPrimary else c.ink) }, colors = chipColors, border = if (c.flat) null else chipBorder)
        }
        items(options) { o ->
            FilterChip(selected = selected == o, onClick = { onSelect(if (selected == o) "" else o) }, label = { HqText(o, 13.sp, color = if (c.flat && selected == o) c.onPrimary else c.ink) }, colors = chipColors, border = if (c.flat) null else chipBorder)
        }
    }
}
