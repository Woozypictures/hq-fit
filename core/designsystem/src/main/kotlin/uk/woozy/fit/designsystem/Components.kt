package uk.woozy.fit.designsystem

import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import java.util.Locale

/** Whole number with thousands separators, UK style: 2,297. */
fun formatWhole(value: Double): String = String.format(Locale.UK, "%,.0f", value)

/** One decimal place: 87.4. */
fun formatOne(value: Double): String = String.format(Locale.UK, "%,.1f", value)

// ---------------------------------------------------------------- cards

/** White card, 16 dp corners. */
@Composable
fun HqCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: androidx.compose.ui.unit.Dp? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = HqTheme.colors
    val shape = RoundedCornerShape(cornerRadius ?: if (c.flat) 22.dp else 18.dp)
    val frosted = LocalFrosted.current
    val base = if (c.flat && !frosted) {
        modifier.clip(shape).background(c.card)
    } else if (frosted) {
        // Frosted glass scheme: cards are solid and crisp (glass is kept for navigation only, as Apple advises).
        modifier.clip(shape).background(Color(0xFF3A3A3A)).border(1.dp, Color.White.copy(alpha = 0.10f), shape)
    } else {
        modifier.clip(shape).background(c.card).border(1.dp, c.hairline, shape)
    }
    Column(modifier = if (onClick != null) base.pressable(onClick = onClick) else base, content = content)
}

/** Everfit's blue gradient card, used for today's workout. */
@Composable
fun GradientCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = HqTheme.colors
    // The waves and circles breathe very slowly (a 14 second loop), still when reduce motion is on.
    val still = rememberReduceMotion()
    val phase = if (still) null else androidx.compose.animation.core.rememberInfiniteTransition(label = "card")
        .animateFloat(0f, (2 * Math.PI).toFloat(), androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(14_000, easing = androidx.compose.animation.core.LinearEasing)), label = "phase")
    val base = modifier
        .clip(RoundedCornerShape(if (c.flat) 22.dp else 18.dp))
        .background(Brush.linearGradient(listOf(c.gradientStart, c.gradientEnd)))
        // A little texture, as on Everfit's top card: soft overlapping waves and circles.
        .drawBehind {
            val w = size.width
            val h = size.height
            val p = phase?.value ?: 0f
            val s1 = kotlin.math.sin(p); val c1 = kotlin.math.cos(p)
            val wave = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.45f, 0f)
                cubicTo(w * (0.62f + 0.04f * s1), h * (0.30f + 0.06f * c1), w * (0.80f - 0.03f * c1), h * (0.02f + 0.05f * s1), w, h * (0.34f + 0.05f * s1))
                lineTo(w, 0f)
                close()
            }
            drawPath(wave, Color.White.copy(alpha = 0.07f))
            val wave2 = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, h * 0.78f)
                cubicTo(w * 0.22f, h * (0.60f - 0.05f * c1), w * 0.48f, h * (1.00f + 0.04f * s1), w * 0.78f, h * (0.76f - 0.04f * s1))
                cubicTo(w * 0.90f, h * 0.68f, w * 0.96f, h * 0.70f, w, h * 0.66f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(wave2, Color.Black.copy(alpha = 0.07f))
            drawCircle(Color.White.copy(alpha = 0.06f), radius = h * (0.55f + 0.03f * s1), center = androidx.compose.ui.geometry.Offset(w * (0.92f - 0.02f * c1), h * (0.18f + 0.04f * s1)))
            drawCircle(Color.White.copy(alpha = 0.04f), radius = h * (0.32f + 0.03f * c1), center = androidx.compose.ui.geometry.Offset(w * (0.12f + 0.03f * s1), h * (0.95f - 0.04f * c1)))
        }
    Column(modifier = if (onClick != null) base.pressable(onClick = onClick) else base, content = content)
}

/** Full-width blue header with rounded bottom corners, for the workout screens. The caller adds status-bar padding. */
@Composable
fun GradientHeader(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = HqTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(Brush.linearGradient(listOf(c.gradientStart, c.gradientEnd))),
        content = content,
    )
}

// ---------------------------------------------------------------- text helpers

/** Letter-spaced capitals, as Everfit's workout titles ("F U L L B O D Y  A"). */
@Composable
fun SpacedTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = HqTheme.colors.ink,
    size: androidx.compose.ui.unit.TextUnit = 22.sp,
) {
    HqText(text.uppercase(), size, FontWeight.SemiBold, color, modifier, letterSpacing = 0.06.em)
}

