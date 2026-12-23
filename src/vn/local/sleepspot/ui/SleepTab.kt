package vn.local.sleepspot.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.Calendar
import vn.local.sleepspot.R
import vn.local.sleepspot.alarm.Alarms
import vn.local.sleepspot.core.SleepPlan
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.Xiaomi
import vn.local.sleepspot.spotify.Net
import vn.local.sleepspot.spotify.Preload
import vn.local.sleepspot.ui.widget.ClockFace
import vn.local.sleepspot.ui.widget.CycleBar
import vn.local.sleepspot.ui.widget.GLASS
import vn.local.sleepspot.ui.widget.INK
import vn.local.sleepspot.ui.widget.Icon
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Motion
import vn.local.sleepspot.ui.widget.Pill
import vn.local.sleepspot.ui.widget.SOFT
import vn.local.sleepspot.ui.widget.Scenery
import vn.local.sleepspot.ui.widget.Small
import vn.local.sleepspot.ui.widget.Words
import vn.local.sleepspot.ui.widget.cardScene
import vn.local.sleepspot.ui.widget.now
import vn.local.sleepspot.ui.widget.tap

/** The first tab: the pending alarm, and times to wake up or go to bed. */
internal fun LazyListScope.sleepTab(shell: Shell) {
    val s = shell.saved
    val now = shell.now
    val wakeMode = shell.wakeMode
    val bed = shell.bed
    val next = s[Prefs.AT]
    if (next > now) piece("active", 0) { Active(next) } else title(tr("sleep.title"))
    if (next > now) offline(shell)
    val lost = s[Prefs.MISSED]
    if (lost != 0L) piece("missed") { Missed(lost) }

    piece("mode", 24) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(LocalTheme.current.card).padding(4.dp)) {
            Segment(R.drawable.ic_moon, tr("sleep.mode_bed"), !wakeMode, Modifier.weight(1f)) { shell.wakeMode = false }
            Segment(R.drawable.ic_sun, tr("sleep.mode_wake"), wakeMode, Modifier.weight(1f)) { shell.wakeMode = true }
        }
    }

    val wake = SleepPlan.next(s[Prefs.WAKE_HOUR], s[Prefs.WAKE_MINUTE], now)
    val fall = s[Prefs.FALL_ASLEEP]
    piece("clock") { BigClock(if (wakeMode) wake else bed) }
    if (wakeMode) piece("set", 18) { Pill(tr("sleep.set_alarm_for", SleepPlan.clock(wake)), Modifier.fillMaxWidth(), main = true, icon = R.drawable.ic_alarm) { shell.confirm(wake, 0) } }
    piece("list", 28) {
        Column {
            Words(tr(if (wakeMode) "sleep.list_bed" else "sleep.list_wake"), 18, LocalTheme.current.text)
            if (fall > 0) Words(tr("sleep.list_note", fall), 13, LocalTheme.current.dim, Modifier.padding(top = 2.dp))
        }
    }

    val choices = if (wakeMode) SleepPlan.bedtimes(wake, fall, now) else SleepPlan.wakeTimes(if (bed == 0L) now else bed, fall)
    for ((i, c) in choices.withIndex()) piece("choice ${c.minutes}", 12) { Choice(c, i) { shell.confirm(if (wakeMode) wake else c.at, if (wakeMode) c.at else bed) } }
    if (choices.isEmpty()) piece("too close", 12) { Words(tr("sleep.too_close"), 16, LocalTheme.current.text) }
}

/** The gradient of the time cards; it differs between the two ways to choose a time. */
@Composable
internal fun cardColors(): List<Color> = LocalTheme.current.let { if (LocalShell.current.wakeMode) it.wake else it.sleep }

@Composable
private fun Segment(@DrawableRes icon: Int, s: String, on: Boolean, modifier: Modifier, act: () -> Unit) {
    val t = LocalTheme.current
    Pill(s, modifier, main = on, icon = icon, bg = if (on) t.accent else t.card, fg = if (on) t.onAccent else t.dim, size = 14, padding = PaddingValues(4.dp, 11.dp), act = act)
}

