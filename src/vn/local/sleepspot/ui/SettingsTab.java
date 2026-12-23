package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.content.*;
import android.net.Uri;
import android.os.PowerManager;
import android.provider.Settings;
import android.widget.*;
import vn.local.sleepspot.R;
import vn.local.sleepspot.core.*;
import vn.local.sleepspot.data.*;
import vn.local.sleepspot.ui.widget.SleepArc;
import vn.local.sleepspot.update.Updater;

/** The last tab: sleep, language, permissions and updates. */
final class SettingsTab {

    static void draw(Screen a) {
        a.title(tr("app.tab_settings"));

        boolean missing = missing(a);
        if (missing) access(a);              // nothing works without these, so they come first
        fallAsleep(a);
        LanguageList.row(a);
        if (!missing) access(a);
        updates(a);
        report(a);
    }

    private static void fallAsleep(Screen a) {
        LinearLayout c = a.panel(R.drawable.ic_moon, tr("settings.fall_asleep"));
        int now = Prefs.FALL_ASLEEP.get(a);
        TextView example = Screen.center(text(a, asleepAt(now), 14, DIM, BOLD));
        LinearLayout.LayoutParams p = wide(a, 10);
        p.height = dp(a, 178);
        c.addView(new SleepArc(a, now, v -> { Prefs.FALL_ASLEEP.set(a, v); example.setText(asleepAt(v)); }, a::render), p);
        c.addView(example, wide(a, 2));
        Tiles.quick(a, c, now, SleepPlan::span, n -> Prefs.FALL_ASLEEP.set(a, n), 5, 10, 15, 30);
    }
    private static String asleepAt(int min) {
        long now = System.currentTimeMillis();
        return tr("settings.fall_asleep_example", SleepPlan.clock(now), SleepPlan.clock(now + min * SleepPlan.MIN));
    }

    private static void access(Screen a) {
        a.fold("permissions", tr("settings.permissions"), missing(a) ? tr("settings.permissions_missing") : tr("settings.permissions_ok"), missing(a), c -> permissions(a, c));
    }

    static boolean notifications(Screen a) {
        String l = Settings.Secure.getString(a.getContentResolver(), "enabled_notification_listeners");
        return l != null && l.contains(a.getPackageName() + "/");
    }
    static boolean missing(Screen a) { return !notifications(a) || !Settings.canDrawOverlays(a); }

    private static void updates(Screen a) {
        LinearLayout c = a.panel(R.drawable.ic_download, tr("settings.updates")), r = box(a, false);
        r.addView(Tiles.badge(a, R.drawable.ic_moon, GOLD, ON));
        r.addView(a.label("SleepSpot " + Updater.installed(a).versionName, UpdateSheet.state(), UpdateSheet.ready() ? GOLD : DIM), new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(r, wide(a, 12));
        a.toggle(c, R.drawable.ic_wifi, tr("settings.auto_update"), tr("settings.auto_update_note"),
                Prefs.AUTO_UPDATE.get(a), on -> { Prefs.AUTO_UPDATE.set(a, on); Updater.schedule(a); });
        if (UpdateSheet.ready()) c.addView(pill(a, tr("update.install"), GOLD, ON, v -> UpdateSheet.offer(a, true)), wide(a, 14));
        else c.addView(a.small(tr("settings.check_now"), v -> UpdateSheet.check(a, true)), wide(a, 14));
    }

    private static void report(Screen a) {
        LinearLayout c = a.panel(R.drawable.ic_bug, tr("report.title"));
        Tiles.tip(a, c, tr("report.about"), DIM);
        c.addView(a.small(tr("report.open"), v -> ReportSheet.show(a)), wide(a, 12));
    }

    private static void permissions(Screen a, LinearLayout c) {
        Uri me = Uri.parse("package:" + a.getPackageName());
        row(a, c, R.drawable.ic_bell, tr("settings.notifications"), tr("settings.notifications_why"),
                notifications(a), new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        row(a, c, R.drawable.ic_layers, tr("settings.overlay"), tr("settings.overlay_why"),
                Settings.canDrawOverlays(a), new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, me));
        row(a, c, R.drawable.ic_lock, tr("settings.lock_screen"), tr("settings.lock_screen_why"),
                yes(a, Xiaomi.ON_LOCK, Xiaomi.POP_UP), new Intent("miui.intent.action.APP_PERM_EDITOR").putExtra("extra_pkgname", a.getPackageName()));
        if (Xiaomi.is()) row(a, c, R.drawable.ic_alarm, tr("settings.autostart"), tr("settings.autostart_why"), yes(a, Xiaomi.AUTOSTART), autostart(a));
        row(a, c, R.drawable.ic_battery, tr("settings.battery"), tr("settings.battery_why"),
                a.getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(a.getPackageName()) ? true : null, details(a));
    }
    /** Only a clear yes counts; whatever else such a phone says, the row stays a way to look. */
    private static Boolean yes(Screen a, int... what) {
        for (int w : what) if (!Boolean.TRUE.equals(Xiaomi.allows(a, w))) return null;
        return true;
    }
    /** Xiaomi's list of apps that may start by themselves. HyperOS no longer has the switch on the app's own page. */
    static Intent[] autostart(Screen a) {
        return new Intent[]{new Intent().setClassName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
                new Intent("miui.intent.action.OP_AUTO_START")};
    }
    /** The first page this phone has, or else the app's own. */
    static void open(Screen a, Intent... pages) {
        for (Intent i : pages) try { a.startActivity(i); return; } catch (ActivityNotFoundException | SecurityException e) { Journal.warn("settings page", e); }
        a.startActivity(details(a));
    }
    static Intent details(Screen a) { return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName())); }

    private static void row(Screen a, LinearLayout parent, int icon, String name, String why, Boolean ok, Intent... open) {
        LinearLayout r = box(a, false);
        r.setPadding(0, dp(a, 9), 0, dp(a, 9));
        boolean done = ok != null && ok;
        r.addView(Tiles.badge(a, icon, BG, done ? a.good() : GOLD));
        r.addView(Tiles.wrap(a.label(name, why, DIM)), new LinearLayout.LayoutParams(0, -2, 1));
        TextView s = text(a, ok == null ? tr("settings.open") : ok ? "✓ " + tr("settings.granted") : tr("settings.grant"), 13, done ? a.good() : ok == null ? TEXT : ON, BOLD);
        if (!done) {                         // looks like a button only while there is something to do
            s.setBackground(round(a, 18, ok == null ? BG : GOLD));
            s.setPadding(dp(a, 14), dp(a, 8), dp(a, 14), dp(a, 8));
        }
        r.addView(s);
        r.setOnClickListener(v -> open(a, open));
        parent.addView(r);
    }
}
