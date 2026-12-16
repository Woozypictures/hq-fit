package uk.woozy.fit.ui

import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uk.woozy.fit.data.db.HistoryRow
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.SectionLabel
import uk.woozy.fit.model.NumberEntry
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import uk.woozy.fit.model.DayValue
import uk.woozy.fit.model.SetPoint
import uk.woozy.fit.model.Strength
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import uk.woozy.fit.designsystem.tickable

private val dateFmt = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.UK).withZone(ZoneId.systemDefault())

/** Best weight and estimated 1RM per lift, from finished workouts. */
@Composable
fun RecordsScreen(db: HqFitDatabase, onBack: () -> Unit, onOpen: (Long) -> Unit) {
    val c = HqTheme.colors
    val flow = remember(db) { db.sessions().observeRecords() }
    androidx.compose.runtime.LaunchedEffect(db) { db.sessions().repairImportedSetIndex() }
    val allRows by flow.collectAsState(initial = emptyList())
    val exercises by remember(db) { db.exercises().observeAll() }.collectAsState(initial = emptyList())
    val muscleOf = remember(exercises) { exercises.associate { it.id to it.muscle } }
    var query by remember { mutableStateOf("") }
    val rows = remember(allRows, query) { allRows.filter { query.isBlank() || it.exerciseName.contains(query.trim(), ignoreCase = true) } }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { BackBar("Personal records", onBack) }
        androidx.compose.material3.OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            label = { HqText("Search exercise", 13.sp, color = c.muted) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        )
        // Lazy: only the rows on screen are built, however many lifts the records grow to. Each row is drawn as a slice
        // of one card (rounded top on the first, bottom on the last).
        androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
            if (rows.isEmpty()) {
                item {
                    EmptyCard(
                        if (allRows.isEmpty()) "No records yet" else "Nothing matches", if (allRows.isEmpty()) "Finish a workout and your best lifts appear here." else "Try a different name.",
                        emoji = if (allRows.isEmpty()) "\uD83C\uDFC6" else "\uD83D\uDD0D",
                        action = if (allRows.isEmpty()) "Back to Train" else "Clear search", onAction = { if (allRows.isEmpty()) onBack() else query = "" },
                    )
                }
            } else {
                    itemsIndexed(rows, key = { _, r -> r.exerciseId }) { i, r ->
                        val shape = androidx.compose.foundation.shape.RoundedCornerShape(
                            topStart = if (i == 0) 22.dp else 0.dp, topEnd = if (i == 0) 22.dp else 0.dp,
                            bottomStart = if (i == rows.lastIndex) 22.dp else 0.dp, bottomEnd = if (i == rows.lastIndex) 22.dp else 0.dp,
                        )
                        Row(
                            Modifier.fillMaxWidth().clip(shape).background(c.card).heightIn(min = 64.dp).tickable(role = Role.Button) { onOpen(r.exerciseId) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                muscleOf[r.exerciseId]?.takeIf { it.isNotBlank() }?.let { HqText(it.uppercase(), 12.sp, FontWeight.SemiBold, c.muted) }
                                HqText(r.exerciseName, 16.sp, FontWeight.Medium, maxLines = 2)
                                HqText("${r.sessions} time${if (r.sessions == 1) "" else "s"}", 13.sp, color = c.muted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                HqText("${NumberEntry.format(r.bestKg)} kg", 16.sp, FontWeight.SemiBold)
                                HqText("1RM ${NumberEntry.format(Math.round(r.bestE1rm * 10) / 10.0)}", 13.sp, color = c.muted)
                            }
                        }
                    }
            }
        }
    }
}

/**
 * One lift's page, laid out like GymMane's: the record with a small trend line, the next target, then the last few
 * workouts as one line each (tap one to see its sets). Nothing else, so it reads at a glance.
 */