/** Small caps label above a block. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    if (HqTheme.colors.flat) HqText(text, 14.sp, FontWeight.Medium, HqTheme.colors.muted, modifier)
    else HqText(text.uppercase(), 12.sp, FontWeight.SemiBold, HqTheme.colors.muted, modifier, letterSpacing = 0.04.em)
}

// ---------------------------------------------------------------- buttons

/**
 * Filled: the main action. Outline: a second action. Tonal: a small inline action (replaces plain text buttons).
 * Danger: a delete or other action that removes something.
 */
enum class PillStyle { Filled, Outline, OnGradient, Tonal, Danger }

/** Pill button: 48 dp tall, fully rounded. */
@Composable
fun HqPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PillStyle = PillStyle.Filled,
    enabled: Boolean = true,
) {
    val c = HqTheme.colors
    val background: Color
    val foreground: Color
    when (style) {
        PillStyle.Filled -> { background = c.primary; foreground = c.onPrimary }
        PillStyle.Outline -> { background = Color.Transparent; foreground = c.primary }
        PillStyle.OnGradient -> { background = c.onGradient; foreground = c.gradientStart }
        PillStyle.Tonal -> { background = c.primary.copy(alpha = 0.10f); foreground = c.primary }
        PillStyle.Danger -> { background = Color.Transparent; foreground = c.warn }
    }
    val outline = when (style) {
        PillStyle.Outline -> Modifier.border(1.5.dp, c.primary, CircleShape)
        PillStyle.Danger -> Modifier.border(1.5.dp, c.warn, CircleShape)
        else -> Modifier
    }
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(background)
            .then(outline)
            .pressable(enabled = enabled, onClick = onClick)
            .padding(horizontal = if (style == PillStyle.Tonal) 16.dp else 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        HqText(text, 15.sp, FontWeight.SemiBold, foreground, maxLines = 1)
    }
}

/**
 * The one chip used for picking among several options (meals, ranges, filters). Filled when chosen, a haptic tick on
 * tap, and announced as selected or not. Same shape and sizes as HQ's chip.
 */
@Composable
fun HqChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = HqTheme.colors
    val view = androidx.compose.ui.platform.LocalView.current
    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .background(if (selected) c.primary else c.track)
            .selectable(selected = selected, role = Role.RadioButton, onClick = { crispTick(view); onClick() })
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        HqText(text, 14.sp, FontWeight.SemiBold, if (selected) c.onPrimary else c.ink, maxLines = 1)
    }
}

/**
 * A row of segments with one thumb, worked like the nav pill: tap a segment, or hold the thumb and slide it. It
 * follows the finger, ticks as it crosses each segment, and springs into place on release.
 */
@Composable
fun DragSegments(
    count: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 48.dp,
    inset: androidx.compose.ui.unit.Dp = 4.dp,
    thumb: Color = HqTheme.colors.primary,
    outlined: Boolean = false,
    label: @Composable (index: Int, on: Boolean) -> Unit,
) {
    val c = HqTheme.colors
    val view = androidx.compose.ui.platform.LocalView.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val pos = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(selected.toFloat()) }
    var dragging by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val curSelected by androidx.compose.runtime.rememberUpdatedState(selected)
    val curOnSelect by androidx.compose.runtime.rememberUpdatedState(onSelect)
    androidx.compose.runtime.LaunchedEffect(selected) { if (!dragging) pos.animateTo(selected.toFloat(), WoozyTokens.Motion.pill) }
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier.fillMaxWidth().height(height).clip(CircleShape).background(c.track).padding(inset),
    ) {
        val seg = maxWidth / count
        val segPx = with(androidx.compose.ui.platform.LocalDensity.current) { seg.toPx() }
        val shown = kotlin.math.round(pos.value).toInt().coerceIn(0, count - 1)
        Box(
            Modifier.offset(x = seg * pos.value).width(seg).fillMaxHeight().clip(CircleShape).background(thumb)
                .then(if (outlined && !c.dark) Modifier.border(0.5.dp, c.ink.copy(alpha = 0.06f), CircleShape) else Modifier),
        )
        Row(
            Modifier.fillMaxSize().pointerInput(count, segPx) {
                var last = -1
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true; last = kotlin.math.round(pos.value).toInt() },
                    onDragEnd = {
                        val to = kotlin.math.round(pos.value).toInt().coerceIn(0, count - 1)
                        dragging = false
                        scope.launch { pos.animateTo(to.toFloat(), WoozyTokens.Motion.pill) }
                        if (to != curSelected) curOnSelect(to)
                    },
                    onDragCancel = { dragging = false; scope.launch { pos.animateTo(curSelected.toFloat(), WoozyTokens.Motion.pill) } },
                ) { change, dx ->
                    change.consume()
                    val next = (pos.value + dx / segPx).coerceIn(0f, (count - 1).toFloat())
                    scope.launch { pos.snapTo(next) }
                    val idx = kotlin.math.round(next).toInt()
                    if (idx != last) { last = idx; crispTick(view) }
                }
            },
        ) {
            for (i in 0 until count) {
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                        .selectable(selected = i == selected, role = Role.RadioButton, interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {
                            if (i != selected) { crispTick(view); onSelect(i) }
                        },
                    contentAlignment = Alignment.Center,
                ) { label(i, i == shown) }
            }
        }
    }
}

