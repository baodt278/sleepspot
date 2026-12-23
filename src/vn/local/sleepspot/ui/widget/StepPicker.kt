package vn.local.sleepspot.ui.widget

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.local.sleepspot.core.tr

/** Big digits with a plus above and a minus below; holding a button runs on, faster and faster. */
@Composable
internal fun StepPicker(time: Time, modifier: Modifier) = Row(modifier.fillMaxWidth(), Arrangement.Center, Alignment.CenterVertically) {
    Steps(time.hour, 24, .85f, tr("picker.hour_up"), tr("picker.hour_down")) { time.hour = it }
    TimeInput.Colon(32)
    Steps(time.minute, 60, 1.05f, tr("picker.minute_up"), tr("picker.minute_down")) { time.minute = it }
}

@Composable
private fun Steps(value: Int, count: Int, pitch: Float, up: String, down: String, change: (Int) -> Unit) {
    val view = LocalView.current
    val now by rememberUpdatedState(value)
    fun step(by: Int) {
        change((now + by).mod(count))
        Clicks.tick(view.context, pitch)
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }
    Column(Modifier.width(118.dp)) {
        Step("+", up) { step(1) }
        Words(two(value), 44, LocalTheme.current.text, Modifier.fillMaxWidth().padding(vertical = 10.dp), TextAlign.Center)
        Step("−", down) { step(-1) }
    }
}

@Composable
private fun Step(s: String, name: String, act: () -> Unit) {
    val t = LocalTheme.current
    val scope = rememberCoroutineScope()
    val go by rememberUpdatedState(act)
    Box(Modifier.fillMaxWidth().height(56.dp).tap { go() }.pointerInput(Unit) {
        // Only watches: the tap itself is counted above
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            val run = scope.launch {
                delay(viewConfiguration.longPressTimeoutMillis)
                var wait = 220L
                while (true) { go(); delay(wait); wait = max(45, wait * 4 / 5) }
            }
            waitForUpOrCancellation()
            run.cancel()
        }
    }.clip(RoundedCornerShape(28.dp)).background(t.bg).semantics { contentDescription = name }, Alignment.Center) { Words(s, 26, t.accent) }
}
