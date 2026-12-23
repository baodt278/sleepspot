package vn.local.sleepspot.core

import java.util.Random
import java.util.SortedSet

/** A sum that is easy enough to do half asleep, but not without thinking. */
class Sum(r: Random) {
    val question: String
    val answer: Int
    /** Four different numbers, the answer among them. */
    val choices: SortedSet<Int>

    init {
        val a = 3 + r.nextInt(7)
        val b = 3 + r.nextInt(7)
        val c = 2 + r.nextInt(18)
        question = "$a × $b + $c = ?"
        answer = a * b + c
        choices = sortedSetOf(answer)
        while (choices.size < 4) choices.add(maxOf(1, answer + r.nextInt(21) - 10))
    }
}