/** The big clock; a tap changes its time. time 0 = now. */
@Composable
private fun BigClock(time: Long) {
    val shell = LocalShell.current
    val t = LocalTheme.current
    val style = Prefs.CLOCK.now()
    Column(Modifier.fillMaxWidth().tap { shell.askBedOrWake() }.clip(RoundedCornerShape(24.dp)).background(t.card).padding(20.dp, 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Words(tr(if (shell.wakeMode) "sleep.wake_up_time" else "sleep.bedtime"), 15, t.accent)
        ClockFace.Show(style, time, t.text, t.dim, t.accent, t.bg, Modifier.padding(vertical = 18.dp).fillMaxWidth().height(ClockFace.height(style).dp))
        Words(tr(if (time == 0L) "sleep.now_tap_to_change" else "sleep.tap_to_change"), 13, t.dim)
    }
}

/** Asks for the bedtime, or for the wake-up time. */
internal fun Shell.askBedOrWake() {
    if (wakeMode) askTime(tr("sleep.ask_wake"), saved[Prefs.WAKE_HOUR], saved[Prefs.WAKE_MINUTE]) { hour, min -> Prefs.WAKE_HOUR[a] = hour; Prefs.WAKE_MINUTE[a] = min }
    else {
        val k = Calendar.getInstance()
        if (bed != 0L) k.timeInMillis = bed
        askTime(tr("sleep.ask_bed"), k.get(Calendar.HOUR_OF_DAY), k.get(Calendar.MINUTE), { bed = 0 }) { hour, min -> bed = SleepPlan.next(hour, min, System.currentTimeMillis()) }
    }
}

/** Android gives no reason, but closing the app is the usual one. */
@Composable
private fun Missed(at: Long) = Panel(R.drawable.ic_alarm, tr("missed.title", SleepPlan.clock(at))) {
    val a = LocalShell.current.a
    Tip(tr(if (Xiaomi.phone()) "missed.xiaomi" else "missed.other"), bad = true)
    Side(12) {
        Small(tr("missed.known"), Modifier.weight(1f)) { Prefs.MISSED[a] = 0L }
        Small(tr("missed.settings"), Modifier.weight(1f)) { if (Xiaomi.phone()) Permissions.open(a, *Permissions.autostart()) else Permissions.open(a) }
    }
}

/** The card of the pending alarm, in the look it had when it was confirmed. */
@Composable
private fun Active(at: Long) {
    val shell = LocalShell.current
    val a = shell.a
    val now = shell.now
    shell.watch()
    Scenery(cardScene(), cardColors(), Modifier.fillMaxWidth(), Motion.LEFT, 11) {
        Column(Modifier.padding(16.dp, 16.dp, 16.dp, 18.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Badge(R.drawable.ic_alarm, GLASS, Color.White)
                Column {
                    Words(tr("sleep.alarm_is_on"), 16, Color.White)
                    Words(tr("sleep.time_left", SleepPlan.left(at, now)), 13, SOFT)
                }
            }
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Words(SleepPlan.clock(at), 44, Color.White, Modifier.weight(1f))
                Pill(tr("sleep.cancel"), bg = GLASS, fg = Color.White) { Alarms.cancel(a); Preload.stop(a); shell.refresh() }
            }
            CycleBar(SleepPlan.asleep(now, Prefs.FALL_ASLEEP.now(), at), 7.dp, Modifier.padding(top = 8.dp))
            val from = Preload.note(a, at)
            if (from.isNotEmpty()) Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Icon(R.drawable.ic_music, Color.White, 18.dp)
                Words(from, 14, Color.White)
            }
            if (Preload.again(a, at)) Pill(tr("preload.again"), Modifier.padding(top = 12.dp).fillMaxWidth(), bg = GLASS, fg = Color.White) { Preload.start(a, true); shell.refresh() }
        }
    }
}
private fun LazyListScope.offline(shell: Shell) {
    shell.watch()
    val a = shell.a
    if (Net.offline(a)) piece("offline") {
        Panel(R.drawable.ic_wifi, tr("sleep.offline_title")) {
            val alone = Net.alone(a)
            Tip(tr(if (alone) "sleep.offline_wifi" else if (Prefs.WIFI.now()) "sleep.offline_asks" else "sleep.offline"), bad = !alone)
            Small(tr("sleep.connect"), Modifier.padding(top = 10.dp).fillMaxWidth()) { Net.panel(a) }
        }
    }
}

/** One suggestion; a tap offers to set the alarm. */
@Composable
private fun Choice(c: SleepPlan.Choice, number: Int, act: () -> Unit) = Scenery(cardScene(), cardColors(), Modifier.fillMaxWidth().tap(act = act), Motion.LEFT, number) {
    val t = LocalTheme.current
    Column(Modifier.padding(20.dp, 18.dp, 18.dp, 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Words(SleepPlan.clock(c.at), 42, Color.White)
                    val label = if (c.nap()) "sleep.nap" else if (c.recommended()) "sleep.recommended" else null
                    if (label != null) Words(tr(label), 13, INK, Modifier.clip(RoundedCornerShape(12.dp)).background(if (t.light) Color.White else t.accent).padding(10.dp, 4.dp), TextAlign.Center)
                }
                Words(SleepPlan.length(c.minutes), 16, SOFT)
            }
            Badge(R.drawable.ic_alarm, GLASS, Color.White, 48.dp)
        }
        CycleBar(c.minutes, 7.dp, Modifier.padding(top = 14.dp))
    }
}
