package vn.local.sleepspot.ui.widget;

import android.content.Context;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.function.IntConsumer;

/** A value set with a finger, clicking on every step. The subclasses say how it looks and what the finger means. */
public abstract class Level extends View {
    final int min, max, step;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final float dp = getResources().getDisplayMetrics().density;
    int value;
    private final IntConsumer change;
    private final Runnable done;
    private float downX, downY;
    private boolean mine;

    /** change runs on every step, done when the finger is lifted. */
    Level(Context c, String name, int min, int max, int step, int value, IntConsumer change, Runnable done) {
        super(c);
        this.min = min; this.max = max; this.step = step; this.value = value; this.change = change; this.done = done;
        setContentDescription(name);
        setFocusable(true);
    }

    /** The value under a finger. */
    abstract int at(float x, float y);
    /** Whether a finger put down here means this view, and not scrolling the page. */
    abstract boolean grabs(float x, float y);
    /** How loud a click at this value is, 0..1. */
    float loudness(int v) { return .8f; }

    private void set(int v) {
        if (v == value) return;
        value = v;
        change.accept(v);
        if (v == min || v == max) Clicks.lock(getContext());
        else Clicks.tick(getContext(), .8f + .45f * (v - min) / (max - min), loudness(v));
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        invalidate();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = x; downY = y;
                mine = grabs(x, y);
                if (mine) { getParent().requestDisallowInterceptTouchEvent(true); set(at(x, y)); }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!mine && Math.abs(x - downX) > ViewConfiguration.get(getContext()).getScaledTouchSlop() && Math.abs(x - downX) > Math.abs(y - downY)) {
                    mine = true;                 // sideways: not a scroll
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (mine) set(at(x, y));
                return true;
            case MotionEvent.ACTION_UP:
                set(at(x, y));
                post(done);
                return true;
            default:
                if (mine) post(done);
                return true;
        }
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo i) {
        super.onInitializeAccessibilityNodeInfo(i);
        i.setClassName(android.widget.SeekBar.class.getName());
        i.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT, min, max, value));
        i.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        i.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }
    @Override public boolean performAccessibilityAction(int a, Bundle b) {
        int by = a == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ? step : a == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD ? -step : 0;
        if (by == 0) return super.performAccessibilityAction(a, b);
        set(Math.max(min, Math.min(max, value + by)));
        return true;
    }
}
