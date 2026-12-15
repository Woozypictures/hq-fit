package uk.woozy.fit.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import uk.woozy.fit.data.db.ExerciseEntity
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.data.db.ScheduledWorkoutEntity
import uk.woozy.fit.data.db.TemplateItemEntity
import uk.woozy.fit.data.db.TemplateItemRow
import uk.woozy.fit.data.db.WorkoutTemplateEntity
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqPillButton
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.PillStyle
import uk.woozy.fit.designsystem.SectionLabel
import uk.woozy.fit.model.Section
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import uk.woozy.fit.designsystem.tickable

private fun fmt(d: Double?): String = d?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }.orEmpty()

/**
 * Edit a saved workout: rename, change sets, reps, weight, rest and notes, add or remove exercises, reorder,
 * link supersets, and put it on the calendar. Changes apply to future sessions; past sessions keep their own copy.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateEditorScreen(db: HqFitDatabase, templateId: Long, onBack: () -> Unit) {
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    val template by produceState<WorkoutTemplateEntity?>(null, templateId) { value = db.templates().get(templateId) }
    val items by remember(templateId) { db.templates().observeItems(templateId) }.collectAsState(initial = emptyList())
    var name by remember(template?.id) { mutableStateOf(template?.name.orEmpty()) }
    var editing by remember { mutableStateOf<TemplateItemRow?>(null) }
    var adding by remember { mutableStateOf(false) }
    var scheduling by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    suspend fun renumber(order: List<Long>) { order.forEachIndexed { i, id -> db.templates().setPosition(id, i) } }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { BackBar("Edit workout", onBack) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = name, onValueChange = { name = it; scope.launch { if (it.isNotBlank()) db.templates().rename(templateId, it.trim()) } },
                label = { HqText("Name", 13.sp, color = c.muted) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Section.entries.forEach { section ->
                val rows = items.filter { it.section == section.key }
                if (rows.isNotEmpty()) {
                    SectionLabel(section.title)
                    HqCard(Modifier.fillMaxWidth()) {
                        rows.forEach { r ->
                            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).tickable(role = Role.Button) { editing = r }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    HqText(r.exerciseName, 16.sp, FontWeight.Medium, maxLines = 2)
                                    HqText(editorDetail(r), 13.sp, color = c.muted)
                                }
                                if (r.supersetGroup != null) HqText("Superset", 12.sp, FontWeight.SemiBold, c.primary)
                                // GymMane: the set count changes right on the row, without opening the editor.
                                if (r.durationSec == null) RowSetStepper(r.sets) { n -> scope.launch { db.templates().setSets(r.id, n) } }
                            }
                        }
                    }
                }
            }
            message?.let { HqText(it, 13.sp, color = c.muted) }
            Spacer(Modifier.height(8.dp))
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HqPillButton("Add exercise", onClick = { adding = true }, modifier = Modifier.fillMaxWidth())
            HqPillButton("Put on the calendar", onClick = { scheduling = true }, modifier = Modifier.fillMaxWidth(), style = PillStyle.Outline)
        }
    }

    if (adding) {
        ExercisePickerSheet(db, onDismiss = { adding = false }, onPick = { e ->
            adding = false
            scope.launch {
                val last = db.templates().itemEntities(templateId)
                db.templates().insertItem(
                    TemplateItemEntity(
                        templateId = templateId, section = Section.WORKOUT.key, position = (last.maxOfOrNull { it.position } ?: -1) + 1,
                        exerciseId = e.id, sets = 3, repsMin = 8, repsMax = 12, durationSec = null, weightKg = null, restSec = 90, supersetGroup = null, note = "",
                    ),
                )
            }
        })
    }

    val r = editing
    if (r != null) {
        var sets by remember(r.id) { mutableStateOf(r.sets) }
        var repsMin by remember(r.id) { mutableStateOf(r.repsMin?.toString().orEmpty()) }
        var repsMax by remember(r.id) { mutableStateOf(r.repsMax?.toString().orEmpty()) }
        var weight by remember(r.id) { mutableStateOf(fmt(r.weightKg)) }
        var rest by remember(r.id) { mutableStateOf(r.restSec) }
        var seconds by remember(r.id) { mutableStateOf(r.durationSec ?: 0) }
        var note by remember(r.id) { mutableStateOf(r.note) }
        var section by remember(r.id) { mutableStateOf(Section.fromKey(r.section)) }
        ModalBottomSheet(onDismissRequest = { editing = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.card) {
            Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HqText(r.exerciseName, 18.sp, FontWeight.SemiBold, maxLines = 3)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Section.entries.forEach { s ->
                        HqPillButton(s.title, onClick = { section = s }, style = if (section == s) PillStyle.Filled else PillStyle.Outline, modifier = Modifier.weight(1f))
                    }
                }
                // GymMane's steppers: − value +, times in m:ss.
                EditStepper("Sets", if (sets == 1) "1 set" else "$sets sets", { sets = (sets - 1).coerceAtLeast(1) }) { sets = (sets + 1).coerceAtMost(20) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("Reps from", repsMin, Modifier.weight(1f)) { repsMin = it.filter(Char::isDigit) }
                    NumberField("Reps to", repsMax, Modifier.weight(1f)) { repsMax = it.filter(Char::isDigit) }
                }
                NumberField("Weight (kg)", weight) { weight = it }
                EditStepper("Rest", mss(rest), { rest = (rest - 15).coerceAtLeast(0) }) { rest = (rest + 15).coerceAtMost(600) }
                EditStepper("Timed", if (seconds == 0) "Off, uses reps" else mss(seconds), { seconds = (seconds - 5).coerceAtLeast(0) }) { seconds = (seconds + 5).coerceAtMost(3600) }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { HqText("Note", 13.sp, color = c.muted) }, modifier = Modifier.fillMaxWidth())
                HqPillButton("Save", modifier = Modifier.fillMaxWidth(), onClick = {
                    scope.launch {
                        db.templates().updateItem(
                            r.id, section.key, sets, repsMin.toIntOrNull(), repsMax.toIntOrNull(),
                            seconds.takeIf { it > 0 }, weight.toDoubleOrNull(), rest, note.trim(), r.supersetGroup,
                        )
                        editing = null
                    }
                })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HqPillButton("Move up", style = PillStyle.Outline, modifier = Modifier.weight(1f), onClick = {
                        scope.launch {
                            val order = db.templates().itemEntities(templateId).map { it.id }.toMutableList()
                            val i = order.indexOf(r.id)
                            if (i > 0) { order[i] = order[i - 1].also { order[i - 1] = order[i] }; renumber(order) }
                            editing = null
                        }
                    })
                    HqPillButton("Move down", style = PillStyle.Outline, modifier = Modifier.weight(1f), onClick = {
                        scope.launch {
                            val order = db.templates().itemEntities(templateId).map { it.id }.toMutableList()
                            val i = order.indexOf(r.id)
                            if (i in 0 until order.lastIndex) { order[i] = order[i + 1].also { order[i + 1] = order[i] }; renumber(order) }
                            editing = null
                        }
                    })
                }
                HqPillButton(if (r.supersetGroup != null) "Remove from superset" else "Superset with the one above", style = PillStyle.Outline, modifier = Modifier.fillMaxWidth(), onClick = {
                    scope.launch {
                        val all = db.templates().itemEntities(templateId)
                        val me = all.firstOrNull { it.id == r.id }
                        if (me != null) {
                            if (me.supersetGroup != null) {
                                db.templates().updateItem(me.id, me.section, me.sets, me.repsMin, me.repsMax, me.durationSec, me.weightKg, me.restSec, me.note, null)
                            } else {
                                val prev = all.getOrNull(all.indexOfFirst { it.id == me.id } - 1)
                                if (prev != null) {
                                    val g = prev.supersetGroup ?: ((all.mapNotNull { it.supersetGroup }.maxOrNull() ?: 0) + 1)
                                    if (prev.supersetGroup == null) db.templates().updateItem(prev.id, prev.section, prev.sets, prev.repsMin, prev.repsMax, prev.durationSec, prev.weightKg, prev.restSec, prev.note, g)
                                    db.templates().updateItem(me.id, me.section, me.sets, me.repsMin, me.repsMax, me.durationSec, me.weightKg, me.restSec, me.note, g)
                                }
                            }
                        }
                        editing = null
                    }
                })
                val undo = LocalUndo.current
                HqPillButton("Remove exercise", style = PillStyle.Danger, modifier = Modifier.fillMaxWidth(), onClick = {
                    scope.launch { db.templates().deleteItem(r.id); editing = null; undo.offer("${r.exerciseName.take(24)} removed") {
                        db.templates().insertItem(TemplateItemEntity(id = r.id, templateId = templateId, section = r.section, position = r.position, exerciseId = r.exerciseId,
                            sets = r.sets, repsMin = r.repsMin, repsMax = r.repsMax, durationSec = r.durationSec, weightKg = r.weightKg, restSec = r.restSec, supersetGroup = r.supersetGroup, note = r.note))
                    } }
                })
            }
        }
    }

    if (scheduling) {
        val today = remember { LocalDate.now() }
        ModalBottomSheet(onDismissRequest = { scheduling = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.card) {
            Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { SectionLabel("Add to the calendar on") }
                (0..13).map { today.plusDays(it.toLong()) }.forEach { d ->
                    ListRow(
                        icon = androidx.compose.material.icons.Icons.Rounded.CalendarMonth,
                        title = d.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK)),
                        onClick = {
                            scope.launch {
                                val t = db.templates().get(templateId) ?: return@launch
                                db.schedule().insertAll(listOf(ScheduledWorkoutEntity(programmeId = null, templateId = t.id, templateName = t.name, date = d.toString(), originalDate = d.toString())))
                                message = "Added to ${d.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK))}"
                                scheduling = false
                            }
                        },
                    )
                }
            }
        }
    }
}

/** Seconds as m:ss ("1:30", "0:45"). */
private fun mss(sec: Int): String = "%d:%02d".format(sec / 60, sec % 60)

