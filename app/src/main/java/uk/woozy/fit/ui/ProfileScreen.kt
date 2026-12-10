package uk.woozy.fit.ui

import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.FitnessCenter
import kotlin.math.roundToInt
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqPillButton
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.PillStyle
import uk.woozy.fit.designsystem.formatWhole
import uk.woozy.fit.designsystem.tickable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

/** Totals across every finished workout, plus this month's, for the header, medals and recap. */
data class ProfileStats(
    val workouts: Int, val minutes: Long, val kg: Double, val bestWeekRun: Int,
    val monthWorkouts: Int, val monthMinutes: Long, val monthKg: Double,
    val sets: Int = 0, val records: Int = 0, val routines: Int = 0,
)

/** [art] names the medal picture in assets/medals (GymMane's medals, by InlitX); "_off" is the locked look. */
data class Medal(val name: String, val earned: Boolean, val progress: String, val art: String = "", val line: String = "")

fun medalsFor(s: ProfileStats): List<Medal> {
    fun m(art: String, name: String, have: Number, goal: Number, unit: String, line: String): Medal {
        val h = have.toDouble(); val g = goal.toDouble()
        return Medal(name, h >= g, "${formatWhole(minOf(h, g))} / ${formatWhole(g)}$unit", art, line)
    }
    return listOf(
        m("firstWorkout", "First workout", s.workouts, 1, "", "The first one is always the hardest."),
        m("firstRoutine", "First plan", s.routines, 1, "", "A plan to come back to."),
        m("firstRecord", "First record", s.records, 1, "", "You beat your best on an exercise."),
        m("workouts10", "10 workouts", s.workouts, 10, "", "Ten sessions in the bank."),
        m("workouts50", "50 workouts", s.workouts, 50, "", "Fifty. This is a habit now."),
        m("workouts100", "100 workouts", s.workouts, 100, "", "A hundred sessions."),
        m("workouts365", "365 workouts", s.workouts, 365, "", "A year's worth of workouts."),
        m("streak3", "3 weeks running", s.bestWeekRun, 3, " weeks", "Three weeks without a gap."),
        m("streak7", "7 weeks running", s.bestWeekRun, 7, " weeks", "Seven weeks without a gap."),
        m("streak30", "30 weeks running", s.bestWeekRun, 30, " weeks", "Thirty weeks without a gap."),
        m("streak100", "100 weeks running", s.bestWeekRun, 100, " weeks", "Nearly two years without a gap."),
        m("tonne1", "One tonne", s.kg / 1000, 1, " t", "A tonne lifted in total."),
        m("tonnes10", "10 tonnes", s.kg / 1000, 10, " t", "Ten tonnes lifted."),
        m("tonnes100", "100 tonnes", s.kg / 1000, 100, " t", "A hundred tonnes lifted."),
        m("sets100", "100 sets", s.sets, 100, "", "A hundred working sets."),
        m("sets1000", "1,000 sets", s.sets, 1000, "", "A thousand working sets."),
        m("hours10", "10 hours", s.minutes / 60.0, 10, " h", "Ten hours of training."),
        m("hours50", "50 hours", s.minutes / 60.0, 50, " h", "Fifty hours of training."),
        m("hours100", "100 hours", s.minutes / 60.0, 100, " h", "A hundred hours of training."),
    )
}

/** Medal pictures, decoded once. */
private object MedalArt {
    private val cache = android.util.LruCache<String, androidx.compose.ui.graphics.ImageBitmap>(48)
    suspend fun load(context: android.content.Context, name: String): androidx.compose.ui.graphics.ImageBitmap? {
        cache.get(name)?.let { return it }
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { context.assets.open("medals/$name.webp").use { android.graphics.BitmapFactory.decodeStream(it) }.asImageBitmap() }.getOrNull()
        }?.also { cache.put(name, it) }
    }
}

