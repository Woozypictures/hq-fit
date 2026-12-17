package uk.woozy.fit.ui

import androidx.compose.ui.zIndex
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.MoreVert
import uk.woozy.fit.designsystem.StepperHeader
import uk.woozy.fit.designsystem.StepperSetRow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.semantics.contentDescription
import androidx.lifecycle.repeatOnLifecycle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.platform.LocalContext
import uk.woozy.fit.RestTimer
import uk.woozy.fit.data.db.ExerciseEntity
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.data.db.SessionSummary
import uk.woozy.fit.data.db.Sessions
import uk.woozy.fit.data.db.SetLogEntity
import uk.woozy.fit.designsystem.GradientHeader
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqPillButton
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.KeypadKey
import uk.woozy.fit.designsystem.NumberKeypad
import uk.woozy.fit.designsystem.PillStyle
import uk.woozy.fit.designsystem.SectionLabel
import uk.woozy.fit.designsystem.SegmentedChoice
import uk.woozy.fit.designsystem.glass
import uk.woozy.fit.designsystem.glassSource
import androidx.compose.foundation.layout.windowInsetsPadding
import uk.woozy.fit.designsystem.SpacedTitle
import uk.woozy.fit.designsystem.formatWhole
import uk.woozy.fit.model.NumberEntry
import uk.woozy.fit.model.RecordType
import uk.woozy.fit.model.Section
import uk.woozy.fit.model.formatDuration
import uk.woozy.fit.designsystem.tickable

private const val REP_STEP = 1.0

private fun clock(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

/** A short crisp tick (Android's CONFIRM where available), for finishing an exercise or a section. */
internal fun tick(v: android.view.View) {
    v.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) android.view.HapticFeedbackConstants.CONFIRM else android.view.HapticFeedbackConstants.VIRTUAL_KEY)
}

private data class Editing(val setId: Long, val weight: Boolean, val buffer: String, val fresh: Boolean)

