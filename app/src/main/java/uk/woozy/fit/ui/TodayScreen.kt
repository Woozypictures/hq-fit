package uk.woozy.fit.ui

import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.foundation.layout.fillMaxHeight
import uk.woozy.fit.designsystem.formatOne
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.CalendarMonth
import uk.woozy.fit.designsystem.LocalGlassInset
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import uk.woozy.fit.designsystem.pressable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import uk.woozy.fit.designsystem.GradientCard
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqPillButton
import uk.woozy.fit.designsystem.HqProgressBar
import uk.woozy.fit.designsystem.HqRing
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.PillStyle
import uk.woozy.fit.designsystem.SectionLabel
import uk.woozy.fit.designsystem.SpacedTitle
import uk.woozy.fit.designsystem.formatWhole
import uk.woozy.fit.model.Targets
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import uk.woozy.fit.designsystem.tickable

/** Today's cards in their default order, and their names (shared with Settings > Home). */
val TODAY_CARDS = listOf("workout", "week", "tasks", "energy", "water", "checkin")
val TODAY_CARD_NAMES = mapOf("workout" to "Today's workout", "week" to "This week", "energy" to "Energy and macros", "nutrients" to "Highlighted nutrients", "water" to "Water and steps", "tasks" to "Tasks", "checkin" to "Sunday check-in")

/** Whether the More folder tiles show at the bottom of Today (Settings > Home). */
fun showTodayTiles(c: android.content.Context): Boolean = c.getSharedPreferences("cards", 0).getBoolean("tiles_today", true)
fun setShowTodayTiles(c: android.content.Context, v: Boolean) = c.getSharedPreferences("cards", 0).edit().putBoolean("tiles_today", v).apply()

/** One tick box in the Sunday check-in. */
data class CheckInRow(val key: String, val label: String, val done: Boolean)

