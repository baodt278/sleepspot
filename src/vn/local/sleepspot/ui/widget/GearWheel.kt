package vn.local.sleepspot.ui.widget

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

private const val STEP = 24.0            // degrees between two numbers on the drum

/**
 * An endless number drum that clicks and buzzes like a ratchet, once per number. Flat, it is a plain list of numbers.
 * It starts away numbers before value and rolls there in ms. pitch: heavier wheels sound lower.
 */
@Composable
fun GearWheel(count: Int, value: Int, away: Int, ms: Int, pitch: Float, name: String, flat: Boolean, modifier: Modifier, change: (Int) -> Unit) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val tell by rememberUpdatedState(change)
    val pos = remember { Animatable(value - away.toFloat()) }          // goes on without end; the number is the rest

    suspend fun spin(to: Int, ms: Int) {
        val moves = abs(to - pos.value) > 0.02f
        tell(to.mod(count))                  // it counts from now on, also when "Choose" is tapped while it still turns
        pos.animateTo(to.toFloat(), tween(ms, easing = LinearOutSlowInEasing))
        if (moves) {
            Clicks.lock(view.context)
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
    }
    LaunchedEffect(pos) { spin(value, ms) }
    LaunchedEffect(pos) {
        snapshotFlow { pos.value.roundToInt() }.drop(1).collect {
            Clicks.tick(view.context, pitch)
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    val theme = LocalTheme.current
    Moving(theme, flat, modifier = modifier.testTag("GearWheel").semantics {
        contentDescription = name
        val now = pos.targetValue.roundToInt().mod(count)
        stateDescription = "$now"
        progressBarRangeInfo = ProgressBarRangeInfo(now.toFloat(), 0f..count - 1f, count - 2)
        setProgress { scope.launch { spin(pos.targetValue.roundToInt() + it.roundToInt() - now, 150) }; true }
    }.pointerInput(pos) {
        val radius = size.height / 2f
        val notch = radius * Math.toRadians(STEP).toFloat()            // finger travel that turns the drum by one number at its front
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            scope.launch { pos.stop() }
            val speed = VelocityTracker()
            var last = down.position.y
            var dragging = false
            while (true) {
                val e = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                if (e == null) { scope.launch { spin(pos.value.roundToInt(), 180) }; break }
                speed.addPointerInputChange(e)
                val y = e.position.y
                e.consume()
                if (!e.pressed) {
                    if (dragging) {
                        val coast = (-speed.calculateVelocity().y / notch * 0.32f).coerceIn(-count.toFloat(), count.toFloat())
                        val to = (pos.value + coast).roundToInt()
                        scope.launch { spin(to, (180 + 95 * abs(to - pos.value)).coerceAtMost(1600f).toInt()) }
                    } else {                                           // a tap brings that number to the front
                        val s = ((y - radius) / radius).toDouble().coerceIn(-1.0, 1.0)
                        scope.launch { spin((pos.value + (Math.toDegrees(asin(s)) / STEP).toFloat()).roundToInt(), 260) }
                    }
                    break
                }
                if (!dragging && abs(y - down.position.y) > viewConfiguration.touchSlop) { dragging = true; last = y }
                if (dragging) {
                    val to = pos.value - (y - last) / notch
                    last = y
                    scope.launch { pos.snapTo(to) }
                    tell(to.roundToInt().mod(count))
                }
            }
        }
    }, moves = false) { dp -> Drum(dp, theme, count, flat) { pos.value } }
}

private class Drum(dp: Float, t: Theme, private val count: Int, private val flat: Boolean, private val at: () -> Float) : Drawing(dp) {
    private val bg = t.bg.int
    private val card = t.card.int
    private val accent = t.accent.int
    private val text = t.text.int
    private val dim = t.dim.int
    private val words = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = BOLD; fontFeatureSettings = "tnum" }

    override fun onDraw(c: Canvas) {
        val pos = at()
        val rad = height / 2
        val notch = rad * Math.toRadians(STEP).toFloat()
        if (flat) {
            p.color = accent
            val line = notch * .62f
            c.drawRect(width * .14f, rad - line - dp, width * .86f, rad - line + dp, p)
            c.drawRect(width * .14f, rad + line - dp, width * .86f, rad + line + dp, p)
        } else drum(c, rad, notch)

        for (i in pos.roundToInt() - 3..pos.roundToInt() + 3) {
            val a = Math.toRadians((i - pos) * STEP)
            if (abs(a) >= PI / 2) continue
            val cos = cos(a).toFloat()
            val near = max(0f, 1 - abs(i - pos))
            words.textSize = (25 + 13 * near) * dp
            words.color = mix(dim, if (flat) accent else text, near)
            words.alpha = (255 * cos.toDouble().pow(1.6)).toInt()
            c.save()
            c.translate(width / 2, rad + rad * sin(a).toFloat())
            if (!flat) c.scale(1f, cos)
            c.drawText(two(i.mod(count)), 0f, -(words.ascent() + words.descent()) / 2, words)
            c.restore()
        }
    }

    private fun drum(c: Canvas, rad: Float, notch: Float) {
        // dark at the top and bottom, lit in the middle
        r.set(0f, 0f, width, height)
        val edge = mix(bg, Color.BLACK, .25f)
        val lit = mix(card, accent, .16f)
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, 0f, 0f, height, intArrayOf(edge, lit, edge), null, Shader.TileMode.CLAMP)
        c.drawRoundRect(r, 14 * dp, 14 * dp, p)
        p.shader = null

        // window that marks the chosen number
        val band = notch * .56f
        r.set(6 * dp, rad - band, width - 6 * dp, rad + band)
        p.color = accent; p.alpha = 38
        c.drawRoundRect(r, 10 * dp, 10 * dp, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f * dp; p.alpha = 210
        c.drawRoundRect(r, 10 * dp, 10 * dp, p)
        p.style = Paint.Style.FILL; p.alpha = 255
    }

    private fun mix(a: Int, b: Int, t: Float): Int {
        fun part(from: Int, to: Int) = (from + (to - from) * t).toInt()
        return Color.rgb(part(Color.red(a), Color.red(b)), part(Color.green(a), Color.green(b)), part(Color.blue(a), Color.blue(b)))
    }
}
