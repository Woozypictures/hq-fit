package uk.woozy.fit.ui

import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.MenuBook
import uk.woozy.fit.designsystem.LocalGlassInset
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import uk.woozy.fit.data.db.Diary
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqPillButton
import uk.woozy.fit.designsystem.PillStyle
import uk.woozy.fit.designsystem.formatOne
import uk.woozy.fit.model.DayValue
import uk.woozy.fit.model.Nutrients
import uk.woozy.fit.model.Trend
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.SectionLabel
import uk.woozy.fit.designsystem.formatWhole
import uk.woozy.fit.model.Targets
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
private fun TabPage(scroll: androidx.compose.foundation.ScrollState? = null, modifier: Modifier = Modifier, top: Boolean = true, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll ?: rememberKeptScroll())
            .then(if (top) Modifier.statusBarsPadding() else Modifier)
            .padding(start = 16.dp, end = 16.dp, top = if (top) 12.dp else 0.dp, bottom = 24.dp + LocalGlassInset.current),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        content()
        Spacer(Modifier.height(8.dp))
    }
}

private data class ProgressData(
    val weights: List<DayValue>,
    val latestKg: Double?,
    val slopePerDay: Double?,
    val goalDate: LocalDate?,
    val kcalDays: List<Double>,
    val macroDays: List<MacroDay>,
    val kcalLabels: List<String>,
    val kcalTarget: Double?,
    val thisWeekAvg: Double?,
    val lastWeekAvg: Double?,
    val weekLabels: List<String>,
    val weekDone: List<Double>,
    val weekPlanned: List<Int>,
    val weekVolume: List<Double>,
    /** Consistency map: 52 weeks from a Monday, one value per day (volume lifted; 1 for a workout with no weights). */
    val heatStart: LocalDate = LocalDate.now(),
    val heat: List<Double> = emptyList(),
    /** Feelfit-style changes: since the first weigh-in, over 30 days, over 7 days (null when there is no reading that far back). */
    val firstKg: Double? = null, val firstDate: LocalDate? = null, val kg30: Double? = null, val kg7: Double? = null, val lastDate: LocalDate? = null,
)

/** Goal weight, set in Settings > Targets ("Goal weight (kg)"). 80 kg until one is saved. */
internal object BodyGoal {
    var kg by androidx.compose.runtime.mutableStateOf(80.0)
    suspend fun load(db: uk.woozy.fit.data.db.HqFitDatabase) {
        db.targets().all().firstOrNull { it.key == "goal_weight" }?.value?.takeIf { it in 30.0..300.0 }?.let { kg = it }
    }
}

