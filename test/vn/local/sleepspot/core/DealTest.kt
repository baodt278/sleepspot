package vn.local.sleepspot.core

import java.util.Random
import vn.local.sleepspot.*

class DealTest {
    private fun names(from: Int, to: Int) = (from until to).map { "spotify:playlist:${it * 7919}" }
    private fun apart(d: IntArray) {
        yes(d.all { it in 0..15 })
        for (i in 0..d.size - 12) same(12, d.slice(i until i + 12).toSet().size)
    }
    fun twelveInARowAreAllDifferent() {
        for (seed in 0L until 50) apart(Deal.shuffled(60, 16, Random(seed)))
        apart(Deal.byName(names(0, 60), 16))
    }
    fun aNewOneInFrontChangesNoneOfTheOthers() = same(Deal.byName(names(1, 20), 16).toList(), Deal.byName(names(0, 20), 16).drop(1))
    /** They were saved by nobody, but people know their playlists by them. */
    fun theSameNamesAsBeforeGetTheSamePictures() = same(OLD, Deal.byName(names(0, 12), 16).joinToString(" "))
    fun anotherOneIsNeverTheSame() {
        val r = Random(1)
        for (i in 0 until 200) { val k = Deal.other(i % 16, 16, r); yes(k != i % 16 && k in 0..15) }
    }
    private companion object { const val OLD = "13 9 1 7 12 11 10 14 2 6 8 5" }
}
