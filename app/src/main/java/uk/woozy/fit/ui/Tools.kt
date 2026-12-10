package uk.woozy.fit.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.designsystem.DragSegments
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.RollingNumber
import uk.woozy.fit.designsystem.crispTick
import uk.woozy.fit.designsystem.formatOne
import uk.woozy.fit.designsystem.formatWhole
import uk.woozy.fit.designsystem.tickable
import kotlin.math.log10
import kotlin.math.round

private data class Tool(val id: String, val name: String, val title: String, val icon: ImageVector)

private val TOOLS = listOf(
    Tool("rm", "1RM", "1RM calculator", Icons.Rounded.TrendingUp),
    Tool("rpe", "RPE load", "Load by RPE", Icons.Rounded.Speed),
    Tool("warmup", "Warm-up", "Warm-up sets", Icons.Rounded.LocalFireDepartment),
    Tool("plate", "Plates", "Plate calculator", Icons.Rounded.FitnessCenter),
    Tool("dots", "DOTS", "Strength level (DOTS)", Icons.Rounded.EmojiEvents),
    Tool("wilks", "Wilks", "Wilks score", Icons.Rounded.Balance),
    Tool("cal", "Calories", "Calories and macros", Icons.Rounded.Calculate),
    Tool("protein", "Protein", "Daily protein", Icons.Rounded.SetMeal),
    Tool("water", "Water", "Daily water", Icons.Rounded.LocalDrink),
    Tool("bmi", "BMI", "BMI", Icons.Rounded.MonitorWeight),
    Tool("bf", "Body fat", "Body fat", Icons.Rounded.Percent),
    Tool("ffmi", "FFMI", "Fat-free mass index", Icons.Rounded.Straighten),
)

/**
 * The calculators, as in GymMane: a grid of tiles, and each one opens a page with the result on top and the inputs as
 * - and + rows under it (hold to keep stepping). Your sex, age, height, activity and latest weight fill in from your
 * profile and scale. This is the only place these calculators live.
 */
