package vn.local.sleepspot.ui.widget

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.floor

/** Something drawn by hand that moves. It knows only the moment and the room it has, so it can be drawn at any time and leaves nothing behind. dp: pixels in one. */
abstract class Drawing(protected val dp: Float) {
    protected val p = Paint(Paint.ANTI_ALIAS_FLAG)
    protected val r = RectF()
    protected var width = 0f
        private set
    protected var height = 0f
        private set
    /** Seconds, see Beat. */
    protected var time = 0f
        private set

    fun draw(c: Canvas, width: Float, height: Float, time: Double) {
        this.width = width; this.height = height; this.time = time.toFloat()
        if (width > 0 && height > 0) onDraw(c)
    }
    protected abstract fun onDraw(c: Canvas)

    /** x, y is the middle. */
    protected fun box(c: Canvas, x: Float, y: Float, w: Float, h: Float, round: Float, color: Int) {
        p.color = color
        r.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2)
        c.drawRoundRect(r, round * dp, round * dp, p)
    }
    protected fun word(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int) {
        p.textAlign = Paint.Align.CENTER; p.typeface = BOLD; p.textSize = size * dp; p.color = color
        c.drawText(s, x, y - (p.ascent() + p.descent()) / 2, p)
    }

    companion object {
        val BOLD: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        val LIGHT: Typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        const val WHITE = -1
        /** A colour that can be seen through; alpha 0..255. */
        fun clear(alpha: Int, color: Int = WHITE): Int = alpha shl 24 or (color and 0xFFFFFF)
        fun part(x: Float): Float = x - floor(x)
        /** 0..1 and gently at both ends. */
        fun ease(at: Float): Float { val x = at.coerceIn(0f, 1f); return x * x * (3 - 2 * x) }
    }
}

/** For android.graphics, which counts colours as numbers. */
val Color.int: Int get() = toArgb()

/** Shows a drawing made by make, which gets the size of a dp and runs again when one of the keys changes. moves = false: it stays as it is. */
@Composable
fun Moving(vararg keys: Any?, modifier: Modifier, moves: Boolean = true, make: (Float) -> Drawing) {
    val dp = LocalDensity.current.density
    Moving(remember(dp, *keys) { make(dp) }, modifier, moves)
}
@Composable
fun Moving(drawing: Drawing, modifier: Modifier, moves: Boolean = true) {
    val beat = LocalBeat.current
    // A layer of its own: only this is drawn again for every picture
    Spacer(modifier.graphicsLayer { clip = true }.drawBehind {
        val t = if (!moves) 0.0 else { if (!Beat.on()) beat.clock; beat.time }         // then only clocks change, once a second
        drawIntoCanvas { drawing.draw(it.nativeCanvas, size.width, size.height, t) }
    })
}
