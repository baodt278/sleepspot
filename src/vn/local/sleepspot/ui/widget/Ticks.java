package vn.local.sleepspot.ui.widget;

import android.content.Context;
import android.graphics.*;
import java.util.function.*;
import vn.local.sleepspot.core.Gauge;

/** A ruler: one line for every step, rising like a wave where the value is, with the value in a bubble above. */
public final class Ticks extends Level {
    private final RectF r = new RectF();
    private final IntFunction<String> say;

    public Ticks(Context c, String name, int min, int max, int step, int value, IntFunction<String> say, IntConsumer change, Runnable done) {
        super(c, name, min, max, step, value, change, done);
        this.say = say;
    }

    @Override int at(float x, float y) { return Gauge.ticks(x - 6 * dp, getWidth() - 12 * dp, step, min, max); }
    @Override boolean grabs(float x, float y) { return false; }          // up and down scrolls the page

    @Override protected void onDraw(Canvas c) {
        int n = (max - min) / step;
        float gap = (getWidth() - 12 * dp) / n, h = getHeight() - HEAD * dp, mid = getHeight() - h / 2, here = (glide() - min) / step, t = Beat.time() * 2.4f;
        for (int i = 0; i <= n; i++) {
            float far = (i - here) / 2.2f, near = (float) Math.exp(-far * far), tall = h * (.3f + near * (.64f + .06f * Beat.sin(t - Math.abs(far) * 2))), x = 6 * dp + i * gap, w = (i == Math.round(here) ? 3 : 1.6f) * dp;
            r.set(x - w, mid - tall / 2, x + w, mid + tall / 2);
            p.setColor(i <= Math.round(here) ? Ui.GOLD : Ui.DIM);
            p.setAlpha(i == Math.round(here) ? 255 : i < here ? 170 : 80);
            c.drawRoundRect(r, w, w, p);
        }
        bubble(c, say.apply(value), 6 * dp + here * gap, getHeight() - h - 2 * dp);
        beat.next(this, Beat.SMOOTH);
    }
}
