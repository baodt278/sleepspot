package vn.local.sleepspot.ui.widget

import android.graphics.Canvas
import android.graphics.Path
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import vn.local.sleepspot.core.SleepPlan

/** The night in pieces of one sleep cycle each; the last piece shows how far into it the alarm rings. */
@Composable
fun CycleBar(minutes: Int, height: Dp, modifier: Modifier = Modifier) {
    val now = remember { Animatable(0f) }
    LaunchedEffect(minutes) { now.animateTo(minutes.toFloat(), tween(800, easing = FastOutSlowInEasing)) }
    Moving(minutes, modifier = modifier.fillMaxWidth().height(height)) { dp -> Cycles(dp, minutes) { now.value } }
}

private class Cycles(dp: Float, private val asleep: Int, private val now: () -> Float) : Drawing(dp) {
    private val clip = Path()

    override fun onDraw(c: Canvas) {
        val full = SleepPlan.CYCLE
        val n = ((asleep + full - 1) / full).coerceIn(6, 10)
        val now = now()
        val shine = part(time / EVERY) * 2.5f * width            // where the light is; most of the time it has gone past
        val gap = 5 * dp
        val w = (width - gap * (n - 1)) / n
        val h = height
        for (i in 0 until n) {
            val x = i * (w + gap)
            val part = ((now - i * full) / full).coerceIn(0f, 1f)
            r.set(x, 0f, x + w, h)
            p.color = clear(0x40)
            c.drawRoundRect(r, h / 2, h / 2, p)
            if (part == 0f) continue
            clip.reset()
            clip.addRoundRect(r, h / 2, h / 2, Path.Direction.CW)
            c.save()
            c.clipPath(clip)
            p.color = WHITE
            p.alpha = (255 - if (Beat.on()) 120 * max(0f, 1 - abs(x + w / 2 - shine) / (1.2f * w)) else 0f).roundToInt()
            c.drawRect(x, 0f, x + w * part, h, p)
            c.restore()
        }
    }
    private companion object { const val EVERY = 4f }        // seconds
}
