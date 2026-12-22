package vn.local.sleepspot.ui.widget;

import android.content.Context;
import android.graphics.*;
import java.util.function.IntConsumer;
import vn.local.sleepspot.core.Gauge;

/** A ruler: one line for every step, rising like a wave where the value is. */
public final class Ticks extends Level {
    private final RectF r = new RectF();

    public Ticks(Context c, String name, int min, int max, int step, int value, IntConsumer change, Runnable done) { super(c, name, min, max, step, value, change, done); }

    @Override int at(float x, float y) { return Gauge.ticks(x - 6 * dp, getWidth() - 12 * dp, step, min, max); }
    @Override boolean grabs(float x, float y) { return false; }          // up and down scrolls the page

    @Override protected void onDraw(Canvas c) {
        int n = (max - min) / step;
        float gap = (getWidth() - 12 * dp) / n, h = getHeight(), here = (value - min) / (float) step;
        for (int i = 0; i <= n; i++) {
            float far = (i - here) / 2.2f, tall = h * (.3f + .7f * (float) Math.exp(-far * far)), x = 6 * dp + i * gap, w = (i == here ? 3 : 1.6f) * dp;
            r.set(x - w, (h - tall) / 2, x + w, (h + tall) / 2);
            p.setColor(i <= here ? Ui.GOLD : Ui.DIM);
            p.setAlpha(i == here ? 255 : i < here ? 170 : 80);
            c.drawRoundRect(r, w, w, p);
        }
    }
}
