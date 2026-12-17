package uk.woozy.fit.ui

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uk.woozy.fit.data.Muscles
import uk.woozy.fit.data.db.HqFitDatabase
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.SegmentedChoice

/** Secondary muscles from the bundled catalogue, read once. */
object MuscleCatalog {
    @Volatile private var map: Map<String, List<String>>? = null
    fun get(context: android.content.Context): Map<String, List<String>> =
        map ?: synchronized(this) { map ?: runCatching { Muscles.secondaries(context.assets.open("exercises.tsv").bufferedReader()) }.getOrDefault(emptyMap()).also { map = it } }
    @Volatile private var main: Map<String, String>? = null
    /** Each exercise's main muscle (exercises.tsv, fifth column), for pictures drawn from the name alone. */
    fun primary(context: android.content.Context): Map<String, String> =
        main ?: synchronized(this) {
            main ?: runCatching {
                context.assets.open("exercises.tsv").bufferedReader().readLines().mapNotNull { l ->
                    val p = l.split('\t'); if (p.size > 4) p[1].trim().lowercase() to p[4].trim() else null
                }.toMap()
            }.getOrDefault(emptyMap()).also { main = it }
        }
}

private class MuscleData(val week: Muscles.Load, val month: Muscles.Load)

/**
 * Progress card: front and back body coloured by training. Week and 30 days colour by working sets against the
 * 10-a-week guide; Recovery colours what was worked in the last 72 hours (darkest = just trained).
 */
@Composable
fun MuscleCard(db: HqFitDatabase) {
    val c = HqTheme.colors
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val data by produceState<MuscleData?>(null, db) {
        value = withContext(Dispatchers.IO) {
            val sec = MuscleCatalog.get(context)
            val now = System.currentTimeMillis()
            MuscleData(Muscles.load(db, now - 7 * 86_400_000L, sec), Muscles.load(db, now - 30 * 86_400_000L, sec))
        }
    }
    HqCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SegmentedChoice(options = listOf("Week", "30 days", "Recovery"), selectedIndex = tab, onSelect = { tab = it })
            val d = data
            if (d == null) { Box(Modifier.fillMaxWidth().height(220.dp)); return@Column }
            val now = System.currentTimeMillis()
            val load = if (tab == 1) d.month else d.week
            val full = if (tab == 1) Muscles.WEEK_FULL * 30 / 7 else Muscles.WEEK_FULL
            val values: Map<String, Float> = if (tab == 2) {
                d.week.lastHit.mapValues { (_, at) -> (1f - (now - at) / (72f * 3_600_000f)).coerceIn(0f, 1f) }
            } else load.sets.mapValues { (_, v) -> (v / full).toFloat().coerceIn(0f, 1f) }
            val hot = if (tab == 2) c.warn else c.primary
            // The lines below say the same in words, so the drawing itself is skipped by screen readers.
            BodyMap(values, hot, Modifier.fillMaxWidth().aspectRatio(1.3f).clearAndSetSemantics { })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                HqText("Front", 12.sp, color = c.muted); HqText("Back", 12.sp, color = c.muted)
            }
            // Key: what the shading means on this view. Same as HQ and the desktop.
            Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HqText(if (tab == 2) "Rested" else "None", 12.sp, color = c.muted)
                Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(50)).background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(c.track, androidx.compose.ui.graphics.lerp(c.track, hot, 0.25f), hot))))
                HqText(when (tab) { 0 -> "10+ sets"; 1 -> "10+ sets a week"; else -> "Just trained" }, 12.sp, color = c.muted)
            }
            // GymMane's "Falling behind": muscles you usually train (3+ sets a week over 30 days) that have had less than
            // half their usual this week.
            if (tab == 0 && d.week.workouts > 0) {
                val behind = d.month.sets.filter { (k, v) -> val usual = v * 7 / 30; usual >= 3 && (d.week.sets[k] ?: 0.0) < usual / 2 }
                    .keys.mapNotNull { Muscles.NAMES[it] }
                if (behind.isNotEmpty()) HqText("Falling behind: " + behind.joinToString(", ").lowercase().replaceFirstChar { it.uppercase() }, 14.sp, FontWeight.SemiBold, c.warn)
            }
            if (tab == 2) {
                val recovering = d.week.lastHit.filter { now - it.value < 48 * 3_600_000L }.keys.sortedByDescending { d.week.lastHit[it] }.map { Muscles.NAMES[it] ?: it }
                HqText(if (recovering.isEmpty()) "Everything is rested." else "Recovering: " + recovering.joinToString(", ").lowercase().replaceFirstChar { it.uppercase() }, 14.sp, FontWeight.SemiBold)
            } else {
                if (load.workouts == 0) {
                    HqText(if (tab == 0) "No workouts in the last 7 days." else "No workouts in the last 30 days.", 14.sp, color = c.muted)
                } else {
                    val behind = Muscles.behind(load, if (tab == 1) 30.0 / 7 else 1.0).map { Muscles.NAMES[it] ?: it }
                    if (behind.isNotEmpty()) HqText("Falling behind: " + behind.joinToString(", ").lowercase(), 14.sp, FontWeight.SemiBold, c.warn)
                    else HqText("Every main muscle is getting work.", 14.sp, FontWeight.SemiBold, c.ok)
                    val rows = load.sets.filter { it.value > 0 }.toList().sortedByDescending { it.second }
                    val max = maxOf(full, rows.maxOfOrNull { it.second } ?: 0.0)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        rows.forEach { (k, v) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                HqText(Muscles.NAMES[k] ?: k, 13.sp, modifier = Modifier.width(92.dp))
                                Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.track)) {
                                    Box(Modifier.fillMaxWidth((v / max).toFloat().coerceIn(0.03f, 1f)).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(c.primary))
                                }
                                HqText(if (v % 1.0 == 0.0) v.toInt().toString() else String.format(java.util.Locale.UK, "%.1f", v), 13.sp, color = c.muted, modifier = Modifier.padding(start = 10.dp).width(34.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Front and back figures side by side, the same shapes as HQ and the desktop (BodyShapes.kt). */
@Composable
fun BodyMap(values: Map<String, Float>, hot: Color, modifier: Modifier = Modifier) {
    val c = HqTheme.colors
    val base = c.track
    val skin = lerp(c.card, c.track, 0.5f)
    Canvas(modifier) { drawBodyMap(values, hot, skin, base, c.card) }
}
