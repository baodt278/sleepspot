package vn.local.sleepspot.core

import java.io.File
import kotlin.math.pow
import vn.local.sleepspot.*

/** The files in assets/defaults, so that a mistake in one is found here and not on a phone. */
class DefaultsTest {
    fun everyPlaylistIsALinkAndNoneComesTwice() {
        val l = Defaults.playlists()
        same(19, l.size)
        for (p in l) { same(listOf(p.uri), SpotifyLink.find(p.uri)); yes(p.name.isNotBlank()) }
        same(l.size, l.map { it.uri }.toSet().size)
        yes(l.any { it.on })
    }
    fun everyThemeIsComplete() {
        val l = Defaults.themes()
        same(20, l.toSet().size)
        for (t in l) {
            Defaults.light(t)
            for (part in listOf("bg", "card", "accent", "onAccent", "text", "dim")) same(1, Defaults.colors(t, part).size)
            same(2, Defaults.colors(t, "sleep").size); same(2, Defaults.colors(t, "wake").size); same(3, Defaults.colors(t, "ring").size)
        }
    }
    fun textCanBeReadInEveryTheme() {
        for (t in Defaults.themes()) for ((over, under) in listOf("text" to "bg", "text" to "card", "dim" to "card", "onAccent" to "accent"))
            yes(contrast(Defaults.colors(t, over)[0], Defaults.colors(t, under)[0]) >= 4.5)
    }
    fun everythingToChooseFromHasItsTextAndItsFiles() {
        for (id in listOf("vi", "en")) {
            speak(id)
            for (g in Defaults.list("greetings")) for (k in listOf("hello.$g", "hello.${g}_note")) no(tr(k) == k)
            for (s in Defaults.list("sounds")) no(tr("sound.$s") == "sound.$s")
            for (t in Defaults.themes()) no(tr("theme.$t") == "theme.$t")
        }
        for (s in Defaults.list("sounds")) for (part in listOf("tick", "lock")) yes(File("res/raw/${s}_$part.wav").exists())
        yes(Defaults.list("greetings").containsAll(Defaults.list("greetings.morning") + Defaults.list("greeting.usual")))
    }
    fun whatIsChosenAtFirstIsThere() {
        yes(Defaults.setting("theme") in Defaults.themes()); yes(Defaults.setting("sound") in Defaults.list("sounds"))
        yes(File("assets/lang/${Defaults.setting("lang")}.properties").exists())
    }

    /** As the rules for the web count it; 4.5 is what small text needs. */
    private fun contrast(a: Int, b: Int): Double { val (x, y) = listOf(light(a), light(b)).sortedDescending(); return (x + 0.05) / (y + 0.05) }
    private fun light(c: Int): Double {
        fun part(shift: Int): Double { val v = (c shr shift and 255) / 255.0; return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * part(16) + 0.7152 * part(8) + 0.0722 * part(0)
    }
}
