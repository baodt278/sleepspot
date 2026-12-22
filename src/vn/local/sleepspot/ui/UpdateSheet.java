package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.app.Dialog;
import android.content.Context;
import android.os.SystemClock;
import android.util.Log;
import android.widget.*;
import vn.local.sleepspot.R;
import vn.local.sleepspot.core.*;
import vn.local.sleepspot.data.*;
import vn.local.sleepspot.update.Updater;

/** Asks for updates while the app is open and offers the one that was found. */
final class UpdateSheet {
    private static final long PAUSE = 60_000;        // between two looks when the app is opened again and again
    private static final int NONE = 0, LATEST = 1, READY = 2, FAILED = 3;

    private static boolean busy;
    private static int result;                  // of the last look
    private static String found;                // a newer version that exists, downloaded or not
    private static long looked = -PAUSE;
    private static String offered;              // the sheet opens by itself once for a version; the card stays

    private UpdateSheet() {}

    static boolean ready() { return result == READY; }
    /** What is known, in one line. */
    static String state() {
        if (busy) return found == null ? tr("app.checking") : tr("update.loading", found);
        return result == READY ? tr("update.ready", found) : result == LATEST ? tr("update.up_to_date") : result == NONE ? tr("update.not_checked")
                : found == null ? tr("update.failed") : tr("update.not_loaded", found);
    }

    /** The card on top of the page, there for as long as a newer version is not installed. */
    static void banner(Screen a) {
        if (found == null) return;
        LinearLayout r = box(a, false);
        r.setBackground(round(a, 20, GOLD));
        r.setPadding(dp(a, 14), dp(a, 12), dp(a, 16), dp(a, 12));
        r.addView(Tiles.badge(a, R.drawable.ic_download, ON, GOLD));
        LinearLayout t = box(a, true);
        t.addView(text(a, tr("update.new_version", found), 16, ON, BOLD));
        t.addView(text(a, busy ? tr("update.card_loading") : ready() ? tr("update.card_install") : tr("update.card_retry"), 13, ON, BOLD));
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        r.setOnClickListener(v -> { if (ready()) offer(a, true); else check(a, true); });
        LinearLayout.LayoutParams p = wide(a, 0);
        p.bottomMargin = dp(a, 18);
        a.page.addView(vn.local.sleepspot.ui.widget.Press.on(r), p);
    }

    /** Called whenever the app comes to the front. */
    static void onOpen(Screen a) {
        if (!Prefs.AUTO_UPDATE.get(a) || Ringing.on) return;
        long at = Prefs.AT.get(a), now = System.currentTimeMillis();
        if (at > now && at - now < 10 * 60_000L) return;        // not right before the alarm
        boolean before = found != null;
        if (Updater.ready(a) != null) { found = Prefs.UPDATE_NAME.get(a); result = READY; }
        else if (result == READY) { found = null; result = NONE; }
        if (before != (found != null)) a.render();
        if (ready()) offer(a, false);
        if (SystemClock.elapsedRealtime() - looked > PAUSE) check(a, false);
    }

    static void check(Screen a, boolean asked) {
        if (busy) return;
        busy = true;
        looked = SystemClock.elapsedRealtime();
        if (asked) a.render();
        Context app = a.getApplicationContext();
        new Thread(() -> {
            int m;
            try { m = Updater.fetch(app, version -> a.runOnUiThread(() -> { found = version; redraw(a); })) ? READY : LATEST; }
            catch (Exception e) { Log.w(Parts.TAG, "update", e); m = Updater.ready(app) != null ? READY : FAILED; }     // offline, but it was downloaded before
            int done = m;
            a.runOnUiThread(() -> {
                busy = false;
                result = done;
                if (done == READY) found = Prefs.UPDATE_NAME.get(app); else if (done == LATEST) found = null;
                if (a.isDestroyed()) return;
                if (found != null || a.tab == Screen.SETTINGS) redraw(a);
                if (ready() && a.hasWindowFocus()) offer(a, asked);
            });
        }).start();
    }
    /** Not while something is being typed: that would close the keyboard. */
    private static void redraw(Screen a) { if (!a.isDestroyed() && !(a.getCurrentFocus() instanceof EditText)) a.render(); }

    static void offer(Screen a, boolean asked) {
        String version = Prefs.UPDATE_NAME.get(a);
        if (!asked && version.equals(offered)) return;
        offered = version;
        Updater.quiet(a);
        LinearLayout c = box(a, true);
        Dialog d = a.sheet(c);
        Tiles.header(a, c, R.drawable.ic_download, tr("update.new_version", version), tr("update.new_version_note"));
        ScrollView s = new ScrollView(a);
        s.setBackground(round(a, 14, BG));
        s.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
        s.setClipToPadding(false);
        s.addView(text(a, Release.notes(Prefs.UPDATE_NOTES.get(a), Lang.id()), 14, TEXT, android.graphics.Typeface.DEFAULT));
        c.addView(s, new LinearLayout.LayoutParams(-1, dp(a, 200)));
        ((LinearLayout.LayoutParams) s.getLayoutParams()).topMargin = dp(a, 14);
        a.buttons(c, d, tr("update.install"), true, () -> Updater.install(a));
        d.show();
    }
}
