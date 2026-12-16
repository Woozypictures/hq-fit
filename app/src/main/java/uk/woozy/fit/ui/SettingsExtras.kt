package uk.woozy.fit.ui

import uk.woozy.fit.designsystem.tickable
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.data.share.HqSummary
import uk.woozy.fit.data.share.HqSummaryBuilder
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.SectionLabel
import uk.woozy.fit.designsystem.HqPillButton
import uk.woozy.fit.designsystem.PillStyle
import uk.woozy.fit.designsystem.SegmentedChoice
import uk.woozy.fit.model.NumberEntry

/** Name and height. The name greets you on Today; height gives BMI on the Progress screen's weight card. */
object ProfilePrefs {
    private fun p(c: Context) = c.getSharedPreferences("profile", Context.MODE_PRIVATE)
    fun name(c: Context): String = p(c).getString("name", null)?.takeIf { it.isNotBlank() } ?: "Mahesh"
    fun setName(c: Context, v: String) = p(c).edit().putString("name", v.trim()).apply()
    fun heightCm(c: Context): Double? = p(c).getFloat("height", 0f).toDouble().takeIf { it > 0 }
    fun setHeightCm(c: Context, v: Double?) = p(c).edit().putFloat("height", (v ?: 0.0).toFloat()).apply()
    // Sex, age and activity fill in the calculators in Tools.
    fun male(c: Context): Boolean = p(c).getBoolean("male", true)
    fun setMale(c: Context, v: Boolean) = p(c).edit().putBoolean("male", v).apply()
    fun age(c: Context): Int = p(c).getInt("age", 30)
    fun setAge(c: Context, v: Int) = p(c).edit().putInt("age", v).apply()
    fun activity(c: Context): Int = p(c).getInt("activity", 2)
    fun setActivity(c: Context, v: Int) = p(c).edit().putInt("activity", v).apply()
}

/** Activity levels, shared by Edit profile and the calorie calculator. */
val ACTIVITY = listOf("Sedentary", "Light", "Moderate", "Active")

