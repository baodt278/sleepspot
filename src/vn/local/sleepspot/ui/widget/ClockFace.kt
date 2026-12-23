package vn.local.sleepspot.ui.widget

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import vn.local.sleepspot.core.tr

/** A time in the style the user picked. fixed: that time, or 0 for now; hands and digits glide either way. sample: a minute passes every three seconds, to show how it changes. */
class ClockFace(dp: Float, private val style: Int, private val fixed: Long, private val text: Int, private val dim: Int, private val accent: Int,
                private val panel: Int, private val sample: Boolean = false) : Drawing(dp) {
    private val moon = Path()
    private val bite = Path()
    private var shown = ""               // "0630"
    private var before = ""
    private var since = 0L
    private var go = 1f                  // 0..1, how far the new digits have come in

    override fun onDraw(c: Canvas) {
        val real = System.currentTimeMillis()
        val k = Calendar.getInstance()
        val s = k.get(Calendar.SECOND) + if (Beat.on()) k.get(Calendar.MILLISECOND) / 1000f else 0f
        if (fixed != 0L) k.timeInMillis = fixed
        if (sample && Beat.on()) k.add(Calendar.MINUTE, (real / 3000 % 20).toInt())
        val h = k.get(Calendar.HOUR_OF_DAY)
        val m = k.get(Calendar.MINUTE)
        val now = two(h) + two(m)
        if (now != shown) {
            before = shown.ifEmpty { now }
            shown = now
            since = real
        }
        go = if (!Beat.on()) 1f else ease((real - since) / CHANGE)
        val w = width
        val ht = height
        val x = w / 2
        val y = ht / 2
        val size = min(ht * .76f, w * .36f)
        val rad = min(w, ht) / 2 - 3 * dp
        p.strokeCap = Paint.Cap.ROUND
        when (style) {
            THIN -> time(c, x, y, size, text, LIGHT, s)
            BOLD -> time(c, x, y, size, text, HEAVY, s)
            OUTLINE -> {
                p.strokeWidth = size * .028f; p.strokeJoin = Paint.Join.ROUND
                time(c, x, y, size, text, HEAVY, s)
            }
            NEON -> neon(c, x, y, size, s)
            STACKED -> stacked(c, x, y, min(ht * .56f, w * .6f))
            DRUMS -> drums(c, x, y, min(ht * .8f, w * .27f))
            LED -> led(c, colon(s), w, ht)
            DOTS -> dots(c, w, ht, s)
            FLIP -> { flip(c, 0, w, ht, -1); flip(c, 2, w, ht, 1) }
            RINGS -> rings(c, h, m, s, x, y, rad)
            TICKS -> ticks(c, s, x, y, rad)
            SKY -> sky(c, h * 60 + m, x, w, ht, s)
            ORBIT -> orbit(c, h * 60 + m, s, x, y, rad)
            else -> dial(c, h, m, s, x, y, rad)
        }
        p.style = Paint.Style.FILL
    }

    /** The colon breathes once in two seconds. */
    private fun colon(s: Float) = if (Beat.on()) .3f + .7f * (.5f + .5f * cos(s * PI).toFloat()) else 1f

    private fun digits(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int, f: Typeface) {
        p.style = Paint.Style.FILL
        font(size, color, f)
        c.drawText(s, x, y - (p.ascent() + p.descent()) / 2, p)
    }
    private fun font(size: Float, color: Int, f: Typeface) {
        p.color = color; p.typeface = f; p.textSize = size
        p.textAlign = Paint.Align.CENTER; p.fontFeatureSettings = "tnum"
    }

    /** One of the four digits; while it changes the old one leaves upwards and the new one follows. */
    private fun digit(c: Canvas, i: Int, x: Float, y: Float, size: Float) {
        val now = shown.substring(i, i + 1)
        val old = before.substring(i, i + 1)
        val base = y - (p.ascent() + p.descent()) / 2
        if (go >= 1 || now == old) { c.drawText(now, x, base, p); return }
        val alpha = p.alpha
        p.alpha = (alpha * (1 - go)).roundToInt()
        c.drawText(old, x, base - size * .5f * go, p)
        p.alpha = (alpha * go).roundToInt()
        c.drawText(now, x, base + size * .5f * (1 - go), p)
        p.alpha = alpha
    }
    /** 06:30 around x, y; the outlined style draws only the edges. */
    private fun time(c: Canvas, x: Float, y: Float, size: Float, color: Int, f: Typeface, s: Float) {
        p.style = if (style == OUTLINE) Paint.Style.STROKE else Paint.Style.FILL
        font(size, color, f)
        val one = p.measureText("0")
        val mid = p.measureText(":")
        for (i in 0 until 4) digit(c, i, x + (i - 1.5f) * one + (if (i < 2) -mid else mid) / 2, y, size)
        val alpha = p.alpha
        p.alpha = (alpha * colon(s)).roundToInt()
        c.drawText(":", x, y - (p.ascent() + p.descent()) / 2 - size * .04f, p)
        p.alpha = alpha
    }

    /** Tubes that glow, now a little more, now a little less. */
    private fun neon(c: Canvas, x: Float, y: Float, size: Float, s: Float) {
        val on = .5f + .5f * sin(time * 1.9f)
        p.setShadowLayer(size * .18f, 0f, 0f, clear((120 + 135 * on).roundToInt(), accent))      // the same width each time: a new one would have to be blurred again
        time(c, x, y, size, accent, LIGHT, s)
        p.clearShadowLayer()
        time(c, x, y, size, clear(0xCC), LIGHT, s)
    }

    private fun stacked(c: Canvas, x: Float, y: Float, size: Float) {
        p.style = Paint.Style.FILL
        for (row in 0 until 2) {
            font(size, if (row == 0) text else accent, HEAVY)
            val one = p.measureText("0") * .97f
            for (i in 0 until 2) digit(c, row * 2 + i, x + (i - .5f) * one, y + (row - .5f) * size * .82f, size)
        }
    }

    /** Four drums; the numbers before and after can just be seen. */
    private fun drums(c: Canvas, x: Float, y: Float, high: Float) {
        val wide = high * .72f
        val gap = high * .1f
        val size = high * .62f
        p.style = Paint.Style.FILL
        for (i in 0 until 4) {
            val at = x + (i - 1.5f) * (wide + gap) + if (i < 2) -gap else gap
            r.set(at - wide / 2, y - high / 2, at + wide / 2, y + high / 2)
            p.color = panel
            c.drawRoundRect(r, high * .12f, high * .12f, p)
            c.save()
            c.clipRect(r)
            val now = shown[i].digitToInt()
            val old = before[i].digitToInt()
            val full = if (i == 2) 6 else if (i == 0) 3 else 10
            val part = if (now == old) 1f else go
            font(size, text, Drawing.BOLD)
            val base = y - (p.ascent() + p.descent()) / 2
            for (n in -2..1) {
                val off = n + 1 - part
                val v = when (n) {
                    -1 -> if (part >= 1) (now + full - 1) % full else old
                    0 -> now
                    1 -> (now + 1) % full
                    else -> (old + full - 1) % full
                }
                p.alpha = (255 * max(.16f, 1 - 1.1f * abs(off))).roundToInt()
                c.drawText("$v", at, base + off * size * .95f, p)
            }
            c.restore()
        }
        p.color = accent
        c.drawCircle(x, y - high * .15f, high * .035f, p)
        c.drawCircle(x, y + high * .15f, high * .035f, p)
    }

    /** A board of lamps with a light running over it. */
    private fun dots(c: Canvas, w: Float, h: Float, s: Float) {
        val u = min(w / 27, h / 8.2f)
        val left = w / 2 - 12 * u
        val top = h / 2 - 3 * u
        val shine = part(time / 4) * 60 - 10
        p.style = Paint.Style.FILL
        for (i in 0 until 4) {
            val col = i * 6 + if (i > 1) 2 else 0
            val now = MATRIX[shown[i].digitToInt()]
            val old = MATRIX[before[i].digitToInt()]
            for (y in 0 until 7) for (x in 0 until 5) {
                val on = (now[y] shr (4 - x) and 1) * go + (old[y] shr (4 - x) and 1) * (1 - go)
                val near = max(0f, 1 - abs(col + x + y * .5f - shine) / 5)
                p.color = accent
                p.alpha = (28 + (177 + 50 * near) * on).roundToInt()
                c.drawCircle(left + (col + x) * u, top + y * u, u * (.36f + .05f * on * near), p)
            }
        }
        p.color = accent
        p.alpha = (255 * colon(s)).roundToInt()
        for (y in intArrayOf(2, 4)) c.drawCircle(left + 12 * u, top + y * u, u * .4f, p)
        p.alpha = 255
    }

    /** Hours, minutes and seconds as three rings that fill up. */
    private fun rings(c: Canvas, h: Int, m: Int, s: Float, x: Float, y: Float, rad: Float) {
        val part = floatArrayOf((h % 12 * 60 + m) / 720f, (m * 60 + s) / 3600f, s / 60)
        val color = intArrayOf(accent, text, dim)
        val w = rad * .095f
        p.style = Paint.Style.STROKE
        p.strokeWidth = w
        for (i in 0 until 3) {
            val at = rad - w / 2 - i * w * 1.45f
            r.set(x - at, y - at, x + at, y + at)
            p.color = color[i]; p.alpha = 38
            c.drawArc(r, 0f, 360f, false, p)
            p.alpha = 255
            c.drawArc(r, -90f, max(.5f, part[i] * 360), false, p)
        }
        time(c, x, y, rad * .42f, text, LIGHT, s)
    }

    /** Sixty marks light up one by one with the seconds. */
    private fun ticks(c: Canvas, s: Float, x: Float, y: Float, rad: Float) {
        p.style = Paint.Style.STROKE
        for (i in 0 until 60) {
            val back = s - i
            val on = if (back < 0) 0f else min(1f, back * 2) * (.45f + .55f * max(0f, 1 - back / 14))
            val a = Math.toRadians(i * 6.0)
            val from = rad * (if (i % 5 == 0) .83f else .88f) - rad * .03f * max(0f, 1 - abs(back) / 2)
            p.strokeWidth = rad * .022f
            p.color = if (on > 0) accent else dim
            p.alpha = if (on > 0) (60 + 195 * on).roundToInt() else 60
            ray(c, x, y, a, from, rad * .97f)
        }
        p.alpha = 255
        time(c, x, y, rad * .54f, text, LIGHT, s)
    }
    /** A line away from x, y; a = 0 is up. */
    private fun ray(c: Canvas, x: Float, y: Float, a: Double, from: Float, to: Float) {
        val sin = sin(a).toFloat()
        val cos = cos(a).toFloat()
        c.drawLine(x + sin * from, y - cos * from, x + sin * to, y - cos * to, p)
    }

    /** The sun by day and the moon by night on their way from left to right. now: minutes since midnight. */
    private fun sky(c: Canvas, now: Int, x: Float, w: Float, ht: Float, s: Float) {
        val rad = min(w * .42f, ht * .74f)
        val y = ht * .88f
        val t = time
        val day = now in 360 until 1080
        val a = PI * (1 - ((now + 1440 - (if (day) 360 else 1080)) % 1440) / 720.0)
        val sx = x + rad * cos(a).toFloat()
        val sy = y - rad * sin(a).toFloat()
        val z = rad * .105f
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.6f * dp
        p.color = dim; p.alpha = 90
        r.set(x - rad, y - rad, x + rad, y + rad)
        c.drawArc(r, 180f, 180f, false, p)
        c.drawLine(x - rad * 1.13f, y, x + rad * 1.13f, y, p)
        p.style = Paint.Style.FILL
        if (!day) for (i in 0 until 9) {
            p.color = text
            p.alpha = (40 + 130 * (.5f + .5f * sin(t * (1 + .2f * i) + i * 2))).roundToInt()
            val q = PI * part(i * .618f + .1f)
            val far = rad * (.72f + .2f * part(i * .37f))
            c.drawCircle(x + far * cos(q).toFloat(), y - far * sin(q).toFloat(), 1.3f * dp, p)
        }
        p.color = accent
        val glow = .5f + .5f * sin(t * 1.4f)
        p.alpha = (28 + 26 * glow).roundToInt()
        c.drawCircle(sx, sy, z * (1.7f + .25f * glow), p)
        p.alpha = 255
        if (day) {
            c.drawCircle(sx, sy, z, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = z * .2f
            for (i in 0 until 8) ray(c, sx, sy, i * PI / 4 + t * .25f, z * 1.35f, z * 1.75f)
        } else {
            moon.reset(); bite.reset()
            moon.addCircle(sx, sy, z * 1.15f, Path.Direction.CW)
            bite.addCircle(sx + z * .55f, sy - z * .35f, z, Path.Direction.CW)
            moon.op(bite, Path.Op.DIFFERENCE)
            c.drawPath(moon, p)
        }
        time(c, x, y - rad * .38f, rad * .4f, text, LIGHT, s)
    }

    /** Two flaps; the upper half of the old number falls and turns into the lower half of the new one. from: the first of its two digits. */
    private fun flip(c: Canvas, from: Int, w: Float, h: Float, side: Int) {
        val ph = h * .92f
        val pw = min(ph * 1.12f, w * .44f)
        val x = w / 2 + side * (pw / 2 + 5 * dp)
        val y = h / 2
        val size = min(ph * .74f, pw * .74f)
        val now = shown.substring(from, from + 2)
        val old = before.substring(from, from + 2)
        val part = if (now == old) 1f else go
        /** open: 1 = lies flat, 0 = seen from its edge. */
        fun half(s: String, upper: Boolean, open: Float) {
            c.save()
            c.scale(1f, max(.01f, open), x, y)
            if (upper) c.clipRect(x - pw / 2, y - ph / 2, x + pw / 2, y) else c.clipRect(x - pw / 2, y, x + pw / 2, y + ph / 2)
            r.set(x - pw / 2, y - ph / 2, x + pw / 2, y + ph / 2)
            p.style = Paint.Style.FILL; p.color = panel
            c.drawRoundRect(r, ph * .13f, ph * .13f, p)
            digits(c, s, x, y, size, text, Drawing.BOLD)
            c.restore()
        }
        half(now, true, 1f)
        half(if (part < 1) old else now, false, 1f)
        if (part < .5f) half(old, true, 1 - 2 * part)
        else if (part < 1) half(now, false, 2 * part - 1)
        p.style = Paint.Style.FILL; p.color = 0x66000000
        c.drawRect(x - pw / 2, y - dp, x + pw / 2, y + dp, p)
    }

    private fun led(c: Canvas, colon: Float, w: Float, ht: Float) {
        val dh = min(ht * .8f, w * .3f)
        val dw = dh * .54f
        val gap = dh * .2f
        val mid = dh * .3f
        val left = w / 2 - (4 * dw + 2 * gap + mid) / 2
        val y = ht / 2 - dh / 2
        for (i in 0 until 4) lamps(c, shown[i].digitToInt(), left + i * dw + (i + 1) / 2 * gap + if (i > 1) mid else 0f, y, dw, dh)
        p.style = Paint.Style.FILL; p.color = accent; p.alpha = (255 * colon).roundToInt()
        val x = left + 2 * dw + gap + mid / 2
        c.drawCircle(x, y + dh * .32f, dh * .055f, p)
        c.drawCircle(x, y + dh * .68f, dh * .055f, p)
        p.alpha = 255
    }

    /** A digit of seven lamps, see LIT. */
    private fun lamps(c: Canvas, v: Int, x: Float, y: Float, w: Float, h: Float) {
        val t = h * .1f
        val g = t * .62f
        val mid = h / 2
        p.style = Paint.Style.STROKE; p.strokeWidth = t; p.color = accent
        fun lamp(i: Int, x1: Float, y1: Float, x2: Float, y2: Float) {
            p.alpha = if (i in LIT[v]) 255 else 26
            c.drawLine(x + x1, y + y1, x + x2, y + y2, p)
        }
        lamp(0, g, 0f, w - g, 0f)
        lamp(1, 0f, g, 0f, mid - g)
        lamp(2, w, g, w, mid - g)
        lamp(3, g, mid, w - g, mid)
        lamp(4, 0f, mid + g, 0f, h - g)
        lamp(5, w, mid + g, w, h - g)
        lamp(6, g, h, w - g, h)
        p.alpha = 255
    }

    private fun plate(c: Canvas, x: Float, y: Float, rad: Float) {
        p.style = Paint.Style.FILL; p.color = panel
        c.drawCircle(x, y, rad, p)
        p.style = Paint.Style.STROKE
    }

    /** The whole day as a ring that fills up. */
    private fun orbit(c: Canvas, now: Int, s: Float, x: Float, y: Float, rad: Float) {
        plate(c, x, y, rad)
        val w = rad * .09f
        val day = now / 1440f * 360
        r.set(x - rad + w, y - rad + w, x + rad - w, y + rad - w)
        p.strokeWidth = w; p.color = dim; p.alpha = 60
        c.drawArc(r, 0f, 360f, false, p)
        p.color = accent
        c.drawArc(r, -90f, max(1f, day), false, p)
        // a light at the end, and a small one that goes round once a minute
        val at = Math.toRadians(day.toDouble())
        val on = Math.toRadians(s * 6.0)
        val glow = .5f + .5f * sin(time * 1.8f)
        val far = rad - w
        p.style = Paint.Style.FILL
        p.alpha = (40 + 50 * glow).roundToInt()
        c.drawCircle(x + far * sin(at).toFloat(), y - far * cos(at).toFloat(), w * (.8f + .25f * glow), p)
        p.alpha = 230
        c.drawCircle(x + rad * .84f * sin(on).toFloat(), y - rad * .84f * cos(on).toFloat(), rad * .018f, p)
        time(c, x, y, rad * .52f, text, LIGHT, s)
        for (i in 0 until 4) {
            val a = Math.toRadians(i * 90.0)
            digits(c, "${i * 6}", x + sin(a).toFloat() * rad * .74f, y - cos(a).toFloat() * rad * .74f, rad * .12f, dim, Drawing.BOLD)
        }
    }

    private fun dial(c: Canvas, h: Int, m: Int, s: Float, x: Float, y: Float, rad: Float) {
        plate(c, x, y, rad)
        if (style != MINIMAL) {
            p.strokeWidth = rad * .018f; p.color = accent; p.alpha = 150
            c.drawCircle(x, y, rad - rad * .01f, p)
        }
        for (i in 0 until 60) {
            val big = i % 5 == 0
            if (!big && style != CLASSIC || style == MINIMAL && i % 15 != 0) continue
            p.style = Paint.Style.STROKE; p.color = if (big) text else dim; p.strokeWidth = rad * if (big) .025f else .01f
            ray(c, x, y, Math.toRadians(i * 6.0), rad * if (big) .87f else .91f, rad * .94f)
        }
        val roman = style == ROMAN
        if (style != MINIMAL) for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0)
            digits(c, if (roman) ROMANS[i] else "${if (i == 0) 12 else i}", x + sin(a).toFloat() * rad * .72f, y - cos(a).toFloat() * rad * .72f,
                rad * if (roman) .13f else .17f, text, if (roman) SERIF else Drawing.BOLD)
        }
        // a dial alone cannot tell 6 in the morning from 6 in the evening
        val low = h % 12 in 4 until 9             // keep it clear of the hour hand
        digits(c, two(h) + ":" + two(m), x, y + rad * if (low) -.4f else .4f, rad * .15f, dim, Drawing.BOLD)
        hand(c, x, y, (h % 12 + m / 60f) * 30, rad * .48f, rad * .055f, text)
        hand(c, x, y, (m + if (fixed == 0L) s / 60 else 0f) * 6, rad * .72f, rad * .035f, text)
        hand(c, x, y, s * 6, rad * .8f, rad * .014f, accent)
        p.style = Paint.Style.FILL; p.color = accent
        c.drawCircle(x, y, rad * .05f, p)
    }

    private fun hand(c: Canvas, x: Float, y: Float, deg: Float, len: Float, width: Float, color: Int) {
        p.style = Paint.Style.STROKE; p.strokeWidth = width; p.color = color
        ray(c, x, y, Math.toRadians(deg.toDouble()), -len * .14f, len)
    }

    companion object {
        // Saved on people's phones: never change or reuse a number.
        const val THIN = 0
        const val BOLD = 1
        const val LED = 2
        const val FLIP = 3
        const val CLASSIC = 4
        const val MINIMAL = 5
        const val ROMAN = 6
        const val ORBIT = 7
        const val OUTLINE = 8
        const val NEON = 9
        const val STACKED = 10
        const val DOTS = 11
        const val RINGS = 12
        const val SKY = 13
        const val TICKS = 14
        const val DRUMS = 15
        private val NAMES = listOf("thin_digits", "bold_digits", "led", "flip_clock", "classic_dial", "minimal_dial", "roman_dial", "24_hour_ring",
            "outline", "neon", "stacked", "dots", "rings", "sky", "ticks", "drums")
        private val HEIGHTS = intArrayOf(84, 84, 96, 112, 224, 224, 224, 224, 84, 92, 190, 96, 224, 176, 224, 112)
        /** time: a fixed one, or 0 for now. sample: a minute passes every three seconds. */
        @Composable
        fun Show(style: Int, time: Long, text: Color, dim: Color, accent: Color, panel: Color, modifier: Modifier, sample: Boolean = false) {
            val dp = LocalDensity.current.density
            val face = remember(dp, style, time, text, dim, accent, panel, sample) { ClockFace(dp, style, time, text.int, dim.int, accent.int, panel.int, sample) }
            Moving(face, modifier)
        }
        fun names(): List<String> = NAMES.map { tr("clock.$it") }
        /** In dp. */
        fun height(style: Int): Float = HEIGHTS[style].toFloat()

        private const val CHANGE = 550f          // ms that new digits take to come in
        private val HEAVY = Typeface.create("sans-serif-black", Typeface.NORMAL)
        private val SERIF = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        private val ROMANS = listOf("XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI")
        /** Rows of 5 dots from top to bottom, the left dot is the highest bit. */
        private val MATRIX = arrayOf(intArrayOf(14, 17, 19, 21, 25, 17, 14), intArrayOf(4, 12, 4, 4, 4, 4, 14), intArrayOf(14, 17, 1, 2, 4, 8, 31),
            intArrayOf(31, 2, 4, 2, 1, 17, 14), intArrayOf(2, 6, 10, 18, 31, 2, 2), intArrayOf(31, 16, 30, 1, 1, 17, 14), intArrayOf(6, 8, 16, 30, 17, 17, 14),
            intArrayOf(31, 1, 2, 4, 8, 8, 8), intArrayOf(14, 17, 17, 14, 17, 17, 14), intArrayOf(14, 17, 17, 15, 1, 2, 12))
        /** The lamps of each digit: 0 top, 1 upper left, 2 upper right, 3 middle, 4 lower left, 5 lower right, 6 bottom. */
        private val LIT = arrayOf(intArrayOf(0, 1, 2, 4, 5, 6), intArrayOf(2, 5), intArrayOf(0, 2, 3, 4, 6), intArrayOf(0, 2, 3, 5, 6), intArrayOf(1, 2, 3, 5),
            intArrayOf(0, 1, 3, 5, 6), intArrayOf(0, 1, 3, 4, 5, 6), intArrayOf(0, 2, 5), intArrayOf(0, 1, 2, 3, 4, 5, 6), intArrayOf(0, 1, 2, 3, 5, 6))
    }
}