/**
 * Today: workout, energy and macros, water, steps and the Sunday check-in. Long-press a card to rearrange or hide
 * cards (as in HQ). A banner shows only when something needs fixing.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    onSettings: () -> Unit,
    onStartWorkout: () -> Unit,
    workoutTitle: String?,
    workoutDone: Boolean = false,
    workoutCaption: String,
    buttonLabel: String,
    eaten: Double,
    waterMl: Int,
    onAddWater: () -> Unit,
    onUndoWater: () -> Unit = {},
    steps: Long? = null,
    burnedKcal: Double? = null,
    checkIn: List<CheckInRow>? = null,
    onToggleCheckIn: (String, Boolean) -> Unit = { _, _ -> },
    onOpenCheckIn: (String) -> Unit = {},
    refreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    name: String = "Mahesh",
    targets: Targets = Targets(),
    proteinG: Double = 0.0,
    netCarbsG: Double = 0.0,
    fatG: Double = 0.0,
    problem: String? = null,
    onProblem: () -> Unit = {},
    onSteps: () -> Unit = {},
    onDiary: () -> Unit = {},
    watchLastMs: Long? = null,
    today: LocalDate = LocalDate.now(),
    /** Changes when water was just added from the + menu: scroll to the Water card and flash it. */
    waterFocus: Long = 0L,
    /** The water task: scroll to the Water card and flash it. */
    onWaterTask: (() -> Unit)? = null,
    onWaterShown: () -> Unit = {},
    /** Today's nutrient totals by key, and your set targets (value, kind), for the Nutrients card. */
    dayTotals: Map<String, Double> = emptyMap(),
    nutrientTargets: Map<String, Pair<Double, String>> = emptyMap(),
    onNutrients: () -> Unit = {},
    /** Planned workouts from the last week that were not done, shown as a banner like Everfit's. */
    missedCount: Int = 0,
    onMissed: () -> Unit = {},
    /** Rest day: tapping the top card opens the full training calendar, like Everfit. */
    onRestDay: () -> Unit = {},
    weighedToday: Boolean = false,
    onScale: () -> Unit = {},
    /** Folder tiles at the bottom (GymMane style): programmes, history, records, library, scale. */
    onPlace: ((String) -> Unit)? = null,
    /** The week strip (moved here from Train): planned workouts by date and the days already trained. */
    weekPlan: Map<String, List<uk.woozy.fit.data.db.ScheduledWorkoutEntity>> = emptyMap(),
    weekDone: Set<String> = emptySet(),
    onWeekDay: (java.time.LocalDate) -> Unit = {},
    onWeek: () -> Unit = {},
    /** Weeks in a row with at least one workout, shown as a flame by the date. */
    streak: Int = 0,
) {
    val c = HqTheme.colors
    // A different rest-day line each time Home opens, like Everfit.
    val restLine = remember { REST_LINES.random() }
    val dateLine = remember(today) {
        "TODAY, " + today.format(DateTimeFormatter.ofPattern("MMM d", Locale.UK)).uppercase(Locale.UK)
    }
    val defaultOrder = TODAY_CARDS
    val names = TODAY_CARD_NAMES
    val cards = rememberCardPrefs("today_v2", defaultOrder)
    var editing by remember { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(editing) { editing = false }
    // Steps open a sheet in the app (week of bars); Samsung Health is one tap further, from the sheet.
    var stepsOpen by remember { mutableStateOf(false) }
    if (stepsOpen) StepsSheet(steps, targets.steps, onClose = { stepsOpen = false }, onSamsung = onSteps)

    val scroll = rememberKeptScroll()
    val tabScroll = scroll
    var colTop by remember { mutableStateOf(0f) }
    var waterTop by remember { mutableStateOf(-1f) }
    val flash = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(waterFocus) {
        if (waterFocus > 0) {
            kotlinx.coroutines.delay(250)
            if (waterTop >= 0f) scroll.animateScrollTo((scroll.value + waterTop - colTop - 120f).toInt().coerceAtLeast(0))
            flash.animateTo(1f, androidx.compose.animation.core.tween(220))
            flash.animateTo(0f, androidx.compose.animation.core.tween(900))
            onWaterShown()
        }
    }
    uk.woozy.fit.designsystem.SmoothRefreshBox(isRefreshing = refreshing, onRefresh = onRefresh, container = c.card, accent = c.primary, modifier = Modifier.fillMaxSize()) {
    Box(Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { colTop = it.positionInWindow().y }
            .verticalScroll(scroll)
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp + LocalGlassInset.current),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // GymMane's header: a small TODAY over the date in big type, and the streak flame on the right.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                HqText("TODAY", 12.sp, FontWeight.SemiBold, c.muted, letterSpacing = 0.14.em)
                HqText(today.format(DateTimeFormatter.ofPattern("EEEE d MMM", Locale.UK)), 28.sp, FontWeight.Bold, maxLines = 1, letterSpacing = (-0.6).sp)
            }
            // While rearranging, Done takes the streak's place: in view straight away, one tap (as in HQ).
            if (editing) uk.woozy.fit.designsystem.HqPillButton("Done", onClick = { editing = false })
            // The streak (weeks in a row with a workout) opens the training calendar, where those weeks are.
            else Row(
                Modifier.pressable { onWeek() }.clip(androidx.compose.foundation.shape.CircleShape).background(c.card)
                    .semantics(mergeDescendants = true) { contentDescription = "$streak week streak, open training calendar" }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = if (streak > 0) c.fat else c.muted, modifier = Modifier.size(18.dp))
                uk.woozy.fit.designsystem.RollingNumber("$streak", 16.sp, FontWeight.Bold)
            }
        }

        if (problem != null) {
            Column(
                Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                    .background(c.warn.copy(alpha = 0.14f)).tickable(role = Role.Button, onClick = onProblem)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                HqText(problem, 13.sp, FontWeight.SemiBold)
                HqText("Tap to fix", 12.sp, color = c.muted)
            }
        }

        if (missedCount > 0) {
            Column(
                Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                    .background(c.warn.copy(alpha = 0.14f)).tickable(role = Role.Button, onClick = onMissed)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                HqText("You missed $missedCount workout${if (missedCount == 1) "" else "s"}", 14.sp, FontWeight.SemiBold)
                HqText("Tap to catch up or move ${if (missedCount == 1) "it" else "them"}", 12.sp, color = c.muted, letterSpacing = 0.em)
            }
        }

        CardColumn(cards, names, available = { it in TODAY_CARDS && (it != "checkin" || checkIn != null) }, editing = editing, onEditing = { editing = it }) { key ->
                    when (key) {
                        "workout" -> if (workoutTitle == null) FocusCard("Rest day", restLine, null, null, onRestDay, Modifier.fillMaxWidth(), titleBig = false)
                            else FocusCard(
                                if (workoutDone) "Workout complete" else "Today's focus", workoutTitle,
                                workoutCaption.takeIf { it.isNotBlank() }, buttonLabel, onStartWorkout, Modifier.fillMaxWidth(),
                            )
                        "week" -> HqCard(Modifier.fillMaxWidth(), onClick = onWeek) {
                            val ctxW = androidx.compose.ui.platform.LocalContext.current
                            val monday = today.with(java.time.DayOfWeek.MONDAY)
                            // Days marked "trained, not logged" count as done; the goal is yours, or what is planned.
                            val marked = remember(DayPrefs.tick, monday) { DayPrefs.trainedIn(ctxW, monday) }
                            val done = weekDone + marked
                            val planned = weekPlan.filterKeys { k -> runCatching { java.time.LocalDate.parse(k) }.getOrNull()?.let { !it.isBefore(monday) && it.isBefore(monday.plusDays(7)) } == true }.values.sumOf { it.size }
                            val goal = remember(DayPrefs.tick) { DayPrefs.weeklyGoal(ctxW) }.takeIf { it > 0 } ?: planned.coerceAtLeast(1)
                            val doneN = (0..6).count { i -> monday.plusDays(i.toLong()).let { d -> d.toString() in done || weekPlan[d.toString()].orEmpty().any { it.status == "done" } } }
                            var pastDay by remember { mutableStateOf<java.time.LocalDate?>(null) }
                            var goalOpen by remember { mutableStateOf(false) }
                            Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                EverfitWeek(monday, today, weekPlan, done, onDay = { d ->
                                    val empty = weekPlan[d.toString()].isNullOrEmpty() && d.toString() !in weekDone
                                    if (d.isBefore(today) && empty) pastDay = d else onWeekDay(d)
                                })
                                // GymMane's weekly goal: "2 of 4 days", tap to change.
                                Row(
                                    Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).tickable(onClickLabel = "Change weekly goal") { goalOpen = true }.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    TaskRing((doneN.toFloat() / goal).coerceIn(0f, 1f))
                                    HqText("$doneN of $goal " + (if (goal == 1) "day" else "days") + " this week", 13.sp, FontWeight.Medium, c.muted)
                                }
                            }
                            pastDay?.let { d -> PastDaySheet(d) { pastDay = null } }
                            if (goalOpen) WeeklyGoalSheet(goal) { goalOpen = false }
                        }
                        "energy" -> HqCard(Modifier.fillMaxWidth(), onClick = onDiary) {
                            val target = targets.energyKcal.toDouble().coerceAtLeast(1.0)
                            if (c.flat) {
                                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.weight(1f)) { SectionLabel("Calories") }
                                        uk.woozy.fit.designsystem.ConsumedRemainingToggle(Modifier.width(200.dp))
                                    }
                                    uk.woozy.fit.designsystem.CalorieHero(eaten, burnedKcal, target)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                        uk.woozy.fit.designsystem.MacroColumn("Protein", proteinG, targets.proteinG.toDouble(), c.protein, Modifier.weight(1f))
                                        uk.woozy.fit.designsystem.MacroColumn("Net carbs", netCarbsG, targets.netCarbsG.toDouble(), c.carbs, Modifier.weight(1f))
                                        uk.woozy.fit.designsystem.MacroColumn("Fat", fatG, targets.fatG.toDouble(), c.fat, Modifier.weight(1f))
                                    }
                                    if (eaten <= 0) HqText("Nothing logged yet. Tap + to add ${uk.woozy.fit.ui.guessMeal(java.time.LocalTime.now().hour).title.lowercase()}.", 13.sp, color = c.muted)
                                }
                            } else Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.weight(1f)) { SectionLabel("Energy") }
                                    uk.woozy.fit.designsystem.ConsumedRemainingToggle(Modifier.width(200.dp))
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    // The switch decides the first ring: what you have eaten, or what is left (or over).
                                    // The last ring is the day's goal, so the two never say the same thing.
                                    val left = target - eaten
                                    if (!uk.woozy.fit.designsystem.MacroMode.remaining) EnergyRing("Consumed", formatWhole(uk.woozy.fit.designsystem.countUp(eaten)), (eaten / target).toFloat().coerceIn(0f, 1f), c.primary)
                                    else EnergyRing(if (left < 0) "Over" else "Remaining", formatWhole(uk.woozy.fit.designsystem.countUp(kotlin.math.abs(left))), if (left < 0) 1f else (left / target).toFloat().coerceIn(0f, 1f), if (left < 0) c.warn else c.primary)
                                    // Like HQ: the burned ring is full once there is a reading, and empty without one.
                                    EnergyRing("Active", burnedKcal?.let { formatWhole(uk.woozy.fit.designsystem.countUp(it)) } ?: "-", if ((burnedKcal ?: 0.0) > 0) 1f else 0f, c.protein)
                                    // In Remaining mode the last ring is what you have eaten, so it never repeats the first.
                                    if (uk.woozy.fit.designsystem.MacroMode.remaining) EnergyRing("Eaten", formatWhole(uk.woozy.fit.designsystem.countUp(eaten)), (eaten / target).toFloat().coerceIn(0f, 1f), c.fat)
                                    else EnergyRing("Goal", formatWhole(target), 1f, c.fat)
                                }
                                uk.woozy.fit.designsystem.MacroBar("Protein", proteinG, targets.proteinG.toDouble(), "g", c.protein)
                                uk.woozy.fit.designsystem.MacroBar("Net carbs", netCarbsG, targets.netCarbsG.toDouble(), "g", c.carbs)
                                uk.woozy.fit.designsystem.MacroBar("Fat", fatG, targets.fatG.toDouble(), "g", c.fat)
                                if (eaten <= 0) HqText("Nothing logged yet. Tap + to add ${uk.woozy.fit.ui.guessMeal(java.time.LocalTime.now().hour).title.lowercase()}.", 13.sp, color = c.muted)
                            }
                        }
                        // Water and steps share a row: two short cards, one tap each.
                        "water" -> Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            HqCard(
                                Modifier.weight(1f).fillMaxHeight()
                                    .onGloballyPositioned { waterTop = it.positionInWindow().y }
                                    .border(2.dp, c.primary.copy(alpha = flash.value), androidx.compose.foundation.shape.RoundedCornerShape(if (c.flat) 22.dp else 18.dp))
                                    .semantics { contentDescription = "Water: $waterMl of ${targets.waterMl} millilitres" },
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SectionLabel("Water")
                                    // GymMane's number style: the figure big, its unit and target small beside it.
                                    BigWithUnit(if (waterMl < 1000) "$waterMl" else formatOne(waterMl / 1000.0), if (waterMl < 1000) "ml / ${formatOne(targets.waterMl / 1000.0)} L" else "/ ${formatOne(targets.waterMl / 1000.0)} L")
                                    Segments((waterMl.toFloat() / targets.waterMl.coerceAtLeast(1)).coerceIn(0f, 1f), c.carbs)
                                    WaterButtons(waterMl > 0, targets.waterGlassMl, onAddWater, onUndoWater)
                                }
                            }
                            HqCard(Modifier.weight(1f).fillMaxHeight(), onClick = { stepsOpen = true }) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SectionLabel("Steps")
                                    BigWithUnit(steps?.let { formatWhole(it.toDouble()) } ?: "-", "/ ${formatWhole(targets.steps.toDouble())}")
                                    Segments(((steps ?: 0L).toFloat() / targets.steps.coerceAtLeast(1)).coerceIn(0f, 1f), c.primary)
                                    val ctx = androidx.compose.ui.platform.LocalContext.current
                                    val at = remember(refreshing) { uk.woozy.fit.health.HealthSync.lastSyncMs(ctx) }
                                    val failed = remember(refreshing) { uk.woozy.fit.health.HealthSync.lastStatus(ctx).startsWith("Sync failed") }
                                    uk.woozy.fit.designsystem.SyncStatusPill(lastMs = at, syncing = refreshing, watchLastMs = watchLastMs, failed = failed, onSync = onRefresh)
                                }
                            }
                        }
                        "tasks" -> HqCard(Modifier.fillMaxWidth()) {
                            // Each task fills a ring as it goes (like HQ) and ticks only when it is all done: food at 90% of
                            // the day's calories, water at the full target.
                            val foodF = (eaten / targets.energyKcal.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f).let { if (it >= 0.9f) 1f else it }
                            val waterF = (waterMl.toFloat() / targets.waterMl.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val rows = listOf(
                                Triple("Log your meals", foodF, onDiary),
                                Triple("Drink your water", waterF, onWaterTask ?: onDiary),
                                Triple("Weigh in", if (weighedToday) 1f else 0f, onScale),
                            )
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    SectionLabel("Tasks")
                                    Spacer(Modifier.weight(1f))
                                    HqText("${rows.count { it.second >= 1f }} of ${rows.size} done", 13.sp, color = c.muted)
                                }
                                rows.forEach { (label, f, go) ->
                                    val done = f >= 1f
                                    Row(
                                        Modifier.fillMaxWidth().tickable(role = Role.Button, onClick = go).padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        TaskRing(f)
                                        HqText(label, 16.sp, color = if (done) c.muted else c.ink, modifier = Modifier.weight(1f))
                                        if (!done && f > 0f) HqText("${(f * 100).toInt()}%", 13.sp, color = c.muted)
                                    }
                                }
                            }
                        }
                        "checkin" -> if (checkIn != null) HqCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                SectionLabel("Sunday check-in")
                                checkIn.forEach { row ->
                                    // Metrics and photo open their screens (saving there ticks them); the box still ticks by hand.
                                    val opens = row.key == "metrics" || row.key == "photo"
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Box(Modifier.size(48.dp).tickable(role = Role.Checkbox, onClickLabel = if (row.done) "Untick" else "Tick") { onToggleCheckIn(row.key, !row.done) }, contentAlignment = Alignment.Center) {
                                            androidx.compose.material3.Checkbox(checked = row.done, onCheckedChange = null)
                                        }
                                        Row(
                                            Modifier.weight(1f).heightIn(min = 48.dp).tickable(role = if (opens) Role.Button else Role.Checkbox) { if (opens) onOpenCheckIn(row.key) else onToggleCheckIn(row.key, !row.done) },
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            HqText(row.label, 16.sp, modifier = Modifier.weight(1f))
                                            if (opens) androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.muted)
                                        }
                                    }
                                }
                            }
                        }
                    }
        }
        // The "More" tiles are gone: Train has Programmes, History, Records and the library; Scale is on Profile.
        Spacer(Modifier.height(8.dp))
    }
    TabTopBar(java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM", java.util.Locale.UK)), tabScroll)
    }
    }
}

