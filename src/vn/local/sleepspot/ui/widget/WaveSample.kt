package vn.local.sleepspot.ui.widget

import android.graphics.Canvas
import java.util.Random
import kotlin.math.exp
import kotlin.math.sin

/** A sound as a row of lines, always the same for the same name: loud at first, then fading. */
class WaveSample(dp: Float, t: Theme, private val sound: String, private val playing: Boolean) : Drawing(dp) {
    private val accent = t.accent.int
    private val dim = t.dim.int

    override fun onDraw(c: Canvas) {
        val random = Random(sound.hashCode() * 0x5DEECE66DL)
        val t = time
        val n = 17
        val every = 5 + random.nextInt(8)
        val gap = 6 * dp
        val y = height / 2f
        val x = width / 2f - gap * (n - 1) / 2
        for (i in 0 until n) {
            val fade = exp(-(i % every) * 2f / every)
            val tall = height * (.12f + .8f * fade * (.45f + .55f * random.nextFloat())) *
                if (playing) .7f + .3f * sin(t * 7 - i * .8f) else .88f + .12f * sin(t * 2 - i * .6f)
            box(c, x + i * gap, y, 3 * dp, tall, 2f, if (playing) accent else dim)
        }
    }
}
