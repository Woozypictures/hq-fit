package uk.woozy.fit.ui

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import uk.woozy.fit.designsystem.crispTick
import androidx.compose.material.icons.rounded.Delete
import kotlinx.coroutines.launch
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.em
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uk.woozy.fit.designsystem.HqCard
import uk.woozy.fit.designsystem.HqText
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.designsystem.tickable

/** Page title row used by the four tabs. */
@Composable
fun ScreenTitle(title: String, modifier: Modifier = Modifier) {
    HqText(title, if (HqTheme.colors.flat) 36.sp else 28.sp, FontWeight.Bold, modifier = modifier, letterSpacing = if (HqTheme.colors.flat) (-1).sp else androidx.compose.ui.unit.TextUnit.Unspecified)
}

/**
 * Shrinking titles (GymMane style): the page title starts big under a round back button and, as the page scrolls,
 * folds into a small centred title in the top bar. One shared state at the root listens to every page's scrolling
 * (nested scroll), so any scrollable page under a [BackBar] gets it without its own wiring. It resets on each page.
 */
class TitleCollapse {
    var offset by androidx.compose.runtime.mutableFloatStateOf(0f)
    /** Height the big title can fold away; 0 while no collapsing [BackBar] is on screen. */
    var maxPx = 0f
    internal var users = 0
    fun reset() { offset = 0f }
    val connection = object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
        override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
            if (available.y >= 0f || maxPx <= 0f) return androidx.compose.ui.geometry.Offset.Zero
            val old = offset
            offset = (offset - available.y).coerceAtMost(maxPx)
            return androidx.compose.ui.geometry.Offset(0f, old - offset)
        }
        override fun onPostScroll(consumed: androidx.compose.ui.geometry.Offset, available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
            if (available.y <= 0f || maxPx <= 0f) return androidx.compose.ui.geometry.Offset.Zero
            val old = offset
            offset = (offset - available.y).coerceAtLeast(0f)
            return androidx.compose.ui.geometry.Offset(0f, old - offset)
        }
    }
}

val LocalTitleCollapse = androidx.compose.runtime.staticCompositionLocalOf<TitleCollapse?> { null }

/**
 * A page's top: round back button, then the big title. With [collapse] (the default, for pages whose content
 * scrolls below the bar) the big title folds into a small centred one as you scroll. Pages that scroll the bar
 * itself away pass collapse = false.
 */
@Composable
fun BackBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, collapse: Boolean = true) {
    val c = HqTheme.colors
    val state = LocalTitleCollapse.current?.takeIf { collapse }
    val bigPx = with(androidx.compose.ui.platform.LocalDensity.current) { 48.dp.toPx() }
    if (state != null) androidx.compose.runtime.DisposableEffect(state, bigPx) {
        state.users++; state.maxPx = bigPx
        onDispose { state.users--; if (state.users <= 0) { state.users = 0; state.maxPx = 0f; state.offset = 0f } }
    }
    val offset = state?.offset ?: 0f
    val frac = (offset / bigPx).coerceIn(0f, 1f)
    Column(modifier.fillMaxWidth()) {
        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            androidx.compose.foundation.layout.Box(
                Modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c.track)
                    .tickable(role = Role.Button, onClickLabel = "Back", onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = c.ink, modifier = Modifier.size(22.dp))
            }
            HqText(
                title, 17.sp, FontWeight.SemiBold, maxLines = 1,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 56.dp).alpha(((frac - 0.5f) * 2f).coerceIn(0f, 1f)),
            )
        }
        val h = with(androidx.compose.ui.platform.LocalDensity.current) { (bigPx - offset).coerceAtLeast(0f).toDp() }
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxWidth().then(if (state != null) Modifier.height(h) else Modifier).clipToBounds(),
            contentAlignment = Alignment.BottomStart,
        ) {
            HqText(title, 30.sp, FontWeight.Bold, maxLines = 1, letterSpacing = (-0.6).sp, modifier = Modifier.padding(start = 4.dp, bottom = 2.dp).alpha(1f - frac))
        }
    }
}

