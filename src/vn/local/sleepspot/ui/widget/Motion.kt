package vn.local.sleepspot.ui.widget

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ComposeShader
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RadialGradient
import android.graphics.Shader
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * A moving picture in faint white, to lie over the colours of a card or of the alarm screen. Where everything is depends
 * only on the clock, so nothing has to be remembered between two pictures.
 *
 * scene is one of the IDS except "weather", or "sun", "mist" and "storm", which only the weather brings. radius in dp, 0 for
 * a whole screen. words: where the words are; the picture is faint there. number: things beside each other should have
 * different ones, each then shows another point of the same picture.
 */
class Motion(dp: Float, private val scene: String, radius: Float, private val words: Int = NOWHERE, private val number: Int = 0) : Drawing(dp) {
    private val radius = radius * dp
    private val small = radius > 0
    init { p.isFilterBitmap = true }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val clip = Path()
    private val w get() = width
    private val h get() = height
    private var veil: Shader? = null
    private var veiled = 0f              // for which width the veil is
    private var glowing = 0

    override fun onDraw(c: Canvas) {
        if (scene == "plain") return
        val t = time.toDouble() + if (Beat.on()) number % 12 * 41 else 0
        c.save()
        if (scene == "aurora") {
            p.color = Color.WHITE
            p.shader = (if (small) SMALL else BIG).at(time.toDouble(), number, w, h)
            area(c)
        } else {
            val base = min(h, 90 * dp)
            val sea = scene == "waves"
            for ((i, l) in MADE.getOrPut(scene + small, ::make).withIndex()) {
                val top = if (sea) h * (.68f + .09f * i) else h - base
                val tall = if (sea) max(6 * dp, min(24 * dp, h * .1f)) else base
                if (l.ready(p, t, top, tall)) area(c)
            }
        }
        p.shader = null
        p.colorFilter = null
        when (scene) {
            "storm" -> lightning(c, t.toFloat())
            "meteors", "sun", "mist" -> {
                if (small) { clip.reset(); clip.addRoundRect(0f, 0f, w, h, radius, radius, Path.Direction.CW); c.clipPath(clip) }
                p.style = Paint.Style.FILL; p.color = Color.WHITE
                when (scene) { "sun" -> sun(c, t.toFloat()); "mist" -> mist(c, t.toFloat()); else -> meteors(c, t.toFloat()) }
                p.shader = null; p.style = Paint.Style.FILL
            }
        }
        c.restore()
    }
    /** The whole card, with its round corners. */
    private fun area(c: Canvas) {
        val picture = p.shader
        if (words != NOWHERE && picture != null) {
            if (veiled != w) {
                val low = clear((255 * FAINT).roundToInt(), Color.BLACK)
                val all = Color.BLACK
                veil = if (words == LEFT) LinearGradient(0f, 0f, w, 0f, intArrayOf(low, low, all, all), floatArrayOf(0f, .4f, .66f, 1f), Shader.TileMode.CLAMP)
                    else LinearGradient(0f, 0f, w, 0f, intArrayOf(all, low, low, all), floatArrayOf(.04f, .3f, .7f, .96f), Shader.TileMode.CLAMP)
                veiled = w
            }
            p.shader = ComposeShader(picture, veil!!, PorterDuff.Mode.DST_IN)
        }
        if (small) c.drawRoundRect(0f, 0f, w, h, radius, radius, p) else c.drawRect(0f, 0f, w, h, p)
    }

    // ---- what the layers look like, in dp; bigger and further apart on a whole screen ----

    private fun interface Thing { fun draw(c: Canvas, q: Paint, x: Float, y: Float, size: Float, i: Int) }