private suspend fun loadProgress(db: HqFitDatabase): ProgressData {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()
    val all = db.weights().observeAllOnce()
    val from90 = today.minusDays(120).atStartOfDay(zone).toInstant().toEpochMilli()
    val weights = all.filter { it.epochMs >= from90 }.sortedBy { it.epochMs }
        .map { DayValue(it.epochMs / 86_400_000.0, it.kg) }
    val recent = weights.filter { it.day >= weights.maxOfOrNull { w -> w.day }?.minus(60.0) ?: 0.0 }
    val slope = Trend.slopePerDay(recent)
    val latest = all.firstOrNull()?.kg
    val goalDate = if (latest != null && slope != null) Trend.daysToGoal(latest, slope, BodyGoal.kg)?.takeIf { it < 1500 }?.let { today.plusDays(it.toLong()) } else null

    val days = (13 downTo 0).map { today.minusDays(it.toLong()) }
    // Average of logged days, this week (last 7 days) against the 7 before.
    val diary = db.diary().between(days.first().toString(), days.last().toString()).groupBy { it.date }
    val dayTotals = days.map { d -> diary[d.toString()]?.let { Diary.totals(it) } }
    val kcal = dayTotals.map { it?.get(Nutrients.ENERGY) ?: 0.0 }
    val macroDays = dayTotals.mapIndexed { i, t ->
        if (t == null) MacroDay(0.0, 0.0, 0.0, 0.0)
        else MacroDay(kcal[i], (t[Nutrients.PROTEIN] ?: 0.0) * 4, Nutrients.netCarbs(t) * 4, (t[Nutrients.FAT] ?: 0.0) * 9)
    }
    val target = db.targets().all().firstOrNull { it.key == Nutrients.ENERGY }?.value

    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val weeks = (7 downTo 0).map { monday.minusWeeks(it.toLong()) }
    val sched = db.schedule().between(weeks.first().toString(), weeks.last().plusDays(6).toString())
    val sessions = db.sessions().doneSince(weeks.first().atStartOfDay(zone).toInstant().toEpochMilli())
    val sets = sessions.flatMap { s -> db.sessions().sets(s.id).filter { it.done && it.setType != "warmup" && (it.weightKg ?: 0.0) > 0 && (it.reps ?: 0) > 0 }.map { s to it } }
    val heatStart = monday.minusWeeks(51)
    val heatSessions = db.sessions().doneSince(heatStart.atStartOfDay(zone).toInstant().toEpochMilli())
    val heatByDay = heatSessions.groupBy { java.time.Instant.ofEpochMilli(it.startedMs).atZone(zone).toLocalDate() }.mapValues { (_, ss) ->
        ss.sumOf { s -> db.sessions().sets(s.id).filter { it.done && it.setType != "warmup" }.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 0) } }.coerceAtLeast(1.0)
    }
    val heat = (0 until 364).map { heatByDay[heatStart.plusDays(it.toLong())] ?: 0.0 }
    val oldest = all.lastOrNull()
    // A change over N days needs a weigh-in inside the window as well as one before it; otherwise it shows a dash.
    fun kgAt(daysAgo: Long): Double? { val t = today.minusDays(daysAgo).atStartOfDay(zone).toInstant().toEpochMilli(); if ((all.firstOrNull()?.epochMs ?: 0L) <= t) return null; return all.firstOrNull { it.epochMs <= t }?.kg }
    return ProgressData(
        heatStart = heatStart, heat = heat,
        firstKg = oldest?.kg, firstDate = oldest?.let { java.time.Instant.ofEpochMilli(it.epochMs).atZone(zone).toLocalDate() },
        kg30 = kgAt(30), kg7 = kgAt(7), lastDate = all.firstOrNull()?.let { java.time.Instant.ofEpochMilli(it.epochMs).atZone(zone).toLocalDate() },
        weights = weights, latestKg = latest, slopePerDay = slope, goalDate = goalDate,
        kcalDays = kcal, macroDays = macroDays, kcalLabels = days.map { it.dayOfMonth.toString() }, kcalTarget = target,
        thisWeekAvg = kcal.takeLast(7).filter { it > 0 }.takeIf { it.isNotEmpty() }?.average(),
        lastWeekAvg = kcal.take(7).filter { it > 0 }.takeIf { it.isNotEmpty() }?.average(),
        weekLabels = weeks.map { it.dayOfMonth.toString() },
        weekDone = weeks.map { w -> sessions.count { Instant.ofEpochMilli(it.startedMs).atZone(zone).toLocalDate() in w..w.plusDays(6) }.toDouble() },
        // Planned days plus any workout logged on an unplanned day, so done never reaches the total while today is still to do.
        weekPlanned = weeks.map { w ->
            val planned = sched.filter { it.status != "skipped" && LocalDate.parse(it.date) in w..w.plusDays(6) }.map { it.date }
            val logged = sessions.map { Instant.ofEpochMilli(it.startedMs).atZone(zone).toLocalDate() }.filter { it in w..w.plusDays(6) }.map { it.toString() }
            (planned + logged).toSet().size
        },
        weekVolume = weeks.map { w ->
            sets.filter { (s, _) -> Instant.ofEpochMilli(s.startedMs).atZone(zone).toLocalDate() in w..w.plusDays(6) }.sumOf { (_, l) -> l.weightKg!! * l.reps!! }
        },
    )
}