/**
 * The full-screen workout. Every change is written to the database as it happens, so closing the app or losing
 * the process leaves the session exactly as it was; Today shows "Resume workout".
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ActiveWorkoutScreen(
    db: HqFitDatabase,
    sessionId: Long,
    onLeave: () -> Unit,
    onHistory: (Long) -> Unit,
    onFinished: () -> Unit,
    onDiscarded: () -> Unit,
) {
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current

    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    var sessionTick by remember { mutableStateOf(0) }
    val session by produceState<uk.woozy.fit.data.db.WorkoutSessionEntity?>(null, sessionId, sessionTick) { value = db.sessions().get(sessionId) }
    val setsFlow = remember(sessionId) { db.sessions().observeSets(sessionId) }
    val sets by setsFlow.collectAsState(initial = emptyList())
    // Last session's actual weight and reps for each set: shown in the Previous column and as ghost text.
    val prevVals by produceState(emptyMap<Pair<Long, Int>, Pair<Double?, Int?>>(), sessionId, sets.size) {
        value = sets.map { it.exerciseId to it.setIndex }.distinct().mapNotNull { (e, i) ->
            db.sessions().previous(e, i, sessionId)?.let { p -> (e to i) to (p.weightKg to p.reps) }
        }.toMap()
    }
    val previous = prevVals.mapValues { (_, v) -> "${NumberEntry.format(v.first ?: 0.0)} x ${v.second ?: 0}" }

    // The workout clock ticks only while the screen is in front; times come from timestamps, so nothing drifts.
    val life = androidx.compose.ui.platform.LocalLifecycleOwner.current
    val now by produceState(System.currentTimeMillis(), life) {
        life.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            while (true) {
                value = System.currentTimeMillis()
                delay(1000)
            }
        }
    }
    val context = LocalContext.current
    val weightStep = remember { WorkoutPrefs.weightStep(context) }
    val stepKeys = remember { WorkoutPrefs.stepKeys(context) }
    val barKg = remember { WorkoutPrefs.barKg(context) }
    // Equipment per exercise, for plates per side on barbell lifts.
    val equipment by produceState(emptyMap<Long, String>(), sets.map { it.exerciseId }.toSet()) {
        value = sets.map { it.exerciseId }.distinct().associateWith { db.sessions().exercise(it)?.equipment.orEmpty() }
    }
    var locked by remember { mutableStateOf(false) }
    // Pause (GymMane): the clock stops; on resume the start moves later by the pause, so the time leaves it out.
    val pausePrefs = remember { context.getSharedPreferences("pause", android.content.Context.MODE_PRIVATE) }
    var pausedAt by remember { mutableLongStateOf(pausePrefs.getLong("s$sessionId", 0L)) }
    suspend fun resumeNow() {
        val at = pausedAt
        if (at > 0) {
            db.sessions().shiftStart(sessionId, System.currentTimeMillis() - at)
            pausedAt = 0L; pausePrefs.edit().remove("s$sessionId").apply(); sessionTick++
        }
    }
    suspend fun finishNow() { resumeNow(); RestTimer.cancel(context); Sessions.finish(db, sessionId, System.currentTimeMillis()); onFinished() }
    // 3-2-1 before the first set: the section waiting to open and the number showing.
    var countdown by remember { mutableStateOf(0) }
    var countdownSec by remember { mutableStateOf<String?>(null) }
    // One toast for the whole workout, always in the same place just above the bottom: a message, with Undo when
    // the change can be taken back (GymMane: undo, never confirm).
    var notice by remember { mutableStateOf<Notice?>(null) }
    LaunchedEffect(notice) { notice?.let { delay(if (it.undo != null) 4500 else 2400); notice = null } }
    fun say(text: String, undo: (suspend () -> Unit)? = null) { notice = Notice(text, undo) }
    var restSheet by remember { mutableStateOf(false) }
    // Rest shows as a card in the middle with the workout dimmed behind; a tap outside tucks it into a small pill.
    var restMin by remember { mutableStateOf(false) }
    var restNext by remember { mutableStateOf<String?>(null) }
    // Next targets (progression), refreshed when an exercise's settings change.
    var prefsTick by remember { mutableStateOf(0) }
    var settingsFor by remember { mutableStateOf<SetLogEntity?>(null) }
    val targets by produceState(emptyMap<Long, uk.woozy.fit.model.Progression.Target?>(), sets.map { it.exerciseId }.toSet(), prefsTick) {
        value = sets.filter { it.durationSec == null }.groupBy { it.exerciseId }.mapValues { (id, rows) ->
            val f = rows.first()
            uk.woozy.fit.data.db.Coach.next(db, id, f.targetRepsMin, f.targetRepsMax, weightStep)
        }
    }
    var restEnd by remember { mutableLongStateOf(RestTimer.endMs(context).takeIf { it > System.currentTimeMillis() } ?: 0L) }
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    var asked by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf<Pair<Int, PickMode>?>(null) }
    val restLeft = (restEnd - now).coerceAtLeast(0)
    LaunchedEffect(restEnd) {
        if (restEnd > 0) {
            delay((restEnd - System.currentTimeMillis()).coerceAtLeast(0))
            if (restEnd > 0) uk.woozy.fit.designsystem.restOverPulse(context)
        }
    }

    var editing by remember { mutableStateOf<Editing?>(null) }
    // The set just ticked, while its "how hard" chips are showing (setting).
    var effortFor by remember { mutableStateOf<Long?>(null) }
    var confirmFinish by remember { mutableStateOf(false) }
    var confirmCancel by remember { mutableStateOf(false) }
    val isDone = session?.status == "done"

    fun toggle(set: SetLogEntity) {
        scope.launch {
            if (set.done) {
                db.sessions().updateDone(set.id, false, null)
            } else {
                if (set.durationSec == null && set.reps == null) {
                    // A tick accepts the ghost: last time's reps (and weight when none is set), else the plan.
                    val prev = prevVals[set.exerciseId to set.setIndex]
                    db.sessions().updateValues(set.id, set.weightKg ?: prev?.first, prev?.second ?: set.targetRepsMax ?: set.targetRepsMin)
                }
                db.sessions().updateDone(set.id, true, System.currentTimeMillis())
                // A heavier working set than ever before on this exercise: say so straight away (GymMane's record badge).
                if (set.setType != "warmup" && set.durationSec == null) {
                    val w = set.weightKg ?: prevVals[set.exerciseId to set.setIndex]?.first
                    val best = db.sessions().exerciseHistory(set.exerciseId).maxOfOrNull { it.weightKg }
                    val beatenHere = sets.any { it.id != set.id && it.exerciseId == set.exerciseId && it.done && (it.weightKg ?: 0.0) >= (w ?: 0.0) }
                    if (w != null && w > 0 && best != null && w > best && !beatenHere) { tick(view); say("New record: ${NumberEntry.format(w)} kg on ${RestTimer.short(set.exerciseName)}") }
                }
                if (WorkoutPrefs.askEffort(context) && set.setType != "warmup" && set.durationSec == null) effortFor = set.id
                // How long to rest: none in the middle of a superset round (the partner comes next); at least the
                // "before the next exercise" rest after an exercise's last set when another exercise follows.
                val sg = set.supersetGroup
                val roundOrder = if (sg != null) sets.filter { it.supersetGroup == sg }.map { it.position }.distinct().sorted() else emptyList()
                val midRound = sg != null && set.position != roundOrder.last() &&
                    sets.any { it.supersetGroup == sg && it.position > set.position && !it.done }
                val lastHere = sets.none { it.id != set.id && !it.done && it.position == set.position }
                val more = sets.any { it.id != set.id && !it.done && it.position > set.position }
                val restFor = when {
                    midRound -> 0
                    lastHere && more && set.restSec > 0 -> maxOf(set.restSec, WorkoutPrefs.changeRest(context))
                    else -> set.restSec
                }
                if (restFor > 0 && WorkoutPrefs.autoRest(context)) {
                    restEnd = System.currentTimeMillis() + restFor * 1000L
                    if (Build.VERSION.SDK_INT >= 33 && !asked) {
                        asked = true
                        askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    // Tell the notification what comes next: the next unticked set (this exercise first), its weight and reps.
                    val order = sets.sortedWith(compareBy({ it.position }, { it.setIndex }))
                    val nx = order.firstOrNull { it.id != set.id && !it.done && it.position == set.position }
                        ?: order.firstOrNull { it.id != set.id && !it.done && it.position > set.position }
                    // The notification says only what is next: the exercise and its load, kept short.
                    val nextLine = nx?.let { n ->
                        if (n.durationSec != null) formatDuration(n.durationSec!!)
                        else listOfNotNull((n.weightKg ?: prevVals[n.exerciseId to n.setIndex]?.first ?: set.weightKg)?.let { "${NumberEntry.format(it)} kg" },
                            (n.reps ?: prevVals[n.exerciseId to n.setIndex]?.second ?: n.targetRepsMax)?.toString()).joinToString(" \u00d7 ")
                    }
                    restMin = false
                    restNext = nx?.let { n -> listOfNotNull(RestTimer.short(n.exerciseName), nextLine?.ifEmpty { null }).joinToString(" \u00b7 ") } ?: "Last set done"
                    RestTimer.start(context, restEnd, nx?.exerciseName ?: "", next = nextLine?.ifEmpty { null })
                }
            }
        }
    }

    fun key(k: KeypadKey) {
        val e = editing ?: return
        val set = sets.firstOrNull { it.id == e.setId } ?: return
        fun save(text: String) {
            editing = e.copy(buffer = text, fresh = false)
            scope.launch {
                val w = if (e.weight) text.toDoubleOrNull() else set.weightKg
                val r = if (e.weight) set.reps else text.toDoubleOrNull()?.toInt()
                db.sessions().updateValues(set.id, w, r)
                // GymMane's carry: the later sets of this exercise follow the change while they are not done, are
                // the same kind of set, and still hold the old value. A deliberate pyramid stops it at once.
                val later = sets.filter { it.position == set.position && it.setIndex > set.setIndex }.sortedBy { it.setIndex }
                for (s in later) {
                    if (s.done || s.setType != set.setType) break
                    if (e.weight) { if (s.weightKg != set.weightKg) break; db.sessions().updateValues(s.id, w, s.reps) }
                    else { if (s.reps != set.reps) break; db.sessions().updateValues(s.id, s.weightKg, r) }
                }
            }
        }
        val base = if (e.fresh) "" else e.buffer
        when (k) {
            is KeypadKey.Digit -> save(NumberEntry.digit(base, k.digit))
            KeypadKey.Dot -> if (e.weight) save(NumberEntry.dot(base))
            KeypadKey.Backspace -> save(NumberEntry.backspace(e.buffer))
            KeypadKey.Plus -> save(NumberEntry.step(e.buffer, if (e.weight) weightStep else REP_STEP))
            KeypadKey.Minus -> save(NumberEntry.step(e.buffer, if (e.weight) -weightStep else -REP_STEP))
            // Done closes the keypad: one field at a time, nothing moves on by itself.
            KeypadKey.Done -> editing = null
        }
    }

    // - and + beside reps and weight: from the value, or from the faint figure when the box is still empty.
    fun step(set: SetLogEntity, weight: Boolean, dir: Int) {
        val pv = prevVals[set.exerciseId to set.setIndex]
        scope.launch {
            if (weight) {
                val base = set.weightKg ?: pv?.first ?: 0.0
                val w = (base + dir * weightStep).coerceAtLeast(0.0)
                db.sessions().updateValues(set.id, w, set.reps)
                sets.filter { it.position == set.position && it.setIndex > set.setIndex }.sortedBy { it.setIndex }.forEach { s ->
                    if (s.done || s.setType != set.setType || s.weightKg != set.weightKg) return@launch
                    db.sessions().updateValues(s.id, w, s.reps)
                }
            } else {
                val base = set.reps ?: pv?.second ?: set.targetRepsMax ?: set.targetRepsMin ?: 0
                val r = (base + dir).coerceAtLeast(0)
                db.sessions().updateValues(set.id, set.weightKg ?: pv?.first, r)
                sets.filter { it.position == set.position && it.setIndex > set.setIndex }.sortedBy { it.setIndex }.forEach { s ->
                    if (s.done || s.setType != set.setType || s.reps != set.reps) return@launch
                    db.sessions().updateValues(s.id, s.weightKg, r)
                }
            }
        }
    }

    val groups = sets.groupBy { it.position }.toSortedMap().values.toList()
    val notTicked = sets.count { !it.done }
    val sectionKeys = groups.map { it.first().section }.distinct()
    val finishIndex = sectionKeys.size
    val pager = androidx.compose.foundation.pager.rememberPagerState(pageCount = { sectionKeys.size + 1 })
    val autoAdvanced = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    val phases = remember { androidx.compose.runtime.mutableStateMapOf<String, SectionPhase>() }
    var infoFor by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(countdown) {
        // A tick on each number (GymMane), then the stronger one as the section opens.
        if (countdown > 0) { crisp(view); delay(1000); countdown -= 1 }
        else countdownSec?.let { sec -> tick(view); phases[sec] = SectionPhase.ACTIVE; countdownSec = null }
    }
    var noteFor by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var menu by remember { mutableStateOf(false) }
    // "This workout" (GymMane): every exercise with its sets, tap to jump there, arrows to move it.
    var listOpen by remember { mutableStateOf(false) }
    // The History and Comments card for one exercise, opened on one of its two tabs (0 History, 1 Comments).
    var notesFor by remember { mutableStateOf<Pair<SetLogEntity, Int>?>(null) }
    // Back steps out one level at a time: the exercise page, then the section's start page, then the workout overview.
    BackHandler {
        val secK = sectionKeys.getOrNull(pager.currentPage)
        when {
            locked -> Unit
            editing != null -> editing = null
            isDone -> onLeave()
            secK != null && phases[secK] == SectionPhase.ACTIVE -> phases[secK] = SectionPhase.INTRO
            else -> listOpen = true
        }
    }
    var jumpTo by remember { mutableStateOf<Int?>(null) }

    fun pagesOf(sec: String): List<List<List<SetLogEntity>>> {
        val out = mutableListOf<MutableList<List<SetLogEntity>>>()
        groups.filter { it.first().section == sec }.forEach { g ->
            val sg = g.first().supersetGroup
            val prev = out.lastOrNull()
            if (sg != null && prev != null && prev.first().first().supersetGroup == sg) prev.add(g) else out.add(mutableListOf(g))
        }
        return out
    }

    // Work out where each section stands from the ticked sets, then open on the first unfinished one.
    var jumped by remember { mutableStateOf(false) }
    LaunchedEffect(sectionKeys, isDone) {
        sectionKeys.forEach { sec ->
            val mine = sets.filter { it.section == sec }
            if (sec !in phases || (isDone && phases[sec] == SectionPhase.INTRO)) {
                phases[sec] = when {
                    isDone -> SectionPhase.ACTIVE
                    mine.isNotEmpty() && mine.all { it.done } -> SectionPhase.COMPLETE
                    mine.any { it.done } -> SectionPhase.ACTIVE
                    else -> SectionPhase.INTRO
                }
            }
        }
        if (!jumped && sectionKeys.isNotEmpty()) {
            jumped = true
            val i = sectionKeys.indexOfFirst { phases[it] != SectionPhase.COMPLETE }
            if (i > 0) pager.scrollToPage(i)
        }
    }
    // Swiping past the last section finishes the workout (or leaves, when editing a finished one).
    LaunchedEffect(pager.settledPage, sectionKeys.size) {
        if (sectionKeys.isNotEmpty() && pager.settledPage == finishIndex) {
            if (isDone) onLeave()
            // A swipe can be an accident, so it always asks first, even with every set ticked.
            else confirmFinish = true
        }
    }

    @Composable
    fun ExerciseBlock(group: List<SetLogEntity>) {
        val first = group.first()
        val barbell = equipment[first.exerciseId].orEmpty().contains("barbell", true) || first.exerciseName.contains("barbell", true)
        val loadSet = group.firstOrNull { !it.done && it.setType != "warmup" } ?: group.lastOrNull { it.setType != "warmup" }
        // An EZ bar weighs about 10 kg, not the 20 kg of an Olympic bar.
        val ez = equipment[first.exerciseId].orEmpty().contains("ez", true) || first.exerciseName.contains("ez bar", true) || first.exerciseName.contains("ez-bar", true) || first.exerciseName.contains("preacher", true)
        val bar = if (ez) 10.0 else barKg
        val plates = if (!barbell) null else loadSet?.weightKg?.let { w -> uk.woozy.fit.model.Plates.perSide(w, bar)?.let { "Per side: ${uk.woozy.fit.model.Plates.label(it)} kg" } }
        // One tap adds the ramp; once it is there (and none of it ticked) the same button takes it away again.
        val warmUps = group.filter { it.setType == "warmup" }
        val warmOn = warmUps.isNotEmpty()
        val warm: (() -> Unit)? = if (isDone || first.durationSec != null || warmUps.any { it.done } || group.any { it.setType != "warmup" && it.done }) null else ({
            scope.launch {
                if (warmOn) {
                    warmUps.forEach { db.sessions().deleteSet(it.id) }
                    say("Warm-up removed") { warmUps.forEach { db.sessions().restoreSet(it) } }
                } else {
                    val n = Sessions.addWarmups(db, sessionId, first.position, weightStep, if (barbell) bar else null)
                    if (n > 0) say("$n warm-up sets added") {
                        db.sessions().sets(sessionId).filter { it.position == first.position && it.setType == "warmup" && !it.done }.forEach { db.sessions().deleteSet(it.id) }
                    } else say("Set a working weight first")
                }
            }
        })
        val target = targets[first.exerciseId]
        val nextLine = target?.let { "Today ${uk.woozy.fit.model.Progression.label(it)} \u00b7 ${it.why}" }
        val open = group.filter { !it.done && it.setType != "warmup" }
        val useTarget: (() -> Unit)? = if (target == null || isDone || open.none { it.weightKg != target.weightKg || it.reps != target.reps }) null else ({
            scope.launch {
                open.forEach { db.sessions().updateValues(it.id, target.weightKg, target.reps) }
                say("Target filled in")
            }
        })
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExerciseHero(first.exerciseName, onClick = { infoFor = first.exerciseName })
            ExerciseCard(
                group = group,
                previous = previous,
                prevVals = prevVals,
                editing = editing,
                showThumb = false,
                onToggle = ::toggle,
                onEdit = { set, weight ->
                    val text = if (weight) set.weightKg?.let { NumberEntry.format(it) }.orEmpty() else set.reps?.toString().orEmpty()
                    editing = Editing(set.id, weight, text, true)
                },
                onAddSet = {
                    scope.launch {
                        val last = group.last()
                        db.sessions().insertSet(last.copy(id = 0, setIndex = last.setIndex + 1, reps = null, done = false, doneAtMs = null))
                    }
                },
                onPick = { mode -> picking = first.position to mode },
                onDeleteSet = { set ->
                    // The sets after it close the gap, so the numbers stay 1, 2, 3; Undo opens it again first.
                    scope.launch {
                        db.sessions().deleteSet(set.id)
                        if (set.setType != "warmup") db.sessions().shiftSets(sessionId, set.position, set.setIndex, -1)
                    }
                    say(if (set.setType == "warmup") "Warm-up set deleted" else "Set ${set.setIndex} deleted") {
                        if (set.setType != "warmup") db.sessions().shiftSets(sessionId, set.position, set.setIndex - 1, 1)
                        db.sessions().restoreSet(set)
                    }
                },
                onDuplicateSet = { set ->
                    // Warm-ups are numbered below zero and come from the ramp, so they are not duplicated.
                    if (set.setType == "warmup") say("Warm-ups come from the warm-up button") else scope.launch {
                        db.sessions().shiftSets(sessionId, set.position, set.setIndex, 1)
                        val id = db.sessions().insertSet(set.copy(id = 0, setIndex = set.setIndex + 1, done = false, doneAtMs = null))
                        say("Set copied") {
                            db.sessions().deleteSet(id)
                            db.sessions().shiftSets(sessionId, set.position, set.setIndex + 1, -1)
                        }
                    }
                },
                onCopyPrevious = { set ->
                    prevVals[set.exerciseId to set.setIndex]?.let { (w, r) ->
                        scope.launch { db.sessions().updateValues(set.id, w, r ?: set.reps) }
                        say("Last time copied")
                    }
                },
                // The plate line is shown for reference; the plate calculator itself lives only in Train, Tools.
                onPlates = null,
                onSetType = { set, t -> scope.launch { db.sessions().updateType(set.id, t) } },
                onSetRpe = { set, r -> scope.launch { db.sessions().updateRpe(set.id, r) } },
                onInfo = { infoFor = first.exerciseName },
                onHistory = { notesFor = first to 0 },
                onNote = { notesFor = first to 1 },
                onMarkAll = { tick(view); scope.launch { val before = markAllDone(db, group); if (before.isNotEmpty()) say("All sets done") { unmarkAll(db, before) } } },
                plates = plates,
                onWarmup = warm,
                warmOn = warmOn,
                effortFor = effortFor,
                onEffortClose = { effortFor = null },
                nextLine = nextLine,
                onUseTarget = useTarget,
                onSettings = { settingsFor = first },
                onStep = { set, weight, d -> step(set, weight, d) },
                onCopyAll = {
                    scope.launch {
                        group.filter { !it.done && it.setType != "warmup" }.forEach { s -> prevVals[s.exerciseId to s.setIndex]?.let { (w, r) -> db.sessions().updateValues(s.id, w ?: s.weightKg, r ?: s.reps) } }
                    }
                    say("Last time copied")
                },
                onRemove = if (isDone || groups.size < 2) null else ({
                    val gone = group
                    scope.launch { gone.forEach { db.sessions().deleteSet(it.id) } }
                    say("${first.exerciseName.take(24)} removed") { gone.forEach { db.sessions().restoreSet(it) } }
                }),
            )
        }
    }

    val backdrop = uk.woozy.fit.designsystem.rememberGlassBackdrop()
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        GradientHeader {
            Column(Modifier.statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (isDone) androidx.compose.material.icons.Icons.Rounded.KeyboardArrowDown else Icons.Rounded.Close, contentDescription = if (isDone) "Save and close" else "Cancel the workout", tint = c.onGradient,
                        modifier = Modifier.size(44.dp).clip(CircleShape).tickable(role = Role.Button) { if (isDone) onLeave() else confirmCancel = true }.padding(8.dp),
                    )
                    if (!isDone) Spacer(Modifier.size(44.dp))
                    // The section you are in, big, with the workout clock under it. Tap it for the whole workout's list.
                    val secNow = sectionKeys.getOrNull(pager.currentPage)
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                            .tickable(role = Role.Button, enabled = sectionKeys.isNotEmpty(), onClickLabel = "Show this workout's exercises") { listOpen = true }
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // The section's own start and end pages already name it in big type, so the top shows it on exercise pages only.
                        val onExercises = secNow == null || phases[secNow] == SectionPhase.ACTIVE
                        if (onExercises) HqText(secNow?.let { Section.fromKey(it).title } ?: "Finishing", 18.sp, FontWeight.SemiBold, c.onGradient)
                        val ss = session
                        HqText(
                            ss?.let {
                                if (it.endedMs == null && now - it.startedMs > 12 * 3_600_000L)
                                    "Logging " + java.time.Instant.ofEpochMilli(it.startedMs).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.UK))
                                else if (pausedAt > 0) "Paused \u00b7 " + clock(pausedAt - it.startedMs)
                                else clock((it.endedMs ?: now) - it.startedMs)
                            } ?: "",
                            14.sp, FontWeight.Medium, c.onGradient.copy(alpha = 0.8f),
                            modifier = Modifier.semantics { contentDescription = "Workout time" },
                        )
                    }
                    if (!isDone) Icon(
                        if (pausedAt > 0) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = if (pausedAt > 0) "Resume the workout" else "Pause the workout", tint = c.onGradient,
                        modifier = Modifier.size(44.dp).clip(CircleShape).tickable(role = Role.Button) {
                            if (pausedAt > 0) scope.launch { resumeNow() }
                            else { pausedAt = System.currentTimeMillis(); pausePrefs.edit().putLong("s$sessionId", pausedAt).apply(); restEnd = 0; RestTimer.cancel(context) }
                        }.padding(10.dp),
                    )
                    if (!isDone) Icon(
                        Icons.Rounded.Lock, contentDescription = "Lock the screen", tint = c.onGradient,
                        modifier = Modifier.size(44.dp).clip(CircleShape).tickable(role = Role.Button) { locked = true }.padding(10.dp),
                    ) else Spacer(Modifier.size(44.dp))
                }
            }
        }

        // Forgot to finish (GymMane): after three hours, offer to end it when the last set was ticked.
        var forgotHidden by remember { mutableStateOf(false) }
        val lastDone = sets.mapNotNull { it.doneAtMs }.maxOrNull()
        val ss0 = session
        if (!isDone && !forgotHidden && ss0 != null && pausedAt == 0L && lastDone != null && now - ss0.startedMs > 3 * 3_600_000L && now - lastDone > 45 * 60_000L) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.warn.copy(alpha = 0.12f)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    HqText("Still going?", 15.sp, FontWeight.SemiBold)
                    HqText("Your last set was at " + java.time.Instant.ofEpochMilli(lastDone).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")), 13.sp, color = c.muted)
                }
                HqPillButton("End then", onClick = { scope.launch { RestTimer.cancel(context); Sessions.finish(db, sessionId, lastDone); onFinished() } })
                Icon(Icons.Rounded.Close, contentDescription = "Keep going", tint = c.muted, modifier = Modifier.size(36.dp).clip(CircleShape).tickable(role = Role.Button) { forgotHidden = true }.padding(8.dp))
            }
        }

        // Rest alarm cannot sound with notifications off: say so where it matters.
        if (!isDone) NotificationsOffRow(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))

        // Deload week (GymMane): say so in the workout, with a way back to the usual sets and weights.
        var deloadHidden by remember { mutableStateOf(false) }
        if (!isDone && !deloadHidden && ss0?.light == true && ss0.templateId != null) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.primary.copy(alpha = 0.10f)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    HqText("Light session", 15.sp, FontWeight.SemiBold)
                    HqText("Deload week: half the sets and 10% less weight.", 13.sp, color = c.muted)
                }
                HqPillButton("Train as usual", style = PillStyle.Tonal, onClick = {
                    scope.launch { if (Sessions.undoDeload(db, sessionId)) { sessionTick++; deloadHidden = true; say("Back to your usual sets") } }
                })
                Icon(Icons.Rounded.Close, contentDescription = "Hide", tint = c.muted, modifier = Modifier.size(36.dp).clip(CircleShape).tickable(role = Role.Button) { deloadHidden = true }.padding(8.dp))
            }
        }

        androidx.compose.foundation.pager.HorizontalPager(
            state = pager,
            // While the keypad is up, a tap anywhere on the page only closes it: the tap is swallowed, so it never
            // opens a picture or presses a button underneath.
            modifier = Modifier.weight(1f).glassSource(backdrop).pointerInput(editing != null) {
                if (editing == null) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial).consume()
                    waitForUpOrCancellation(pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)?.consume()
                    editing = null
                }
            },
            userScrollEnabled = phases[sectionKeys.getOrNull(pager.currentPage)] != SectionPhase.ACTIVE,
            beyondViewportPageCount = 1,
        ) { page ->
            if (sectionKeys.isEmpty()) {
                // An empty workout: nothing to log until the first exercise is added.
                Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
                    HqText("No exercises yet", 20.sp, FontWeight.SemiBold)
                    HqText("Add the first one and log as you go.", 14.sp, color = c.muted, textAlign = TextAlign.Center)
                    HqPillButton("Add exercise", onClick = { picking = 0 to PickMode.AFTER })
                }
            } else if (page >= sectionKeys.size) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { HqText("Finishing", 16.sp, color = c.muted) }
            } else {
                val sec = sectionKeys[page]
                val title = Section.fromKey(sec).title
                val pages = pagesOf(sec)
                val count = pages.sumOf { it.size }
                when (phases[sec] ?: SectionPhase.INTRO) {
                    SectionPhase.INTRO -> SectionIntro(title, count, pages.flatten(), onStart = {
                        if (!isDone && sets.none { it.done } && WorkoutPrefs.countdown(context)) { countdownSec = sec; countdown = 3 }
                        else phases[sec] = SectionPhase.ACTIVE
                    })
                    SectionPhase.COMPLETE -> SectionComplete(
                        title, count, last = page == sectionKeys.lastIndex,
                        finishLabel = if (isDone) "Swipe to save" else "Swipe to complete workout",
                        onFinish = {
                            if (isDone) onLeave() else if (notTicked > 0) confirmFinish = true
                            else scope.launch { finishNow() }
                        },
                        onEdit = { phases[sec] = SectionPhase.ACTIVE },
                        // Once per section: after the burst, glide on to the next section's intro.
                        onNext = if (page < sectionKeys.lastIndex && sec !in autoAdvanced) {
                            { autoAdvanced.add(sec); if (pager.currentPage == page) scope.launch { pager.animateScrollToPage(page + 1, animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.9f, stiffness = 200f)) } }
                        } else null,
                    )
                    SectionPhase.ACTIVE -> {
                        val inner = androidx.compose.foundation.pager.rememberPagerState(pageCount = { pages.size.coerceAtLeast(1) })
                        var innerJumped by remember { mutableStateOf(false) }
                        // A pick in "This workout" lands on that exercise's page.
                        LaunchedEffect(jumpTo, pages.size) {
                            val p = jumpTo ?: return@LaunchedEffect
                            val i = pages.indexOfFirst { pg -> pg.any { g -> g.first().position == p } }
                            if (i >= 0) { innerJumped = true; jumpTo = null; inner.animateScrollToPage(i) }
                        }
                        LaunchedEffect(pages.size) {
                            if (!innerJumped && pages.isNotEmpty()) {
                                innerJumped = true
                                val i = pages.indexOfFirst { pg -> pg.any { g -> g.any { !it.done } } }
                                if (i > 0) inner.scrollToPage(i)
                            }
                        }
                        Column(Modifier.fillMaxSize()) {
                            androidx.compose.foundation.pager.HorizontalPager(
                                state = inner,
                                modifier = Modifier.weight(1f),
                                key = { pages.getOrNull(it)?.first()?.first()?.position ?: it },
                            ) { i ->
                                val pg = pages.getOrNull(i) ?: return@HorizontalPager
                                val allDone = pg.all { g -> g.all { it.done } }
                                var wasDone by remember { mutableStateOf(allDone) }
                                LaunchedEffect(allDone) {
                                    if (allDone && !wasDone) {
                                        tick(view)
                                        delay(500)
                                        if (i < pages.lastIndex) {
                                            inner.animateScrollToPage(i + 1)
                                        }
                                        else {
                                            // Last exercise of the section done: complete it and glide on to the next section, already started.
                                            phases[sec] = SectionPhase.COMPLETE
                                            if (page < sectionKeys.lastIndex) {
                                                delay(1200)
                                                pager.animateScrollToPage(page + 1)
                                                sectionKeys.getOrNull(page + 1)?.let { nx -> if (phases[nx] == SectionPhase.INTRO) phases[nx] = SectionPhase.ACTIVE }
                                            }
                                        }
                                    }
                                    wasDone = allDone
                                }
                                Column(
                                    Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    if (pg.size > 1) HqText("Superset", 12.sp, FontWeight.SemiBold, c.primary)
                                    pg.forEach { g -> androidx.compose.runtime.key(g.first().position) { ExerciseBlock(g) } }
                                    if (pg.size > 1 && !allDone) {
                                        HqPillButton("Mark all supersets", onClick = { scope.launch { val before = pg.flatMap { g -> markAllDone(db, g) }; if (before.isNotEmpty()) say("All sets done") { unmarkAll(db, before) } } }, style = PillStyle.Tonal, modifier = Modifier.align(Alignment.CenterHorizontally))
                                    }
                                    if (i == pages.lastIndex) {
                                        HqPillButton(
                                            "Complete section",
                                            onClick = {
                                                tick(view)
                                                phases[sec] = SectionPhase.COMPLETE
                                                if (page < sectionKeys.lastIndex) scope.launch {
                                                    delay(1200); pager.animateScrollToPage(page + 1)
                                                    sectionKeys.getOrNull(page + 1)?.let { nx -> if (phases[nx] == SectionPhase.INTRO) phases[nx] = SectionPhase.ACTIVE }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    // Room for the small rest pill, so it never sits on the last card or button.
                                    Spacer(Modifier.height(if (restLeft > 0 && restMin && editing == null) 96.dp else 24.dp))
                                }
                            }
                            Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Dots(pages.size, inner.currentPage, c.primary, c.track)
                            }
                        }
                    }
                }
            }
        }
        infoFor?.let { n ->
            val f = sets.firstOrNull { it.exerciseName == n }
            ExerciseDetailSheet(
                db, n, onDismiss = { infoFor = null },
                note = f?.note, onEditNote = f?.let { s -> { noteFor = s.position to s.note } },
                repsMin = f?.targetRepsMin, repsMax = f?.targetRepsMax, timed = f?.durationSec != null,
            )
        }
        noteFor?.let { (pos, current) ->
            var text by remember(pos) { mutableStateOf(current) }
            SheetDialog(
                onDismissRequest = { noteFor = null },
                title = "Exercise note",
                message = "Shows when you open the exercise's picture, and carries over to next time.",
                confirm = "Save",
                onConfirm = { scope.launch { db.sessions().updateNote(sessionId, pos, text.trim()) }; noteFor = null },
            ) { OutlinedTextField(value = text, onValueChange = { text = it }, placeholder = { HqText("Seat height, grip, how it felt", 14.sp, color = c.muted) }, modifier = Modifier.fillMaxWidth()) }
        }

        notesFor?.let { (f, tab) ->
            HistoryCommentsSheet(
                db, f.exerciseName, f.exerciseId, f.note, tab,
                onSaveNote = { t -> scope.launch { db.sessions().updateNote(sessionId, f.position, t.trim()) } },
                onFullHistory = { onHistory(f.exerciseId) },
                onDismiss = { notesFor = null },
            )
        }

        if (editing != null) {
            val e = editing!!
            if (restLeft > 0) {
                val gStyle = remember(c) { uk.woozy.fit.designsystem.glassStyle(c.dark, c.ink, c.muted) }
                Box(Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) {
                    uk.woozy.fit.designsystem.GlassRestPill(
                        leftMs = restLeft, totalMs = (restEnd - RestTimer.startMs(context)).coerceAtLeast(1),
                        backdrop = backdrop, style = gStyle, accent = c.primary, solid = true,
                        onAdd = { restEnd += 15_000; RestTimer.start(context, restEnd, "Rest", extend = true) },
                        onSkip = { restEnd = 0; RestTimer.cancel(context) },
                        onTapTime = { restSheet = true },
                    )
                }
            }
            // What you are typing, always visible above the keys: which set and field, and the value.
            val es = sets.firstOrNull { it.id == e.setId }
            if (es != null) {
                val shown = if (e.fresh) (if (e.weight) es.weightKg?.let { NumberEntry.format(it) } else es.reps?.toString()).orEmpty() else e.buffer
                val ghost = prevVals[es.exerciseId to es.setIndex]?.let { if (e.weight) it.first?.let { w -> NumberEntry.format(w) } else it.second?.toString() }
                    ?: if (e.weight) null else (es.targetRepsMax ?: es.targetRepsMin)?.toString()
                Row(
                    Modifier.fillMaxWidth().background(c.card).padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HqText("Set ${es.setIndex} \u00b7 ${if (e.weight) "Weight" else "Reps"}", 13.sp, color = c.muted, modifier = Modifier.weight(1f), maxLines = 1)
                    HqText(shown.ifEmpty { ghost.orEmpty() } + if (e.weight) " kg" else " reps", 22.sp, FontWeight.Bold, if (shown.isEmpty()) c.muted else c.ink)
                }
            }
            NumberKeypad(onKey = ::key, stepLabel = if (e.weight) "${NumberEntry.format(weightStep)} kg" else "1 rep", showSteps = stepKeys)
        } else {
            Spacer(Modifier.navigationBarsPadding())
        }
    }
        if (restLeft > 0 && editing == null) {
            if (restMin) {
                val gStyle = remember(c) { uk.woozy.fit.designsystem.glassStyle(c.dark, c.ink, c.muted) }
                uk.woozy.fit.designsystem.GlassRestPill(
                    leftMs = restLeft, totalMs = (restEnd - RestTimer.startMs(context)).coerceAtLeast(1),
                    backdrop = backdrop, style = gStyle, accent = c.primary,
                    onAdd = { restEnd += 15_000; RestTimer.start(context, restEnd, "Rest", extend = true) },
                    onSkip = { restEnd = 0; RestTimer.cancel(context) },
                    onTapTime = { restMin = false },
                    modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.navigationBars).padding(bottom = 16.dp),
                )
            } else RestCard(
                leftMs = restLeft,
                totalMs = (restEnd - RestTimer.startMs(context)).coerceAtLeast(1),
                next = restNext,
                onStep = { d ->
                    val nowMs = System.currentTimeMillis()
                    restEnd = (restEnd + d * 1000L).coerceIn(nowMs + 5_000L, nowMs + 600_000L)
                    RestTimer.start(context, restEnd, "Rest", extend = true)
                },
                onSkip = { restEnd = 0; RestTimer.cancel(context) },
                onTapTime = { restSheet = true },
                onHide = { restMin = true },
            )
        }
        // The one toast: same place every time, just above whatever sits at the bottom (keypad, rest pill or nothing).
        var shownNotice by remember { mutableStateOf(Notice("")) }
        notice?.let { shownNotice = it }
        val gStyleT = remember(c) { uk.woozy.fit.designsystem.glassStyle(c.dark, c.ink, c.muted) }
        uk.woozy.fit.designsystem.GlassToast(
            shownNotice.text, notice != null, backdrop, gStyleT,
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.navigationBars)
                .padding(bottom = if (editing != null) 330.dp else if (restLeft > 0 && restMin) 96.dp else 72.dp),
            action = if (shownNotice.undo != null) "Undo" else null,
            onAction = { val u = notice?.undo; notice = null; if (u != null) scope.launch { u() } },
        )
        countdownSec?.takeIf { countdown > 0 }?.let { sec ->
            val firstName = sets.filter { it.section == sec }.minByOrNull { it.position }?.exerciseName.orEmpty()
            Box(
                Modifier.fillMaxSize().background(c.page).tickable(role = Role.Button, onClickLabel = "Start now") { countdown = 0 },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(32.dp)) {
                    HqText("GET READY", 13.sp, FontWeight.SemiBold, c.muted, letterSpacing = 2.sp)
                    HqText("$countdown", 120.sp, FontWeight.Bold, c.ink)
                    HqText(firstName, 20.sp, FontWeight.SemiBold, textAlign = TextAlign.Center)
                    HqText("Tap to start now", 13.sp, color = c.muted)
                }
            }
        }
        if (locked) {
            Box(
                Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.72f))
                    .pointerInput(Unit) { awaitPointerEventScope { while (true) { awaitPointerEvent().changes.forEach { it.consume() } } } },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    val white = androidx.compose.ui.graphics.Color.White
                    HqText(session?.let { clock((it.endedMs ?: now) - it.startedMs) } ?: "", 44.sp, FontWeight.Bold, white, letterSpacing = (-1).sp)
                    if (restLeft > 0) HqText("Rest ${clock(restLeft + 999)}", 18.sp, FontWeight.SemiBold, white.copy(alpha = 0.85f))
                    Spacer(Modifier.height(24.dp))
                    Box(
                        Modifier.clip(CircleShape).background(white.copy(alpha = 0.16f))
                            .combinedClickable(onClick = {}, onLongClick = { tick(view); locked = false }, onLongClickLabel = "Unlock")
                            .padding(horizontal = 28.dp, vertical = 14.dp),
                    ) { HqText("Hold to unlock", 16.sp, FontWeight.SemiBold, white) }
                }
            }
        }
    }

    picking?.let { (position, mode) ->
        ExercisePickerSheet(
            db = db,
            onDismiss = { picking = null },
            swapFor = if (mode == PickMode.REPLACE) sets.firstOrNull { it.position == position }?.exerciseId else null,
            onPick = { exercise ->
                picking = null
                scope.launch {
                    when (mode) {
                        PickMode.REPLACE -> Sessions.replace(db, sessionId, position, exercise)
                        PickMode.BEFORE -> Sessions.add(db, sessionId, position, exercise, Sessions.Where.BEFORE)
                        PickMode.AFTER -> Sessions.add(db, sessionId, position, exercise, Sessions.Where.AFTER)
                        PickMode.SUPERSET -> Sessions.add(db, sessionId, position, exercise, Sessions.Where.SUPERSET)
                    }
                }
            },
        )
    }

    settingsFor?.let { f ->
        ExerciseSettingsSheet(db, f.exerciseId, f.exerciseName, f.targetRepsMin, f.targetRepsMax) { settingsFor = null; prefsTick++ }
    }
    if (restSheet) {
        var pick by remember { mutableStateOf((((restLeft + 999) / 1000 / 5) * 5).toDouble().coerceAtLeast(30.0)) }
        ModalBottomSheet(onDismissRequest = { restSheet = false }, containerColor = c.card) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HqText("Rest timer", 15.sp, FontWeight.SemiBold, c.muted)
                HqText(clock(pick.toLong() * 1000), 48.sp, FontWeight.Bold, letterSpacing = (-1).sp)
                RulerPicker(pick, { pick = it }, 0.0, 600.0, 5.0, 6, { clock(it.toLong() * 1000) }, description = "Rest time")
                HqText("Drag the ruler to change the time left.", 13.sp, color = c.muted)
                HqPillButton("Set", onClick = {
                    if (pick <= 0.0) { restEnd = 0; RestTimer.cancel(context) }
                    else { restEnd = System.currentTimeMillis() + pick.toLong() * 1000; RestTimer.start(context, restEnd, "Rest", extend = true) }
                    restSheet = false
                }, modifier = Modifier.fillMaxWidth())
                HqPillButton("Skip rest", onClick = { restEnd = 0; RestTimer.cancel(context); restSheet = false }, style = PillStyle.Tonal)
            }
        }
    }
    // After swapBlocks(upper, lower) the lower block holds the first slots of the pair; swapping those back undoes it.
    suspend fun undoSwap(upper: List<Int>, lower: List<Int>) {
        val all = (upper + lower).sorted()
        Sessions.swapBlocks(db, sessionId, all.take(lower.size), all.drop(lower.size))
    }
    if (listOpen) {
        // The workout overview, the same page you see before you start (Everfit's): the blue top with Continue and Cancel,
        // then the whole plan as a timeline with your progress. Back from the section's start page lands here.
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { listOpen = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            Column(Modifier.fillMaxSize().background(c.page).navigationBarsPadding().verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                Box(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                        .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(c.gradientStart, c.gradientEnd)))
                        .statusBarsPadding(),
                ) {
                    Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 24.dp)) {
                        Box(Modifier.size(44.dp).clip(CircleShape).tickable(role = Role.Button, onClickLabel = "Back to the workout") { listOpen = false }, contentAlignment = Alignment.Center) {
                            Icon(androidx.compose.material.icons.Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to the workout", tint = c.onGradient, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.height(36.dp))
                        Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HqText(if (isDone) "WORKOUT" else "TODAY'S WORKOUT", 12.sp, FontWeight.SemiBold, c.onGradient.copy(alpha = 0.8f), letterSpacing = 0.5.sp)
                            HqText(session?.name.orEmpty().uppercase(java.util.Locale.UK), 22.sp, FontWeight.Bold, c.onGradient, letterSpacing = 4.sp, maxLines = 2)
                            if (!isDone) Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                HqPillButton("Continue", onClick = { listOpen = false }, style = PillStyle.OnGradient, modifier = Modifier.widthIn(min = 120.dp))
                                Box(
                                    Modifier.height(48.dp).clip(CircleShape).background(c.onGradient.copy(alpha = 0.18f))
                                        .tickable(role = Role.Button) { listOpen = false; confirmCancel = true }.padding(horizontal = 26.dp),
                                    contentAlignment = Alignment.Center,
                                ) { HqText("Cancel", 15.sp, FontWeight.SemiBold, c.onGradient) }
                            }
                        }
                    }
                }
                sectionKeys.forEachIndexed { si, sec ->
                    val units = pagesOf(sec)
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(c.hairline))
                        Spacer(Modifier.width(12.dp))
                        HqText(Section.fromKey(sec).title, 17.sp, FontWeight.Bold)
                    }
                    units.forEachIndexed { ui, unit ->
                        if (unit.size > 1) HqText("SUPERSET", 12.sp, FontWeight.SemiBold, c.muted, letterSpacing = 0.5.sp, modifier = Modifier.padding(start = 44.dp, top = 6.dp))
                        unit.forEachIndexed { gi, g ->
                            val f = g.first()
                            val work = g.filter { it.setType != "warmup" }
                            val doneN = work.count { it.done }
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 72.dp)
                                    .tickable(role = Role.Button, onClickLabel = "Go to ${f.exerciseName}") {
                                        listOpen = false
                                        if (phases[sec] != SectionPhase.ACTIVE) phases[sec] = SectionPhase.ACTIVE
                                        jumpTo = f.position
                                        scope.launch { pager.animateScrollToPage(si) }
                                    }
                                    .padding(start = 16.dp, end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.width(10.dp).height(72.dp), contentAlignment = Alignment.Center) { Box(Modifier.width(1.5.dp).fillMaxHeight().background(c.hairline)) }
                                Spacer(Modifier.width(12.dp))
                                ExerciseThumb(f.exerciseName, 52.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    HqText(f.exerciseName, 15.sp, FontWeight.SemiBold, maxLines = 2)
                                    HqText("$doneN of ${work.size} set${if (work.size == 1) "" else "s"}", 13.sp, color = if (work.isNotEmpty() && doneN == work.size) c.primary else c.muted)
                                }
                                // Arrows on the first row of each block; a superset moves as one.
                                if (gi == 0 && !isDone && units.size > 1) {
                                    val up = units.getOrNull(ui - 1); val down = units.getOrNull(ui + 1)
                                    fun pos(u: List<List<SetLogEntity>>) = u.map { it.first().position }
                                    Icon(
                                        Icons.Rounded.KeyboardArrowUp, contentDescription = "Move ${f.exerciseName} up", tint = if (up != null) c.ink else c.track,
                                        modifier = Modifier.size(40.dp).clip(CircleShape).tickable(role = Role.Button, enabled = up != null) {
                                            val a = pos(up!!); val b = pos(unit)
                                            scope.launch { Sessions.swapBlocks(db, sessionId, a, b) }
                                            say("Moved up") { undoSwap(a, b) }
                                        }.padding(8.dp),
                                    )
                                    Icon(
                                        Icons.Rounded.KeyboardArrowDown, contentDescription = "Move ${f.exerciseName} down", tint = if (down != null) c.ink else c.track,
                                        modifier = Modifier.size(40.dp).clip(CircleShape).tickable(role = Role.Button, enabled = down != null) {
                                            val a = pos(unit); val b = pos(down!!)
                                            scope.launch { Sessions.swapBlocks(db, sessionId, a, b) }
                                            say("Moved down") { undoSwap(a, b) }
                                        }.padding(8.dp),
                                    )
                                } else if (!isDone && units.size > 1) Spacer(Modifier.width(80.dp))
                            }
                        }
                    }
                }
                if (!isDone) {
                    HqPillButton("Add exercise", onClick = { listOpen = false; picking = (sets.maxOfOrNull { it.position } ?: 0) to PickMode.AFTER }, style = PillStyle.Tonal, modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp).fillMaxWidth())
                    HqText(
                        "Minimise and keep it running", 14.sp, FontWeight.Medium, c.muted, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(12.dp)).tickable(role = Role.Button) { listOpen = false; onLeave() }.padding(vertical = 12.dp),
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
    if (confirmCancel) {
        val secTitle = sectionKeys.getOrNull(pager.currentPage)?.let { Section.fromKey(it).title } ?: "workout"
        SheetDialog(
            onDismissRequest = { confirmCancel = false },
            title = "Cancel $secTitle?",
            message = "Any progress logged in this workout will be discarded. Would you like to cancel?",
            confirm = "Cancel",
            onConfirm = {
                confirmCancel = false
                scope.launch { RestTimer.cancel(context); Sessions.discard(db, sessionId); onDiscarded() }
            },
            dismiss = "Resume section",
            danger = true,
        )
    }
    if (confirmFinish) {
        SheetDialog(
            onDismissRequest = { confirmFinish = false; if (pager.currentPage >= finishIndex) scope.launch { pager.animateScrollToPage((finishIndex - 1).coerceAtLeast(0)) } },
            title = "Finish workout?",
            message = if (notTicked > 0) "$notTicked set${if (notTicked == 1) " is" else "s are"} not ticked. They won't count." else "Every set is ticked. It goes into your history.",
            confirm = "Finish",
            onConfirm = {
                confirmFinish = false
                scope.launch { finishNow() }
            },
            dismiss = "Keep going",
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseCard(
    group: List<SetLogEntity>,
    previous: Map<Pair<Long, Int>, String>,
    prevVals: Map<Pair<Long, Int>, Pair<Double?, Int?>> = emptyMap(),
    editing: Editing?,
    onToggle: (SetLogEntity) -> Unit,
    onEdit: (SetLogEntity, Boolean) -> Unit,
    onAddSet: () -> Unit,
    onPick: (PickMode) -> Unit,
    onDeleteSet: (SetLogEntity) -> Unit,
    onSetType: (SetLogEntity, String) -> Unit,
    onSetRpe: (SetLogEntity, Double?) -> Unit,
    onInfo: () -> Unit,
    onMarkAll: () -> Unit,
    onHistory: () -> Unit,
    onNote: () -> Unit,
    showThumb: Boolean = true,
    plates: String? = null,
    onWarmup: (() -> Unit)? = null,
    warmOn: Boolean = false,
    nextLine: String? = null,
    onUseTarget: (() -> Unit)? = null,
    onSettings: () -> Unit = {},
    onCopyPrevious: (SetLogEntity) -> Unit = {},
    onDuplicateSet: (SetLogEntity) -> Unit = {},
    onPlates: (() -> Unit)? = null,
    /** The set showing its "how hard" chips, and how to close them. */
    effortFor: Long? = null,
    onEffortClose: () -> Unit = {},
    /** - and + on a set's reps (weight = false) or weight (weight = true). */
    onStep: (SetLogEntity, Boolean, Int) -> Unit = { _, _, _ -> },
    onCopyAll: () -> Unit = {},
    onRemove: (() -> Unit)? = null,
) {
    val c = HqTheme.colors
    val first = group.first()
    HqCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(top = 14.dp, bottom = 12.dp)) {
            // The name (tap it for how to do it), then Everfit's row of round icons for everything you can do to the
            // exercise, then GymMane's pinned note. No menu to dig through.
            Row(Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(12.dp)).tickable(role = Role.Button, onClickLabel = "Show how to do it", onClick = onInfo), verticalAlignment = Alignment.CenterVertically) {
                if (showThumb) ExerciseThumb(first.exerciseName, 44.dp, Modifier.padding(end = 10.dp))
                HqText(first.exerciseName, 19.sp, FontWeight.SemiBold, maxLines = 2, modifier = Modifier.weight(1f))
            }
            // Four round buttons: History, Comments, Swap, and a menu for the rest. Nothing here scrolls sideways, so a swipe
            // across them always moves between exercises.
            var menu by remember { mutableStateOf(false) }
            Row(
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionIcon(Icons.Rounded.History, "History", onClick = onHistory)
                ActionIcon(Icons.Rounded.ChatBubbleOutline, "Comments", onClick = onNote)
                ActionIcon(Icons.Rounded.SwapHoriz, "Swap exercise") { onPick(PickMode.REPLACE) }
                ActionIcon(Icons.Rounded.MoreVert, "More") { menu = true }
            }
            // The menu is a bottom sheet like History and Swap, so the screen dims the same way for all four.
            if (menu) ListSheet(onDismissRequest = { menu = false }, title = first.exerciseName) {
                @Composable fun Item(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, warn: Boolean = false, go: () -> Unit) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).tickable(role = Role.Button) { menu = false; go() }.padding(horizontal = 6.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(icon, contentDescription = null, tint = if (warn) c.warn else c.ink, modifier = Modifier.size(22.dp))
                        HqText(label, 16.sp, color = if (warn) c.warn else c.ink)
                    }
                }
                Item(Icons.Rounded.Add, if (first.durationSec != null) "Add round" else "Add set", go = onAddSet)
                if (group.size > 1) Item(Icons.Rounded.DeleteOutline, "Delete last set", warn = true, go = { onDeleteSet(group.last()) })
                Item(Icons.Rounded.SwapHoriz, "Replace exercise") { onPick(PickMode.REPLACE) }
                Item(Icons.Rounded.KeyboardArrowUp, "Add exercise before") { onPick(PickMode.BEFORE) }
                Item(Icons.Rounded.KeyboardArrowDown, "Add exercise after") { onPick(PickMode.AFTER) }
                Item(Icons.Rounded.Link, "Add a superset") { onPick(PickMode.SUPERSET) }
                if (onWarmup != null) Item(Icons.Rounded.Whatshot, if (warmOn) "Remove warm-up" else "Add warm-up", go = onWarmup)
                Item(Icons.Rounded.Tune, "Settings", go = onSettings)
                if (onRemove != null) Item(Icons.Rounded.Close, "Remove exercise", warn = true, go = onRemove)
            }
            if (plates != null) HqText(plates, 13.sp, color = c.muted, modifier = Modifier.padding(start = 16.dp, top = 8.dp))
            Spacer(Modifier.height(8.dp))
            if (first.durationSec != null) {
                group.forEach { set -> TimedRow(set, onToggle) }
            } else {
                // Last time, quietly, in one line; tap it to fill the sets still to do.
                val last = group.filter { it.setType != "warmup" }.mapNotNull { prevVals[it.exerciseId to it.setIndex]?.let { (w, r) -> if (w == null && r == null) null else "${NumberEntry.format(w ?: 0.0)} \u00d7 ${r ?: 0}" } }
                if (last.isNotEmpty()) HqText(
                    "Last time  " + last.joinToString(", "), 13.sp, color = c.muted, maxLines = 1,
                    modifier = Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(8.dp))
                        .tickable(role = Role.Button, onClickLabel = "Use last time's numbers", enabled = group.any { !it.done }) { onCopyAll() }
                        .padding(vertical = 4.dp),
                )
                StepperHeader()
                val currentId = group.firstOrNull { !it.done }?.id
                group.forEach { set ->
                    androidx.compose.runtime.key(set.id) {
                        val e = editing?.takeIf { it.setId == set.id }
                        var setMenu by remember { mutableStateOf(false) }
                        // Keep the row you are typing into in view above the keypad.
                        val bring = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
                        LaunchedEffect(e != null) { if (e != null) { kotlinx.coroutines.delay(280); bring.bringIntoView() } }
                        Box(Modifier.bringIntoViewRequester(bring).semantics {
                                customActions = listOfNotNull(
                                    CustomAccessibilityAction("Copy set") { onDuplicateSet(set); true },
                                    if (group.size > 1) CustomAccessibilityAction("Delete set") { onDeleteSet(set); true } else null,
                                )
                            }) {
                            val pv = prevVals[set.exerciseId to set.setIndex]
                            StepperSetRow(
                                number = when (set.setType) { "warmup" -> "W"; "drop" -> "D"; "failure" -> "F"; else -> set.setIndex.toString() },
                                reps = if (e != null && !e.weight) e.buffer else set.reps?.toString().orEmpty(),
                                repsGhost = (pv?.second ?: set.targetRepsMax ?: set.targetRepsMin)?.toString().orEmpty(),
                                weight = if (e != null && e.weight) e.buffer else set.weightKg?.let { NumberEntry.format(it) }.orEmpty(),
                                weightGhost = pv?.first?.let { NumberEntry.format(it) }.orEmpty(),
                                done = set.done,
                                onToggle = { onToggle(set) },
                                onReps = { d -> onStep(set, false, d) },
                                onWeight = { d -> onStep(set, true, d) },
                                onTypeReps = { onEdit(set, false) },
                                onTypeWeight = { onEdit(set, true) },
                                repsActive = e != null && !e.weight,
                                weightActive = e?.weight == true,
                                current = set.id == currentId,
                                onNumberClick = { setMenu = true },
                                numberColor = when (set.setType) { "warmup" -> c.carbs; "drop" -> c.fat; "failure" -> c.warn; else -> null },
                            )
                            uk.woozy.fit.designsystem.GlassDropdownMenu(expanded = setMenu, onDismissRequest = { setMenu = false }) {
                                listOf(
                                    Triple("normal", "Working", "Counts towards volume and records"),
                                    Triple("warmup", "Warm-up", "Light, to get ready; not counted"),
                                    Triple("drop", "Drop set", "Lower the weight straight after"),
                                    Triple("failure", "To failure", "Until you cannot do another clean rep"),
                                ).forEach { (k, label, hint) ->
                                    val on = set.setType == k
                                    uk.woozy.fit.designsystem.GlassDropdownItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Column(Modifier.weight(1f)) {
                                                    HqText(label, 15.sp, if (on) FontWeight.SemiBold else FontWeight.Normal, if (on) c.primary else c.ink)
                                                    HqText(hint, 12.sp, color = c.muted)
                                                }
                                                if (on) Icon(Icons.Rounded.Check, contentDescription = "Chosen", tint = c.primary, modifier = Modifier.size(18.dp))
                                            }
                                        },
                                        onClick = { setMenu = false; if (!on) onSetType(set, k) },
                                    )
                                }
                                if (set.setType != "warmup") uk.woozy.fit.designsystem.GlassDropdownItem(text = { HqText("Copy set", 15.sp) }, onClick = { setMenu = false; onDuplicateSet(set) })
                                if (group.size > 1) uk.woozy.fit.designsystem.GlassDropdownItem(text = { HqText("Delete set", 15.sp, color = c.warn) }, onClick = { setMenu = false; onDeleteSet(set) })
                                if (set.rpe != null) uk.woozy.fit.designsystem.GlassDropdownItem(text = { HqText("Clear effort", 15.sp) }, onClick = { setMenu = false; onSetRpe(set, null) })
                            }
                        }
                        // GymMane asks only about the set you just did: RPE chips under it, or ignore them.
                        androidx.compose.animation.AnimatedVisibility(set.id == effortFor && set.done && set.rpe == null) {
                            Row(Modifier.fillMaxWidth().padding(start = 44.dp, end = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                HqText("How hard?", 12.sp, FontWeight.SemiBold, c.muted)
                                listOf(6.0, 7.0, 8.0, 9.0, 10.0).forEach { r ->
                                    Box(
                                        Modifier.weight(1f).height(32.dp).clip(CircleShape).border(1.dp, c.primary.copy(alpha = 0.5f), CircleShape)
                                            .tickable(role = Role.Button, onClickLabel = "RPE ${r.toInt()}") { onSetRpe(set, r); onEffortClose() },
                                        contentAlignment = Alignment.Center,
                                    ) { HqText(r.toInt().toString(), 13.sp, FontWeight.SemiBold, c.primary) }
                                }
                                Icon(Icons.Rounded.Close, contentDescription = "Not now", tint = c.muted, modifier = Modifier.size(32.dp).clip(CircleShape).tickable(role = Role.Button, onClick = onEffortClose).padding(6.dp))
                            }
                        }
                    }
                }
            }
            // One button at the foot: tick every set that is left. Add set and the rest are in the menu above.
            if (group.any { !it.done }) HqPillButton("Mark all", onClick = onMarkAll, style = PillStyle.Tonal, modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp))
        }
    }
}