@Composable
private fun SettingsPage(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { BackBar(title, onBack) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            content()
            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * Edit profile, laid out like GymMane: the blue banner with your picture over its foot (the camera badge changes
 * it), then name, sex, age, height and activity. These fill in the calculators in Tools.
 */
@Composable
fun ProfileSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val c = HqTheme.colors
    var name by remember { mutableStateOf(ProfilePrefs.name(context)) }
    var height by remember { mutableStateOf(ProfilePrefs.heightCm(context) ?: 175.0) }
    var male by remember { mutableStateOf(ProfilePrefs.male(context)) }
    var age by remember { mutableStateOf(ProfilePrefs.age(context)) }
    var activity by remember { mutableStateOf(ProfilePrefs.activity(context)) }
    var picTick by remember { mutableStateOf(0) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val pickPhoto = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()?.let { Avatar.pick(context, it) } ?: false
            }
            if (ok) picTick++
        }
    }
    @Composable fun Hair() = Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.hairline))
    @Composable fun Stepper(label: String, value: Double, step: Double, unit: String, min: Double, max: Double, set: (Double) -> Unit) {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            HqText(label, 16.sp, modifier = Modifier.weight(1f))
            listOf(-1, 1).forEach { dir ->
                if (dir == 1) HqText(NumberEntry.format(value) + unit, 17.sp, FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.width(96.dp))
                Box(
                    Modifier.size(44.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).background(c.track)
                        .tickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = if (dir < 0) "Less" else "More") { set((value + dir * step).coerceIn(min, max)) },
                    contentAlignment = Alignment.Center,
                ) { androidx.compose.material3.Icon(if (dir < 0) androidx.compose.material.icons.Icons.Rounded.Remove else androidx.compose.material.icons.Icons.Rounded.Add, contentDescription = null, tint = c.ink, modifier = Modifier.size(20.dp)) }
            }
        }
    }
    SettingsPage("Edit profile", onBack) {
        Box(Modifier.fillMaxWidth().height(200.dp)) {
            uk.woozy.fit.designsystem.GradientCard(Modifier.fillMaxWidth().height(150.dp)) {}
            Box(Modifier.align(Alignment.BottomStart).padding(start = 16.dp)) {
                Box(Modifier.size(100.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c.page), contentAlignment = Alignment.Center) {
                    androidx.compose.runtime.key(picTick) { AvatarCircle(name, 92.dp) }
                }
                Box(
                    Modifier.align(Alignment.BottomEnd).size(36.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c.card)
                        .tickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "Change picture") {
                            pickPhoto.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    contentAlignment = Alignment.Center,
                ) { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.PhotoCamera, contentDescription = "Change picture", tint = c.ink, modifier = Modifier.size(18.dp)) }
            }
        }
        HqCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                HqText("NAME", 11.sp, FontWeight.SemiBold, c.muted, letterSpacing = 1.5.sp, modifier = Modifier.padding(top = 10.dp))
                androidx.compose.foundation.text.BasicTextField(
                    value = name, onValueChange = { name = it; ProfilePrefs.setName(context, it) }, singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 17.sp, color = c.ink),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(c.primary),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
                )
                Hair()
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    HqText("Sex", 16.sp, modifier = Modifier.weight(1f))
                    uk.woozy.fit.designsystem.DragSegments(2, if (male) 0 else 1, { male = it == 0; ProfilePrefs.setMale(context, male) }, Modifier.width(160.dp), height = 42.dp, thumb = c.card, outlined = true) { i, on ->
                        HqText(if (i == 0) "Male" else "Female", 14.sp, if (on) FontWeight.SemiBold else FontWeight.Normal, if (on) c.ink else c.muted)
                    }
                }
                Hair()
                Stepper("Age", age.toDouble(), 1.0, "", 14.0, 99.0) { age = it.toInt(); ProfilePrefs.setAge(context, age) }
                Hair()
                Stepper("Height", height, 1.0, " cm", 120.0, 230.0) { height = it; ProfilePrefs.setHeightCm(context, it) }
            }
        }
        HqText("ACTIVITY", 11.sp, FontWeight.SemiBold, c.muted, letterSpacing = 1.5.sp, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ACTIVITY.forEachIndexed { i, o ->
                val on = i == activity
                Box(
                    Modifier.weight(1f).height(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if (on) c.primary else c.track)
                        .tickable(role = androidx.compose.ui.semantics.Role.RadioButton, onClickLabel = o) { activity = i; ProfilePrefs.setActivity(context, i) },
                    contentAlignment = Alignment.Center,
                ) { HqText(o, 13.sp, if (on) FontWeight.SemiBold else FontWeight.Normal, if (on) c.onPrimary else c.muted, maxLines = 1) }
            }
        }
        HqText("Your picture is shared with HQ, the desktop and your Notion DASHBOARD icon. Weight comes from your scale. These fill in the calculators in Tools.", 12.sp, color = c.muted, modifier = Modifier.padding(horizontal = 4.dp))
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun WorkoutSettingsScreen(db: HqFitDatabase, onBack: () -> Unit) {
    val context = LocalContext.current
    val c = HqTheme.colors
    var step by remember { mutableStateOf(WorkoutPrefs.weightStep(context)) }
    var auto by remember { mutableStateOf(WorkoutPrefs.autoRest(context)) }
    var stepKeys by remember { mutableStateOf(WorkoutPrefs.stepKeys(context)) }
    var countdown by remember { mutableStateOf(WorkoutPrefs.countdown(context)) }
    var changeRest by remember { mutableStateOf(WorkoutPrefs.changeRest(context)) }
    var askEffort by remember { mutableStateOf(WorkoutPrefs.askEffort(context)) }
    var bar by remember { mutableStateOf(WorkoutPrefs.barKg(context)) }
    var order by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.runtime.LaunchedEffect(db) { order = uk.woozy.fit.data.db.Rotation.on(db) }
    @Composable fun Group(label: String) = HqText(label.uppercase(), 12.sp, FontWeight.SemiBold, c.muted, letterSpacing = 1.sp, modifier = Modifier.padding(start = 4.dp, top = 8.dp))
    @Composable fun Toggle(title: String, sub: String, on: Boolean, set: (Boolean) -> Unit) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                HqText(title, 16.sp, FontWeight.Medium)
                HqText(sub, 12.sp, color = c.muted)
            }
            uk.woozy.fit.designsystem.HapticSwitch(checked = on, onCheckedChange = set)
        }
    }
    SettingsPage("Workout", onBack) {
        NotificationsOffRow()
        // GymMane-style split: what happens between sets, then what happens while you train.
        Group("Your plan")
        HqCard(Modifier.fillMaxWidth()) {
            Column {
                Toggle("Keep my order", "Today shows the next workout in your plan's order on any day you train. A missed one comes first and the rest move on.", order) { order = it; scope.launch { uk.woozy.fit.data.db.Rotation.set(db, it) } }
            }
        }
        Group("Rest")
        HqCard(Modifier.fillMaxWidth()) {
            Column {
                Toggle("Start rest timer after each set", "Uses the rest time in the workout, or the exercise's own. Off means ticking a set starts nothing.", auto) { auto = it; WorkoutPrefs.setAutoRest(context, it) }
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HqText("Rest before the next exercise", 16.sp, FontWeight.Medium)
                    HqText("After the last set of an exercise, rest at least this long. In a superset the rest comes after the round.", 12.sp, color = c.muted)
                    val opts = listOf(0, 90, 120, 150, 180)
                    SegmentedChoice(
                        opts.map { if (it == 0) "Same" else "${it / 60}:${"%02d".format(it % 60)}" }, opts.indexOf(changeRest).coerceAtLeast(0),
                        onSelect = { changeRest = opts[it]; WorkoutPrefs.setChangeRest(context, changeRest) },
                    )
                }
            }
        }
        HqText("Tap the rest time during a workout to change it on the dial. Each exercise can have its own rest in Settings for this exercise.", 12.sp, color = c.muted, modifier = Modifier.padding(horizontal = 4.dp))
        Group("While you train")
        HqCard(Modifier.fillMaxWidth()) {
            Column {
                Toggle("Countdown before starting", "3, 2, 1 before the first set of a workout. Tap it to start straight away.", countdown) { countdown = it; WorkoutPrefs.setCountdown(context, it) }
                Toggle("Ask how hard each set was", "After you tick a set, tap RPE 6 to 10 under it, or ignore it. The next tick clears the question.", askEffort) { askEffort = it; WorkoutPrefs.setAskEffort(context, it) }
                Toggle("Show - and + on the keypad", "Step the weight or reps up and down. Off keeps the keypad to numbers and Done.", stepKeys) { stepKeys = it; WorkoutPrefs.setStepKeys(context, it) }
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HqText("Weight step", 16.sp, FontWeight.Medium)
                    HqText("What - and + add, and the step for next targets unless an exercise has its own.", 12.sp, color = c.muted)
                    SegmentedChoice(
                        WorkoutPrefs.steps.map { NumberEntry.format(it) }, WorkoutPrefs.steps.indexOf(step).coerceAtLeast(0),
                        onSelect = { step = WorkoutPrefs.steps[it]; WorkoutPrefs.setWeightStep(context, step) },
                    )
                }
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HqText("Barbell weight", 16.sp, FontWeight.Medium)
                    HqText("For plates per side and the lightest warm-up set on barbell lifts.", 12.sp, color = c.muted)
                    val bars = listOf(10.0, 15.0, 20.0)
                    SegmentedChoice(
                        bars.map { "${NumberEntry.format(it)} kg" }, bars.indexOf(bar).coerceAtLeast(0),
                        onSelect = { bar = bars[it]; WorkoutPrefs.setBarKg(context, bar) },
                    )
                }
            }
        }
        Group("My equipment")
        HqCard(Modifier.fillMaxWidth()) {
            var kit by remember { mutableStateOf(WorkoutPrefs.myKit(context)) }
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HqText("What you can train with", 16.sp, FontWeight.Medium)
                HqText(if (kit.isEmpty()) "Everything. Pick what your gym has, and swaps needing other kit go last." else "Swaps needing other kit go last.", 12.sp, color = c.muted)
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WorkoutPrefs.KIT.forEach { k ->
                        val on = kit.isEmpty() || k in kit
                        androidx.compose.foundation.layout.Box(
                            Modifier.height(36.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp)).background(if (on) c.primary else c.track)
                                .tickable(role = androidx.compose.ui.semantics.Role.Checkbox, onClickLabel = k) {
                                    // Starting from "everything", the first tap turns that one off.
                                    val cur = if (kit.isEmpty()) WorkoutPrefs.KIT.toSet() else kit
                                    val next = if (k in cur) cur - k else cur + k
                                    kit = if (next.size == WorkoutPrefs.KIT.size || next.isEmpty()) emptySet() else next
                                    WorkoutPrefs.setMyKit(context, kit)
                                }
                                .semantics { this.selected = on }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) { HqText(k, 14.sp, FontWeight.Medium, if (on) c.onPrimary else c.ink) }
                    }
                }
            }
        }
        Group("Deload")
        HqCard(Modifier.fillMaxWidth()) {
            var every by remember { mutableStateOf(WorkoutPrefs.deloadEvery(context)) }
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HqText("Easy week every", 16.sp, FontWeight.Medium)
                val opts = listOf(0, 4, 6, 8)
                SegmentedChoice(listOf("Never", "4 weeks", "6 weeks", "8 weeks"), opts.indexOf(every).coerceAtLeast(0), onSelect = { every = opts[it]; WorkoutPrefs.setDeloadEvery(context, every) })
                val w = WorkoutPrefs.weeksToDeload(context)
                if (w != null) HqText(if (w == 0) "This week: half the sets, 10% less weight" else if (w == 1) "Next week" else "In $w weeks", 13.sp, color = c.muted)
            }
        }
        Group("Reminders")
        HqCard(Modifier.fillMaxWidth()) {
            var hour by remember { mutableStateOf(WorkoutPrefs.trainReminder(context)) }
            var photo by remember { mutableStateOf(WorkoutPrefs.photoReminderDays(context)) }
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HqText("Training days", 16.sp, FontWeight.Medium)
                val hours = listOf(-1, 7, 12, 17)
                SegmentedChoice(listOf("Off", "7:00", "12:00", "17:00"), hours.indexOf(hour).coerceAtLeast(0), onSelect = { hour = hours[it]; WorkoutPrefs.setTrainReminder(context, hour); uk.woozy.fit.TrainingReminders.schedule(context) })
                Spacer(Modifier.height(8.dp))
                HqText("Progress photo", 16.sp, FontWeight.Medium)
                val days = listOf(0, 14, 28)
                SegmentedChoice(listOf("Off", "Every 2 weeks", "Every 4 weeks"), days.indexOf(photo).coerceAtLeast(0), onSelect = { photo = days[it]; WorkoutPrefs.setPhotoReminderDays(context, photo); uk.woozy.fit.TrainingReminders.schedule(context) })
            }
        }
    }
}

