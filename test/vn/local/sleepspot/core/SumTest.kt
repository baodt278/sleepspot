package vn.local.sleepspot.core

import java.util.Random
import vn.local.sleepspot.*

class SumTest {
    fun alwaysFourChoicesWithTheRightAnswerAmongThem() {
        for (seed in 0L until 5000) {
            val s = Sum(Random(seed))
            same(4, s.choices.size)
            yes(s.answer in s.choices)
            yes(s.choices.first() > 0)
            val p = s.question.split(' ')            // a × b + c = ?
            same(s.answer, p[0].toInt() * p[2].toInt() + p[4].toInt())
        }
    }
}
