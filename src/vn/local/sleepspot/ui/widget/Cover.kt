package vn.local.sleepspot.ui.widget

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** The picture of a playlist, in white. It plays while on and stands still while off. */
class Cover(dp: Float, private val picture: String, seed: Int, private val on: Boolean) : Drawing(dp) {
    private val path = Path()
    private val bite = Path()
    private val seed = seed.mod(60) / 10f
    private var c = Canvas()             // the one being drawn on
    private var t = 0f

    init { p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND }

    override fun onDraw(c: Canvas) {
        this.c = c
        t = if (on) time + seed else 0f
        c.save()
        c.translate(width / 2f, height / 2f)
        val unit = min(height, width) * .54f / 24       // drawn on a field from -12 to 12
        c.scale(unit, unit)
        when (picture) {
            "disc" -> disc()
            "note" -> note()
            "headphones" -> headphones()
            "cassette" -> cassette()
            "radio" -> radio()
            "mic" -> mic()
            "speaker" -> speaker()
            "piano" -> piano()
            "wave" -> wave()
            "heart" -> heart()
            "star" -> star()
            "moon" -> moon()
            "sun" -> sun()
            "cup" -> cup()
            "flame" -> flame()
            else -> bars(4, 0f, 10f, 5.6f, 3.4f, 20f)
        }
        c.restore()
    }

    private fun fill(color: Int): Paint { p.style = Paint.Style.FILL; p.color = color; return p }
    private fun line(color: Int, w: Float): Paint { p.style = Paint.Style.STROKE; p.strokeWidth = w; p.color = color; return p }
    private fun rect(x: Float, y: Float, x2: Float, y2: Float, round: Float) { r.set(x, y, x2, y2); c.drawRoundRect(r, round, round, p) }
    private fun arc(x: Float, y: Float, rad: Float, from: Float, sweep: Float) { r.set(x - rad, y - rad, x + rad, y + rad); c.drawArc(r, from, sweep, false, p) }
    private fun oval(x: Float, y: Float, x2: Float, y2: Float) { r.set(x, y, x2, y2); c.drawOval(r, p) }
    /** 0..1 and back, speed in rounds a second. */
    private fun swing(speed: Float, shift: Float = 0f) = .5f + .5f * sin(t * speed * TURN + shift)

