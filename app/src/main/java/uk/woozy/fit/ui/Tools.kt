package uk.woozy.fit.ui

import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.SegmentedChoice
import uk.woozy.fit.designsystem.formatOne
import uk.woozy.fit.designsystem.formatWhole

private data class Tool(val id: String, val name: String, val icon: ImageVector)

private val TOOLS = listOf(
    Tool("rm", "1RM", Icons.Rounded.TrendingUp),
    Tool("rpe", "RPE load", Icons.Rounded.Speed),
    Tool("warmup", "Warm-up", Icons.Rounded.LocalFireDepartment),
    Tool("plate", "Plates", Icons.Rounded.FitnessCenter),
    Tool("cal", "Calories", Icons.Rounded.Calculate),
    Tool("protein", "Protein", Icons.Rounded.SetMeal),
    Tool("water", "Water", Icons.Rounded.LocalDrink),
    Tool("bmi", "BMI", Icons.Rounded.MonitorWeight),
    Tool("bf", "Body fat", Icons.Rounded.Percent),
)

/** GymMane's calculators: a grid of tiles, each opening its calculator. Your weight and height fill in by themselves. */
@Composable
fun ToolsScreen(db: HqFitDatabase, onBack: () -> Unit) {
    val c = HqTheme.colors
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    androidx.activity.compose.BackHandler(open != null) { open = null }
    val context = LocalContext.current
    val bodyKg by produceState<Double?>(null, db) { value = db.weights().latest()?.kg }
    val heightCm = ProfilePrefs.heightCm(context)
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val t = TOOLS.firstOrNull { it.id == open }
        BackBar(t?.name ?: "Tools", { if (open != null) open = null else onBack() })
        androidx.compose.animation.AnimatedContent(
            open,
            transitionSpec = {
                val into = targetState != null
                (androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.spring(dampingRatio = 0.86f, stiffness = 420f)) { w -> if (into) w / 5 else -w / 5 } + androidx.compose.animation.fadeIn())
                    .togetherWith(androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)))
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
            } else ToolBody(id, bodyKg, heightCm)
        }
    }
}

@Composable
private fun Num(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = HqTheme.colors
    OutlinedTextField(
        value, { v -> onChange(v.filter { it.isDigit() || it == '.' }) }, label = { HqText(label, 13.sp, color = c.muted) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = modifier,
    )
}

@Composable
private fun Result(big: String, small: String) {
    val c = HqTheme.colors
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.primary.copy(alpha = 0.10f)).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        uk.woozy.fit.designsystem.RollingNumber(big, 34.sp, FontWeight.Bold, c.primary)
        HqText(small, 14.sp, color = c.muted)
    }
}

@Composable
private fun Rows(rows: List<Pair<String, String>>) {
    val c = HqTheme.colors
    HqCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            rows.forEach { (a, b) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    HqText(a, 15.sp, modifier = Modifier.weight(1f)); HqText(b, 15.sp, FontWeight.SemiBold, c.ink)
                }
            }
        }
    }
}

private fun d(s: String) = s.toDoubleOrNull()