suspend fun loadProfileStats(db: HqFitDatabase): ProfileStats {
    val zone = ZoneId.systemDefault()
    val all = db.sessions().doneSince(0L).sortedBy { it.startedMs }
    val monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
    var minutes = 0L; var kg = 0.0; var mMin = 0L; var mKg = 0.0; var mCount = 0; var sets = 0; var records = 0
    val best = HashMap<Long, Double>()
    val weeks = sortedSetOf<LocalDate>()
    all.forEach { s ->
        val mins = ((s.endedMs ?: s.startedMs) - s.startedMs).coerceAtLeast(0) / 60000
        val work = db.sessions().sets(s.id).filter { it.done && it.setType != "warmup" }
        val k = work.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 0) }
        sets += work.size
        // A record: a heavier working set than any before on that exercise (the first time does not count).
        work.groupBy { it.exerciseId }.forEach { (ex, list) ->
            val top = list.maxOf { it.weightKg ?: 0.0 }
            val prev = best[ex]
            if (prev != null && top > prev && top > 0) records++
            if (prev == null || top > prev) best[ex] = top
        }
        minutes += mins; kg += k
        if (s.startedMs >= monthStart) { mCount++; mMin += mins; mKg += k }
        weeks += Instant.ofEpochMilli(s.startedMs).atZone(zone).toLocalDate().with(java.time.DayOfWeek.MONDAY)
    }
    var bestRun = 0; var run = 0; var prev: LocalDate? = null
    weeks.forEach { w -> run = if (prev != null && prev!!.plusWeeks(1) == w) run + 1 else 1; bestRun = maxOf(bestRun, run); prev = w }
    return ProfileStats(all.size, minutes, kg, bestRun, mCount, mMin, mKg, sets, records, db.templates().all().size)
}

private fun kgShort(kg: Double): String = if (kg >= 10_000) "${formatWhole(kg / 1000)}t" else formatWhole(kg)

/**
 * Profile: picture, name and three totals, the medals row, then Progress below. The header folds into a small bar as
 * you scroll, and pulling down at the top opens this month's recap.
 */
@Composable
fun ProfileScreen(
    db: HqFitDatabase,
    onSettings: () -> Unit,
    onMedals: () -> Unit,
    onRecords: () -> Unit,
    onScale: () -> Unit,
    onPast: () -> Unit,
    onMeasure: () -> Unit,
    onPhotos: () -> Unit,
    onEdit: () -> Unit = {},
) {
    val c = HqTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val name = remember { ProfilePrefs.name(context) }
    val stats by produceState<ProfileStats?>(null, db) { value = loadProfileStats(db) }
    val scroll = rememberKeptScroll()
    val scope = rememberCoroutineScope()
    var recap by remember { mutableStateOf(false) }
    var avatarAt by remember { mutableStateOf(Offset.Zero) }

    // Pull down at the top: the picture grows with the pull and the recap opens past the line.
    val pull = remember { Animatable(0f) }
    val trigger = with(density) { 110.dp.toPx() }
    var armed by remember { mutableStateOf(false) }
    val conn = remember(trigger) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0 && pull.value > 0f) {
                    val used = maxOf(available.y, -pull.value)
                    scope.launch { pull.snapTo(pull.value + used) }
                    return Offset(0f, used)
                }
                return Offset.Zero
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0 && source == NestedScrollSource.UserInput) {
                    val next = pull.value + available.y * 0.5f
                    scope.launch { pull.snapTo(next) }
                    if (!armed && next >= trigger) { armed = true; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                    if (armed && next < trigger) armed = false
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pull.value > 0f) {
                    if (armed) { armed = false; recap = true }
                    pull.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 400f))
                }
                return Velocity.Zero
            }
        }
    }

    val headerPx = with(density) { 150.dp.toPx() }
    val folded by animateFloatAsState(if (scroll.value > headerPx) 1f else 0f, spring(dampingRatio = 0.9f, stiffness = 500f), label = "fold")

    Box(Modifier.fillMaxSize()) {
        ProgressScreen(
            db = db, onRecords = onRecords, onScale = onScale, onPast = onPast, onMeasure = onMeasure, onPhotos = onPhotos,
            scroll = scroll, pageModifier = Modifier.nestedScroll(conn),
            header = {
                val grow = 1f + (pull.value / trigger).coerceIn(0f, 1f) * 0.25f
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // GymMane's banner: the same blue card as Today's workout, with the picture overlapping its foot.
                    Box(Modifier.fillMaxWidth().height(186.dp)) {
                        uk.woozy.fit.designsystem.GradientCard(Modifier.fillMaxWidth().height(140.dp)) {
                            Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.End) {
                                Box(Modifier.size(44.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f)).tickable(onClickLabel = "Settings", onClick = onSettings), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = c.onGradient, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                        Row(Modifier.align(Alignment.BottomStart).padding(start = 16.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Box(Modifier.size(92.dp).clip(CircleShape).background(c.page), contentAlignment = Alignment.Center) {
                                AvatarCircle(name, 84.dp, Modifier.onGloballyPositioned { avatarAt = it.positionOnScreen() + Offset(it.size.width / 2f, it.size.height / 2f) }.graphicsLayer { scaleX = grow; scaleY = grow; alpha = if (recap) 0f else 1f }.tickable(onClickLabel = "Edit profile", onClick = onEdit))
                            }
                            HqText(name, 26.sp, FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(bottom = 8.dp))
                        }
                    }
                    val s = stats
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatChip(Icons.Rounded.FitnessCenter, s?.workouts?.toString() ?: "-", "Workouts", Modifier.weight(1f))
                        StatChip(Icons.Rounded.Timer, s?.let { formatWhole(it.minutes / 60.0) } ?: "-", "Hours", Modifier.weight(1f))
                        // Total weight lifted: tonnes once it passes ten tonnes, so the number stays short.
                        val big = (s?.kg ?: 0.0) >= 10_000
                        StatChip(Icons.Rounded.TrendingUp, s?.let { if (big) formatWhole(it.kg / 1000) else formatWhole(it.kg) } ?: "-", if (big) "Tonnes lifted" else "Kg lifted", Modifier.weight(1f))
                    }
                    if (s != null) MedalsRow(medalsFor(s), onMedals)
                }
            },
        )
        // The folded bar: small picture and name on glass once the header has scrolled away.
        if (folded > 0.01f) Row(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = folded; translationY = (1f - folded) * -24f }
                .background(c.page.copy(alpha = 0.92f))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AvatarCircle(name, 32.dp)
            HqText(name, 18.sp, FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
            Box(Modifier.size(40.dp).clip(CircleShape).tickable(onClickLabel = "Settings", onClick = onSettings), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = c.ink, modifier = Modifier.size(22.dp))
            }
        }
    }

    if (recap) RecapDialog(name, stats, avatarAt) { recap = false }
}