/** A row in a list card: icon, title, optional caption, and a chevron when it can be opened. */
@Composable
fun ListRow(
    icon: ImageVector,
    title: String,
    caption: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val c = HqTheme.colors
    val base = Modifier
        .fillMaxWidth()
        .alpha(if (enabled) 1f else 0.5f)
        .heightIn(min = 56.dp)
    val clickable = if (enabled && onClick != null) base.tickable(role = Role.Button, onClick = onClick) else base
    Row(
        modifier = clickable.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (c.flat) {
            androidx.compose.foundation.layout.Box(
                Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(22.dp)) }
        } else Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            HqText(title, 16.sp, FontWeight.Medium)
            if (caption != null) HqText(caption, 13.sp, color = c.muted)
        }
        if (enabled && onClick != null) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = c.muted, modifier = Modifier.size(24.dp))
        }
    }
}

/** A card that says what will fill it and when. Keeps the skeleton screens honest. */
@Composable
fun EmptyCard(title: String, message: String, modifier: Modifier = Modifier, emoji: String = "", action: String? = null, onAction: (() -> Unit)? = null) {
    // Zero-data state: a glyph on an inset disc, a 17sp title and one muted line, centred, never a bare grey sentence.
    val c = HqTheme.colors
    HqCard(modifier = modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (emoji.isNotEmpty()) {
                androidx.compose.foundation.layout.Box(
                    Modifier.padding(bottom = 6.dp).size(56.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c.track),
                    contentAlignment = androidx.compose.ui.Alignment.Center,
                ) { HqText(emoji, 24.sp) }
            }
            HqText(title, 17.sp, FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            HqText(message, 15.sp, color = c.muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            // One way out of the empty state (GymMane: every empty screen has its next step).
            if (action != null && onAction != null) uk.woozy.fit.designsystem.HqPillButton(action, onClick = onAction, modifier = Modifier.padding(top = 10.dp))
        }
    }
}

/**
 * A scroll state that comes back to where you were after Back. A page often draws a short placeholder first while its
 * data loads, and a plain scroll state clamps to that height; this one waits for the page to grow back, then returns.
 */
@Composable
fun rememberKeptScroll(): androidx.compose.foundation.ScrollState {
    val s = androidx.compose.foundation.rememberScrollState()
    val want = androidx.compose.runtime.saveable.rememberSaveable { intArrayOf(s.value) }
    val target = androidx.compose.runtime.remember { want[0] }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (target > 0) kotlinx.coroutines.withTimeoutOrNull(2500) {
            androidx.compose.runtime.snapshotFlow { s.maxValue }.first { it >= target && it != Int.MAX_VALUE }
            s.scrollTo(target)
        }
    }
    // Keep the latest position for the next time this page is rebuilt.
    androidx.compose.runtime.LaunchedEffect(s) { kotlinx.coroutines.delay(2600); androidx.compose.runtime.snapshotFlow { s.value }.collect { want[0] = it } }
    // Tell the nav where this page's scroll is, so tapping its tab again can send it to the top.
    val owner = (androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner.current as? androidx.navigation.NavBackStackEntry)?.destination?.route
    val reg = LocalTabScrolls.current
    if (owner != null && reg != null) androidx.compose.runtime.DisposableEffect(owner, s) {
        reg.byRoute[owner] = s
        onDispose { if (reg.byRoute[owner] === s) reg.byRoute.remove(owner) }
    }
    return s
}

private val risen = HashSet<String>()

/**
 * Cards rise into place the first time a page shows them in a session (GymMane's entrance): up from a little below,
 * fading in, on a spring, a step behind the card above. Coming back to the page later draws them straight away.
 */
@Composable
fun Modifier.riseIn(id: String, index: Int): Modifier {
    val reduce = uk.woozy.fit.designsystem.rememberReduceMotion()
    val first = androidx.compose.runtime.remember(id) { !reduce && risen.add(id) }
    if (!first) return this
    val p = androidx.compose.runtime.remember(id) { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(id) {
        kotlinx.coroutines.delay(45L * index.coerceAtMost(8))
        p.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 260f))
    }
    val dy = with(androidx.compose.ui.platform.LocalDensity.current) { 28.dp.toPx() }
    return this.graphicsLayer {
        val v = p.value
        alpha = v.coerceIn(0f, 1f); translationY = (1f - v) * dy
        val sc = 0.97f + 0.03f * v; scaleX = sc; scaleY = sc
    }
}

