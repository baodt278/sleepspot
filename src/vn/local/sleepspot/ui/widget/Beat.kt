package vn.local.sleepspot.ui.widget

import android.animation.ValueAnimator
import android.os.SystemClock
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay

/**
 * One clock for all that moves in a window, so that everything on it changes in the same picture. It is only read while
 * something is drawn: then nothing is laid out or composed again, and what is out of sight costs nothing.
 */
class Beat internal constructor() {
    /** Seconds. Everything that moves goes by this, so nothing jumps when it is made again. Stands still when animations are turned off on the phone. */
    var time by mutableDoubleStateOf(now()); internal set
    /** Milliseconds, as in System.currentTimeMillis; goes on once a second even when nothing may move. */
    var clock by mutableLongStateOf(System.currentTimeMillis()); internal set

    companion object {
        private const val TURN = 3_600_000L
        fun on(): Boolean = ValueAnimator.areAnimatorsEnabled()
        internal fun now(): Double = if (on()) SystemClock.uptimeMillis() % TURN / 1000.0 else 20.0
    }
}
val LocalBeat = staticCompositionLocalOf<Beat> { error("no beat") }

/** Gives the beat to what is inside; it rests while on is false, as under a sheet. Compose itself stops it when the app is not on the screen. */
@Composable
fun Beating(on: Boolean = true, content: @Composable () -> Unit) {
    val beat = remember { Beat() }
    val view = LocalView.current
    if (on) LaunchedEffect(beat, view) {
        val line = WaitingLine(view)
        while (true) {
            if (!Beat.on()) delay(1000 - System.currentTimeMillis() % 1000)
            withFrameNanos {
                if (!line.long(it)) beat.time = Beat.now()
                beat.clock = System.currentTimeMillis()
            }
        }
    }
    CompositionLocalProvider(LocalBeat provides beat, content = content)
}

/**
 * After one slow picture the next ones wait in line behind it, and as something always moves the line would never get
 * shorter: every picture would wait for the one before, every touch would show late, and there would be no pause left in
 * which lists make their next pieces. When that lasts, one picture is left out and all is well again.
 */
private class WaitingLine(private val view: View) {
    private val most = (.7e9f / (view.display?.refreshRate ?: 60f)).toLong()        // nanoseconds
    private var full = 0
    private var broke = 0L

    /** To be asked at the start of a picture, with the moment it is for. true: leave this one out. */
    fun long(frame: Long): Boolean {
        // Runs as soon as this picture has been handed over
        view.handler?.postAtFrontOfQueue { full = if (System.nanoTime() - frame > most) full + 1 else 0 }
        if (full < LASTING || frame - broke < BREAK) return false
        full = 0
        broke = frame
        return true
    }
    private companion object {
        const val LASTING = 5            // pictures
        const val BREAK = 700_000_000L
    }
}
