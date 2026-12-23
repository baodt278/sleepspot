package vn.local.sleepspot.core

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt

/** The arithmetic behind the ways to enter a time. */
object TimeEntry {
    /**
     * The hour under a finger on a 24-hour dial: 12, 1 … 11 on the outer ring, 0, 13 … 23 on the inner one.
     * x and y are measured from the centre, y pointing down.
     */
    fun hour(x: Double, y: Double, inner: Boolean): Int {
        val n = step(x, y, 12)
        return if (inner) (if (n == 0) 0 else n + 12) else if (n == 0) 12 else n
    }
    fun minute(x: Double, y: Double): Int = step(x, y, 60)
    fun inner(hour: Int): Boolean = hour == 0 || hour > 12

    /** Which of so many equal steps, clockwise from the top. */
    private fun step(x: Double, y: Double, count: Int): Int = (atan2(x, -y) / (2 * PI) * count).roundToInt().mod(count)

    /**
     * Adds a digit to a time being typed from left to right ("", "0", "06", "063", "0630"), so that it always stays a
     * real time. A digit that can only be the last of its pair gets its zero by itself: 6 gives "06". A full time
     * starts over. Null when the digit cannot come here, as 5 after 2.
     */
    fun type(typed: String, digit: Int): String? {
        val t = if (typed.length >= 4) "" else typed
        if (t.isEmpty() && digit > 2 || t.length == 2 && digit > 5) return "${t}0$digit"
        if (t == "2" && digit > 3) return null
        return t + digit
    }

    /** Hour and minute of what was typed so far, missing digits being zero. */
    fun read(typed: String): IntArray {
        val s = typed.padEnd(4, '0')
        return intArrayOf(s.substring(0, 2).toInt(), s.substring(2, 4).toInt())
    }
}