    /** One layer of n things strewn over a field, each layer from another corner so they do not gather; size is 0..1. */
    private fun strewn(seed: Int, n: Int, d: Thing): Layer {
        val x = Random(seed.toLong())
        val at = List(n) { i -> floatArrayOf(FIELD * part((i + .15f + .7f * x.nextFloat()) / n + seed * .37f), FIELD * part(i * .618f + .3f * x.nextFloat() + seed * .29f), x.nextFloat()) }
        val q = brush()
        return Layer(FIELD, FIELD, unit(), false) { c -> at.forEachIndexed { i, a -> d.draw(c, q, a[0], a[1], a[2], i) } }
    }
    /** One layer of shapes in staggered rows; only those it is told to take. */
    private fun rows(gapX: Float, gapY: Float, across: Int, down: Int, take: (Int) -> Boolean, d: Thing): Layer {
        val q = brush()
        return Layer(gapX * across, gapY * down, unit(), false) { c ->
            for (r in 0 until down) for (k in 0 until across)
                if (take(k + r)) d.draw(c, q, (k + if (r % 2 == 0) .3f else .8f) * gapX, (r + .5f) * gapY, 1f, k + r * across)
        }
    }
    /** One layer that is only a line, repeated. */
    private fun line(w: Float, h: Float, thick: Float, k: Path): Layer {
        val q = pen(thick)
        return Layer(w, h, unit(), false) { it.drawPath(k, q) }
    }
    /** One layer that stands on the ground. */
    private fun ground(w: Float, h: Float, k: Path): Layer {
        val q = brush()
        return Layer(w, h, dp, true) { it.drawPath(k, q) }
    }
    private fun unit() = if (small) dp else 1.6f * dp

