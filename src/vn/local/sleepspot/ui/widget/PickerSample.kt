package vn.local.sleepspot.ui.widget

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/** A small moving drawing of a TimeInput style, for the tiles in the Look tab. */
class PickerSample(dp: Float, t: Theme, private val style: Int) : Drawing(dp) {
    private val card = t.card.int
    private val accent = t.accent.int
    private val on = t.onAccent.int
    private val text = t.text.int
    private val dim = t.dim.int

    override fun onDraw(c: Canvas) {
        val mid = width / 2f
        val y = height / 2f
        val t = time / 1.5f
        val turn = floor(t) + ease((t - floor(t)) * 3 - 2)              // stands, then goes on by one
        when (style) {
            TimeInput.DIAL -> dial(c, mid, y, turn)
            TimeInput.KEYS -> keys(c, mid, y, turn)
            else -> {
                column(c, mid - 28 * dp, y, 6, 0f)                          // only the minutes move
                column(c, mid + 28 * dp, y, 30, turn)
                word(c, ":", mid, y, 17f, accent)
            }
        }
    }

    private fun dial(c: Canvas, mid: Float, y: Float, turn: Float) {
        fun x(i: Float) = mid + 30 * dp * sin(i * PI / 6).toFloat()
        fun h(i: Float) = y - 30 * dp * cos(i * PI / 6).toFloat()
        p.color = card
        c.drawCircle(mid, y, 38 * dp, p)
        p.color = dim
        for (i in 0 until 12) c.drawCircle(x(i.toFloat()), h(i.toFloat()), 1.8f * dp, p)
        p.color = accent
        p.strokeWidth = 2 * dp
        c.drawLine(mid, y, x(turn), h(turn), p)
        c.drawCircle(x(turn), h(turn), 6 * dp, p)
        c.drawCircle(mid, y, 2.5f * dp, p)
    }

    private fun keys(c: Canvas, mid: Float, y: Float, turn: Float) {
        val down = intArrayOf(0, 6, 2, 9)[turn.roundToInt() % 4] - 1
        for (i in 0 until 9) {
            val x = mid + (i % 3 - 1) * 30 * dp
            val h = y + (i / 3 - 1) * 26 * dp
            box(c, x, h, 26 * dp, 22 * dp, 8f, if (i == down) accent else card)
            word(c, "${i + 1}", x, h, 12f, if (i == down) on else text)
        }
    }

    private fun column(c: Canvas, x: Float, y: Float, first: Int, turn: Float) {
        if (style == TimeInput.STEPS) {
            box(c, x, y - 28 * dp, 40 * dp, 18 * dp, 9f, card)
            box(c, x, y + 28 * dp, 40 * dp, 18 * dp, 9f, card)
            word(c, two(first + turn.roundToInt() % 20), x, y, 19f, text)
            word(c, "+", x, y - 28 * dp, 14f, accent)
            word(c, "−", x, y + 28 * dp, 14f, accent)
            return
        }
        if (style == TimeInput.GEAR) {
            box(c, x, y, 46 * dp, 78 * dp, 8f, card)
            p.style = Paint.Style.STROKE; p.strokeWidth = 1.4f * dp
            box(c, x, y, 40 * dp, 26 * dp, 6f, accent)
            p.style = Paint.Style.FILL
        } else for (side in listOf(-1, 1)) box(c, x, y + side * 15 * dp, 36 * dp, 1.6f * dp, 0f, accent)
        val now = first + floor(turn).toInt() % 20
        val go = turn - floor(turn)
        c.save()
        c.clipRect(x - 24 * dp, y - 38 * dp, x + 24 * dp, y + 38 * dp)
        for (k in -1..2) {
            val off = k - go
            val near = max(0f, 1 - abs(off))
            word(c, two(now + k), x, y + off * 27 * dp, 12 + 7 * near, if (near < .5f) dim else if (style == TimeInput.FLAT) accent else text)
        }
        c.restore()
    }
}
