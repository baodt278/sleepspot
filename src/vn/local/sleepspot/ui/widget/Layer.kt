package vn.local.sleepspot.ui.widget

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * A piece of a moving picture that repeats: painted once, after that only pushed around by the graphics chip, which is
 * smooth and costs next to nothing. All cards with the same picture share it.
 *
 * w and h in units of this many pixels; paint works in those units and may draw over the edges. ground: it stands on the
 * bottom of the card instead of repeating downwards.
 */
internal class Layer(w: Float, h: Float, unit: Float, private val ground: Boolean, paint: (Canvas) -> Unit) {
    private val shader: BitmapShader
    private val w: Float                 // in pixels; the picture repeats after this
    private val h: Float
    private val m = Matrix()
    private var color = Color.WHITE
    private var low = 255                // alpha goes from low to high and back
    private var high = 255
    private var beat = 1f                // of the alpha, in rounds of 2 pi seconds
    private var phase = 0f
    private var vx = 0f                  // pixels a second
    private var vy = 0f
    private var swayX = 0f               // pixels
    private var swayY = 0f
    private var sway = 1f                // speed

    init {
        val pw = max(1, (w * unit).roundToInt())
        val ph = max(1, (h * unit).roundToInt())
        this.w = pw.toFloat(); this.h = ph.toFloat()
        val b = Bitmap.createBitmap(pw, ph, Bitmap.Config.ALPHA_8)
        val c = Canvas(b)
        c.scale(pw / w, ph / h)
        for (x in -1..1) for (y in if (ground) 0..0 else -1..1) {
            c.save()
            c.translate(x * w, y * h)
            paint(c)
            c.restore()
        }
        shader = BitmapShader(b, Shader.TileMode.REPEAT, if (ground) Shader.TileMode.CLAMP else Shader.TileMode.REPEAT)
    }
    fun moves(vx: Float, vy: Float) = apply { this.vx = vx; this.vy = vy }
    fun sways(x: Float, y: Float, speed: Float) = apply { swayX = x; swayY = y; sway = speed }
    fun glows(low: Int, high: Int, beat: Float = 1f, phase: Float = 0f) = apply { this.low = low; this.high = high; this.beat = beat; this.phase = phase }
    fun tinted(color: Int) = apply { this.color = color }

    /** Prepares p to paint this layer at a moment. top and tall are only for one that stands on the ground: where it starts, and how high it gets. */
    fun ready(p: Paint, t: Double, top: Float, tall: Float): Boolean {
        val on = if (low == high) 1f else .5f + .5f * sin((t * beat + phase) % TURN).toFloat()
        val alpha = (low + (high - low) * on).roundToInt()
        if (alpha <= 2) return false
        m.reset()
        if (ground) m.setScale(1f, tall / h)
        val s = sin((t * sway + phase * 1.7) % TURN)
        val z = cos((t * sway * .8 + phase) % TURN)
        m.postTranslate(((vx * t) % w + swayX * s).toFloat(), (if (ground) top + swayY * z else (vy * t) % h + swayY * z).toFloat())
        shader.setLocalMatrix(m)
        p.shader = shader
        // not through the alpha of the paint, which a picture of only shades ignores on Android 10
        p.colorFilter = PorterDuffColorFilter(Drawing.clear(min(255, alpha), color), PorterDuff.Mode.SRC_IN)
        return true
    }
    private companion object { const val TURN = 2 * PI }
}