/** Two or three options in a row; the chosen one is filled blue. Used for the theme switch. Slides like the nav pill. */
@Composable
fun SegmentedChoice(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = HqTheme.colors
    DragSegments(options.size, selectedIndex, onSelect, modifier) { i, on ->
        HqText(options[i], 14.sp, FontWeight.SemiBold, if (on) c.onPrimary else c.muted, maxLines = 1)
    }
}

// ---------------------------------------------------------------- rings and bars

/** Progress ring with room for text in the middle. */
@Composable
fun HqRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    diameter: Dp = 88.dp,
    stroke: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val track = HqTheme.colors.track
    val shown = springValue(progress.coerceIn(0f, 1f))
    Box(
        modifier = modifier.size(diameter).semantics(mergeDescendants = true) { progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = stroke.toPx()
            val inset = s / 2f
            val arc = Size(this.size.width - s, this.size.height - s)
            drawArc(
                color = track, startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(inset, inset), size = arc, style = Stroke(width = s),
            )
            val sweep = 360f * shown
            if (sweep > 0f) {
                drawArc(
                    color = color, startAngle = -90f, sweepAngle = sweep, useCenter = false,
                    topLeft = Offset(inset, inset), size = arc, style = Stroke(width = s, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

/** A value that springs from 0 to [target] when it first shows and to each new target after (instant in previews and with Remove animations on). */
@Composable
fun springValue(target: Float): Float {
    val still = androidx.compose.ui.platform.LocalInspectionMode.current || rememberReduceMotion()
    val a = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(if (still) target else 0f) }
    androidx.compose.runtime.LaunchedEffect(target) {
        if (still) a.snapTo(target) else a.animateTo(target, androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 120f))
    }
    return a.value
}

/** A number that counts up to [target] when it first shows and eases to each new value (instant in previews and with Remove animations on). */
@Composable
fun countUp(target: Double): Double {
    val still = androidx.compose.ui.platform.LocalInspectionMode.current || rememberReduceMotion()
    val a = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(if (still) target.toFloat() else 0f) }
    androidx.compose.runtime.LaunchedEffect(target) {
        if (still) a.snapTo(target.toFloat()) else a.animateTo(target.toFloat(), androidx.compose.animation.core.tween(700, easing = androidx.compose.animation.core.FastOutSlowInEasing))
    }
    return a.value.toDouble()
}

/** Thin horizontal bar, 0 to 1. */
@Composable
fun HqProgressBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
) {
    val track = HqTheme.colors.track
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction.coerceIn(0f, 1f), 0f..1f) }
            .clip(CircleShape)
            .background(track),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(springValue(fraction.coerceIn(0f, 1f)))
                .clip(CircleShape)
                .background(color),
        )
    }
}

/** Label, "value / target unit", and a bar. Cronometer's macro rows. */
@Composable
fun MacroBar(
    label: String,
    value: Double,
    target: Double,
    unit: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HqText(label, 14.sp, FontWeight.Medium, modifier = Modifier.weight(1f))
            val over = target > 0 && value > target
            HqText(if (over) "+${formatWhole(value - target)} $unit over" else if (MacroMode.remaining && target > 0) "${formatWhole(target - value)} $unit left" else "${formatWhole(value)} / ${formatWhole(target)} $unit", 13.sp, FontWeight.Normal, if (over) HqTheme.colors.warn else HqTheme.colors.muted)
        }
        Spacer(Modifier.height(6.dp))
        HqProgressBar(fraction = if (target > 0) (value / target).toFloat() else 0f, color = if (target > 0 && value > target) HqTheme.colors.warn else color)
    }
}

