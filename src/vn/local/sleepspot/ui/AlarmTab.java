package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.content.*;
import android.net.Uri;
import android.widget.*;
import vn.local.sleepspot.R;
import vn.local.sleepspot.alarm.Backup;
import vn.local.sleepspot.core.SleepPlan;
import vn.local.sleepspot.data.Prefs;
import vn.local.sleepspot.spotify.*;
import vn.local.sleepspot.ui.widget.*;

/** The second tab: which music wakes you, and what happens while the alarm rings. */
final class AlarmTab {
    static void draw(Screen a) {
        a.title(tr("app.tab_alarm"));
        TextView total = text(a, "", 14, DIM, BOLD);
        a.page.addView(total, wide(a, 6));
        Runnable count = () -> {
            int n = Playlists.enabled(a).size();
            total.setText(n == 0 ? tr("alarm.playlists_none")
                    : tr("alarm.playlists_on", n));
        };
        count.run();
        PlaylistList.draw(a, count);

        a.head(tr("alarm.group_ringing"));
        boolean raise = Prefs.RAISE.get(a);
        int vol = Prefs.VOLUME.get(a);
        a.fold("volume", tr("app.volume"), raise ? tr("alarm.volume_now", vol) : tr("alarm.volume_phone"), c -> {
            a.toggle(c, R.drawable.ic_volume, tr("alarm.volume_switch"), tr("alarm.volume_switch_note"), raise, on -> Prefs.RAISE.set(a, on));
            if (raise) volume(a, c, vol);
            else Tiles.tip(a, c, tr("alarm.volume_muted"), a.bad());
        });
        int fallback = Prefs.FALLBACK.get(a);
        a.fold("fallback", tr("alarm.backup"), tr("alarm.backup_now", fallback), c -> {
            a.ruler(c, tr("alarm.backup"), 10, 120, 5, fallback, n -> tr("alarm.seconds", n), n -> Prefs.FALLBACK.set(a, n));
            Tiles.quick(a, c, fallback, n -> tr("alarm.seconds_short", n), n -> Prefs.FALLBACK.set(a, n), 15, 30, 60, 90);
            backup(a, c);
        });
        int stop = Prefs.STOP.get(a), snooze = Prefs.SNOOZE.get(a);
        String[] ways = StopView.names(), about = StopView.notes();
        a.fold("stop", tr("alarm.stop"), ways[stop], c -> {
            Tiles.options(a, c, R.drawable.ic_touch, tr("alarm.stop"), ways.length, stop, i -> Tiles.tile(a, ways[i], BG, TEXT, i == stop, Tiles.high(a, new StopSample(a, i), 76), () -> { Prefs.STOP.set(a, i); a.render(); }));
            Tiles.tip(a, c, about[stop], DIM);
            c.addView(a.small(tr("look.try_it"), v -> RingScreen.preview(a)), wide(a, 12));
        });
        a.fold("snooze", tr("alarm.snooze"), snooze(snooze), c -> {
            a.ruler(c, tr("alarm.snooze"), 0, 30, 1, snooze, AlarmTab::snooze, n -> Prefs.SNOOZE.set(a, n));
            Tiles.quick(a, c, snooze, n -> n == 0 ? tr("alarm.snooze_none") : SleepPlan.span(n), n -> Prefs.SNOOZE.set(a, n), 0, 5, 10, 15);
        });

        boolean secure = Preload.secure(a), wifi = Prefs.WIFI.get(a), early = Prefs.PRELOAD.get(a), alone = Net.alone(a);
        String ready = !secure ? (alone ? tr("alarm.ready_wifi") : tr("alarm.ready_no_wifi"))
                : alone && early ? tr("alarm.ready_both") : alone ? tr("alarm.ready_wifi")
                : early ? tr("alarm.ready_playlist") : tr("alarm.ready_none");
        a.fold("connect", tr("alarm.ready"), ready, c -> {
            a.toggle(c, R.drawable.ic_wifi, tr("alarm.wifi"), tr("alarm.wifi_note"), wifi, on -> Prefs.WIFI.set(a, on));
            Tiles.tip(a, c, wifi && !alone ? tr("alarm.wifi_asks") : tr("alarm.mobile_data"), wifi && !alone ? a.bad() : DIM);
            if (!secure) return;             // a locked phone cannot switch playlists, see Preload
            a.toggle(c, R.drawable.ic_music, tr("alarm.preload"), tr("alarm.preload_note"), early, on -> Prefs.PRELOAD.set(a, on));
            Tiles.tip(a, c, early ? tr("alarm.preload_on")
                    : tr("alarm.preload_off"), DIM);
        });
        a.page.addView(pill(a, R.drawable.ic_alarm, tr("alarm.test"), GOLD, ON,
                v -> AlarmSheets.confirm(a, System.currentTimeMillis() + 15_000, 0)), wide(a, 20));
    }

    static final int PICK = 8;
    private static boolean copying;

    /** The phone's own alarm or a song from the phone, and a button to hear the chosen one. */
    private static void backup(Screen a, LinearLayout c) {
        boolean own = Backup.own(a), there = Backup.there(a);
        c.addView(text(a, tr("alarm.backup_what"), 14, DIM, BOLD), wide(a, 18));
        Tiles.line(a, c, tr("alarm.backup_phone"), "", !own, () -> choose(a, false));
        Tiles.line(a, c, there ? Prefs.BACKUP_NAME.get(a) : tr("alarm.backup_song"), copying ? tr("alarm.backup_copying") : there ? tr("alarm.backup_song") : tr("alarm.backup_song_how"), own,
                () -> { if (there) choose(a, true); else pick(a); });
        LinearLayout r = box(a, false);
        r.addView(a.small(Backup.previewing() ? "■  " + tr("alarm.backup_quiet") : "▶  " + tr("alarm.backup_hear"), v -> {
            if (Backup.previewing()) Backup.quiet(); else Backup.preview(a, () -> { if (!a.isDestroyed()) a.render(); });
            a.render();
        }), new LinearLayout.LayoutParams(0, -2, 1));
        if (there) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            p.leftMargin = dp(a, 8);
            r.addView(a.small(tr("alarm.backup_other"), v -> pick(a)), p);
        }
        c.addView(r, wide(a, 12));
        Tiles.tip(a, c, tr("alarm.backup_note"), DIM);
    }
    private static void choose(Screen a, boolean own) { Backup.quiet(); Prefs.BACKUP_OWN.set(a, own); a.render(); }
    private static void pick(Screen a) {
        Backup.quiet();
        a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*"), PICK);
    }
    static void picked(Screen a, Uri from) {
        if (copying) return;
        copying = true;
        Context app = a.getApplicationContext();
        new Thread(() -> {
            String error = Backup.add(app, from);
            a.runOnUiThread(() -> {
                copying = false;
                if (error != null) Toast.makeText(app, error, Toast.LENGTH_LONG).show();
                if (!a.isDestroyed()) a.render();
            });
        }).start();
    }

    private static void volume(Screen a, LinearLayout c, int vol) {
        LinearLayout.LayoutParams p = wide(a, 10);
        p.height = dp(a, 76 + VolumeBars.HEAD);
        c.addView(new VolumeBars(a, vol, v -> Prefs.VOLUME.set(a, v), a::render), p);
    }

    private static String snooze(int n) { return n == 0 ? tr("alarm.snooze_off") : tr("alarm.snooze_now", n); }
}