@Composable
private fun StatChip(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, label: String, modifier: Modifier = Modifier) {
    val c = HqTheme.colors
    // White cards like the rest of the page, all the same height: icon, number, label.
    HqCard(modifier) {
        Column(Modifier.fillMaxWidth().height(96.dp).padding(horizontal = 12.dp, vertical = 12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(20.dp))
            Column {
                uk.woozy.fit.designsystem.RollingNumber(value, 20.sp, FontWeight.Bold)
                HqText(label, 12.sp, color = c.muted, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MedalsRow(medals: List<Medal>, onAll: () -> Unit) {
    val c = HqTheme.colors
    val earned = medals.count { it.earned }
    HqCard(Modifier.fillMaxWidth(), onClick = onAll) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HqText("Medals", 17.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                HqText("$earned / ${medals.size}", 14.sp, color = c.muted)
            }
            // Earned first, then the next ones to get.
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                (medals.filter { it.earned } + medals.filter { !it.earned }).take(5).forEach { MedalBadge(it, 48.dp) }
            }
        }
    }
}

@Composable
private fun MedalBadge(m: Medal, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    val c = HqTheme.colors
    val context = LocalContext.current
    val key = if (m.earned) m.art else m.art + "_off"
    val img by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, key) { value = MedalArt.load(context, key) }
    val pic = img
    if (pic != null) androidx.compose.foundation.Image(pic, contentDescription = m.name, modifier = modifier.size(size))
    else Box(modifier.size(size).clip(CircleShape).background(c.track))
}

/** Every medal: earned in colour, the rest locked with how far along you are. */
@Composable
fun MedalsScreen(db: HqFitDatabase, onBack: () -> Unit) {
    val c = HqTheme.colors
    val stats by produceState<ProfileStats?>(null, db) { value = loadProfileStats(db) }
    var shown by remember { mutableStateOf<Medal?>(null) }
    shown?.let { MedalCloseUp(it) { shown = null } }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BackBar("Medals", onBack)
        val s = stats ?: return@Column
        val medals = medalsFor(s)
        HqText("${medals.count { it.earned }} / ${medals.size} earned", 15.sp, color = c.muted)
        medals.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { m ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).tickable(onClickLabel = m.name) { shown = m }.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MedalBadge(m, 88.dp)
                        HqText(m.name, 13.sp, FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2)
                        if (!m.earned) HqText(m.progress, 12.sp, color = c.muted)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * "Hi, Name": this month in three numbers. The accent colour grows out of your picture as a circle, the picture glides
 * from where it was to the middle, then the words rise in. Closing plays it backwards.
 */
@Composable
private fun RecapDialog(name: String, s: ProfileStats?, origin: Offset, onClose: () -> Unit) {
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    val reveal = remember { Animatable(0f) }
    val q = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    val ease = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f)
    androidx.compose.runtime.LaunchedEffect(Unit) {
        launch { reveal.animateTo(1f, androidx.compose.animation.core.tween(620, easing = ease)) }
        q.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 170f))
    }
    fun close() {
        if (closing) return
        closing = true
        scope.launch {
            launch { q.animateTo(0f, androidx.compose.animation.core.tween(300, easing = ease)) }
            kotlinx.coroutines.delay(80)
            reveal.animateTo(0f, androidx.compose.animation.core.tween(420, easing = ease))
            onClose()
        }
    }
    Dialog(onDismissRequest = { close() }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        // No grey dim or window animation: the reveal is the transition.
        val window = (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        androidx.compose.runtime.SideEffect { window?.setDimAmount(0f); window?.setWindowAnimations(0) }
        val density = LocalDensity.current
        var finalAt by remember { mutableStateOf(Offset.Zero) }
        var rootAt by remember { mutableStateOf(Offset.Zero) }
        Box(
            Modifier.fillMaxSize()
                .onGloballyPositioned { rootAt = it.positionOnScreen() }
                .graphicsLayer {
                    val maxR = kotlin.math.hypot(size.width, size.height)
                    val r = 42.dp.toPx() + (maxR - 42.dp.toPx()) * reveal.value
                    val o = if (origin == Offset.Zero) Offset(size.width / 2, size.height / 3) else origin - rootAt
                    clip = true
                    shape = androidx.compose.foundation.shape.GenericShape { _, _ -> addOval(androidx.compose.ui.geometry.Rect(o, r)) }
                }
                .background(Brush.verticalGradient(listOf(c.gradientStart, c.gradientEnd))),
        ) {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            ) {
                // The picture travels from its place on Profile to here, growing as it goes.
                AvatarCircle(
                    name, 112.dp,
                    Modifier.onGloballyPositioned { if (finalAt == Offset.Zero) finalAt = it.positionOnScreen() + Offset(it.size.width / 2f, it.size.height / 2f) }.graphicsLayer {
                        val k = q.value
                        val from = if (origin == Offset.Zero || finalAt == Offset.Zero) Offset.Zero else origin - finalAt
                        translationX = from.x * (1f - k); translationY = from.y * (1f - k)
                        val sc = 0.75f + 0.25f * k; scaleX = sc; scaleY = sc
                    },
                )
                @Composable
                fun Rise(step: Int, content: @Composable () -> Unit) {
                    Box(Modifier.graphicsLayer {
                        val a = ((q.value - 0.25f - step * 0.12f) / 0.5f).coerceIn(0f, 1f)
                        alpha = a; translationY = (1f - a) * with(density) { 28.dp.toPx() }
                    }) { content() }
                }
                Rise(0) { HqText("Hi, $name", 34.sp, FontWeight.Bold, c.onGradient) }
                val month = LocalDate.now().month.getDisplayName(TextStyle.FULL, Locale.UK)
                if (s == null || s.monthWorkouts == 0) {
                    Rise(1) { HqText("No workouts in $month yet.", 17.sp, color = c.onGradient.copy(alpha = 0.85f), textAlign = TextAlign.Center) }
                } else {
                    Rise(1) { HqText(month, 17.sp, color = c.onGradient.copy(alpha = 0.85f)) }
                    Rise(2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                            RecapNum(s.monthWorkouts.toString(), if (s.monthWorkouts == 1) "workout" else "workouts")
                            RecapNum(formatWhole(s.monthMinutes / 60.0), if (s.monthMinutes in 1..89) "hour" else "hours")
                            RecapNum(kgShort(s.monthKg), "kg")
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Rise(3) { HqPillButton("Close", onClick = { close() }, style = PillStyle.OnGradient) }
            }
        }
    }
}

/** One medal, big: it flips in on a spring and keeps a slow tilt, with its line and progress. */
@Composable
private fun MedalCloseUp(m: Medal, onClose: () -> Unit) {
    val c = HqTheme.colors
    val spin = remember { Animatable(-200f) }
    val haptic = LocalHapticFeedback.current
    androidx.compose.runtime.LaunchedEffect(m) {
        if (m.earned) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        spin.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 120f))
    }
    val sway = androidx.compose.animation.core.rememberInfiniteTransition(label = "sway")
    val tilt by sway.animateFloat(-10f, 10f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(2600, easing = androidx.compose.animation.core.FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "tilt")
    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.clip(RoundedCornerShape(28.dp)).background(c.card).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MedalBadge(m, 200.dp, Modifier.graphicsLayer { rotationY = spin.value + if (m.earned) tilt else 0f; cameraDistance = 12f * density })
            HqText(m.name, 22.sp, FontWeight.Bold, textAlign = TextAlign.Center)
            HqText(if (m.earned) m.line else m.progress, 15.sp, color = c.muted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            HqPillButton("Close", onClick = onClose, style = PillStyle.Tonal)
        }
    }
}

