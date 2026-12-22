package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.view.*;
import android.widget.*;
import java.util.*;
import vn.local.sleepspot.R;
import vn.local.sleepspot.alarm.Alarms;
import vn.local.sleepspot.core.SleepPlan;
import vn.local.sleepspot.data.Prefs;
import vn.local.sleepspot.spotify.*;
import vn.local.sleepspot.ui.widget.*;

/** The first tab: the pending alarm, and times to wake up or go to bed. */
final class SleepTab {
    private final Screen a;
    boolean wakeMode;                 // false = "I go to bed at", true = "I want to wake at"
    private long bed;                 // chosen bedtime, 0 = now
    private int wakeHour, wakeMinute;

    SleepTab(Screen a) {
        this.a = a;
        wakeHour = Prefs.WAKE_HOUR.get(a); wakeMinute = Prefs.WAKE_MINUTE.get(a);
    }

    void draw() {
        long next = Alarms.next(a);
        if (next > System.currentTimeMillis()) active(next); else a.title(tr("Bạn định ngủ bao lâu?", "How long will you sleep?"));

        LinearLayout seg = box(a, false);
        seg.setBackground(round(a, 24, CARD));
        seg.setPadding(dp(a, 4), dp(a, 4), dp(a, 4), dp(a, 4));
        segment(seg, tr("Tôi đi ngủ lúc", "I go to bed at"), false);
        segment(seg, tr("Tôi muốn dậy lúc", "I want to wake at"), true);
        a.page.addView(seg, wide(a, 24));

        long now = System.currentTimeMillis(), wake = SleepPlan.next(wakeHour, wakeMinute, now);
        int fall = Prefs.FALL_ASLEEP.get(a), style = Prefs.CLOCK.get(a);
        LinearLayout clock = box(a, true);
        clock.setBackground(round(a, 24, CARD));
        clock.setPadding(dp(a, 20), dp(a, 18), dp(a, 20), dp(a, 18));
        TextView what = text(a, wakeMode ? tr("Giờ dậy", "Wake-up time") : tr("Giờ đi ngủ", "Bedtime"), 15, GOLD, BOLD);
        what.setGravity(Gravity.CENTER);
        clock.addView(what, wide(a, 0));
        ClockFace pick = new ClockFace(a, style, wakeMode ? wake : bed, TEXT, DIM, GOLD, BG);
        LinearLayout.LayoutParams cp = wide(a, 18);
        cp.height = dp(a, ClockFace.height(style));
        cp.bottomMargin = dp(a, 18);
        clock.addView(pick, cp);
        TextView hint = text(a, !wakeMode && bed == 0 ? tr("Bây giờ · chạm để đổi giờ", "Now · tap to change") : tr("Chạm để đổi giờ", "Tap to change"), 13, DIM, BOLD);
        hint.setGravity(Gravity.CENTER);
        clock.addView(hint, wide(a, 0));
        clock.setOnClickListener(v -> choose());
        Press.on(clock);
        a.page.addView(clock, wide(a, 16));

        if (wakeMode) a.page.addView(pill(a, tr("Đặt báo thức ", "Set alarm for ") + SleepPlan.clock(wake), GOLD, ON, v -> AlarmSheets.confirm(a, wake)), wide(a, 18));
        a.page.addView(text(a, (wakeMode ? tr("Nên lên giường lúc", "Go to bed at") : tr("Nên dậy lúc", "Wake up at")) + tr(" (đã tính " + fall + " phút để ngủ)", " (incl. " + fall + " min to fall asleep)"), 15, DIM, BOLD), wide(a, 28));

        List<SleepPlan.Choice> choices = wakeMode ? SleepPlan.bedtimes(wake, fall, now) : SleepPlan.wakeTimes(bed == 0 ? now : bed, fall);
        for (SleepPlan.Choice c : choices) card(c, wakeMode ? wake : c.at);
        if (choices.isEmpty()) a.page.addView(text(a, tr("Sát giờ dậy quá rồi, không còn đủ để ngủ 15 phút.", "Too close to wake-up time for even a 15-minute nap."), 16, TEXT, BOLD), wide(a, 12));
    }

