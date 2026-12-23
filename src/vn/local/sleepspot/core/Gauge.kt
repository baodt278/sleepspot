package vn.local.sleepspot.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Turns the place of a finger into a value. */
object Gauge {
    /** On a half circle that runs from min on the left, over the top, to max on the right. x, y from its centre, y down. */
    fun arc(x: Double, y: Double, min: Int, max: Int): Int {
        val part = if (y > 0) (if (x < 0) 0.0 else 1.0) else 1 - atan2(abs(y), x) / PI
        return min + (part * (max - min)).roundToInt()
    }

    /** On a ruler with a line for every step; the nearest line counts. x from the first line, width to the last one. */
    fun ticks(x: Double, width: Double, step: Int, min: Int, max: Int): Int {
        val n = (max - min) / step
        return min + step * (x / width * n).roundToInt().coerceIn(0, n)
    }

    /** On a row of bars, one for every step up to max; the bar under the finger is the last one lit. x from the left. */
    fun bars(x: Double, width: Double, step: Int, min: Int, max: Int): Int =
        (ceil(x / width * (max / step)).toInt() * step).coerceIn(min, max)
}