    private fun bars(n: Int, x: Float, low: Float, gap: Float, w: Float, high: Float) {
        fill(WHITE)
        for (i in 0 until n) {
            val up = high * if (on) .3f + .7f * abs(sin(t * (2.3f + .5f * i) + i * 1.9f)) else .25f
            val at = x + (i - (n - 1) / 2f) * gap
            rect(at - w / 2, low - up, at + w / 2, low, w / 3)
        }
    }
    private fun disc() {
        c.drawCircle(0f, 0f, 12f, fill(FAINT))
        line(HALF, 1f)
        c.drawCircle(0f, 0f, 9.2f, p); c.drawCircle(0f, 0f, 6.6f, p)
        c.rotate(t * 100)
        line(WHITE, 1.7f)
        arc(0f, 0f, 9.2f, 10f, 50f); arc(0f, 0f, 9.2f, 190f, 50f); arc(0f, 0f, 6.6f, 20f, 40f); arc(0f, 0f, 6.6f, 200f, 40f)
        c.drawCircle(0f, 0f, 3.4f, fill(WHITE))
        c.drawCircle(1.6f, 0f, .8f, fill(0x66000000))
    }
    private fun note() {
        if (on) { c.rotate(9 * sin(t * 3.2f)); c.translate(0f, -1.6f * abs(sin(t * 3.2f))) }
        path.rewind()
        path.moveTo(-4f, 7.5f); path.lineTo(-4f, -7.5f); path.lineTo(9f, -10.5f); path.lineTo(9f, 4.5f)
        c.drawPath(path, line(WHITE, 2.4f))
        c.drawLine(-4f, -5.6f, 9f, -8.6f, line(WHITE, 4f))
        fill(WHITE)
        oval(-11f, 4f, -2.8f, 10.8f)
        oval(2f, 1f, 10.2f, 7.8f)
    }
    private fun headphones() {
        val push = .9f + .2f * swing(1.6f)
        line(WHITE, 2.4f)
        arc(0f, 1f, 10f, 180f, 180f)
        fill(WHITE)
        for (side in SIDES) rect(side * 9.6f - 2.6f * push, 5 - 4.6f * push, side * 9.6f + 2.6f * push, 5 + 4.6f * push, 2f)
        bars(3, 0f, 8f, 3.6f, 2f, 9f)
    }
    private fun cassette() {
        line(WHITE, 2f)
        rect(-12f, -8.5f, 12f, 8.5f, 3f)
        line(HALF, 1.6f)
        path.rewind(); path.moveTo(-6.5f, 8f); path.lineTo(-5f, 4.8f); path.lineTo(5f, 4.8f); path.lineTo(6.5f, 8f)
        c.drawPath(path, p)
        c.drawLine(-7f, -5.6f, 7f, -5.6f, p)
        for (side in SIDES) {
            c.save()
            c.translate(side * 5f, -.4f)
            c.rotate(t * 130)
            c.drawCircle(0f, 0f, 3f, line(WHITE, 1.5f))
            repeat(3) { c.drawLine(0f, 1.1f, 0f, 2.6f, p); c.rotate(120f) }
            c.restore()
        }
    }
    private fun radio() {
        line(WHITE, 2f)
        rect(-12f, -4f, 12f, 11f, 3f)
        c.drawLine(-7f, -4.5f, 6f, -11f, p)
        val beat = swing(1.7f)
        c.drawCircle(-5.2f, 3.5f, 4f, line(WHITE, 1.6f))
        c.drawCircle(-5.2f, 3.5f, 1.4f + .9f * beat, fill(WHITE))
        line(HALF, 1.4f)
        c.drawLine(2f, 0f, 9f, 0f, p); c.drawLine(2f, 7f, 9f, 7f, p)
        val at = 2.6f + 5.8f * if (on) swing(.16f) else .3f
        c.drawLine(at, -1.6f, at, 1.8f, line(WHITE, 1.8f))
        c.drawCircle(3.2f, 4f, .9f, fill(if (on && beat > .5f) WHITE else HALF))
    }
    private fun mic() {
        fill(WHITE)
        rect(-3.8f, -11.5f, 3.8f, 3f, 3.8f)
        line(WHITE, 2f)
        arc(0f, -.6f, 7f, 10f, 160f)
        c.drawLine(0f, 6.6f, 0f, 10.6f, p); c.drawLine(-3.6f, 11f, 3.6f, 11f, p)
        for (i in 0 until 2) {
            line(clear((if (on) 40 + 200 * swing(1.1f, -i * 1.4f) else 90f).toInt()), 1.6f)
            val far = 7.6f + i * 3.2f
            arc(0f, -5f, far, -28f, 56f); arc(0f, -5f, far, 152f, 56f)
        }
    }
    private fun speaker() {
        val beat = if (on) swing(1.9f).pow(3) else 0f
        line(WHITE, 2f)
        rect(-7.6f, -12f, 7.6f, 12f, 3f)
        c.drawCircle(0f, 4f, 4.6f + .6f * beat, line(WHITE, 1.6f))
        c.drawCircle(0f, 4f, 1.7f + 1.2f * beat, fill(WHITE))
        c.drawCircle(0f, -6f, 2 + .5f * beat, p)
        line(clear((150 * if (on) 1 - beat else .3f).toInt()), 1.5f)
        arc(0f, 0f, 11 + 1.6f * beat, -24f, 48f); arc(0f, 0f, 11 + 1.6f * beat, 156f, 48f)
    }
    private fun piano() {
        val key = if (on) (t * 3).toInt() * 7 % 5 else -1
        for (i in 0 until 5) {
            val x = -12 + i * 4.9f
            val down = if (i == key) 1.6f else 0f
            fill(if (i == key) WHITE else clear(0xC8))
            rect(x, -9 + down, x + 4.3f, 9 + down, 1.2f)
        }
        fill(clear(0xB3, 0x101018))
        for (i in listOf(0, 2, 3)) { val x = -12 + (i + 1) * 4.9f - .3f; rect(x - 1.5f, -9f, x + 1.5f, 1.5f, .8f) }
    }
    private fun wave() {
        for (k in 1 downTo 0) {
            path.rewind()
            for (i in 0..32) {
                val x = -12 + i * .75f
                val y = 8 * (1 - x * x / 150) * sin(x * (.5f - .1f * k) + t * (4 - 1.4f * k) + k * 2) * (.7f + .3f * sin(t * 1.3f + k))
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            c.drawPath(path, line(if (k == 0) WHITE else HALF, 2.2f - .5f * k))
        }
    }
    private fun heart() {
        val beat = if (on) swing(1.1f).pow(6) + .5f * swing(1.1f, -1.3f).pow(6) else 0f
        c.drawPath(heart(1.15f + .12f * beat), fill(clear((70 * (1 - min(1f, beat))).toInt())))
        c.drawPath(heart(.88f + .12f * beat), fill(WHITE))
    }
    private fun heart(s: Float): Path {
        path.rewind()
        path.moveTo(0f, 10 * s)
        path.cubicTo(-16 * s, -1 * s, -10 * s, -13 * s, 0f, -5 * s)
        path.cubicTo(10 * s, -13 * s, 16 * s, -1 * s, 0f, 10 * s)
        return path
    }
    private fun star() {
        c.save()
        if (on) c.rotate(14 * sin(t * 1.5f))
        spikes(-1f, 1f, 10f, 4.6f, 5)
        c.restore()
        spikes(9.5f, -8f, 3.4f * if (on) swing(.7f) else .7f, 1f, 4)
        spikes(-10f, 9.5f, 3 * if (on) swing(.7f, 2.4f) else .6f, .9f, 4)
    }
    private fun spikes(x: Float, y: Float, out: Float, inner: Float, n: Int) {
        path.rewind()
        for (i in 0 until 2 * n) {
            val a = PI * i / n - PI / 2
            val far = if (i % 2 == 0) out else min(inner, out)
            val px = x + far * cos(a).toFloat()
            val py = y + far * sin(a).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        c.drawPath(path, fill(WHITE))
    }
    private fun moon() {
        c.save()
        if (on) c.rotate(7 * sin(t * 1.2f))
        path.rewind(); bite.rewind()
        path.addCircle(-1.5f, 1f, 10f, Path.Direction.CW)
        bite.addCircle(3.4f, -2.4f, 8.6f, Path.Direction.CW)
        path.op(bite, Path.Op.DIFFERENCE)
        c.drawPath(path, fill(WHITE))
        c.restore()
        spikes(4f, -3f, 3.6f * if (on) .3f + .7f * swing(.6f) else .8f, 1f, 4)
        spikes(9.6f, 3.5f, 2.6f * if (on) .3f + .7f * swing(.6f, 2.5f) else .8f, .8f, 4)
    }
    private fun sun() {
        c.drawCircle(0f, 0f, 5.4f, fill(WHITE))
        c.rotate(t * 24)
        for (i in 0 until 8) {
            c.drawLine(0f, 8f, 0f, 10 + 2 * swing(.8f, i * TURN / 4), line(WHITE, 2.2f))
            c.rotate(45f)
        }
    }
    private fun cup() {
        path.rewind()
        path.moveTo(-9f, -1f); path.lineTo(6f, -1f); path.lineTo(6f, 5f); path.cubicTo(6f, 12f, -9f, 12f, -9f, 5f); path.close()
        c.drawPath(path, fill(WHITE))
        line(WHITE, 2f)
        arc(6.4f, 3.4f, 3.6f, -80f, 160f)
        for (i in 0 until 3) {
            val up = if (on) part(t * .4f + i / 3f) else .4f
            val x = -6 + i * 4.5f
            val y = -3.5f - 4 * up
            path.rewind()
            path.moveTo(x, y); path.cubicTo(x + 2.2f, y - 1.6f, x - 2.2f, y - 3.2f, x, y - 4.8f)
            c.drawPath(path, line(clear((220 * sin(PI * up)).toInt()), 1.6f))
        }
    }
    private fun flame() {
        val a = if (on) sin(t * 5) else 0f
        val b = if (on) sin(t * 7.3f + 1) else 0f
        tongue(1f, a * 1.8f, b); c.drawPath(path, fill(HALF))
        c.translate(0f, 3.6f)
        tongue(.62f, -b * 1.4f, a); c.drawPath(path, fill(WHITE))
    }
    /** s: size, lean: where its top bends to. */
    private fun tongue(s: Float, lean: Float, up: Float) {
        path.rewind()
        path.moveTo(0f, 11.5f * s)
        path.cubicTo(-13 * s, 10 * s, -9 * s, -1 * s, -3.5f * s, -4 * s)
        path.cubicTo(-2 * s, -7 * s, -1 * s + lean, -9 * s, lean, (-12 - up) * s)
        path.cubicTo(4 * s + lean, -7 * s, 12 * s, 1 * s, 8.5f * s, 7 * s)
        path.cubicTo(7 * s, 10 * s, 4 * s, 11.5f * s, 0f, 11.5f * s)
        path.close()
    }

    companion object {
        /** Saved with the playlists. Each one is drawn by a function above. */
        val IDS = listOf("bars", "disc", "note", "headphones", "cassette", "radio", "mic", "speaker", "piano", "wave", "heart", "star", "moon", "sun", "cup", "flame")
        private val HALF = clear(0x8C)
        private val FAINT = clear(0x47)
        private const val TURN = (2 * PI).toFloat()
        private val SIDES = intArrayOf(-1, 1)
    }
}
