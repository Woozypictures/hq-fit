package uk.woozy.fit.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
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
import org.json.JSONObject
import uk.woozy.fit.data.db.FoodEntity
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.data.share.PlanShare
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqPillButton
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.PillStyle
import uk.woozy.fit.designsystem.SectionLabel
import uk.woozy.fit.designsystem.tickable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * This week's dinners (Monday to Sunday of [date]'s week). Pick a recipe or type a name; a recipe can be logged into
 * the diary in one tap. The same plan shows in HQ and on the desktop, which can also change it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DinnerPlanCard(db: HqFitDatabase, date: LocalDate) {
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    val raw by remember(db) { db.meta().observe("dinner_plan") }.collectAsState(initial = null)
    val plan = remember(raw) { raw?.let { runCatching { JSONObject(it) }.getOrNull() } ?: JSONObject() }
    val monday = date.with(DayOfWeek.MONDAY)
    var editing by remember { mutableStateOf<LocalDate?>(null) }
    var logged by remember { mutableStateOf(setOf<String>()) }
    val day = DateTimeFormatter.ofPattern("EEE d", Locale.UK)

    SectionLabel("Dinners this week")
    HqCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 6.dp)) {
            (0L..6L).map { monday.plusDays(it) }.forEach { d ->
                val k = d.toString()
                val o = plan.optJSONObject(k)
                val hasRecipe = o != null && !o.isNull("f")
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).tickable(role = Role.Button, onClickLabel = "Plan dinner") { editing = d }.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HqText(d.format(day), 13.sp, FontWeight.SemiBold, color = if (d == LocalDate.now()) c.primary else c.muted, modifier = Modifier.width(64.dp))
                    HqText(o?.optString("n") ?: "Not planned", 15.sp, if (o != null) FontWeight.Medium else FontWeight.Normal, color = if (o != null) c.ink else c.muted, modifier = Modifier.weight(1f), maxLines = 2)
                    if (hasRecipe && k !in logged) HqPillButton("Log", style = PillStyle.Outline, onClick = {
                        scope.launch { if (PlanShare.logDinner(db, k, System.currentTimeMillis())) logged = logged + k }
                    })
                }
            }
        }
    }

    editing?.let { d ->
        val recipes by produceState<List<FoodEntity>>(emptyList(), d) { value = db.foods().recipes() }
        var text by remember(d) { mutableStateOf(plan.optJSONObject(d.toString())?.optString("n") ?: "") }
        ModalBottomSheet(onDismissRequest = { editing = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.card) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HqText("Dinner, " + d.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)), 20.sp, FontWeight.SemiBold)
                NumberlessField("What's for dinner", text) { text = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HqPillButton("Save", enabled = text.isNotBlank(), onClick = { val n = text; scope.launch { PlanShare.setDinner(db, d.toString(), n, recipes.firstOrNull { it.name == n }?.id) }; editing = null })
                    if (plan.has(d.toString())) HqPillButton("Clear", style = PillStyle.Outline, onClick = { scope.launch { PlanShare.setDinner(db, d.toString(), "", null) }; editing = null })
                }
                if (recipes.isNotEmpty()) {
                    HqText("Your recipes", 13.sp, FontWeight.SemiBold, color = c.muted)
                    recipes.forEach { r ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).tickable(role = Role.Button) {
                            scope.launch { PlanShare.setDinner(db, d.toString(), r.name, r.id) }; editing = null
                        }, verticalAlignment = Alignment.CenterVertically) { HqText(r.name, 15.sp, modifier = Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** A plain one-line text field in the app's style. */
@Composable
private fun NumberlessField(label: String, value: String, onChange: (String) -> Unit) {
    androidx.compose.material3.OutlinedTextField(value = value, onValueChange = { onChange(it.take(80)) }, label = { androidx.compose.material3.Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth())
}
