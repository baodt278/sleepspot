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

    /** Holds a button down for a moment and logs how far its press effect moved it, then how it came back. */
    static void press(String text) {
        View v = front == null ? null : find(front.getWindow().getDecorView(), text);
        while (v != null && !v.hasOnClickListeners()) v = v.getParent() instanceof View ? (View) v.getParent() : null;
        if (v == null) { Log.w(AlarmService.TAG, "press: not found " + text); return; }
        View b = v;
        float[] far = {1, 1, 0};
        b.setPressed(true);
        for (int i = 1; i <= 15; i++) b.postDelayed(() -> {
            far[0] = Math.min(far[0], b.getScaleX()); far[1] = Math.min(far[1], b.getAlpha()); far[2] = Math.max(far[2], Math.abs(b.getTranslationX()));
        }, i * 20L);
        b.postDelayed(() -> b.setPressed(false), 320);
        b.postDelayed(() -> Log.i(AlarmService.TAG, "press " + Press.names()[Press.chosen(b)] + " scale=" + far[0] + " alpha=" + far[1] + " x=" + far[2]
                + " after: " + b.getScaleX() + " " + b.getAlpha() + " " + b.getTranslationX()), 900);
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

    /** Touches the slide or hold button from one point to another (0..1 of its width) over some time. */
    static void stopButton(float from, float to, int ms) {
        View b = front == null ? null : stop(front.getWindow().getDecorView());
        if (b == null) { Log.w(AlarmService.TAG, "touch: no stop button"); return; }
        long t0 = SystemClock.uptimeMillis();
        int steps = Math.max(2, ms / 20);
        for (int i = 0; i <= steps; i++) {
            int n = i;
            b.postDelayed(() -> {
                MotionEvent e = MotionEvent.obtain(t0, SystemClock.uptimeMillis(), n == 0 ? MotionEvent.ACTION_DOWN : n == steps ? MotionEvent.ACTION_UP : MotionEvent.ACTION_MOVE,
                        b.getWidth() * (from + (to - from) * n / steps), b.getHeight() / 2f, 0);
                b.dispatchTouchEvent(e);
                e.recycle();
            }, (long) ms * i / steps);
        }
    }
    /** Answers the sum on screen, rightly or wrongly. */
    static void solve(boolean right) {
        TextView q = front == null ? null : sum(front.getWindow().getDecorView());
        if (q == null) { Log.w(AlarmService.TAG, "solve: no sum"); return; }
        String[] n = q.getText().toString().split("[^0-9]+");
        int answer = Integer.parseInt(n[0]) * Integer.parseInt(n[1]) + Integer.parseInt(n[2]);
        ViewGroup row = (ViewGroup) ((ViewGroup) q.getParent()).getChildAt(1);
        for (int i = 0; i < row.getChildCount(); i++) {
            TextView t = (TextView) row.getChildAt(i);
            if (t.getText().toString().equals("" + answer) == right) { Log.i(AlarmService.TAG, "solve " + q.getText() + " -> " + t.getText()); t.performClick(); return; }
        }
    }
    private static TextView sum(View v) {
        if (v instanceof TextView && ((TextView) v).getText().toString().contains(" = ?")) return (TextView) v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { TextView b = sum(((ViewGroup) v).getChildAt(i)); if (b != null) return b; }
        return null;
    }
    private static View stop(View v) {
        if (v instanceof StopView) return v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View b = stop(((ViewGroup) v).getChildAt(i)); if (b != null) return b; }
        return null;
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