// ---------------------------------------------------------------- the set table

/** Column headings above the set rows. */
@Composable
fun SetTableHeader(weightUnit: String = "KG", modifier: Modifier = Modifier) {
    val muted = HqTheme.colors.muted
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val flat = HqTheme.colors.flat
        fun h(t: String) = if (flat) t else t.uppercase()
        val sp = if (flat) androidx.compose.ui.unit.TextUnit.Unspecified else 0.1.em
        HqText(h("Set"), 12.sp, FontWeight.Medium, muted, Modifier.width(36.dp), letterSpacing = sp)
        HqText(h("Previous"), 12.sp, FontWeight.Medium, muted, Modifier.weight(1f), letterSpacing = sp)
        HqText(if (flat) weightUnit.lowercase() else weightUnit, 12.sp, FontWeight.Medium, muted, Modifier.width(72.dp), TextAlign.Center, letterSpacing = sp)
        HqText(h("Reps"), 12.sp, FontWeight.Medium, muted, Modifier.width(72.dp), TextAlign.Center, letterSpacing = sp)
        Spacer(Modifier.width(48.dp))
    }
}

@Composable
private fun EditableCell(text: String, color: Color, active: Boolean, onClick: (() -> Unit)?, ghost: String = "") {
    val c = HqTheme.colors
    Box(
        modifier = Modifier
            .width(72.dp)
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) c.track else Color.Transparent)
            .then(if (onClick != null) Modifier.tickable(role = Role.Button, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        // Ghost text: last time's figure in grey until you type or tick; a tick accepts it.
        if (text.isEmpty() && ghost.isNotEmpty()) HqText(ghost, 17.sp, FontWeight.SemiBold, c.muted.copy(alpha = 0.55f), textAlign = TextAlign.Center)
        else HqText(text.ifEmpty { "-" }, 17.sp, FontWeight.SemiBold, color, textAlign = TextAlign.Center)
    }
}

/** One set: number, last session's result, weight, reps and the tick. A ticked set turns blue and the tick fills dark, as in Everfit. */
@Composable
fun SetRow(
    number: String,
    previous: String,
    weight: String,
    reps: String,
    done: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onWeightClick: (() -> Unit)? = null,
    onRepsClick: (() -> Unit)? = null,
    weightActive: Boolean = false,
    repsActive: Boolean = false,
    weightGhost: String = "",
    repsGhost: String = "",
    current: Boolean = false,
    divider: Boolean = false,
    /** Tap last time's numbers to copy them into this set (GymMane's one-tap previous). */
    onPreviousClick: (() -> Unit)? = null,
    /** Tap the set number to choose its kind (GymMane's set badge). */
    onNumberClick: (() -> Unit)? = null,
    /** Colour for the number when the set is a warm-up, drop or failure set. */
    numberColor: Color? = null,
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val view = androidx.compose.ui.platform.LocalView.current
    val c = HqTheme.colors
    val value = if (done) c.primary else c.ink
    // Done rows wash in the accent; the next set to do sits on the inset tone so the eye lands on it.
    val rowBg by androidx.compose.animation.animateColorAsState(
        when {
            c.flat && done -> c.primary.copy(alpha = 0.10f)
            c.flat && current -> c.track.copy(alpha = 0.55f)
            else -> androidx.compose.ui.graphics.Color.Transparent
        },
        androidx.compose.animation.core.tween(220), label = "row",
    )
    val tick = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(1f) }
    val wasDone = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(done) }
    androidx.compose.runtime.LaunchedEffect(done) {
        if (done && !wasDone.value) { tick.snapTo(0.8f); tick.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.5f, stiffness = 520f)) }
        wasDone.value = done
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .background(rowBg)
            .then(if (divider) Modifier.drawBehind { drawLine(c.ink.copy(alpha = if (c.dark) 0.12f else 0.08f), androidx.compose.ui.geometry.Offset(16.dp.toPx(), 0f), androidx.compose.ui.geometry.Offset(size.width - 16.dp.toPx(), 0f), 1f) } else Modifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HqText(
            number, 15.sp, FontWeight.Bold, numberColor ?: if (current && !done) c.primary else c.muted,
            Modifier.width(36.dp).then(if (onNumberClick != null) Modifier.clip(RoundedCornerShape(8.dp)).tickable(role = Role.Button, onClickLabel = "Set type") { onNumberClick() }.padding(vertical = 10.dp) else Modifier),
        )
        if (onPreviousClick != null && previous.isNotBlank() && !done) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                HqText(
                    previous, 13.sp, FontWeight.Medium, c.muted,
                    Modifier.clip(RoundedCornerShape(8.dp)).background(c.track.copy(alpha = 0.6f))
                        .tickable(role = Role.Button, onClickLabel = "Use last time's numbers") { crispTick(view); onPreviousClick() }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    maxLines = 1,
                )
            }
        } else HqText(previous, 13.sp, FontWeight.Normal, c.muted, Modifier.weight(1f))
        EditableCell(weight, value, weightActive, onWeightClick, if (done) "" else weightGhost)
        EditableCell(reps, value, repsActive, onRepsClick, if (done) "" else repsGhost)
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(44.dp)
                .graphicsLayer { scaleX = tick.value; scaleY = tick.value }
                .clip(CircleShape)
                .background(if (done) (if (c.flat) c.primary else c.ink) else c.track)
                .toggleable(value = done, role = Role.Checkbox, onValueChange = {
                    crispTick(view)
                    onToggle()
                }),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = if (done) "Set done" else "Mark set done",
                tint = if (done) (if (c.flat) c.onPrimary else c.page) else c.muted,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

