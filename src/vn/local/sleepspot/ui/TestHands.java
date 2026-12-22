package vn.local.sleepspot.ui;

import android.app.Activity;
import android.os.SystemClock;
import android.util.Log;
import android.view.*;
import android.widget.*;
import vn.local.sleepspot.data.*;
import vn.local.sleepspot.ui.widget.*;

/** Taps and drags inside our own window for TestReceiver, for phones that block "adb shell input". */
public final class TestHands {
    public static Activity front;
    static android.app.Dialog sheet;         // the last one opened

    private static View root() { return sheet != null && sheet.isShowing() ? sheet.getWindow().getDecorView() : front == null ? null : front.getWindow().getDecorView(); }

    /** A finger pulled from one place to another, in percent of the first view of the class with this name. The page may take it as a scroll.
     *  It rests for hold milliseconds before it moves. */
    public static void touch(String type, int x, int y, int toX, int toY, int hold) {
        View v = root() == null ? null : ofType(root(), type);
        if (v == null) { Log.w(Parts.TAG, "touch: no " + type); return; }
        int[] at = new int[2];
        v.getLocationInWindow(at);
        long t = SystemClock.uptimeMillis();
        for (int i = 0, last = 12; i <= last; i++) {
            int action = i == 0 ? MotionEvent.ACTION_DOWN : i == last ? MotionEvent.ACTION_UP : MotionEvent.ACTION_MOVE;
            float px = x + (toX - x) * i / (float) last, py = y + (toY - y) * i / (float) last;
            MotionEvent e = MotionEvent.obtain(t, t + 16 * i, action, at[0] + px / 100 * v.getWidth(), at[1] + py / 100 * v.getHeight(), 0);
            if (i == 0 || hold == 0) { root().dispatchTouchEvent(e); e.recycle(); }
            else v.postDelayed(() -> { root().dispatchTouchEvent(e); e.recycle(); }, hold);
        }
    }
    /** Scrolls the first view of this class to its end and back, to measure how smooth that is. */
    public static void glide(String type, int millis) {
        View v = root() == null ? null : ofType(root(), type);
        if (!(v instanceof ViewGroup)) { Log.w(Parts.TAG, "glide: no " + type); return; }
        View in = ((ViewGroup) v).getChildAt(0);
        boolean down = v instanceof android.widget.ScrollView;
        android.animation.ValueAnimator m = android.animation.ValueAnimator.ofInt(0, down ? in.getHeight() - v.getHeight() : in.getWidth() - v.getWidth(), 0);
        m.addUpdateListener(x -> v.scrollTo(down ? 0 : (int) x.getAnimatedValue(), down ? (int) x.getAnimatedValue() : 0));
        m.setDuration(millis).start();
    }
    /** Logs how far the first view of this class is scrolled, and the page. */
    public static void where(String type) {
        View v = root() == null ? null : ofType(root(), type), page = root() == null ? null : ofType(root(), "ScrollView");
        Log.i(Parts.TAG, "where " + type + " " + (v == null ? "none" : v.getScrollX() + "," + v.getScrollY()) + " page " + (page == null ? "none" : "" + page.getScrollY()));
    }
    private static View ofType(View v, String type) {
        if (v.getClass().getSimpleName().equals(type)) return v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View b = ofType(((ViewGroup) v).getChildAt(i), type); if (b != null) return b; }
        return null;
    }

    public static void tap(String text) {
        View v = root() == null ? null : find(root(), text);
        for (View x = v; x != null; x = x.getParent() instanceof View ? (View) x.getParent() : null)
            if (x.hasOnClickListeners() || x instanceof CompoundButton) { Log.i(Parts.TAG, "tap " + text + " " + x.performClick()); return; }
        Log.w(Parts.TAG, "tap: not found " + text);
    }

    /** Holds a button down for a moment and logs how far its press effect moved it, then how it came back. */
    public static void press(String text) {
        View v = front == null ? null : find(front.getWindow().getDecorView(), text);
        while (v != null && !v.hasOnClickListeners()) v = v.getParent() instanceof View ? (View) v.getParent() : null;
        if (v == null) { Log.w(Parts.TAG, "press: not found " + text); return; }
        View b = v;
        float[] far = {1, 1, 0};
        b.setPressed(true);
        for (int i = 1; i <= 15; i++) b.postDelayed(() -> {
            far[0] = Math.min(far[0], b.getScaleX()); far[1] = Math.min(far[1], b.getAlpha()); far[2] = Math.max(far[2], Math.abs(b.getTranslationX()));
        }, i * 20L);
        b.postDelayed(() -> b.setPressed(false), 320);
        b.postDelayed(() -> Log.i(Parts.TAG, "press " + Press.names()[Prefs.PRESS.get(b.getContext())] + " scale=" + far[0] + " alpha=" + far[1] + " x=" + far[2]
                + " after: " + b.getScaleX() + " " + b.getAlpha() + " " + b.getTranslationX()), 900);
    }

    /** Touches the slide or hold button from one point to another (0..1 of its width) over some time. */
    public static void stopButton(float from, float to, int ms) {
        View b = front == null ? null : stop(front.getWindow().getDecorView());
        if (b == null) { Log.w(Parts.TAG, "touch: no stop button"); return; }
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
    public static void solve(boolean right) {
        TextView q = front == null ? null : sum(front.getWindow().getDecorView());
        if (q == null) { Log.w(Parts.TAG, "solve: no sum"); return; }
        String[] n = q.getText().toString().split("[^0-9]+");
        int answer = Integer.parseInt(n[0]) * Integer.parseInt(n[1]) + Integer.parseInt(n[2]);
        ViewGroup row = (ViewGroup) ((ViewGroup) q.getParent()).getChildAt(2);
        for (int i = 0; i < row.getChildCount(); i++) {
            TextView t = (TextView) row.getChildAt(i);
            if (t.getText().toString().equals("" + answer) == right) { Log.i(Parts.TAG, "solve " + q.getText() + " -> " + t.getText()); t.performClick(); return; }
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

    /** Writes into the text box with this hint. */
    public static void type(String hint, String text) {
        EditText e = root() == null ? null : box(root(), hint);
        if (e == null) Log.w(Parts.TAG, "type: no box " + hint); else e.setText(text);
    }
    private static EditText box(View v, String hint) {
        if (v instanceof EditText && String.valueOf(((EditText) v).getHint()).startsWith(hint)) return (EditText) v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { EditText b = box(((ViewGroup) v).getChildAt(i), hint); if (b != null) return b; }
        return null;
    }

    private static View find(View v, String text) {
        if (v.getVisibility() != View.VISIBLE) return null;
        if (v instanceof TextView && ((TextView) v).getText().toString().startsWith(text)) return v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View b = find(((ViewGroup) v).getChildAt(i), text); if (b != null) return b; }
        return null;
    }
}
