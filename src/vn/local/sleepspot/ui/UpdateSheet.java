package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.app.Dialog;
import android.content.Context;
import android.util.Log;
import android.widget.*;
import vn.local.sleepspot.core.*;
import vn.local.sleepspot.data.*;
import vn.local.sleepspot.update.Updater;

/** Asks for updates while the app is open and offers the one that was found. */
final class UpdateSheet {
    private static final long EVERY = 6 * 3600_000L;
    private static boolean busy;
    private static int result;          // of the last check: 0 none yet, 1 up to date, 2 update ready, 3 failed
    private static String offered;      // do not ask twice about one version while the app stays open

    private UpdateSheet() {}

    /** One line for the Settings tab. */
    static String state(Context c) {
        return tr("Phiên bản ", "Version ") + Updater.installed(c).versionName + (busy ? tr(" · Đang kiểm tra…", " · Checking…") : result == 0 ? "" : " · " + (result == 1 ? tr("Đây là bản mới nhất", "Up to date")
                : result == 2 ? tr("Có bản mới", "Update ready") : tr("Không kiểm tra được, thử lại sau", "Could not check, try again later")));
    }

    /** Called whenever the app comes to the front. */
    static void onOpen(Screen a) {
        if (!Prefs.AUTO_UPDATE.get(a) || Ringing.on) return;
        long at = Prefs.AT.get(a), now = System.currentTimeMillis();
        if (at > now && at - now < 10 * 60_000L) return;        // not right before the alarm
        if (Updater.ready(a) != null) offer(a, false);
        else if (Math.abs(now - Prefs.UPDATE_AT.get(a)) > EVERY) check(a, false);
    }

    static void check(Screen a, boolean asked) {
        if (busy) return;
        busy = true;
        if (asked) a.render();
        Context app = a.getApplicationContext();
        new Thread(() -> {
            int m;
            try { m = Updater.fetch(app) ? 2 : 1; }
            catch (Exception e) { Log.w(Parts.TAG, "update", e); m = 3; }
            int done = m;
            a.runOnUiThread(() -> {
                busy = false;
                result = done;
                if (a.isDestroyed()) return;
                if (a.tab == Screen.SETTINGS) a.render();
                if (a.hasWindowFocus() && Updater.ready(app) != null) offer(a, asked);
            });
        }).start();
    }

    private static void offer(Screen a, boolean asked) {
        String version = Prefs.UPDATE_NAME.get(a);
        if (!asked && version.equals(offered)) return;
        offered = version;
        Updater.quiet(a);
        LinearLayout c = box(a, true);
        Dialog d = a.sheet(c);
        c.addView(text(a, tr("Có bản mới ", "New version ") + version, 20, TEXT, BOLD));
        c.addView(text(a, tr("Đã tải xong. Cài đè lên, giữ nguyên cài đặt của bạn.", "Downloaded. It installs over this one and keeps your settings."), 14, DIM, BOLD), wide(a, 6));
        ScrollView s = new ScrollView(a);
        s.addView(text(a, Release.notes(Prefs.UPDATE_NOTES.get(a), Lang.EN), 14, TEXT, android.graphics.Typeface.DEFAULT));
        c.addView(s, new LinearLayout.LayoutParams(-1, dp(a, 200)));
        ((LinearLayout.LayoutParams) s.getLayoutParams()).topMargin = dp(a, 14);
        a.buttons(c, d, tr("Cài bản mới", "Install"), true, () -> Updater.install(a));
        d.show();
    }
}