/** − "3 sets" + on an Edit workout row (1 to 10 sets). */
@Composable
private fun RowSetStepper(sets: Int, onChange: (Int) -> Unit) {
    val c = HqTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(start = 8.dp)) {
        listOf(-1, 1).forEach { d ->
            if (d == 1) HqText(if (sets == 1) "1 set" else "$sets sets", 13.sp, FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.widthIn(min = 48.dp))
            val ok = if (d < 0) sets > 1 else sets < 10
            Box(
                Modifier.size(36.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c.track)
                    .tickable(role = androidx.compose.ui.semantics.Role.Button, enabled = ok, onClickLabel = if (d < 0) "One set fewer" else "One more set") { onChange(sets + d) },
                contentAlignment = Alignment.Center,
            ) { androidx.compose.material3.Icon(if (d < 0) Icons.Rounded.Remove else Icons.Rounded.Add, contentDescription = null, tint = if (ok) c.ink else c.muted, modifier = Modifier.size(18.dp)) }
        }
    }
}

/** Label on the left, then − value + (GymMane's set and rest steppers). */
@Composable
private fun EditStepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    val c = HqTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        HqText(label, 16.sp, modifier = Modifier.weight(1f))
        listOf(-1, 1).forEach { d ->
            if (d == 1) HqText(value, 16.sp, FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.widthIn(min = 96.dp))
            Box(
                Modifier.size(44.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).background(c.track)
                    .tickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = if (d < 0) "Less $label" else "More $label") { if (d < 0) onMinus() else onPlus() },
                contentAlignment = Alignment.Center,
            ) { androidx.compose.material3.Icon(if (d < 0) Icons.Rounded.Remove else Icons.Rounded.Add, contentDescription = null, tint = c.ink, modifier = Modifier.size(20.dp)) }
        }
    }
}

