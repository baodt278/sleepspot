package vn.local.sleepspot.ui.widget

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import vn.local.sleepspot.core.StopWay

/** A small moving drawing of a way to stop the alarm. */
class StopSample(dp: Float, t: Theme, private val way: Int) : Drawing(dp) {
    private val card = t.card.int
    private val accent = t.accent.int
    private val on = t.onAccent.int
    private val text = t.text.int
    private val dim = t.dim.int

    override fun onDraw(c: Canvas) {
        val x = width / 2f
        val y = height / 2f
        val w = min(width - 12 * dp, 120 * dp)
        val at = part(time / 3)              // one round takes three seconds
        when (way) {
            StopWay.TAP -> {
                box(c, x, y, w, 34 * dp, 17f, card)
                p.color = accent
                for (i in 0 until 2) {
                    val out = part(at * 2 + i * .5f)
                    p.alpha = (130 * (1 - out)).roundToInt()
                    c.drawCircle(x, y, (8 + 22 * out) * dp, p)
                }
                p.alpha = 255
                c.drawCircle(x, y, (8 - 1.5f * max(0f, sin(at * 12.57f))) * dp, p)
            }
            StopWay.SLIDE -> {
                box(c, x, y, w, 34 * dp, 17f, card)
                val knob = x - w / 2 + 17 * dp + (w - 34 * dp) * ease(at * 1.8f - .3f)
                for (i in 0 until 3) { val go = x + (4 + i * 13) * dp; if (go > knob + 18 * dp) word(c, "›", go, y - 2 * dp, 24f, accent) }
                p.color = accent
                c.drawCircle(knob, y, 14 * dp, p)
            }
            StopWay.HOLD -> {
                p.style = Paint.Style.STROKE; p.strokeWidth = 6 * dp; p.strokeCap = Paint.Cap.ROUND
                p.color = card
                c.drawCircle(x, y, 28 * dp, p)
                p.color = accent
                r.set(x - 28 * dp, y - 28 * dp, x + 28 * dp, y + 28 * dp)
                c.drawArc(r, -90f, 360 * min(1f, at * 1.5f), false, p)
                p.style = Paint.Style.FILL
                word(c, "2s", x, y, 17f, text)
            }
            StopWay.MANY -> for (i in 0 until 10) {
                p.color = if (i < at * 14) accent else card
                c.drawCircle(x + (i % 5 - 2) * 22 * dp, y + (i / 5 * 2 - 1) * 12 * dp, 8 * dp, p)
            }
            else -> {
                word(c, "7 × 8 = ?", x, y - 15 * dp, 17f, text)
                for ((i, s) in listOf("54", "56", "63").withIndex()) {
                    val lit = i == 1 && at > .45f
                    box(c, x + (i - 1) * 38 * dp, y + 17 * dp, 34 * dp, 26 * dp, 9f, if (lit) accent else card)
                    word(c, s, x + (i - 1) * 38 * dp, y + 17 * dp, 13f, if (lit) on else dim)
                }
            }
        }
    }
}