/** GymMane's dashed button: a light outline in dashes, a + and a short label. Used under the sets. */
@Composable
private fun DashedAction(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = HqTheme.colors
    Box(
        modifier.height(44.dp).clip(RoundedCornerShape(14.dp))
            .drawBehind {
                val r = 14.dp.toPx()
                drawRoundRect(
                    c.muted.copy(alpha = 0.45f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(r),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                )
            }
            .tickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!label.startsWith("Remove")) Icon(Icons.Rounded.Add, contentDescription = null, tint = c.ink, modifier = Modifier.size(16.dp))
            HqText(label, 14.sp, FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun TimedRow(set: SetLogEntity, onToggle: (SetLogEntity) -> Unit) {
    val c = HqTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Everfit-style timer for timed exercises: tap to count down; at zero it buzzes and ticks the set off.
        val total = set.durationSec ?: 0
        var left by androidx.compose.runtime.saveable.rememberSaveable(set.id) { mutableStateOf(total) }
        var running by androidx.compose.runtime.saveable.rememberSaveable(set.id) { mutableStateOf(false) }
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        LaunchedEffect(running) {
            while (running && left > 0) { kotlinx.coroutines.delay(1000); left -= 1 }
            if (running && left <= 0) {
                running = false
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                if (!set.done) onToggle(set)
            }
        }
        Column(Modifier.weight(1f)) {
            if (total > 0 && !set.done) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HqText("%d:%02d".format(left / 60, left % 60), 26.sp, FontWeight.Bold, if (running) c.primary else c.ink, letterSpacing = (-0.5).sp)
                    Spacer(Modifier.width(12.dp))
                    Box(
                        Modifier.clip(CircleShape).background(if (running) c.track else c.primary)
                            .tickable(role = Role.Button) { if (left <= 0) left = total; running = !running }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) { HqText(if (running) "Pause" else if (left < total) "Resume" else "Start", 14.sp, FontWeight.SemiBold, if (running) c.ink else c.onPrimary) }
                    if (left < total && !running) HqText("Reset", 14.sp, FontWeight.SemiBold, c.muted, modifier = Modifier.padding(start = 12.dp).tickable(role = Role.Button) { left = total })
                }
                if (total > 0) uk.woozy.fit.designsystem.HqProgressBar(1f - left / total.toFloat(), c.primary, Modifier.padding(top = 8.dp, end = 12.dp), height = 4.dp)
            } else HqText(if (set.done) "Done" else "Not done", 15.sp, color = if (set.done) c.primary else c.muted)
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (set.done) c.ink else c.track)
                .toggleable(value = set.done, role = Role.Checkbox, onValueChange = { onToggle(set) }),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = if (set.done) "Done" else "Mark done",
                tint = if (set.done) c.page else c.muted,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** After finishing: time and stats, records, sleep and energy, then how it felt. */
@Composable
fun WorkoutSummaryScreen(db: HqFitDatabase, sessionId: Long, onDone: () -> Unit, onEdit: () -> Unit = {}) {
    // The battery question waits for the end of the first workout, not its start (GymMane).
    BatteryAskOnce()
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val summary by produceState<SessionSummary?>(null, sessionId) { value = Sessions.summary(db, sessionId, System.currentTimeMillis()) }
    val session by produceState<uk.woozy.fit.data.db.WorkoutSessionEntity?>(null, sessionId) { value = db.sessions().get(sessionId) }
    var feeling by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(session) { if (feeling == null) session?.feeling?.let { feeling = it.toFloat() } }
    val sets by produceState(emptyList<SetLogEntity>(), sessionId) { value = db.sessions().sets(sessionId).filter { it.done } }
    BackHandler(onBack = onDone)
    var askDelete by remember { mutableStateOf(false) }
    val zone = java.time.ZoneId.systemDefault()
    var sleep by remember { mutableStateOf<Int?>(null) }
    var energy by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(session) { session?.let { if (sleep == null) sleep = it.sleep; if (energy == null) energy = it.energy } }
    fun saveRatings() { scope.launch { db.sessions().setSleepEnergy(sessionId, sleep, energy) } }
    // Headline extras: weeks in a row with a workout, and volume against the last time you did this workout.
    var weekGoal by remember { mutableStateOf(false) }
    val extra by produceState<Pair<Int, String?>>(0 to null, sessionId, summary) {
        val sm = summary ?: return@produceState
        val me = db.sessions().get(sessionId) ?: return@produceState
        val done = db.sessions().doneSince(me.startedMs - 400L * 86_400_000)
        val monday = { ms: Long -> java.time.Instant.ofEpochMilli(ms).atZone(zone).toLocalDate().with(java.time.DayOfWeek.MONDAY) }
        val weeks = done.map { monday(it.startedMs) }.toSet() + monday(me.startedMs)
        var w = monday(me.startedMs); var n = 0
        while (w in weeks) { n++; w = w.minusWeeks(1) }
        // Weekly goal: every workout planned this week is done (this one included).
        val wk = monday(me.startedMs)
        val planned = db.schedule().between(wk.toString(), wk.plusDays(6).toString())
        weekGoal = planned.isNotEmpty() && planned.all { it.status == "done" || it.id == me.scheduledId }
        val prev = done.filter { it.id != sessionId && it.name == me.name && it.startedMs < me.startedMs }.maxByOrNull { it.startedMs }
        val line = prev?.let { p ->
            Sessions.summary(db, p.id, System.currentTimeMillis())?.volumeKg?.takeIf { it > 0 && sm.volumeKg > 0 }?.let { pv ->
                val pct = Math.round((sm.volumeKg - pv) / pv * 100).toInt()
                "Volume ${if (pct >= 0) "+" else ""}$pct% vs last ${me.name}"
            }
        }
        value = n to line
    }
    val started = session?.startedMs?.let { java.time.Instant.ofEpochMilli(it).atZone(zone) }
    var light by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(session) { if (light == null) light = session?.light }

    // Laid out like every other page (and GymMane's finish screen): the blue card on top with the headline and the
    // numbers, then the three sliders, then any records, kept to one line each.
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        val s = summary
        // Same top as every other page: back button and the big name, which folds into a small title as you scroll.
        BackBar(summary?.name.orEmpty().ifBlank { "Workout" }, onBack = onDone, modifier = Modifier.padding(horizontal = 16.dp))
        Box(Modifier.weight(1f)) {
        // The same soft fade as the tab pages' small title bar: content melts under the folded title instead of being cut.
        val fadeIn by androidx.compose.animation.core.animateFloatAsState(if (scroll.value > 0) 1f else 0f, androidx.compose.animation.core.tween(200), label = "endFade")
        if (fadeIn > 0f) Box(
            Modifier.fillMaxWidth().height(20.dp).zIndex(1f).graphicsLayer { alpha = fadeIn }
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c.page, c.page.copy(alpha = 0f)))),
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (s != null) {
                val end = session?.endedMs?.let { java.time.Instant.ofEpochMilli(it).atZone(zone) }
                val hm = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
                val head = when {
                    s.records.size == 1 -> "New personal record"
                    s.records.size > 1 -> "${s.records.size} personal records"
                    weekGoal -> "Weekly goal reached"
                    extra.first >= 2 -> "${extra.first} weeks in a row"
                    else -> "Workout logged"
                }
                uk.woozy.fit.designsystem.GradientCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        HqText(
                            listOfNotNull(started?.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.UK)), started?.let { st -> st.format(hm) + (end?.let { " - " + it.format(hm) } ?: "") })
                                .joinToString("  \u00b7  ").uppercase(java.util.Locale.UK),
                            12.sp, FontWeight.SemiBold, c.onGradient.copy(alpha = 0.75f), letterSpacing = 1.sp, maxLines = 1,
                        )
                        HqText(head, 22.sp, FontWeight.Bold, c.onGradient, maxLines = 2, letterSpacing = (-0.3).sp)
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth()) {
                            @Composable fun Fig(v: String, l: String) = Column(Modifier.weight(1f)) {
                                HqText(v, 20.sp, FontWeight.Bold, c.onGradient, maxLines = 1)
                                HqText(l, 12.sp, color = c.onGradient.copy(alpha = 0.75f), maxLines = 1)
                            }
                            Fig("${s.durationMs / 60_000}", "minutes")
                            Fig("${s.setsDone}/${s.setsTotal}", "sets")
                            if (s.volumeKg > 0) Fig(formatWhole(s.volumeKg), "kg lifted")
                            else Fig("${sets.map { it.position }.distinct().size}", "exercises")
                        }
                        extra.second?.let {
                            Spacer(Modifier.height(4.dp))
                            HqText(it, 13.sp, FontWeight.SemiBold, c.onGradient, Modifier.clip(CircleShape).background(c.onGradient.copy(alpha = 0.16f)).padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }
                // The three ratings, one slider each, all optional. How it felt first.
                HqCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        RatingSlider("How hard was it?", feeling?.toInt(), listOf("Very easy", "Easy", "Just right", "Hard", "All out"), c.primary) { v ->
                            feeling = v?.toFloat(); scope.launch { db.sessions().setFeeling(sessionId, v) }
                        }
                        RatingSlider("Sleep last night", sleep, listOf("Awful", "Poor", "Okay", "Good", "Great"), c.protein) { sleep = it; saveRatings() }
                        RatingSlider("Energy", energy, listOf("Awful", "Poor", "Okay", "Good", "Great"), c.fat) { energy = it; saveRatings() }
                    }
                }
                if (s.records.isNotEmpty()) HqCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(vertical = 8.dp)) {
                        s.records.forEachIndexed { i, r ->
                            if (i > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(0.5.dp).background(c.hairline))
                            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = c.fat, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    HqText(r.exerciseName, 15.sp, FontWeight.SemiBold, maxLines = 1)
                                    HqText(r.records.firstOrNull()?.label.orEmpty().let { if (r.records.size > 1) "$it and more" else it }, 12.sp, color = c.muted, maxLines = 1)
                                }
                                HqText("${NumberEntry.format(r.best.weightKg)} \u00d7 ${r.best.reps}", 16.sp, FontWeight.Bold)
                            }
                        }
                    }
                }
                // Moved here from the workout's menu: mark it as a light day once you know how it went.
                if (session?.status == "done") HqCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            HqText("Light session", 15.sp, FontWeight.Medium)
                            HqText("Next targets stay as they are", 12.sp, color = c.muted)
                        }
                        uk.woozy.fit.designsystem.HapticSwitch(checked = light == true, onCheckedChange = { v -> light = v; scope.launch { db.sessions().setLight(sessionId, v) } })
                    }
                }
                // A medal earned with this workout: show it now, once (GymMane's celebration), not just a dot on Profile.
                val ctxM = LocalContext.current
                var medalNow by remember { mutableStateOf<Medal?>(null) }
                LaunchedEffect(sessionId) {
                    val earned = medalsFor(loadProfileStats(db)).filter { it.earned }
                    val seen = MedalSeen.seen(ctxM)
                    if (seen >= 0 && earned.size > seen) medalNow = earned.last()
                    if (earned.isNotEmpty()) MedalSeen.markSeen(ctxM, earned.size)
                }
                medalNow?.let { MedalSheet(it) { medalNow = null } }
                // What you did, one line per exercise (GymMane's workout view), with Copy as text for sharing.
                val did by produceState(emptyList<List<SetLogEntity>>(), sessionId) {
                    value = db.sessions().sets(sessionId).filter { it.done && it.setType != "warmup" }.groupBy { it.position }.toSortedMap().values.toList()
                }
                fun setText(st: SetLogEntity) = st.durationSec?.let { formatDuration(it) } ?: "${NumberEntry.format(st.weightKg ?: 0.0)} kg \u00d7 ${st.reps ?: 0}"
                if (did.isNotEmpty()) HqCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            HqText("What you did", 15.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            val clip = androidx.compose.ui.platform.LocalClipboardManager.current
                            HqText("Copy", 14.sp, FontWeight.SemiBold, c.primary, Modifier.clip(CircleShape).tickable(role = Role.Button, onClickLabel = "Copy as text") {
                                val head = (session?.name ?: "Workout") + ", " + java.time.Instant.ofEpochMilli(session?.startedMs ?: 0L).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.UK))
                                clip.setText(androidx.compose.ui.text.AnnotatedString(head + "\n" + did.joinToString("\n") { g -> g.first().exerciseName + ": " + g.joinToString(", ") { st -> setText(st) } }))
                            }.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                        // Everfit's layout: the exercise's picture and name, then one line per set with the set number on the left.
                        did.forEachIndexed { gi, g ->
                            if (gi > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(0.5.dp).background(c.hairline))
                            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ExerciseThumb(g.first().exerciseName, 48.dp, Modifier.padding(end = 12.dp))
                                    Column(Modifier.weight(1f)) {
                                        HqText(g.first().exerciseName, 15.sp, FontWeight.SemiBold, maxLines = 2)
                                        HqText("${g.size} set${if (g.size == 1) "" else "s"}", 12.sp, color = c.muted)
                                    }
                                }
                                g.forEachIndexed { si, st ->
                                    Row(Modifier.fillMaxWidth().padding(start = 60.dp)) {
                                        HqText("${si + 1}", 13.sp, FontWeight.SemiBold, c.muted, Modifier.width(28.dp))
                                        HqText(setText(st), 14.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
        Column(Modifier.navigationBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HqPillButton("Edit sets", onClick = onEdit, modifier = Modifier.weight(1f), style = PillStyle.Outline)
                HqPillButton("Done", onClick = onDone, modifier = Modifier.weight(1f), style = PillStyle.Filled)
            }
            HqPillButton("Delete workout", onClick = { askDelete = true }, modifier = Modifier.fillMaxWidth(), style = PillStyle.Danger)
        }
        if (askDelete) SheetDialog(
            onDismissRequest = { askDelete = false },
            title = "Delete this workout?",
            message = "Its sets and records go from your history. The day goes back to planned.",
            confirm = "Delete",
            danger = true,
            onConfirm = { askDelete = false; scope.launch { Sessions.deleteFinished(db, sessionId); onDone() } },
        )
    }
}

