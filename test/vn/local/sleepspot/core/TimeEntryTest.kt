package vn.local.sleepspot.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import vn.local.sleepspot.*

class TimeEntryTest {
    private fun type(keys: String): String {
        val t = TimeEntry.read(keys.fold("") { s, k -> TimeEntry.type(s, k - '0') ?: s })
        return "${t[0]}:${t[1]}"
    }

    fun theFourSidesOfTheDial() {
        val sides = listOf(0.0 to -1.0, 1.0 to 0.0, 0.0 to 1.0, -1.0 to 0.0)
        same(listOf(12, 3, 6, 9), sides.map { (x, y) -> TimeEntry.hour(x, y, false) })
        same(listOf(0, 15, 18, 21), sides.map { (x, y) -> TimeEntry.hour(x, y, true) })
        same(listOf(0, 15, 30, 45), sides.map { (x, y) -> TimeEntry.minute(x, y) })
    }
    fun everyHourAndMinuteCanBeReached() {
        for (h in 0..23) { val a = PI * 2 * (h % 12) / 12; same(h, TimeEntry.hour(sin(a), -cos(a), TimeEntry.inner(h))) }
        for (m in 0..59) { val a = PI * 2 * m / 60; same(m, TimeEntry.minute(sin(a), -cos(a))) }
    }
    fun justLeftOfTheTopIsTheNearestStep() {
        same(0, TimeEntry.minute(-0.01, -1.0)); same(59, TimeEntry.minute(-0.1, -1.0)); same(12, TimeEntry.hour(-0.1, -1.0, false))
    }
    fun typingATime() {
        same("6:30", type("0630")); same("6:30", type("630")); same("23:59", type("2359")); same("7:50", type("75")); same("0:0", type(""))
        same("14:7", type("147"))
    }
    fun impossibleDigitsAreRefused() {
        same(null, TimeEntry.type("2", 4))
        same("23:0", type("2453"))               // 4 and 5 are refused, 3 fits
        same("6:0", type("06306"))               // a full time starts over
    }
    fun whateverIsTypedIsARealTime() {
        for (n in 0 until 100_000) { val (h, m) = type(n.toString().padStart(5, '0')).split(':').map(String::toInt); yes(h < 24 && m < 60) }
    }
}
