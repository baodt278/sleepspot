package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.content.*;
import android.net.Uri;
import android.provider.Settings;
import android.widget.*;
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
        // "Language" stays readable for someone who picked one they cannot read
        String title = tr("settings.language"), name = Languages.all(a).getOrDefault(Lang.id(), Lang.id());
        a.fold("language", title.equals("Language") ? title : title + " · Language", name, c ->
                LanguageList.fill(a, c, BG, CARD, id -> { Prefs.LANGUAGE.set(a, id); a.swap(); }));
        if (!missing) access(a);
        updates(a);
    }

    private static void fallAsleep(Screen a) {
        LinearLayout c = a.panel(tr("settings.fall_asleep"));
        int now = Prefs.FALL_ASLEEP.get(a);
        TextView example = Screen.center(text(a, asleepAt(now), 14, DIM, BOLD));
        LinearLayout.LayoutParams p = wide(a, 10);
        p.height = dp(a, 178);
        c.addView(new SleepArc(a, now, v -> { Prefs.FALL_ASLEEP.set(a, v); example.setText(asleepAt(v)); }, a::render), p);
        c.addView(example, wide(a, 2));
        LinearLayout quick = box(a, false);
        for (int m : new int[]{5, 10, 15, 30}) {
            TextView t = a.small(SleepPlan.span(m), v -> { Prefs.FALL_ASLEEP.set(a, m); a.render(); });
            if (m == now) { t.setBackground(round(a, 28, GOLD)); t.setTextColor(ON); }
            LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, -2, 1);
            if (quick.getChildCount() > 0) q.leftMargin = dp(a, 8);
            quick.addView(t, q);
        }
        c.addView(quick, wide(a, 14));
    }
    private static String asleepAt(int min) {
        long now = System.currentTimeMillis();
        return tr("settings.fall_asleep_example", SleepPlan.clock(now), SleepPlan.clock(now + min * SleepPlan.MIN));
    }

    private static void access(Screen a) {
        a.fold("permissions", tr("settings.permissions"), missing(a) ? tr("settings.permissions_missing") : tr("settings.permissions_ok"), missing(a), c -> permissions(a, c));
    }

    private static boolean notifications(Screen a) {
        String l = Settings.Secure.getString(a.getContentResolver(), "enabled_notification_listeners");
        return l != null && l.contains(a.getPackageName() + "/");
    }
    static boolean missing(Screen a) { return !notifications(a) || !Settings.canDrawOverlays(a); }

    private static void updates(Screen a) {
        LinearLayout c = a.panel(tr("settings.updates"));
        TextView state = text(a, UpdateSheet.state(a), 14, DIM, BOLD);
        c.addView(state, wide(a, 4));
        a.toggle(c, tr("settings.auto_update"), tr("settings.auto_update_note"),
                Prefs.AUTO_UPDATE.get(a), on -> { Prefs.AUTO_UPDATE.set(a, on); Updater.schedule(a); });
        c.addView(a.small(tr("settings.check_now"), v -> UpdateSheet.check(a, true)), wide(a, 12));
    }

    private static void permissions(Screen a, LinearLayout c) {
        Uri me = Uri.parse("package:" + a.getPackageName());
        row(a, c, tr("settings.notifications"), tr("settings.notifications_why"),
                notifications(a), new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        row(a, c, tr("settings.overlay"), tr("settings.overlay_why"),
                Settings.canDrawOverlays(a), new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, me));
        row(a, c, tr("settings.lock_screen"), tr("settings.lock_screen_why"),
                null, new Intent("miui.intent.action.APP_PERM_EDITOR").putExtra("extra_pkgname", a.getPackageName()));
        row(a, c, tr("settings.autostart"), tr("settings.autostart_why"),
                null, new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, me));
    }

    private static void row(Screen a, LinearLayout parent, String name, String why, Boolean ok, Intent open) {
        LinearLayout r = box(a, false);
        r.setPadding(0, dp(a, 12), 0, dp(a, 12));
        r.addView(a.label(name, why, DIM), new LinearLayout.LayoutParams(0, -2, 1));
        TextView s = text(a, ok == null ? tr("settings.open") : ok ? tr("settings.granted") : tr("settings.grant"), 14, ok != null && ok ? a.good() : GOLD, BOLD);
        s.setPadding(dp(a, 12), 0, 0, 0);
        r.addView(s);
        r.setOnClickListener(v -> {
            try { a.startActivity(open); } catch (Exception e) {
                a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName())));
            }
        });
        parent.addView(r);
    }
}