/**
 * One rating slider (used for how hard, sleep and energy, so all three look and feel the same): a rounded track
 * that fills up to the value, a round thumb that snaps to five steps with a tick on each, and the word for the
 * value beside the label. Drag or tap anywhere on the track; tap the label's word to clear it. Unset until touched.
 */
@Composable
private fun RatingSlider(label: String, value: Int?, words: List<String>, color: androidx.compose.ui.graphics.Color, onChange: (Int?) -> Unit) {
    val c = HqTheme.colors
    val view = LocalView.current
    val cur by androidx.compose.runtime.rememberUpdatedState(value)
    val curChange by androidx.compose.runtime.rememberUpdatedState(onChange)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HqText(label, 15.sp, FontWeight.Medium, modifier = Modifier.weight(1f))
            HqText(
                value?.let { words[(it - 1).coerceIn(0, 4)] } ?: "Slide to rate", 13.sp,
                if (value != null) FontWeight.SemiBold else FontWeight.Normal, if (value != null) color else c.muted,
                if (value != null) Modifier.clip(CircleShape).tickable(role = Role.Button, onClickLabel = "Clear $label") { onChange(null) } else Modifier,
            )
        }
        androidx.compose.foundation.layout.BoxWithConstraints(
            Modifier.fillMaxWidth().height(32.dp)
                .semantics {
                    contentDescription = label
                    stateDescription = value?.let { words[(it - 1).coerceIn(0, 4)] } ?: "Not set"
                    setProgress { t -> curChange(kotlin.math.round(t).toInt().coerceIn(1, 5)); true }
                    progressBarRangeInfo = androidx.compose.ui.semantics.ProgressBarRangeInfo((value ?: 3).toFloat(), 1f..5f, steps = 3)
                }
                .pointerInput(Unit) {
                    fun at(x: Float) = (1 + kotlin.math.round((x / size.width).coerceIn(0f, 1f) * 4)).toInt()
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var last = at(down.position.x)
                        if (last != cur) { crisp(view); curChange(last) }
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull() ?: break
                            if (!ch.pressed) break
                            ch.consume()
                            val v = at(ch.position.x)
                            if (v != last) { last = v; crisp(view); curChange(v) }
                        }
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            val f by androidx.compose.animation.core.animateFloatAsState(((value ?: 1) - 1) / 4f, androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 600f), label = "rate")
            val thumb = 26.dp
            Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(c.track))
            if (value != null) Box(Modifier.width(thumb / 2 + (maxWidth - thumb) * f).height(10.dp).clip(CircleShape).background(color))
            // Five step marks, so the snap points are visible before you touch it.
            Row(Modifier.fillMaxWidth().padding(horizontal = thumb / 2 - 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                repeat(5) { Box(Modifier.size(4.dp).clip(CircleShape).background(c.card.copy(alpha = 0.9f))) }
            }
            if (value != null) Box(
                Modifier.offset { androidx.compose.ui.unit.IntOffset(((maxWidth - thumb) * f).roundToPx(), 0) }.size(thumb)
                    .shadow(4.dp, CircleShape).clip(CircleShape).background(c.card).border(2.dp, color, CircleShape),
            )
        }
    }
}

