package vn.local.sleepspot.ui.widget;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.content.Context;
import android.text.*;
import android.text.style.ForegroundColorSpan;
import android.view.*;
import android.widget.*;
import vn.local.sleepspot.core.TimeEntry;

/** Types the time on a number pad. Until the first key it shows the time it was opened with. */
final class KeyPicker extends TimeInput {
    private final TextView show;
    private final int[] first;
    private String typed = "";

    KeyPicker(Context c, int hour, int minute) {
        super(c);
        setOrientation(VERTICAL);
        first = new int[]{hour, minute};
        show = text(c, "", 56, TEXT, LIGHT);
        show.setGravity(Gravity.CENTER);
        show.setFontFeatureSettings("tnum");
        addView(show, new LayoutParams(-1, -2));
        String[][] rows = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"", "0", "⌫"}};
        for (String[] row : rows) {
            LinearLayout r = box(c, false);
            for (String k : row) {
                View key = k.isEmpty() ? new Space(c) : key(k);
                LayoutParams p = new LayoutParams(0, dp(c, 48), 1);
                p.leftMargin = p.rightMargin = dp(c, 4);
                r.addView(key, p);
            }
            addView(r, wide(c, 8));
        }
        draw();
    }

    private TextView key(String k) {
        TextView t = pill(getContext(), k, BG, TEXT, null);
        t.setTextSize(22);
        t.setPadding(0, 0, 0, 0);
        if (k.equals("⌫")) t.setContentDescription(tr("picker.delete_a_digit"));
        t.setOnClickListener(v -> {
            String next = k.equals("⌫") ? typed.substring(0, Math.max(0, typed.length() - 1)) : TimeEntry.type(typed, Integer.parseInt(k));
            if (next == null) { Press.shake(show).start(); v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); return; }
            typed = next;
            Clicks.tick(getContext(), 1);
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            draw();
        });
        return t;
    }

    private int[] time() { return typed.isEmpty() ? first : TimeEntry.read(typed); }
    @Override public int hour() { return time()[0]; }
    @Override public int minute() { return time()[1]; }

    /** What was typed is bright, what is still to come is dim. */
    private void draw() {
        SpannableString s = new SpannableString(two(hour()) + ":" + two(minute()));
        int bright = typed.isEmpty() ? 5 : typed.length() + (typed.length() > 2 ? 1 : 0);
        if (bright < 5) s.setSpan(new ForegroundColorSpan(DIM & 0xFFFFFF | 0x80000000), bright, 5, 0);
        show.setText(s);
        show.setContentDescription(two(hour()) + ":" + two(minute()));
    }
}
