package vn.local.sleepspot.ui.widget;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import vn.local.sleepspot.core.SleepPlan;

/** The night in pieces of one sleep cycle each; the last piece shows how far into it the alarm rings. */
public final class CycleBar extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path clip = new Path();
    private int asleep;

    public CycleBar(Context c) { super(c); }

    public void set(int minutes) { asleep = minutes; invalidate(); }

    @Override protected void onDraw(Canvas c) {
        int full = SleepPlan.CYCLE, n = Math.max(6, Math.min(10, (asleep + full - 1) / full));
        float gap = Ui.dp(getContext(), 5), w = (getWidth() - gap * (n - 1)) / n, h = getHeight();
        for (int i = 0; i < n; i++) {
            float x = i * (w + gap), part = Math.max(0, Math.min(1, (asleep - i * full) / (float) full));
            r.set(x, 0, x + w, h);
            p.setColor(0x40FFFFFF);
            c.drawRoundRect(r, h / 2, h / 2, p);
            if (part == 0) continue;
            clip.reset();
            clip.addRoundRect(r, h / 2, h / 2, Path.Direction.CW);
            c.save();
            c.clipPath(clip);
            p.setColor(Ui.WHITE);
            c.drawRect(x, 0, x + w * part, h, p);
            c.restore();
        }
    }
}