/** GymMane's folder tile: a card with a sheet peeking out behind it, an icon and a label. */
@Composable
private fun FolderTile(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = HqTheme.colors
    androidx.compose.foundation.layout.Box(modifier.height(104.dp)) {
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxWidth(0.82f).height(30.dp).align(Alignment.TopCenter)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).background(c.primary.copy(alpha = 0.28f)),
        )
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxWidth(0.9f).height(30.dp).align(Alignment.TopCenter).padding(top = 7.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).background(c.primary.copy(alpha = 0.5f)),
        )
        Column(
            Modifier.fillMaxWidth().height(86.dp).align(Alignment.BottomCenter)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp)).background(c.card)
                .tickable(role = Role.Button, onClickLabel = label, onClick = onClick).padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            androidx.compose.material3.Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(22.dp))
            HqText(label, 14.sp, FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun EnergyRing(label: String, value: String, progress: Float, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        HqRing(progress = progress, color = color, diameter = 92.dp, stroke = 10.dp) {
            HqText(value, 16.sp, FontWeight.Bold, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(6.dp))
        HqText(label, 12.sp, color = HqTheme.colors.muted)
    }
}


private val REST_LINES = listOf(
    "Rest is part of the plan.",
    "Nothing to lift today.",
    "Recovery day. Sleep and protein do the work.",
)


/** A task's progress: an empty ring, an arc filling round as it goes, and a filled tick when it is all done. */
@Composable
private fun TaskRing(f: Float) {
    val c = HqTheme.colors
    val shown by androidx.compose.animation.core.animateFloatAsState(f, androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 200f), label = "task")
    Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val w = 2.5.dp.toPx()
            val inset = w / 2
            val sz = androidx.compose.ui.geometry.Size(size.width - w, size.height - w)
            val tl = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(c.track, 0f, 360f, false, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(w))
            if (shown >= 0.999f) drawCircle(c.primary)
            else if (shown > 0f) drawArc(c.primary, -90f, 360f * shown, false, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
        if (f >= 1f) Icon(Icons.Rounded.Check, contentDescription = "Done", tint = c.onPrimary, modifier = Modifier.size(16.dp))
    }
}
