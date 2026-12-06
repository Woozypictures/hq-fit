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

/**
 * Cleans a typed amount: a comma counts as a decimal point ("1,5" is 1.5) and only the first point is kept,
 * so a stray comma never turns 1.5 g into 15 g.
 */
fun decimalText(raw: String): String {
    val t = raw.replace(',', '.').filter { it.isDigit() || it == '.' }
    val i = t.indexOf('.')
    return if (i < 0) t else t.substring(0, i + 1) + t.substring(i + 1).replace(".", "")
}