    private fun make(): List<Layer> {
        val u = unit()
        return when (scene) {
            "stars", "meteors" -> List(3) { k ->
                strewn(3 + k, if (scene == "stars") 9 else 4) { c, q, x, y, s, i ->
                    if (i % 4 == 0) shape(c, SPARK, q, x, y, 3 + 2.5f * s, 0f) else c.drawCircle(x, y, .6f + 1.2f * s * s, q)
                }.glows(35, 195, 1 + .35f * k, k * 2.1f)
            }
            "rain", "storm" -> List(3) { k ->
                val v = (250 + 75 * k) * u
                val z = 9f + 5 * k
                val q = pen(1 + .3f * k)
                strewn(11 + k, 13) { c, _, x, y, s, _ -> c.drawLine(x, y, x - .2f * (z + 4 * s), y + z + 4 * s, q) }.moves(-.2f * v, v).glows(55 + 25 * k, 55 + 25 * k)
            }
            "snow" -> List(3) { k ->
                val z = 1.1f + .8f * k
                strewn(21 + k, 7) { c, q, x, y, s, _ -> c.drawCircle(x, y, z + .8f * s, q) }
                    .moves(0f, (17 + 11 * k) * u).sways(9 * u, 0f, .55f + .1f * k).glows(90 + 35 * k, 90 + 35 * k, 1f, k * 2f)
            }
            "bubbles" -> List(3) { k ->
                val q = pen(1.1f)
                q.alpha = 75
                strewn(31 + k, 4 - k) { c, inner, x, y, s, _ ->
                    val z = 3 + 5 * k + 4 * s
                    inner.alpha = 18
                    c.drawCircle(x, y, z, inner)
                    c.drawCircle(x, y, z, q)
                }.moves(0f, -(30 - 8 * k) * u).sways(7 * u, 0f, .6f).glows(255, 255, 1f, k * 2f)
            }
            "fireflies" -> List(3) { k ->
                strewn(41 + k, 3) { c, q, x, y, s, _ ->
                    val z = 6 + 6 * s
                    q.shader = RadialGradient(x, y, z, intArrayOf(WHITE, clear(0x59), clear(0)), floatArrayOf(0f, .35f, 1f), Shader.TileMode.CLAMP)
                    c.drawCircle(x, y, z, q)
                }.tinted(0xFFE28A).glows(20, 235, .8f + .25f * k, k * 2.1f).sways((if (k == 1) -22 else 24) * u, 15 * u, .25f + .06f * k)
            }
            "clouds" -> List(2) { k ->
                val z = .55f + .3f * k
                strewn(51 + k, 2) { c, q, x, y, s, _ -> shape(c, CLOUD, q, x, y, z * (.85f + .3f * s), 0f) }
                    .moves((5 + 6 * k) * u, 0f).sways(0f, 2 * u, .5f).glows(26 + 10 * k, 26 + 10 * k, 1f, k * 2f)
            }
            "moons" -> List(3) { k ->
                rows(46f, 30f, 6, 6, { it % 3 == k }) { c, q, x, y, _, _ -> if (k == 2) c.drawCircle(x, y, 1.3f, q) else shape(c, MOON, q, x, y, 1f, k * 12f - 6) }
                    .moves(4 * u, 2 * u).glows(26, if (k == 2) 110 else 66, .9f, k * 2.1f)
            }
            "hearts" -> List(3) { k ->
                rows(40f, 28f, 6, 6, { it % 3 == k }) { c, q, x, y, _, _ -> shape(c, HEART, q, x, y, if (k == 0) 7.5f else 5f, 0f) }
                    .moves(0f, -8 * u).sways(4 * u, 0f, .8f).glows(26, 62, 1.1f, k * 2.1f)
            }
            "triangles" -> List(3) { k ->
                val q = pen(1.3f)
                rows(36f, 27f, 6, 6, { it % 3 == k }) { c, _, x, y, _, i -> shape(c, TRIANGLE, q, x, y, 1f, i * 47f) }
                    .moves(5 * u, -3 * u).sways(0f, 2 * u, .8f).glows(28, 78, 1.1f, k * 2.1f)
            }
            "dots" -> List(4) { k ->                       // a light runs through them, from one layer to the next
                rows(14f, 14f, 4, 4, { it % 4 == k }) { c, q, x, y, _, _ -> c.drawCircle(x, y, 2f, q) }.glows(14, 64, 1.5f, -k * TURN / 4)
            }
            "grid" -> {
                val k = Path()
                k.moveTo(8f, -1f); k.lineTo(8f, 17f); k.moveTo(-1f, 8f); k.lineTo(17f, 8f)
                val lights = List(2) { n ->
                    rows(48f, 32f, 2, 2, { it % 2 == n }) { c, q, x, y, _, _ -> c.drawCircle((x / 16).roundToInt() * 16f + 8, (y / 16).roundToInt() * 16f + 8, 2f, q) }.glows(0, 130, 1.2f, n * 3.1f)
                }
                (listOf(line(16f, 16f, 1f, k).glows(30, 30)) + lights).onEach { it.moves(5 * u, 5 * u) }
            }
            "ripples", "zigzag" -> {
                val sharp = scene == "zigzag"
                val turn = if (sharp) 20f else 44f
                val gap = if (sharp) 14f else 13f
                List(2) { k ->
                    val q = Path()
                    q.moveTo(-turn, gap * (k + .5f))
                    repeat(3) {
                        if (sharp) { q.rLineTo(turn / 2, -8f); q.rLineTo(turn / 2, 8f) } else { q.rQuadTo(turn / 4, -9f, turn / 2, 0f); q.rQuadTo(turn / 4, 9f, turn / 2, 0f) }
                    }
                    line(turn, 2 * gap, 1.5f, q).moves((if (k == 0) 8 else -8) * u, 0f).sways(0f, 1.5f * u, .8f).glows(28, 52, .8f, k * 3f)
                }
            }
            "waves" -> List(3) { k ->
                val turn = 270 - 50 * k
                val q = Path()
                q.moveTo(0f, 24f)
                for (x in 0..turn step 3) q.lineTo(x.toFloat(), 12 + 9 * sin(x / turn.toFloat() * TURN) + 1.8f * sin(x / turn.toFloat() * 2 * TURN + k))
                q.lineTo(turn.toFloat(), 24f); q.close()
                ground(turn.toFloat(), 24f, q).moves((if (k == 1) -30 else 22 + 7 * k) * dp, 0f).sways(0f, 2.5f * dp, .8f).glows(28, 28, 1f, k * 2f)
            }
            "mountains" -> List(3) { k ->                  // three ranges that pass by like outside a train, the near one fastest
                val step = 46f - k * 8
                val foot = 90 * (.38f + .2f * k)
                val x = Random(61L + k)
                val q = Path()
                q.moveTo(0f, 90f); q.lineTo(0f, foot)
                for (i in 0 until 9) { q.lineTo((i + .5f) * step, foot - 90 * (.12f + .22f * x.nextFloat())); q.lineTo((i + 1) * step, foot) }
                q.lineTo(9 * step, 90f); q.close()
                ground(9 * step, 90f, q).moves(-(3 + 4 * k) * dp, 0f).glows(24, 24)
            }
            else -> emptyList()
        }
    }

    // ---- what does not repeat ----

    /** Curtains of light, worked out for a few points only; the graphics chip fills in the rest softly. */
    private class Aurora(private val wide: Int, private val high: Int) {
        private val dots = IntArray(wide * high)
        private val b = List(2) { Bitmap.createBitmap(wide, high, Bitmap.Config.ARGB_8888) }        // one may still be on its way to the screen
        private val m = Matrix()
        private var turn = 0
        private var last = -1.0

