package vn.local.sleepspot.ui.widget;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import vn.local.sleepspot.core.SleepPlan;

/** The night in pieces of one sleep cycle each; the last piece shows how far into it the alarm rings. */
public final class CycleBar extends View {
    private static final float GROW = .8f, EVERY = 4;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path clip = new Path();
    private final Beat beat = new Beat();
    private int asleep, from;
    private long since;

    public CycleBar(Context c) { super(c); }

    /** Shows a length at once. */
    public void set(int minutes) { asleep = from = minutes; invalidate(); }
    /** Moves there from the length before. */
    public void grow(int minutes) { from = now(); asleep = minutes; since = SystemClock.uptimeMillis(); invalidate(); }
    private int now() { return !Beat.on() ? asleep : Math.round(from + (asleep - from) * Beat.ease((SystemClock.uptimeMillis() - since) / 1000f / GROW)); }

    @Override protected void onDraw(Canvas c) {
        int full = SleepPlan.CYCLE, n = Math.max(6, Math.min(10, (asleep + full - 1) / full));
        int now = now();
        float shine = Beat.part(Beat.time() / EVERY) * 2.5f * getWidth();        // where the light is; most of the time it has gone past
        float gap = Ui.dp(getContext(), 5), w = (getWidth() - gap * (n - 1)) / n, h = getHeight();
        for (int i = 0; i < n; i++) {
            float x = i * (w + gap), part = Math.max(0, Math.min(1, (now - i * full) / (float) full));
            r.set(x, 0, x + w, h);
            p.setColor(0x40FFFFFF);
            c.drawRoundRect(r, h / 2, h / 2, p);
            if (part == 0) continue;
            clip.reset();
            clip.addRoundRect(r, h / 2, h / 2, Path.Direction.CW);
            c.save();
            c.clipPath(clip);
            p.setColor(Ui.WHITE);
            p.setAlpha(Math.round(255 - (Beat.on() ? 120 * Math.max(0, 1 - Math.abs(x + w / 2 - shine) / (1.2f * w)) : 0)));
            c.drawRect(x, 0, x + w * part, h, p);
            c.restore();
        }
        beat.next(this, now != asleep ? Beat.SMOOTH : shine < getWidth() * 1.2f ? Beat.SMOOTH : Beat.REST);
    }
}
