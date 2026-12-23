package vn.local.sleepspot.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import vn.local.sleepspot.R
import vn.local.sleepspot.core.Defaults
import vn.local.sleepspot.core.SleepPlan
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Journal
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.Xiaomi
import vn.local.sleepspot.data.service
import vn.local.sleepspot.ui.widget.Levels
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Pill
import vn.local.sleepspot.ui.widget.SleepArc
import vn.local.sleepspot.ui.widget.Small
import vn.local.sleepspot.ui.widget.Words
import vn.local.sleepspot.ui.widget.now
import vn.local.sleepspot.update.Updater

/** The last tab: sleep, language, permissions and updates. */
internal fun LazyListScope.settingsTab(shell: Shell) {
    shell.watch()
    val a = shell.a
    title(tr("app.tab_settings"))
    val missing = Permissions.missing(a)
    if (missing) access(a, true)             // nothing works without these, so they come first
    piece("fall") { FallAsleep() }
    piece("language") { LanguageRow() }
    if (!missing) access(a, false)
    piece("updates") { Updates() }
    piece("report") {
        Panel(R.drawable.ic_bug, tr("report.title")) {
            Tip(tr("report.about"))
            Small(tr("report.open"), Modifier.padding(top = 12.dp).fillMaxWidth()) { shell.report() }
        }
    }
}

@Composable
private fun FallAsleep() = Panel(R.drawable.ic_moon, tr("settings.fall_asleep")) {
    val shell = LocalShell.current
    val a = shell.a
    val t = LocalTheme.current
    val now = Prefs.FALL_ASLEEP.now()
    Levels(tr("settings.fall_asleep"), now, t, modifier = Modifier.padding(top = 10.dp).fillMaxWidth().height(178.dp), change = { Prefs.FALL_ASLEEP[a] = it }) { SleepArc(it, a, t, now) }
    Words(tr("settings.fall_asleep_example", SleepPlan.clock(shell.now), SleepPlan.clock(shell.now + now * SleepPlan.MIN)), 14, t.dim, Modifier.padding(top = 2.dp).fillMaxWidth(), TextAlign.Center)
    Usual(now, Defaults.numbers("quick.fall"), { SleepPlan.span(it.toLong()) }) { Prefs.FALL_ASLEEP[a] = it }
}

@Composable
private fun Updates() = Panel(R.drawable.ic_download, tr("settings.updates")) {
    val shell = LocalShell.current
    val a = shell.a
    val t = LocalTheme.current
    val ready = Updates.ready()
    Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Badge(R.drawable.ic_moon, t.accent, t.onAccent)
        Label("SleepSpot " + Updater.installed(a).versionName, Updates.state(), Modifier.weight(1f), if (ready) t.accent else t.dim)
    }
    Toggle(R.drawable.ic_wifi, tr("settings.auto_update"), tr("settings.auto_update_note"), Prefs.AUTO_UPDATE.now()) { Prefs.AUTO_UPDATE[a] = it; Updater.schedule(a) }
    if (ready) Pill(tr("update.install"), Modifier.padding(top = 14.dp).fillMaxWidth(), main = true) { Updates.offer(shell, true) }
    else Small(tr("settings.check_now"), Modifier.padding(top = 14.dp).fillMaxWidth()) { Updates.check(shell, true) }
}

private fun LazyListScope.access(a: Context, missing: Boolean) =
    fold("permissions", R.drawable.ic_lock, tr("settings.permissions"), { tr(if (missing) "settings.permissions_missing" else "settings.permissions_ok") }, missing) {
        LocalShell.current.watch()
        PermissionRow(R.drawable.ic_bell, "notifications", Permissions.notifications(a), Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        PermissionRow(R.drawable.ic_layers, "overlay", Settings.canDrawOverlays(a), Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Permissions.me(a)))
        PermissionRow(R.drawable.ic_lock, "lock_screen", Permissions.yes(a, Xiaomi.ON_LOCK, Xiaomi.POP_UP), Intent("miui.intent.action.APP_PERM_EDITOR").putExtra("extra_pkgname", a.packageName))
        if (Xiaomi.phone()) PermissionRow(R.drawable.ic_alarm, "autostart", Permissions.yes(a, Xiaomi.AUTOSTART), *Permissions.autostart())
        PermissionRow(R.drawable.ic_battery, "battery", if (a.service<PowerManager>().isIgnoringBatteryOptimizations(a.packageName)) true else null, Permissions.details(a))
    }

/** key: the texts settings.<key> and settings.<key>_why. ok: null when nobody can tell. */
@Composable
private fun PermissionRow(@DrawableRes icon: Int, key: String, ok: Boolean?, vararg pages: Intent) {
    val a = LocalShell.current.a
    val t = LocalTheme.current
    Row(Modifier.fillMaxWidth().clickable(null, null, role = Role.Button) { Permissions.open(a, *pages) }.padding(vertical = 9.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Badge(icon, fg = if (ok == true) t.good else t.accent)
        Label(tr("settings.$key"), tr("settings.${key}_why"), Modifier.weight(1f), lines = 2)
        // Looks like a button only while there is something to do
        val button = Modifier.clip(RoundedCornerShape(18.dp)).background(if (ok == null) t.bg else t.accent).padding(14.dp, 8.dp)
        when (ok) {
            null -> Words(tr("settings.open"), 13, t.text, button)
            true -> Words("✓ " + tr("settings.granted"), 13, t.good)
            false -> Words(tr("settings.grant"), 13, t.onAccent, button)
        }
    }
}

/** What the phone allows, and the pages to change it. */
internal object Permissions {
    fun notifications(c: Context): Boolean = Settings.Secure.getString(c.contentResolver, "enabled_notification_listeners")?.contains(c.packageName + "/") == true
    fun missing(c: Context): Boolean = !notifications(c) || !Settings.canDrawOverlays(c)

    /** Only a clear yes counts; whatever else such a phone says, the row stays a way to look. */
    fun yes(c: Context, vararg what: Int): Boolean? = if (what.all { Xiaomi.allows(c, it) == true }) true else null
    /** Xiaomi's list of apps that may start by themselves. HyperOS no longer has the switch on the app's own page. */
    fun autostart(): Array<Intent> = arrayOf(
        Intent().setClassName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        Intent("miui.intent.action.OP_AUTO_START"))
    /** The first page this phone has, or else the app's own. */
    fun open(c: Context, vararg pages: Intent) {
        for (i in pages) try { c.startActivity(i); return }
            catch (e: ActivityNotFoundException) { Journal.warn("settings page", e) }
            catch (e: SecurityException) { Journal.warn("settings page", e) }
        c.startActivity(details(c))
    }
    fun me(c: Context): Uri = Uri.parse("package:" + c.packageName)
    fun details(c: Context) = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, me(c))
}
