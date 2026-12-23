package vn.local.sleepspot.core

import vn.local.sleepspot.*

class CallingTest {
    /** The seconds at which the link is opened. */
    private fun run(until: Int, screen: (Int) -> Boolean, there: (Int) -> Boolean): String {
        val c = Calling()
        return (0 until until).filter { c.next(it, screen(it), there(it)) }.joinToString(" ")
    }
    fun opensOnceWhenSpotifyAnswers() = same("1", run(120, { it == 1 }, { it > 3 }))
    fun aSilentSpotifyIsCalledAgain() = same("1 11 21 31", run(60, { true }, { false }))
    fun itStopsInTheEnd() = same("1 11 21 31 61 91 121 151", run(1200, { true }, { false }))
    fun waitsForTheAlarmScreen() = same("3", run(60, { it == 3 }, { it > 5 }))
    fun withoutTheScreenItTriesAnyway() = same("4 14", run(20, { false }, { false }))
    /** The phone refused the first one; the user taps the notification and the alarm screen opens. */
    fun opensAsSoonAsTheScreenIsThere() { same("4 9 19", run(20, { it >= 9 }, { false })); same("4 9", run(20, { it >= 9 }, { true })) }
    fun anotherLinkStartsTheWaitAnew() {
        val c = Calling()
        yes(c.next(1, true, false)); c.opened(8, true)
        no(c.next(11, true, false)); yes(c.next(18, true, false))
    }
}
