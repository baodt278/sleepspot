package vn.local.sleepspot.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.concurrent.thread
import vn.local.sleepspot.R
import vn.local.sleepspot.alarm.Backup
import vn.local.sleepspot.core.Defaults
import vn.local.sleepspot.core.SleepPlan
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.spotify.Net
import vn.local.sleepspot.spotify.Preload
import vn.local.sleepspot.ui.widget.Level
import vn.local.sleepspot.ui.widget.Levels
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Moving
import vn.local.sleepspot.ui.widget.Pill
import vn.local.sleepspot.ui.widget.Small
import vn.local.sleepspot.ui.widget.StopSample
import vn.local.sleepspot.ui.widget.StopView
import vn.local.sleepspot.ui.widget.VolumeBars
import vn.local.sleepspot.ui.widget.Words
import vn.local.sleepspot.ui.widget.now

/** The second tab: which music wakes you, and what happens while the alarm rings. */
internal fun LazyListScope.alarmTab(shell: Shell) {
    val a = shell.a
    piece("title", 0) {
        val n = playlists().count { it.optBoolean("on") }
        Column {
            Words(tr("app.tab_alarm"), 28, LocalTheme.current.text)
            Words(if (n == 0) tr("alarm.playlists_none") else tr("alarm.playlists_on", n), 14, LocalTheme.current.dim, Modifier.padding(top = 6.dp))
        }
    }
    playlistCard()

    head(tr("alarm.group_ringing"))
    fold("volume", R.drawable.ic_volume, tr("app.volume"), { if (Prefs.RAISE.now()) tr("alarm.volume_now", Prefs.VOLUME.now()) else tr("alarm.volume_phone") }) {
        val t = LocalTheme.current
        val raise = Prefs.RAISE.now()
        val volume = Prefs.VOLUME.now()
        Toggle(R.drawable.ic_volume, tr("alarm.volume_switch"), tr("alarm.volume_switch_note"), raise) { Prefs.RAISE[a] = it }
        if (raise) Levels(tr("app.volume"), volume, t, modifier = Modifier.padding(top = 10.dp).fillMaxWidth().height((76 + Level.HEAD).dp), change = { Prefs.VOLUME[a] = it }) { VolumeBars(it, t, volume) }
        else Tip(tr("alarm.volume_muted"), bad = true)
    }
    fold("fallback", R.drawable.ic_bell, tr("alarm.backup"), { tr("alarm.backup_now", Prefs.FALLBACK.now()) }) {
        Ruler(tr("alarm.backup"), 10, 120, 5, Prefs.FALLBACK.now(), { tr("alarm.seconds", it) }, Defaults.numbers("quick.fallback"), { tr("alarm.seconds_short", it) }) { Prefs.FALLBACK[a] = it }
        BackupSound()
    }
    fold("stop", R.drawable.ic_touch, tr("alarm.stop"), { StopView.names()[Prefs.STOP.now()] }) {
        val t = LocalTheme.current
        val stop = Prefs.STOP.now()
        val ways = StopView.names()
        Options(R.drawable.ic_touch, tr("alarm.stop"), ways.size, stop) { i ->
            Tile(ways[i], i == Prefs.STOP.now(), pick = { Prefs.STOP[a] = i }) { Moving(t, i, modifier = Modifier.fillMaxWidth().height(76.dp)) { StopSample(it, t, i) } }
        }
        Tip(StopView.notes()[stop])
        Small(tr("look.try_it"), Modifier.padding(top = 12.dp).fillMaxWidth()) { RingScreen.preview(a) }
    }
    fold("snooze", R.drawable.ic_alarm, tr("alarm.snooze"), { snooze(Prefs.SNOOZE.now()) }) {
        Ruler(tr("alarm.snooze"), 0, 30, 1, Prefs.SNOOZE.now(), ::snooze, Defaults.numbers("quick.snooze"),
            { if (it == 0) tr("alarm.snooze_none") else SleepPlan.span(it.toLong()) }) { Prefs.SNOOZE[a] = it }
    }
    fold("connect", R.drawable.ic_wifi, tr("alarm.ready"), {
        shell.watch()
        val early = Prefs.PRELOAD.now()
        Prefs.WIFI.now()
        val alone = Net.alone(a)
        tr(when {
            !Preload.secure(a) -> if (alone) "alarm.ready_wifi" else "alarm.ready_no_wifi"
            alone -> if (early) "alarm.ready_both" else "alarm.ready_wifi"
            else -> if (early) "alarm.ready_playlist" else "alarm.ready_none"
        })
    }) {
        shell.watch()
        val wifi = Prefs.WIFI.now()
        Toggle(R.drawable.ic_wifi, tr("alarm.wifi"), tr("alarm.wifi_note"), wifi) { Prefs.WIFI[a] = it }
        val asks = wifi && !Net.alone(a)
        Tip(tr(if (asks) "alarm.wifi_asks" else "alarm.mobile_data"), bad = asks)
        if (Preload.secure(a)) {             // a locked phone cannot switch playlists, see Preload
            val early = Prefs.PRELOAD.now()
            Toggle(R.drawable.ic_music, tr("alarm.preload"), tr("alarm.preload_note"), early) { Prefs.PRELOAD[a] = it }
            Tip(tr(if (early) "alarm.preload_on" else "alarm.preload_off"))
        }
    }
    piece("test", 20) { Pill(tr("alarm.test"), Modifier.fillMaxWidth(), main = true, icon = R.drawable.ic_alarm) { shell.confirm(System.currentTimeMillis() + 15_000, 0) } }
}

private fun snooze(n: Int) = if (n == 0) tr("alarm.snooze_off") else tr("alarm.snooze_now", n)

private var copying by mutableStateOf(false)

/** The phone's own alarm or a song from the phone, and a button to hear the chosen one. */
@Composable
private fun BackupSound() {
    val shell = LocalShell.current
    val a = shell.a
    shell.watch()
    Prefs.BACKUP_OWN.now()
    val name = Prefs.BACKUP_NAME.now()
    val own = Backup.own(a)
    val there = Backup.there(a)
    val pick = rememberFile { from ->
        if (!copying) {
            copying = true
            thread {                         // goes on when the app is left meanwhile
                val error = Backup.add(a.applicationContext, from)
                a.runOnUiThread {
                    copying = false
                    if (error != null) Toast.makeText(a.applicationContext, error, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    fun choose(own: Boolean) { Backup.quiet(); Prefs.BACKUP_OWN[a] = own }
    Words(tr("alarm.backup_what"), 14, LocalTheme.current.dim, Modifier.padding(top = 18.dp))
    Line(tr("alarm.backup_phone"), "", !own) { choose(false) }
    Line(if (there) name else tr("alarm.backup_song"), tr(if (copying) "alarm.backup_copying" else if (there) "alarm.backup_song" else "alarm.backup_song_how"), own) {
        if (there) choose(true) else { Backup.quiet(); pick() }
    }
    Side(12) {
        val plays = Backup.previewing()
        Small(if (plays) "■  " + tr("alarm.backup_quiet") else "▶  " + tr("alarm.backup_hear"), Modifier.weight(1f)) {
            if (plays) Backup.quiet() else Backup.preview(a) { shell.refresh() }
            shell.refresh()
        }
        if (there) Small(tr("alarm.backup_other"), Modifier.weight(1f)) { Backup.quiet(); pick() }
    }
    Tip(tr("alarm.backup_note"))
}
