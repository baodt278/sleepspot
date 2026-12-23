package vn.local.sleepspot.ui.widget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import vn.local.sleepspot.core.tr

/** An hour and a minute while they are being chosen. */
class Time(hour: Int, minute: Int) {
    var hour by mutableIntStateOf(hour)
    var minute by mutableIntStateOf(minute)
}

/** The ways to enter a time; the user picks one of five. */
object TimeInput {
    // Saved on people's phones: never change or reuse a number.
    const val GEAR = 0
    const val FLAT = 1
    const val DIAL = 2
    const val STEPS = 3
    const val KEYS = 4

    fun names(): List<String> = listOf("gears", "flat", "dial", "steps", "keys").map { tr("picker.style_$it") }

    @Composable
    fun Show(style: Int, time: Time, modifier: Modifier = Modifier) = when (style) {
        DIAL -> DialPicker(time, modifier)
        STEPS -> StepPicker(time, modifier)
        KEYS -> KeyPicker(time, modifier)
        else -> Row(modifier.fillMaxWidth(), Arrangement.Center, Alignment.CenterVertically) {
            // They start a few teeth away and roll into place, so it reads as a gear straight away.
            GearWheel(24, time.hour, 3, 650, .82f, tr("picker.hour"), style == FLAT, Modifier.size(118.dp, 220.dp)) { time.hour = it }
            Colon(30)
            GearWheel(60, time.minute, 6, 900, 1.08f, tr("picker.minute"), style == FLAT, Modifier.size(118.dp, 220.dp)) { time.minute = it }
        }
    }

    @Composable
    internal fun Colon(width: Int) = Words(":", 34, LocalTheme.current.accent, Modifier.width(width.dp), TextAlign.Center)
}

internal fun two(n: Int): String = n.toString().padStart(2, '0')
