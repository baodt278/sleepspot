package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.view.*;
import android.widget.*;
import java.util.*;
import vn.local.sleepspot.R;
import vn.local.sleepspot.alarm.Alarms;
import vn.local.sleepspot.core.SleepPlan;
import vn.local.sleepspot.data.*;
import vn.local.sleepspot.spotify.*;
import vn.local.sleepspot.ui.widget.*;

/** The first tab: the pending alarm, and times to wake up or go to bed. */
final class SleepTab {
    private final Screen a;
    boolean wakeMode;                 // false = "I go to bed at", true = "I want to wake at"
    private static final int SOFT = 0xE0FFFFFF;
    private long bed;                 // chosen bedtime, 0 = now
    private int wakeHour, wakeMinute;

    SleepTab(Screen a) {
        this.a = a;
        wakeHour = Prefs.WAKE_HOUR.get(a); wakeMinute = Prefs.WAKE_MINUTE.get(a);
    }

    void draw() {
        long next = Alarms.next(a);
        if (next > System.currentTimeMillis()) active(next); else a.title(tr("sleep.title"));
        if (Prefs.MISSED.get(a) != 0) missed(Prefs.MISSED.get(a));

        LinearLayout seg = box(a, false);
        seg.setBackground(round(a, 24, CARD));
        seg.setPadding(dp(a, 4), dp(a, 4), dp(a, 4), dp(a, 4));
        segment(seg, R.drawable.ic_moon, tr("sleep.mode_bed"), false);
        segment(seg, R.drawable.ic_sun, tr("sleep.mode_wake"), true);
        a.page.addView(seg, wide(a, 24));

        long now = System.currentTimeMillis(), wake = SleepPlan.next(wakeHour, wakeMinute, now);
        int fall = Prefs.FALL_ASLEEP.get(a), style = Prefs.CLOCK.get(a);
        LinearLayout clock = box(a, true);
        clock.setBackground(round(a, 24, CARD));
        clock.setPadding(dp(a, 20), dp(a, 18), dp(a, 20), dp(a, 18));
        TextView what = text(a, wakeMode ? tr("sleep.wake_up_time") : tr("sleep.bedtime"), 15, GOLD, BOLD);
        what.setGravity(Gravity.CENTER);
        clock.addView(what, wide(a, 0));
        ClockFace pick = new ClockFace(a, style, wakeMode ? wake : bed, TEXT, DIM, GOLD, BG);
        LinearLayout.LayoutParams cp = wide(a, 18);
        cp.height = dp(a, ClockFace.height(style));
        cp.bottomMargin = dp(a, 18);
        clock.addView(pick, cp);
        TextView hint = text(a, !wakeMode && bed == 0 ? tr("sleep.now_tap_to_change") : tr("sleep.tap_to_change"), 13, DIM, BOLD);
        hint.setGravity(Gravity.CENTER);
        clock.addView(hint, wide(a, 0));
        clock.setOnClickListener(v -> choose());
        Press.on(clock);
        a.page.addView(clock, wide(a, 16));

        if (wakeMode) a.page.addView(pill(a, R.drawable.ic_alarm, tr("sleep.set_alarm_for", SleepPlan.clock(wake)), GOLD, ON, v -> AlarmSheets.confirm(a, wake, 0)), wide(a, 18));
        a.page.addView(text(a, wakeMode ? tr("sleep.list_bed") : tr("sleep.list_wake"), 18, TEXT, BOLD), wide(a, 28));
        if (fall > 0) a.page.addView(text(a, tr("sleep.list_note", fall), 13, DIM, BOLD), wide(a, 2));

        List<SleepPlan.Choice> choices = wakeMode ? SleepPlan.bedtimes(wake, fall, now) : SleepPlan.wakeTimes(bed == 0 ? now : bed, fall);
        for (SleepPlan.Choice c : choices) card(c, wakeMode ? wake : c.at, wakeMode ? c.at : bed);
        if (choices.isEmpty()) a.page.addView(text(a, tr("sleep.too_close"), 16, TEXT, BOLD), wide(a, 12));
    }

