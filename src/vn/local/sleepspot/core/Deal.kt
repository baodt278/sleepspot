package vn.local.sleepspot.core

import java.util.Random

/** Hands out one of n pictures to each thing in a list, so that the same one never comes twice close together. */
object Deal {
    /** Goes by the names, so everything keeps its picture. From the end, because new things are put in front. */
    fun byName(names: List<String>, n: Int): IntArray =
        deal(IntArray(names.size) { Math.floorMod((names[it].hashCode() * 31) shr 3, n) }, n)

    fun shuffled(count: Int, n: Int, r: Random): IntArray = deal(IntArray(count) { r.nextInt(n) }, n)

    /** Another one than now. */
    fun other(now: Int, n: Int, r: Random): Int = (now + 1 + r.nextInt(n - 1)) % n

    private fun deal(wish: IntArray, n: Int): IntArray {
        val out = IntArray(wish.size)
        val near = ArrayDeque<Int>()
        for (i in wish.indices.reversed()) {
            var k = wish[i]
            while (k in near) k = (k + 1) % n
            out[i] = k
            near.addLast(k)
            if (near.size > n * 3 / 4 - 1) near.removeFirst()
        }
        return out
    }
}