    /** The card of the pending alarm. */
    private void active(long at) {
        LinearLayout c = box(a, true);
        c.setBackground(round(a, 24, CARD));
        c.setPadding(dp(a, 22), dp(a, 20), dp(a, 22), dp(a, 20));
        LinearLayout top = box(a, false);
        top.addView(icon(a, R.drawable.ic_alarm, GOLD, 22));
        TextView l = text(a, tr("Báo thức đang bật", "Alarm is on"), 14, GOLD, BOLD);
        l.setPadding(dp(a, 8), 0, 0, 0);
        top.addView(l);
        c.addView(top);
        LinearLayout row = box(a, false);
        LinearLayout left = box(a, true);
        left.addView(text(a, SleepPlan.clock(at), 52, TEXT, LIGHT));
        left.addView(text(a, tr("Còn ", "In ") + SleepPlan.left(at, System.currentTimeMillis()), 14, DIM, BOLD));
        row.addView(left, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(pill(a, tr("Hủy", "Cancel"), BG, TEXT, v -> { Alarms.cancel(a); Preload.stop(a); a.render(); }));
        c.addView(row);
        String from = Preload.note(a, at);
        if (!from.isEmpty()) {
            LinearLayout list = box(a, false);
            list.addView(icon(a, R.drawable.ic_music, DIM, 18));
            TextView t = text(a, from, 14, DIM, BOLD);
            t.setPadding(dp(a, 8), 0, 0, 0);
            list.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            c.addView(list, wide(a, 14));
        }
        if (Net.offline(a)) {
            c.addView(text(a, Prefs.WIFI.get(a) ? tr("Máy đang không có mạng. Wi‑Fi sẽ tự bật trước khi báo thức reo.", "No internet. Wi‑Fi will turn on by itself before the alarm.")
                    : tr("Máy đang không có mạng, báo thức sẽ dùng chuông mặc định.", "No internet, the default alarm sound will be used."), 14, Prefs.WIFI.get(a) ? DIM : a.bad(), BOLD), wide(a, 12));
            c.addView(a.small(tr("Bật Wi‑Fi hoặc dữ liệu di động", "Turn on Wi‑Fi or mobile data"), v -> Net.panel(a)), wide(a, 10));
        }
        a.page.addView(c, wide(a, 0));
    }

    private void segment(LinearLayout seg, String s, boolean mode) {
        boolean on = wakeMode == mode;
        TextView t = pill(a, s, on ? GOLD : CARD, on ? ON : DIM, v -> { wakeMode = mode; a.render(); });
        t.setTextSize(14);
        t.setPadding(dp(a, 4), dp(a, 11), dp(a, 4), dp(a, 11));
        seg.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    }

    /** One suggestion; a tap offers to set the alarm. */
    private void card(SleepPlan.Choice choice, long alarm) {
        LinearLayout c = box(a, false);
        c.setBackground(Ui.card(a, Prefs.PATTERN.get(a), a.cardColors()));
        c.setPadding(dp(a, 20), dp(a, 14), dp(a, 20), dp(a, 14));
        LinearLayout left = box(a, true);
        left.addView(text(a, SleepPlan.clock(choice.at), 34, WHITE, BOLD));
        left.addView(text(a, SleepPlan.length(choice.minutes), 14, 0xE0FFFFFF, BOLD));
        c.addView(left, new LinearLayout.LayoutParams(0, -2, 1));
        String label = choice.nap() ? tr("Nghỉ trưa", "Nap") : choice.recommended() ? tr("Khuyên dùng", "Recommended") : null;
        if (label != null) {
            TextView tag = text(a, label, 12, 0xFF1A1A2E, BOLD);
            tag.setBackground(round(a, 12, a.theme.light ? WHITE : GOLD));
            tag.setPadding(dp(a, 10), dp(a, 4), dp(a, 10), dp(a, 4));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.rightMargin = dp(a, 14);
            c.addView(tag, p);
        }
        c.addView(icon(a, R.drawable.ic_alarm, WHITE, 26));
        c.setOnClickListener(v -> AlarmSheets.confirm(a, alarm));
        Press.on(c);
        a.page.addView(c, wide(a, 10));
    }

    /** Wheels for the bedtime, or for the wake-up time. */
    void choose() {
        Calendar k = Calendar.getInstance();
        if (bed != 0) k.setTimeInMillis(bed);
        if (wakeMode) AlarmSheets.wheels(a, tr("Bạn muốn dậy lúc mấy giờ?", "What time do you want to wake up?"), wakeHour, wakeMinute, null, (hour, min) -> {
            wakeHour = hour; wakeMinute = min;
            Prefs.WAKE_HOUR.set(a, hour);
            Prefs.WAKE_MINUTE.set(a, min);
            a.render();
        });
        else AlarmSheets.wheels(a, tr("Bạn đi ngủ lúc mấy giờ?", "What time do you go to bed?"), k.get(Calendar.HOUR_OF_DAY), k.get(Calendar.MINUTE),
                () -> { bed = 0; a.render(); }, (hour, min) -> { bed = SleepPlan.next(hour, min, System.currentTimeMillis()); a.render(); });
    }
}
