package uk.woozy.fit.data

import android.content.Context
import uk.woozy.fit.model.DEFAULT_SCHEME_KEY
import uk.woozy.fit.model.ThemeMode

/** Remembers the light / dark / system choice. The encrypted database arrives in milestone 2; this stays plain preferences. */
class ThemeSettings(context: Context) {
    private val prefs = context.getSharedPreferences("display", Context.MODE_PRIVATE)

    var mode: ThemeMode
        get() = ThemeMode.fromKey(prefs.getString("theme", null))
        set(value) {
            prefs.edit().putString("theme", value.key).apply()
        }

    /** Colour scheme key; see the design system's HqSchemes. */
    var scheme: String
        get() = prefs.getString("scheme", null) ?: DEFAULT_SCHEME_KEY
        set(value) {
            prefs.edit().putString("scheme", value).apply()
        }

    /** Frosted glass look: dark page, translucent cards. */
    var frosted: Boolean
        get() = prefs.getBoolean("frosted", false)
        set(value) {
            prefs.edit().putBoolean("frosted", value).apply()
        }

    /** Text size, on this device only: normal or large. */
    var textLarge: Boolean
        get() = prefs.getBoolean("text_large", false)
        set(value) {
            prefs.edit().putBoolean("text_large", value).apply()
        }

    /** Reduce effects: still background lines, solid glass, pages fade. Part of the shared look. */
    var reduceEffects: Boolean
        get() = prefs.getBoolean("reduce", false)
        set(value) {
            prefs.edit().putBoolean("reduce", value).apply()
        }

    /**
     * Shared look across Woozy Fit, HQ and the desktop: when the scheme or appearance last changed here.
     * HQ compares this with its own and the newest change wins.
     */
    val uiAt: Long get() = prefs.getLong("ui_at", 0L)

    /** The look was changed in Fit's own Settings. */
    fun markChanged() { prefs.edit().putLong("ui_at", System.currentTimeMillis()).apply() }

    /** The look as HQ names it: Frosted glass is a scheme there. */
    val sharedTheme: String get() = if (frosted) "frosted" else scheme

    /** Takes a look chosen in HQ or on the desktop when it is newer than Fit's own. */
    fun applyShared(theme: String, appearance: String, at: Long, reduce: Boolean? = null): Boolean {
        if (at <= uiAt || theme.isBlank()) return false
        prefs.edit().putString("scheme", theme).putBoolean("frosted", false)
            .putString("theme", ThemeMode.fromKey(appearance).key)
            .apply { if (reduce != null) putBoolean("reduce", reduce) }
            .putLong("ui_at", at).apply()
        return true
    }

    /** Calls [onChange] when the look changes from outside the app (HQ wrote it), so the screen can follow. */
    fun listen(onChange: () -> Unit): () -> Unit {
        val l = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if (key == "ui_at") onChange() }
        prefs.registerOnSharedPreferenceChangeListener(l)
        return { prefs.unregisterOnSharedPreferenceChangeListener(l) }
    }
}
