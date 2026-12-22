package vn.local.sleepspot.ui.widget;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.content.Context;
import android.view.Gravity;
import android.widget.*;

/** A way to enter an hour and a minute; the user picks one of five. */
public abstract class TimeInput extends LinearLayout {
    /** Saved on people's phones: never change or reuse a number. */
    public static final int GEAR = 0, FLAT = 1, DIAL = 2, STEPS = 3, KEYS = 4;

    public static String[] names() { return new String[]{tr("picker.style_gears"), tr("picker.style_flat"), tr("picker.style_dial"), tr("picker.style_steps"), tr("picker.style_keys")}; }

    public static TimeInput make(Context c, int style, int hour, int minute) {
        return style == DIAL ? new DialPicker(c, hour, minute) : style == STEPS ? new StepPicker(c, hour, minute)
                : style == KEYS ? new KeyPicker(c, hour, minute) : new Wheels(c, hour, minute, style == FLAT);
    }

    TimeInput(Context c) { super(c); setGravity(Gravity.CENTER); }

    public abstract int hour();
    public abstract int minute();
    /** The sheet has just come up. */
    public void enter() {}

    static String two(int n) { return n < 10 ? "0" + n : "" + n; }

    /** Two drums side by side. */
    private static final class Wheels extends TimeInput {
        private final GearWheel hour, minute;
        private final int h0, m0;

        Wheels(Context c, int h, int m, boolean flat) {
            super(c);
            h0 = h; m0 = m;
            // Start a few teeth away and roll into place, so it reads as a gear straight away.
            hour = new GearWheel(c, 24, h - 3, 0.82f, tr("picker.hour"), flat);
            minute = new GearWheel(c, 60, m - 6, 1.08f, tr("picker.minute"), flat);
            addView(hour, new LayoutParams(dp(c, 118), dp(c, 220)));
            TextView colon = text(c, ":", 34, GOLD, BOLD);
            colon.setGravity(Gravity.CENTER);
            addView(colon, new LayoutParams(dp(c, 30), -2));
            addView(minute, new LayoutParams(dp(c, 118), dp(c, 220)));
        }
        @Override public void enter() { hour.spinTo(h0, 650); minute.spinTo(m0, 900); }
        @Override public int hour() { return hour.value(); }
        @Override public int minute() { return minute.value(); }
    }
}