/** Progress: weight against the goal, calories, and training. Needs the data to exist; an empty card says what feeds it. */
@Composable
fun ProgressScreen(
    db: HqFitDatabase, onRecords: () -> Unit, onScale: () -> Unit, onPast: () -> Unit = {}, onLibrary: () -> Unit = {}, onMeasure: () -> Unit = {}, onPhotos: () -> Unit = {},
    /** Profile mode: [header] replaces the title and tiles, and the page scrolls with [scroll] under [pageModifier]. */
    header: (@Composable () -> Unit)? = null, scroll: androidx.compose.foundation.ScrollState? = null, pageModifier: Modifier = Modifier,
    /** Which saved card order to use, and its default cards (Profile and Train each show their own set). */
    page: String? = null, defaults: List<String>? = null,
) {
    val c = HqTheme.colors
    val data by produceState<ProgressData?>(null, db) { value = loadProgress(db) }
    TabPage(scroll, pageModifier, top = header == null) {
        if (header != null) header() else ScreenTitle("Progress")
        val d = data
        if (d == null) { uk.woozy.fit.designsystem.SkeletonBlock(c.track, lines = 6); return@TabPage }

        if (header == null) run {
            val doneWeeks = d.weekDone
            var streak = 0
            var i = doneWeeks.lastIndex
            if (doneWeeks[i] == 0.0) i-- // this week may not have started yet
            while (i >= 0 && doneWeeks[i] > 0.0) { streak++; i-- }
            val tiles = listOf(
                "${doneWeeks.last().toInt()} of ${d.weekPlanned.last()}" to "Workouts this week",
                "$streak" to if (streak == 1) "Week streak" else "Weeks streak",
                "${doneWeeks.sum().toInt()}" to "Workouts in 8 weeks",
            )
            // Equal-height tiles: the row takes the tallest tile's height so two-line labels don't leave ragged bottoms.
            Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tiles.forEach { (big, small) ->
                    HqCard(Modifier.weight(1f).fillMaxHeight()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            HqText(big, if (c.flat) 30.sp else 22.sp, FontWeight.Bold, letterSpacing = if (c.flat) (-0.5).sp else androidx.compose.ui.unit.TextUnit.Unspecified)
                            HqText(small, 12.sp, color = c.muted, maxLines = 2)
                        }
                    }
                }
            }
        }

        val cards = rememberCardPrefs(page ?: if (header != null) "profile" else "progress", defaults ?: if (header != null) listOf("weight", "consistency", "readiness", "training", "muscles", "calories", "body", "strength") else listOf("weight", "body", "calories", "training", "consistency", "muscles", "strength"))
        var editing by remember { mutableStateOf(false) }
        androidx.activity.compose.BackHandler(editing) { editing = false }
        CardColumn(
            cards, mapOf("weight" to "Weight", "body" to "Body", "calories" to "Calories", "training" to "Training", "consistency" to "Consistency", "muscles" to "Muscles", "strength" to "Strength", "readiness" to "Sleep and energy"),
            editing = editing, onEditing = { editing = it },
        ) { key ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (key) {
                    "body" -> BodyCard(db, onMeasure, onPhotos)
                    "weight" -> {
                                SectionLabel("Weight")
                                HqCard(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (d.latestKg == null) {
                                            HqText("No weights yet. Pair your scale or type one in.", 14.sp, color = c.muted)
                                        } else {
                                            // Feelfit-style: the weight in a ring with a dotted halo, the goal beside it, then the changes.
                                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                val start = d.firstKg ?: d.latestKg

                                                val done = ((start - d.latestKg) / (start - BodyGoal.kg).let { if (it == 0.0) 1.0 else it }).toFloat().coerceIn(0f, 1f)
                                                Box(contentAlignment = Alignment.Center) {
                                                    val halo = c.primary.copy(alpha = 0.55f)
                                                    androidx.compose.foundation.Canvas(Modifier.size(132.dp)) {
                                                        val r = size.minDimension / 2 - 2.dp.toPx()
                                                        for (k in 0 until 24) {
                                                            val a = Math.toRadians(k * 15.0 - 90)
                                                            drawCircle(halo, 1.8.dp.toPx(), androidx.compose.ui.geometry.Offset(center.x + r * kotlin.math.cos(a).toFloat(), center.y + r * kotlin.math.sin(a).toFloat()))
                                                        }
                                                    }
                                                    uk.woozy.fit.designsystem.HqRing(progress = done, color = c.primary, diameter = 108.dp, stroke = 6.dp) {
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            HqText(formatOne(d.latestKg), 26.sp, FontWeight.Bold, letterSpacing = (-0.5).sp)
                                                            HqText("kg", 12.sp, color = c.muted)
                                                        }
                                                    }
                                                }
                                                Column(Modifier.weight(1f).padding(start = 18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    d.lastDate?.let { HqText("Last weighed " + it.format(DateTimeFormatter.ofPattern("d MMM", Locale.UK)), 12.sp, color = c.muted) }
                                                    HqText("Goal", 12.sp, color = c.muted)
                                                    HqText("${BodyGoal.kg.toInt()} kg", 20.sp, FontWeight.Bold)
                                                    HqText("${formatOne(kotlin.math.abs(d.latestKg - BodyGoal.kg))} kg to go \u00b7 ${(done * 100).toInt()}% of the way", 13.sp, color = c.muted)
                                                    if (kotlin.math.abs(d.latestKg - BodyGoal.kg) <= 0.2) HqText("At goal", 13.sp, color = c.ok)
                                                }
                                            }
                                            @Composable fun Delta(label: String, kg: Double?, modifier: Modifier) {
                                                Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
                                                    HqText(label, 12.sp, color = c.muted)
                                                    if (kg == null) HqText("-", 18.sp, FontWeight.SemiBold, c.muted)
                                                    else {
                                                        val diff = d.latestKg - kg
                                                        // Green when it moves towards the goal, amber when away.
                                                        val good = (BodyGoal.kg < d.latestKg && diff <= 0) || (BodyGoal.kg >= d.latestKg && diff >= 0)
                                                        HqText((if (diff > 0) "+" else "") + formatOne(diff) + " kg", 18.sp, FontWeight.SemiBold, if (kotlin.math.abs(diff) < 0.05) c.ink else if (good) c.ok else c.warn)
                                                    }
                                                }
                                            }
                                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                                Delta(d.firstDate?.let { "Since " + it.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.UK)) } ?: "Since start", d.firstKg, Modifier.weight(1f))
                                                Delta("30 days", d.kg30, Modifier.weight(1f))
                                                Delta("7 days", d.kg7, Modifier.weight(1f))
                                            }
                                            LineChart(d.weights, BodyGoal.kg, "kg")
                                            val s = d.slopePerDay
                                            // GymMane's weekly rate: the weigh-in trend against a sensible pace towards the goal
                                            // (a quarter to one kilo a week), so one salty dinner does not move it.
                                            if (s != null) {
                                                val week = s * 7
                                                val toward = if (BodyGoal.kg < (d.latestKg ?: BodyGoal.kg)) -week else week
                                                val (pace, good) = when {
                                                    toward < 0 -> "Going the other way" to false
                                                    toward < 0.25 -> "Slower than planned" to false
                                                    toward <= 1.0 -> "On pace" to true
                                                    else -> "Faster than planned" to false
                                                }
                                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                    Column(Modifier.weight(1f)) {
                                                        HqText("Weekly rate", 13.sp, color = c.muted)
                                                        HqText("${if (week > 0) "+" else ""}${formatOne(week)} kg", 18.sp, FontWeight.Bold)
                                                    }
                                                    HqText(pace, 13.sp, FontWeight.SemiBold, if (good) c.ok else c.warn,
                                                        Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).background((if (good) c.ok else c.warn).copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 6.dp))
                                                }
                                                if (d.goalDate != null) HqText("At this pace you reach ${BodyGoal.kg.toInt()} kg around ${d.goalDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.UK))}.", 13.sp, color = c.muted)
                                            }
                                        }
                                        HqPillButton("Scale and weight", style = PillStyle.Outline, onClick = onScale)
                                    }
                                }
                    }
                    "calories" -> {
                                SectionLabel("Calories, last 14 days")
                                HqCard(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val logged = d.kcalDays.filter { it > 0 }
                                        if (logged.isEmpty()) {
                                            HqText("Nothing logged yet.", 14.sp, color = c.muted)
                                        } else {
                                            HqText("${formatWhole(logged.average())} kcal average on ${logged.size} logged days", if (c.flat) 18.sp else 15.sp, FontWeight.SemiBold)
                                            StackedMacroChart(d.macroDays, d.kcalLabels, d.kcalTarget)
                                            val tw = d.thisWeekAvg
                    val lw = d.lastWeekAvg
                    if (tw != null && lw != null) {
                        val diff = tw - lw
                        HqText("Last 7 days ${formatWhole(tw)} kcal a day, ${formatWhole(kotlin.math.abs(diff))} ${if (diff >= 0) "more" else "less"} than the 7 before", 13.sp, color = c.muted)
                    }
                                        }
                                    }
                                }
                    }
                    "training" -> {
                                SectionLabel("Training, last 8 weeks")
                                HqCard(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        HqText("Sessions done each week", 15.sp, FontWeight.Medium)
                                        BarChart(d.weekDone, d.weekLabels, d.weekPlanned.maxOrNull()?.toDouble())
                                        HqText("This week ${d.weekDone.last().toInt()} of ${d.weekPlanned.last()}", 12.sp, color = c.muted)
                                        HqText("Volume lifted each week (kg)", 15.sp, FontWeight.Medium)
                                        BarChart(d.weekVolume, d.weekLabels)
                                    }
                                }
                    }
                    "consistency" -> {
                                var year by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                                SectionLabel("Consistency")
                                HqCard(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        uk.woozy.fit.designsystem.SegmentedChoice(listOf("12 weeks", "12 months"), if (year) 1 else 0, onSelect = { year = it == 1 })
                                        androidx.compose.animation.AnimatedContent(year, transitionSpec = { androidx.compose.animation.fadeIn() togetherWith androidx.compose.animation.fadeOut() }, label = "heat") { y ->
                                            if (y) ConsistencyMap(d.heatStart, d.heat, weeks = 52)
                                            else ConsistencyMap(d.heatStart.plusWeeks(40), d.heat.drop(280), weeks = 12)
                                        }
                                        val today = LocalDate.now()
                                        val trainedDays = d.heat.indices.filter { d.heat[it] > 0 }.map { d.heatStart.plusDays(it.toLong()) }.toSet()
                                        // Weeks in a row with at least one workout, counting this week only once it has one.
                                        var w = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                                        if ((0..6).none { w.plusDays(it.toLong()) in trainedDays }) w = w.minusWeeks(1)
                                        var streak = 0
                                        while (!w.isBefore(d.heatStart) && (0..6).any { w.plusDays(it.toLong()) in trainedDays }) { streak++; w = w.minusWeeks(1) }
                                        Row(Modifier.fillMaxWidth()) {
                                            HqText(if (streak == 1) "1-week streak" else "$streak-week streak", 14.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                            val from = if (year) d.heatStart else d.heatStart.plusWeeks(40)
                                            HqText("${trainedDays.count { !it.isBefore(from) }} days trained", 13.sp, color = c.muted)
                                        }
                                    }
                                }
                    }
                    "readiness" -> {
                                SectionLabel("Sleep and energy")
                                ReadinessCard(db)
                    }
                    "muscles" -> {
                                SectionLabel("Muscles")
                                MuscleCard(db)
                    }
                    // On Profile these links live in Train, and the report is in Settings, so the card only shows elsewhere.
                    "strength" -> if (header == null) {
                                SectionLabel("Strength")
                                HqCard(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ListRow(androidx.compose.material.icons.Icons.Rounded.Star, "Personal records", "Best lifts and history", onClick = onRecords)
                                            ListRow(androidx.compose.material.icons.Icons.Rounded.CalendarMonth, "History", "Every workout you have done", onClick = onPast)
                                            ListRow(androidx.compose.material.icons.Icons.Rounded.MenuBook, "Exercise library", "Search and filter every exercise", onClick = onLibrary)
                                    }
                                }
                    }
                }
            }
        }
    }
}