/** Each calculator. Formulas: Epley 1RM; RTS RPE table; Mifflin-St Jeor; US Navy body fat. */
@Composable
private fun ToolBody(id: String, bodyKg: Double?, heightCm: Double?) {
    val c = HqTheme.colors
    var a by rememberSaveable(id) { mutableStateOf("") }
    var b by rememberSaveable(id) { mutableStateOf("") }
    var e by rememberSaveable(id) { mutableStateOf("") }
    var kg by rememberSaveable(id) { mutableStateOf(bodyKg?.let { formatOne(it) } ?: "") }
    var cm by rememberSaveable(id) { mutableStateOf(heightCm?.let { formatWhole(it) } ?: "") }
    var pick by rememberSaveable(id) { mutableStateOf(1) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (id) {
            "rm" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Num("Weight (kg)", a, { a = it }, Modifier.weight(1f)); Num("Reps", b, { b = it }, Modifier.weight(1f)) }
                val w = d(a); val r = d(b)
                if (w != null && r != null && r in 1.0..20.0) {
                    val one = w * (1 + r / 30.0)
                    Result(formatWhole(one), "kg estimated max")
                    Rows(listOf(2, 3, 5, 8, 10, 12).map { n -> "$n reps" to "${formatWhole(one / (1 + n / 30.0))} kg" })
                }
            }
            "rpe" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Num("Max (kg)", a, { a = it }, Modifier.weight(1f)); Num("Reps", b, { b = it }, Modifier.weight(1f)) }
                val rpes = listOf(6.0, 7.0, 8.0, 9.0, 10.0)
                SegmentedChoice(rpes.map { "RPE ${it.toInt()}" }, pick.coerceIn(0, 4), onSelect = { pick = it })
                val m = d(a); val r = d(b)?.toInt()
                if (m != null && r != null && r in 1..12) {
                    // Percent of max for reps done with (10 - RPE) left in the tank: reps + reserve as an Epley rep max.
                    val reserve = 10 - rpes[pick.coerceIn(0, 4)]
                    val pct = 1 / (1 + (r + reserve) / 30.0)
                    Result(formatWhole(m * pct), "kg for $r reps at RPE ${rpes[pick.coerceIn(0, 4)].toInt()}")
                }
            }
            "warmup" -> {
                Num("Working weight (kg)", a, { a = it }, Modifier.fillMaxWidth())
                val w = d(a)
                if (w != null && w > 0) Rows(listOf(0.0 to 10, 0.4 to 8, 0.6 to 5, 0.8 to 3, 0.9 to 1).map { (p, r) ->
                    val kgx = if (p == 0.0) minOf(20.0, w) else kotlin.math.round(w * p / 2.5) * 2.5
                    "${if (p == 0.0) "Empty bar" else "${(p * 100).toInt()}%"} x $r" to "${formatOne(kgx)} kg"
                })
            }
            "plate" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Num("Total (kg)", a, { a = it }, Modifier.weight(1f)); Num("Bar (kg)", b.ifEmpty { "20" }, { b = it }, Modifier.weight(1f)) }
                val total = d(a); val bar = d(b.ifEmpty { "20" }) ?: 20.0
                if (total != null && total >= bar) {
                    var side = (total - bar) / 2
                    val used = ArrayList<Double>()
                    listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25).forEach { p -> while (side >= p - 1e-6) { used += p; side -= p } }
                    Result(if (used.isEmpty()) "Bar only" else used.joinToString(" + ") { formatOne(it) }, "per side" + if (side > 0.01) ", ${formatOne(side)} kg short" else "")
                }
            }
            "cal" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Num("Weight (kg)", kg, { kg = it }, Modifier.weight(1f)); Num("Height (cm)", cm, { cm = it }, Modifier.weight(1f)); Num("Age", e, { e = it }, Modifier.weight(1f)) }
                val levels = listOf(1.2 to "Desk", 1.375 to "Light", 1.55 to "Active", 1.725 to "Very")
                SegmentedChoice(levels.map { it.second }, pick.coerceIn(0, 3), onSelect = { pick = it })
                val w = d(kg); val h = d(cm); val age = d(e)
                if (w != null && h != null && age != null) {
                    val bmr = 10 * w + 6.25 * h - 5 * age + 5
                    val tdee = bmr * levels[pick.coerceIn(0, 3)].first
                    Result(formatWhole(tdee), "kcal a day to hold your weight")
                    Rows(listOf("Lose 0.5 kg a week" to "${formatWhole(tdee - 500)} kcal", "Gain 0.25 kg a week" to "${formatWhole(tdee + 250)} kcal", "Resting" to "${formatWhole(bmr)} kcal"))
                }
            }
            "protein" -> {
                Num("Weight (kg)", kg, { kg = it }, Modifier.fillMaxWidth())
                d(kg)?.let { w -> Result("${formatWhole(w * 1.6)}-${formatWhole(w * 2.2)}", "g of protein a day (1.6 to 2.2 g per kg)") }
            }
            "water" -> {
                Num("Weight (kg)", kg, { kg = it }, Modifier.fillMaxWidth())
                d(kg)?.let { w -> Result(formatOne(w * 0.035), "litres a day, plus about 0.5 L per hour of training") }
            }
            "bmi" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Num("Weight (kg)", kg, { kg = it }, Modifier.weight(1f)); Num("Height (cm)", cm, { cm = it }, Modifier.weight(1f)) }
                val w = d(kg); val h = d(cm)?.div(100)
                if (w != null && h != null && h > 0) {
                    val bmi = w / (h * h)
                    Result(formatOne(bmi), when { bmi < 18.5 -> "Underweight"; bmi < 25 -> "Healthy"; bmi < 30 -> "Overweight"; else -> "Obese" })
                }
            }
            "bf" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Num("Height (cm)", cm, { cm = it }, Modifier.weight(1f)); Num("Waist (cm)", a, { a = it }, Modifier.weight(1f)); Num("Neck (cm)", b, { b = it }, Modifier.weight(1f)) }
                val h = d(cm); val waist = d(a); val neck = d(b)
                if (h != null && waist != null && neck != null && waist > neck) {
                    val bf = 495 / (1.0324 - 0.19077 * kotlin.math.log10(waist - neck) + 0.15456 * kotlin.math.log10(h)) - 450
                    Result("${formatOne(bf)}%", "body fat (US Navy tape method)")
                }
            }
        }
    }
}