// ---------------------------------------------------------------- GymMane-style set rows

/** Headings for the stepper rows: #, reps, weight and room for the tick. */
@Composable
fun StepperHeader(weightUnit: String = "kg", modifier: Modifier = Modifier) {
    val muted = HqTheme.colors.muted
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        HqText("#", 12.sp, FontWeight.Medium, muted, Modifier.width(28.dp), letterSpacing = 0.1.em)
        HqText("REPS", 12.sp, FontWeight.Medium, muted, Modifier.weight(1f), TextAlign.Center, letterSpacing = 0.1.em)
        HqText("WEIGHT (${weightUnit.uppercase()})", 12.sp, FontWeight.Medium, muted, Modifier.weight(1f), TextAlign.Center, letterSpacing = 0.1.em)
        Spacer(Modifier.width(48.dp))
    }
}

/** One value with - and + either side. The number itself opens the keypad for just this field. */
@Composable
private fun Stepper(
    value: String,
    ghost: String,
    done: Boolean,
    active: Boolean,
    label: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onType: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = HqTheme.colors
    val view = androidx.compose.ui.platform.LocalView.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        @Composable
        fun step(icon: ImageVector, what: String, go: () -> Unit) {
            Box(
                Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(c.track.copy(alpha = if (done) 0.5f else 1f))
                    .tickable(role = Role.Button, onClickLabel = "$what $label") { crispTick(view); go() },
                contentAlignment = Alignment.Center,
            ) { Icon(icon, contentDescription = null, tint = if (done) c.muted else c.ink, modifier = Modifier.size(16.dp)) }
        }
        step(Icons.Rounded.Remove, "Less", onMinus)
        Box(
            Modifier.widthIn(min = 44.dp).height(40.dp).clip(RoundedCornerShape(10.dp))
                .background(if (active) c.primary.copy(alpha = 0.14f) else Color.Transparent)
                .tickable(role = Role.Button, onClickLabel = "Type $label", onClick = onType)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            val show = value.ifEmpty { ghost }
            HqText(
                show.ifEmpty { "0" }, 17.sp, FontWeight.SemiBold,
                when { done -> c.primary; value.isEmpty() -> c.muted; else -> c.ink },
                textAlign = TextAlign.Center, maxLines = 1,
            )
        }
        step(Icons.Rounded.Add, "More", onPlus)
    }
}

/**
 * A set as GymMane draws it: the number (tap for its type), reps and weight each with - and +, and a round tick.
 * One size and weight for every value; a ticked set turns the accent colour and its circle fills.
 */
