package vn.local.sleepspot.ui.widget

import android.graphics.Canvas
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.local.sleepspot.core.TimeEntry
import vn.local.sleepspot.core.tr

/** A clock dial: first the hour, on two rings, then the minute. The digits above switch between the two. */
@Composable
internal fun DialPicker(time: Time, modifier: Modifier) {
    val t = LocalTheme.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var minutes by remember { mutableStateOf(false) }          // the dial shows minutes

    fun set(v: Int) {
        if (v == (if (minutes) time.minute else time.hour)) return
        if (minutes) time.minute = v else time.hour = v
        Clicks.tick(view.context, if (minutes) 1.08f else .82f)
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }
    @Composable
    fun Digits(m: Boolean) {
        val on = minutes == m
        val says = if (m) tr("picker.minute_is", time.minute) else tr("picker.hour_is", time.hour)
        Words(two(if (m) time.minute else time.hour), 32, if (on) t.onAccent else t.text, Modifier.width(92.dp).tap { minutes = m }.clip(RoundedCornerShape(16.dp))
            .background(if (on) t.accent else t.bg).padding(vertical = 4.dp).semantics { contentDescription = says }, TextAlign.Center)
    }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Digits(false)
            Words("  :  ", 30, t.accent)
            Digits(true)
        }
        val name = tr(if (minutes) "picker.choose_the_minute" else "picker.choose_the_hour")
        Moving(t, modifier = Modifier.padding(top = 14.dp).size(252.dp).testTag("Dial").semantics {
            contentDescription = name
            val most = if (minutes) 59 else 23
            progressBarRangeInfo = ProgressBarRangeInfo((if (minutes) time.minute else time.hour).toFloat(), 0f..most.toFloat(), most - 1)
            setProgress { set(it.roundToInt().coerceIn(0, most)); true }
        }.pointerInput(Unit) {
            awaitEachGesture {
                var e = awaitFirstDown()
                val id = e.id
                while (true) {
                    e.consume()
                    val x = e.position.x - size.width / 2.0
                    val y = e.position.y - size.height / 2.0
                    val far = hypot(x, y)
                    // the very middle has no direction; between the two rings of hours is where they part
                    if (far > 14.dp.toPx()) set(if (minutes) TimeEntry.minute(x, y) else TimeEntry.hour(x, y, far < size.width / 2.0 - 41.dp.toPx()))
                    if (!e.pressed) break
                    e = awaitPointerEvent().changes.firstOrNull { it.id == id } ?: return@awaitEachGesture
                }
                Clicks.lock(view.context)
                if (!minutes) scope.launch { delay(180); minutes = true }
            }
        }, moves = false) { dp -> Dial(dp, t, time) { minutes } }
    }
}

private class Dial(dp: Float, t: Theme, private val chosen: Time, private val minutes: () -> Boolean) : Drawing(dp) {
    private val bg = t.bg.int
    private val accent = t.accent.int
    private val on = t.onAccent.int
    private val text = t.text.int
    private val dim = t.dim.int

    private fun ring(inner: Boolean) = width / 2 - (if (inner) 58 else 24) * dp

    override fun onDraw(c: Canvas) {
        val m = width / 2
        val minutes = minutes()
        val now = if (minutes) chosen.minute else chosen.hour
        p.color = bg
        c.drawCircle(m, m, m, p)
        val far = ring(!minutes && TimeEntry.inner(now))
        val a = PI * 2 * if (minutes) now / 60.0 else now % 12 / 12.0
        val x = m + far * sin(a).toFloat()
        val y = m - far * cos(a).toFloat()
        p.color = accent
        p.strokeWidth = 2 * dp
        c.drawLine(m, m, x, y, p)
        c.drawCircle(m, m, 4 * dp, p)
        c.drawCircle(x, y, 18 * dp, p)
        if (minutes) for (i in 0 until 60 step 5) number(c, m, i / 5, two(i), false, i == now)
        else for (h in 0 until 24) number(c, m, h % 12, two(h), TimeEntry.inner(h), h == now)
        if (minutes && now % 5 != 0) { p.color = on; c.drawCircle(x, y, 2.5f * dp, p) }
    }

    private fun number(c: Canvas, m: Float, at: Int, s: String, inner: Boolean, here: Boolean) {
        val a = PI * 2 * at / 12
        word(c, s, m + ring(inner) * sin(a).toFloat(), m - ring(inner) * cos(a).toFloat(), if (inner) 13f else 16f, if (here) on else if (inner) dim else text)
    }
}
