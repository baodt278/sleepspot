package vn.local.sleepspot.ui.widget

import android.graphics.Canvas
import kotlin.math.roundToInt
import kotlin.math.sin
import vn.local.sleepspot.core.Gauge
import vn.local.sleepspot.core.tr

/** A row of bars that grow to the right, 5 % each; the lit ones are the volume. */
class VolumeBars(dp: Float, theme: Theme, value: Int) : Level(dp, theme, 10, 100, 5, value) {

    private fun word(v: Int) = tr(if (v <= 30) "volume.quiet" else if (v <= 60) "volume.medium" else if (v <= 85) "volume.loud" else "volume.very_loud")

    override fun at(x: Float, y: Float): Int = Gauge.bars(x.toDouble(), width.toDouble(), step, min, max)
    override fun loudness(v: Int): Float = .1f + .9f * v / 100

    override fun onDraw(c: Canvas) {
        val n = max / step
        val gap = 4 * dp
        val w = (width - gap * (n - 1)) / n
        val h = height - HEAD * dp
        val low = height
        val at = glide() / step - 1
        for (i in 0 until n) {
            val x = i * (w + gap)
            r.set(x, low - h * (.22f + .78f * i / (n - 1)), x + w, low)
            p.color = accent
            val wave = .5f + .5f * sin(time * 3 - i * .55f)
            p.alpha = if (i * step < value) (110 + 105f * i / (n - 1) + 40 * wave).roundToInt() else 34
            c.drawRoundRect(r, w / 2, w / 2, p)
        }
        bubble(c, "$value% · ${word(value)}", at * (w + gap) + w / 2, low - h * (.22f + .78f * at / (n - 1)) - 2 * dp)
    }
}