        /** All cards share it, each a different way round. */
        fun at(now: Double, number: Int, w: Float, h: Float): Shader {
            if (abs(now - last) > .012) { paint(now.toFloat()); last = now }
            m.setScale(w / wide, h / high)
            m.postTranslate(number % 4 * w * .55f, 0f)
            return BitmapShader(b[turn], Shader.TileMode.MIRROR, Shader.TileMode.CLAMP).apply { setLocalMatrix(m) }
        }
        private val top = FloatArray(3)
        private val on = FloatArray(3)
        private fun paint(t: Float) {
            for (k in 0 until wide) {
                val x = k / wide.toFloat()
                for (i in 0 until 3) {
                    top[i] = .02f + .11f * i + .06f * sin(x * 4 + t * (.35f + .1f * i) + i * 2) + .02f * sin(x * 11 - t * .5f + i)
                    on[i] = (20 + 95 * max(0f, .45f + .3f * sin(x * 9 + t * .6f + i * 2) + .25f * sin(x * 21 - t * .8f + i))) / 255
                }
                for (j in 0 until high) {
                    var r = 0f
                    var g = 0f
                    var l = 0f
                    var a = 0f
                    for (i in 0 until 3) {
                        val y = ((j + .5f) / high - top[i]) / .38f
                        val f = on[i] * if (y <= 0 || y >= 1) 0f else if (y < .8f) .5f * y / .8f * (1 + y / .8f) else (1 - y) / .2f      // slowly up, quickly down
                        val of = COLORS[i]
                        r = r * (1 - f) + (of shr 16 and 255) * f; g = g * (1 - f) + (of shr 8 and 255) * f; l = l * (1 - f) + (of and 255) * f; a = a * (1 - f) + f
                    }
                    val alpha = (a * 255).roundToInt()
                    dots[j * wide + k] = if (alpha == 0) 0
                        else Color.argb(alpha, min(255, (r / a).roundToInt()), min(255, (g / a).roundToInt()), min(255, (l / a).roundToInt()))
                }
            }
            turn = 1 - turn
            b[turn].setPixels(dots, 0, wide, 0, 0, wide, high)
        }
        private companion object { val COLORS = intArrayOf(0xC79BFF, 0x9FD0FF, 0x7CF2C0) }
    }

    private fun meteors(c: Canvas, t: Float) {
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = 1.8f * dp
        for (i in 0 until 4) {
            val some = part(i * .618f + .2f)
            val every = 4 + 4 * some
            val turn = t / every + part(i * .37f)
            val go = part(turn) * every / 1.1f                                    // 1.1 s across, then a rest
            if (go > 1) continue
            val seed = part(floor(turn) * .37f + i * .23f)
            val len = (40 + 60 * some) * dp
            val far = min(w, h) * .9f
            val x = w * (.35f + .75f * seed) - far * go
            val y = h * .45f * part(seed * 7) + far * .5f * go
            p.color = Color.WHITE
            val clear = when (words) { NOWHERE -> 1f; LEFT -> ease((x / w - .4f) * 4); else -> ease((abs(x / w - .5f) - .2f) * 4) }
            p.alpha = (200 * sin(go * TURN / 2) * (FAINT + (1 - FAINT) * clear)).roundToInt()
            p.shader = LinearGradient(x, y, x + len, y - len * .5f, Color.WHITE, clear(0), Shader.TileMode.CLAMP)
            c.drawLine(x, y, x + len, y - len * .5f, p)
        }
    }
    /** One soft glow every few seconds, never a hard flicker. */
    private fun lightning(c: Canvas, t: Float) {
        val x = part(t / 7) * 7
        if (x > .9f) return
        p.color = Color.WHITE
        p.alpha = (46 * sin(x / .9f * TURN / 2)).roundToInt()
        area(c)
    }

