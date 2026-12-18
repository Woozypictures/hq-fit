package uk.woozy.fit

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import uk.woozy.fit.designsystem.HqFitTheme
import uk.woozy.fit.designsystem.HqTheme
import uk.woozy.fit.model.ThemeMode
import uk.woozy.fit.data.db.DbGate
import uk.woozy.fit.ui.FirstRunScreen
import uk.woozy.fit.ui.HqFitRoot
import uk.woozy.fit.ui.LoadingScreen
import uk.woozy.fit.ui.RecoveryScreen

class MainActivity : ComponentActivity() {
    // Opening and leaving Woozy Fit asks HQ to sync now: desktop changes come in, and what you logged goes out to the
    // desktop, without waiting for HQ's next scheduled refresh. Only HQ (same signing key) can receive it.
    private var lastPing = 0L
    // Google's one-off consent screen for the Drive backup copy.
    private val driveAuth = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()) { r -> DriveAuth.finish(this, r.data) }
    init { DriveAuth.launch = { sender -> driveAuth.launch(androidx.activity.result.IntentSenderRequest.Builder(sender).build()) } }
    private fun pingHq() {
        val now = System.currentTimeMillis()
        if (now - lastPing < 15_000) return
        lastPing = now
        runCatching { sendBroadcast(android.content.Intent("uk.woozy.hq.action.SYNC").setPackage("uk.woozy.hq")) }
    }
    override fun onStart() { super.onStart(); pingHq() }
    override fun onStop() { lastPing = 0L; pingHq(); super.onStop() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Phones stay upright; tablets turn freely.
        requestedOrientation = if (resources.configuration.smallestScreenWidthDp < 600) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val container = (application as HqFitApplication).container
        val settings = container.themeSettings
        uk.woozy.fit.designsystem.ReduceEffects.on = settings.reduceEffects
        uk.woozy.fit.ui.MedalSeen.countFirstStep(this)
        setContent {
            var mode by remember { mutableStateOf(settings.mode) }
            var scheme by remember { mutableStateOf(settings.scheme) }
            var frosted by remember { mutableStateOf(settings.frosted) }
            // HQ or the desktop changed the shared look: follow it straight away.
            androidx.compose.runtime.DisposableEffect(Unit) {
                val stop = settings.listen { mode = settings.mode; scheme = settings.scheme; frosted = settings.frosted; uk.woozy.fit.designsystem.ReduceEffects.on = settings.reduceEffects }
                onDispose { stop() }
            }
            var gate by remember { mutableStateOf<DbGate>(if (container.database.db != null) DbGate.Ready else DbGate.Loading) }
            LaunchedEffect(Unit) { gate = if (Demo.wanted(intent)) Demo.start(container) else container.database.start() }
            val dark = when (mode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            uk.woozy.fit.designsystem.TextSize.large = settings.textLarge
            val dens = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(dens.density, dens.fontScale * (if (uk.woozy.fit.designsystem.TextSize.large) 1.12f else 1f))) {
            HqFitTheme(darkTheme = dark, scheme = scheme, frosted = frosted) {
                // Some schemes are dark whatever the appearance says, so read what was actually applied.
                SystemBarIcons(HqTheme.colors.dark)
                Box(Modifier.fillMaxSize().background(HqTheme.colors.page)) {
                    when (gate) {
                        DbGate.Loading -> LoadingScreen()
                        DbGate.FirstRun -> FirstRunScreen(container.database) {
                            // Once the key is safe, Edit profile opens once (name, picture, body), as GymMane asks for them.
                            // Then the First step medal, once, back on Home (GymMane's first-run reward).
                            getSharedPreferences("onboard", MODE_PRIVATE).edit().putBoolean("profile", true).putBoolean("first_medal", true).apply()
                            gate = DbGate.Ready
                        }
                        DbGate.NeedsRecovery -> RecoveryScreen(container.database) { gate = DbGate.Ready }
                        DbGate.Ready -> HqFitRoot(
                            db = container.database.db!!,
                            off = container.off,
                            container = container,
                            themeMode = mode,
                            onThemeMode = {
                                mode = it
                                settings.mode = it
                                settings.markChanged()
                            },
                            frosted = frosted,
                            onFrosted = {
                                frosted = it
                                settings.frosted = it
                                settings.markChanged()
                            },
                            scheme = scheme,
                            onScheme = {
                                scheme = it
                                settings.scheme = it
                                settings.markChanged()
                            },
                        )
                    }
                }
            }
            }
        }
    }
}

/** Dark icons on the light page, light icons on the dark page, whatever the phone's own setting is. */
@Composable
private fun SystemBarIcons(dark: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
}
