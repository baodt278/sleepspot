package vn.local.sleepspot.ui

import android.media.AudioManager
import android.view.HapticFeedbackConstants
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.Calendar
import kotlinx.coroutines.launch
import vn.local.sleepspot.R
import vn.local.sleepspot.alarm.Alarms
import vn.local.sleepspot.core.SleepPlan
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.service
import vn.local.sleepspot.spotify.Net
import vn.local.sleepspot.spotify.Playlists
import vn.local.sleepspot.spotify.Preload
import vn.local.sleepspot.ui.widget.Clicks
import vn.local.sleepspot.ui.widget.CycleBar
import vn.local.sleepspot.ui.widget.GLASS
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Motion
import vn.local.sleepspot.ui.widget.Pill
import vn.local.sleepspot.ui.widget.SOFT
import vn.local.sleepspot.ui.widget.Scenery
import vn.local.sleepspot.ui.widget.Time
import vn.local.sleepspot.ui.widget.TimeInput
import vn.local.sleepspot.ui.widget.Words
import vn.local.sleepspot.ui.widget.cardScene
import vn.local.sleepspot.ui.widget.now
import vn.local.sleepspot.ui.widget.rememberShake
import vn.local.sleepspot.ui.widget.shaken
import vn.local.sleepspot.ui.widget.tap

// The sheets for choosing a time and setting the alarm.

/** Any alarm time at all, starting from the given moment. bed is when sleep starts, 0 = now. */
internal fun Shell.askAlarm(from: Long, bed: Long) {
    val k = Calendar.getInstance().apply { timeInMillis = from }
    askTime(tr("confirm.ask_time"), k.get(Calendar.HOUR_OF_DAY), k.get(Calendar.MINUTE)) { hour, min ->
        confirm(SleepPlan.next(hour, min, System.currentTimeMillis()), bed)
    }
}

/** Asks for an hour and a minute, in the way the user picked in the Look tab. */
internal fun Shell.askTime(title: String, hour: Int, min: Int, now: (() -> Unit)? = null, done: (hour: Int, min: Int) -> Unit) = show {
    val time = remember { Time(hour, min) }
    Header(R.drawable.ic_clock, title, modifier = Modifier.piece(0))
    TimeInput.Show(Prefs.PICKER.now(), time, Modifier.piece(14))
    if (now != null) Pill(tr("confirm.sleep_right_now"), Modifier.piece(14)) { close(); now() }
    Buttons(tr("confirm.choose")) { done(time.hour, time.minute) }
}

/** The last step before an alarm is set: when it rings, how much sleep that is, and what will be heard. bed 0 = now. */
internal fun Shell.confirm(first: Long, bed: Long) = show {
    val t = LocalTheme.current
    var at by remember { mutableLongStateOf(first) }
    watch()
    val now = this@confirm.now
    val asleep = SleepPlan.asleep(if (bed == 0L) now else bed, Prefs.FALL_ASLEEP.now(), at)
    Scenery(cardScene(), cardColors(), Modifier.piece(0), Motion.MIDDLE) {
        Column(Modifier.fillMaxWidth().padding(16.dp, 18.dp, 16.dp, 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Words(SleepPlan.day(at, now), 15, SOFT)
            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Nudge("−5", tr("confirm.earlier"), at, -5) { at = it }
                val says = tr("confirm.tap_to_change", SleepPlan.clock(at))
                Words(SleepPlan.clock(at), 44, Color.White, Modifier.weight(1f).tap { this@show.close(); askAlarm(at, bed) }.semantics { contentDescription = says }, TextAlign.Center)
                Nudge("+5", tr("confirm.later"), at, 5) { at = it }
            }
            CycleBar(asleep, 8.dp, Modifier.padding(top = 14.dp))
            Words(SleepPlan.verdict(asleep), 17, Color.White, Modifier.padding(top = 14.dp), TextAlign.Center)
            Words(tr("confirm.rings_in", SleepPlan.left(at, now)), 14, SOFT)
        }
    }

    val lists = remember { Playlists.enabled(a).size }
    Fact(R.drawable.ic_music, if (lists == 0) tr("confirm.random_top50") else tr("confirm.random_song", lists))
    val raise = Prefs.RAISE.now()
    val mute = !raise && a.service<AudioManager>().getStreamVolume(AudioManager.STREAM_MUSIC) == 0
    Fact(R.drawable.ic_volume, if (raise) tr("confirm.volume", Prefs.VOLUME.now()) else tr(if (mute) "confirm.volume_zero" else "confirm.volume_phone"), mute)
    if (Net.offline(a)) Fact(R.drawable.ic_wifi, tr(if (Net.alone(a)) "confirm.offline_wifi" else if (Prefs.WIFI.now()) "confirm.offline_asks" else "confirm.offline"), !Net.alone(a))
    Buttons(tr("confirm.set_alarm")) { Alarms.set(a, at); Preload.start(a); go(Shell.SLEEP) }
}

/** A small picture and what it says. */
@Composable
private fun Fact(@DrawableRes icon: Int, s: String, bad: Boolean = false) {
    val t = LocalTheme.current
    Row(Modifier.piece(10), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Badge(icon, fg = if (bad) t.bad else t.accent)
        Words(s, 14, if (bad) t.bad else t.text, Modifier.weight(1f))
    }
}

/** Moves the time, never to less than a minute from now. */
@Composable
private fun Nudge(s: String, name: String, at: Long, min: Int, set: (Long) -> Unit) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val shake = rememberShake()
    Box(Modifier.size(52.dp).shaken(shake).tap {
        val to = at + min * SleepPlan.MIN
        if (to < System.currentTimeMillis() + SleepPlan.MIN) scope.launch { shake.shake() }
        else {
            set(to)
            Clicks.tick(view.context, 1f)
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }.clip(CircleShape).background(GLASS).semantics { contentDescription = name }, Alignment.Center) { Words(s, 16, Color.White) }
}
