package vn.local.sleepspot.ui.widget

import android.graphics.Canvas
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import vn.local.sleepspot.core.Gauge

/** A ruler: one line for every step, rising like a wave where the value is, with the value in a bubble above. */
class Ticks(dp: Float, theme: Theme, min: Int, max: Int, step: Int, value: Int, private val say: (Int) -> String) : Level(dp, theme, min, max, step, value) {

    override fun at(x: Float, y: Float): Int = Gauge.ticks(x - 6.0 * dp, width - 12.0 * dp, step, min, max)

    override fun onDraw(c: Canvas) {
        val n = (max - min) / step
        val gap = (width - 12 * dp) / n
        val h = height - HEAD * dp
        val mid = height - h / 2
        val here = (glide() - min) / step
        val t = time * 2.4f
        for (i in 0..n) {
            val far = (i - here) / 2.2f
            val near = exp(-far * far)
            val tall = h * (.3f + near * (.64f + .06f * sin(t - abs(far) * 2)))
            val x = 6 * dp + i * gap
            val chosen = i == here.roundToInt()
            val w = (if (chosen) 3f else 1.6f) * dp
            r.set(x - w, mid - tall / 2, x + w, mid + tall / 2)
            p.color = if (i <= here.roundToInt()) accent else dim
            p.alpha = if (chosen) 255 else if (i < here) 170 else 80
            c.drawRoundRect(r, w, w, p)
        }
        bubble(c, say(value), 6 * dp + here * gap, height - h - 2 * dp)
    }
}