/**
 * GymMane's scroll-away: as a card leaves the top of the screen it shrinks a touch, drifts with the scroll and fades,
 * so the page feels layered rather than cut off at the edge. Only drawing changes; layout and taps are untouched.
 */
@Composable
fun Modifier.scrollAway(depth: Float = 0.08f): Modifier {
    if (uk.woozy.fit.designsystem.rememberReduceMotion()) return this
    val top = with(androidx.compose.ui.platform.LocalDensity.current) {
        androidx.compose.foundation.layout.WindowInsets.statusBars.getTop(this).toFloat() + 8.dp.toPx()
    }
    val p = androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    return this
        .onGloballyPositioned { lc ->
            val y = lc.positionInWindow().y
            val h = lc.size.height.toFloat().coerceAtLeast(1f)
            // 0 while the card sits below the top edge, 1 when it has fully passed it.
            p.floatValue = ((top - y) / h).coerceIn(0f, 1f)
        }
        .graphicsLayer {
            val v = p.floatValue
            if (v > 0f) {
                val sc = 1f - depth * v
                scaleX = sc; scaleY = sc
                // Shrinks towards its top edge and fades as it leaves, without moving down into the card below.
                alpha = 1f - (v / 0.8f).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
            }
        }
}


/**
 * What the shared tab top bar shows, per page. Each tab page reports under its own route, and the root draws only
 * the entry for the route on screen, so a page sliding out never leaves its title over the page sliding in.
 */
class TabBarState {
    val entries = androidx.compose.runtime.mutableStateMapOf<String, Pair<String, Boolean>>()
    /** Routes whose bar is GymMane's blue one (Profile) rather than the plain page-coloured one. */
    val hero = androidx.compose.runtime.mutableStateMapOf<String, Boolean>()
}
val LocalTabBar = androidx.compose.runtime.staticCompositionLocalOf<TabBarState?> { null }

/** Each tab page's scroll, by route, for tap to top. */
class TabScrolls { val byRoute = mutableMapOf<String, androidx.compose.foundation.ScrollState>() }
val LocalTabScrolls = androidx.compose.runtime.staticCompositionLocalOf<TabScrolls?> { null }

/**
 * GymMane's tab top bar: once the page's big title has scrolled away, a small centred title (Home shows the date)
 * slides down into the top of the screen. The page only reports its title and scroll here; the root draws the bar.
 */
@Composable
fun BoxScope.TabTopBar(title: String, scroll: androidx.compose.foundation.ScrollState, after: androidx.compose.ui.unit.Dp = 56.dp, hero: Boolean = false) {
    val bar = LocalTabBar.current ?: return
    val owner = (androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner.current as? androidx.navigation.NavBackStackEntry)?.destination?.route ?: return
    val px = with(androidx.compose.ui.platform.LocalDensity.current) { after.toPx() }
    val show = scroll.value > px
    androidx.compose.runtime.SideEffect { bar.entries[owner] = title to show; bar.hero[owner] = hero }
}

/** The bar itself: solid page colour behind the clock and title, then a short soft fade below. */
@Composable
fun BoxScope.TabTopBarHost(bar: TabBarState, route: String?) {
    // One bar per page: on a tab change the old page's bar goes at once instead of sliding out over the new page.
    androidx.compose.runtime.key(route) { TabTopBarFor(bar, route) }
}

@Composable
private fun BoxScope.TabTopBarFor(bar: TabBarState, route: String?) {
    val c = HqTheme.colors
    val entry = route?.let { bar.entries[it] }
    // Keeps the last title while the bar slides away.
    var title by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    if (entry?.second == true) title = entry.first
    val heroBar = route?.let { bar.hero[it] } == true
    androidx.compose.animation.AnimatedVisibility(
        visible = entry?.second == true,
        modifier = Modifier.align(Alignment.TopCenter),
        enter = androidx.compose.animation.slideInVertically(androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 500f)) { -it / 2 } + androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.slideOutVertically(androidx.compose.animation.core.tween(160)) { -it / 2 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140)),
    ) {
        if (heroBar) androidx.compose.foundation.layout.Box(
            Modifier.fillMaxWidth()
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(c.gradientStart, c.gradientEnd)))
                .statusBarsPadding().padding(top = 8.dp, bottom = 14.dp),
            contentAlignment = Alignment.Center,
        ) { HqText(title, 17.sp, FontWeight.Bold, c.onGradient, maxLines = 1) }
        else Column(Modifier.fillMaxWidth()) {
            androidx.compose.foundation.layout.Box(
                Modifier.fillMaxWidth().background(c.page).statusBarsPadding().padding(top = 6.dp, bottom = 10.dp),
                contentAlignment = Alignment.Center,
            ) { HqText(title, 16.sp, FontWeight.SemiBold, maxLines = 1) }
            androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(20.dp).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c.page, c.page.copy(alpha = 0f)))))
        }
    }
}