/**
 * GitHub-style map: one column per week (Monday at the top), darker for more volume lifted that day. Twelve weeks fill
 * the card; a year scrolls sideways, opening on the latest weeks.
 */
@Composable
private fun ConsistencyMap(start: LocalDate, values: List<Double>, weeks: Int = 12) {
    val c = HqTheme.colors
    val today = LocalDate.now()
    val top = values.filter { it > 0 }.sorted().let { v -> if (v.isEmpty()) 1.0 else v[(v.size * 0.9).toInt().coerceAtMost(v.lastIndex)] }
    val wide = weeks > 12
    val hs = androidx.compose.foundation.rememberScrollState(Int.MAX_VALUE)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(if (wide) 3.dp else 4.dp)) {
            listOf("M", "", "W", "", "F", "", "S").forEach { HqText(it, 12.sp, color = c.muted, modifier = Modifier.height(if (wide) 12.dp else 16.dp)) }
        }
        Row(
            Modifier.weight(1f).then(if (wide) Modifier.horizontalScroll(hs) else Modifier),
            horizontalArrangement = Arrangement.spacedBy(if (wide) 3.dp else 4.dp),
        ) {
            (0 until weeks).forEach { wk ->
                Column(if (wide) Modifier.width(12.dp) else Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (wide) 3.dp else 4.dp)) {
                    (0 until 7).forEach { dow ->
                        val i = wk * 7 + dow
                        val v = values.getOrElse(i) { 0.0 }
                        val day = start.plusDays(i.toLong())
                        val color = when {
                            day.isAfter(today) -> androidx.compose.ui.graphics.Color.Transparent
                            v <= 0 -> c.track
                            else -> c.primary.copy(alpha = (0.35f + 0.65f * (v / top).toFloat()).coerceIn(0.35f, 1f))
                        }
                        androidx.compose.foundation.layout.Box(
                            Modifier.fillMaxWidth().height(if (wide) 12.dp else 14.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp)).background(color),
                        )
                    }
                }
            }
        }
    }
}
