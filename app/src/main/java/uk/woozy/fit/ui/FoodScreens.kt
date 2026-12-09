package uk.woozy.fit.ui

import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.focus.focusRequester
import uk.woozy.fit.designsystem.LocalGlassInset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalDining
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import uk.woozy.fit.data.db.DiaryEntryEntity
import uk.woozy.fit.data.db.Diary
import uk.woozy.fit.data.db.FoodEntity
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.data.db.RecurringFoodEntity
import uk.woozy.fit.data.db.WaterEntryEntity
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqPillButton
import uk.woozy.fit.designsystem.HqProgressBar
import uk.woozy.fit.designsystem.HqRing
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.MacroBar
import uk.woozy.fit.designsystem.PillStyle
import uk.woozy.fit.designsystem.SectionLabel
import uk.woozy.fit.designsystem.formatWhole
import uk.woozy.fit.model.Meal
import uk.woozy.fit.model.NumberEntry
import uk.woozy.fit.model.Nutrients
import uk.woozy.fit.model.Targets
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import uk.woozy.fit.designsystem.tickable

/** Targets as saved in the database, falling back to the starting values. */
@Composable
fun rememberTargets(db: HqFitDatabase, key: Any? = null): Targets {
    val t by produceState(Targets(), db, key) {
        val m = db.targets().all().associate { it.key to it.value }
        val d = Targets()
        value = d.copy(
            energyKcal = m["energy"]?.toInt() ?: d.energyKcal,
            proteinG = m["protein"]?.toInt() ?: d.proteinG,
            netCarbsG = m["carbs"]?.toInt() ?: d.netCarbsG,
            fatG = m["fat"]?.toInt() ?: d.fatG,
            steps = m["steps"]?.toInt() ?: d.steps,
            waterGlasses = m["water_glasses"]?.toInt() ?: d.waterGlasses,
            waterGlassMl = m["water_glass_ml"]?.toInt() ?: d.waterGlassMl,
        )
    }
    return t
}

fun dayBounds(date: LocalDate): Pair<Long, Long> {
    val zone = ZoneId.systemDefault()
    return date.atStartOfDay(zone).toInstant().toEpochMilli() to date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
}

fun guessMeal(hour: Int): Meal = when {
    hour < 11 -> Meal.BREAKFAST
    hour < 16 -> Meal.LUNCH
    hour < 21 -> Meal.DINNER
    else -> Meal.SNACKS
}

private val longDate = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK)