@Composable
fun ToolsScreen(db: HqFitDatabase, onBack: () -> Unit) {
    val c = HqTheme.colors
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    androidx.activity.compose.BackHandler(open != null) { open = null }
    val context = LocalContext.current
    val bodyKg by produceState<Double?>(null, db) { value = db.weights().latest()?.kg }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val t = TOOLS.firstOrNull { it.id == open }
        BackBar(t?.title ?: "Tools", { if (open != null) open = null else onBack() })
        AnimatedContent(
            open,
            transitionSpec = {
                val into = targetState != null
                (slideInHorizontally(spring(dampingRatio = 0.86f, stiffness = 420f)) { w -> if (into) w / 5 else -w / 5 } + fadeIn())
                    .togetherWith(fadeOut(tween(120)))
            },
            label = "tool",
        ) { id ->
            if (id == null) Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TOOLS.chunked(3).forEachIndexed { r, row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEachIndexed { k, tool ->
                            HqCard(Modifier.weight(1f).riseIn("tool:${tool.id}", r * 3 + k), onClick = { open = tool.id }) {
                                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Box(Modifier.size(38.dp).clip(CircleShape).background(c.primary.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                                        Icon(tool.icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(20.dp))
                                    }
                                    HqText(tool.name, 15.sp, FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else ToolBody(
                id,
                kg0 = bodyKg ?: 75.0,
                cm0 = ProfilePrefs.heightCm(context) ?: 175.0,
                male0 = ProfilePrefs.male(context),
                age0 = ProfilePrefs.age(context),
                activity0 = ProfilePrefs.activity(context),
            )
        }
    }
}

// ---------------------------------------------------------------- building blocks

/** The result card: a small RESULT label, the figure big, and what it means under it. */
@Composable
private fun ResultCard(big: String, small: String) {
    val c = HqTheme.colors
    HqCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(vertical = 22.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            HqText("RESULT", 11.sp, FontWeight.SemiBold, c.muted, letterSpacing = 0.16.em)
            RollingNumber(big, 40.sp, FontWeight.ExtraBold)
            HqText(small, 14.sp, color = c.muted, textAlign = TextAlign.Center)
        }
    }
}

/** A card of rows with hairlines between them. */
@Composable
private fun Rows(content: @Composable () -> Unit) {
    HqCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) { content() } }
}

@Composable
private fun ToolHairline() {
    Box(Modifier.fillMaxWidth().height(0.5.dp).background(HqTheme.colors.hairline))
}

@Composable
private fun ToolLabel(text: String) {
    HqText(text.uppercase(), 11.sp, FontWeight.SemiBold, HqTheme.colors.muted, letterSpacing = 0.14.em, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
}

@Composable
private fun Note(text: String) {
    HqText(text, 13.sp, color = HqTheme.colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
}

/** A label with - value +. Holding a button keeps stepping, faster after a moment. */
@Composable
private fun StepRow(label: String, value: Double, step: Double, unit: String, min: Double, max: Double, decimals: Boolean = false, onChange: (Double) -> Unit) {
    val c = HqTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        HqText(label, 16.sp, modifier = Modifier.weight(1f), maxLines = 1)
        StepButton(Icons.Rounded.Remove, "Less $label", value > min) { onChange((value - step).coerceIn(min, max)) }
        HqText(
            (if (decimals) formatOne(value) else formatWhole(value)) + unit, 17.sp, FontWeight.Bold,
            textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.widthIn(min = 96.dp).padding(horizontal = 6.dp),
        )
        StepButton(Icons.Rounded.Add, "More $label", value < max) { onChange((value + step).coerceIn(min, max)) }
    }
}

@Composable
private fun StepButton(icon: ImageVector, label: String, enabled: Boolean, onStep: () -> Unit) {
    val c = HqTheme.colors
    val view = LocalView.current
    val step by rememberUpdatedState(onStep)
    val on by rememberUpdatedState(enabled)
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(c.track)
            .pointerInput(Unit) {
                coroutineScope {
                    val jobs = this
                    awaitEachGesture {
                        awaitFirstDown()
                        if (on) { step(); crispTick(view) }
                        // Held: repeat, quicker the longer it is held, until the finger lifts.
                        val repeat = jobs.launch {
                            delay(420)
                            var gap = 120L
                            while (true) { if (on) { step(); crispTick(view) }; delay(gap); gap = (gap - 10).coerceAtLeast(45) }
                        }
                        waitForUpOrCancellation()
                        repeat.cancel()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = label, tint = if (enabled) c.ink else c.muted, modifier = Modifier.size(20.dp)) }
}

/** A label with a sliding two- or three-way choice on the right. */
@Composable
private fun ChoiceRow(label: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = HqTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        HqText(label, 16.sp, modifier = Modifier.weight(1f))
        DragSegments(options.size, selected, onSelect, Modifier.width((options.size * 74).dp), height = 42.dp, thumb = c.card, outlined = true) { i, on ->
            HqText(options[i], 14.sp, if (on) FontWeight.SemiBold else FontWeight.Normal, if (on) c.ink else c.muted, maxLines = 1)
        }
    }
}

/** A row of chips, one picked (activity level, bar weight). */
@Composable
private fun Chips(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = HqTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, o ->
            val on = i == selected
            Box(
                Modifier.weight(1f).height(40.dp).clip(CircleShape).background(if (on) c.primary else c.track)
                    .tickable(role = androidx.compose.ui.semantics.Role.RadioButton, onClickLabel = o) { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { HqText(o, 13.sp, if (on) FontWeight.SemiBold else FontWeight.Normal, if (on) c.onPrimary else c.muted, maxLines = 1) }
        }
    }
}

@Composable
private fun ValueRow(left: String, right: String, leftSmall: String? = null) {
    val c = HqTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            HqText(left, 15.sp, color = c.muted)
            if (leftSmall != null) HqText(leftSmall, 12.sp, color = c.muted)
        }
        HqText(right, 16.sp, FontWeight.Bold)
    }
}

