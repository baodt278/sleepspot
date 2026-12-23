package vn.local.sleepspot.core

import vn.local.sleepspot.*

class LoadingTest {
    /** What comes out in two minutes: how often the link was opened again, and how it ended. */
    private fun run(online: Boolean, state: (Int) -> Int): String {
        val l = Loading(3)
        var again = 0
        for (s in 1..120) when (l.next(state(s), online)) {
            Loading.AGAIN -> again++
            Loading.DONE -> return "$again done $s"
            Loading.GIVE_UP -> return "$again gave up $s"
        }
        return "$again never ended"
    }
    fun playsAtOnce() = same("0 done 5", run(true) { if (it < 3) 8 else 3 })
    fun aSlowNetworkIsLeftAlone() = same("0 done 27", run(true) { if (it < 25) 6 else 3 })
    fun loadingForEverEnds() = same("0 gave up 45", run(true) { 6 })
    fun opensTwiceMoreAtMost() { same("2 gave up 15", run(true) { 0 }); same("2 gave up 15", run(true) { 2 }) }
    fun theSecondTryCanWork() = same("1 done 10", run(true) { if (it < 8) 0 else 3 })
    fun offlineItOpensOnlyOnce() = same("0 gave up 9", run(false) { if (it < 5) 8 else 0 })
    fun musicKeptOnThePhonePlaysOffline() = same("0 done 4", run(false) { if (it < 2) 8 else 3 })
    fun withoutSpotifyItEndsToo() { same("2 gave up 45", run(true) { Loading.ABSENT }); same("0 gave up 45", run(false) { Loading.ABSENT }) }
    /** After a reboot. */
    fun aLinkForgottenWhileStartingIsOpenedAgain() = same("1 done 16", run(true) { if (it < 14) Loading.ABSENT else 3 })
    fun changingItsMindAllTheTimeEnds() = yes(run(true) { if (it % 3 == 0) 2 else 6 }.matches(Regex("[012] gave up 4\\d")))
}