private fun crisp(v: android.view.View) = uk.woozy.fit.designsystem.crispTick(v)

private enum class PickMode { REPLACE, BEFORE, AFTER, SUPERSET }

/** "Chest · Barbell": muscle and kit in sentence case, whatever case the library stored them in. */
private fun pickerLine(e: ExerciseEntity): String =
    listOf(e.muscle, e.equipment).map { it.trim().replace('_', ' ') }.filter { it.isNotBlank() }
        .joinToString(" \u00b7 ") { it.lowercase().replaceFirstChar { ch -> ch.uppercase() } }

/** Search the library and pick one exercise. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExercisePickerSheet(db: HqFitDatabase, onDismiss: () -> Unit, swapFor: Long? = null, onPick: (ExerciseEntity) -> Unit) {
    val c = HqTheme.colors
    var text by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<ExerciseEntity>()) }
    LaunchedEffect(text) { results = db.exercises().searchFiltered(text.trim(), "", "") }
    // Replacing: same-muscle swaps first (GymMane), ones you have done before at the top, then same equipment.
    var swaps by remember { mutableStateOf(emptyList<ExerciseEntity>()) }
    val pickCtx = LocalContext.current
    LaunchedEffect(swapFor) {
        val from = swapFor?.let { db.exercises().findById(it) } ?: return@LaunchedEffect
        val pool = db.exercises().similar(from.muscle, from.equipment, from.id, 40)
        val done = pool.filter { db.sessions().latestRow(it.id) != null }.map { it.id }.toSet()
        val favs = Favourites.all(pickCtx)
        // GymMane's ranking: kit you have (My equipment) first, then same equipment (8), favourites (4), done before
        // (3), then library order.
        swaps = pool.withIndex().sortedWith(compareByDescending<IndexedValue<ExerciseEntity>> { (_, e) ->
            (if (WorkoutPrefs.hasKit(pickCtx, e.equipment)) 20 else 0) +
                (if (e.equipment == from.equipment) 8 else 0) + (if (e.name in favs) 4 else 0) + (if (e.id in done) 3 else 0)
        }.thenBy { it.index }).map { it.value }
            .distinctBy { it.name.trim().lowercase() }.take(12) // the library has a few same-named entries
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.card,
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 8.dp)) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { HqText("Search exercises", 13.sp, color = c.muted) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            // Swaps arrive a moment after the list: jump back to the top so they are seen (a lazy list keeps its first item).
            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            LaunchedEffect(swaps) { if (swaps.isNotEmpty()) listState.scrollToItem(0) }
            LazyColumn(Modifier.heightIn(max = 480.dp), state = listState) {
                if (text.isBlank() && swaps.isNotEmpty()) {
                    item(key = "swaps") { uk.woozy.fit.designsystem.SectionLabel("Suggested swaps", Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)) }
                    items(swaps, key = { "s" + it.id }) { e ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 56.dp).tickable(role = Role.Button) { onPick(e) }.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ExerciseThumb(e.name, 40.dp, Modifier.padding(end = 12.dp))
                            Column {
                                HqText(e.name, 16.sp, FontWeight.Medium, maxLines = 2)
                                HqText(pickerLine(e), 13.sp, color = c.muted, maxLines = 1)
                            }
                        }
                    }
                    item(key = "all") { uk.woozy.fit.designsystem.SectionLabel("All exercises", Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)) }
                }
                items(results, key = { it.id }) { e ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).tickable(role = Role.Button) { onPick(e) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExerciseThumb(e.name, 40.dp, Modifier.padding(end = 12.dp))
                        Column {
                            HqText(e.name, 16.sp, FontWeight.Medium, maxLines = 2)
                            HqText(pickerLine(e), 13.sp, color = c.muted, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}


private enum class SectionPhase { INTRO, ACTIVE, COMPLETE }

/** Ticks every remaining set of one exercise, filling the target reps where none were typed. No rest timer.
 *  Returns the sets as they were, so the change can be undone. */