@Composable
fun StepperSetRow(
    number: String,
    reps: String,
    repsGhost: String,
    weight: String,
    weightGhost: String,
    done: Boolean,
    onToggle: () -> Unit,
    onReps: (Int) -> Unit,
    onWeight: (Int) -> Unit,
    onTypeReps: () -> Unit,
    onTypeWeight: () -> Unit,
    modifier: Modifier = Modifier,
    repsActive: Boolean = false,
    weightActive: Boolean = false,
    current: Boolean = false,
    onNumberClick: (() -> Unit)? = null,
    numberColor: Color? = null,
) {
    val c = HqTheme.colors
    val view = androidx.compose.ui.platform.LocalView.current
    val rowBg by androidx.compose.animation.animateColorAsState(
        when {
            // A ticked set marks only its own button; the row keeps its background so neighbouring rows never merge.
            done -> Color.Transparent
            current -> c.track.copy(alpha = 0.45f)
            else -> Color.Transparent
        },
        androidx.compose.animation.core.tween(220), label = "row",
    )
    val tick = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(1f) }
    val wasDone = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(done) }
    androidx.compose.runtime.LaunchedEffect(done) {
        if (done && !wasDone.value) { tick.snapTo(0.8f); tick.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.5f, stiffness = 520f)) }
        wasDone.value = done
    }
    Row(
        modifier.fillMaxWidth().padding(horizontal = 8.dp).clip(RoundedCornerShape(14.dp)).background(rowBg)
            .heightIn(min = 56.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HqText(
            number, 15.sp, FontWeight.SemiBold, numberColor ?: if (current && !done) c.primary else c.muted,
            Modifier.width(28.dp).then(if (onNumberClick != null) Modifier.clip(RoundedCornerShape(8.dp)).tickable(role = Role.Button, onClickLabel = "Set options") { onNumberClick() }.padding(vertical = 10.dp) else Modifier),
        )
        Stepper(reps, repsGhost, done, repsActive, "reps", { onReps(-1) }, { onReps(1) }, onTypeReps, Modifier.weight(1f))
        Stepper(weight, weightGhost, done, weightActive, "weight", { onWeight(-1) }, { onWeight(1) }, onTypeWeight, Modifier.weight(1f))
        Spacer(Modifier.width(4.dp))
        Box(
            Modifier.size(40.dp).graphicsLayer { scaleX = tick.value; scaleY = tick.value }.clip(CircleShape)
                .background(if (done) c.primary else Color.Transparent)
                .border(if (done) 0.dp else 1.5.dp, c.muted.copy(alpha = 0.6f), CircleShape)
                .toggleable(value = done, role = Role.Checkbox, onValueChange = { crispTick(view); onToggle() }),
            contentAlignment = Alignment.Center,
        ) {
            if (done) Icon(Icons.Rounded.Check, contentDescription = "Set done", tint = c.onPrimary, modifier = Modifier.size(20.dp))
            else Box(Modifier.semantics { contentDescription = "Mark set done" })
        }
    }
}

// ---------------------------------------------------------------- number keypad

sealed interface KeypadKey {
    data class Digit(val digit: Char) : KeypadKey
    data object Dot : KeypadKey
    data object Backspace : KeypadKey
    data object Minus : KeypadKey
    data object Plus : KeypadKey
    data object Done : KeypadKey
}

