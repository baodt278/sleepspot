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
import vn.local.sleepspot.spotify.Preload;
import vn.local.sleepspot.ui.widget.*;

/** The sheets for choosing a time and setting the alarm. */
final class AlarmSheets {
    private AlarmSheets() {}

    /** Any alarm time at all, starting the wheels from the given moment. */
    static void pick(Screen a, long from) {
        Calendar k = Calendar.getInstance();
        k.setTimeInMillis(from);
        wheels(a, tr("Báo thức lúc mấy giờ?", "What time should it ring?"), k.get(Calendar.HOUR_OF_DAY), k.get(Calendar.MINUTE), null,
                (hour, min) -> confirm(a, SleepPlan.next(hour, min, System.currentTimeMillis())));
    }

    interface Time { void got(int hour, int min); }

    /** Scroll wheels for hour and minute, in the theme's colours. */
    static void wheels(Screen a, String title, int h0, int m0, Runnable now, Time done) {
        LinearLayout c = box(a, true);
        Dialog d = a.sheet(c);
        c.addView(Screen.center(text(a, title, 18, TEXT, BOLD)), wide(a, 0));
        LinearLayout wheels = box(a, false);
        wheels.setGravity(Gravity.CENTER);
        // Start a few teeth away and roll into place, so it reads as a gear straight away.
        GearWheel hour = new GearWheel(a, 24, h0 - 3, 0.82f, tr("Giờ", "Hour")), min = new GearWheel(a, 60, m0 - 6, 1.08f, tr("Phút", "Minute"));
        wheels.addView(hour, new LinearLayout.LayoutParams(dp(a, 118), dp(a, 220)));
        TextView colon = Screen.center(text(a, ":", 34, GOLD, BOLD));
        wheels.addView(colon, new LinearLayout.LayoutParams(dp(a, 30), -2));
        wheels.addView(min, new LinearLayout.LayoutParams(dp(a, 118), dp(a, 220)));
        d.setOnShowListener(x -> { hour.spinTo(h0, 650); min.spinTo(m0, 900); });
        c.addView(wheels, wide(a, 12));
        if (now != null) c.addView(pill(a, tr("Ngủ ngay bây giờ", "Sleep right now"), BG, TEXT, v -> { d.dismiss(); now.run(); }), wide(a, 12));
        a.buttons(c, d, tr("Chọn", "Choose"), true, () -> done.got(hour.value(), min.value()));
        d.show();
    }

    /** The last step before an alarm is set: its time, with small corrections. */
    static void confirm(Screen a, long first) {
        long[] at = {first};
        LinearLayout c = box(a, true);
        Dialog d = a.sheet(c);
        LinearLayout hero = box(a, true);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setBackground(Ui.card(a, Prefs.PATTERN.get(a), a.cardColors()));
        hero.setPadding(dp(a, 20), dp(a, 22), dp(a, 20), dp(a, 22));
        LinearLayout.LayoutParams wrap = new LinearLayout.LayoutParams(-2, -2);
        hero.addView(icon(a, R.drawable.ic_alarm, WHITE, 28));
        TextView big = text(a, "", 64, WHITE, LIGHT), after = text(a, "", 15, 0xE0FFFFFF, BOLD);
        hero.addView(big, wrap);
        hero.addView(after, new LinearLayout.LayoutParams(wrap));
        Runnable show = () -> { big.setText(SleepPlan.clock(at[0])); after.setText(tr("Reo sau ", "Rings in ") + SleepPlan.left(at[0], System.currentTimeMillis())); };
        show.run();
        hero.setOnClickListener(v -> { d.dismiss(); pick(a, at[0]); });
        c.addView(hero, wide(a, 0));
        LinearLayout edit = box(a, false);
        edit.addView(nudge(a, tr("−5 phút", "−5 min"), at, -5, show), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams mid = new LinearLayout.LayoutParams(0, -2, 1);
        mid.leftMargin = mid.rightMargin = dp(a, 8);
        edit.addView(a.small(tr("Đổi giờ", "Change"), v -> { d.dismiss(); pick(a, at[0]); }), mid);
        edit.addView(nudge(a, tr("+5 phút", "+5 min"), at, 5, show), new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(edit, wide(a, 12));
        LinearLayout song = box(a, false);
        song.setGravity(Gravity.CENTER);
        song.addView(icon(a, R.drawable.ic_music, GOLD, 20));
        TextView t = text(a, tr("Một bài ngẫu nhiên từ Spotify", "A random song from Spotify"), 15, DIM, BOLD);
        t.setPadding(dp(a, 8), 0, 0, 0);
        song.addView(t, wrap);
        c.addView(song, wide(a, 18));
        a.buttons(c, d, tr("Đặt báo thức", "Set alarm"), true, () -> { Alarms.set(a, at[0]); a.go(Screen.SLEEP); Preload.start(a); a.render(); });
        d.show();
    }

    /** Moves the time, never to less than a minute from now. */
    private static TextView nudge(Screen a, String s, long[] at, int min, Runnable show) {
        return a.small(s, v -> {
            long t = at[0] + min * SleepPlan.MIN;
            if (t < System.currentTimeMillis() + SleepPlan.MIN) return;
            at[0] = t;
            Clicks.tick(a, 1);
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            show.run();
        });
    }
}