/** Water's two buttons, on Home and in Diary: a round minus that takes the last glass off, and a wide plus. */
@Composable
fun WaterButtons(any: Boolean, glassMl: Int, onAdd: () -> Unit, onRemove: () -> Unit) {
    val c = HqTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.layout.Box(
            Modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape)
                .border(1.5.dp, if (any) c.primary else c.hairline, androidx.compose.foundation.shape.CircleShape)
                .tickable(enabled = any, role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "Remove a glass", onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Remove, contentDescription = "Remove a glass", tint = if (any) c.primary else c.muted, modifier = Modifier.size(22.dp)) }
        androidx.compose.foundation.layout.Box(
            Modifier.weight(1f).height(44.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c.primary)
                .tickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = "Add $glassMl ml", onClick = onAdd),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Add, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(20.dp))
                HqText("$glassMl ml", 15.sp, FontWeight.SemiBold, c.onPrimary, maxLines = 1)
            }
        }
    }
}


/** A big figure with a small muted unit after it on the same baseline ("2.0 / 2.0 L"), as GymMane sets numbers. */
@Composable
fun BigWithUnit(value: String, unit: String, size: androidx.compose.ui.unit.TextUnit = 22.sp) {
    val c = HqTheme.colors
    Row(verticalAlignment = Alignment.Bottom) {
        uk.woozy.fit.designsystem.RollingNumber(value, size, FontWeight.Bold)
        HqText(" $unit", 13.sp, FontWeight.Medium, c.muted, maxLines = 1, modifier = Modifier.padding(bottom = 4.dp))
    }
}

/**
 * GymMane's focus card, on Home and Train: the blue card with a small spaced label, the workout's name big and in
 * capitals, an optional line under it and a full-width white Start pill with a play mark. A large faint dumbbell
 * sits in the top corner. With no [button] (a rest day) the whole card is the tap target.
 */