    /** Android gives no reason, but closing the app is the usual one. */
    private void missed(long at) {
        LinearLayout c = a.panel(R.drawable.ic_alarm, tr("missed.title", SleepPlan.clock(at)));
        Tiles.tip(a, c, Xiaomi.is() ? tr("missed.xiaomi") : tr("missed.other"), a.bad());
        LinearLayout r = box(a, false);
        r.addView(a.small(tr("missed.known"), v -> { Prefs.MISSED.set(a, 0L); a.render(); }), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.leftMargin = dp(a, 10);
        r.addView(a.small(tr("missed.settings"), v -> { if (Xiaomi.is()) SettingsTab.open(a, SettingsTab.autostart(a)); else SettingsTab.open(a); }), p);
        c.addView(r, wide(a, 12));
    }

    /** The card of the pending alarm, in the look it had when it was confirmed. */
    private void active(long at) {
        long now = System.currentTimeMillis();
        LinearLayout c = box(a, true), top = box(a, false), row = box(a, false);
        c.setBackground(Ui.card(a, Ui.scene(a), a.cardColors(), Motion.LEFT));
        c.setPadding(dp(a, 16), dp(a, 16), dp(a, 16), dp(a, 18));
        top.addView(Tiles.badge(a, R.drawable.ic_alarm, 0x33FFFFFF, WHITE));
        LinearLayout says = box(a, true);
        says.addView(text(a, tr("sleep.alarm_is_on"), 16, WHITE, BOLD));
        says.addView(text(a, tr("sleep.time_left", SleepPlan.left(at, now)), 13, SOFT, BOLD));
        top.addView(says, new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(top, wide(a, 0));
        row.addView(text(a, SleepPlan.clock(at), 44, WHITE, BOLD), new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(pill(a, tr("sleep.cancel"), 0x33FFFFFF, WHITE, v -> { Alarms.cancel(a); Preload.stop(a); a.render(); }));
        c.addView(row, wide(a, 6));
        cycles(c, SleepPlan.asleep(now, Prefs.FALL_ASLEEP.get(a), at), 8);
        String from = Preload.note(a, at);
        if (!from.isEmpty()) {
            LinearLayout list = box(a, false);
            list.addView(icon(a, R.drawable.ic_music, WHITE, 18));
            TextView t = text(a, from, 14, WHITE, BOLD);
            t.setPadding(dp(a, 8), 0, 0, 0);
            list.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            c.addView(list, wide(a, 14));
            if (Preload.again(a, at)) c.addView(pill(a, tr("preload.again"), 0x33FFFFFF, WHITE, v -> { Preload.start(a, true); a.render(); }), wide(a, 12));
        }
        a.page.addView(c, wide(a, 0));
        if (Net.offline(a)) {
            LinearLayout w = a.panel(R.drawable.ic_wifi, tr("sleep.offline_title"));
            Tiles.tip(a, w, Net.alone(a) ? tr("sleep.offline_wifi") : Prefs.WIFI.get(a) ? tr("sleep.offline_asks") : tr("sleep.offline"), Net.alone(a) ? DIM : a.bad());
            w.addView(a.small(tr("sleep.connect"), v -> Net.panel(a)), wide(a, 10));
        }
    }

    private void cycles(LinearLayout c, int asleep, float top) {
        CycleBar bar = new CycleBar(a);
        if (a.fresh) bar.grow(asleep); else bar.set(asleep);
        LinearLayout.LayoutParams p = wide(a, top);
        p.height = dp(a, 7);
        c.addView(bar, p);
    }

    private void segment(LinearLayout seg, int icon, String s, boolean mode) {
        boolean on = wakeMode == mode;
        LinearLayout t = pill(a, icon, s, on ? GOLD : CARD, on ? ON : DIM, v -> { wakeMode = mode; a.render(); });
        TextView w = (TextView) t.getChildAt(1);
        w.setTextSize(14);
        w.setPadding(dp(a, 6), 0, 0, 0);
        w.setSingleLine(true);
        t.setPadding(dp(a, 4), dp(a, 11), dp(a, 4), dp(a, 11));
        seg.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    }

    /** One suggestion; a tap offers to set the alarm. */
    private void card(SleepPlan.Choice choice, long alarm, long bedtime) {
        LinearLayout card = box(a, true), c = box(a, false);
        card.setBackground(Ui.card(a, Ui.scene(a), a.cardColors(), Motion.LEFT));
        card.setPadding(dp(a, 20), dp(a, 18), dp(a, 18), dp(a, 20));
        card.addView(c, wide(a, 0));
        LinearLayout left = box(a, true);
        LinearLayout first = box(a, false);
        first.addView(text(a, SleepPlan.clock(choice.at), 42, WHITE, BOLD));
        left.addView(first);
        left.addView(text(a, SleepPlan.length(choice.minutes), 16, SOFT, BOLD));
        c.addView(left, new LinearLayout.LayoutParams(0, -2, 1));
        String label = choice.nap() ? tr("sleep.nap") : choice.recommended() ? tr("sleep.recommended") : null;
        if (label != null) {
            TextView tag = text(a, label, 13, 0xFF1A1A2E, BOLD);
            tag.setBackground(round(a, 12, a.theme.light ? WHITE : GOLD));
            tag.setPadding(dp(a, 10), dp(a, 4), dp(a, 10), dp(a, 4));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.leftMargin = dp(a, 12);
            first.addView(tag, p);
        }
        View go = Tiles.badge(a, R.drawable.ic_alarm, 0x33FFFFFF, WHITE);
        LinearLayout.LayoutParams gp = (LinearLayout.LayoutParams) go.getLayoutParams();
        gp.rightMargin = 0;
        gp.width = gp.height = dp(a, 48);
        go.setBackground(round(a, 24, 0x33FFFFFF));
        c.addView(go);
        cycles(card, choice.minutes, 14);
        card.setOnClickListener(v -> AlarmSheets.confirm(a, alarm, bedtime));
        Press.on(card);
        a.page.addView(card, wide(a, 12));
    }

    /** Asks for the bedtime, or for the wake-up time. */
    void choose() {
        Calendar k = Calendar.getInstance();
        if (bed != 0) k.setTimeInMillis(bed);
        if (wakeMode) AlarmSheets.time(a, tr("sleep.ask_wake"), wakeHour, wakeMinute, null, (hour, min) -> {
            wakeHour = hour; wakeMinute = min;
            Prefs.WAKE_HOUR.set(a, hour);
            Prefs.WAKE_MINUTE.set(a, min);
            a.render();
        });
        else AlarmSheets.time(a, tr("sleep.ask_bed"), k.get(Calendar.HOUR_OF_DAY), k.get(Calendar.MINUTE),
                () -> { bed = 0; a.render(); }, (hour, min) -> { bed = SleepPlan.next(hour, min, System.currentTimeMillis()); a.render(); });
    }
}