/** The food diary for one day: energy, macros against target, meal groups, water. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    db: HqFitDatabase, onAdd: (Meal, String) -> Unit, onNutrients: (String) -> Unit = {},
    /** Add food for a meal and day, opened on a tab (see AddFoodScreen), with the search focused or in quick add. */
    onOpenAdd: (Meal, String, Int, Boolean, Boolean) -> Unit = { m, d, _, _, _ -> onAdd(m, d) },
    onScan: (Meal, String) -> Unit = { _, _ -> },
) {
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    var dateText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val date = LocalDate.parse(dateText)
    val targets = rememberTargets(db)
    LaunchedEffect(dateText) { if (!date.isAfter(LocalDate.now())) Diary.applyRepeats(db, dateText, System.currentTimeMillis()) }
    val flow = remember(db, dateText) { db.diary().observeDay(dateText) }
    val entries by flow.collectAsState(initial = emptyList())
    val (from, to) = dayBounds(date)
    val waterFlow = remember(db, dateText) { db.water().observeTotal(from, to) }
    val waterMl by waterFlow.collectAsState(initial = 0)
    val waterContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val names by produceState(emptyMap<String, Pair<String, String>>(), db) {
        value = db.nutrients().all().associate { it.key to (it.name to it.unit) }
    }
    var editing by remember { mutableStateOf<DiaryEntryEntity?>(null) }
    var picking by remember { mutableStateOf(false) }
    if (picking) {
        val utc = java.time.ZoneOffset.UTC
        val state = androidx.compose.material3.rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay(utc).toInstant().toEpochMilli())
        androidx.compose.material3.DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                HqPillButton("Go to day", onClick = {
                    state.selectedDateMillis?.let { dateText = java.time.Instant.ofEpochMilli(it).atZone(utc).toLocalDate().toString() }
                    picking = false
                }, modifier = Modifier.padding(end = 12.dp, bottom = 8.dp))
            },
            dismissButton = { HqPillButton("Cancel", onClick = { picking = false }, style = PillStyle.Tonal, modifier = Modifier.padding(end = 8.dp, bottom = 8.dp)) },
        ) { androidx.compose.material3.DatePicker(state) }
    }

    val totals = Diary.totals(entries)
    val eaten = totals[Nutrients.ENERGY] ?: 0.0

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp + LocalGlassInset.current),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Title, with the day's date; tap it to jump to any day.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ScreenTitle("Diary", Modifier.weight(1f))
            HqText(
                if (date == LocalDate.now()) "Today" else date.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK)), 15.sp, FontWeight.SemiBold, c.primary,
                Modifier.clip(RoundedCornerShape(16.dp)).tickable(role = Role.Button, onClickLabel = "Pick a date") { picking = true }.padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
        DiaryWeek(db, date, targets.energyKcal.toDouble()) { dateText = it.toString() }

        HqCard(Modifier.fillMaxWidth()) {
            if (c.flat) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    uk.woozy.fit.designsystem.ConsumedRemainingToggle(Modifier.fillMaxWidth())
                    uk.woozy.fit.designsystem.CalorieHero(eaten, null, targets.energyKcal.toDouble().coerceAtLeast(1.0))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        uk.woozy.fit.designsystem.MacroColumn("Protein", totals[Nutrients.PROTEIN] ?: 0.0, targets.proteinG.toDouble(), c.protein, Modifier.weight(1f))
                        uk.woozy.fit.designsystem.MacroColumn("Net carbs", Nutrients.netCarbs(totals), targets.netCarbsG.toDouble(), c.carbs, Modifier.weight(1f))
                        uk.woozy.fit.designsystem.MacroColumn("Fat", totals[Nutrients.FAT] ?: 0.0, targets.fatG.toDouble(), c.fat, Modifier.weight(1f))
                    }
                    HqPillButton("All nutrients", onClick = { onNutrients(dateText) }, style = PillStyle.Tonal)
                }
            } else
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                uk.woozy.fit.designsystem.ConsumedRemainingToggle(Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    // The ring follows the Consumed / Remaining switch; the figure beside it is the other half.
                    val rem = uk.woozy.fit.designsystem.MacroMode.remaining
                    val left = targets.energyKcal - eaten
                    HqRing(progress = (eaten / targets.energyKcal).toFloat().coerceIn(0f, 1f), color = if (left < 0) c.warn else c.primary, diameter = 112.dp, stroke = 12.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            HqText(formatWhole(if (rem) kotlin.math.abs(left) else eaten), 22.sp, FontWeight.Bold)
                            HqText(if (rem) (if (left < 0) "kcal over" else "kcal left") else "kcal eaten", 12.sp, color = c.muted)
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        HqText(formatWhole(if (rem) eaten else kotlin.math.abs(left)), 24.sp, FontWeight.Bold, if (!rem && left < 0) c.warn else c.ink)
                        HqText(if (rem) "of ${formatWhole(targets.energyKcal.toDouble())} eaten" else if (left < 0) "kcal over" else "kcal left", 12.sp, color = c.muted)
                    }
                }
                MacroBar("Protein", totals[Nutrients.PROTEIN] ?: 0.0, targets.proteinG.toDouble(), "g", c.protein)
                MacroBar("Net carbs", Nutrients.netCarbs(totals), targets.netCarbsG.toDouble(), "g", c.carbs)
                MacroBar("Fat", totals[Nutrients.FAT] ?: 0.0, targets.fatG.toDouble(), "g", c.fat)
                HqPillButton("All nutrients", onClick = { onNutrients(dateText) }, style = PillStyle.Tonal)
            }
        }

        // "What did you eat?": straight into search for the open meal; the round button scans a barcode.
        val mealNow = remember(dateText) { if (date == LocalDate.now()) guessMeal(java.time.LocalTime.now().hour) else Meal.BREAKFAST }
        var meal by rememberSaveable(dateText) { mutableStateOf(mealNow.key) }
        val shownMeal = Meal.fromKey(meal)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(26.dp)).background(c.track)
                    .tickable(role = Role.Button, onClickLabel = "Search foods") { onOpenAdd(shownMeal, dateText, 0, true, false) }.padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = c.muted, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                HqText("What did you eat?", 16.sp, color = c.muted)
            }
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(c.track).tickable(role = Role.Button, onClickLabel = "Scan barcode") { onScan(shownMeal, dateText) },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scan barcode", tint = c.ink, modifier = Modifier.size(22.dp)) }
        }

        // Favourites and saved meals, one tap from the diary.
        val favContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
        val favCount = remember(entries) { loadFavourites(favContext).size }
        val savedCount by produceState(0, entries) { value = db.foods().recipeCount() }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FolderCard(Icons.Rounded.Star, "Favourites", if (favCount == 0) "None yet" else "$favCount food${if (favCount == 1) "" else "s"}", Modifier.weight(1f)) { onOpenAdd(shownMeal, dateText, 1, false, false) }
            FolderCard(Icons.Rounded.LocalDining, "Saved meals", if (savedCount == 0) "None yet" else "$savedCount saved", Modifier.weight(1f)) { onOpenAdd(shownMeal, dateText, 4, false, false) }
        }

        // One meal at a time: tabs across the top, then that meal's food and a big Add button.
        val mealTabs = listOf(Meal.BREAKFAST, Meal.LUNCH, Meal.DINNER, Meal.SNACKS)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.Bottom) {
            mealTabs.forEach { m ->
                val on = m.key == meal
                val size by androidx.compose.animation.core.animateFloatAsState(if (on) 24f else 18f, androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 500f), label = "tab")
                HqText(
                    m.title, size.sp, if (on) FontWeight.Bold else FontWeight.SemiBold, if (on) c.ink else c.muted,
                    Modifier.clip(RoundedCornerShape(10.dp)).tickable(role = Role.Button, onClickLabel = m.title) { meal = m.key }.padding(vertical = 4.dp),
                )
            }
        }
        HqCard(Modifier.fillMaxWidth()) {
            androidx.compose.animation.AnimatedContent(
                targetState = shownMeal,
                transitionSpec = {
                    val dir = if (mealTabs.indexOf(targetState) > mealTabs.indexOf(initialState)) 1 else -1
                    (androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 450f)) { it * dir / 5 } + androidx.compose.animation.fadeIn())
                        .togetherWith(androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)))
                },
                label = "meal",
            ) { m ->
                val mRows = entries.filter { it.meal == m.key }
                val mN = Diary.totals(mRows)
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        HqText(formatWhole(mN[Nutrients.ENERGY] ?: 0.0), 30.sp, FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        HqText("kcal", 15.sp, color = c.muted, modifier = Modifier.padding(bottom = 5.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MacroChip("P", mN[Nutrients.PROTEIN] ?: 0.0, c.protein)
                        MacroChip("C", Nutrients.netCarbs(mN), c.carbs)
                        MacroChip("F", mN[Nutrients.FAT] ?: 0.0, c.fat)
                    }
                    mRows.forEach { e ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).tickable(role = Role.Button) { editing = e }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                HqText(e.name, 15.sp, FontWeight.Medium, maxLines = 2)
                                if (e.grams != null) HqText("${NumberEntry.format(e.grams!!)} g", 12.sp, color = c.muted)
                            }
                            HqText(formatWhole(Nutrients.decode(e.nutrients)[Nutrients.ENERGY] ?: 0.0), 14.sp, color = c.muted)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        HqPillButton("Add to ${m.title.lowercase()}", onClick = { onAdd(m, dateText) }, modifier = Modifier.weight(1f))
                        Box(
                            Modifier.size(48.dp).clip(CircleShape).background(c.track).tickable(role = Role.Button, onClickLabel = "Quick add calories") { onOpenAdd(m, dateText, 0, false, true) },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.Bolt, contentDescription = "Quick add", tint = c.primary, modifier = Modifier.size(22.dp)) }
                    }
                }
            }
        }

        var waterOpen by rememberSaveable { mutableStateOf(false) }
        HqCard(Modifier.fillMaxWidth()) {
            Column {
                // The whole row opens the water card; adding is done with the buttons inside, so a stray tap never adds water.
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).tickable(role = Role.Button, onClickLabel = if (waterOpen) "Collapse water" else "Expand water") { waterOpen = !waterOpen },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = c.carbs, modifier = Modifier.size(22.dp)) }
                    Row(Modifier.weight(1f).padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        HqText("Water", 16.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        HqText("${formatWhole(waterMl.toDouble())} / ${formatWhole(targets.waterMl.toDouble())} ml", 14.sp, color = c.muted)
                        Spacer(Modifier.size(4.dp))
                        Icon(if (waterOpen) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = c.muted, modifier = Modifier.size(22.dp))
                    }
                }
                if (waterOpen) {
                    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HqProgressBar((waterMl.toFloat() / targets.waterMl).coerceIn(0f, 1f), c.carbs)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            HqPillButton("+ ${targets.waterGlassMl} ml", onClick = {
                                scope.launch { db.water().insert(WaterEntryEntity(epochMs = waterStamp(date), ml = targets.waterGlassMl)) }
                            }, modifier = Modifier.weight(1f))
                            HqPillButton("Undo", onClick = { scope.launch { undoWater(db, waterContext, from, to) } }, modifier = Modifier.weight(1f), style = PillStyle.Outline)
                        }
                    }
                }
            }
        }

        SupplementsCard(db, date, dateText, entries, onMore = { onAdd(Meal.SUPPLEMENTS, dateText) })

        // Highlighted nutrients, moved here from Home.
        val nTargets by produceState(emptyMap<String, Pair<Double, String>>(), db) {
            value = db.targets().all().associate { it.key to (it.value to it.kind) }
        }
        HqCard(Modifier.fillMaxWidth(), onClick = { onNutrients(dateText) }) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HqText("Nutrients", 17.sp, FontWeight.SemiBold)
                uk.woozy.fit.model.Micros.highlighted.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        pair.forEach { m ->
                            val t = nTargets[m.key]
                            val (share, over) = uk.woozy.fit.model.Micros.status(m, totals[m.key] ?: 0.0, t?.first, t?.second == "max")
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth()) {
                                    HqText(m.label, 13.sp, modifier = Modifier.weight(1f))
                                    HqText("${formatWhole(share * 100)}%", 13.sp, FontWeight.Medium, if (over) c.warn else c.muted)
                                }
                                uk.woozy.fit.designsystem.HqProgressBar(share.toFloat().coerceIn(0f, 1f), if (over) c.warn else c.primary)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }

    editing?.let { e ->
        EntrySheet(db, e, names, onDone = { editing = null })
    }
}

