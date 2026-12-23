package vn.local.sleepspot.ui.widget

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** How a value that is set with a finger looks, and what the finger means. */
abstract class Level internal constructor(dp: Float, theme: Theme, val min: Int, val max: Int, val step: Int, value: Int) : Drawing(dp) {
    var value by mutableIntStateOf(value)
    protected val accent = theme.accent.int
    protected val dim = theme.dim.int
    protected val text = theme.text.int
    protected val bg = theme.bg.int
    protected val onAccent = theme.onAccent.int
    private val bubble = RectF()
    private val tip = Path()
    private var shown = Float.NaN

    /** The value under a finger. */
    abstract fun at(x: Float, y: Float): Int
    /** Whether a finger put down here means this, and not scrolling the page. */
    open fun grabs(x: Float, y: Float): Boolean = false
    /** How loud a click at this value is, 0..1. */
    open fun loudness(v: Int): Float = .8f

    /** The value on its way to where the finger put it, so nothing jumps. */
    protected fun glide(): Float {
        if (shown.isNaN() || !Beat.on() || abs(value - shown) < .01f * step) shown = value.toFloat()
        else shown += (value - shown) * .28f
        return shown
    }
    /** What is chosen, in a bubble whose tip points at x, y; it stays inside the drawing. */
    protected fun bubble(c: Canvas, s: String, x: Float, y: Float) {
        p.typeface = BOLD; p.textSize = 15 * dp; p.textAlign = Paint.Align.CENTER; p.alpha = 255
        val half = p.measureText(s) / 2 + 14 * dp
        val low = y - 6 * dp
        val mid = max(half, min(width - half, x))
        bubble.set(mid - half, low - 30 * dp, mid + half, low)
        p.color = bg
        c.drawRoundRect(bubble, 15 * dp, 15 * dp, p)
        val at = max(mid - half + 15 * dp, min(mid + half - 15 * dp, x))
        tip.rewind()
        tip.moveTo(at - 6 * dp, low - dp); tip.lineTo(at + 6 * dp, low - dp); tip.lineTo(at, low + 5 * dp); tip.close()
        c.drawPath(tip, p)
        p.color = text
        c.drawText(s, mid, bubble.centerY() - (p.ascent() + p.descent()) / 2, p)
    }

    companion object {
        /** Room that rulers and bars leave above them for the bubble with the value, in dp. */
        const val HEAD = 42
    }
}

/**
 * Lets a finger set the value, clicking on every step. change runs on every step. A tap or a pull sideways sets it, up and
 * down scrolls the page.
 */
@Composable
fun Levels(name: String, value: Int, vararg keys: Any?, modifier: Modifier, change: (Int) -> Unit, make: (Float) -> Level) {
    val dp = LocalDensity.current.density
    val level = remember(dp, *keys) { make(dp) }
    val view = LocalView.current
    val tell by rememberUpdatedState(change)
    LaunchedEffect(value, level) { level.value = value }          // changed by a button beside it
    fun set(v: Int) {
        if (v == level.value) return
        level.value = v
        tell(v)
        if (v == level.min || v == level.max) Clicks.lock(view.context)
        else Clicks.tick(view.context, .8f + .45f * (v - level.min) / (level.max - level.min), level.loudness(v))
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }
    Moving(level, modifier.testTag(level.javaClass.simpleName).semantics {
        contentDescription = name
        progressBarRangeInfo = ProgressBarRangeInfo(level.value.toFloat(), level.min.toFloat()..level.max.toFloat(), (level.max - level.min) / level.step - 1)
        setProgress { set((it / level.step).roundToInt() * level.step); true }
    }.pointerInput(level) {
        awaitEachGesture {
            val down = awaitFirstDown()
            var mine = level.grabs(down.position.x, down.position.y)
            if (mine) { down.consume(); set(level.at(down.position.x, down.position.y)) }
            while (true) {
                val e = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                if (e.isConsumed && !mine) break                 // the page scrolls
                val far = e.position - down.position
                if (!mine && abs(far.x) > viewConfiguration.touchSlop && across(far.x, far.y)) mine = true
                else if (!mine && abs(far.y) > viewConfiguration.touchSlop) break         // for good: this moves along with the page, so later it would seem to go sideways
                if (!e.pressed) { if (mine || far.getDistance() < viewConfiguration.touchSlop) set(level.at(e.position.x, e.position.y)); break }
                if (mine) { e.consume(); set(level.at(e.position.x, e.position.y)) }
            }
        }
    })
}
