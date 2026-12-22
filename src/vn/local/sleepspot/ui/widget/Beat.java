package vn.local.sleepspot.ui.widget;

import android.animation.ValueAnimator;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.*;
import android.view.*;
import java.util.*;

/** Asks for the next picture of something that moves, but only while it can be seen. One for each moving thing. */
final class Beat {
    /** How many pictures of the screen, 60 a second, one picture of the thing stays: while it moves, and while it does nothing. */
    static final int SMOOTH = 1, REST = 16;
    private static final int AWAY = 16;                 // how often to look whether something scrolled back into sight
    private static final long TURN = 3_600_000;
    // One clock for all, so that everything on a page changes in the same picture; each picture costs about the same however much is in it.
    private static final List<Beat> waiting = new ArrayList<>();
    private static final Rect seen = new Rect();
    private static final long LATE = 6_000_000, BREAK = 700_000_000;        // nanoseconds
    private static long count, broke;
    private static int late;
    private View v;
    private int pace;
    private boolean away;

    static boolean on() { return ValueAnimator.areAnimatorsEnabled(); }
    /** Seconds; everything that moves goes by this, so a page that is drawn again does not jump. Stands still when animations are turned off on the phone. */
    static float time() { return on() ? SystemClock.uptimeMillis() % TURN / 1000f : 20; }

    static double clock() { return on() ? SystemClock.uptimeMillis() % TURN / 1000d : 20; }

    /** To be called at the end of drawing. */
    void next(View host, int pace) {
        if (host == null || !on() || Looper.myLooper() != Looper.getMainLooper()) return;
        v = host; this.pace = pace; away = false;
        if (waiting.contains(this)) return;
        waiting.add(this);
        if (waiting.size() == 1) Choreographer.getInstance().postFrameCallback(Beat::tick);
    }
    /**
     * After one slow picture the next ones wait in line behind it, and as something always moves the line would never get shorter:
     * every touch would show late. When that lasts, one picture is left out and all is well again.
     */
    private static boolean behind(long nanos) {
        late = System.nanoTime() - nanos > LATE ? late + 1 : 0;
        if (late < 5 || nanos - broke < BREAK) return false;
        late = 0;
        broke = nanos;
        return true;
    }
    private static void tick(long nanos) {
        if (behind(nanos)) { Choreographer.getInstance().postFrameCallback(Beat::tick); return; }
        count++;
        for (int i = waiting.size() - 1; i >= 0; i--) {
            Beat b = waiting.get(i);
            if (count % (b.away ? AWAY : b.pace) != 0) continue;
            if (!b.v.isAttachedToWindow() || !b.v.isShown()) { waiting.remove(i); b.v = null; continue; }        // it is drawn anew when it comes back
            b.away = !b.v.hasWindowFocus() || !b.v.getGlobalVisibleRect(seen);       // no focus: behind a sheet
            if (!b.away) { waiting.remove(i); b.v.invalidate(); }
        }
        // Those just asked to draw come back at the end of this very picture
        if (!waiting.isEmpty()) Choreographer.getInstance().postFrameCallback(Beat::tick);
    }

    /** The view a drawable belongs to, also from inside other drawables. */
    static View host(Drawable d) {
        Drawable.Callback c = d.getCallback();
        while (c instanceof Drawable) c = ((Drawable) c).getCallback();
        return c instanceof View ? (View) c : null;
    }

    static float part(float x) { return x - (float) Math.floor(x); }
    static float sin(float x) { return (float) Math.sin(x); }
    /** 0..1 and gently at both ends. */
    static float ease(float x) { x = Math.max(0, Math.min(1, x)); return x * x * (3 - 2 * x); }
}
