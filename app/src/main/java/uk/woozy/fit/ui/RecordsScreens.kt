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
                item { EmptyCard(if (allRows.isEmpty()) "No records yet" else "Nothing matches", if (allRows.isEmpty()) "Finish a workout and your best lifts appear here." else "Try a different name.", emoji = if (allRows.isEmpty()) "\uD83C\uDFC6" else "\uD83D\uDD0D") }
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

/** Every finished set of one lift, newest workout first. */
@Composable
fun ExerciseHistoryScreen(db: HqFitDatabase, exerciseId: Long, onBack: () -> Unit) {
    val c = HqTheme.colors
    val name by produceState("") { value = db.exercises().findById(exerciseId)?.name.orEmpty() }
    val history by produceState(emptyList<HistoryRow>(), exerciseId) { value = db.sessions().exerciseHistory(exerciseId) }
    // Everfit-style: newest first, each session with its workout name, estimated 1RM and volume.
    val bySession = remember(history) { history.groupBy { it.sessionId }.values.toList() }
    val context = androidx.compose.ui.platform.LocalContext.current
    var prefsTick by remember { mutableStateOf(0) }
    var settingsOpen by remember { mutableStateOf(false) }
    val row by produceState<uk.woozy.fit.data.db.SetLogEntity?>(null, exerciseId) { value = db.sessions().latestRow(exerciseId) }
    val next by produceState<uk.woozy.fit.model.Progression.Target?>(null, exerciseId, prefsTick, row) {
        value = uk.woozy.fit.data.db.Coach.next(db, exerciseId, row?.targetRepsMin, row?.targetRepsMax, WorkoutPrefs.weightStep(context))
    }
    if (settingsOpen) ExerciseSettingsSheet(db, exerciseId, name, row?.targetRepsMin, row?.targetRepsMax) { settingsOpen = false; prefsTick++ }
    var range by remember { mutableStateOf(HistoryRange.MONTHS_2) }
    val cutoff = remember(range) { range.days?.let { System.currentTimeMillis() - it * 86_400_000L } ?: Long.MIN_VALUE }
    // Memoised: only rebuilt when the sets or the range change, not on every recomposition.
    val chart = remember(bySession, cutoff) {
        bySession.filter { it.first().startedMs >= cutoff }.map { s -> DayValue(s.first().startedMs / 86_400_000.0, s.maxOf { it.weightKg }) }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { BackBar(name.ifEmpty { "History" }, onBack) }
        // Lazy: one item per workout, so six months of sessions scroll without building them all.
        androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
            item(key = "next") {
            HqCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        HqText("NEXT TIME", 12.sp, FontWeight.SemiBold, c.muted, letterSpacing = 1.sp)
                        HqText(next?.let { uk.woozy.fit.model.Progression.label(it) } ?: "No target yet", 20.sp, FontWeight.Bold)
                        next?.let { HqText(it.why, 13.sp, color = c.primary) }
                    }
                    HqText("Settings", 14.sp, FontWeight.SemiBold, c.primary, Modifier.tickable(role = Role.Button) { settingsOpen = true }.padding(8.dp))
                }
            }
            }
            if (bySession.isEmpty()) {
                item(key = "empty") { EmptyCard("No history yet", "It appears after your first workout with this exercise.", emoji = "\uD83D\uDCC8") }
            } else {
                item(key = "chart") {
                HqCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HqText("Heaviest set per workout", 15.sp, FontWeight.Medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HistoryRange.entries.forEach { r ->
                                val on = r == range
                                HqText(r.label, 13.sp, if (on) FontWeight.SemiBold else FontWeight.Normal, color = if (on) c.primary else c.muted,
                                    modifier = Modifier.tickable(role = Role.Button) { range = r }.padding(horizontal = 6.dp, vertical = 8.dp))
                            }
                        }
                        if (chart.isEmpty()) HqText("Nothing in this period.", 13.sp, color = c.muted)
                        else LineChart(chart, goal = null, unit = "kg")
                    }
                }
                }
            }
            items(bySession.size, key = { bySession[it].first().sessionId }) { idx ->
                val sets = bySession[idx]
                val first = sets.first()
                val points = sets.map { SetPoint(it.weightKg, it.reps) }
                val e1rm = points.maxOf { Strength.e1rm(it) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(dateFmt.format(Instant.ofEpochMilli(first.startedMs)) + if (first.sessionName.isNotBlank()) "  ·  ${first.sessionName}" else "")
                HqCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        HqText("1RM est. ${NumberEntry.format(Math.round(e1rm * 10) / 10.0)} kg", 13.sp, color = c.muted)
                        HqText("Volume ${NumberEntry.format(Math.round(Strength.volume(points)).toDouble())} kg", 13.sp, color = c.muted)
                    }
                    sets.forEach { s ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            HqText("Set ${s.setIndex}", 14.sp, color = c.muted, modifier = Modifier.weight(1f))
                            HqText("${NumberEntry.format(s.weightKg)} kg x ${s.reps}", 16.sp, FontWeight.Medium)
                        }
                    }
                }
                }
            }
        }
    }
}

private enum class HistoryRange(val label: String, val days: Long?) { MONTH_1("1 month", 31), MONTHS_2("2 months", 62), MONTHS_6("6 months", 183), ALL("All", null) }