private fun to2p5(kg: Double) = round(kg / 2.5) * 2.5

/** Plates for one side of the bar, heaviest first, and what could not be made up. */
private fun platesFor(total: Double, bar: Double): Pair<List<Pair<Double, Int>>, Double> {
    var side = ((total - bar) / 2).coerceAtLeast(0.0)
    val out = ArrayList<Pair<Double, Int>>()
    listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25).forEach { p ->
        var n = 0
        while (side >= p - 1e-6) { n++; side -= p }
        if (n > 0) out += p to n
    }
    return out to side
}

private fun level(score: Double) = when {
    score < 200 -> "Beginner"
    score < 300 -> "Novice"
    score < 400 -> "Intermediate"
    score < 500 -> "Advanced"
    else -> "Elite"
}

private fun poly(x: Double, k: DoubleArray): Double = k.foldIndexed(0.0) { i, acc, a -> acc + a * Math.pow(x, i.toDouble()) }

// ---------------------------------------------------------------- the calculators

/**
 * Each calculator. Formulas: Epley 1RM; reps in reserve for RPE; Mifflin-St Jeor; US Navy body fat; FFMI with the
 * height adjustment; DOTS and Wilks (2010) coefficients.
 */
@Composable
private fun ToolBody(id: String, kg0: Double, cm0: Double, male0: Boolean, age0: Int, activity0: Int) {
    var kg by rememberSaveable(id) { mutableDoubleStateOf(round(kg0)) }
    var cm by rememberSaveable(id) { mutableDoubleStateOf(round(cm0)) }
    var male by rememberSaveable(id) { mutableStateOf(male0) }
    var age by rememberSaveable(id) { mutableIntStateOf(age0) }
    var a by rememberSaveable(id) { mutableDoubleStateOf(100.0) }
    var r by rememberSaveable(id) { mutableIntStateOf(5) }
    var p by rememberSaveable(id) { mutableIntStateOf(75) }
    var pick by rememberSaveable(id) { mutableIntStateOf(activity0) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (id) {
            "rm" -> {
                val one = a * (1 + r / 30.0)
                ResultCard("${formatOne(one)} kg", "Estimated one-rep max (Epley)")
                Rows {
                    StepRow("Weight lifted", a, 2.5, " kg", 0.0, 500.0, decimals = true) { a = it }; ToolHairline()
                    StepRow("Reps", r.toDouble(), 1.0, "", 1.0, 20.0) { r = it.toInt() }; ToolHairline()
                    StepRow("Percentage", p.toDouble(), 5.0, "%", 30.0, 100.0) { p = it.toInt() }
                }
                val at = to2p5(one * p / 100)
                val (plates, _) = platesFor(at, 20.0)
                Rows { ValueRow("$p% of your max", "${formatOne(at)} kg", plates.joinToString(" · ") { formatOne(it.first) + if (it.second > 1) " x${it.second}" else "" }.ifEmpty { null }) }
            }
            "rpe" -> {
                var rpe by rememberSaveable(id) { mutableIntStateOf(8) }
                var r2 by rememberSaveable(id) { mutableIntStateOf(3) }
                var rpe2 by rememberSaveable(id) { mutableIntStateOf(9) }
                // Reps plus reps left in reserve (10 - RPE) as an Epley rep max.
                val e1 = a * (1 + (r + 10 - rpe) / 30.0)
                val target = to2p5(e1 / (1 + (r2 + 10 - rpe2) / 30.0))
                ResultCard("${formatOne(target)} kg", "For $r2 reps at RPE $rpe2")
                ToolLabel("A set you just did")
                Rows {
                    StepRow("Weight lifted", a, 2.5, " kg", 0.0, 500.0, decimals = true) { a = it }; ToolHairline()
                    StepRow("Reps", r.toDouble(), 1.0, "", 1.0, 12.0) { r = it.toInt() }; ToolHairline()
                    StepRow("Effort (RPE)", rpe.toDouble(), 1.0, "", 6.0, 10.0) { rpe = it.toInt() }
                }
                ToolLabel("What you want to do")
                Rows {
                    StepRow("Reps", r2.toDouble(), 1.0, "", 1.0, 12.0) { r2 = it.toInt() }; ToolHairline()
                    StepRow("Effort (RPE)", rpe2.toDouble(), 1.0, "", 6.0, 10.0) { rpe2 = it.toInt() }
                }
                Note("Estimated max ${formatOne(e1)} kg. RPE 10 means no more reps were left; 8 means two were.")
            }
            "warmup" -> {
                ResultCard("${formatOne(a)} kg", "Working weight")
                Rows { StepRow("Working weight", a, 2.5, " kg", 20.0, 500.0, decimals = true) { a = it } }
                Rows {
                    val steps = listOf(0.4 to 10, 0.6 to 5, 0.8 to 3, 0.9 to 1)
                    steps.forEachIndexed { i, (pc, reps) ->
                        if (i > 0) ToolHairline()
                        ValueRow("${(pc * 100).toInt()}% · $reps ${if (reps == 1) "rep" else "reps"}", "${formatOne(maxOf(20.0, to2p5(a * pc)))} kg")
                    }
                }
            }
            "plate" -> {
                val bars = listOf(20.0, 15.0, 10.0)
                var bar by rememberSaveable(id) { mutableDoubleStateOf(20.0) }
                var custom by rememberSaveable(id) { mutableStateOf(false) }
                val (plates, short) = platesFor(a, bar)
                ResultCard("${formatOne(a - short * 2)} kg", if (short > 0.01) "${formatOne(short * 2)} kg short of ${formatOne(a)} kg" else "On the bar")
                Rows { StepRow("Target weight", a, 2.5, " kg", 0.0, 500.0, decimals = true) { a = it } }
                ToolLabel("Bar weight")
                Chips(bars.map { "${formatWhole(it)} kg" } + "Custom", if (custom) 3 else bars.indexOf(bar).coerceAtLeast(0)) { i -> if (i == 3) custom = true else { custom = false; bar = bars[i] } }
                if (custom) Rows { StepRow("Bar", bar, 0.5, " kg", 0.0, 30.0, decimals = true) { bar = it } }
                ToolLabel("Each side")
                Rows {
                    if (plates.isEmpty()) ValueRow("Just the bar", "")
                    plates.forEachIndexed { i, (w, n) -> if (i > 0) ToolHairline(); ValueRow("${formatOne(w)} kg", "x $n") }
                }
            }
            "dots", "wilks" -> {
                var sq by rememberSaveable(id) { mutableDoubleStateOf(140.0) }
                var be by rememberSaveable(id) { mutableDoubleStateOf(100.0) }
                var de by rememberSaveable(id) { mutableDoubleStateOf(180.0) }
                val total = sq + be + de
                val score = if (id == "dots") {
                    val k = if (male) doubleArrayOf(-307.75076, 24.0900756, -0.1918759221, 0.0007391293, -0.000001093)
                    else doubleArrayOf(-57.96288, 13.6175032, -0.1126655495, 0.0005158568, -0.0000010706)
                    total * 500 / poly(kg, k)
                } else {
                    val k = if (male) doubleArrayOf(-216.0475144, 16.2606339, -0.002388645, -0.00113732, 7.01863e-06, -1.291e-08)
                    else doubleArrayOf(594.31747775582, -27.23842536447, 0.82112226871, -0.00930733913, 4.731582e-05, -9.054e-08)
                    total * 500 / poly(kg, k)
                }
                ResultCard(formatOne(score), level(score))
                Rows {
                    ChoiceRow("Sex", listOf("Male", "Female"), if (male) 0 else 1) { male = it == 0 }; ToolHairline()
                    StepRow("Body weight", kg, 0.5, " kg", 40.0, 200.0, decimals = true) { kg = it }
                }
                ToolLabel("Your best lifts")
                Rows {
                    StepRow("Squat", sq, 2.5, " kg", 0.0, 500.0, decimals = true) { sq = it }; ToolHairline()
                    StepRow("Bench press", be, 2.5, " kg", 0.0, 400.0, decimals = true) { be = it }; ToolHairline()
                    StepRow("Deadlift", de, 2.5, " kg", 0.0, 500.0, decimals = true) { de = it }
                }
                Note(
                    "Total ${formatOne(total)} kg. " + if (id == "dots") "Compares strength across body weights. Use your best single, or your estimated max."
                    else "The classic powerlifting formula. DOTS replaced it in 2020, but many meets still use it.",
                )
            }
            "cal" -> {
                val levels = listOf(1.2, 1.375, 1.55, 1.725)
                val bmr = 10 * kg + 6.25 * cm - 5 * age + if (male) 5 else -161
                val tdee = bmr * levels[pick.coerceIn(0, 3)]
                ResultCard("${formatWhole(tdee)} kcal", "To hold your weight")
                Rows {
                    ChoiceRow("Sex", listOf("Male", "Female"), if (male) 0 else 1) { male = it == 0 }; ToolHairline()
                    StepRow("Age", age.toDouble(), 1.0, "", 14.0, 99.0) { age = it.toInt() }; ToolHairline()
                    StepRow("Height", cm, 1.0, " cm", 120.0, 230.0) { cm = it }; ToolHairline()
                    StepRow("Weight", kg, 0.5, " kg", 35.0, 250.0, decimals = true) { kg = it }
                }
                ToolLabel("Activity")
                Chips(ACTIVITY, pick.coerceIn(0, 3)) { pick = it }
                // Protein at 2 g per kg, fat at a quarter of the energy, carbs make up the rest.
                val protein = kg * 2.0
                val fat = tdee * 0.25 / 9
                val carbs = ((tdee - protein * 4 - fat * 9) / 4).coerceAtLeast(0.0)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("Protein" to protein, "Carbs" to carbs, "Fat" to fat).forEach { (n, g) ->
                        HqCard(Modifier.weight(1f)) {
                            Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                HqText(n.uppercase(), 11.sp, FontWeight.SemiBold, HqTheme.colors.muted, letterSpacing = 0.12.em)
                                HqText("${formatWhole(g)} g", 18.sp, FontWeight.Bold)
                            }
                        }
                    }
                }
                Rows {
                    ValueRow("Lose about 0.5 kg a week", "${formatWhole(tdee - 500)} kcal"); ToolHairline()
                    ValueRow("Gain about 0.25 kg a week", "${formatWhole(tdee + 250)} kcal")
                }
            }
            "protein" -> {
                var goal by rememberSaveable(id) { mutableIntStateOf(1) }
                val (lo, hi) = listOf(1.8 to 2.4, 1.4 to 1.8, 1.6 to 2.2)[goal]
                ResultCard("${formatWhole(kg * lo)}-${formatWhole(kg * hi)} g", "A day, spread over your meals")
                Rows {
                    ChoiceRow("Goal", listOf("Lose", "Hold", "Gain"), goal) { goal = it }; ToolHairline()
                    StepRow("Weight", kg, 0.5, " kg", 35.0, 250.0, decimals = true) { kg = it }
                }
                Note("The range most studies agree on for people who train, higher when losing weight to keep muscle.")
            }
            "water" -> {
                var mins by rememberSaveable(id) { mutableIntStateOf(60) }
                ResultCard("${formatOne((kg * 35 + mins * 12) / 1000)} L", "A day, food included")
                Rows {
                    StepRow("Weight", kg, 0.5, " kg", 35.0, 250.0, decimals = true) { kg = it }; ToolHairline()
                    StepRow("Training a day", mins.toDouble(), 15.0, " min", 0.0, 300.0) { mins = it.toInt() }
                }
                Note("About 35 ml per kilo of body weight, plus some for each minute you train. More on hot days.")
            }
            "bmi" -> {
                val m = cm / 100
                val bmi = kg / (m * m)
                ResultCard(formatOne(bmi), when { bmi < 18.5 -> "Underweight"; bmi < 25 -> "Healthy"; bmi < 30 -> "Overweight"; else -> "Obese" })
                Rows {
                    StepRow("Height", cm, 1.0, " cm", 120.0, 230.0) { cm = it }; ToolHairline()
                    StepRow("Weight", kg, 0.5, " kg", 35.0, 250.0, decimals = true) { kg = it }
                }
                Note("BMI does not know muscle from fat, so it reads high for people who lift. FFMI is the fairer number.")
            }
            "bf" -> {
                var neck by rememberSaveable(id) { mutableDoubleStateOf(38.0) }
                var waist by rememberSaveable(id) { mutableDoubleStateOf(84.0) }
                var hip by rememberSaveable(id) { mutableDoubleStateOf(95.0) }
                val bf = if (male) 495 / (1.0324 - 0.19077 * log10((waist - neck).coerceAtLeast(1.0)) + 0.15456 * log10(cm)) - 450
                else 495 / (1.29579 - 0.35004 * log10((waist + hip - neck).coerceAtLeast(1.0)) + 0.22100 * log10(cm)) - 450
                ResultCard("${formatOne(bf.coerceIn(2.0, 60.0))}%", "US Navy tape estimate")
                Rows {
                    ChoiceRow("Sex", listOf("Male", "Female"), if (male) 0 else 1) { male = it == 0 }; ToolHairline()
                    StepRow("Height", cm, 1.0, " cm", 120.0, 230.0) { cm = it }; ToolHairline()
                    StepRow("Neck", neck, 0.5, " cm", 20.0, 70.0, decimals = true) { neck = it }; ToolHairline()
                    StepRow("Waist", waist, 0.5, " cm", 50.0, 180.0, decimals = true) { waist = it }
                    if (!male) { ToolHairline(); StepRow("Hips", hip, 0.5, " cm", 60.0, 180.0, decimals = true) { hip = it } }
                }
                Note("Measure the waist at the navel and the neck just below the Adam's apple, relaxed.")
            }
            "ffmi" -> {
                var bf by rememberSaveable(id) { mutableDoubleStateOf(15.0) }
                val m = cm / 100
                val lean = kg * (1 - bf / 100)
                val ffmi = lean / (m * m) + 6.1 * (1.8 - m)
                val bands = if (male) listOf(18.0, 20.0, 22.0, 23.0, 26.0) else listOf(15.0, 17.0, 19.0, 21.0, 23.0)
                val words = listOf("Below average", "Average", "Above average", "Excellent", "Superior", "Rarely reached without help")
                ResultCard(formatOne(ffmi), words[bands.count { ffmi >= it }])
                Rows {
                    ChoiceRow("Sex", listOf("Male", "Female"), if (male) 0 else 1) { male = it == 0 }; ToolHairline()
                    StepRow("Height", cm, 1.0, " cm", 120.0, 230.0) { cm = it }; ToolHairline()
                    StepRow("Weight", kg, 0.5, " kg", 35.0, 250.0, decimals = true) { kg = it }; ToolHairline()
                    StepRow("Body fat", bf, 0.5, "%", 3.0, 50.0, decimals = true) { bf = it }
                }
                Note("Lean mass ${formatOne(lean)} kg. Like BMI, but it counts only lean mass, adjusted for height.")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