private suspend fun markAllDone(db: HqFitDatabase, group: List<SetLogEntity>): List<SetLogEntity> {
    val now = System.currentTimeMillis()
    val before = group.filter { !it.done }
    before.forEach { set ->
        if (set.durationSec == null && set.reps == null) {
            db.sessions().updateValues(set.id, set.weightKg, set.targetRepsMax ?: set.targetRepsMin)
        }
        db.sessions().updateDone(set.id, true, now)
    }
    return before
}

/** Puts sets back as they were before Mark all complete. */
private suspend fun unmarkAll(db: HqFitDatabase, before: List<SetLogEntity>) {
    before.forEach { set ->
        db.sessions().updateValues(set.id, set.weightKg, set.reps)
        db.sessions().updateDone(set.id, false, set.doneAtMs)
    }
}

@Composable
private fun Dots(count: Int, current: Int, on: androidx.compose.ui.graphics.Color, off: androidx.compose.ui.graphics.Color = on.copy(alpha = 0.35f)) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { i ->
            Box(Modifier.size(if (i == current) 8.dp else 6.dp).clip(CircleShape).background(if (i == current) on else off))
        }
    }
}

/** Before a section starts: its name, size, Start Section and the exercises it holds. */
@Composable
private fun SectionIntro(title: String, count: Int, groups: List<List<SetLogEntity>>, onStart: () -> Unit) {
    val c = HqTheme.colors
    androidx.compose.foundation.lazy.LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HqText(title, 24.sp, FontWeight.Bold)
                HqText(if (count == 1) "1 exercise" else "$count exercises", 14.sp, color = c.muted)
                Spacer(Modifier.height(8.dp))
                HqPillButton("Start section", onClick = onStart)
            }
        }
        itemsIndexed(groups, key = { _, g -> g.first().position }) { _, g ->
            val first = g.first()
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ExerciseThumb(first.exerciseName, 56.dp, Modifier.padding(end = 12.dp))
                Column(Modifier.weight(1f)) {
                    HqText(first.exerciseName, 16.sp, FontWeight.SemiBold, maxLines = 2)
                    val target = when {
                        first.durationSec != null -> formatDuration(first.durationSec!!)
                        first.targetRepsMin != null && first.targetRepsMax != null && first.targetRepsMin != first.targetRepsMax -> "${first.targetRepsMin}-${first.targetRepsMax} reps"
                        first.targetRepsMax != null -> "${first.targetRepsMax} " + if (first.targetRepsMax == 1) "rep" else "reps"
                        else -> ""
                    }
                    if (target.isNotEmpty()) HqText(target, 13.sp, color = c.muted)
                    if (first.supersetGroup != null) HqText("Superset", 12.sp, FontWeight.SemiBold, c.primary)
                }
                HqText("x${g.size}", 14.sp, color = c.muted)
            }
        }
    }
}