/** Our own bottom keypad with stepper buttons, so the system keyboard never covers the set table. */
@Composable
fun NumberKeypad(
    onKey: (KeypadKey) -> Unit,
    stepLabel: String,
    modifier: Modifier = Modifier,
    showSteps: Boolean = true,
) {
    val c = HqTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.card)
            .navigationBarsPadding()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9')).forEach { digits ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                digits.forEach { d ->
                    KeyText(d.toString(), Modifier.weight(1f)) { onKey(KeypadKey.Digit(d)) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyText(".", Modifier.weight(1f)) { onKey(KeypadKey.Dot) }
            KeyText("0", Modifier.weight(1f)) { onKey(KeypadKey.Digit('0')) }
            KeyIcon(Icons.AutoMirrored.Rounded.Backspace, "Delete", Modifier.weight(1f)) { onKey(KeypadKey.Backspace) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (showSteps) {
                KeyIcon(Icons.Rounded.Remove, "Minus $stepLabel", Modifier.weight(1f)) { onKey(KeypadKey.Minus) }
                KeyIcon(Icons.Rounded.Add, "Plus $stepLabel", Modifier.weight(1f)) { onKey(KeypadKey.Plus) }
                HqPillButton("Done", onClick = { onKey(KeypadKey.Done) }, modifier = Modifier.weight(1f))
            } else {
                HqPillButton("Done", onClick = { onKey(KeypadKey.Done) }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun KeyText(label: String, modifier: Modifier, onClick: () -> Unit) {
    val c = HqTheme.colors
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(c.page)
            .tickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        HqText(label, 22.sp, FontWeight.Medium)
    }
}

@Composable
private fun KeyIcon(icon: ImageVector, description: String, modifier: Modifier, onClick: () -> Unit) {
    val c = HqTheme.colors
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(c.page)
            .tickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = c.ink, modifier = Modifier.size(24.dp))
    }
}

// ---------------------------------------------------------------- bottom bar

data class BarItem(val label: String, val icon: ImageVector)

/**
 * Four tabs with a raised + between the second and third (Today, Train, +, Diary, Progress).
 * [items] must hold exactly four entries.
 */
@Composable
fun HqBottomBar(
    items: List<BarItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onCentre: () -> Unit,
    modifier: Modifier = Modifier,
) {
    require(items.size == 4) { "HqBottomBar takes four tabs" }
    val c = HqTheme.colors
    Box(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(top = 14.dp).background(c.card), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
            // On a tablet the tabs stay grouped in the middle rather than spreading across the whole width.
            Row(
                modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().navigationBarsPadding().height(64.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { i, item ->
                    if (i == 2) Spacer(Modifier.weight(1f))
                    BarTab(item, i == selected, Modifier.weight(1f)) { onSelect(i) }
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(56.dp)
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                .background(c.primary)
                .tickable(role = Role.Button, onClickLabel = "Quick add", onClick = onCentre),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Quick add", tint = c.onPrimary, modifier = Modifier.size(30.dp))
        }
    }
}

@Composable
private fun BarTab(item: BarItem, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = HqTheme.colors
    val tint = if (selected) c.primary else c.muted
    Column(
        modifier = modifier
            .fillMaxHeight()
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(2.dp))
        HqText(item.label, 11.sp, if (selected) FontWeight.SemiBold else FontWeight.Medium, tint)
    }
}


/**
 * Cronometer's Consumed / Remaining switch, shared by every calorie and macro readout in the app and remembered
 * between launches. Remaining is the default (what Woozy showed before).
 */
object MacroMode {
    var remaining by androidx.compose.runtime.mutableStateOf(true)
        private set
    private var loaded = false
    fun load(ctx: android.content.Context) {
        if (loaded) return
        loaded = true
        remaining = ctx.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE).getBoolean("macro_remaining", true)
    }
    fun set(ctx: android.content.Context, value: Boolean) {
        remaining = value; loaded = true
        ctx.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE).edit().putBoolean("macro_remaining", value).apply()
    }
}

/** Two-segment control: Consumed | Remaining, with a thumb that springs across. */
@Composable
fun ConsumedRemainingToggle(modifier: Modifier = Modifier) {
    val c = HqTheme.colors
    val ctx = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) { MacroMode.load(ctx) }
    DragSegments(2, if (MacroMode.remaining) 1 else 0, { MacroMode.set(ctx, it == 1) }, modifier, height = 36.dp, inset = 3.dp, thumb = c.card, outlined = true) { i, on ->
        HqText(if (i == 0) "Consumed" else "Remaining", 13.sp, if (on) FontWeight.SemiBold else FontWeight.Normal, if (on) c.ink else c.muted)
    }
}

