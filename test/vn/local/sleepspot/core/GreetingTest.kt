package vn.local.sleepspot.core

import java.util.Random
import vn.local.sleepspot.*

class GreetingTest {
    private fun seen(hour: Int, last: String): Set<String> { val r = Random(1); return List(500) { Greeting.random(r, hour, last) }.toSet() }
    fun everyGreetingTurnsUpInTheMorning() = same(Greeting.all().toSet(), seen(6, ""))
    fun neverTheSameTwiceInARow() { for (id in Greeting.all()) no(id in seen(6, id)) }
    fun noGoodMorningAfterANap() {
        for (h in listOf(0, 3, 11, 14, 23)) { no("morning" in seen(h, "")); no("sun" in seen(h, "")) }
        yes("morning" in seen(4, "")); yes("sun" in seen(10, ""))
    }
}
