package uk.woozy.fit.ui

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * One Undo toast for the whole app. A screen that deletes something calls [offer]; the root shows
 * "<text>  Undo" for a few seconds on whatever screen is open, and runs [undo] if it's tapped.
 */
class UndoHost(private val show: (String, suspend () -> Unit) -> Unit) {
    fun offer(text: String, undo: suspend () -> Unit) = show(text, undo)
}

val LocalUndo = staticCompositionLocalOf { UndoHost { _, _ -> } }
