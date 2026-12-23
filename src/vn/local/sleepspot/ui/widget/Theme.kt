package vn.local.sleepspot.ui.widget

import android.app.Activity
import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import vn.local.sleepspot.core.Defaults
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Prefs

/** A colour scheme from assets/defaults/themes.properties. The id is what gets saved. */
class Theme private constructor(val id: String) {
    val light = Defaults.light(id)
    val bg = color("bg")
    val card = color("card")
    val accent = color("accent")
    val onAccent = color("onAccent")
    val text = color("text")
    val dim = color("dim")
    /** The cards of the two modes. */
    val sleep = colors(id, "sleep")
    val wake = colors(id, "wake")
    val ring = colors(id, "ring")
    val good = if (light) Color(0xFF1E7D47) else Color(0xFF6FD99B)
    val bad = if (light) Color(0xFFB3261E) else Color(0xFFFF8A80)

    val name: String get() = tr("theme.$id")

    private fun color(part: String) = colors(id, part).single()

    companion object {
        /** In the order in which they are offered. */
        val ALL: List<Theme> by lazy { Defaults.themes().map(::Theme) }
        fun of(c: Context): Theme = Prefs.THEME[c].let { id -> ALL.firstOrNull { it.id == id } } ?: ALL.first()
        fun colors(theme: String, part: String): List<Color> = Defaults.colors(theme, part).map { Color(it) }

        /** The parts of a window that Android draws. The app does not draw behind the bars, so they can have colours of their own. */
        @Suppress("DEPRECATION")
        fun dress(a: Activity, behind: Color, top: Color, bottom: Color, light: Boolean) {
            a.window.setBackgroundDrawable(ColorDrawable(behind.int))
            a.window.statusBarColor = top.int
            a.window.navigationBarColor = bottom.int
            a.window.decorView.systemUiVisibility = if (light) View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0
        }
    }
}

/** The theme everything is drawn in. */
val LocalTheme = staticCompositionLocalOf<Theme> { error("no theme") }
