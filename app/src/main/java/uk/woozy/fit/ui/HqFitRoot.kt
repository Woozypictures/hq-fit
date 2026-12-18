package uk.woozy.fit.ui

import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import uk.woozy.fit.designsystem.topoBackground
import uk.woozy.fit.designsystem.topEdgeFade
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.debounce
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material.icons.rounded.Add
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.data.db.ScheduledWorkoutEntity
import uk.woozy.fit.data.db.Sessions
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import uk.woozy.fit.data.db.WaterEntryEntity
import uk.woozy.fit.model.Meal
import uk.woozy.fit.model.Nutrients
import uk.woozy.fit.data.db.Diary
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import uk.woozy.fit.designsystem.BarItem
import uk.woozy.fit.designsystem.GlassItem
import uk.woozy.fit.designsystem.GlassNavHeight
import uk.woozy.fit.designsystem.GlassNavLift
import uk.woozy.fit.designsystem.GlassPillNav
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import uk.woozy.fit.designsystem.glass
import androidx.compose.ui.text.font.FontWeight
import uk.woozy.fit.designsystem.HqText
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import uk.woozy.fit.designsystem.GlassMenuItem
import uk.woozy.fit.designsystem.frostedContent
import uk.woozy.fit.designsystem.GlassRoundButton
import uk.woozy.fit.designsystem.LocalGlassInset
import uk.woozy.fit.designsystem.glassSource
import uk.woozy.fit.designsystem.glassStyle
import uk.woozy.fit.designsystem.rememberGlassBackdrop
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.SectionLabel
import uk.woozy.fit.model.ThemeMode
import uk.woozy.fit.designsystem.tickable

private object Routes {
    const val TODAY = "today"
    const val TRAIN = "train"
    const val DIARY = "diary"
    const val PROGRESS = "progress"
    const val PROFILE = "me"
    const val MEDALS = "medals"
    const val JOURNAL = "journal"
    const val JOURNAL_EDIT = "journal_edit"
    const val TOOLS = "tools"
    const val SETTINGS = "settings"
    const val DESIGN = "design"
    const val SCALE = "scale"
    const val HEALTH = "health"
    const val BACKUP = "backup"
    const val EDIT = "edit"
    const val RECIPE = "recipe"
    const val NUTRIENTS = "nutrients"
    const val TARGETS = "targets"
    const val PAST = "past"
    const val TRAINING = "training"
    const val REARRANGE = "rearrange"
    const val PROGRAMMES = "programmes"
    const val NEW_EXERCISE = "newexercise"
    const val WORKOUT = "workout"
    const val SUMMARY = "summary"
    const val RECORDS = "records"
    const val ADD = "add"
    const val CUSTOM_FOOD = "customfood"
    const val SCAN = "scan"
    const val HISTORY = "history"
    const val PREVIEW = "preview"
    const val LIBRARY = "library"
    const val TIMELINE = "timeline"
    const val MEASURE = "measure"
    const val PHOTOS = "photos"
}

/** Today, Train, (+), Diary, Progress. The + sits between the second and third tab. */
/** Last good Health Connect numbers for a day, kept in prefs so a cold start paints them before Health Connect answers. */
private object HealthCache {
    private fun p(c: android.content.Context) = c.getSharedPreferences("health_cache", android.content.Context.MODE_PRIVATE)
    fun load(c: android.content.Context, date: String): uk.woozy.fit.health.HealthSnapshot? {
        val pr = p(c)
        if (pr.getString("date", null) != date) return null
        fun l(k: String) = if (pr.contains(k)) pr.getLong(k, 0) else null
        return uk.woozy.fit.health.HealthSnapshot(l("steps"), l("sleep"), l("rhr"), if (pr.contains("kcal")) pr.getFloat("kcal", 0f).toDouble() else null, l("watch"))
    }
    fun save(c: android.content.Context, date: String, h: uk.woozy.fit.health.HealthSnapshot) {
        p(c).edit().clear().putString("date", date).apply {
            h.steps?.let { putLong("steps", it) }; h.sleepMinutes?.let { putLong("sleep", it) }; h.restingHr?.let { putLong("rhr", it) }
            h.activeKcal?.let { putFloat("kcal", it.toFloat()) }; h.watchLastMs?.let { putLong("watch", it) }
        }.apply()
    }
}

private val tabRoutes = listOf(Routes.TODAY, Routes.TRAIN, Routes.DIARY, Routes.PROFILE)

/** The tab Fit opens on: the one chosen in Settings, or the last one used. */
internal fun startRouteFor(c: android.content.Context): String {
    val p = c.getSharedPreferences("display", android.content.Context.MODE_PRIVATE)
    val k = p.getString("start_tab", "today") ?: "today"
    return when (k) {
        "train" -> Routes.TRAIN; "diary" -> Routes.DIARY; "profile" -> Routes.PROFILE
        "last" -> p.getString("last_tab", null)?.takeIf { it in tabRoutes } ?: Routes.TODAY
        else -> Routes.TODAY
    }
}

/**
 * A destination with its own width cap (wide for tabs, narrower for forms), so the cap never changes while two pages
 * cross-fade. Capping the whole NavHost by the current route squeezed the outgoing page into the new width mid-fade.
 */
private fun androidx.navigation.NavGraphBuilder.capped(
    route: String,
    arguments: List<androidx.navigation.NamedNavArgument> = emptyList(),
    content: @androidx.compose.runtime.Composable androidx.compose.animation.AnimatedContentScope.(androidx.navigation.NavBackStackEntry) -> Unit,
) = composable(route, arguments) { entry ->
    val scope = this
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.TopCenter) {
        androidx.compose.foundation.layout.Box(Modifier.widthIn(max = if (route in tabRoutes) CARDS_MAX else FORM_MAX).fillMaxSize()) { scope.content(entry) }
    }
}

private val barItems = listOf(
    BarItem("Home", Icons.Rounded.Home),
    BarItem("Train", Icons.Rounded.FitnessCenter),
    BarItem("Diary", Icons.Rounded.Restaurant),
    BarItem("Profile", Icons.Rounded.Person),
)
// Outlined when not picked, filled when picked (Material's convention).
private val barOutlines = listOf(
    androidx.compose.material.icons.Icons.Outlined.Home,
    androidx.compose.material.icons.Icons.Outlined.FitnessCenter,
    androidx.compose.material.icons.Icons.Outlined.Restaurant,
    androidx.compose.material.icons.Icons.Outlined.Person,
)

/** +1 when moving right (or pushing a page), -1 when moving left (or going back). */
private fun tabDir(from: String?, to: String?, pop: Boolean = false): Int {
    val a = tabRoutes.indexOf(from); val b = tabRoutes.indexOf(to)
    return if (a >= 0 && b >= 0) (if (b > a) 1 else -1) else if (pop) -1 else 1
}
// GymMane's page change (380 ms): the old page fades out first (about 110 ms) while shrinking a touch, then the new
// one fades in, settling from a small shift and a 3% zoom. Between tabs the shift is sideways towards the tab you
// picked; opening or closing a page it is a short rise or drop.
private val gmEase = androidx.compose.animation.core.CubicBezierEasing(0.215f, 0.61f, 0.355f, 1f)
private fun sideways(from: String?, to: String?) = from in tabRoutes && to in tabRoutes
private fun pageEnter(dir: Int, side: Boolean = true): androidx.compose.animation.EnterTransition {
    val spec = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(240, delayMillis = 40, easing = gmEase)
    val move = if (side) androidx.compose.animation.slideInHorizontally(spec) { w -> dir * w / 15 }
    else androidx.compose.animation.slideInVertically(spec) { h -> dir * h / 40 }
    // Move and fade only: scaling a whole page re-draws every card each frame (the stutter). Same in HQ and the desktop.
    val fade = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220, delayMillis = 40, easing = gmEase))
    // Reduce effects: pages fade only.
    return if (uk.woozy.fit.designsystem.ReduceEffects.on) fade else move + fade
}
private fun pageExit(dir: Int, side: Boolean = true): androidx.compose.animation.ExitTransition {
    val spec = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(140, easing = androidx.compose.animation.core.FastOutLinearInEasing)
    val move = if (side) androidx.compose.animation.slideOutHorizontally(spec) { w -> -dir * w / 22 }
    else androidx.compose.animation.slideOutVertically(spec) { h -> -dir * h / 110 }
    val fade = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(100))
    return if (uk.woozy.fit.designsystem.ReduceEffects.on) fade else move + fade
}

private fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun HqFitRoot(
    db: HqFitDatabase,
    off: uk.woozy.fit.data.off.OffClient,
    container: uk.woozy.fit.AppContainer,
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    frosted: Boolean,
    onFrosted: (Boolean) -> Unit,
    scheme: String,
    onScheme: (String) -> Unit,
) {
    val nav = rememberNavController()
    val syncContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    androidx.compose.runtime.LaunchedEffect(db) {
        // Send anything new to Health Connect each time the app opens. Failures are shown in Settings, never as crashes.
        runCatching { uk.woozy.fit.health.HealthSync.run(syncContext, db, uk.woozy.fit.health.HealthGateway(syncContext)) }
        uk.woozy.fit.CheckInReminder.schedule(syncContext)
    }
    var refreshTick by remember { mutableStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    // Live pipeline. (1) Back in the app: re-read Health Connect at once, and sync if the last one is over 2 min old.
    // (2) While open: re-read every 2 min, so the watch's steps and calories tick along. (3) After anything is logged
    // (food, water, a weight, a workout): the diary updates instantly from the local database, then a quick
    // Health Connect sync follows 6s after the last change, so HQ and Samsung Health catch up without a refresh.
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    val syncScope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                refreshTick++
                if (System.currentTimeMillis() - uk.woozy.fit.health.HealthSync.lastSyncMs(syncContext) > 120_000) syncScope.launch {
                    refreshing = true
                    runCatching { uk.woozy.fit.health.HealthSync.run(syncContext, db, uk.woozy.fit.health.HealthGateway(syncContext), quick = true) }
                    refreshing = false
                    refreshTick++
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    androidx.compose.runtime.LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            while (true) { kotlinx.coroutines.delay(120_000); refreshTick++ }
        }
    }
    androidx.compose.runtime.LaunchedEffect(db) {
        val changes = kotlinx.coroutines.flow.callbackFlow {
            val o = object : androidx.room.InvalidationTracker.Observer(arrayOf("diary_entry", "water_entry", "weight_entry", "workout_session")) {
                override fun onInvalidated(tables: Set<String>) { trySend(Unit) }
            }
            db.invalidationTracker.addObserver(o)
            awaitClose { db.invalidationTracker.removeObserver(o) }
        }
        @OptIn(kotlinx.coroutines.FlowPreview::class)
        changes.debounce(6_000).collect {
            runCatching { uk.woozy.fit.health.HealthSync.run(syncContext, db, uk.woozy.fit.health.HealthGateway(syncContext), quick = true) }
            refreshTick++
        }
    }
    val today = rememberToday()
    // Stale-while-revalidate: today's last good steps/kcal show instantly (also after a restart), and a refresh only
    // replaces them when it succeeds, so the cards never drop back to "-" and jump.
    var health by remember(today) { mutableStateOf(HealthCache.load(syncContext, today.toString())) }
    androidx.compose.runtime.LaunchedEffect(db, refreshTick, today) {
        runCatching {
            val g = uk.woozy.fit.health.HealthGateway(syncContext)
            if (!g.available) null else g.snapshot(today.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant(), java.time.Instant.now())
        }.getOrNull()?.let { health = it; HealthCache.save(syncContext, today.toString(), it) }
    }
    // One line on Today when Health Connect needs attention; nothing at all when it is fine (as in HQ).
    val problem by androidx.compose.runtime.produceState<String?>(null, db, refreshTick) {
        value = runCatching {
            val g = uk.woozy.fit.health.HealthGateway(syncContext)
            val status = uk.woozy.fit.health.HealthSync.lastStatus(syncContext)
            when {
                !g.available -> null
                g.granted().intersect(uk.woozy.fit.health.HealthGateway.allPermissions).isEmpty() -> "Health Connect is not set up, so steps, calories burned and syncing are off"
                status.startsWith("Sync failed") || status.startsWith("Grant") -> "Health Connect: $status"
                else -> null
            }
        }.getOrNull()
    }
    val sundayDate = remember(today) { today.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY)).toString() }
    val ticksFlow = remember(db, sundayDate) { db.checkIns().observe(sundayDate) }
    val ticks by ticksFlow.collectAsState(initial = emptyList())
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    var quickAdd by remember { mutableStateOf(false) }
    var refreshToast by remember { mutableStateOf(0L) }
    var toastText by remember { mutableStateOf("") }
    // App-wide Undo: deletes anywhere offer it here (see Undo.kt).
    var undoText by remember { mutableStateOf("") }
    var undoAction by remember { mutableStateOf<(suspend () -> Unit)?>(null) }
    var undoTick by remember { mutableStateOf(0L) }
    val undoHost = remember { UndoHost { text, act -> undoText = text; undoAction = act; undoTick = System.nanoTime() } }
    LaunchedEffect(undoTick) { if (undoTick > 0) { kotlinx.coroutines.delay(6000); undoAction = null } }
    var waterFocus by remember { mutableStateOf(0L) }
    val calendarFlow = remember(db, today) {
        db.schedule().observeBetween(today.with(DayOfWeek.MONDAY).toString(), today.plusDays(70).toString())
    }
    val calendar by calendarFlow.collectAsState(initial = emptyList())
    LaunchedEffect(Unit) { uk.woozy.fit.TrainingReminders.schedule(syncContext) }
    LaunchedEffect(Unit) {
        val ob = syncContext.getSharedPreferences("onboard", android.content.Context.MODE_PRIVATE)
        if (ob.getBoolean("profile", false)) { ob.edit().remove("profile").apply(); kotlinx.coroutines.delay(400); runCatching { nav.navigate("settings_profile") } }
    }
    // Planned days for the training reminder (the receiver cannot open the encrypted database).
    LaunchedEffect(calendar) { if (calendar.isNotEmpty()) uk.woozy.fit.TrainingReminders.setPlanned(syncContext, calendar.filter { it.status == "planned" }.map { it.date }.toSet()) }
    val scope = rememberCoroutineScope()
    val activeFlow = remember(db) { db.sessions().observeActive() }
    val active by activeFlow.collectAsState(initial = null)
    // Opening the app with a workout still running goes straight back into it (GymMane), once per launch, and
    // only for a workout started in the last 12 hours (an old past-day log stays behind the bar on Home).
    LaunchedEffect(Unit) {
        if (LaunchResume.done) return@LaunchedEffect
        LaunchResume.done = true
        val a = db.sessions().active() ?: return@LaunchedEffect
        if (System.currentTimeMillis() - a.startedMs > 12 * 3_600_000L) return@LaunchedEffect
        kotlinx.coroutines.delay(300)
        if (nav.currentDestination?.route?.startsWith(Routes.WORKOUT) != true) runCatching { nav.navigate("${Routes.WORKOUT}/${a.id}") }
    }
    fun startOrResume(s: ScheduledWorkoutEntity) {
        scope.launch {
            val id = Sessions.start(db, s, System.currentTimeMillis(), WorkoutPrefs.weightStep(syncContext), WorkoutPrefs.barKg(syncContext), deload = WorkoutPrefs.deloadNow(syncContext))
            nav.navigate("${Routes.WORKOUT}/$id")
        }
    }
    // Reload targets whenever the screen changes, so an edit in Targets shows straight away.
    val targets = rememberTargets(db, route)
    LaunchedEffect(route) { BodyGoal.load(db) }
    val todayText = today.toString()
    val dayFlow = remember(db, todayText) { db.diary().observeDay(todayText) }
    val dayEntries by dayFlow.collectAsState(initial = emptyList())
    val dayTotals = Diary.totals(dayEntries)
    val eatenToday = dayTotals[Nutrients.ENERGY] ?: 0.0
    val nutrientTargets by produceState(emptyMap<String, Pair<Double, String>>(), route) {
        value = db.targets().all().associate { it.key to (it.value to it.kind) }
    }
    val (dayFrom, dayTo) = dayBounds(today)
    val waterFlow = remember(db, dayFrom) { db.water().observeTotal(dayFrom, dayTo) }
    val waterToday by waterFlow.collectAsState(initial = 0)
    // Keep my order (Settings > Workout): Today offers the next workout in the plan's order on any day.
    val keepOrder by produceState(false, route) { value = uk.woozy.fit.data.db.Rotation.on(db) }
    val upNext by produceState<ScheduledWorkoutEntity?>(null, route, calendar, keepOrder) {
        value = if (keepOrder) uk.woozy.fit.data.db.Rotation.upNext(db, today) else null
    }
    val todays = (if (keepOrder) upNext else null) ?: calendar.firstOrNull { it.date == today.toString() && it.status == "planned" }
    // A workout finished today keeps its card (marked complete) instead of turning the day into a rest day.
    val doneToday by produceState<uk.woozy.fit.data.db.WorkoutSessionEntity?>(null, route, dayFrom, calendar) {
        value = db.sessions().doneSince(dayFrom).lastOrNull { it.startedMs < dayTo }
    }
    val missed = if (keepOrder) 0 else calendar.count { it.status == "planned" && it.date < today.toString() && it.date >= today.minusDays(7).toString() }
    val weighedToday by produceState(false, route, dayFrom) {
        value = db.weights().observeAllOnce().any { it.epochMs in dayFrom until dayTo }
    }
    val next = calendar.firstOrNull { it.date > today.toString() && it.status == "planned" }

    Scaffold(
        containerColor = HqTheme.colors.page,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        val backdrop = rememberGlassBackdrop()
        val gc = HqTheme.colors
        val gStyle = remember(gc) { glassStyle(gc.dark, gc.ink, gc.muted) }
        // 840 dp and wider (tablet): the top bar (GlassTopBar, Pebble's layout) replaces the pill, the same as HQ.
        val wideNav = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 840
        val sysBottom = androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val navInset = if (wideNav) sysBottom + 12.dp else sysBottom + GlassNavHeight + GlassNavLift
        val tabScrolls = remember { TabScrolls() }
        // Tab shortcuts: which tab is held and where its centre sits across the pill.
        var holdTab by remember { mutableStateOf<Pair<Int, Float>?>(null) }
        // A dot on Profile once you earn a medal you have not looked at yet (cleared on Medals or a medal's sheet).
        val navCtx = androidx.compose.ui.platform.LocalContext.current
        val earnedNow by produceState(-1, db, refreshToast) { value = medalsFor(loadProfileStats(db)).count { it.earned } }
        // First run: what you already have counts as seen, so a fresh install shows no dot.
        LaunchedEffect(earnedNow) { if (earnedNow >= 0 && MedalSeen.seen(navCtx) < 0) MedalSeen.markSeen(navCtx, earnedNow) }
        val newMedal = earnedNow >= 0 && MedalSeen.tick >= 0 && MedalSeen.seen(navCtx).let { it >= 0 && earnedNow > it }
        // First run: the First step medal shows once you are back on a tab after setting up your profile.
        var firstMedal by remember { mutableStateOf(navCtx.getSharedPreferences("onboard", android.content.Context.MODE_PRIVATE).getBoolean("first_medal", false)) }
        if (firstMedal && route in tabRoutes) {
            val m = remember { medalsFor(ProfileStats(0, 0, 0.0, 0, 0, 0, 0.0, 0, 0, 0)).first() }
            MedalSheet(m) {
                firstMedal = false
                navCtx.getSharedPreferences("onboard", android.content.Context.MODE_PRIVATE).edit().remove("first_medal").apply()
            }
        }
        val navItems = barItems.mapIndexed { i, it ->
            GlassItem(
                it.label, barOutlines[i], it.icon,
                badge = (i == 1 && active != null) || (i == 3 && newMedal),
                badgeLabel = if (i == 1) "workout running" else "new medal",
                shortcuts = true,
            )
        }
        val reduceNav = uk.woozy.fit.designsystem.rememberReduceMotion()
        val reselect: (Int) -> Unit = { i ->
            val r = tabRoutes[i]
            if (route != r) nav.navigateTab(r)
            else tabScrolls.byRoute[r]?.let { s ->
                scope.launch { if (reduceNav) s.scrollTo(0) else s.animateScrollTo(0, androidx.compose.animation.core.tween(360, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
            }
        }
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        val showTop = wideNav && route?.startsWith(Routes.WORKOUT) != true
        val lookCtx = androidx.compose.ui.platform.LocalContext.current
        androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
        if (showTop) uk.woozy.fit.designsystem.GlassTopBar(
            brand = "Woozy Fit", accent = HqTheme.colors.primary,
            items = navItems, selected = tabRoutes.indexOf(route),
            // The tab you are on: back to its top; from one of its inner pages, back to the tab.
            onSelect = { i -> if (route == tabRoutes[i]) reselect(i) else nav.navigateTab(tabRoutes[i]) },
            subPages = emptyList(), selectedSub = "", onSub = {}, subColour = HqTheme.colors.primary,
            onBrand = { if (route != tabRoutes[0]) nav.navigateTab(tabRoutes[0]) },
            actions = listOf(
                uk.woozy.fit.designsystem.GlassAction("Search foods", Icons.Rounded.Search, { nav.navigate("${Routes.ADD}/${guessMeal(java.time.LocalTime.now().hour).key}/${java.time.LocalDate.now()}") }),
                uk.woozy.fit.designsystem.GlassAction("Quick add", Icons.Rounded.Add, { if (route !in tabRoutes) nav.navigateTab(Routes.TODAY); quickAdd = !quickAdd }),
                uk.woozy.fit.designsystem.GlassAction(if (gc.dark) "Switch to light" else "Switch to dark", if (gc.dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode, {
                    val look = (lookCtx.applicationContext as uk.woozy.fit.HqFitApplication).container.themeSettings
                    look.mode = if (gc.dark) uk.woozy.fit.model.ThemeMode.LIGHT else uk.woozy.fit.model.ThemeMode.DARK; look.markChanged()
                }),
                uk.woozy.fit.designsystem.GlassAction("Settings", Icons.Rounded.Settings, { nav.navigate(Routes.SETTINGS) }),
            ),
            backdrop = backdrop, style = gStyle,
        )
        androidx.compose.foundation.layout.Box(Modifier.weight(1f).fillMaxWidth().then(if (showTop) Modifier.consumeWindowInsets(androidx.compose.foundation.layout.WindowInsets.statusBars) else Modifier)) {
        // Tab pages may go wide (two columns of cards); every other page is capped so it reads well on a tablet.
        // The lines fade in and out with the tabs instead of popping, so a back swipe stays smooth.
        val topoA = androidx.compose.animation.core.animateFloatAsState(if (route in tabRoutes) 1f else 0f, androidx.compose.animation.core.tween(300), label = "topo")
        val topoAlpha = remember(topoA) { { topoA.value } }
        val tabBar = remember { TabBarState() }
        androidx.compose.foundation.layout.Box(Modifier.padding(padding).fillMaxSize().frostedContent(quickAdd).glassSource(backdrop).topoBackground(HqTheme.colors.primary.copy(alpha = 0.12f), topoAlpha), contentAlignment = androidx.compose.ui.Alignment.TopCenter) {
        val titleCollapse = remember { TitleCollapse() }
        androidx.compose.runtime.LaunchedEffect(route) { titleCollapse.reset() }
        // The how-to sheet opens an exercise's history and, for your own exercises, its edit page from anywhere.
        val exerciseNav = remember(nav) { ExerciseNav(history = { id -> nav.navigate("${Routes.HISTORY}/$id") }, edit = { id -> nav.navigate("${Routes.NEW_EXERCISE}/$id") }) }
        androidx.compose.runtime.CompositionLocalProvider(LocalUndo provides undoHost, LocalGlassInset provides (if (route in tabRoutes) navInset + (if (active != null) 68.dp else 0.dp) else 0.dp), LocalTitleCollapse provides titleCollapse, LocalTabBar provides tabBar, LocalTabScrolls provides tabScrolls, LocalExerciseNav provides exerciseNav) {
        val startCtx = androidx.compose.ui.platform.LocalContext.current
        val startRoute = remember { startRouteFor(startCtx) }
        LaunchedEffect(route) { if (route in tabRoutes) startCtx.getSharedPreferences("display", android.content.Context.MODE_PRIVATE).edit().putString("last_tab", route).apply() }
        NavHost(navController = nav, startDestination = startRoute, modifier = Modifier.fillMaxSize()
            // Pages that open with a full-bleed coloured header (Profile, a workout and its preview) keep their top
            // edge; every other page fades out under the clock.
            .topEdgeFade(route != Routes.PROFILE && listOf(Routes.PREVIEW, Routes.WORKOUT).none { route?.startsWith(it) == true })
            .nestedScroll(titleCollapse.connection),
            // Tabs slide towards the side you moved to, with a spring and a fade; pages push in from the right and
            // drop back to the right when you go back.
            enterTransition = { pageEnter(tabDir(initialState.destination.route, targetState.destination.route), sideways(initialState.destination.route, targetState.destination.route)) },
            exitTransition = { pageExit(tabDir(initialState.destination.route, targetState.destination.route), sideways(initialState.destination.route, targetState.destination.route)) },
            popEnterTransition = { pageEnter(tabDir(initialState.destination.route, targetState.destination.route, pop = true), sideways(initialState.destination.route, targetState.destination.route)) },
            popExitTransition = { pageExit(tabDir(initialState.destination.route, targetState.destination.route, pop = true), sideways(initialState.destination.route, targetState.destination.route)) },
        ) {
            capped(Routes.TODAY) {
                HomeScaleListener(db) { kg -> toastText = "Weighed ${"%.1f".format(kg)} kg, saved"; refreshToast = System.currentTimeMillis() }
                // This week's done days for the week strip, and the run of weeks with at least one workout.
                val homeDone by produceState(emptySet<String>() to 0, db, calendar) {
                    val zone = java.time.ZoneId.systemDefault()
                    val monday = java.time.LocalDate.now().with(java.time.DayOfWeek.MONDAY)
                    val days = db.sessions().doneSince(monday.minusWeeks(52).atStartOfDay(zone).toInstant().toEpochMilli())
                        .map { java.time.Instant.ofEpochMilli(it.startedMs).atZone(zone).toLocalDate() }
                    val weeks = days.map { it.with(java.time.DayOfWeek.MONDAY) }.toSet()
                    var w = if (monday in weeks) monday else monday.minusWeeks(1)
                    var run = 0
                    while (w in weeks) { run++; w = w.minusWeeks(1) }
                    value = days.filter { it >= monday }.map { it.toString() }.toSet() to run
                }
                TodayScreen(
                    weekPlan = calendar.groupBy { it.date },
                    weekDone = homeDone.first,
                    streak = homeDone.second,
                    onWeekDay = { d -> calendar.firstOrNull { it.date == d.toString() }?.let { nav.navigate("${Routes.PREVIEW}/${it.id}") } ?: nav.navigate(Routes.TRAINING) },
                    onWeek = { nav.navigate(Routes.TRAINING) },
                    name = remember { ProfilePrefs.name(syncContext) },
                    onPlace = { key ->
                        when (key) {
                            "programmes" -> nav.navigate(Routes.PROGRAMMES)
                            "history" -> nav.navigate(Routes.PAST)
                            "records" -> nav.navigate(Routes.RECORDS)
                            "library" -> nav.navigate(Routes.LIBRARY)
                            "scale" -> nav.navigate(Routes.SCALE)
                        }
                    },
                    onSettings = { nav.navigate(Routes.SETTINGS) },
                    onStartWorkout = {
                        val a = active
                        if (a != null) nav.navigate("${Routes.WORKOUT}/${a.id}")
                        else if (todays != null) {
                            val t = todays
                            if (t.date != today.toString()) scope.launch { uk.woozy.fit.data.db.Rotation.bringToToday(db, t, today); nav.navigate("${Routes.PREVIEW}/${t.id}") }
                            else nav.navigate("${Routes.PREVIEW}/${t.id}")
                        }
                        else doneToday?.let { nav.navigate("${Routes.SUMMARY}/${it.id}") }
                    },
                    workoutTitle = active?.name ?: todays?.templateName ?: doneToday?.name,
                    workoutDone = active == null && todays == null && doneToday != null,
                    eaten = eatenToday,
                    waterMl = waterToday,
                    onAddWater = { scope.launch { db.water().insert(WaterEntryEntity(epochMs = System.currentTimeMillis(), ml = targets.waterGlassMl)) } },
                    onUndoWater = { scope.launch { undoWater(db, syncContext, dayFrom, dayTo) } },
                    refreshing = refreshing,
                    onRefresh = {
                        scope.launch {
                            refreshing = true
                            val ok = runCatching { uk.woozy.fit.health.HealthSync.run(syncContext, db, uk.woozy.fit.health.HealthGateway(syncContext)) }.isSuccess
                            refreshTick++
                            refreshing = false
                            // Only claim "refreshed" when the Health Connect read worked.
                            toastText = if (ok && problem == null) "Refreshed " + java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(java.time.LocalTime.now())
                                else "Health Connect didn't refresh. Showing saved data."
                            refreshToast = System.currentTimeMillis()
                        }
                    },
                    steps = if (problem == null) health?.let { it.steps ?: 0L } else health?.steps,
                    burnedKcal = if (problem == null) health?.let { it.activeKcal ?: 0.0 } else health?.activeKcal,
                    watchLastMs = health?.watchLastMs,
                    proteinG = dayTotals[Nutrients.PROTEIN] ?: 0.0,
                    netCarbsG = Nutrients.netCarbs(dayTotals),
                    fatG = dayTotals[Nutrients.FAT] ?: 0.0,
                    problem = problem,
                    onProblem = { nav.navigate(Routes.HEALTH) },
                    missedCount = missed,
                    // One missed: open it (Start or Move are right there). Several: the training calendar.
                    onMissed = {
                        val m = calendar.filter { it.status == "planned" && it.date < today.toString() && it.date >= today.minusDays(7).toString() }
                        if (m.size == 1) nav.navigate("${Routes.PREVIEW}/${m.first().id}") else nav.navigate(Routes.TRAINING)
                    },
                    onRestDay = { nav.navigate(Routes.TRAINING) },
                    weighedToday = weighedToday,
                    onScale = { nav.navigate(Routes.SCALE) },
                    onSteps = { if (!openSamsungHealth(syncContext)) nav.navigate(Routes.HEALTH) },
                    onDiary = { nav.navigateTab(Routes.DIARY) },
                    today = today,
                    waterFocus = waterFocus,
                    onWaterTask = { waterFocus = System.currentTimeMillis() },
                    onWaterShown = { waterFocus = 0L },
                    dayTotals = dayTotals,
                    nutrientTargets = nutrientTargets,
                    onNutrients = { nav.navigate("${Routes.NUTRIENTS}/$todayText") },
                    checkIn = if (today.dayOfWeek == DayOfWeek.SUNDAY) listOf(
                        "mood" to "Log your mood", "metrics" to "Take body metrics", "photo" to "Progress photo",
                    ).map { (k, l) -> CheckInRow(k, l, ticks.any { it.item == k && it.done }) } else null,
                    onToggleCheckIn = { k, v -> scope.launch { db.checkIns().put(uk.woozy.fit.data.db.CheckInEntity(sundayDate, k, v)) } },
                    onOpenCheckIn = { k -> nav.navigate(if (k == "photo") Routes.PHOTOS else Routes.MEASURE) },
                    targets = targets,
                    buttonLabel = if (active != null) "Resume workout" else if (todays == null && doneToday != null) "View summary" else "View workout",
                    workoutCaption = when {
                        active != null -> "In progress"
                        todays == null && doneToday != null -> "Completed today" + (next?.let { n -> ". Next: ${n.templateName}, " + LocalDate.parse(n.date).format(DateTimeFormatter.ofPattern("EEEE d MMM", Locale.UK)) } ?: "")
                        todays != null && todays.date != today.toString() -> "Next in your order" + if (todays.date < today.toString()) ", from " + LocalDate.parse(todays.date).format(DateTimeFormatter.ofPattern("EEEE", Locale.UK)) else ""
                        todays != null -> if (keepOrder) "Next in your order" else ""
                        next != null -> "Next: ${next.templateName}, " +
                            LocalDate.parse(next.date).format(DateTimeFormatter.ofPattern("EEEE d MMM", Locale.UK))
                        else -> "Nothing scheduled"
                    },
                )
            }
            capped(Routes.TRAIN) {
                val doneDates by produceState(emptySet<String>(), db, calendar) {
                    val zone = java.time.ZoneId.systemDefault()
                    val from = java.time.LocalDate.now().with(java.time.DayOfWeek.MONDAY).atStartOfDay(zone).toInstant().toEpochMilli()
                    value = db.sessions().doneSince(from).map { java.time.Instant.ofEpochMilli(it.startedMs).atZone(zone).toLocalDate().toString() }.toSet()
                }
                TrainScreen(
                    db = db,
                    calendar = calendar,
                    doneDates = doneDates,
                    onSession = { nav.navigate("${Routes.SUMMARY}/$it") },
                    onTools = { nav.navigate(Routes.TOOLS) },
                    onJournal = { nav.navigate(Routes.JOURNAL) },
                    onOpen = { nav.navigate("${Routes.PREVIEW}/$it") },
                    onLibrary = { nav.navigate(Routes.LIBRARY) },
                    onRecords = { nav.navigate(Routes.RECORDS) },
                    onNewWorkout = { scope.launch { nav.navigate("${Routes.EDIT}/${createWorkout(db, "New workout")}") } },
                    onNewExercise = { nav.navigate(Routes.NEW_EXERCISE) },
                    onPast = { nav.navigate(Routes.PAST) },
                    onProgrammes = { nav.navigate(Routes.PROGRAMMES) },
                    onTraining = { nav.navigate(Routes.TRAINING) },
                )
            }
            capped(Routes.TRAINING) {
                // Training looks back too (12 weeks), so earlier weeks and missed workouts show.
                val longCal by remember(db, today) { db.schedule().observeBetween(today.with(DayOfWeek.MONDAY).minusWeeks(12).toString(), today.plusDays(70).toString()) }.collectAsState(initial = calendar)
                val sessions by produceState(emptyList<uk.woozy.fit.data.db.WorkoutSessionEntity>(), db, longCal) {
                    val zone = java.time.ZoneId.systemDefault()
                    val from = java.time.LocalDate.now().with(java.time.DayOfWeek.MONDAY).minusWeeks(12).atStartOfDay(zone).toInstant().toEpochMilli()
                    value = db.sessions().doneSince(from)
                }
                val counts by produceState(emptyMap<Long, Int>(), db, longCal) {
                    value = longCal.map { it.templateId }.distinct().associateWith { t -> db.templates().items(t).size }
                }
                TrainingScreen(
                    calendar = longCal, sessions = sessions, exerciseCounts = counts,
                    onBack = { nav.popBackStack() },
                    onOpen = { nav.navigate("${Routes.PREVIEW}/$it") },
                    onOpenSession = { nav.navigate("${Routes.SUMMARY}/$it") },
                    onRearrange = { nav.navigate(Routes.REARRANGE) },
                    onHistory = { nav.navigate(Routes.PAST) },
                )
            }
            capped(Routes.REARRANGE) {
                val recent by remember(db, today) { db.schedule().observeBetween(today.minusDays(14).toString(), today.plusDays(70).toString()) }.collectAsState(initial = calendar)
                RearrangeScreen(calendar = recent, onBack = { nav.popBackStack() }, onMove = { id, date -> db.schedule().move(id, date) })
            }
            capped(Routes.DIARY) {
                DiaryScreen(
                    db = db, onAdd = { meal, date -> nav.navigate("${Routes.ADD}/${meal.key}/$date") }, onNutrients = { nav.navigate("${Routes.NUTRIENTS}/$it") },
                    onOpenAdd = { meal, date, tab, focus, quick -> nav.navigate("${Routes.ADD}/${meal.key}/$date?quick=$quick&tab=$tab&focus=$focus") },
                    onScan = { meal, date -> nav.navigate("${Routes.SCAN}/${meal.key}/$date") },
                )
            }
            capped(
                "${Routes.ADD}/{meal}/{date}?quick={quick}&tab={tab}&focus={focus}",
                arguments = listOf(
                    navArgument("meal") { type = NavType.StringType },
                    navArgument("date") { type = NavType.StringType },
                    navArgument("quick") { type = NavType.BoolType; defaultValue = false },
                    navArgument("tab") { type = NavType.IntType; defaultValue = 0 },
                    navArgument("focus") { type = NavType.BoolType; defaultValue = false },
                ),
            ) { backStack ->
                AddFoodScreen(
                    db = db,
                    meal = Meal.fromKey(backStack.arguments?.getString("meal").orEmpty()),
                    date = backStack.arguments?.getString("date") ?: todayText,
                    startQuick = backStack.arguments?.getBoolean("quick") ?: false,
                    startTab = backStack.arguments?.getInt("tab") ?: 0,
                    focusSearch = backStack.arguments?.getBoolean("focus") ?: false,
                    off = off,
                    onBack = { nav.popBackStack() },
                    onCustom = { nav.navigate(Routes.CUSTOM_FOOD) },
                    onRecipe = { nav.navigate(Routes.RECIPE) },
                    onScan = {
                        val m = backStack.arguments?.getString("meal").orEmpty()
                        val d = backStack.arguments?.getString("date") ?: todayText
                        nav.navigate("${Routes.SCAN}/$m/$d")
                    },
                )
            }
            capped(
                "${Routes.SCAN}/{meal}/{date}",
                arguments = listOf(navArgument("meal") { type = NavType.StringType }, navArgument("date") { type = NavType.StringType }),
            ) { backStack ->
                ScanScreen(
                    db = db,
                    off = off,
                    meal = Meal.fromKey(backStack.arguments?.getString("meal").orEmpty()),
                    date = backStack.arguments?.getString("date") ?: todayText,
                    onBack = { nav.popBackStack() },
                    onCreate = { nav.navigate("${Routes.CUSTOM_FOOD}?barcode=$it") },
                    // Back to the Diary to see the entry. When the scanner was opened from + on another tab the
                    // Diary is not behind it, so close the scanner and open the Diary tab instead of staying put.
                    onLogged = { if (!nav.popBackStack(Routes.DIARY, inclusive = false)) { nav.popBackStack(); nav.navigateTab(Routes.DIARY) } },
                )
            }
            capped(
                "${Routes.CUSTOM_FOOD}?barcode={barcode}",
                arguments = listOf(navArgument("barcode") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) { backStack ->
                CustomFoodScreen(db = db, barcode = backStack.arguments?.getString("barcode"), onBack = { nav.popBackStack() })
            }
            capped(Routes.PROGRESS) { ProgressScreen(db = db, onRecords = { nav.navigate(Routes.RECORDS) }, onScale = { nav.navigate(Routes.SCALE) }, onPast = { nav.navigate(Routes.PAST) }, onLibrary = { nav.navigate(Routes.LIBRARY) }, onMeasure = { nav.navigate(Routes.MEASURE) }, onPhotos = { nav.navigate(Routes.PHOTOS) }) }
            capped(Routes.PROFILE) {
                ProfileScreen(
                    db = db,
                    onSettings = { nav.navigate(Routes.SETTINGS) },
                    onEdit = { nav.navigate("settings_profile") },
                    onMedals = { nav.navigate(Routes.MEDALS) },
                    onRecords = { nav.navigate(Routes.RECORDS) }, onScale = { nav.navigate(Routes.SCALE) }, onPast = { nav.navigate(Routes.PAST) },
                    onMeasure = { nav.navigate(Routes.MEASURE) }, onPhotos = { nav.navigate(Routes.PHOTOS) },
                )
            }
            capped(Routes.MEDALS) { MedalsScreen(db = db, onBack = { nav.popBackStack() }) }
            capped(Routes.TOOLS) { ToolsScreen(db = db, onBack = { nav.popBackStack() }) }
            capped(Routes.JOURNAL) {
                JournalScreen(db = db, onBack = { nav.popBackStack() }, onOpen = { nav.navigate("${Routes.JOURNAL_EDIT}?id=$it") }, onNew = { nav.navigate("${Routes.JOURNAL_EDIT}?date=$it") })
            }
            capped(
                "${Routes.JOURNAL_EDIT}?id={id}&date={date}",
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType; defaultValue = -1L },
                    navArgument("date") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { backStack ->
                val id = backStack.arguments?.getLong("id")?.takeIf { it > 0 }
                val date = backStack.arguments?.getString("date").orEmpty().ifEmpty { todayText }
                JournalEditScreen(db = db, id = id, date = date, onBack = { nav.popBackStack() })
            }
            capped(Routes.SETTINGS) {
                SettingsScreen(
                    themeMode = themeMode,
                    onThemeMode = onThemeMode,
                    scheme = scheme,
                    onScheme = onScheme,
                    frosted = frosted,
                    onFrosted = onFrosted,
                    onBack = { nav.popBackStack() },
                    onDesign = { nav.navigate(Routes.DESIGN) },
                    onScale = { nav.navigate(Routes.SCALE) },
                    onHealth = { nav.navigate(Routes.HEALTH) },
                    onBackup = { nav.navigate(Routes.BACKUP) },
                    onProfile = { nav.navigate("settings_profile") },
                    onWorkoutSettings = { nav.navigate("workoutsettings") },
                    onHqConnection = { nav.navigate("hqconnection") },
                    onTargets = { nav.navigate(Routes.TARGETS) },
                    db = db,
                )
            }
            capped(Routes.BACKUP) { BackupScreen(db = db, container = container, onBack = { nav.popBackStack() }) }
            capped(Routes.HEALTH) { HealthScreen(db = db, onBack = { nav.popBackStack() }) }
            capped(Routes.SCALE) { ScaleScreen(db = db, onBack = { nav.popBackStack() }) }
            capped(Routes.MEASURE) { MeasurementsScreen(db = db, onBack = { nav.popBackStack() }) }
            capped(Routes.PHOTOS) { ProgressPhotosScreen(db = db, onBack = { nav.popBackStack() }) }
            capped(Routes.DESIGN) { DesignScreen(onBack = { nav.popBackStack() }) }
            capped(
                "${Routes.PREVIEW}/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { backStack ->
                WorkoutPreviewScreen(
                    db = db,
                    scheduledId = backStack.arguments?.getLong("id") ?: 0L,
                    onBack = { nav.popBackStack() },
                    onStart = { startOrResume(it) },
                    onEdit = { nav.navigate("${Routes.EDIT}/$it") },
                )
            }
            capped("${Routes.EDIT}/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { backStack ->
                TemplateEditorScreen(db = db, templateId = backStack.arguments?.getLong("id") ?: 0L, onBack = { nav.popBackStack() })
            }
            capped(Routes.PROGRAMMES) {
                ProgrammesScreen(
                    db = db, onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate("${Routes.EDIT}/$it") },
                    onNewWorkout = { scope.launch { nav.navigate("${Routes.EDIT}/${createWorkout(db, "New workout")}") } },
                )
            }
            capped(Routes.PAST) {
                PastWorkoutsScreen(
                    db = db, onBack = { nav.popBackStack() }, onOpen = { nav.navigate("${Routes.SUMMARY}/$it") }, onTimeline = { nav.navigate(Routes.TIMELINE) },
                    onLogPast = if (active != null) null else { date, templateId ->
                        scope.launch {
                            Sessions.startPast(db, templateId, date, WorkoutPrefs.weightStep(syncContext), WorkoutPrefs.barKg(syncContext))?.let { nav.navigate("${Routes.WORKOUT}/$it") }
                        }
                    },
                )
            }
            capped(Routes.TIMELINE) { HistoryScreen(db = db, onBack = { nav.popBackStack() }, onOpen = { nav.navigate("${Routes.SUMMARY}/$it") }) }
            capped(Routes.RECIPE) { RecipeScreen(db = db, onBack = { nav.popBackStack() }) }
            capped("settings_profile") { ProfileSettingsScreen(onBack = { nav.popBackStack() }) }
            capped("workoutsettings") { WorkoutSettingsScreen(db, onBack = { nav.popBackStack() }) }
            capped("hqconnection") { HqConnectionScreen(db = db, onBack = { nav.popBackStack() }) }
            capped(Routes.TARGETS) { TargetsEditorScreen(db = db, onBack = { nav.popBackStack() }) }
            capped("${Routes.NUTRIENTS}/{date}", arguments = listOf(navArgument("date") { type = NavType.StringType })) { backStack ->
                NutrientSummaryScreen(db = db, date = backStack.arguments?.getString("date") ?: LocalDate.now().toString(), onBack = { nav.popBackStack() })
            }
            capped(Routes.NEW_EXERCISE) { NewExerciseScreen(db = db, onBack = { nav.popBackStack() }) }
            capped("${Routes.NEW_EXERCISE}/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { backStack ->
                NewExerciseScreen(db = db, editId = backStack.arguments?.getLong("id"), onBack = { nav.popBackStack() })
            }
            capped(Routes.RECORDS) {
                RecordsScreen(db = db, onBack = { nav.popBackStack() }, onOpen = { nav.navigate("${Routes.HISTORY}/$it") })
            }
            capped(
                "${Routes.HISTORY}/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { backStack ->
                ExerciseHistoryScreen(db = db, exerciseId = backStack.arguments?.getLong("id") ?: 0L, onBack = { nav.popBackStack() })
            }
            capped(Routes.LIBRARY) { LibraryScreen(db = db, onBack = { nav.popBackStack() }, onNew = { nav.navigate(Routes.NEW_EXERCISE) }) }
            capped(
                "${Routes.WORKOUT}/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { backStack ->
                val id = backStack.arguments?.getLong("id") ?: 0L
                ActiveWorkoutScreen(
                    db = db,
                    sessionId = id,
                    onLeave = { nav.popBackStack() },
                    onHistory = { nav.navigate("${Routes.HISTORY}/$it") },
                    onFinished = {
                        nav.navigate("${Routes.SUMMARY}/$id") { popUpTo(Routes.TODAY) }
                    },
                    onDiscarded = { nav.popBackStack(Routes.TODAY, inclusive = false) },
                )
            }
            capped(
                "${Routes.SUMMARY}/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { backStack ->
                WorkoutSummaryScreen(
                    db = db,
                    sessionId = backStack.arguments?.getLong("id") ?: 0L,
                    // Back to where it was opened from: History, the calendar, or Home after finishing.
                    onDone = { if (!nav.popBackStack()) nav.navigateTab(Routes.TODAY) },
                    onEdit = { nav.navigate("${Routes.WORKOUT}/${backStack.arguments?.getLong("id") ?: 0L}") },
                )
            }
        }
        }
        }
        if (route in tabRoutes) TabTopBarHost(tabBar, route)
        var showToast by remember { mutableStateOf(false) }
        LaunchedEffect(refreshToast) { if (refreshToast > 0) { showToast = true; kotlinx.coroutines.delay(2200); showToast = false } }
        // GymMane: the pill sinks away when a page opens over the tabs and rises back on the way out.
        androidx.compose.animation.AnimatedVisibility(
            visible = route in tabRoutes,
            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
            enter = androidx.compose.animation.slideInVertically(androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 380f)) { it / 2 } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)),
            exit = androidx.compose.animation.slideOutVertically(androidx.compose.animation.core.tween(200)) { it / 2 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160)),
        ) {
        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth()) {
            uk.woozy.fit.designsystem.GlassBottomFade(gc.page, Modifier.align(androidx.compose.ui.Alignment.BottomCenter))
            // The capsule moves the moment you tap and the page follows a beat later, so the first frames of a heavy
            // page never stall the glide (GymMane's capsule always glides end to end).
            val routeSel = tabRoutes.indexOf(route)
            var pillSel by remember { mutableStateOf(routeSel) }
            LaunchedEffect(routeSel) { if (routeSel >= 0) pillSel = routeSel }
            val navScope = androidx.compose.runtime.rememberCoroutineScope()
            if (!wideNav) GlassPillNav(
                items = navItems,
                selected = if (pillSel >= 0) pillSel else routeSel,
                onSelect = { i -> pillSel = i; navScope.launch { kotlinx.coroutines.delay(60); nav.navigateTab(tabRoutes[i]) } },
                backdrop = backdrop, style = gStyle,
                modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
                actionIcon = Icons.Rounded.Add, actionLabel = "Add", onAction = { quickAdd = !quickAdd },
                actionAt = 2, actionColor = uk.woozy.fit.designsystem.HqTheme.colors.primary, actionInk = uk.woozy.fit.designsystem.HqTheme.colors.onPrimary,
                onReselect = reselect,
                onHold = { i, at -> quickAdd = false; holdTab = i to at },
                holdOpen = holdTab != null,
                actionOpen = quickAdd,
            )
        }
        }
        // Rest timer on every tab while it runs (Everfit keeps it in reach): time left, +15s and Skip.
        var restLeft by remember { mutableStateOf(0L) }
        // Only while the app is on screen: the time left is worked out from the stored end time (and the system
        // alarm rings at zero), so pausing the loop in the background loses nothing and saves wake-ups.
        LaunchedEffect(route, refreshTick, lifecycleOwner) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
                while (true) {
                    val end = uk.woozy.fit.RestTimer.endMs(syncContext)
                    restLeft = (end - System.currentTimeMillis()).coerceAtLeast(0)
                    kotlinx.coroutines.delay(if (restLeft > 0) 250 else 1500)
                }
            }
        }
        if (route in tabRoutes && restLeft > 0) uk.woozy.fit.designsystem.GlassRestPill(
            leftMs = restLeft,
            totalMs = (uk.woozy.fit.RestTimer.endMs(syncContext) - uk.woozy.fit.RestTimer.startMs(syncContext)).coerceAtLeast(1),
            backdrop = backdrop, style = gStyle, accent = uk.woozy.fit.designsystem.HqTheme.colors.primary,
            onAdd = { uk.woozy.fit.RestTimer.start(syncContext, uk.woozy.fit.RestTimer.endMs(syncContext) + 15_000, "Rest", extend = true) },
            onSkip = { uk.woozy.fit.RestTimer.cancel(syncContext); restLeft = 0 },
            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter).padding(bottom = navInset + 10.dp),
        )
        // Mini player (GymMane style): a workout left running shows above the nav on every tab; tap to go back in.
        active?.let { a ->
            if (route in tabRoutes) {
                var tickNow by remember { mutableStateOf(System.currentTimeMillis()) }
                androidx.compose.runtime.LaunchedEffect(a.id, lifecycleOwner) {
                    lifecycleOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) { while (true) { tickNow = System.currentTimeMillis(); kotlinx.coroutines.delay(1000) } }
                }
                val mc = uk.woozy.fit.designsystem.HqTheme.colors
                val elapsed = ((tickNow - a.startedMs) / 1000).coerceAtLeast(0)
                val past = elapsed > 12 * 3600
                androidx.compose.foundation.layout.Row(
                    Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                        .padding(bottom = navInset + 10.dp + (if (restLeft > 0) 66.dp else 0.dp), start = 20.dp, end = 20.dp)
                        .widthIn(max = 520.dp).fillMaxWidth().height(56.dp)
                        .glass(backdrop, gStyle, androidx.compose.foundation.shape.CircleShape)
                        .tickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "Back to workout") { nav.navigate("${Routes.WORKOUT}/${a.id}") }
                        .padding(start = 22.dp, end = 8.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                        HqText(if (past) "LOGGING" else "IN PROGRESS", 12.sp, FontWeight.SemiBold, mc.muted, letterSpacing = 1.sp)
                        HqText(a.name, 15.sp, FontWeight.SemiBold, maxLines = 1)
                    }
                    if (!past) HqText("%d:%02d".format(elapsed / 60, elapsed % 60), 15.sp, FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp))
                    androidx.compose.foundation.layout.Box(
                        Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(mc.primary),
                        contentAlignment = androidx.compose.ui.Alignment.Center,
                    ) { androidx.compose.material3.Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = mc.onPrimary, modifier = Modifier.size(24.dp)) }
                }
            }
        }
        if (route in tabRoutes) uk.woozy.fit.designsystem.GlassToast(
            toastText, showToast && undoAction == null, backdrop, gStyle,
            Modifier.align(androidx.compose.ui.Alignment.BottomCenter).padding(bottom = navInset + 12.dp),
        )
        uk.woozy.fit.designsystem.GlassToast(
            undoText, undoAction != null, backdrop, gStyle,
            if (route in tabRoutes) Modifier.align(androidx.compose.ui.Alignment.BottomCenter).padding(bottom = navInset + 12.dp)
            else Modifier.align(androidx.compose.ui.Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 24.dp),
            action = "Undo",
            onAction = { val a = undoAction; undoAction = null; if (a != null) scope.launch { a() } },
        )
        // Hold a tab: its shortcuts in a bubble over it.
        if (route in tabRoutes && !wideNav) uk.woozy.fit.designsystem.GlassPopupMenu(
            visible = holdTab != null, onDismiss = { holdTab = null }, backdrop = backdrop, style = gStyle, bottomInset = navInset,
            anchor = holdTab?.second,
            items = when (holdTab?.first) {
                0 -> listOf(
                    GlassMenuItem("Add water", Icons.Rounded.WaterDrop) {
                        holdTab = null
                        scope.launch { db.water().insert(WaterEntryEntity(epochMs = System.currentTimeMillis(), ml = targets.waterGlassMl)) }
                        if (route != Routes.TODAY) nav.navigateTab(Routes.TODAY)
                        waterFocus = System.currentTimeMillis()
                        undoHost.offer("${targets.waterGlassMl} ml of water added") { undoWater(db, syncContext, dayFrom, dayTo) }
                    },
                    GlassMenuItem("Weigh in", Icons.Rounded.MonitorWeight) { holdTab = null; nav.navigate(Routes.SCALE) },
                )
                1 -> listOf(
                    GlassMenuItem(if (active != null) "Back to workout" else "Today's workout", Icons.Rounded.PlayArrow) {
                        holdTab = null
                        val a = active
                        if (a != null) nav.navigate("${Routes.WORKOUT}/${a.id}")
                        else if (todays != null) nav.navigate("${Routes.PREVIEW}/${todays.id}")
                        else nav.navigateTab(Routes.TRAIN)
                    },
                    GlassMenuItem("Empty workout", Icons.Rounded.Add) {
                        holdTab = null
                        val a = active
                        if (a != null) nav.navigate("${Routes.WORKOUT}/${a.id}")
                        else scope.launch { val id = Sessions.startEmpty(db, System.currentTimeMillis()); nav.navigate("${Routes.WORKOUT}/$id") }
                    },
                    GlassMenuItem("Exercises", Icons.Rounded.MenuBook) { holdTab = null; nav.navigate(Routes.LIBRARY) },
                    GlassMenuItem("History", Icons.Rounded.History) { holdTab = null; nav.navigate(Routes.PAST) },
                )
                2 -> listOf(
                    GlassMenuItem("Add food", Icons.Rounded.Search) { holdTab = null; nav.navigate("${Routes.ADD}/${guessMeal(java.time.LocalTime.now().hour).key}/$todayText") },
                    GlassMenuItem("Scan barcode", Icons.Rounded.QrCodeScanner) { holdTab = null; nav.navigate("${Routes.SCAN}/${guessMeal(java.time.LocalTime.now().hour).key}/$todayText") },
                    GlassMenuItem("Quick add", Icons.Rounded.EditNote) { holdTab = null; nav.navigate("${Routes.ADD}/${guessMeal(java.time.LocalTime.now().hour).key}/$todayText?quick=true") },
                )
                3 -> listOf(
                    GlassMenuItem("Medals", Icons.Rounded.EmojiEvents) { holdTab = null; nav.navigate(Routes.MEDALS) },
                    GlassMenuItem("Settings", Icons.Rounded.Settings) { holdTab = null; nav.navigate(Routes.SETTINGS) },
                )
                else -> emptyList()
            },
        )
        if (route in tabRoutes) uk.woozy.fit.designsystem.GlassPopupMenu(
            visible = quickAdd, onDismiss = { quickAdd = false }, backdrop = backdrop, style = gStyle, bottomInset = navInset, centred = !wideNav,
            items = listOf(
                GlassMenuItem("Add food", Icons.Rounded.Search) {
                    quickAdd = false
                    nav.navigate("${Routes.ADD}/${guessMeal(java.time.LocalTime.now().hour).key}/$todayText")
                },
                GlassMenuItem("Scan barcode", Icons.Rounded.QrCodeScanner) {
                    quickAdd = false
                    nav.navigate("${Routes.SCAN}/${guessMeal(java.time.LocalTime.now().hour).key}/$todayText")
                },
                GlassMenuItem("Add water", Icons.Rounded.WaterDrop) {
                    quickAdd = false
                    scope.launch { db.water().insert(WaterEntryEntity(epochMs = System.currentTimeMillis(), ml = targets.waterGlassMl)) }
                    // Show it: go to Home, scroll to Water and flash it, and offer Undo.
                    if (route != Routes.TODAY) nav.navigateTab(Routes.TODAY)
                    waterFocus = System.currentTimeMillis()
                    undoHost.offer("${targets.waterGlassMl} ml of water added") { undoWater(db, syncContext, dayFrom, dayTo) }
                },
                GlassMenuItem("Quick add", Icons.Rounded.EditNote) {
                    quickAdd = false
                    nav.navigate("${Routes.ADD}/${guessMeal(java.time.LocalTime.now().hour).key}/$todayText?quick=true")
                },
                GlassMenuItem(if (active != null) "Back to workout" else "Today's workout", Icons.Rounded.PlayArrow) {
                    quickAdd = false
                    val a = active
                    if (a != null) nav.navigate("${Routes.WORKOUT}/${a.id}")
                    // Open today's workout first (it has Start), so a stray tap never starts a timed session.
                    else if (todays != null) nav.navigate("${Routes.PREVIEW}/${todays.id}")
                    else nav.navigateTab(Routes.TRAIN)
                },
            ) + (if (active == null) listOf(
                GlassMenuItem("Empty workout", Icons.Rounded.Add) {
                    quickAdd = false
                    scope.launch { val id = Sessions.startEmpty(db, System.currentTimeMillis()); nav.navigate("${Routes.WORKOUT}/$id") }
                },
            ) else emptyList()),
        )
        }
        }
        }
    }

}

/** Samsung Health owns steps; open it there. False when it is not installed. */
private fun openSamsungHealth(c: android.content.Context): Boolean {
    val i = c.packageManager.getLaunchIntentForPackage("com.sec.android.app.shealth") ?: return false
    return runCatching { c.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
}

/** Set once per process, so a rotation or the activity coming back does not jump into the workout again. */
internal object LaunchResume { var done = false }
