package vn.local.sleepspot.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import vn.local.sleepspot.R
import vn.local.sleepspot.core.Gauge
import vn.local.sleepspot.core.tr

/** The moon on its way over the sky: how many minutes it takes to fall asleep. */
class SleepArc(dp: Float, c: Context, theme: Theme, value: Int) : Level(dp, theme, 0, 45, 1, value) {
    private val moon = c.getDrawable(R.drawable.ic_moon)!!.mutate().apply { setTint(onAccent) }

    init {
        p.textAlign = Paint.Align.CENTER
        p.strokeCap = Paint.Cap.ROUND
    }

    private fun radius() = min(width / 2f, height - 30 * dp) - EDGE * dp
    private fun middle() = radius() + EDGE * dp

    override fun at(x: Float, y: Float): Int = Gauge.arc(x - width / 2.0, (y - middle()).toDouble(), min, max)
    override fun grabs(x: Float, y: Float): Boolean = abs(hypot(x - width / 2f, y - middle()) - radius()) < 30 * dp && y < middle() + 24 * dp

    override fun onDraw(c: Canvas) {
        val x0 = width / 2f
        val y0 = middle()
        val rad = radius()
        val part = (value - min) / (max - min).toFloat()
        r.set(x0 - rad, y0 - rad, x0 + rad, y0 + rad)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 12 * dp
        p.color = bg
        c.drawArc(r, 180f, 180f, false, p)
        p.color = accent
        if (part > 0) c.drawArc(r, 180f, 180 * part, false, p)
        p.style = Paint.Style.FILL
        p.typeface = BOLD
        p.textSize = 12 * dp
        val down = (p.ascent() + p.descent()) / 2
        for (m in min..max step 15) {                       // marks inside the line
            val a = PI * (1 - (m - min) / (max - min).toDouble())
            val far = rad - 34 * dp
            label(c, "$m", x0 + far * cos(a).toFloat(), y0 - far * sin(a).toFloat() - down, 12f, dim)
        }
        val a = PI * (1 - part)
        val x = x0 + rad * cos(a).toFloat()
        val y = y0 - rad * sin(a).toFloat()
        p.color = accent
        val glow = .5f + .5f * sin(time * 1.6f)
        p.alpha = (30 + 40 * glow).roundToInt()
        c.drawCircle(x, y, (21 + 4 * glow) * dp, p)
        p.alpha = 255
        c.drawCircle(x, y, 18 * dp, p)
        val s = (11 * dp).roundToInt()
        moon.setBounds(x.roundToInt() - s, y.roundToInt() - s, x.roundToInt() + s, y.roundToInt() + s)
        moon.draw(c)
        label(c, "$value", x0, y0 - 14 * dp, 38f, text)
        label(c, tr("settings.minutes"), x0, y0 + 8 * dp, 14f, dim)
    }
    /** y is the line the letters stand on. */
    private fun label(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int) {
        p.textSize = size * dp; p.color = color
        c.drawText(s, x, y, p)
    }

    private companion object { const val EDGE = 26 }        // room for the moon outside the line
}