    /** A round light that fades to nothing, 1 wide around 0,0. */
    private fun light(c: Canvas, color: Int, x: Float, y: Float, size: Float, alpha: Float) {
        if (glowing != color) {
            glow.shader = RadialGradient(0f, 0f, 1f, intArrayOf(color, clear(0x59, color), clear(0, color)), floatArrayOf(0f, .35f, 1f), Shader.TileMode.CLAMP)
            glowing = color
        }
        glow.alpha = (255 * alpha).roundToInt()
        c.save()
        c.translate(x, y)
        c.scale(size, size)
        c.drawRect(-1f, -1f, 1f, 1f, glow)        // nothing is left of it at the corners, and it is faster than a circle
        c.restore()
    }
    private fun sun(c: Canvas, t: Float) {
        val x = w * .84f
        val y = h * .06f
        val size = max(w, h) * .55f
        light(c, SUN, x, y, size * (1 + .04f * sin(t * .6f)), .55f)
        for (i in 0 until 12) {
            val turn = i * TURN / 12 + t * .05f
            path.reset()
            path.moveTo(x, y)
            for (side in floatArrayOf(-.07f, .07f)) path.lineTo(x + size * 1.6f * cos(turn + side), y + size * 1.6f * sin(turn + side))
            path.close()
            p.alpha = (11 + 5 * sin(t * .8f + i)).roundToInt()
            c.drawPath(path, p)
        }
    }
    private fun mist(c: Canvas, t: Float) {
        val n = (h / dp / 80).roundToInt().coerceIn(4, 9)
        for (i in 0 until n) {
            val x = w * (.5f + .55f * sin(t * (.07f + .05f * part(i * .37f + .1f)) + i * 2.1f))
            val y = h * (i + .5f) / n
            c.save()
            c.scale(1f, .32f, x, y)
            light(c, WHITE, x, y, w * (.55f + .3f * part(i * .618f + .4f)), .22f)
            c.restore()
        }
    }

    companion object {
        /** Saved on people's phones, and the names of the texts motion.<id>. "weather" is replaced by the scene that fits the sky. */
        private val IDS = listOf("weather", "plain", "stars", "meteors", "rain", "snow", "clouds", "moons", "bubbles", "fireflies", "waves", "ripples", "aurora",
            "mountains", "hearts", "dots", "zigzag", "triangles", "grid")
        /** Up to version 2.6 a number was saved. */
        private val OLD = listOf("plain", "stars", "ripples", "dots", "clouds", "moons", "rain", "bubbles", "zigzag", "triangles", "grid", "hearts", "meteors", "mountains")
        /** All there are for cards; the alarm screen has "weather" as well, and first. */
        fun all(ring: Boolean): List<String> = if (ring) IDS else IDS.drop(1)
        /** What was chosen, or if nothing was since version 2.6, the picture with the old number. */
        internal fun chosen(id: String, old: Int): String = id.ifEmpty { OLD[old.coerceIn(OLD.indices)] }

        const val NOWHERE = 0
        const val LEFT = 1
        const val MIDDLE = 2
        private const val FAINT = .16f
        private const val TURN = (2 * PI).toFloat()
        private const val FIELD = 190f             // things strewn about repeat after this
        private const val SUN = 0xFFFFE9B0.toInt()

        /** The layers of each picture, for cards and, bigger, for a whole screen. */
        private val MADE = HashMap<String, List<Layer>>()
        private val SMALL = Aurora(48, 24)
        private val BIG = Aurora(72, 40)

        private fun brush() = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        private fun pen(thick: Float) = brush().apply { style = Paint.Style.STROKE; strokeWidth = thick; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        private fun shape(c: Canvas, k: Path, q: Paint, x: Float, y: Float, size: Float, turn: Float) {
            c.save(); c.translate(x, y); c.rotate(turn); c.scale(size, size); c.drawPath(k, q); c.restore()
        }

        // One unit big
        private val CLOUD = Path().apply {
            addRoundRect(0f, 0f, 110f, 26f, 13f, 13f, Path.Direction.CW)
            for (b in listOf(floatArrayOf(34f, 2f, 19f), floatArrayOf(64f, -6f, 26f))) op(circle(b[0], b[1], b[2]), Path.Op.UNION)
        }
        private val MOON = circle(0f, 0f, 8f).apply { op(circle(4f, -3f, 7f), Path.Op.DIFFERENCE) }
        private val HEART = Path().apply { moveTo(0f, 1f); cubicTo(-2f, -.3f, -.9f, -1.5f, 0f, -.45f); cubicTo(.9f, -1.5f, 2f, -.3f, 0f, 1f) }
        private val TRIANGLE = Path().apply { moveTo(0f, -7f); lineTo(6f, 4f); lineTo(-6f, 4f); close() }
        private val SPARK = Path().apply { moveTo(0f, -1f); quadTo(0f, 0f, 1f, 0f); quadTo(0f, 0f, 0f, 1f); quadTo(0f, 0f, -1f, 0f); quadTo(0f, 0f, 0f, -1f) }
        private fun circle(x: Float, y: Float, r: Float) = Path().apply { addCircle(x, y, r, Path.Direction.CW) }
    }
}
