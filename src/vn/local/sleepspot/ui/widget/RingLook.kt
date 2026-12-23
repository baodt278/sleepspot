package vn.local.sleepspot.ui.widget

import androidx.compose.ui.graphics.Color
import vn.local.sleepspot.core.Defaults
import vn.local.sleepspot.core.Greeting
import vn.local.sleepspot.core.Weather
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Prefs

/** How the alarm screen looks: its background colours, pattern and greeting. */
object RingLook {
    fun names(): List<String> = (listOf("match_the_app") + Defaults.ringBacks()).map { tr("ringback.$it") }

    /** From top to bottom. */
    fun colors(t: Theme, n: Int): List<Color> = if (n == 0) t.ring else Theme.colors("ringback", Defaults.ringBacks()[n - 1])

    /** The moving picture that was chosen; it can be "weather". */
    fun motion(s: Saved): String = Motion.chosen(s[Prefs.RING_MOTION], s[Prefs.RING_PATTERN])
    /** What to show for it now; for "weather" what fits the sky. */
    fun scene(id: String, now: Weather.Now?): String = if (id != "weather") id else if (now == null) "clouds" else Weather.scene(now.sky, now.night)

    /** A greeting and the line under it. */
    data class Words(val hello: String, val note: String)

    /** For what was saved in RING_HELLO; random is what to show if that says so. */
    fun greeting(s: Saved, random: String): Words {
        val id = chosen(s).let { if (it == Greeting.RANDOM) random else it }
        return if (id in Greeting.all()) Words(tr("hello.$id"), tr("hello.${id}_note")) else own(s)
    }

    /** What is really shown: the usual greeting as long as the user has not written one. */
    fun chosen(s: Saved): String {
        val id = s[Prefs.RING_HELLO]
        return if (id == Greeting.RANDOM || id in Greeting.all()) id else if (written(s)) Greeting.OWN else Greeting.usual()
    }
    fun written(s: Saved): Boolean = s[Prefs.RING_TEXT].isNotEmpty() || s[Prefs.RING_NOTE].isNotEmpty()
    fun own(s: Saved): Words = words(s[Prefs.RING_TEXT], s[Prefs.RING_NOTE])

    /** The user's words, with the usual greeting for what was left empty. */
    fun words(hello: String, note: String): Words {
        val usual = "hello." + Greeting.usual()
        return Words(hello.ifEmpty { tr(usual) }, if (hello.isEmpty() && note.isEmpty()) tr(usual + "_note") else note)
    }
}