@Composable
fun ExerciseHistoryScreen(db: HqFitDatabase, exerciseId: Long, onBack: () -> Unit) {
    val c = HqTheme.colors
    val name by produceState("") { value = db.exercises().findById(exerciseId)?.name.orEmpty() }
    val history by produceState(emptyList<HistoryRow>(), exerciseId) { value = db.sessions().exerciseHistory(exerciseId) }
    val bySession = remember(history) { history.groupBy { it.sessionId }.values.toList() }
    val context = androidx.compose.ui.platform.LocalContext.current
    var prefsTick by remember { mutableStateOf(0) }
    var settingsOpen by remember { mutableStateOf(false) }
    val row by produceState<uk.woozy.fit.data.db.SetLogEntity?>(null, exerciseId) { value = db.sessions().latestRow(exerciseId) }
    val next by produceState<uk.woozy.fit.model.Progression.Target?>(null, exerciseId, prefsTick, row) {
        value = uk.woozy.fit.data.db.Coach.next(db, exerciseId, row?.targetRepsMin, row?.targetRepsMax, WorkoutPrefs.weightStep(context))
    }
    if (settingsOpen) ExerciseSettingsSheet(db, exerciseId, name, row?.targetRepsMin, row?.targetRepsMax) { settingsOpen = false; prefsTick++ }
    val lifts = remember(history) { history.filter { it.weightKg > 0 && it.reps > 0 } }
    // Best estimated one-rep max per workout, oldest first, for the trend line.
    val trend = remember(bySession) { bySession.reversed().mapNotNull { s -> s.filter { it.weightKg > 0 && it.reps > 0 }.maxOfOrNull { Strength.e1rm(SetPoint(it.weightKg, it.reps)) } } }
    var showAll by remember { mutableStateOf(false) }
    var howTo by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<Long?>(null) }
    @Composable fun Label(t: String) = HqText(t, 11.sp, FontWeight.SemiBold, c.muted, letterSpacing = 1.sp, maxLines = 1)
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { BackBar(name.ifEmpty { "History" }, onBack) }
        androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
            if (lifts.isNotEmpty()) item(key = "record") {
                val best = lifts.maxWith(compareBy<HistoryRow> { it.weightKg }.thenBy { it.reps })
                val e1 = lifts.maxOf { Strength.e1rm(SetPoint(it.weightKg, it.reps)) }
                HqCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Label("PERSONAL RECORD")
                        Row(verticalAlignment = Alignment.Bottom) {
                            HqText("${NumberEntry.format(best.weightKg)} kg \u00d7 ${best.reps}", 28.sp, FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
                            HqText("Max ${uk.woozy.fit.designsystem.formatWhole(e1)} kg", 13.sp, color = c.muted, modifier = Modifier.padding(bottom = 4.dp))
                        }
                        if (trend.size >= 3) Trend(trend, c.primary, Modifier.fillMaxWidth().height(64.dp).padding(top = 10.dp))
                    }
                }
            }
            if (lifts.isNotEmpty()) item(key = "goal") { ExerciseGoalRow(name, lifts.maxOf { it.weightKg }) }
            item(key = "next") {
                HqCard(Modifier.fillMaxWidth(), onClick = { settingsOpen = true }) {
                    Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Label("NEXT TIME")
                            HqText(next?.let { uk.woozy.fit.model.Progression.label(it) } ?: "No target yet", 20.sp, FontWeight.Bold)
                        }
                        HqText("Settings", 14.sp, FontWeight.SemiBold, c.primary)
                    }
                }
            }
            if (bySession.isEmpty()) {
                item(key = "empty") { EmptyCard("No history yet", "It appears after your first workout with this exercise.", emoji = "\uD83D\uDCC8", action = "How to do it", onAction = { howTo = true }) }
            } else {
                item(key = "h") { HqText("History", 17.sp, FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp)) }
                val shown = if (showAll) bySession else bySession.take(6)
                item(key = "list") {
                    HqCard(Modifier.fillMaxWidth()) {
                        shown.forEachIndexed { i, sets ->
                            val first = sets.first()
                            val top = sets.maxWith(compareBy<HistoryRow> { it.weightKg }.thenBy { it.reps })
                            val vol = Strength.volume(sets.map { SetPoint(it.weightKg, it.reps) })
                            if (i > 0) androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(0.5.dp).background(c.hairline))
                            Column(Modifier.fillMaxWidth().tickable(role = Role.Button, onClickLabel = "Show sets") { open = if (open == first.sessionId) null else first.sessionId }.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        HqText(shortFmt.format(Instant.ofEpochMilli(first.startedMs)), 15.sp, FontWeight.SemiBold)
                                        HqText("${sets.size} set${if (sets.size == 1) "" else "s"}", 12.sp, color = c.muted)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        HqText("${NumberEntry.format(top.weightKg)} kg \u00d7 ${top.reps}", 16.sp, FontWeight.Bold)
                                        if (vol > 0) HqText("${uk.woozy.fit.designsystem.formatWhole(vol)} kg moved", 12.sp, color = c.muted)
                                    }
                                }
                                androidx.compose.animation.AnimatedVisibility(open == first.sessionId) {
                                    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        sets.forEach { st ->
                                            Row {
                                                HqText("Set ${st.setIndex}", 14.sp, color = c.muted, modifier = Modifier.weight(1f))
                                                HqText("${NumberEntry.format(st.weightKg)} kg \u00d7 ${st.reps}", 14.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (bySession.size > 6 && !showAll) {
                            androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(0.5.dp).background(c.hairline))
                            HqText("Show all ${bySession.size}", 14.sp, FontWeight.SemiBold, c.primary, Modifier.fillMaxWidth().tickable(role = Role.Button) { showAll = true }.padding(16.dp))
                        }
                    }
                }
            }
        }
    }
    if (howTo && name.isNotEmpty()) ExerciseDetailSheet(db, name, onDismiss = { howTo = false })
}

private val shortFmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK).withZone(ZoneId.systemDefault())

/** A quiet trend line with a soft fill under it and a dot on the latest value (GymMane's small chart). */
@Composable
internal fun Trend(values: List<Double>, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val lo = values.min(); val hi = values.max(); val span = (hi - lo).takeIf { it > 0 } ?: 1.0
        val r = 3.dp.toPx()
        fun pt(i: Int) = androidx.compose.ui.geometry.Offset(r + (size.width - 2 * r) * i / (values.size - 1), r + (size.height - 2 * r) * (1 - ((values[i] - lo) / span).toFloat()))
        val line = androidx.compose.ui.graphics.Path().apply { values.indices.forEach { i -> val p = pt(i); if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
        val fill = androidx.compose.ui.graphics.Path().apply { addPath(line); lineTo(pt(values.lastIndex).x, size.height); lineTo(pt(0).x, size.height); close() }
        drawPath(fill, androidx.compose.ui.graphics.Brush.verticalGradient(listOf(color.copy(alpha = 0.18f), color.copy(alpha = 0f))))
        drawPath(line, color, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        drawCircle(color, r, pt(values.lastIndex))
    }
}
