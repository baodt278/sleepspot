package vn.local.sleepspot.ui.widget;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.content.Context;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import vn.local.sleepspot.core.TimeEntry;

/** A clock dial: first the hour, on two rings, then the minute. The digits above switch between the two. */
final class DialPicker extends TimeInput {
    private int hour, minute;
    private boolean minutes;            // the dial shows minutes
    private final TextView[] part = new TextView[2];
    private final Dial dial;

    DialPicker(Context c, int hour, int minute) {
        super(c);
        this.hour = hour; this.minute = minute;
        setOrientation(VERTICAL);
        LinearLayout top = box(c, false);
        top.setGravity(Gravity.CENTER);
        for (int i = 0; i < 2; i++) {
            boolean m = i == 1;
            part[i] = pill(c, "", BG, TEXT, v -> show(m));
            part[i].setTextSize(38);
            part[i].setTypeface(LIGHT);
            part[i].setPadding(0, dp(c, 4), 0, dp(c, 4));
            if (m) top.addView(text(c, "  :  ", 30, GOLD, BOLD));
            top.addView(part[i], new LayoutParams(dp(c, 92), -2));
        }
        addView(top, new LayoutParams(-1, -2));
        dial = new Dial(c);
        LayoutParams p = new LayoutParams(dp(c, 252), dp(c, 252));
        p.topMargin = dp(c, 14);
        addView(dial, p);
        show(false);
    }

    @Override public int hour() { return hour; }
    @Override public int minute() { return minute; }

    private void show(boolean m) { minutes = m; draw(); }

    private void draw() {
        for (int i = 0; i < 2; i++) {
            boolean on = minutes == (i == 1);
            part[i].setText(two(i == 0 ? hour : minute));
            part[i].setBackground(round(getContext(), 16, on ? GOLD : BG));
            part[i].setTextColor(on ? ON : TEXT);
            part[i].setContentDescription(i == 0 ? tr("picker.hour_is", hour) : tr("picker.minute_is", minute));
        }
        dial.setContentDescription(minutes ? tr("picker.choose_the_minute") : tr("picker.choose_the_hour"));
        dial.invalidate();
    }

    private void set(int v) {
        if (v == (minutes ? minute : hour)) return;
        if (minutes) minute = v; else hour = v;
        Clicks.tick(getContext(), minutes ? 1.08f : .82f);
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        draw();
    }

    private final class Dial extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float dp = getResources().getDisplayMetrics().density;

        Dial(Context c) { super(c); setFocusable(true); p.setTextAlign(Paint.Align.CENTER); p.setTypeface(BOLD); }

        private float ring(boolean inner) { return getWidth() / 2f - (inner ? 58 : 24) * dp; }

        @Override public boolean onTouchEvent(MotionEvent e) {
            getParent().requestDisallowInterceptTouchEvent(true);
            float x = e.getX() - getWidth() / 2f, y = e.getY() - getHeight() / 2f, r = (float) Math.hypot(x, y);
            if (r > 14 * dp && e.getActionMasked() != MotionEvent.ACTION_CANCEL)      // the very middle has no direction
                set(minutes ? TimeEntry.minute(x, y) : TimeEntry.hour(x, y, r < (ring(true) + ring(false)) / 2));
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                Clicks.lock(getContext());
                if (!minutes) postDelayed(() -> DialPicker.this.show(true), 180);
            }
            return true;
        }

        @Override protected void onDraw(Canvas c) {
            float m = getWidth() / 2f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(BG);
            c.drawCircle(m, m, m, p);
            int now = minutes ? minute : hour;
            boolean in = !minutes && TimeEntry.inner(hour);
            double a = Math.PI * 2 * (minutes ? minute / 60.0 : hour % 12 / 12.0);
            float x = m + ring(in) * (float) Math.sin(a), y = m - ring(in) * (float) Math.cos(a);
            p.setColor(GOLD);
            p.setStrokeWidth(2 * dp);
            c.drawLine(m, m, x, y, p);
            c.drawCircle(m, m, 4 * dp, p);
            c.drawCircle(x, y, 18 * dp, p);
            if (minutes) for (int i = 0; i < 60; i += 5) number(c, m, i / 5, two(i), false, i == now);
            else for (int h = 0; h < 24; h++) number(c, m, h % 12, two(h), TimeEntry.inner(h), h == now);
            if (minutes && minute % 5 != 0) { p.setColor(ON); c.drawCircle(x, y, 2.5f * dp, p); }
        }

        private void number(Canvas c, float m, int at, String s, boolean inner, boolean on) {
            double a = Math.PI * 2 * at / 12;
            p.setTextSize((inner ? 13 : 16) * dp);
            p.setColor(on ? ON : inner ? DIM : TEXT);
            c.drawText(s, m + ring(inner) * (float) Math.sin(a), m - ring(inner) * (float) Math.cos(a) - (p.ascent() + p.descent()) / 2, p);
        }

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo i) {
            super.onInitializeAccessibilityNodeInfo(i);
            i.setText(String.valueOf(minutes ? minute : hour));
            i.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
            i.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
        }
        @Override public boolean performAccessibilityAction(int a, Bundle b) {
            int by = a == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ? 1 : a == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD ? -1 : 0;
            if (by == 0) return super.performAccessibilityAction(a, b);
            set(Math.floorMod((minutes ? minute : hour) + by, minutes ? 60 : 24));
            return true;
        }
    }
}
