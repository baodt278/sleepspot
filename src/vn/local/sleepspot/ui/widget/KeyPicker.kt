package vn.local.sleepspot.ui.widget

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import vn.local.sleepspot.core.TimeEntry
import vn.local.sleepspot.core.tr

private const val BACK = '⌫'

/** Types the time on a number pad. Until the first key it shows the time it was opened with. */
@Composable
internal fun KeyPicker(time: Time, modifier: Modifier) {
    val t = LocalTheme.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val shake = rememberShake()
    val first = remember { intArrayOf(time.hour, time.minute) }
    var typed by remember { mutableStateOf("") }

    fun key(k: Char) {
        val next = if (k == BACK) typed.dropLast(1) else TimeEntry.type(typed, k.digitToInt())
        if (next == null) { scope.launch { shake.shake() }; view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); return }
        typed = next
        val now = if (next.isEmpty()) first else TimeEntry.read(next)
        time.hour = now[0]; time.minute = now[1]
        Clicks.tick(view.context, 1f)
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        val now = two(time.hour) + ":" + two(time.minute)
        // What was typed is bright, what is still to come is dim
        val bright = if (typed.isEmpty()) 5 else typed.length + if (typed.length > 2) 1 else 0
        Row(Modifier.shaken(shake).clearAndSetSemantics { contentDescription = now }) {
            Words(now.take(bright), 44, t.text)
            Words(now.drop(bright), 44, t.dim.copy(.5f))
        }
        for (row in listOf("123", "456", "789", " 0$BACK")) Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp)) {
            for (k in row) if (k == ' ') Spacer(Modifier.weight(1f)) else {
                val name = if (k == BACK) tr("picker.delete_a_digit") else "$k"
                Box(Modifier.weight(1f).height(48.dp).tap { key(k) }.clip(RoundedCornerShape(28.dp)).background(t.bg).semantics { contentDescription = name }, Alignment.Center) {
                    Words("$k", 22, t.text)
                }
            }
        }
    }
}