private fun editorDetail(r: TemplateItemRow): String {
    val bits = ArrayList<String>()
    val dur = r.durationSec
    if (dur != null) bits += mss(dur) else {
        val reps = when {
            r.repsMin != null && r.repsMax != null && r.repsMin != r.repsMax -> "${r.repsMin}-${r.repsMax}"
            r.repsMax != null -> "${r.repsMax}"
            else -> ""
        }
        // The set count has its own stepper on the row.
        if (reps.isNotEmpty()) bits += "$reps reps"
    }
    r.weightKg?.let { bits += "${fmt(it)} kg" }
    bits += "rest " + mss(r.restSec)
    return bits.joinToString(" · ")
}

/** A new exercise of your own, for the library and for workouts: a name, then the area and kit as chips, so it lands in the right group. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun NewExerciseScreen(db: HqFitDatabase, onBack: () -> Unit, editId: Long? = null) {
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf("") }
    var equipment by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    // Editing one of your own exercises (from its how-to sheet): the same form, filled in.
    var editing by remember { mutableStateOf<ExerciseEntity?>(null) }
    androidx.compose.runtime.LaunchedEffect(editId) {
        val e = editId?.let { db.exercises().findById(it) }?.takeIf { it.custom } ?: return@LaunchedEffect
        editing = e; name = e.name; muscle = e.muscle; equipment = e.equipment; notes = e.instructions
    }
    val kit = listOf("Body weight", "Dumbbell", "Barbell", "Cable", "Machine", "Kettlebell", "Band")
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BackBar(if (editId != null) "Edit exercise" else "New exercise", onBack, collapse = false)
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { HqText("Name", 13.sp, color = c.muted) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        uk.woozy.fit.designsystem.SectionLabel("Area")
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            uk.woozy.fit.data.Muscles.MAIN.forEach { k ->
                val label = uk.woozy.fit.data.Muscles.NAMES[k] ?: k
                ChoiceChip(label, muscle == k) { muscle = if (muscle == k) "" else k }
            }
        }
        uk.woozy.fit.designsystem.SectionLabel("Equipment")
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            kit.forEach { k -> ChoiceChip(k, equipment == k.lowercase()) { equipment = if (equipment == k.lowercase()) "" else k.lowercase() } }
        }
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { HqText("How to do it (optional)", 13.sp, color = c.muted) }, modifier = Modifier.fillMaxWidth())
        HqPillButton("Save exercise", enabled = name.isNotBlank() && (editId == null || editing != null), modifier = Modifier.fillMaxWidth(), onClick = {
            scope.launch {
                val e = editing
                if (e != null) {
                    db.exercises().update(e.copy(name = name.trim(), muscle = muscle, equipment = equipment, instructions = notes.trim()))
                    if (name.trim() != e.name) db.sessions().renameExercise(e.id, name.trim())
                }
                else db.exercises().insert(ExerciseEntity(name = name.trim(), muscle = muscle, equipment = equipment, instructions = notes.trim(), custom = true))
                onBack()
            }
        })
    }
}

@Composable
private fun ChoiceChip(label: String, on: Boolean, onClick: () -> Unit) {
    val c = HqTheme.colors
    Box(
        Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(if (on) c.primary else c.track)
            .tickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { HqText(label, 14.sp, FontWeight.Medium, if (on) c.onPrimary else c.ink) }
}

/** Create an empty workout and open it for editing. */
suspend fun createWorkout(db: HqFitDatabase, name: String): Long = db.templates().insert(WorkoutTemplateEntity(name = name))
