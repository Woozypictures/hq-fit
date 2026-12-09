package uk.woozy.fit.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.data.db.JournalEntryEntity
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqPillButton
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.PillStyle
import uk.woozy.fit.designsystem.tickable
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Journal (GymMane's): a month calendar with a dot on days that have notes, the chosen day's notes below, and + to
 * write one. Months slide sideways with the arrows.
 */
@Composable
fun JournalScreen(db: HqFitDatabase, onBack: () -> Unit, onOpen: (Long) -> Unit, onNew: (String) -> Unit) {
    val c = HqTheme.colors
    val today = LocalDate.now()
    var day by rememberSaveable { mutableStateOf(today.toString()) }
    val picked = LocalDate.parse(day)
    var month by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    val ym = YearMonth.parse(month)
    val flow = remember(db, ym) { db.journal().observeBetween(ym.atDay(1).toString(), ym.atEndOfMonth().toString()) }
    val notes by flow.collectAsState(initial = emptyList())
    val dayFlow = remember(db, day) { db.journal().observeBetween(day, day) }
    val dayNotes by dayFlow.collectAsState(initial = emptyList())
    val noteDays = notes.map { it.date }.toSet()

    Column(Modifier.fillMaxSize().verticalScroll(rememberKeptScroll()).statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { BackBar("Journal", onBack) }
            Box(Modifier.size(48.dp).clip(CircleShape).background(c.primary).tickable(onClickLabel = "New note") { onNew(day) }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Add, contentDescription = "New note", tint = c.onPrimary, modifier = Modifier.size(24.dp))
            }
        }
        HqText(if (notes.isEmpty()) "No notes this month" else "${notes.size} note${if (notes.size == 1) "" else "s"} this month", 14.sp, color = c.muted)
        HqCard(Modifier.fillMaxWidth().riseIn("journal:cal", 0)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundIcon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous month") { month = ym.minusMonths(1).toString() }
                    HqText(ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.UK)), 17.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    RoundIcon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month") { month = ym.plusMonths(1).toString() }
                }
                Row(Modifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { HqText(it, 12.sp, color = c.muted, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                }
                AnimatedContent(
                    targetState = ym,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(spring(dampingRatio = 0.86f, stiffness = 420f)) { it * dir / 3 } + fadeIn())
                            .togetherWith(slideOutHorizontally(spring(dampingRatio = 0.86f, stiffness = 420f)) { -it * dir / 3 } + fadeOut())
                    },
                    label = "month",
                ) { m ->
                    val lead = m.atDay(1).dayOfWeek.value - 1
                    val cells = lead + m.lengthOfMonth()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        (0 until (cells + 6) / 7).forEach { w ->
                            Row(Modifier.fillMaxWidth()) {
                                (0 until 7).forEach { k ->
                                    val n = w * 7 + k - lead + 1
                                    Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp), contentAlignment = Alignment.Center) {
                                        if (n in 1..m.lengthOfMonth()) {
                                            val d = m.atDay(n)
                                            val on = d == picked
                                            Column(
                                                Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                                                    .then(if (on) Modifier.background(c.primary) else if (d == today) Modifier.border(1.5.dp, c.primary, RoundedCornerShape(12.dp)) else Modifier)
                                                    .tickable(onClickLabel = d.format(DateTimeFormatter.ofPattern("d MMMM", Locale.UK))) { day = d.toString() },
                                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                                            ) {
                                                HqText(n.toString(), 15.sp, if (on || d == today) FontWeight.Bold else FontWeight.Normal, if (on) c.onPrimary else c.ink)
                                                Box(Modifier.size(5.dp).clip(CircleShape).background(if (d.toString() in noteDays) (if (on) c.onPrimary else c.primary) else androidx.compose.ui.graphics.Color.Transparent))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                HqText(if (picked == today) "TODAY" else picked.format(DateTimeFormatter.ofPattern("EEEE", Locale.UK)).uppercase(Locale.UK), 12.sp, FontWeight.SemiBold, c.muted, letterSpacing = 1.sp)
                HqText(picked.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.UK)), 14.sp, color = c.muted)
            }
            HqPillButton("Note on this day", onClick = { onNew(day) }, style = PillStyle.Tonal)
        }
        if (dayNotes.isEmpty()) {
            HqCard(Modifier.fillMaxWidth()) { HqText("Nothing written on this day", 15.sp, color = c.muted, modifier = Modifier.padding(18.dp)) }
        } else dayNotes.forEachIndexed { i, n ->
            HqCard(Modifier.fillMaxWidth().riseIn("journal:n${n.id}", i), onClick = { onOpen(n.id) }) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (n.title.isNotBlank()) HqText(n.title, 16.sp, FontWeight.SemiBold, maxLines = 1)
                    if (n.body.isNotBlank()) HqText(n.body, 14.sp, color = c.muted, maxLines = 3)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val c = HqTheme.colors
    Box(Modifier.size(40.dp).clip(CircleShape).background(c.track).tickable(onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = label, tint = c.ink, modifier = Modifier.size(22.dp))
    }
}

/** Writing a note: a title and the text, saved when you leave. Empty notes are not kept. */
@Composable
fun JournalEditScreen(db: HqFitDatabase, id: Long?, date: String, onBack: () -> Unit) {
    val c = HqTheme.colors
    val scope = rememberCoroutineScope()
    var loaded by remember { mutableStateOf(id == null) }
    var row by remember { mutableStateOf<JournalEntryEntity?>(null) }
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(id) {
        if (id != null) db.journal().get(id)?.let { row = it; title = it.title; body = it.body }
        loaded = true
    }
    fun save(then: () -> Unit) {
        scope.launch {
            val now = System.currentTimeMillis()
            val r = row
            when {
                title.isBlank() && body.isBlank() -> if (r != null) db.journal().delete(r.id)
                r == null -> db.journal().insert(JournalEntryEntity(date = date, title = title.trim(), body = body.trim(), createdMs = now, updatedMs = now))
                else -> db.journal().update(r.copy(title = title.trim(), body = body.trim(), updatedMs = now))
            }
            then()
        }
    }
    androidx.activity.compose.BackHandler { save(onBack) }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { BackBar(LocalDate.parse(date).format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK)), { save(onBack) }) }
            if (row != null) HqPillButton("Delete", onClick = { scope.launch { row?.let { db.journal().delete(it.id) }; onBack() } }, style = PillStyle.Outline)
        }
        if (!loaded) return@Column
        BasicTextField(
            title, { title = it }, singleLine = true,
            textStyle = TextStyle(color = c.ink, fontSize = 24.sp, fontWeight = FontWeight.Bold),
            cursorBrush = SolidColor(c.primary),
            decorationBox = { inner -> Box { if (title.isEmpty()) HqText("Title", 24.sp, FontWeight.Bold, c.muted); inner() } },
            modifier = Modifier.fillMaxWidth(),
        )
        BasicTextField(
            body, { body = it },
            textStyle = TextStyle(color = c.ink, fontSize = 17.sp, lineHeight = 26.sp),
            cursorBrush = SolidColor(c.primary),
            decorationBox = { inner -> Box { if (body.isEmpty()) HqText("How did it go?", 17.sp, color = c.muted); inner() } },
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
    }
}
