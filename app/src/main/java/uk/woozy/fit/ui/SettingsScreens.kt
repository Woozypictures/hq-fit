package uk.woozy.fit.ui

import androidx.compose.ui.draw.rotate
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.runtime.mutableStateOf
import uk.woozy.fit.designsystem.tickable

import androidx.compose.runtime.setValue

import androidx.compose.runtime.getValue

import androidx.compose.foundation.clickable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uk.woozy.fit.designsystem.ComponentGallery
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqSchemes
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.SchemePicker
import uk.woozy.fit.designsystem.SectionLabel
import uk.woozy.fit.designsystem.SegmentedChoice
import uk.woozy.fit.model.ThemeMode

/** Settings, GymMane style: search at the top, then Your app / You and targets / Data and help; each row opens its own page. */
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    scheme: String,
    onScheme: (String) -> Unit,
    frosted: Boolean,
    onFrosted: (Boolean) -> Unit,
    onBack: () -> Unit,
    onDesign: () -> Unit,
    onScale: () -> Unit,
    onHealth: () -> Unit,
    onBackup: () -> Unit,
    onProfile: () -> Unit,
    onWorkoutSettings: () -> Unit,
    onHqConnection: () -> Unit,
    onTargets: () -> Unit,
    db: uk.woozy.fit.data.db.HqFitDatabase? = null,
) {
    val c = HqTheme.colors
    var reportOpen by androidx.compose.runtime.remember { mutableStateOf(false) }
    if (reportOpen && db != null) ReportSheet(db) { reportOpen = false }
    // Tablet and desktop width: the same menu, back arrow and cards as HQ and the desktop.
    val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 840
    var open by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(if (wide) "general" else "") }
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    androidx.activity.compose.BackHandler((open.isNotEmpty() && !wide) || query.isNotEmpty()) { if (open.isNotEmpty()) open = "" else query = "" }
    val titles = mapOf("general" to "Appearance", "notifications" to "Notifications", "advanced" to "About", "home" to "Home", "account" to "Account and sync", "menu" to "Sections and menu")

    // Every row Settings can show, with extra words so search finds the setting inside each page.
    data class Entry(val group: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val title: String, val sub: String, val words: String, val go: () -> Unit)
    val entries = listOf(
        Entry("You", Icons.Rounded.Person, "Profile", "Picture, name, sex, age, height, activity", "name picture photo avatar height age sex activity you", onProfile),
        Entry("You", Icons.Rounded.Flag, "Targets", "Energy, macros, steps, water, nutrients", "calories kcal energy macros protein carbs fat fibre steps water nutrients goals", onTargets),
        Entry("You", Icons.Rounded.MonitorWeight, "Scale and weight", "Pair your scale, type a weight, reminder", "scale pair bluetooth weight weigh-in body fat kamtron", onScale),
        Entry("You", Icons.Rounded.Backup, "Account and sync", "Google Drive sign-in", "account sync google drive sign in sign out backup hq", { open = "account" }),
        Entry("Pages", Icons.Rounded.Menu, "Sections and menu", "Which tab Fit opens on", "sections menu start open tab last today train diary profile", { open = "menu" }),
        Entry("Pages", Icons.Rounded.SwapVert, "Home", "Which cards show on Today, and their order", "home today cards order rearrange hide show tiles more preview", { open = "home" }),
        Entry("App", androidx.compose.material.icons.Icons.Rounded.Notifications, "Notifications", "Sunday check-in, weigh-in reminder", "reminder check-in sunday weigh-in alert", { open = "notifications" }),
        Entry("App", Icons.Rounded.Palette, "Appearance", "Light or dark, colour scheme", "theme dark light system colour color scheme frosted glass look effects reduce motion animation blur", { open = "general" }),
        Entry("App", Icons.Rounded.FitnessCenter, "Workout", "Rest, weight step, countdown, bar", "rest timer weight step countdown get ready barbell bar plates keypad warm-up steps", onWorkoutSettings),
        Entry("Data and help", Icons.Rounded.FavoriteBorder, "Health Connect", "Permissions, steps, sleep, sync", "health connect samsung watch steps sleep sync permissions", onHealth),
        Entry("Data and help", Icons.Rounded.Backup, "Backup, restore and import", "Encrypted backups, CSV export, Cronometer import", "backup restore export csv import cronometer everfit drive", onBackup),
        Entry("Data and help", androidx.compose.material.icons.Icons.Rounded.Description, "Training report", "Your training as a PDF", "report pdf print share coach summary strength", { reportOpen = true }),
        Entry("Data and help", Icons.Rounded.Link, "HQ connection", "What HQ can read from this app", "hq connection widget desktop share", onHqConnection),
        Entry("Data and help", Icons.Rounded.Palette, "About", "Version and socials", "about version socials instagram youtube design components gallery", { open = "advanced" }),
    )

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        if (wide) androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            androidx.compose.foundation.layout.Box(
                Modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c.track).tickable(role = androidx.compose.ui.semantics.Role.Button) { onBack() },
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) { androidx.compose.material3.Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = c.ink, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(14.dp))
            HqText("Settings", 40.sp, FontWeight.ExtraBold)
        } else Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            BackBar(titles[open] ?: "Settings", { if (open.isNotEmpty()) open = "" else onBack() })
        }
        androidx.compose.foundation.layout.Row(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = if (wide) 24.dp else 0.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
        if (wide) {
            Column(Modifier.width(330.dp).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) { HqCard(Modifier.fillMaxWidth(), cornerRadius = if (wide) 28.dp else null) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SettingsSearch(query, { query = it }, c)
                val q = query.trim().lowercase()
                val list = if (q.isEmpty()) entries else entries.filter { e -> q.split(' ').filter { it.isNotBlank() }.all { w -> "${e.title} ${e.sub} ${e.words}".lowercase().contains(w) } }
                if (list.isEmpty()) HqText("Nothing matches \u201c$query\u201d.", 14.sp, color = c.muted, modifier = Modifier.padding(8.dp))
                list.groupBy { it.group }.forEach { (group, rows) ->
                    HqText(group.uppercase(), 12.sp, FontWeight.SemiBold, c.muted, letterSpacing = 1.sp, modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 2.dp))
                    rows.forEach { e ->
                        val on = when (e.title) { "Appearance" -> open == "general"; "Notifications" -> open == "notifications"; "Home" -> open == "home"; "About" -> open == "advanced"; "Account and sync" -> open == "account"; "Sections and menu" -> open == "menu"; else -> false }
                        val onAccent = if (c.primary.luminance() > 0.5f) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White
                        androidx.compose.foundation.layout.Row(
                            Modifier.fillMaxWidth().height(44.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp)).background(if (on) c.primary else androidx.compose.ui.graphics.Color.Transparent)
                                .tickable(role = androidx.compose.ui.semantics.Role.Button) { query = ""; e.go() }.padding(horizontal = 12.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            androidx.compose.material3.Icon(e.icon, contentDescription = null, tint = if (on) onAccent else c.muted, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            HqText(e.title, 15.sp, FontWeight.Medium, if (on) onAccent else c.ink, maxLines = 1)
                        }
                    }
                }
            } } }
        }
        Column(
            Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(start = if (wide) 0.dp else 16.dp, end = if (wide) 0.dp else 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (open.isEmpty() && !wide) {
                // The same search pill as Exercises (and HQ), with room under the title.
                androidx.compose.foundation.layout.Spacer(Modifier.height(4.dp))
                androidx.compose.foundation.layout.Row(
                    Modifier.fillMaxWidth().height(48.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).background(c.track).padding(horizontal = 16.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Search, contentDescription = null, tint = c.muted, modifier = Modifier.size(20.dp))
                    androidx.compose.foundation.layout.Spacer(Modifier.width(10.dp))
                    androidx.compose.foundation.layout.Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) HqText("Search settings", 15.sp, color = c.muted)
                        androidx.compose.foundation.text.BasicTextField(
                            value = query, onValueChange = { query = it }, singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(color = c.ink, fontSize = 15.sp),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(c.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (query.isNotEmpty()) androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Close, contentDescription = "Clear search", tint = c.muted,
                        modifier = Modifier.size(32.dp).clip(androidx.compose.foundation.shape.CircleShape).tickable(role = androidx.compose.ui.semantics.Role.Button) { query = "" }.padding(6.dp))
                }
                val q = query.trim().lowercase()
                if (q.isNotEmpty()) {
                    val hits = entries.filter { e -> q.split(' ').filter { it.isNotBlank() }.all { w -> "${e.title} ${e.sub} ${e.words}".lowercase().contains(w) } }
                    if (hits.isEmpty()) HqText("Nothing matches \u201c$query\u201d.", 14.sp, color = c.muted, modifier = Modifier.padding(8.dp))
                    else HqCard(Modifier.fillMaxWidth(), cornerRadius = if (wide) 28.dp else null) { Column { hits.forEach { e -> ListRow(e.icon, e.title, "${e.group} \u00b7 ${e.sub}", onClick = { query = ""; e.go() }) } } }
                } else {
                    entries.groupBy { it.group }.forEach { (group, rows) ->
                        HqText(group.uppercase(), 12.sp, FontWeight.SemiBold, c.muted, letterSpacing = 1.sp, modifier = Modifier.padding(start = 4.dp, top = 8.dp))
                        HqCard(Modifier.fillMaxWidth(), cornerRadius = if (wide) 28.dp else null) { Column { rows.forEach { e -> ListRow(e.icon, e.title, e.sub, onClick = e.go) } } }
                    }
                    HqCard(Modifier.fillMaxWidth(), cornerRadius = if (wide) 28.dp else null) { AboutBlock("Woozy Fit", "hq-fit") }
                }
            }
            if (open == "general" && wide) TwoCols {
                HqCard(Modifier.fillMaxWidth(), cornerRadius = if (wide) 28.dp else null) {
                    Column(Modifier.padding(if (wide) 22.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HqText("Theme", if (wide) 20.sp else 17.sp, if (wide) FontWeight.Bold else FontWeight.SemiBold)
                        HqText("Appearance", 13.sp, FontWeight.Medium, c.muted)
                        val modes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
                        SegmentedChoice(options = listOf("Match phone", "Light", "Dark"), selectedIndex = modes.indexOf(themeMode).coerceAtLeast(0), onSelect = { onThemeMode(modes[it]) })
                        val look = (LocalContext.current.applicationContext as uk.woozy.fit.HqFitApplication).container.themeSettings
                        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            HqText("Reduce motion", 15.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            uk.woozy.fit.designsystem.HapticSwitch(checked = uk.woozy.fit.designsystem.ReduceEffects.on, onCheckedChange = { on -> uk.woozy.fit.designsystem.ReduceEffects.on = on; look.reduceEffects = on; look.markChanged() })
                        }
                    HqText("Text size", 13.sp, FontWeight.Medium, c.muted)
                    val tset = (LocalContext.current.applicationContext as uk.woozy.fit.HqFitApplication).container.themeSettings
                    SegmentedChoice(options = listOf("Normal", "Large"), selectedIndex = if (uk.woozy.fit.designsystem.TextSize.large) 1 else 0,
                        onSelect = { val on = it == 1; tset.textLarge = on; uk.woozy.fit.designsystem.TextSize.large = on })
                    }
                }
                HqCard(Modifier.fillMaxWidth(), cornerRadius = if (wide) 28.dp else null) {
                    Column(Modifier.padding(if (wide) 22.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HqText("Colour scheme", if (wide) 20.sp else 17.sp, if (wide) FontWeight.Bold else FontWeight.SemiBold)
                        SchemePicker(selectedKey = if (frosted) HqSchemes.FROSTED_KEY else scheme, onSelect = { k -> if (k == HqSchemes.FROSTED_KEY) onFrosted(true) else { onFrosted(false); onScheme(k) } })
                    }
                }
            }
            if (open == "general" && !wide) HqCard(Modifier.fillMaxWidth(), cornerRadius = if (wide) 28.dp else null) {
                Column(Modifier.padding(if (wide) 22.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Same words and order as HQ and the desktop: the look syncs across all three.
                    HqText("Appearance", 13.sp, FontWeight.Medium, c.muted)
                    val modes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
                    SegmentedChoice(
                        options = listOf("Match phone", "Light", "Dark"),
                        selectedIndex = modes.indexOf(themeMode).coerceAtLeast(0),
                        onSelect = { onThemeMode(modes[it]) },
                    )
                    // Still background, solid glass, pages fade (GymMane's Saver). Shared with HQ and the desktop.
                    val look = (LocalContext.current.applicationContext as uk.woozy.fit.HqFitApplication).container.themeSettings
                    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        HqText("Reduce motion", 16.sp, FontWeight.Medium, modifier = Modifier.weight(1f))
                        uk.woozy.fit.designsystem.HapticSwitch(checked = uk.woozy.fit.designsystem.ReduceEffects.on, onCheckedChange = { on -> uk.woozy.fit.designsystem.ReduceEffects.on = on; look.reduceEffects = on; look.markChanged() })
                    }
                    HqText("Text size", 13.sp, FontWeight.Medium, c.muted)
                    val tset = (LocalContext.current.applicationContext as uk.woozy.fit.HqFitApplication).container.themeSettings
                    SegmentedChoice(options = listOf("Normal", "Large"), selectedIndex = if (uk.woozy.fit.designsystem.TextSize.large) 1 else 0,
                        onSelect = { val on = it == 1; tset.textLarge = on; uk.woozy.fit.designsystem.TextSize.large = on })
                    HqText("Colour scheme", 13.sp, FontWeight.Medium, c.muted)
                    SchemePicker(
                        selectedKey = if (frosted) HqSchemes.FROSTED_KEY else scheme,
                        onSelect = { k -> if (k == HqSchemes.FROSTED_KEY) onFrosted(true) else { onFrosted(false); onScheme(k) } },
                    )
                }
            }
            if (open == "notifications") HqCard(Modifier.fillMaxWidth(), cornerRadius = if (wide) 28.dp else null) {
                Column(Modifier.padding(if (wide) 22.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val context = LocalContext.current
                    var checkIn by remember { mutableStateOf(uk.woozy.fit.CheckInReminder.enabled(context)) }
                    val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
                    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            HqText("Sunday check-in reminder", 16.sp, FontWeight.Medium)
                            HqText("Sunday 18:00, at most once a day", 12.sp, color = c.muted)
                        }
                        uk.woozy.fit.designsystem.HapticSwitch(checked = checkIn, onCheckedChange = {
                            checkIn = it
                            uk.woozy.fit.CheckInReminder.setEnabled(context, it)
                            if (it && android.os.Build.VERSION.SDK_INT >= 33) ask.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        })
                    }
                    HqCardlessRows { ListRow(Icons.Rounded.MonitorWeight, "Weigh-in reminder", "Set the day and time in Scale and weight", onClick = onScale) }
                }
            }
            if (open == "account") HqCard(Modifier.fillMaxWidth(), cornerRadius = if (wide) 28.dp else null) {
                Column(Modifier.padding(if (wide) 22.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val context = LocalContext.current
                    var driveOn by remember { mutableStateOf(uk.woozy.fit.DriveAuth.enabled(context)) }
                    var driveMsg by remember { mutableStateOf<String?>(null) }
                    HqText("Google Drive", if (wide) 20.sp else 17.sp, if (wide) FontWeight.Bold else FontWeight.SemiBold)
                    HqText(if (driveOn) "Signed in. Backups and HQ sync use your Drive." else "Not signed in.", 13.sp, color = c.muted)
                    driveMsg?.let { HqText(it, 13.sp, color = c.muted) }
                    uk.woozy.fit.designsystem.HqPillButton(if (driveOn) "Sign out of Drive" else "Sign in to Drive", style = uk.woozy.fit.designsystem.PillStyle.Outline, onClick = {
                        if (driveOn) { uk.woozy.fit.DriveAuth.signOut(context); driveOn = false; driveMsg = null }
                        else uk.woozy.fit.DriveAuth.signIn(context) { ok, msg -> driveOn = ok; driveMsg = if (ok) null else msg }
                    })
                }
            }
            if (open == "menu") HqCard(Modifier.fillMaxWidth(), cornerRadius = if (wide) 28.dp else null) {
                Column(Modifier.padding(if (wide) 22.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val context = LocalContext.current
                    val prefs = remember { context.getSharedPreferences("display", android.content.Context.MODE_PRIVATE) }
                    val keys = listOf("today", "train", "diary", "profile", "last")
                    var start by remember { mutableStateOf(prefs.getString("start_tab", "today") ?: "today") }
                    HqText("Start page", if (wide) 20.sp else 17.sp, if (wide) FontWeight.Bold else FontWeight.SemiBold)
                    var menuOpen by remember { mutableStateOf(false) }
                    val names = listOf("Today", "Train", "Diary", "Profile", "Last used")
                    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        HqText("Open", 15.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        androidx.compose.foundation.layout.Box {
                            androidx.compose.foundation.layout.Row(
                                Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(c.track).border(1.dp, c.hairline, androidx.compose.foundation.shape.RoundedCornerShape(50))
                                    .tickable(role = androidx.compose.ui.semantics.Role.Button) { menuOpen = true }.padding(start = 16.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            ) {
                                HqText(names[keys.indexOf(start).coerceAtLeast(0)], 14.sp, FontWeight.Medium)
                                androidx.compose.material3.Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = c.muted, modifier = Modifier.size(20.dp).rotate(90f))
                            }
                            uk.woozy.fit.designsystem.GlassDropdownMenu(menuOpen, { menuOpen = false }) {
                                keys.forEachIndexed { i, k -> uk.woozy.fit.designsystem.GlassDropdownItem({ HqText(names[i], 15.sp, if (k == start) FontWeight.SemiBold else FontWeight.Normal) }) { start = k; prefs.edit().putString("start_tab", k).apply(); menuOpen = false } }
                            }
                        }
                    }
                }
            }
            if (open == "home") HomeCardsPage()
            if (open == "advanced") {
                HqCard(Modifier.fillMaxWidth(), cornerRadius = if (wide) 28.dp else null) { AboutBlock("Woozy Fit", "hq-fit") }
                HqCard(Modifier.fillMaxWidth(), cornerRadius = if (wide) 28.dp else null) {
                    Column(Modifier.padding(if (wide) 22.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HqText("What\u2019s new", if (wide) 20.sp else 17.sp, if (wide) FontWeight.Bold else FontWeight.SemiBold)
                        listOf(
                            "18 Dec" to "Settings in Pebble\u2019s proportions, with Account and sync and a choice of the tab Fit opens on.",
                            "17 Dec" to "New top bar on tablets, matching HQ and the desktop.",
                            "15 Dec" to "Nightly encrypted backups to Google Drive, with a recovery key.",
                        ).forEach { (d, t) ->
                            androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth()) {
                                HqText(d, 14.sp, FontWeight.SemiBold, c.muted, modifier = Modifier.width(56.dp))
                                HqText(t, 14.sp, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                // The component gallery is a build tool, so it is no longer listed here. onDesign stays for the route.
            }
        }
        }
    }
}

/** The settings search pill (same as the phone list), used in the wide menu. */
@Composable
private fun SettingsSearch(query: String, onQuery: (String) -> Unit, c: uk.woozy.fit.designsystem.HqColors) {
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth().height(48.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).background(c.track).padding(horizontal = 16.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Icon(Icons.Rounded.Search, contentDescription = null, tint = c.muted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        androidx.compose.foundation.layout.Box(Modifier.weight(1f)) {
            if (query.isEmpty()) HqText("Search settings", 15.sp, color = c.muted)
            androidx.compose.foundation.text.BasicTextField(
                value = query, onValueChange = onQuery, singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = c.ink, fontSize = 15.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(c.primary), modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) androidx.compose.material3.Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = c.muted,
            modifier = Modifier.size(32.dp).clip(androidx.compose.foundation.shape.CircleShape).tickable(role = androidx.compose.ui.semantics.Role.Button) { onQuery("") }.padding(6.dp))
    }
}

/** Cards in two columns: each card goes under whichever column is shorter. */
@Composable
internal fun TwoCols(gap: androidx.compose.ui.unit.Dp = 16.dp, content: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(content) { ms, c ->
        val g = gap.roundToPx(); val one = c.maxWidth < 700.dp.roundToPx()
        val w = (if (one) c.maxWidth else (c.maxWidth - g) / 2).coerceAtLeast(0)
        val hs = intArrayOf(0, 0)
        val placed = ms.map { m ->
            val k = if (one || hs[0] <= hs[1]) 0 else 1
            val p = m.measure(androidx.compose.ui.unit.Constraints.fixedWidth(w))
            val y = hs[k]; hs[k] += p.height + g
            Triple(p, k, y)
        }
        layout(c.maxWidth, (maxOf(hs[0], hs[1]) - g).coerceAtLeast(0)) { placed.forEach { (p, k, y) -> p.placeRelative(k * (w + g), y) } }
    }
}

/** Rows that already carry their own padding, shown inside a settings page card. */
@Composable
private fun HqCardlessRows(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 0.dp)) { content() }
}

/** The component gallery, scrollable. Same page CI screenshots. */
@Composable
fun DesignScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { BackBar("Design components", onBack) }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { ComponentGallery() }
    }
}

/** Your social links, shared by every Woozypictures app. Each opens in its own app when installed. */
val SOCIALS = listOf(
    "https://www.instagram.com/woozypictures/",
    "https://www.youtube.com/@WoozyPictures",
    "https://x.com/WoozyPictures",
)

/** About, identical in HQ and Woozy Fit: name, creator, version, socials, licence line. */
@Composable
fun AboutBlock(appName: String, repo: String) {
    val c = HqTheme.colors
    val context = LocalContext.current
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "" }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HqText(appName, 16.sp, FontWeight.SemiBold)
        HqText("Created by Woozypictures", 14.sp)
        HqText("App version: $version", 14.sp, color = c.muted)
        SOCIALS.forEach { url ->
            HqText(
                url, 14.sp, FontWeight.Medium, c.primary,
                modifier = Modifier.fillMaxWidth().tickable(role = androidx.compose.ui.semantics.Role.Button) {
                    runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }.padding(vertical = 6.dp),
            )
        }
        HqText(
            "Licence AGPL-3.0 \u00b7 source at github.com/Woozypictures/$repo", 13.sp, color = c.muted,
            modifier = Modifier.fillMaxWidth().tickable(role = androidx.compose.ui.semantics.Role.Button) {
                runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/Woozypictures/$repo")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }.padding(vertical = 4.dp),
        )
        HqText("Your data stays with you.", 13.sp, color = c.muted)
    }
}

/**
 * Settings > Home (GymMane style): a live mini preview of Today on the left, and the cards to show, hide and move
 * on the right (or below on a phone). Changes save straight away and show next time Today opens.
 */
@Composable
private fun HomeCardsPage() {
    val c = HqTheme.colors
    val context = LocalContext.current
    val prefs = rememberCardPrefs("today", TODAY_CARDS)
    var tiles by remember { mutableStateOf(showTodayTiles(context)) }
    val shown = prefs.order.filter { it !in prefs.hidden }
    val heights = mapOf("workout" to 46, "energy" to 34, "nutrients" to 22, "water" to 18, "steps" to 18, "tasks" to 26, "checkin" to 24)
    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        // Mini phone with the cards as blocks, in order.
        Column(
            Modifier.width(118.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp))
                .background(c.page).border(1.dp, c.hairline, androidx.compose.foundation.shape.RoundedCornerShape(22.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            androidx.compose.foundation.layout.Box(Modifier.width(52.dp).height(8.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp)).background(c.ink.copy(alpha = 0.7f)))
            shown.forEach { k ->
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxWidth().height((heights[k] ?: 20).dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(7.dp))
                        .background(if (k == "workout") c.primary.copy(alpha = 0.55f) else c.card),
                )
            }
            if (tiles) androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { androidx.compose.foundation.layout.Box(Modifier.weight(1f).height(18.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(5.dp)).background(c.primary.copy(alpha = 0.25f))) }
            }
            Spacer(Modifier.height(10.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            HqText("Home cards", 13.sp, FontWeight.SemiBold, c.muted)
            prefs.order.forEachIndexed { i, k ->
                val on = k !in prefs.hidden
                androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    HqText(TODAY_CARD_NAMES[k] ?: k, 14.sp, FontWeight.Medium, if (on) c.ink else c.muted, Modifier.weight(1f), maxLines = 2)
                    androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.Rounded.KeyboardArrowUp, "Move ${TODAY_CARD_NAMES[k]} up", tint = if (i > 0) c.ink else c.track,
                        modifier = Modifier.size(32.dp).clip(androidx.compose.foundation.shape.CircleShape)
                            .tickable(enabled = i > 0, role = androidx.compose.ui.semantics.Role.Button) { prefs.saveOrder(prefs.order.toMutableList().apply { add(i - 1, removeAt(i)) }) }.padding(4.dp),
                    )
                    uk.woozy.fit.designsystem.HapticSwitch(checked = on, onCheckedChange = { prefs.saveHidden(if (it) prefs.hidden - k else prefs.hidden + k) })
                }
            }
            androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                HqText("More tiles at the bottom", 14.sp, FontWeight.Medium, modifier = Modifier.weight(1f))
                uk.woozy.fit.designsystem.HapticSwitch(checked = tiles, onCheckedChange = { tiles = it; setShowTodayTiles(context, it) })
            }
        }
    }
    HqText("You can also long-press a card on Today to drag it.", 12.sp, color = c.muted)
}