/** A folder-style card: icon, title and a short count. */
@Composable
private fun FolderCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = HqTheme.colors
    HqCard(modifier, onClick = onClick) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(c.primary.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(20.dp))
            }
            Column {
                HqText(title, 16.sp, FontWeight.SemiBold)
                HqText(sub, 13.sp, color = c.muted)
            }
        }
    }
}

@Composable
private fun MacroChip(letter: String, grams: Double, colour: androidx.compose.ui.graphics.Color) {
    val c = HqTheme.colors
    Row(Modifier.clip(RoundedCornerShape(14.dp)).background(c.track).padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(20.dp).clip(CircleShape).background(colour.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) { HqText(letter, 11.sp, FontWeight.Bold, colour) }
        Spacer(Modifier.width(6.dp))
        HqText("${formatWhole(grams)}g", 13.sp, FontWeight.Medium)
    }
}

/**
 * Monday to Sunday for the chosen day: each past day has a ring for calories against the target, the chosen day is
 * filled. Swipe across it for the week before or after.
 */
@Composable
private fun DiaryWeek(db: HqFitDatabase, date: LocalDate, targetKcal: Double, onPick: (LocalDate) -> Unit) {
    val c = HqTheme.colors
    val monday = date.with(java.time.DayOfWeek.MONDAY)
    val flow = remember(db, monday) { db.diary().observeBetween(monday.toString(), monday.plusDays(6).toString()) }
    val week by flow.collectAsState(initial = emptyList())
    val kcal = remember(week) { week.groupBy { it.date }.mapValues { (_, v) -> Diary.totals(v)[Nutrients.ENERGY] ?: 0.0 } }
    val today = LocalDate.now()
    var drag by remember { mutableStateOf(0f) }
    Row(
        Modifier.fillMaxWidth().pointerInput(monday) {
            detectHorizontalDragGestures(
                onDragEnd = { if (drag < -80f) onPick(date.plusWeeks(1)) else if (drag > 80f) onPick(date.minusWeeks(1)); drag = 0f },
                onDragCancel = { drag = 0f },
            ) { _, dx -> drag += dx }
        },
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        (0..6).forEach { i ->
            val d = monday.plusDays(i.toLong())
            val on = d == date
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).tickable(role = Role.Button, onClickLabel = d.format(longDate)) { onPick(d) }.padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HqText(if (d == today) "Today" else d.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, Locale.UK), 12.sp, if (on || d == today) FontWeight.SemiBold else FontWeight.Normal, if (on) c.ink else c.muted)
                val scale by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0.86f, androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = 500f), label = "day")
                Box(Modifier.size(40.dp).graphicsLayer { scaleX = scale; scaleY = scale }, contentAlignment = Alignment.Center) {
                    if (on) Box(Modifier.size(40.dp).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) {
                        HqText(d.dayOfMonth.toString(), 15.sp, FontWeight.Bold, c.onPrimary)
                    } else if (!d.isAfter(today)) HqRing(progress = ((kcal[d.toString()] ?: 0.0) / targetKcal.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f), color = c.primary, diameter = 40.dp, stroke = 3.dp) {
                        HqText(d.dayOfMonth.toString(), 14.sp, FontWeight.SemiBold)
                    } else HqText(d.dayOfMonth.toString(), 14.sp, FontWeight.Medium, c.muted)
                }
            }
        }
    }
}

