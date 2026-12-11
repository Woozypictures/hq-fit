package uk.woozy.fit.ui

import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.graphics.drawscope.withTransform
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
data class Medal(val name: String, val earned: Boolean, val progress: String, val art: String = "", val line: String = "", val frac: Float = if (earned) 1f else 0f)

fun medalsFor(s: ProfileStats): List<Medal> {
    fun m(art: String, name: String, have: Number, goal: Number, unit: String, line: String): Medal {
        val h = have.toDouble(); val g = goal.toDouble()
        return Medal(name, h >= g, "${formatWhole(minOf(h, g))} / ${formatWhole(g)}$unit", art, line, (h / g).toFloat().coerceIn(0f, 1f))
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
 * you scroll, and tapping the picture opens this month's recap.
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

    // Tapping the picture opens the recap; the picture and height are changed in Settings, Profile.


    Box(Modifier.fillMaxSize()) {
        ProgressScreen(
            db = db, onRecords = onRecords, onScale = onScale, onPast = onPast, onMeasure = onMeasure, onPhotos = onPhotos,
            scroll = scroll,
            // Training cards (volume, muscles, sleep and energy) moved to Train; photos sit straight under the medals.
            page = "profile_v2", defaults = listOf("body", "weight", "consistency", "calories"),
            header = {
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // GymMane's banner: the same blue card as Today's workout, with the picture overlapping its foot.
                    Box(Modifier.fillMaxWidth().height(186.dp)) {
                        uk.woozy.fit.designsystem.GradientCard(Modifier.fillMaxWidth().height(140.dp)) {
                            Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                                Row(
                                    Modifier.height(36.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f))
                                        .tickable(onClickLabel = "Edit profile", onClick = onEdit).padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(androidx.compose.material.icons.Icons.Rounded.Edit, contentDescription = null, tint = c.onGradient, modifier = Modifier.size(16.dp))
                                    HqText("Edit profile", 13.sp, FontWeight.SemiBold, c.onGradient)
                                }
                                Box(Modifier.size(44.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f)).tickable(onClickLabel = "Settings", onClick = onSettings), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = c.onGradient, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                        Row(Modifier.align(Alignment.BottomStart).padding(start = 16.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Box(Modifier.size(92.dp).clip(CircleShape).background(c.page), contentAlignment = Alignment.Center) {
                                AvatarCircle(name, 84.dp, Modifier.onGloballyPositioned { avatarAt = it.positionOnScreen() + Offset(it.size.width / 2f, it.size.height / 2f) }.graphicsLayer { alpha = if (recap) 0f else 1f }.tickable(onClickLabel = "Open your recap") { recap = true })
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
        // Once the banner has scrolled away, GymMane's blue bar slides in with your name in the middle.
        TabTopBar(name, scroll, after = 150.dp, hero = true)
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

/** GymMane's medal strip: swipe across every medal (earned first); tap one to spin it; See all opens the page. */
@Composable
private fun MedalsRow(medals: List<Medal>, onAll: () -> Unit) {
    val c = HqTheme.colors
    val earned = medals.count { it.earned }
    var shown by remember { mutableStateOf<Medal?>(null) }
    shown?.let { MedalSheet(it) { shown = null } }
    val seenCtx = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(shown) { if (shown != null) MedalSeen.markSeen(seenCtx, earned) }
    HqCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                HqText("Medals", 17.sp, FontWeight.SemiBold)
                HqText("  $earned / ${medals.size}", 15.sp, FontWeight.SemiBold, c.muted, modifier = Modifier.weight(1f))
                HqText("See all", 14.sp, FontWeight.SemiBold, c.primary, modifier = Modifier.clip(CircleShape).tickable(onClickLabel = "All medals", onClick = onAll).padding(horizontal = 10.dp, vertical = 6.dp))
            }
            androidx.compose.foundation.lazy.LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val ordered = medals.filter { it.earned } + medals.filter { !it.earned }.sortedByDescending { it.frac }
                items(ordered.size) { k ->
                    val m = ordered[k]
                    Column(
                        Modifier.width(76.dp).clip(RoundedCornerShape(16.dp)).tickable(onClickLabel = m.name) { shown = m },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Coin(m, 64.dp, { 16f }, slices = 8)
                        HqText(m.name, 11.sp, FontWeight.Medium, if (m.earned) c.ink else c.muted, textAlign = TextAlign.Center, maxLines = 2)
                    }
                }
            }
        }
    }
}

@Composable
private fun MedalBadge(m: Medal, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier, shine: (() -> Float)? = null) {
    val c = HqTheme.colors
    val context = LocalContext.current
    val key = if (m.earned) m.art else m.art + "_off"
    val img by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, key) { value = MedalArt.load(context, key) }
    val pic = img
    // Earned medals catch the light now and then on their own; the big one in the sheet follows the spin instead.
    // Android 13 and newer: real metal, lit per pixel by a light that moves (see MedalMetal). Older phones get the
    // painted glint instead.
    val metal: Any? = remember { if (android.os.Build.VERSION.SDK_INT >= 33) MedalMetal.create() else null }
    val phase = shine ?: if (metal != null) rememberDrift() else if (m.earned) rememberGlint() else null
    val strength = if (m.earned) 1f else 0.45f
    if (pic != null) androidx.compose.foundation.Image(
        pic, contentDescription = m.name,
        modifier = modifier.size(size).then(
            when {
                metal != null && phase != null && android.os.Build.VERSION.SDK_INT >= 33 -> Modifier.graphicsLayer { renderEffect = MedalMetal.effect(metal as android.graphics.RuntimeShader, this.size.width, this.size.height, phase(), strength) }
                phase != null -> Modifier.medalShine({ val t = phase(); ((t + 0.4f) % 1.8f + 1.8f) % 1.8f - 0.4f }, if (m.earned) 0.55f else 0.22f)
                else -> Modifier
            },
        ),
    )
    else Box(modifier.size(size).clip(CircleShape).background(c.track))
}

/**
 * Every medal, laid out like GymMane: a summary card (earned of total, a percentage and a bar), then the earned
 * medals and the locked ones as two-column tiles. Tap any medal to spin it.
 */
@Composable
fun MedalsScreen(db: HqFitDatabase, onBack: () -> Unit) {
    val c = HqTheme.colors
    val stats by produceState<ProfileStats?>(null, db) { value = loadProfileStats(db) }
    var shown by remember { mutableStateOf<Medal?>(null) }
    shown?.let { MedalSheet(it) { shown = null } }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        BackBar("Medals", onBack)
        val s = stats ?: return@Column
        val medals = medalsFor(s)
        val won = medals.filter { it.earned }
        val seenCtx = LocalContext.current
        androidx.compose.runtime.LaunchedEffect(won.size) { MedalSeen.markSeen(seenCtx, won.size) }
        val locked = medals.filter { !it.earned }.sortedByDescending { it.frac }
        val pct = won.size.toFloat() / medals.size
        HqCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(c.track), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = c.primary, modifier = Modifier.size(26.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            uk.woozy.fit.designsystem.RollingNumber("${won.size}", 30.sp, FontWeight.Bold)
                            HqText(" / ${medals.size}", 17.sp, FontWeight.SemiBold, c.muted, modifier = Modifier.padding(bottom = 4.dp))
                        }
                        HqText("EARNED", 11.sp, FontWeight.SemiBold, c.muted, letterSpacing = androidx.compose.ui.unit.TextUnit(0.14f, androidx.compose.ui.unit.TextUnitType.Em))
                    }
                    HqText("${(pct * 100).roundToInt()}%", 17.sp, FontWeight.Bold, c.primary)
                }
                uk.woozy.fit.designsystem.HqProgressBar(pct, c.primary)
            }
        }
        @Composable
        fun group(label: String, list: List<Medal>) {
            if (list.isEmpty()) return
            Row(Modifier.padding(start = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                HqText(label, 12.sp, FontWeight.SemiBold, c.muted, letterSpacing = androidx.compose.ui.unit.TextUnit(0.14f, androidx.compose.ui.unit.TextUnitType.Em))
                HqText("  ${list.size}", 12.sp, FontWeight.Bold, c.ink)
            }
            list.chunked(2).forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEachIndexed { k, m ->
                        HqCard(Modifier.weight(1f).riseIn("medal:${m.art}", r * 2 + k), onClick = { shown = m }) {
                            Column(Modifier.fillMaxWidth().padding(vertical = 22.dp, horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Coin(m, 92.dp, { 16f }, slices = 10)
                                HqText(m.name, 15.sp, FontWeight.SemiBold, if (m.earned) c.ink else c.muted, textAlign = TextAlign.Center, maxLines = 1)
                                HqText(if (m.earned) m.line else m.progress, 12.sp, color = c.muted, textAlign = TextAlign.Center, maxLines = 2)
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        group("EARNED", won)
        group("LOCKED", locked)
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

/**
 * One medal in a sheet, as in GymMane: drag the medal to spin it a full turn either way (it keeps spinning with the
 * flick and settles face on), with its name, line and progress under it.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun MedalSheet(m: Medal, onClose: () -> Unit) {
    val c = HqTheme.colors
    val haptic = LocalHapticFeedback.current
    androidx.compose.runtime.LaunchedEffect(m) { if (m.earned) haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onClose, containerColor = c.card) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SpinMedal(m, 220.dp)
            HqText("Drag the medal to spin it", 12.sp, color = c.muted)
            Spacer(Modifier.height(4.dp))
            HqText(m.name, 24.sp, FontWeight.Bold, textAlign = TextAlign.Center)
            HqText(m.line, 15.sp, color = c.muted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            uk.woozy.fit.designsystem.HqProgressBar(m.frac, c.primary)
            HqText(if (m.earned) "Earned" else m.progress, 13.sp, color = c.muted)
        }
    }
}

/**
 * A medal you can spin, drawn as a solid coin. Drag to turn it; a flick carries on and slows, then it settles near
 * face on. At rest it sits a little turned and sways slowly, so its edge always shows.
 */
@Composable
private fun SpinMedal(m: Medal, size: androidx.compose.ui.unit.Dp) {
    val scope = rememberCoroutineScope()
    val view = androidx.compose.ui.platform.LocalView.current
    val angle = remember { Animatable(-200f) }
    val rest = -18f
    androidx.compose.runtime.LaunchedEffect(m) { angle.animateTo(rest, spring(dampingRatio = 0.55f, stiffness = 90f)) }
    val still = uk.woozy.fit.designsystem.rememberReduceMotion()
    val sway = if (still) null else androidx.compose.animation.core.rememberInfiniteTransition(label = "sway")
        .animateFloat(-1f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(3600, easing = androidx.compose.animation.core.FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "sway")
    var held by remember { mutableStateOf(false) }
    Box(
        Modifier.size(size).pointerInput(m) {
            val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
            detectHorizontalDragGestures(
                onDragStart = { held = true; tracker.resetTracking(); scope.launch { angle.stop() } },
                onDragEnd = {
                    held = false
                    val v = tracker.calculateVelocity().x * 0.5f
                    scope.launch {
                        val end = angle.animateDecay(v, androidx.compose.animation.core.exponentialDecay(frictionMultiplier = 1.6f)).endState.value
                        angle.animateTo(kotlin.math.round((end - rest) / 360f) * 360f + rest, spring(dampingRatio = 0.6f, stiffness = 160f))
                        uk.woozy.fit.designsystem.crispTick(view)
                    }
                },
            ) { change, dx ->
                change.consume()
                tracker.addPosition(change.uptimeMillis, change.position)
                scope.launch { angle.snapTo(angle.value + dx * 0.6f) }
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Coin(m, size, { angle.value + if (held || angle.isRunning) 0f else (sway?.value ?: 0f) * 9f }, slices = 22)
    }
}

/**
 * A medal as a solid coin seen at [angle] degrees about its upright axis (0 is face on). Orthographic: the face
 * narrows by cos, and the body is the medal's own outline stacked from back to front along the axis (so round and
 * hexagonal medals both get the right edge), darker metal with a lighter middle like a rolled rim, a little brighter
 * on the side the light is on. A soft shadow sits under it. The face, with its moving metal light, goes on top;
 * past 90 degrees you see the back, mirrored.
 */
@Composable
private fun Coin(m: Medal, size: androidx.compose.ui.unit.Dp, angle: () -> Float, slices: Int = 12) {
    val context = LocalContext.current
    val key = if (m.earned) m.art else m.art + "_off"
    val img by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, key) { value = MedalArt.load(context, key) }
    val idle = rememberGlint(period = 5200)
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        // Shadow: narrower and fainter as the coin turns edge on.
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val k = kotlin.math.abs(kotlin.math.cos(Math.toRadians(angle().toDouble()))).toFloat()
            val w = this.size.width * (0.42f + 0.38f * k); val h = this.size.height * 0.07f
            val centre = Offset(this.size.width / 2, this.size.height * 0.985f)
            drawOval(
                Brush.radialGradient(listOf(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.16f), androidx.compose.ui.graphics.Color.Transparent), centre, w / 2),
                topLeft = Offset(centre.x - w / 2, centre.y - h / 2), size = androidx.compose.ui.geometry.Size(w, h),
            )
        }
        val pic = img
        if (pic != null) androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val rad = Math.toRadians(angle().toDouble())
            val cos = kotlin.math.cos(rad).toFloat(); val sin = kotlin.math.sin(rad).toFloat()
            val t = this.size.width * 0.11f
            val sx = kotlin.math.abs(cos).coerceAtLeast(0.015f)
            val front = cos >= 0f
            val dst = androidx.compose.ui.unit.IntSize(this.size.width.toInt(), this.size.height.toInt())
            for (i in 0 until slices) {
                val k = i / slices.toFloat()
                // Far to near: from the face away from you to the one facing you.
                val z = if (front) -t / 2 + t * k else t / 2 - t * k
                val bump = kotlin.math.sin(Math.PI * k).toFloat()
                val l = (0.40f + 0.24f * bump + 0.10f * kotlin.math.abs(sin)).coerceIn(0f, 1f)
                val cm = androidx.compose.ui.graphics.ColorMatrix().apply { setToScale(l, l * 0.97f, l * 0.92f, 1f) }
                withTransform({
                    translate(left = z * sin)
                    scale(sx, 1f, pivot = center)
                }) { drawImage(pic, dstSize = dst, colorFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(cm)) }
            }
        }
        // The face (or the back, mirrored), at the near end of the body, with its metal light following the turn.
        MedalBadge(m, size, Modifier.graphicsLayer {
            val rad = Math.toRadians(angle().toDouble())
            val cos = kotlin.math.cos(rad).toFloat(); val sin = kotlin.math.sin(rad).toFloat()
            val t = this.size.width * 0.11f
            translationX = (if (cos >= 0f) t / 2 else -t / 2) * sin
            scaleX = (if (cos >= 0f) 1f else -1f) * kotlin.math.abs(cos).coerceAtLeast(0.015f)
        }, shine = { idle() + angle() / 220f })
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


/**
 * Where a glint sits across a medal (-0.4 to 1.4, off one corner to off the other). It sweeps across in the first
 * part of each [period] and rests off the edge the rest of the time; it stays off with reduce motion.
 */
@Composable
private fun rememberGlint(period: Int = 4200): () -> Float {
    val still = uk.woozy.fit.designsystem.rememberReduceMotion()
    if (still) return { -0.4f }
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "glint").animateFloat(
        -0.4f, 1.4f,
        androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.keyframes {
                durationMillis = period
                -0.4f at 0
                1.4f at (period * 0.32f).toInt() using androidx.compose.animation.core.FastOutSlowInEasing
                1.4f at period
            },
        ),
        label = "pos",
    )
    return { t.value }
}

/**
 * GymMane's metal shine, drawn without a shader: a soft diagonal band of light, plus a thin bright core, painted
 * only where the medal is (SrcAtop), at the position [pos] gives (0 is the top-left corner, 1 the bottom-right).
 */
private fun Modifier.medalShine(pos: () -> Float, strength: Float): Modifier = this
    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val t = pos()
        if (t < -0.35f || t > 1.35f) return@drawWithContent
        val w = size.width; val h = size.height
        val centre = Offset(t * w, t * h)
        val len = kotlin.math.sqrt(w * w + h * h)
        val dir = Offset(w / len, h / len)
        val white = androidx.compose.ui.graphics.Color.White
        fun band(half: Float, a: Float) = Brush.linearGradient(
            0f to white.copy(alpha = 0f), 0.5f to white.copy(alpha = a), 1f to white.copy(alpha = 0f),
            start = centre - dir * half, end = centre + dir * half,
        )
        drawRect(band(len * 0.16f, strength * 0.7f), blendMode = androidx.compose.ui.graphics.BlendMode.SrcAtop)
        drawRect(band(len * 0.035f, strength), blendMode = androidx.compose.ui.graphics.BlendMode.SrcAtop)
    }


/** A slow, endless drift of the light (phase 0 to 2 over 9 seconds, linear); still with reduce motion. */
@Composable
private fun rememberDrift(): () -> Float {
    val still = uk.woozy.fit.designsystem.rememberReduceMotion()
    if (still) return { 0.3f }
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "drift").animateFloat(
        0f, 2f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(9000, easing = androidx.compose.animation.core.LinearEasing)),
        label = "phase",
    )
    return { t.value }
}

/**
 * GymMane's metal medal, on the GPU (AGSL, Android 13+). The medal picture's own shading becomes a bump map; a
 * gentle dome is added so the coin bulges; then each pixel is lit by a key light that circles with [turn], a
 * studio of soft light strips seen in reflection, and a cool rim (Fresnel). Highlights take the metal's own colour,
 * as real bronze, silver and gold do. [turn] is a phase: the lighting repeats every 2.
 */
@androidx.annotation.RequiresApi(33)
private object MedalMetal {
    private const val SRC = """
uniform shader image;
uniform float2 size;
uniform float turn;
uniform float strength;

float lum(float3 c) { return dot(c, float3(0.299, 0.587, 0.114)); }

half4 main(float2 p) {
    float4 s = image.eval(p);
    if (s.a < 0.004) { return half4(s); }
    float3 base = s.rgb / s.a;
    float e = max(size.x / 140.0, 1.0);
    float hl = lum(image.eval(p - float2(e, 0.0)).rgb);
    float hr = lum(image.eval(p + float2(e, 0.0)).rgb);
    float hu = lum(image.eval(p - float2(0.0, e)).rgb);
    float hd = lum(image.eval(p + float2(0.0, e)).rgb);
    float2 uv = (p / size) * 2.0 - 1.0;
    float3 n = normalize(float3((hl - hr) * 2.4 - uv.x * 0.4, (hu - hd) * 2.4 - uv.y * 0.4, 1.0));
    float a = turn * 3.14159265;
    float3 l = normalize(float3(sin(a) * 0.9, -0.55, 0.75));
    float3 v = float3(0.0, 0.0, 1.0);
    float3 h = normalize(l + v);
    float spec = pow(max(dot(n, h), 0.0), 46.0);
    float diff = max(dot(n, l), 0.0);
    float3 r = reflect(-v, n);
    float env = smoothstep(0.55, 1.0, cos((r.x * 2.2 + r.y * 0.6) * 3.14159265 + a * 1.4));
    float fres = pow(1.0 - clamp(n.z, 0.0, 1.0), 3.0);
    float3 tint = mix(base, float3(lum(base)), 0.15) * 0.65 + float3(0.35);
    float3 col = base * (0.80 + 0.30 * diff) + tint * (spec * 1.25 + env * 0.42) * strength + float3(fres * 0.22 * strength);
    col = clamp(col, 0.0, 1.0);
    return half4(half3(col * s.a), half(s.a));
}
"""
    fun create(): android.graphics.RuntimeShader = android.graphics.RuntimeShader(SRC)

    fun effect(sh: android.graphics.RuntimeShader, w: Float, h: Float, turn: Float, strength: Float): androidx.compose.ui.graphics.RenderEffect {
        sh.setFloatUniform("size", w, h)
        sh.setFloatUniform("turn", turn)
        sh.setFloatUniform("strength", strength)
        return android.graphics.RenderEffect.createRuntimeShaderEffect(sh, "image").asComposeRenderEffect()
    }
}


/**
 * How many earned medals you had last time you looked at them (Medals page or a medal's sheet), so the Profile tab
 * can show a dot for a new one. [tick] changes when it is updated, so the nav redraws.
 */
object MedalSeen {
    var tick by androidx.compose.runtime.mutableIntStateOf(0)
        private set
    private fun p(c: android.content.Context) = c.getSharedPreferences("medals", android.content.Context.MODE_PRIVATE)
    fun seen(c: android.content.Context): Int = p(c).getInt("seen", -1)
    fun markSeen(c: android.content.Context, earned: Int) {
        if (seen(c) == earned) return
        p(c).edit().putInt("seen", earned).apply()
        tick++
    }
}
