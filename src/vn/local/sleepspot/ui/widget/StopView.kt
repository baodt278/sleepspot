package vn.local.sleepspot.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.Random
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import vn.local.sleepspot.R
import vn.local.sleepspot.core.StopWay
import vn.local.sleepspot.core.Sum
import vn.local.sleepspot.core.tr

/** The ways to stop the alarm. */
object StopView {
    private const val HOLD_MS = 2000
    private const val TAPS = 10
    private const val SUMS = 3
    private val WAYS = listOf("tap", "slide", "hold", "many", "sums")

    fun names(): List<String> = WAYS.map { tr("stop.$it") }
    fun notes(): List<String> = WAYS.map { tr("stop.${it}_note") }

    @Composable
    fun Show(way: Int, modifier: Modifier = Modifier, stop: () -> Unit) = when (way) {
        StopWay.SLIDE, StopWay.HOLD -> Pull(way == StopWay.SLIDE, modifier, stop)
        StopWay.MATH -> Sums(modifier, stop)
        StopWay.MANY -> Many(modifier, stop)
        else -> White(tr("stop.stop_alarm"), modifier.fillMaxWidth(), stop)
    }

    @Composable
    private fun White(s: String, modifier: Modifier, act: () -> Unit) = Pill(s, modifier, bg = Color.White, fg = INK, size = 19, act = act)

    @Composable
    private fun Many(modifier: Modifier, stop: () -> Unit) {
        val view = LocalView.current
        var left by remember { mutableIntStateOf(TAPS) }
        White(if (left == TAPS) tr("stop.many_start", TAPS) else tr("stop.many_left", left), modifier.fillMaxWidth()) {
            if (left > 1) { left--; view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) } else stop()
        }
    }

    @Composable
    private fun Sums(modifier: Modifier, stop: () -> Unit) {
        val view = LocalView.current
        val scope = rememberCoroutineScope()
        val shake = rememberShake()
        val random = remember { Random() }
        var done by remember { mutableIntStateOf(0) }
        var wrong by remember { mutableStateOf(false) }
        var sum by remember { mutableStateOf(Sum(random)) }
        Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0x33000000)).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Words(tr(if (wrong) "stop.sums_wrong" else "stop.sums_step", done + 1, SUMS), 14, Color(0xCCFFFFFF), align = TextAlign.Center)
            Words(sum.question, 32, Color.White, Modifier.padding(top = 2.dp).shaken(shake), TextAlign.Center)
            Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(8.dp)) {
                for (n in sum.choices) White("$n", Modifier.weight(1f)) {
                    wrong = n != sum.answer
                    if (!wrong && ++done >= SUMS) stop()
                    else {
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        if (wrong) scope.launch { shake.shake() }
                        sum = Sum(random)
                    }
                }
            }
        }
    }

    /** To slide or to hold. */
    @Composable
    private fun Pull(slide: Boolean, modifier: Modifier, stop: () -> Unit) {
        val view = LocalView.current
        val c = LocalContext.current
        val scope = rememberCoroutineScope()
        val at = remember { Animatable(0f) }                  // 0..1
        var held by remember { mutableStateOf(false) }
        var done by remember { mutableStateOf(false) }
        fun finish() {
            if (done) return
            done = true
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            stop()
        }
        val name = tr("stop.stop_alarm")
        Moving(slide, modifier = modifier.fillMaxWidth().height(68.dp).testTag("StopView").semantics {
            contentDescription = name
            onClick { finish(); true }                         // only screen readers get here, touches are handled below
        }.pointerInput(slide) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val knob = size.height
                val way = (size.width - knob).toFloat()
                if (done || slide && down.position.x > at.value * way + knob * 1.3f) return@awaitEachGesture          // must start on the knob
                down.consume()
                held = true
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                val grab = down.position.x - at.value * way
                scope.launch {
                    if (slide) at.stop() else { at.animateTo(1f, tween((HOLD_MS * (1 - at.value)).toInt(), easing = LinearEasing)); if (held) finish() }
                }
                while (true) {
                    val e = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    e.consume()
                    if (!e.pressed) break
                    if (slide && !done) {
                        val to = ((e.position.x - grab) / way).coerceIn(0f, 1f)
                        scope.launch { at.snapTo(to) }
                        if (to >= .97f) finish()
                    }
                }
                held = false
                if (!done) scope.launch { if (slide) at.animateTo(0f, spring(.6f, 500f)) else at.animateTo(0f, tween(320)) }
            }
        }) { dp -> Track(dp, c, slide, { at.value }) { held } }
    }

    private class Track(dp: Float, c: Context, private val slide: Boolean, private val pulled: () -> Float, private val held: () -> Boolean) : Drawing(dp) {
        private val icon = c.getDrawable(R.drawable.ic_alarm)!!.mutate().apply { setTint(INK.int) }

        override fun onDraw(c: Canvas) {
            val w = width
            val h = height
            val at = pulled()
            val x = max(0f, at) * (w - h)
            p.color = clear(0x40)
            r.set(0f, 0f, w, h)
            c.drawRoundRect(r, h / 2, h / 2, p)
            p.typeface = BOLD; p.textSize = 19 * dp; p.textAlign = Paint.Align.CENTER
            val base = h / 2 - (p.ascent() + p.descent()) / 2
            if (slide) {
                p.color = clear(0x59)
                r.set(0f, 0f, x + h, h)
                c.drawRoundRect(r, h / 2, h / 2, p)
                // A band of light runs over the words, the way to pull.
                val shine = part(time / 1.8f) * (w + 120 * dp) - 60 * dp
                p.color = WHITE
                p.alpha = (255 * max(0f, 1 - at * 2)).roundToInt()
                p.shader = LinearGradient(shine - 60 * dp, 0f, shine + 60 * dp, 0f, intArrayOf(clear(0xB3), WHITE, clear(0xB3)), null, Shader.TileMode.CLAMP)
                c.drawText(tr("stop.slide_to_stop"), h + (w - h) / 2, base, p)
                p.shader = null
                p.color = WHITE
                c.drawCircle(x + h / 2, h / 2, h / 2 - (if (held()) 2 else 5) * dp, p)
                val s = (13 * dp).roundToInt()
                val cx = (x + h / 2).roundToInt()
                val cy = (h / 2).roundToInt()
                icon.setBounds(cx - s, cy - s, cx + s, cy + s)
                icon.draw(c)
            } else {
                val s = tr(if (held()) "stop.keep_holding" else "stop.hold_to_stop")
                p.color = WHITE
                c.drawText(s, w / 2, base, p)
                c.save()                            // the filled part is white with dark words
                c.clipRect(0f, 0f, w * max(0f, at), h)
                c.drawRoundRect(r, h / 2, h / 2, p)
                p.color = INK.int
                c.drawText(s, w / 2, base, p)
                c.restore()
            }
        }
    }
}
