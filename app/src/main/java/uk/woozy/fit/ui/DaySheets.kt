package uk.woozy.fit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.formatOne
import uk.woozy.fit.designsystem.formatWhole
import uk.woozy.fit.designsystem.tickable
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Small per-day notes kept on the phone: the weekly workout goal, and past days with no logged workout marked as
 * trained (not logged), rest, ill or away, so the week reads honestly.
 */
object DayPrefs {
    private fun p(c: android.content.Context) = c.getSharedPreferences("days", android.content.Context.MODE_PRIVATE)
    var tick by mutableIntStateOf(0)
        private set
    fun weeklyGoal(c: android.content.Context): Int = p(c).getInt("weekly_goal", 0)
    fun setWeeklyGoal(c: android.content.Context, n: Int) { p(c).edit().putInt("weekly_goal", n).apply(); tick++ }
    fun note(c: android.content.Context, day: LocalDate): String? = p(c).getString("d_$day", null)
    fun setNote(c: android.content.Context, day: LocalDate, v: String?) { p(c).edit().apply { if (v == null) remove("d_$day") else putString("d_$day", v) }.apply(); tick++ }
    /** Days in this week marked "trained, not logged" (they count as done). */
    fun trainedIn(c: android.content.Context, monday: LocalDate): Set<String> =
        (0..6).map { monday.plusDays(it.toLong()) }.filter { note(c, it) == TRAINED }.map { it.toString() }.toSet()
    const val TRAINED = "trained"
    val REASONS = listOf(TRAINED to "Trained, not logged", "rest" to "Rest day", "ill" to "Ill", "away" to "Away")
}

/** A past day with nothing logged: say why, so the streak and the week stay honest. */
@Composable
fun PastDaySheet(day: LocalDate, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val c = HqTheme.colors
    var pick by remember { mutableStateOf(DayPrefs.note(ctx, day)) }
    SheetDialog(
        onDismissRequest = onClose,
        title = day.format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMM", Locale.UK)),
        message = "No workout logged. What happened?",
        confirm = "Save", onConfirm = { DayPrefs.setNote(ctx, day, pick); onClose() },
        dismiss = if (DayPrefs.note(ctx, day) != null) "Clear" else "Cancel",
        onDismiss = { if (DayPrefs.note(ctx, day) != null) DayPrefs.setNote(ctx, day, null); onClose() },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DayPrefs.REASONS.forEach { (k, label) ->
                val on = pick == k
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (on) c.primary else c.track)
                        .tickable(role = Role.RadioButton) { pick = k }.padding(horizontal = 18.dp, vertical = 14.dp),
                ) { HqText(label, 15.sp, FontWeight.Medium, if (on) c.onPrimary else c.ink) }
            }
        }
    }
}

/** How many days a week you aim to train, with a stepper (GymMane's weekly goal). */
@Composable
fun WeeklyGoalSheet(current: Int, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val c = HqTheme.colors
    var n by remember { mutableIntStateOf(current.coerceIn(1, 7)) }
    SheetDialog(onDismissRequest = onClose, title = "Weekly goal", message = "Days a week you aim to train.", confirm = "Done", onConfirm = { DayPrefs.setWeeklyGoal(ctx, n); onClose() }) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            listOf(-1, 1).forEach { d ->
                if (d == 1) HqText("$n", 44.sp, FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 28.dp))
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(c.track).tickable(role = Role.Button, onClickLabel = if (d < 0) "Fewer" else "More") { n = (n + d).coerceIn(1, 7) },
                    contentAlignment = Alignment.Center,
                ) { Icon(if (d < 0) Icons.Rounded.Remove else Icons.Rounded.Add, contentDescription = null, tint = c.ink) }
            }
        }
        HqText(if (n == 1) "1 day a week" else "$n days a week", 13.sp, color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

/** Steps in the app: today against the target and the last 7 days as bars, with Samsung Health one tap away. */
@Composable
fun StepsSheet(today: Long?, target: Int, onClose: () -> Unit, onSamsung: () -> Unit) {
    val ctx = LocalContext.current
    val c = HqTheme.colors
    val days by produceState<List<Pair<LocalDate, Long>>?>(null) {
        value = runCatching { uk.woozy.fit.health.HealthGateway(ctx.applicationContext).let { g -> if (g.available) g.stepsByDay(7) else emptyList() } }.getOrDefault(emptyList())
    }
    SheetDialog(
        onDismissRequest = onClose, title = "Steps",
        message = (today?.let { formatWhole(it.toDouble()) } ?: "-") + " of " + formatWhole(target.toDouble()) + " today",
        confirm = "Done", onConfirm = onClose, dismiss = "Open Samsung Health", onDismiss = { onClose(); onSamsung() },
    ) {
        val d = days
        if (d == null) Box(Modifier.fillMaxWidth().height(150.dp))
        else if (d.isEmpty()) HqText("Allow steps in Health Connect to see the week here.", 14.sp, color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        else {
            val top = (d.maxOf { it.second }.coerceAtLeast(target.toLong())).toFloat().coerceAtLeast(1f)
            val bar = c.primary; val track = c.track; val line = c.muted
            Canvas(Modifier.fillMaxWidth().height(130.dp)) {
                val w = size.width / d.size
                val goalY = size.height * (1f - target / top)
                d.forEachIndexed { i, (_, v) ->
                    val h = size.height * (v / top)
                    val x = i * w + w * 0.2f
                    drawRoundRect(track, Offset(x, 0f), Size(w * 0.6f, size.height), CornerRadius(10f))
                    drawRoundRect(if (v >= target) bar else bar.copy(alpha = 0.55f), Offset(x, size.height - h), Size(w * 0.6f, h), CornerRadius(10f))
                }
                drawLine(line, Offset(0f, goalY), Offset(size.width, goalY), strokeWidth = 2f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                d.forEach { (day, v) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        HqText(day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.UK), 12.sp, FontWeight.Medium, c.muted)
                        HqText(if (v >= 1000) formatOne(v / 1000.0) + "k" else "$v", 11.sp, color = c.muted)
                    }
                }
            }
            val avg = d.sumOf { it.second } / d.size
            HqText("7-day average ${formatWhole(avg.toDouble())}", 13.sp, color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        }
    }
}
