package vn.local.sleepspot.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import java.io.IOException
import vn.local.sleepspot.R
import vn.local.sleepspot.alarm.Alarms
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Journal
import vn.local.sleepspot.data.Xiaomi
import vn.local.sleepspot.data.service
import vn.local.sleepspot.spotify.Net
import vn.local.sleepspot.spotify.Playlists
import vn.local.sleepspot.spotify.Preload
import vn.local.sleepspot.spotify.Spotify
import vn.local.sleepspot.ui.widget.Field
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Small
import vn.local.sleepspot.ui.widget.Words
import vn.local.sleepspot.update.Updater

/** What the app did lately and what phone it runs on, to look at and to send. Nothing leaves the phone from here by itself. */
internal fun Shell.report() = show {
    val t = LocalTheme.current
    val what = rememberTextFieldState()
    val facts = remember { Report.facts(a) }
    fun whole() = what.text.trim().toString().let { if (it.isEmpty()) facts else it + "\n\n" + facts }
    Header(R.drawable.ic_bug, tr("report.title"), tr("report.note"), Modifier.piece(0))
    Field(what, tr("report.what"), Modifier.piece(14), lines = 2..4, keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
    Box(Modifier.piece(10).weight(1f, fill = false).heightIn(max = 200.dp).clip(RoundedCornerShape(14.dp)).background(t.bg).verticalScroll(rememberScrollState()).padding(14.dp, 12.dp)) {
        Words(facts, 11, t.dim, font = FontFamily.Monospace)
    }
    Tip(tr("report.inside"), modifier = Modifier.piece(0))
    Row(Modifier.piece(12), Arrangement.spacedBy(10.dp)) {
        Small(tr("report.copy"), Modifier.weight(2f)) { Report.copy(a, whole()); Report.toast(a, tr("report.copied")) }
        Small(tr("report.github"), Modifier.weight(3f)) {
            Report.copy(a, whole())
            Report.toast(a, tr("report.github_note"))
            Report.open(a, Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${Updater.REPO}/issues/new")))
        }
    }
    Buttons(tr("report.share"), close = false) { Report.share(a, whole()) }
}

internal object Report {
    private const val LINES = 40_000                 // letters of the journal: weeks of normal use

    fun copy(a: Context, s: String) = a.service<ClipboardManager>().setPrimaryClip(ClipData.newPlainText("SleepSpot", s))

    /** As a file: too long for a message. */
    fun share(a: Context, s: String) {
        try { Journal.report(a).writeText(s) } catch (e: IOException) { Journal.warn("report", e); return }
        val u = Uri.parse("content://${a.packageName}.report/SleepSpot-report.txt")
        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, u)
            .putExtra(Intent.EXTRA_SUBJECT, "SleepSpot " + Updater.installed(a).versionName).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        i.clipData = ClipData.newRawUri("", u)
        open(a, Intent.createChooser(i, null))
    }

    fun open(a: Context, i: Intent) { try { a.startActivity(i) } catch (e: ActivityNotFoundException) { toast(a, tr("report.no_app")) } }
    fun toast(a: Context, s: String) = Toast.makeText(a, s, Toast.LENGTH_LONG).show()

    /** For whoever looks for the fault, so always in English. */
    fun facts(a: Context): String {
        val me = Updater.installed(a)
        val am = a.service<AudioManager>()
        fun volume(stream: Int) = "${am.getStreamVolume(stream)}/${am.getStreamMaxVolume(stream)}"
        val spotify = try { a.packageManager.getPackageInfo(Spotify.PACKAGE, 0).versionName } catch (e: PackageManager.NameNotFoundException) { "not installed" }
        val at = Alarms.next(a)
        return listOfNotNull(
            "SleepSpot ${me.versionName} (${me.longVersionCode}), ${Journal.time(System.currentTimeMillis())}",
            "Phone: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}, ${Build.DISPLAY}",
            "Spotify: $spotify, state ${Spotify.state(a)}",
            "Allowed: notifications ${Permissions.notifications(a)}, over other apps ${Settings.canDrawOverlays(a)}, battery ${a.service<PowerManager>().isIgnoringBatteryOptimizations(a.packageName)}",
            if (Xiaomi.phone()) "Xiaomi: autostart ${Xiaomi.allows(a, Xiaomi.AUTOSTART)}, on lock screen ${Xiaomi.allows(a, Xiaomi.ON_LOCK)}, pop-ups ${Xiaomi.allows(a, Xiaomi.POP_UP)}" else null,
            "Secure lock: ${Preload.secure(a)}, network: ${Net.kind(a)}",
            "Volume: music ${volume(AudioManager.STREAM_MUSIC)}, alarm ${volume(AudioManager.STREAM_ALARM)}",
            "Playlists: ${Playlists.enabled(a).size} on of ${Playlists.all(a).size}",
            "Alarm: ${if (at == 0L) "none" else Journal.time(at)}",
        ).joinToString("\n") + "\n\n--- settings\n" + Journal.settings(a) + "\n--- journal\n" + Journal.read(LINES)
    }
}