@Composable
fun FocusCard(eyebrow: String, title: String, caption: String?, button: String?, onClick: () -> Unit, modifier: Modifier = Modifier, titleBig: Boolean = true) {
    val c = HqTheme.colors
    uk.woozy.fit.designsystem.GradientCard(modifier, onClick = onClick) {
        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth()) {
            androidx.compose.material3.Icon(
                androidx.compose.material.icons.Icons.Rounded.FitnessCenter, contentDescription = null,
                tint = c.onGradient.copy(alpha = 0.12f),
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 14.dp).size(84.dp).graphicsLayer { rotationZ = -28f },
            )
            Column(Modifier.fillMaxWidth().padding(22.dp)) {
                HqText(eyebrow.uppercase(java.util.Locale.UK), 12.sp, FontWeight.SemiBold, c.onGradient.copy(alpha = 0.75f), letterSpacing = 0.14.em, maxLines = 1)
                Spacer(Modifier.height(8.dp))
                // Google Sans has no extra bold, so a forced heavy weight came out smeared. The name as you wrote it, in
                // the real bold, reads cleaner.
                if (titleBig) HqText(title, 28.sp, FontWeight.Bold, c.onGradient, maxLines = 2, letterSpacing = (-0.3).sp, modifier = Modifier.padding(end = 72.dp))
                else HqText(title, 18.sp, FontWeight.SemiBold, c.onGradient, modifier = Modifier.padding(end = 72.dp))
                if (!caption.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    HqText(caption, 14.sp, color = c.onGradient.copy(alpha = 0.8f), maxLines = 2)
                }
                if (button != null) {
                    Spacer(Modifier.height(20.dp))
                    androidx.compose.foundation.layout.Box(
                        Modifier.fillMaxWidth().height(56.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c.onGradient)
                            .tickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.PlayArrow, contentDescription = null, tint = c.gradientStart, modifier = Modifier.size(22.dp))
                            HqText(button, 17.sp, FontWeight.Bold, c.gradientStart, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}


/**
 * GymMane's swipe to delete: drag a row left and a red bin shows behind it; past 40% of the width it slides away
 * and [onDelete] runs (callers offer Undo), otherwise it springs back.
 */
@Composable
fun SwipeDelete(onDelete: () -> Unit, content: @Composable () -> Unit) {
    val c = HqTheme.colors
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val view = androidx.compose.ui.platform.LocalView.current
    val dx = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    var width by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    var armed by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.foundation.layout.Box(
        Modifier.fillMaxWidth().onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (-dx.value > width * 0.4f) scope.launch { dx.animateTo(-width, androidx.compose.animation.core.tween(180)); onDelete(); dx.snapTo(0f) }
                        else scope.launch { dx.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.7f, stiffness = 500f)) }
                        armed = false
                    },
                    onDragCancel = { scope.launch { dx.animateTo(0f) }; armed = false },
                ) { change, d ->
                    val next = (dx.value + d).coerceIn(-width, 0f)
                    if (next < 0f || dx.value < 0f) change.consume()
                    scope.launch { dx.snapTo(next) }
                    val past = -next > width * 0.4f
                    if (past != armed) { armed = past; crispTick(view) }
                }
            },
    ) {
        if (dx.value < 0f) androidx.compose.foundation.layout.Box(
            Modifier.matchParentSize().background(c.warn.copy(alpha = if (armed) 0.32f else 0.18f)).padding(end = 22.dp),
            contentAlignment = Alignment.CenterEnd,
        ) { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Delete, contentDescription = null, tint = c.warn, modifier = Modifier.size(20.dp)) }
        androidx.compose.foundation.layout.Box(Modifier.graphicsLayer { translationX = dx.value }) { content() }
    }
}

/**
 * Says so when Android has notifications switched off for the app, since the rest alarm then can't sound with the
 * screen locked (GymMane: "Notifications are off" with Turn on). Checked again whenever the app comes back to the
 * front, so it goes once they are allowed. Draws nothing while notifications are on.
 */
@Composable
fun NotificationsOffRow(modifier: Modifier = Modifier) {
    val c = HqTheme.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    val life = androidx.compose.ui.platform.LocalLifecycleOwner.current
    var off by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.DisposableEffect(life) {
        val check = { off = !androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled() }
        check()
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) check() }
        life.lifecycle.addObserver(obs)
        onDispose { life.lifecycle.removeObserver(obs) }
    }
    if (!off) return
    androidx.compose.foundation.layout.Row(
        modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp)).background(c.warn.copy(alpha = 0.12f)).padding(14.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            HqText("Notifications are off", 15.sp, FontWeight.SemiBold)
            HqText("The rest alarm won't sound with the screen locked.", 13.sp, color = c.muted)
        }
        uk.woozy.fit.designsystem.HqPillButton("Turn on", onClick = {
            runCatching {
                context.startActivity(
                    android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        })
    }
}

/**
 * Once, after the first workout (not before it, GymMane): ask Android to let the rest timer and sync run on time
 * with the screen locked. Nothing shows when the app is already free of battery limits or was asked before.
 */
@Composable
fun BatteryAskOnce() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var show by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val pm = context.getSystemService(android.os.PowerManager::class.java)
        val seen = context.getSharedPreferences("battery", android.content.Context.MODE_PRIVATE).getBoolean("asked", false)
        if (!seen && pm != null && !pm.isIgnoringBatteryOptimizations(context.packageName)) { kotlinx.coroutines.delay(900); show = true }
    }
    if (!show) return
    val done = { show = false; context.getSharedPreferences("battery", android.content.Context.MODE_PRIVATE).edit().putBoolean("asked", true).apply() }
    SheetDialog(
        onDismissRequest = done,
        title = "Keep the rest timer on time",
        message = "Let Woozy Fit run without battery limits, so the rest alarm and sync are not delayed when the screen is locked between sets.",
        confirm = "Allow",
        onConfirm = {
            done()
            runCatching {
                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.net.Uri.parse("package:" + context.packageName)))
            }
        },
        dismiss = "Not now",
    )
}
