package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.app.Dialog;
import android.view.*;
import android.widget.*;
import java.util.Calendar;
import vn.local.sleepspot.R;
import vn.local.sleepspot.alarm.Alarms;
import vn.local.sleepspot.core.SleepPlan;
import vn.local.sleepspot.data.Prefs;
import vn.local.sleepspot.spotify.*;
import vn.local.sleepspot.ui.widget.*;

/** The sheets for choosing a time and setting the alarm. */
final class AlarmSheets {
    private AlarmSheets() {}

    /** Any alarm time at all, starting from the given moment. bed is when sleep starts, 0 = now. */
    static void pick(Screen a, long from, long bed) {
        Calendar k = Calendar.getInstance();
        k.setTimeInMillis(from);
        time(a, tr("confirm.ask_time"), k.get(Calendar.HOUR_OF_DAY), k.get(Calendar.MINUTE), null,
                (hour, min) -> confirm(a, SleepPlan.next(hour, min, System.currentTimeMillis()), bed));
    }

    interface Time { void got(int hour, int min); }

    /** Asks for an hour and a minute, in the way the user picked in the Look tab. */
    static void time(Screen a, String title, int hour, int min, Runnable now, Time done) {
        LinearLayout c = box(a, true);
        Dialog d = a.sheet(c);
        Tiles.header(a, c, R.drawable.ic_clock, title, "");
        TimeInput p = TimeInput.make(a, Prefs.PICKER.get(a), hour, min);
        d.setOnShowListener(x -> p.enter());
        c.addView(p, wide(a, 14));
        if (now != null) c.addView(pill(a, tr("confirm.sleep_right_now"), BG, TEXT, v -> { d.dismiss(); now.run(); }), wide(a, 14));
        a.buttons(c, d, tr("confirm.choose"), true, () -> done.got(p.hour(), p.minute()));
        d.show();
    }

    /** The last step before an alarm is set: when it rings, how much sleep that is, and what will be heard. bed 0 = now. */
    static void confirm(Screen a, long first, long bed) {
        long[] at = {first};
        LinearLayout c = box(a, true);
        Dialog d = a.sheet(c);

        LinearLayout hero = box(a, true);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setBackground(Ui.card(a, Ui.scene(a), a.cardColors(), Motion.MIDDLE));
        hero.setPadding(dp(a, 16), dp(a, 18), dp(a, 16), dp(a, 20));
        TextView day = text(a, "", 15, 0xE0FFFFFF, BOLD), big = text(a, "", 44, WHITE, BOLD), verdict = text(a, "", 17, WHITE, BOLD), after = text(a, "", 14, 0xE0FFFFFF, BOLD);
        LinearLayout.LayoutParams wrap = new LinearLayout.LayoutParams(-2, -2);
        hero.addView(day, wrap);
        CycleBar bar = new CycleBar(a);
        Runnable show = () -> {
            long now = System.currentTimeMillis();
            int asleep = SleepPlan.asleep(bed == 0 ? now : bed, Prefs.FALL_ASLEEP.get(a), at[0]);
            day.setText(SleepPlan.day(at[0], now));
            big.setText(SleepPlan.clock(at[0]));
            big.setContentDescription(tr("confirm.tap_to_change", SleepPlan.clock(at[0])));
            bar.grow(asleep);
            verdict.setText(SleepPlan.verdict(asleep));
            after.setText(tr("confirm.rings_in", SleepPlan.left(at[0], now)));
        };
        LinearLayout row = box(a, false);
        big.setGravity(Gravity.CENTER);
        big.setOnClickListener(v -> { d.dismiss(); pick(a, at[0], bed); });
        row.addView(nudge(a, "−5", tr("confirm.earlier"), at, -5, show), new LinearLayout.LayoutParams(dp(a, 52), dp(a, 52)));
        row.addView(big, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(nudge(a, "+5", tr("confirm.later"), at, 5, show), new LinearLayout.LayoutParams(dp(a, 52), dp(a, 52)));
        hero.addView(row, wide(a, 2));
        LinearLayout.LayoutParams bp = wide(a, 14);
        bp.height = dp(a, 8);
        hero.addView(bar, bp);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(wrap);
        vp.topMargin = dp(a, 14);
        hero.addView(verdict, vp);
        hero.addView(after, new LinearLayout.LayoutParams(wrap));
        show.run();
        c.addView(hero, wide(a, 0));

        int lists = Playlists.enabled(a).size();
        line(a, c, R.drawable.ic_music, lists == 0 ? tr("confirm.random_top50")
                : tr("confirm.random_song", lists), DIM);
        boolean raise = Prefs.RAISE.get(a), mute = !raise && a.getSystemService(android.media.AudioManager.class).getStreamVolume(android.media.AudioManager.STREAM_MUSIC) == 0;
        line(a, c, R.drawable.ic_volume, raise ? tr("confirm.volume", Prefs.VOLUME.get(a)) : mute ? tr("confirm.volume_zero") : tr("confirm.volume_phone"), mute ? a.bad() : DIM);
        if (Net.offline(a)) line(a, c, R.drawable.ic_wifi, Net.alone(a) ? tr("confirm.offline_wifi")
                : Prefs.WIFI.get(a) ? tr("confirm.offline_asks") : tr("confirm.offline"), Net.alone(a) ? DIM : a.bad());
        a.buttons(c, d, tr("confirm.set_alarm"), true, () -> { Alarms.set(a, at[0]); Preload.start(a); a.go(Screen.SLEEP); });
        d.show();
    }

    /** A small picture and what it says. */
    private static void line(Screen a, LinearLayout c, int icon, String s, int color) {
        LinearLayout r = box(a, false);
        r.addView(Tiles.badge(a, icon, BG, color == DIM ? GOLD : color));
        TextView t = text(a, s, 14, color == DIM ? TEXT : color, BOLD);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(r, wide(a, 10));
    }

    /** Moves the time, never to less than a minute from now. */
    private static TextView nudge(Screen a, String s, String name, long[] at, int min, Runnable show) {
        TextView t = pill(a, s, 0x33FFFFFF, WHITE, v -> {
            long to = at[0] + min * SleepPlan.MIN;
            if (to < System.currentTimeMillis() + SleepPlan.MIN) { Press.shake(v).start(); return; }
            at[0] = to;
            Clicks.tick(a, 1);
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            show.run();
        });
        t.setPadding(0, 0, 0, 0);
        t.setContentDescription(name);
        return t;
    }
}
