package uk.woozy.fit.designsystem

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/** Google Sans (SIL Open Font License 1.1), bundled so it renders the same on every phone. Licence: licenses/GoogleSans-OFL.txt. */
val GoogleSans = FontFamily(
    Font(R.font.googlesans_regular, FontWeight.Normal),
    Font(R.font.googlesans_medium, FontWeight.Medium),
    Font(R.font.googlesans_semibold, FontWeight.SemiBold),
    Font(R.font.googlesans_bold, FontWeight.Bold),
)

private fun TextStyle.gs(): TextStyle = copy(fontFamily = GoogleSans, fontFeatureSettings = "tnum")

internal val HqTypography: Typography = Typography().let { t ->
    Typography(
        displayLarge = t.displayLarge.gs(), displayMedium = t.displayMedium.gs(), displaySmall = t.displaySmall.gs(),
        headlineLarge = t.headlineLarge.gs(), headlineMedium = t.headlineMedium.gs(), headlineSmall = t.headlineSmall.gs(),
        titleLarge = t.titleLarge.gs(), titleMedium = t.titleMedium.gs(), titleSmall = t.titleSmall.gs(),
        bodyLarge = t.bodyLarge.gs(), bodyMedium = t.bodyMedium.gs(), bodySmall = t.bodySmall.gs(),
        labelLarge = t.labelLarge.gs(), labelMedium = t.labelMedium.gs(), labelSmall = t.labelSmall.gs(),
    )
}


/**
 * One type scale for both Woozy apps (Apple-style steps): 11 micro, 13 caption, 15 body, 17 headline, 20, 24, 28, 34,
 * then display sizes as given. Every size passed in snaps to the nearest step, so both apps share the same rhythm.
 */
internal fun snapType(size: TextUnit): TextUnit {
    if (!size.isSp) return size
    val v = size.value
    val s = when {
        v <= 11.5f -> 11f; v <= 13.9f -> 13f; v <= 15.9f -> 15f; v <= 18.5f -> 17f
        v <= 21.9f -> 20f; v <= 25.9f -> 24f; v <= 30.9f -> 28f; v <= 36.9f -> 34f; else -> v
    }
    return s.sp
}

/** Three weights per screen, Apple-style: Regular, Semibold, Bold. Medium and lighter fold into Regular. */
internal fun snapWeight(w: FontWeight): FontWeight = when {
    w.weight >= 650 -> FontWeight.Bold
    w.weight >= 550 -> FontWeight.SemiBold
    else -> FontWeight.Normal
}

/** The one text composable for HQ Fit: Google Sans with tabular figures, so numbers line up. */
@Composable
fun HqText(
    text: String,
    size: TextUnit = 14.sp,
    weight: FontWeight = FontWeight.Normal,
    color: Color = HqTheme.colors.ink,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    letterSpacing: TextUnit = TextUnit.Unspecified,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = snapType(size),
        fontWeight = snapWeight(weight),
        fontFamily = GoogleSans,
        letterSpacing = letterSpacing,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(fontFeatureSettings = "tnum"),
    )
}

private val rolledIn = HashSet<Int>()

/**
 * A number whose digits roll when it changes (GymMane's rolling text): each digit that changes slides out and the new
 * one slides in, up when the number grows and down when it shrinks, on a spring. Other characters stay put.
 */
@Composable
fun RollingNumber(
    text: String,
    size: TextUnit = 14.sp,
    weight: FontWeight = FontWeight.Normal,
    color: Color = HqTheme.colors.ink,
    modifier: Modifier = Modifier,
    /** Roll up from zero the first time this number shows in a session (GymMane's RollIn). */
    rollIn: Boolean = true,
) {
    val reduce = rememberReduceMotion()
    if (reduce) { HqText(text, size, weight, color, modifier); return }
    val site = androidx.compose.runtime.currentCompositeKeyHash
    var intro by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(rollIn && text.any { it in '1'..'9' } && rolledIn.add(site)) }
    androidx.compose.runtime.LaunchedEffect(Unit) { if (intro) { kotlinx.coroutines.delay(160); intro = false } }
    val text = if (intro) text.map { if (it.isDigit()) '0' else it }.joinToString("") else text
    var last by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(text) }
    val up = (text.filter { it.isDigit() }.toLongOrNull() ?: 0L) >= (last.filter { it.isDigit() }.toLongOrNull() ?: 0L)
    androidx.compose.runtime.SideEffect { last = text }
    androidx.compose.foundation.layout.Row(modifier) {
        // Line digits up from the right, so 99 -> 100 rolls the tens and units and adds a new hundreds digit.
        val width = text.length
        text.forEachIndexed { i, ch ->
            androidx.compose.runtime.key(width - i) {
                androidx.compose.animation.AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        val s = androidx.compose.animation.core.spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = 0.72f, stiffness = 420f)
                        if (!initialState.isDigit() || !targetState.isDigit()) androidx.compose.animation.fadeIn() togetherWith androidx.compose.animation.fadeOut()
                        else (androidx.compose.animation.slideInVertically(s) { h -> if (up) h else -h } + androidx.compose.animation.fadeIn())
                            .togetherWith(androidx.compose.animation.slideOutVertically(s) { h -> if (up) -h else h } + androidx.compose.animation.fadeOut())
                    },
                    contentAlignment = androidx.compose.ui.Alignment.Center,
                    label = "digit",
                ) { c -> HqText(c.toString(), size, weight, color) }
            }
        }
    }
}
