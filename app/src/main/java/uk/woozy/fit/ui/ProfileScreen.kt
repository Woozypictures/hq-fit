package uk.woozy.fit.ui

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
)

data class Medal(val name: String, val earned: Boolean, val progress: String)

fun medalsFor(s: ProfileStats): List<Medal> {
    fun count(n: Int, name: String) = Medal(name, s.workouts >= n, "${minOf(s.workouts, n)} / $n")
    fun tonnes(t: Int, name: String) = Medal(name, s.kg >= t * 1000.0, "${formatWhole(minOf(s.kg / 1000.0, t.toDouble()))} / $t t")
    fun weeks(n: Int, name: String) = Medal(name, s.bestWeekRun >= n, "${minOf(s.bestWeekRun, n)} / $n weeks")
    return listOf(
        count(1, "First workout"), count(10, "Ten workouts"), count(25, "25 workouts"), count(50, "50 workouts"),
        count(100, "100 workouts"), count(250, "250 workouts"),
        tonnes(1, "One tonne"), tonnes(10, "Ten tonnes"), tonnes(100, "100 tonnes"),
        weeks(4, "Four weeks running"), weeks(12, "Twelve weeks running"), weeks(52, "A year running"),
    )
}

suspend fun loadProfileStats(db: HqFitDatabase): ProfileStats {
    val zone = ZoneId.systemDefault()
    val all = db.sessions().doneSince(0L)
    val monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
    var minutes = 0L; var kg = 0.0; var mMin = 0L; var mKg = 0.0; var mCount = 0
    val weeks = sortedSetOf<LocalDate>()
    all.forEach { s ->
        val mins = ((s.endedMs ?: s.startedMs) - s.startedMs).coerceAtLeast(0) / 60000
        val k = db.sessions().sets(s.id).filter { it.done && it.setType != "warmup" }.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 0) }
        minutes += mins; kg += k
        if (s.startedMs >= monthStart) { mCount++; mMin += mins; mKg += k }
        weeks += Instant.ofEpochMilli(s.startedMs).atZone(zone).toLocalDate().with(java.time.DayOfWeek.MONDAY)
    }
    var best = 0; var run = 0; var prev: LocalDate? = null
    weeks.forEach { w -> run = if (prev != null && prev!!.plusWeeks(1) == w) run + 1 else 1; best = maxOf(best, run); prev = w }
    return ProfileStats(all.size, minutes, kg, best, mCount, mMin, mKg)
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
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Box(Modifier.size(44.dp).clip(CircleShape).tickable(onClickLabel = "Settings", onClick = onSettings), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = c.ink, modifier = Modifier.size(24.dp))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        AvatarCircle(name, 84.dp, Modifier.onGloballyPositioned { avatarAt = it.boundsInWindow().center }.graphicsLayer { scaleX = grow; scaleY = grow }.tickable(onClickLabel = "Edit profile", onClick = onEdit))
                        HqText(name, 28.sp, FontWeight.Bold, maxLines = 1)
                    }
                    val s = stats
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatChip(s?.workouts?.toString() ?: "-", "Workouts", Modifier.weight(1f))
                        StatChip(s?.let { formatWhole(it.minutes / 60.0) } ?: "-", "Hours", Modifier.weight(1f))
                        StatChip(s?.let { kgShort(it.kg) } ?: "-", if ((s?.kg ?: 0.0) >= 10_000) "lifted" else "kg lifted", Modifier.weight(1f))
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
private fun StatChip(value: String, label: String, modifier: Modifier = Modifier) {
    val c = HqTheme.colors
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(c.track).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HqText(value, 20.sp, FontWeight.Bold)
        HqText(label, 12.sp, color = c.muted)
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
private fun MedalBadge(m: Medal, size: androidx.compose.ui.unit.Dp) {
    val c = HqTheme.colors
    Box(
        Modifier.size(size).clip(CircleShape).background(
            if (m.earned) Brush.linearGradient(listOf(c.primary, c.primary.copy(alpha = 0.6f))) else Brush.linearGradient(listOf(c.track, c.track)),
        ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (m.earned) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock, contentDescription = m.name,
            tint = if (m.earned) c.onPrimary else c.muted, modifier = Modifier.size(size * 0.46f),
        )
    }
}

/** Every medal: earned in colour, the rest locked with how far along you are. */
@Composable
fun MedalsScreen(db: HqFitDatabase, onBack: () -> Unit) {
    val c = HqTheme.colors
    val stats by produceState<ProfileStats?>(null, db) { value = loadProfileStats(db) }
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
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MedalBadge(m, 72.dp)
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
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer {
                    val maxR = kotlin.math.hypot(size.width, size.height)
                    val r = 42.dp.toPx() + (maxR - 42.dp.toPx()) * reveal.value
                    val o = if (origin == Offset.Zero) Offset(size.width / 2, size.height / 3) else origin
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
                    Modifier.onGloballyPositioned { if (finalAt == Offset.Zero) finalAt = it.boundsInWindow().center }.graphicsLayer {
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

@Composable
private fun RecapNum(value: String, label: String) {
    val c = HqTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        HqText(value, 32.sp, FontWeight.Bold, c.onGradient)
        HqText(label, 14.sp, color = c.onGradient.copy(alpha = 0.8f))
    }
}