/**
 * Shown after Complete section: the badge springs in, confetti bursts out of it and falls away, then (if [onNext] is
 * set) the pager moves on to the next section by itself. The last section says to swipe to finish.
 */
@Composable
private fun SectionComplete(title: String, count: Int, last: Boolean, onEdit: () -> Unit, onNext: (() -> Unit)? = null, onFinish: () -> Unit = {}, finishLabel: String = "Swipe to complete workout") {
    val c = HqTheme.colors
    val bits = listOf(c.primary, c.protein, c.fat, c.carbs, c.warn, c.ok)
    val reduce = uk.woozy.fit.designsystem.rememberReduceMotion()
    val t = remember { androidx.compose.animation.core.Animatable(0f) }
    val pop = remember { androidx.compose.animation.core.Animatable(if (reduce) 1f else 0.4f) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    // Each piece: angle, speed, spin, size and colour, fixed for this screen.
    val pieces = remember {
        val rnd = java.util.Random(title.hashCode().toLong())
        List(46) { k ->
            floatArrayOf(
                (-150 + rnd.nextFloat() * 120).toFloat(), 0.55f + rnd.nextFloat() * 0.7f, (rnd.nextFloat() - 0.5f) * 900f,
                8f + rnd.nextFloat() * 8f, (k % bits.size).toFloat(), 6f + rnd.nextFloat() * 10f,
            )
        }
    }
    LaunchedEffect(Unit) {
        if (!reduce) {
            // GymMane's celebration: one strong buzz, then two light ones.
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            launch { kotlinx.coroutines.delay(110); haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove); kotlinx.coroutines.delay(110); haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove) }
            launch { pop.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.42f, stiffness = 380f)) }
            t.animateTo(1f, androidx.compose.animation.core.tween(2400, easing = androidx.compose.animation.core.LinearEasing))
        }
        if (onNext != null) { kotlinx.coroutines.delay(if (reduce) 900 else 0); onNext() }
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.size(150.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value }, contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2
                    val cx = size.width / 2
                    val cy = size.height / 2
                    val path = androidx.compose.ui.graphics.Path()
                    for (k in 0 until 6) {
                        val ang = Math.toRadians(60.0 * k - 90)
                        val x = cx + (r * Math.cos(ang)).toFloat()
                        val y = cy + (r * Math.sin(ang)).toFloat()
                        if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    drawPath(path, c.primary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HqText("$count", 40.sp, FontWeight.Bold, c.onPrimary)
                    HqText(if (count == 1) "exercise" else "exercises", 13.sp, color = c.onPrimary)
                }
            }
            Spacer(Modifier.height(20.dp))
            HqText("COMPLETED", 12.sp, FontWeight.SemiBold, c.primary, letterSpacing = 1.sp)
            HqText(title, 22.sp, FontWeight.Bold)
        }
        // Everfit's slider on the last section: drag the round button along the track to finish the workout.
        if (last) SwipeToComplete(finishLabel, onFinish, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 84.dp))
        // Confetti: thrown up and out from the badge, then gravity pulls it down while it spins and fades.
        if (!reduce) androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val p = t.value
            if (p <= 0f || p >= 1f) return@Canvas
            val ox = size.width / 2
            val oy = size.height / 2 - 40.dp.toPx()
            val reach = size.minDimension * 0.75f
            val g = size.height * 1.4f
            pieces.forEach { f ->
                val ang = Math.toRadians(f[0].toDouble())
                val v = reach * f[1] * 2.2f
                val x = ox + (Math.cos(ang) * v * p).toFloat()
                val y = oy + (Math.sin(ang) * v * p).toFloat() + g * p * p * 0.5f
                val alpha = (1f - ((p - 0.6f) / 0.4f).coerceIn(0f, 1f))
                val w = f[3].dp.toPx() * 0.6f
                // Paper flutter: each piece flips over as it falls (its height follows a cosine).
                rotate(f[2] * p, androidx.compose.ui.geometry.Offset(x, y)) {
                    scale(1f, kotlin.math.cos(f[5] * p).toFloat().coerceIn(-1f, 1f).let { if (kotlin.math.abs(it) < 0.12f) 0.12f else kotlin.math.abs(it) }, androidx.compose.ui.geometry.Offset(x, y)) {
                    drawRoundRect(
                        bits[f[4].toInt()].copy(alpha = alpha), androidx.compose.ui.geometry.Offset(x - w / 2, y - w),
                        androidx.compose.ui.geometry.Size(w, w * 2f), androidx.compose.ui.geometry.CornerRadius(w / 3),
                    )
                    }
                }
            }
        }
        HqPillButton("Edit", onClick = onEdit, style = PillStyle.Tonal, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp))
    }
}