@Composable
private fun RecapNum(value: String, label: String) {
    val c = HqTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        uk.woozy.fit.designsystem.RollingNumber(value, 32.sp, FontWeight.Bold, c.onGradient)
        HqText(label, 14.sp, color = c.onGradient.copy(alpha = 0.8f))
    }
}


/** How sleep and energy (rated on the finish screen) line up with how strong you were that day. */
data class Readiness(val sleepPct: Int?, val energyPct: Int?, val rated: Int)

/**
 * For each rated workout, how strong you were: the average over its exercises of the best estimated 1RM that day
 * against your best on that exercise in the 90 days before. Then the low days (rated 1 or 2) against the rest. Needs
 * three of each before it says anything.
 */
suspend fun loadReadiness(db: HqFitDatabase): Readiness {
    val all = db.sessions().doneSince(0L).sortedBy { it.startedMs }
    val best = HashMap<Long, MutableList<Pair<Long, Double>>>()
    val scored = ArrayList<Triple<Int?, Int?, Double>>()
    all.forEach { s ->
        val work = db.sessions().sets(s.id).filter { it.done && it.setType != "warmup" && (it.weightKg ?: 0.0) > 0 && (it.reps ?: 0) > 0 }
        val ratios = work.groupBy { it.exerciseId }.mapNotNull { (ex, list) ->
            val today = list.maxOf { uk.woozy.fit.model.Strength.e1rm(uk.woozy.fit.model.SetPoint(it.weightKg!!, it.reps!!)) }
            val prior = best[ex].orEmpty().filter { it.first >= s.startedMs - 90L * 86_400_000L }.maxOfOrNull { it.second }
            best.getOrPut(ex) { mutableListOf() }.add(s.startedMs to today)
            prior?.takeIf { it > 0 }?.let { today / it }
        }
        if (ratios.isNotEmpty() && !s.light && (s.sleep != null || s.energy != null)) scored += Triple(s.sleep, s.energy, ratios.average())
    }
    fun pct(pick: (Triple<Int?, Int?, Double>) -> Int?): Int? {
        val low = scored.filter { (pick(it) ?: 0) in 1..2 }.map { it.third }
        val rest = scored.filter { (pick(it) ?: 0) >= 3 }.map { it.third }
        if (low.size < 3 || rest.size < 3) return null
        return ((low.average() / rest.average() - 1) * 100).roundToInt()
    }
    return Readiness(pct { it.first }, pct { it.second }, scored.size)
}

@Composable
fun ReadinessCard(db: HqFitDatabase) {
    val c = HqTheme.colors
    val r by produceState<Readiness?>(null, db) { value = loadReadiness(db) }
    HqCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val x = r
            if (x == null) { Box(Modifier.fillMaxWidth().height(60.dp)); return@Column }
            fun line(p: Int?, what: String): String? = when {
                p == null -> null
                p <= -2 -> "On $what days you lift ${-p}% less"
                p >= 2 -> "On $what days you still lift $p% more"
                else -> "${what.replaceFirstChar { it.uppercase() }} days barely change your lifts"
            }
            val lines = listOfNotNull(line(x.sleepPct, "short-sleep"), line(x.energyPct, "low-energy"))
            if (lines.isEmpty()) {
                HqText("Keep rating your sleep and energy after workouts", 15.sp, FontWeight.SemiBold)
                HqText("${x.rated} rated so far", 13.sp, color = c.muted)
            } else lines.forEach { HqText(it, 16.sp, FontWeight.SemiBold) }
        }
    }
}
