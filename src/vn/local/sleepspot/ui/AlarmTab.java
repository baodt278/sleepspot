package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.widget.*;
import vn.local.sleepspot.R;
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
            Tiles.tip(a, c, tr("alarm.backup_note"), DIM);
        });
        int stop = Prefs.STOP.get(a), snooze = Prefs.SNOOZE.get(a);
        String[] ways = StopView.names(), about = StopView.notes();
        a.fold("stop", tr("alarm.stop"), ways[stop], c -> {
            Tiles.grid(a, c, ways.length, i -> Tiles.tile(a, ways[i], BG, TEXT, i == stop, Tiles.high(a, new StopSample(a, i), 76), () -> { Prefs.STOP.set(a, i); a.render(); }));
            Tiles.tip(a, c, ways[stop] + ": " + about[stop], DIM);
            c.addView(a.small(tr("look.try_it"), v -> RingScreen.preview(a)), wide(a, 12));
        });
        a.fold("snooze", tr("alarm.snooze"), snooze(snooze), c -> {
            a.ruler(c, tr("alarm.snooze"), 0, 30, 1, snooze, AlarmTab::snooze, n -> Prefs.SNOOZE.set(a, n));
            Tiles.quick(a, c, snooze, n -> n == 0 ? tr("alarm.snooze_none") : SleepPlan.span(n), n -> Prefs.SNOOZE.set(a, n), 0, 5, 10, 15);
        });

        boolean secure = Preload.secure(a), wifi = Prefs.WIFI.get(a), early = Prefs.PRELOAD.get(a);
        String ready = !secure ? (wifi ? tr("alarm.ready_wifi") : tr("alarm.ready_no_wifi"))
                : wifi && early ? tr("alarm.ready_both") : wifi ? tr("alarm.ready_wifi")
                : early ? tr("alarm.ready_playlist") : tr("alarm.ready_none");
        a.fold("connect", tr("alarm.ready"), ready, c -> {
            a.toggle(c, R.drawable.ic_wifi, tr("alarm.wifi"), tr("alarm.wifi_note"), wifi, on -> Prefs.WIFI.set(a, on));
            Tiles.tip(a, c, tr("alarm.mobile_data"), DIM);
            if (!secure) return;             // a locked phone cannot switch playlists, see Preload
            a.toggle(c, R.drawable.ic_music, tr("alarm.preload"), tr("alarm.preload_note"), early, on -> Prefs.PRELOAD.set(a, on));
            Tiles.tip(a, c, early ? tr("alarm.preload_on")
                    : tr("alarm.preload_off"), DIM);
        });
        a.page.addView(pill(a, R.drawable.ic_alarm, tr("alarm.test"), GOLD, ON,
                v -> AlarmSheets.confirm(a, System.currentTimeMillis() + 15_000, 0)), wide(a, 20));
    }

    private static void volume(Screen a, LinearLayout c, int vol) {
        LinearLayout r = box(a, false);
        TextView n = text(a, vol + "%", 34, GOLD, LIGHT), word = text(a, VolumeBars.word(vol), 15, DIM, BOLD);
        r.addView(n, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(word);
        c.addView(r, wide(a, 14));
        LinearLayout.LayoutParams p = wide(a, 8);
        p.height = dp(a, 76);
        c.addView(new VolumeBars(a, vol, v -> { Prefs.VOLUME.set(a, v); n.setText(v + "%"); word.setText(VolumeBars.word(v)); }, a::render), p);
    }

    private static String snooze(int n) { return n == 0 ? tr("alarm.snooze_off") : tr("alarm.snooze_now", n); }
}