/** Woozy hero for calories: the number left is the headline, then a bar, then eaten / burned / target. */
@Composable
fun CalorieHero(eaten: Double, burned: Double?, target: Double) {
    val c = HqTheme.colors
    val left = target - eaten
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Follows the Consumed / Remaining switch; tapping the big number flips it too.
        val ctx = androidx.compose.ui.platform.LocalContext.current
        androidx.compose.runtime.LaunchedEffect(Unit) { MacroMode.load(ctx) }
        val eatenView = !MacroMode.remaining
        Row(
            Modifier.clip(RoundedCornerShape(12.dp)).tickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "Switch between eaten and left") { MacroMode.set(ctx, eatenView) },
            verticalAlignment = Alignment.Bottom,
        ) {
            HqText(formatWhole(countUp(if (eatenView) eaten else kotlin.math.abs(left))), 56.sp, FontWeight.Bold, letterSpacing = (-2).sp)
            HqText(if (eatenView) "  kcal eaten" else if (left < 0) "  kcal over" else "  kcal left", 16.sp, FontWeight.Medium, if (!eatenView && left < 0) c.warn else c.muted, Modifier.padding(bottom = 10.dp))
        }
        HqProgressBar(fraction = if (target > 0) (eaten / target).toFloat() else 0f, color = if (left < 0) c.warn else c.primary, height = 10.dp)
        Row(Modifier.fillMaxWidth()) {
            HeroStat("Eaten", formatWhole(countUp(eaten)), Modifier.weight(1f))
            HeroStat("Active", burned?.takeIf { it > 0 }?.let { formatWhole(it) } ?: "-", Modifier.weight(1f))
            HeroStat("Target", formatWhole(target), Modifier.weight(1f))
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        HqText(label, 12.sp, FontWeight.Medium, HqTheme.colors.muted)
        HqText(value, 18.sp, FontWeight.SemiBold)
    }
}

/** One macro as a compact column: name, value over target, thin bar. Three sit side by side. */
@Composable
fun MacroColumn(label: String, value: Double, target: Double, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        HqText(label, 12.sp, FontWeight.Medium, HqTheme.colors.muted)
        val over = target > 0 && value > target
        val text = when {
            over -> "+${formatWhole(value - target)} g over"
            MacroMode.remaining && target > 0 -> "${formatWhole(target - value)} g left"
            else -> "${formatWhole(value)} / ${formatWhole(target)} g"
        }
        HqText(text, 14.sp, FontWeight.SemiBold, if (over) HqTheme.colors.warn else HqTheme.colors.ink)
        HqProgressBar(fraction = if (target > 0) (value / target).toFloat() else 0f, color = if (over) HqTheme.colors.warn else color, height = 4.dp)
    }
}

/**
 * Live sync status pill (solid content surface, not glass): a dot, the source and how fresh it is, ticking every
 * minute. Green when fresh, amber past two hours, accent and pulsing while a sync runs, red on a failure. Tap syncs.
 */
@Composable
fun SyncStatusPill(
    lastMs: Long,
    syncing: Boolean,
    watchLastMs: Long?,
    failed: Boolean = false,
    onSync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = HqTheme.colors
    val now by androidx.compose.runtime.produceState(System.currentTimeMillis()) {
        while (true) { value = System.currentTimeMillis(); kotlinx.coroutines.delay(30_000) }
    }
    fun ago(ms: Long): String {
        val m = ((now - ms) / 60_000).toInt()
        return when {
            m < 1 -> "just now"
            m < 60 -> "$m min ago"
            m < 24 * 60 -> java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
            else -> "${m / (24 * 60)} d ago"
        }
    }
    val stale = lastMs <= 0 || now - lastMs > 2 * 60 * 60_000L
    val dot = when { syncing -> c.primary; failed -> Color(0xFFE5484D); stale -> c.warn; else -> c.ok }
    // Pulse only while a sync runs (an idle infinite transition would keep Home redrawing every frame).
    val dotAlpha = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(1f) }
    androidx.compose.runtime.LaunchedEffect(syncing) {
        if (syncing) while (true) { dotAlpha.animateTo(0.25f, androidx.compose.animation.core.tween(700)); dotAlpha.animateTo(1f, androidx.compose.animation.core.tween(700)) }
        else dotAlpha.snapTo(1f)
    }
    // Just the dot and how long ago (the source and the watch line were too much).
    val text = if (syncing) "Syncing" else if (failed) "Sync failed" else if (lastMs > 0) ago(lastMs).replaceFirstChar { it.uppercase() } else "Not synced"
    Row(
        modifier.clip(CircleShape)
            .tickable(role = Role.Button, onClickLabel = "Sync now", enabled = !syncing, onClick = onSync)
            .semantics(mergeDescendants = true) { contentDescription = "Health Connect: $text" }
            .padding(start = 2.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).graphicsLayer { alpha = dotAlpha.value }.clip(CircleShape).background(dot))
        Spacer(Modifier.width(8.dp))
        HqText(text, 12.sp, FontWeight.Medium, if (stale && !syncing) c.warn else c.muted, maxLines = 1)
    }
}