/**
 * Supplements as chips: everything logged as a supplement in the last three months, most used first. Tap to log it
 * for the day (same amount as last time); tap a ticked one to take it off. "+" opens Add food for supplements.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SupplementsCard(db: HqFitDatabase, date: LocalDate, dateText: String, entries: List<DiaryEntryEntity>, onMore: () -> Unit) {
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val history by produceState(emptyList<DiaryEntryEntity>(), dateText) {
        value = db.diary().between(date.minusDays(90).toString(), date.toString()).filter { it.meal == Meal.SUPPLEMENTS.key }
    }
    val today = entries.filter { it.meal == Meal.SUPPLEMENTS.key }
    // The latest entry for each name is the template; most often logged first.
    val chips = remember(history, today) {
        (history + today).groupBy { it.name }.entries.sortedByDescending { it.value.size }.map { it.value.maxBy { e -> e.createdMs } }.take(10)
    }
    HqCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HqText("Supplements", 17.sp, FontWeight.SemiBold)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                chips.forEach { t ->
                    val logged = today.firstOrNull { it.name == t.name }
                    val bg by androidx.compose.animation.animateColorAsState(if (logged != null) c.primary else c.track, androidx.compose.animation.core.spring(stiffness = 600f), label = "supp")
                    Row(
                        Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).background(bg).tickable(role = Role.Button, onClickLabel = if (logged != null) "Remove ${t.name}" else "Log ${t.name}") {
                            scope.launch {
                                if (logged != null) {
                                    Diary.delete(db, logged.id, stopRepeat = false)
                                    runCatching { uk.woozy.fit.health.HealthGateway(appContext).let { g -> if (g.available) g.deleteMeals(listOf(logged.id)) } }
                                } else db.diary().insert(t.copy(id = 0, date = dateText, createdMs = System.currentTimeMillis(), recurringId = null))
                            }
                        }.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(if (logged != null) Icons.Rounded.Check else Icons.Rounded.Add, contentDescription = null, tint = if (logged != null) c.onPrimary else c.ink, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        HqText(t.name.take(22), 14.sp, FontWeight.Medium, if (logged != null) c.onPrimary else c.ink, maxLines = 1)
                    }
                }
                Box(
                    Modifier.height(40.dp).clip(RoundedCornerShape(20.dp)).border(1.dp, c.hairline, RoundedCornerShape(20.dp)).tickable(role = Role.Button, onClickLabel = "Add a supplement", onClick = onMore).padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { HqText(if (chips.isEmpty()) "+ Add a supplement" else "+ New", 14.sp, FontWeight.Medium, c.primary) }
            }
        }
    }
}

private fun waterStamp(date: LocalDate): Long {
    val (from, to) = dayBounds(date)
    val now = System.currentTimeMillis()
    return if (now in from until to) now else from + (to - from) / 2
}

/** Edit the amount or meal of a logged item, see its nutrients, or delete it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntrySheet(db: HqFitDatabase, entry: DiaryEntryEntity, names: Map<String, Pair<String, String>>, onDone: () -> Unit) {
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    var grams by remember { mutableStateOf(entry.grams?.let { NumberEntry.format(it) }.orEmpty()) }
    var meal by remember { mutableStateOf(Meal.fromKey(entry.meal)) }
    val n = Nutrients.decode(entry.nutrients)
    ModalBottomSheet(onDismissRequest = onDone, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.card) {
        Column(Modifier.navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HqText(entry.name, 20.sp, FontWeight.Bold, maxLines = 3)
            if (entry.grams != null) {
                OutlinedTextField(
                    value = grams, onValueChange = { grams = decimalText(it) },
                    label = { HqText("Amount (g)", 13.sp, color = c.muted) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(),
                )
            }
            MealChoice(meal) { meal = it }
            NutrientList(n, names)
            HqPillButton("Save", onClick = {
                scope.launch {
                    Diary.changeAmount(db, entry.id, grams.toDoubleOrNull() ?: entry.grams ?: 0.0, meal)
                    onDone()
                }
            }, modifier = Modifier.fillMaxWidth())
            val undo = LocalUndo.current
            val repeating = entry.recurringId != null
            fun remove(stop: Boolean) {
                scope.launch {
                    val gone = Diary.delete(db, entry.id, stopRepeat = stop)
                    runCatching { uk.woozy.fit.health.HealthGateway(appContext).let { g -> if (g.available) g.deleteMeals(listOf(entry.id)) } }
                    onDone()
                    // Health Connect gets the entry back on the next sync.
                    if (gone != null) undo.offer(if (stop) "Repeat stopped" else "${entry.name.take(24)} deleted") { Diary.restore(db, gone) }
                }
            }
            if (repeating) HqText("Added by \u201CLog this every day\u201D. Delete it from this day, or stop it repeating.", 13.sp, color = c.muted)
            HqPillButton(if (repeating) "Delete from this day" else "Delete", onClick = { remove(false) }, modifier = Modifier.fillMaxWidth(), style = PillStyle.Danger)
            if (repeating) HqPillButton("Stop repeating", onClick = { remove(true) }, modifier = Modifier.fillMaxWidth(), style = PillStyle.Danger)
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun MealChoice(selected: Meal, onSelect: (Meal) -> Unit) {
    // Full meal names in wrapping chips (five equal segments cut them to "Dinne", "Suppl").
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Meal.entries.forEach { m -> uk.woozy.fit.designsystem.HqChip(m.title, m == selected) { onSelect(m) } }
    }
}

@Composable
private fun NutrientList(n: Map<String, Double>, names: Map<String, Pair<String, String>>) {
    val c = HqTheme.colors
    val rows = n.entries.filter { it.value > 0 && names.containsKey(it.key) }
    if (rows.isEmpty()) return
    SectionLabel("Nutrients")
    rows.sortedBy { names.keys.indexOf(it.key) }.forEach { (key, value) ->
        val (name, unit) = names.getValue(key)
        Row(Modifier.fillMaxWidth()) {
            HqText(name, 14.sp, modifier = Modifier.weight(1f), maxLines = 2)
            HqText("${NumberEntry.format(Math.round(value * 10) / 10.0)} $unit", 14.sp, color = c.muted)
        }
    }
}

// ------------------------------------------------------------------ add food

/** Search your foods, pick one, choose an amount, log it. Also creates custom foods and quick adds. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFoodScreen(
    db: HqFitDatabase,
    meal: Meal,
    date: String,
    startQuick: Boolean,
    off: uk.woozy.fit.data.off.OffClient,
    onBack: () -> Unit,
    onCustom: () -> Unit,
    onScan: () -> Unit,
    onRecipe: () -> Unit = {},
    /** 0 All, 1 Favourites, 2 Recent, 3 Custom, 4 Saved meals. */
    startTab: Int = 0,
    focusSearch: Boolean = false,
) {
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    var online by remember { mutableStateOf<List<uk.woozy.fit.data.off.FoodDraft>?>(null) }
    var onlineMsg by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<FoodEntity>()) }
    var picked by remember { mutableStateOf<FoodEntity?>(null) }
    var quick by remember { mutableStateOf(startQuick) }
    var refresh by remember { mutableStateOf(0) }
    var tab by remember { mutableStateOf(startTab) }
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { if (focusSearch) runCatching { focus.requestFocus() } }
    var selected by remember { mutableStateOf(emptyList<FoodEntity>()) }
    var review by remember { mutableStateOf(false) }
    val favContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    var favs by remember { mutableStateOf(loadFavourites(favContext)) }
    LaunchedEffect(text, refresh, tab, favs) {
        results = when (tab) {
            1 -> db.foods().byIds(favs.toList(), text.trim())
            2 -> db.foods().recent(text.trim())
            3 -> db.foods().search(text.trim()).filter { it.source == "custom" }
            4 -> db.foods().recipes(text.trim())
            else -> db.foods().search(text.trim())
        }
    }
    val names by produceState(emptyMap<String, Pair<String, String>>(), db) {
        value = db.nutrients().all().associate { it.key to (it.name to it.unit) }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { BackBar("Add to ${meal.title}", onBack) }
        // Cronometer-style: one search field with the barcode scanner inside it, then four one-tap tiles.
        OutlinedTextField(
            value = text, onValueChange = { text = it }, singleLine = true,
            placeholder = { HqText("Search all foods", 15.sp, color = c.muted) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = c.muted) },
            trailingIcon = {
                Icon(
                    Icons.Rounded.QrCodeScanner, contentDescription = "Scan barcode", tint = c.primary,
                    modifier = Modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape).tickable(role = Role.Button, onClick = onScan).padding(10.dp),
                )
            },
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = c.track, focusedContainerColor = c.track,
                unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent, focusedBorderColor = c.primary.copy(alpha = 0.4f),
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).focusRequester(focus),
        )
        androidx.compose.foundation.layout.Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("All", "Favourites", "Recent", "Custom", "Saved meals").forEachIndexed { i, label ->
                androidx.compose.material3.FilterChip(selected = tab == i, onClick = { tab = i }, label = { HqText(label, 13.sp) })
            }
        }
        if (text.isBlank()) androidx.compose.foundation.layout.Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            @Composable fun Tile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
                Column(
                    Modifier.weight(1f).clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).tickable(role = Role.Button, onClick = onClick).padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier.size(56.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).background(tint.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp)) }
                    HqText(label, 12.sp, FontWeight.Medium, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2)
                }
            }
            Tile(Icons.Rounded.QrCodeScanner, "Scan\nbarcode", c.protein, onScan)
            Tile(Icons.Rounded.EditNote, "Quick\nadd", c.carbs, { quick = true })
            Tile(Icons.Rounded.Add, "Custom\nfood", c.primary, onCustom)
            Tile(Icons.Rounded.LocalDining, "Recipe", c.fat, onRecipe)
        }
        if (results.isEmpty()) {
            val (t, m, e) = if (text.isBlank()) when (tab) {
                1 -> Triple("No favourites yet", "Tap the star on a food to keep it here.", "\u2B50")
                2 -> Triple("Nothing logged yet", "Foods you eat show up here.", "\uD83C\uDF7D\uFE0F")
                3 -> Triple("No custom foods yet", "Create one with the tiles above.", "\uD83E\uDD63")
                else -> Triple("No foods yet", "Create a custom food, scan a barcode, or quick add.", "\uD83E\uDD57")
            } else Triple("Nothing matches", "No food called \"$text\". Try fewer words or scan the barcode.", "\uD83D\uDD0D")
            EmptyCard(t, m, Modifier.padding(horizontal = 16.dp), emoji = e)
        }
        if (text.trim().length >= 2) {
            ListRow(
                Icons.Rounded.Search,
                if (searching) "Searching Open Food Facts…" else "Search Open Food Facts for \"${text.trim()}\"",
                if (onlineMsg.isNotEmpty()) onlineMsg else "Online. Results are saved on this phone",
                onClick = {
                    if (!searching) {
                        searching = true
                        onlineMsg = ""
                        scope.launch {
                            when (val r = off.search(text)) {
                                is uk.woozy.fit.data.off.OffResult.Found -> { online = r.value; if (r.value.isEmpty()) onlineMsg = "No matches" }
                                uk.woozy.fit.data.off.OffResult.Missing -> onlineMsg = "No matches"
                                uk.woozy.fit.data.off.OffResult.Offline -> onlineMsg = "Could not reach Open Food Facts. Nothing was changed."
                            }
                            searching = false
                        }
                    }
                },
            )
        }
        LazyColumn(Modifier.weight(1f)) {
            online?.let { drafts ->
                items(drafts.size, key = { i -> "off-" + (drafts[i].barcode ?: drafts[i].name) + "-" + i }, contentType = { "food" }) { i ->
                    val d = drafts[i]
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).tickable(role = Role.Button) {
                            scope.launch { picked = uk.woozy.fit.data.db.Foods.saveDraft(db, d, System.currentTimeMillis()) }
                        }.padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        HqText(d.name, 16.sp, FontWeight.Medium, maxLines = 2)
                        HqText(
                            listOf(d.brand, d.per100[Nutrients.ENERGY]?.let { "${formatWhole(it)} kcal per 100 g" } ?: "Incomplete data").filter { it.isNotBlank() }.joinToString(" · "),
                            13.sp, color = c.muted,
                        )
                    }
                }
            }
            items(results, key = { it.id }) { f ->
                androidx.compose.foundation.layout.Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).tickable(role = Role.Button) { picked = f }.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        HqText(f.name, 16.sp, FontWeight.Medium, maxLines = 2)
                        val kcal = Nutrients.decode(f.per100)[Nutrients.ENERGY]
                        HqText(
                            listOf(
                                f.brand,
                                f.servingG?.let { "${f.servingLabel.ifBlank { "1 serving" }} - ${NumberEntry.format(it)} g" } ?: "",
                                kcal?.let { "${formatWhole(it)} kcal per 100 g" } ?: "",
                                if (f.incomplete) "Incomplete data" else "",
                            ).filter { it.isNotBlank() }.joinToString(" · "),
                            13.sp, color = c.muted,
                        )
                    }
                    val isFav = f.id in favs
                    Icon(
                        if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (isFav) "Remove from favourites" else "Add to favourites",
                        tint = if (isFav) c.primary else c.muted,
                        modifier = Modifier.size(44.dp).tickable(role = Role.Button) {
                            favs = if (isFav) favs - f.id else favs + f.id
                            saveFavourites(favContext, favs)
                        }.padding(10.dp),
                    )
                    androidx.compose.material3.Checkbox(
                        checked = selected.any { it.id == f.id },
                        onCheckedChange = { on -> selected = if (on) selected + f else selected.filter { it.id != f.id } },
                    )
                }
            }
        }
        // Sticky bar as in Cronometer: review amounts, or add every ticked food at its usual serving in one tap.
        if (selected.isNotEmpty()) Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HqPillButton("Review ${selected.size}", onClick = { review = true }, modifier = Modifier.weight(1f), style = PillStyle.Outline)
            HqPillButton("Add to ${meal.title}", onClick = {
                scope.launch {
                    val now = System.currentTimeMillis()
                    selected.forEach { f -> Diary.log(db, f, f.servingG ?: 100.0, date, meal, now) }
                    selected = emptyList()
                    onBack()
                }
            }, modifier = Modifier.weight(1f))
        }
    }

    if (review && selected.isNotEmpty()) {
        ReviewSheet(db, selected, meal, date, onRemove = { id -> selected = selected.filter { it.id != id }; if (selected.isEmpty()) review = false }, onDismiss = { review = false }, onLogged = { review = false; selected = emptyList(); onBack() })
    }

    picked?.let { f ->
        AmountSheet(db, f, meal, date, names, onDone = { picked = null; refresh++ }, onLogged = { picked = null; onBack() })
    }
    if (quick) QuickAddSheet(db, meal, date, onDismiss = { quick = false }, onLogged = { quick = false; onBack() })
}

