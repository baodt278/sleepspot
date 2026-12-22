package vn.local.sleepspot.ui.widget;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.content.Context;
import android.view.*;
import android.widget.*;

/** Big digits with a plus above and a minus below; holding a button runs on, faster and faster. */
final class StepPicker extends TimeInput {
    private final int[] value;

    StepPicker(Context c, int hour, int minute) {
        super(c);
        value = new int[]{hour, minute};
        column(0, 24, tr("picker.hour_up"), tr("picker.hour_down"));
        TextView colon = text(c, ":", 48, GOLD, LIGHT);
        colon.setGravity(Gravity.CENTER);
        addView(colon, new LayoutParams(dp(c, 32), -2));
        column(1, 60, tr("picker.minute_up"), tr("picker.minute_down"));
    }

    @Override public int hour() { return value[0]; }
    @Override public int minute() { return value[1]; }

    private void column(int which, int count, String up, String down) {
        Context c = getContext();
        LinearLayout l = box(c, true);
        TextView n = text(c, two(value[which]), 60, TEXT, LIGHT);
        n.setGravity(Gravity.CENTER);
        n.setFontFeatureSettings("tnum");
        l.addView(button("+", up, () -> step(n, which, count, 1)), new LayoutParams(-1, dp(c, 56)));
        l.addView(n, new LayoutParams(-1, dp(c, 92)));
        l.addView(button("−", down, () -> step(n, which, count, -1)), new LayoutParams(-1, dp(c, 56)));
        addView(l, new LayoutParams(dp(c, 118), -2));
    }

    private void step(TextView n, int which, int count, int by) {
        value[which] = Math.floorMod(value[which] + by, count);
        n.setText(two(value[which]));
        Clicks.tick(getContext(), which == 0 ? .85f : 1.05f);
        n.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    }

    private TextView button(String s, String name, Runnable act) {
        TextView b = pill(getContext(), s, BG, GOLD, null);
        b.setTextSize(26);
        b.setPadding(0, 0, 0, 0);
        b.setContentDescription(name);
        int[] wait = {0};
        Runnable[] again = new Runnable[1];
        again[0] = () -> {
            if (!b.isPressed()) return;
            act.run();
            wait[0] = Math.max(45, wait[0] * 4 / 5);
            b.postDelayed(again[0], wait[0]);
        };
        b.setOnClickListener(v -> act.run());
        b.setOnLongClickListener(v -> { wait[0] = 220; again[0].run(); return true; });
        return b;
    }
}