/** What HQ will read from this app right now, so you can check the link without opening HQ. */
@Composable
fun HqConnectionScreen(db: HqFitDatabase, onBack: () -> Unit) {
    val c = HqTheme.colors
    val s by produceState<HqSummary?>(null) { value = HqSummaryBuilder.build(db, System.currentTimeMillis()) }
    SettingsPage("HQ connection", onBack) {
        HqText(
            "HQ reads a read-only summary from this app: content://uk.woozy.fit.summary/today. Only an app signed with the same key can read it, and HQ still has to be updated to use it. This is what it would see now.",
            14.sp, color = c.muted,
        )
        val x = s
        if (x == null) uk.woozy.fit.designsystem.SkeletonBlock(c.track, lines = 6) else HqCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                @Composable fun line(k: String, v: String) = Row { HqText(k, 14.sp, color = c.muted, modifier = Modifier.weight(1f)); HqText(v, 14.sp, FontWeight.Medium) }
                line("Date", x.date)
                line("Energy", "${NumberEntry.format(x.kcal)} / ${x.kcalTarget?.let { NumberEntry.format(it) } ?: "-"} kcal")
                line("Protein", "${NumberEntry.format(x.proteinG)} / ${x.proteinTarget?.let { NumberEntry.format(it) } ?: "-"} g")
                line("Net carbs", "${NumberEntry.format(x.netCarbsG)} / ${x.netCarbsTarget?.let { NumberEntry.format(it) } ?: "-"} g")
                line("Fat", "${NumberEntry.format(x.fatG)} / ${x.fatTarget?.let { NumberEntry.format(it) } ?: "-"} g")
                line("Water", "${x.waterMl} ml")
                line("Weight", x.weightKg?.let { "${NumberEntry.format(it)} kg" } ?: "-")
                line("Workout today", (x.workoutToday ?: "None") + if (x.workoutTodayDone) " (done)" else "")
                line("This week", "${x.workoutsDoneThisWeek} of ${x.workoutsPlannedThisWeek} workouts")
                line("Check-in ${x.checkInDate}", listOf("mood" to x.checkInMood, "metrics" to x.checkInMetrics, "photo" to x.checkInPhoto).joinToString(", ") { (n, v) -> n + if (v) " yes" else " no" })
            }
        }
    }
}