/** Favourite foods are a short list of ids kept in preferences, so no database change is needed. */
private fun loadFavourites(context: android.content.Context): Set<Long> =
    context.getSharedPreferences("food_favourites", android.content.Context.MODE_PRIVATE).getString("ids", "").orEmpty()
        .split(',').mapNotNull { it.toLongOrNull() }.toSet()

private fun saveFavourites(context: android.content.Context, ids: Set<Long>) {
    context.getSharedPreferences("food_favourites", android.content.Context.MODE_PRIVATE).edit().putString("ids", ids.joinToString(",")).apply()
}

/** Cronometer-style multi-add: set an amount for each ticked food, then add them all to the meal at once. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewSheet(
    db: HqFitDatabase,
    foods: List<FoodEntity>,
    meal: Meal,
    date: String,
    onRemove: (Long) -> Unit,
    onDismiss: () -> Unit,
    onLogged: () -> Unit,
) {
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    val grams = remember { androidx.compose.runtime.mutableStateMapOf<Long, String>() }
    fun gramsFor(f: FoodEntity): Double = (grams[f.id] ?: NumberEntry.format(f.servingG ?: 100.0)).toDoubleOrNull() ?: 0.0
    val total = foods.sumOf { (Nutrients.decode(it.per100)[Nutrients.ENERGY] ?: 0.0) * gramsFor(it) / 100.0 }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.card) {
        Column(Modifier.navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HqText("Add to ${meal.title}", 20.sp, FontWeight.Bold)
            foods.forEach { f ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HqText(f.name, 15.sp, FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 2)
                        HqPillButton("Remove", onClick = { onRemove(f.id) }, style = PillStyle.Danger)
                    }
                    NumberField("Amount (g)", grams[f.id] ?: NumberEntry.format(f.servingG ?: 100.0)) { grams[f.id] = it }
                    val kcal = (Nutrients.decode(f.per100)[Nutrients.ENERGY] ?: 0.0) * gramsFor(f) / 100.0
                    HqText("${formatWhole(kcal)} kcal", 12.sp, color = c.muted)
                }
            }
            HqText("Total ${formatWhole(total)} kcal", 15.sp, FontWeight.SemiBold)
            HqPillButton("Add ${foods.size} to ${meal.title}", onClick = {
                scope.launch {
                    val now = System.currentTimeMillis()
                    foods.forEach { f -> val g = gramsFor(f); if (g > 0) Diary.log(db, f, g, date, meal, now) }
                    onLogged()
                }
            }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AmountSheet(
    db: HqFitDatabase,
    food: FoodEntity,
    meal: Meal,
    date: String,
    names: Map<String, Pair<String, String>>,
    onDone: () -> Unit,
    onLogged: () -> Unit,
) {
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    var grams by remember { mutableStateOf(NumberEntry.format(food.servingG ?: 100.0)) }
    val per100 = Nutrients.decode(food.per100)
    val g = grams.toDoubleOrNull() ?: 0.0
    val scaled = Nutrients.scale(per100, g)
    ModalBottomSheet(onDismissRequest = onDone, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.card) {
        Column(Modifier.navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HqText(food.name, 20.sp, FontWeight.Bold, maxLines = 3)
            if (food.brand.isNotBlank()) HqText(food.brand, 14.sp, color = c.muted, maxLines = 1)
            if (food.incomplete) HqText("Incomplete data: the source left out some figures, so totals may be low.", 13.sp, color = c.muted)
            OutlinedTextField(
                value = grams, onValueChange = { grams = decimalText(it) },
                label = { HqText("Amount (g)", 13.sp, color = c.muted) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(),
            )
            if (food.servingG != null) HqText("One serving is ${NumberEntry.format(food.servingG!!)} g${if (food.servingLabel.isNotBlank()) " (${food.servingLabel})" else ""}", 13.sp, color = c.muted)
            // One-tap amounts so the keyboard is rarely needed: servings when the product has one, grams otherwise.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val sv = food.servingG
                val opts = if (sv != null) listOf("\u00BD serving" to sv / 2, "1 serving" to sv, "2 servings" to sv * 2) else listOf("50 g" to 50.0, "100 g" to 100.0, "150 g" to 150.0)
                opts.forEach { (label, v) ->
                    androidx.compose.material3.FilterChip(selected = grams == NumberEntry.format(v), onClick = { grams = NumberEntry.format(v) }, label = { HqText(label, 13.sp) })
                }
            }
            NutrientList(scaled, names)
            if (g <= 0) HqText("Enter an amount to log it.", 13.sp, color = c.muted)
            HqPillButton("Log to ${meal.title}", enabled = g > 0, onClick = {
                if (g > 0) scope.launch { Diary.log(db, food, g, date, meal, System.currentTimeMillis()); onLogged() }
            }, modifier = Modifier.fillMaxWidth())
            HqText("\u201CLog this every day\u201D adds it to ${meal.title} each day from now. Open the entry in your diary to stop it.", 12.sp, color = c.muted)
            HqPillButton("Log this every day", enabled = g > 0, onClick = {
                if (g > 0) scope.launch {
                    db.recurring().insert(RecurringFoodEntity(foodId = food.id, grams = g, meal = meal.key, fromDate = date))
                    Diary.applyRepeats(db, date, System.currentTimeMillis())
                    onLogged()
                }
            }, modifier = Modifier.fillMaxWidth(), style = PillStyle.Outline)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickAddSheet(db: HqFitDatabase, meal: Meal, date: String, onDismiss: () -> Unit, onLogged: () -> Unit) {
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var p by remember { mutableStateOf("") }
    var cb by remember { mutableStateOf("") }
    var f by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.card) {
        Column(Modifier.navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HqText("Quick add to ${meal.title}", 20.sp, FontWeight.Bold)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { HqText("Name", 13.sp, color = c.muted) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            NumberField("Calories (kcal)", kcal) { kcal = it }
            NumberField("Protein (g)", p) { p = it }
            NumberField("Carbs (g)", cb) { cb = it }
            NumberField("Fat (g)", f) { f = it }
            HqText("Leave calories empty to work them out from protein, carbs and fat.", 12.sp, color = c.muted)
            val anyNumber = listOf(kcal, p, cb, f).any { (it.toDoubleOrNull() ?: 0.0) > 0 }
            if (!anyNumber) HqText("Enter calories or at least one macro to add it.", 13.sp, color = c.muted)
            HqPillButton("Add", enabled = anyNumber, onClick = {
                val map = buildMap {
                    kcal.toDoubleOrNull()?.let { put(Nutrients.ENERGY, it) }
                    p.toDoubleOrNull()?.let { put(Nutrients.PROTEIN, it) }
                    cb.toDoubleOrNull()?.let { put(Nutrients.CARBS, it) }
                    f.toDoubleOrNull()?.let { put(Nutrients.FAT, it) }
                }
                if (map.isNotEmpty()) scope.launch {
                    Diary.quickAdd(db, name.ifBlank { "Quick add" }, map, date, meal, System.currentTimeMillis())
                    onLogged()
                }
            }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun NumberField(label: String, value: String, modifier: Modifier = Modifier.fillMaxWidth(), onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(decimalText(it)) },
        label = { HqText(label, 13.sp, color = HqTheme.colors.muted) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

// ------------------------------------------------------------------ custom food

/** Your own food, figures per 100 g. The extra nutrients are optional. */
@Composable
fun CustomFoodScreen(db: HqFitDatabase, barcode: String?, onBack: () -> Unit) {
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    val fields = remember {
        listOf(
            "Calories (kcal)" to Nutrients.ENERGY, "Protein (g)" to Nutrients.PROTEIN, "Carbohydrate (g)" to Nutrients.CARBS,
            "Fibre (g)" to Nutrients.FIBRE, "Sugars (g)" to Nutrients.SUGARS, "Fat (g)" to Nutrients.FAT,
            "Saturated fat (g)" to Nutrients.SAT_FAT, "Sodium (mg)" to Nutrients.SODIUM,
        )
    }
    val values = remember { mutableStateOf(mapOf<String, String>()) }
    var serving by remember { mutableStateOf("") }
    var servingLabel by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { BackBar(if (barcode != null) "New food from $barcode" else "Custom food", onBack) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { HqText("Name", 13.sp, color = c.muted) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { HqText("Brand (optional)", 13.sp, color = c.muted) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            SectionLabel("Per 100 g")
            fields.forEach { (label, key) ->
                NumberField(label, values.value[key].orEmpty()) { values.value = values.value + (key to it) }
            }
            SectionLabel("Usual serving (optional)")
            NumberField("Serving size (g)", serving) { serving = it }
            OutlinedTextField(value = servingLabel, onValueChange = { servingLabel = it }, label = { HqText("Serving description, e.g. 1 slice", 13.sp, color = c.muted) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
        }
        Column(Modifier.padding(16.dp)) {
            if (name.isBlank()) HqText("Give the food a name to save it.", 13.sp, color = c.muted, modifier = Modifier.padding(bottom = 8.dp))
            HqPillButton("Save food", enabled = name.isNotBlank(), onClick = {
                if (name.isNotBlank()) {
                    val per = values.value.mapNotNull { (k, v) -> v.toDoubleOrNull()?.let { k to it } }.toMap()
                    val withEnergy = if ((per[Nutrients.ENERGY] ?: 0.0) > 0) per else per + (Nutrients.ENERGY to Nutrients.energyFromMacros(per))
                    scope.launch {
                        db.foods().insert(
                            FoodEntity(
                                name = name.trim(), brand = brand.trim(), barcode = barcode, source = "custom", servingG = serving.toDoubleOrNull(),
                                servingLabel = servingLabel.trim(), per100 = Nutrients.encode(withEnergy), createdMs = System.currentTimeMillis(),
                            ),
                        )
                        onBack()
                    }
                }
            }, modifier = Modifier.fillMaxWidth())
        }
    }
}


/** Takes back the latest glass in a window, here and in Health Connect. */
internal suspend fun undoWater(db: uk.woozy.fit.data.db.HqFitDatabase, context: android.content.Context, from: Long, to: Long) {
    val row = db.water().latestBetween(from, to) ?: return
    db.water().delete(row.id)
    runCatching { uk.woozy.fit.health.HealthGateway(context.applicationContext).let { g -> if (g.available) g.deleteWater(row.id) } }
}
