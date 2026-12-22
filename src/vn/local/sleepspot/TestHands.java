package vn.local.sleepspot;

import android.app.Activity;
import android.os.SystemClock;
import android.util.Log;
import android.view.*;
import android.widget.*;

/** Taps and drags inside our own window for TestReceiver, for phones that block "adb shell input". */
final class TestHands {
    static Activity front;

    static void tap(String text) {
        View v = front == null ? null : find(front.getWindow().getDecorView(), text);
        for (View x = v; x != null; x = x.getParent() instanceof View ? (View) x.getParent() : null)
            if (x.hasOnClickListeners() || x instanceof CompoundButton) { Log.i(AlarmService.TAG, "tap " + text + " " + x.performClick()); return; }
        Log.w(AlarmService.TAG, "tap: not found " + text);
    }

    /** Drags the first slider from its left end to its right end through real touch events. */
    static void drag() {
        SeekBar b = front == null ? null : slider(front.getWindow().getDecorView());
        if (b == null) { Log.w(AlarmService.TAG, "drag: no slider"); return; }
        long t0 = SystemClock.uptimeMillis();
        int steps = 45, w = b.getWidth();
        for (int i = 0; i <= steps; i++) {
            int n = i;
            b.postDelayed(() -> {
                MotionEvent e = MotionEvent.obtain(t0, SystemClock.uptimeMillis(), n == 0 ? MotionEvent.ACTION_DOWN : n == steps ? MotionEvent.ACTION_UP : MotionEvent.ACTION_MOVE, (float) w * n / steps, b.getHeight() / 2f, 0);
                b.dispatchTouchEvent(e);
                e.recycle();
                if (n == steps) Log.i(AlarmService.TAG, "drag done value=" + b.getProgress() + " clicks=" + Clicks.played);
            }, i * 40L);
        }
    }

    private static SeekBar slider(View v) {
        if (v instanceof SeekBar) return (SeekBar) v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { SeekBar b = slider(((ViewGroup) v).getChildAt(i)); if (b != null) return b; }
        return null;
    }
    private static View find(View v, String text) {
        if (v.getVisibility() != View.VISIBLE) return null;
        if (v instanceof TextView && ((TextView) v).getText().toString().startsWith(text)) return v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View b = find(((ViewGroup) v).getChildAt(i), text); if (b != null) return b; }
        return null;
    }
}
