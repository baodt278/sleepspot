package vn.local.sleepspot.core

import java.util.Random

/** The ready-made greetings of the alarm screen, see assets/defaults/lists. The ids are saved on people's phones and name the texts hello.<id> and hello.<id>_note. */
object Greeting {
    /** Saved instead of an id: the user's own words, or a new one every time. */
    const val OWN = ""
    const val RANDOM = "random"
    /** Shown until something else is chosen. */
    fun usual(): String = Defaults.list("greeting.usual").first()
    fun all(): List<String> = Defaults.list("greetings")

    /** Any greeting that suits the hour, but not the one shown last time. */
    fun random(r: Random, hour: Int, last: String): String {
        val morning = Defaults.list("greetings.morning")
        val l = all().filter { it != last && (hour in 4..10 || it !in morning) }
        return l[r.nextInt(l.size)]
    }
}