/**
 * Plate calculator (GymMane's plate sheet): the plates for each side of the bar, drawn as a loaded bar, with - and +
 * to try other weights and a choice of bar. Opened by tapping "Per side" under a barbell lift.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun PlateSheet(startKg: Double, startBar: Double, onDismiss: () -> Unit) {
    val c = HqTheme.colors
    var kg by remember { mutableStateOf(startKg) }
    var bar by remember { mutableStateOf(startBar) }
    val side = uk.woozy.fit.model.Plates.perSide(kg, bar)
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.card) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            HqText("Plate calculator", 20.sp, FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                uk.woozy.fit.designsystem.HqPillButton("-2.5", onClick = { kg = (kg - 2.5).coerceAtLeast(bar) }, style = uk.woozy.fit.designsystem.PillStyle.Outline)
                HqText("${NumberEntry.format(kg)} kg", 34.sp, FontWeight.Bold)
                uk.woozy.fit.designsystem.HqPillButton("+2.5", onClick = { kg += 2.5 }, style = uk.woozy.fit.designsystem.PillStyle.Outline)
            }
            // The loaded bar: sleeve, then each plate sized by its weight.
            Row(Modifier.fillMaxWidth().height(110.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Box(Modifier.width(60.dp).height(10.dp).clip(RoundedCornerShape(3.dp)).background(c.muted.copy(alpha = 0.5f)))
                Box(Modifier.width(8.dp).height(30.dp).clip(RoundedCornerShape(2.dp)).background(c.muted))
                side.orEmpty().forEach { p ->
                    val h = (40 + p * 2.6).dp
                    Box(Modifier.padding(start = 2.dp).width(if (p >= 10) 16.dp else 11.dp).height(h).clip(RoundedCornerShape(4.dp)).background(c.primary.copy(alpha = (0.45 + p / 50.0).toFloat().coerceAtMost(1f))))
                }
                Box(Modifier.width(26.dp).height(10.dp).clip(RoundedCornerShape(3.dp)).background(c.muted.copy(alpha = 0.5f)))
            }
            HqText(
                when {
                    kg <= bar -> "Just the bar"
                    side == null -> "Can't be made exactly with 25 to 1.25 kg plates"
                    else -> "Each side: ${uk.woozy.fit.model.Plates.label(side)} kg"
                },
                16.sp, FontWeight.SemiBold,
            )
            uk.woozy.fit.designsystem.SegmentedChoice(listOf("10 kg bar", "15 kg bar", "20 kg bar"), listOf(10.0, 15.0, 20.0).indexOf(bar).coerceAtLeast(0), onSelect = { bar = listOf(10.0, 15.0, 20.0)[it] })
        }
    }
}

/** A workout toast: what happened, and how to take it back when it can be. */
private class Notice(val text: String, val undo: (suspend () -> Unit)? = null)

/**
 * Everfit's swipe to finish: a round button at the start of a long track; drag it to the far end and it completes,
 * let go early and it springs back. Ticks once at the end. TalkBack users get a plain button action.
 */
@Composable
private fun SwipeToComplete(label: String, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val c = HqTheme.colors
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val x = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier.fillMaxWidth().height(64.dp).clip(CircleShape).background(c.primary.copy(alpha = 0.12f))
            .semantics(mergeDescendants = true) { contentDescription = label; onClick(label) { onDone(); true } },
    ) {
        val knob = 56.dp
        val travel = with(androidx.compose.ui.platform.LocalDensity.current) { (maxWidth - knob - 8.dp).toPx() }
        val k = if (travel > 0) (x.value / travel).coerceIn(0f, 1f) else 0f
        HqText(label, 15.sp, FontWeight.SemiBold, c.primary.copy(alpha = 1f - k), Modifier.align(Alignment.Center).padding(start = knob))
        Box(
            Modifier.padding(4.dp).offset { androidx.compose.ui.unit.IntOffset(x.value.toInt(), 0) }.size(knob).clip(CircleShape).background(c.primary)
                .pointerInput(travel) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (x.value >= travel * 0.92f) { tick(view); scope.launch { x.animateTo(travel) }; onDone() }
                            else scope.launch { x.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.7f, stiffness = 500f)) }
                        },
                        onDragCancel = { scope.launch { x.animateTo(0f) } },
                    ) { ch, dx -> ch.consume(); scope.launch { x.snapTo((x.value + dx).coerceIn(0f, travel)) } }
                },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(28.dp)) }
    }
}

/**
 * Rest between sets: a card in the middle with the workout dimmed behind it, so the eye goes to the time.
 * -15 / +15 and Skip on the card; tap the time to set it; tap outside to tuck it into the small pill.
 */
@Composable
private fun RestCard(
    leftMs: Long,
    totalMs: Long,
    next: String?,
    onStep: (Int) -> Unit,
    onSkip: () -> Unit,
    onTapTime: () -> Unit,
    onHide: () -> Unit,
) {
    val c = HqTheme.colors
    val shown = remember { androidx.compose.animation.core.Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 420f)) }
    // Touch away and the card drops down to where the small pill sits, then hands over to it.
    LaunchedEffect(closing) { if (closing) { shown.animateTo(0f, androidx.compose.animation.core.tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing)); onHide() } }
    Box(
        Modifier.fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f * shown.value.coerceIn(0f, 1f)))
            .tickable(role = Role.Button, onClickLabel = "Hide rest") { closing = true },
        contentAlignment = Alignment.BottomCenter,
    ) {
        HqCard(
            Modifier.windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.navigationBars).padding(horizontal = 12.dp).padding(bottom = 16.dp).fillMaxWidth()
                .graphicsLayer { translationY = (1f - shown.value) * size.height * 0.9f; alpha = shown.value.coerceIn(0f, 1f) }
                // Taps on the card stay on the card.
                .pointerInput(Unit) { detectTapGestures { } },
        ) {
            Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HqText("REST", 12.sp, FontWeight.SemiBold, c.muted, letterSpacing = 2.sp)
                HqText(
                    clock(leftMs + 999), 64.sp, FontWeight.Bold, c.ink, letterSpacing = (-1.5).sp,
                    modifier = Modifier.clip(RoundedCornerShape(16.dp)).tickable(role = Role.Button, onClickLabel = "Change rest", onClick = onTapTime).padding(horizontal = 10.dp),
                )
                uk.woozy.fit.designsystem.HqProgressBar((leftMs / totalMs.toFloat()).coerceIn(0f, 1f), c.primary, Modifier.fillMaxWidth(), height = 6.dp)
                if (!next.isNullOrBlank()) HqText(if (next == "Last set done") next else "Next: $next", 14.sp, color = c.muted, textAlign = TextAlign.Center, maxLines = 2)
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HqPillButton("-15", onClick = { onStep(-15) }, style = PillStyle.Tonal, modifier = Modifier.weight(1f))
                    HqPillButton("+15", onClick = { onStep(15) }, style = PillStyle.Tonal, modifier = Modifier.weight(1f))
                    HqPillButton("Skip", onClick = onSkip, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}


/** Everfit's round action icon under the exercise name. */
@Composable
private fun ActionIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: androidx.compose.ui.graphics.Color? = null, onClick: () -> Unit) {
    val c = HqTheme.colors
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(c.track.copy(alpha = 0.7f)).tickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = tint ?: c.ink, modifier = Modifier.size(20.dp)) }
}


/** One exercise's History and Comments on two tabs: the sessions it has been in, and the pinned note that carries over. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun HistoryCommentsSheet(
    db: HqFitDatabase,
    name: String,
    exerciseId: Long,
    note: String,
    startTab: Int,
    onSaveNote: (String) -> Unit,
    onFullHistory: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = HqTheme.colors
    var tab by remember { mutableStateOf(startTab) }
    var text by remember { mutableStateOf(note) }
    val rows by androidx.compose.runtime.produceState(emptyList<uk.woozy.fit.data.db.HistoryRow>(), exerciseId) { value = db.sessions().exerciseHistory(exerciseId) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.card) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HqText(name, 19.sp, FontWeight.SemiBold, maxLines = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("History", "Comments").forEachIndexed { i, t ->
                    HqPillButton(t, onClick = { tab = i }, style = if (tab == i) PillStyle.Filled else PillStyle.Tonal, modifier = Modifier.weight(1f))
                }
            }
            if (tab == 0) {
                val days = rows.groupBy { it.sessionId }.values.sortedByDescending { it.first().startedMs }.take(12)
                if (days.isEmpty()) HqText("Nothing logged for this exercise yet.", 14.sp, color = c.muted)
                else Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    days.forEach { day ->
                        val d = java.time.Instant.ofEpochMilli(day.first().startedMs).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.UK))
                        Column {
                            HqText(d, 13.sp, FontWeight.SemiBold, c.muted)
                            HqText(day.sortedBy { it.setIndex }.joinToString(", ") { "${NumberEntry.format(it.weightKg)} \u00d7 ${it.reps}" }, 15.sp)
                        }
                    }
                }
                HqText(
                    "Open full history", 14.sp, FontWeight.SemiBold, c.primary,
                    Modifier.clip(RoundedCornerShape(10.dp)).tickable(role = Role.Button) { onDismiss(); onFullHistory() }.padding(vertical = 6.dp),
                )
            } else {
                HqText("Pinned to this exercise. It shows on the card and carries over next time.", 13.sp, color = c.muted)
                OutlinedTextField(value = text, onValueChange = { text = it }, placeholder = { HqText("Seat height, grip, how it felt", 14.sp, color = c.muted) }, modifier = Modifier.fillMaxWidth())
                HqPillButton("Save", onClick = { onSaveNote(text); onDismiss() }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
