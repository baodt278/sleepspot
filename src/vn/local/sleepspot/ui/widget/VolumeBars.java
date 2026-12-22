package vn.local.sleepspot.ui.widget;

import static vn.local.sleepspot.core.Lang.tr;

import android.content.Context;
import android.graphics.*;
import java.util.function.IntConsumer;
import vn.local.sleepspot.core.Gauge;

/** A row of bars that grow to the right, 5 % each; the lit ones are the volume. */
public final class VolumeBars extends Level {
    private final RectF r = new RectF();

    public VolumeBars(Context c, int value, IntConsumer change, Runnable done) { super(c, tr("app.volume"), 10, 100, 5, value, change, done); }

    /** "Nhỏ" … "Rất to" */
    private static String word(int v) { return v <= 30 ? tr("volume.quiet") : v <= 60 ? tr("volume.medium") : v <= 85 ? tr("volume.loud") : tr("volume.very_loud"); }

    @Override int at(float x, float y) { return Gauge.bars(x, getWidth(), step, min, max); }
    @Override boolean grabs(float x, float y) { return false; }          // a tap or a sideways pull; up and down scrolls the page
    @Override float loudness(int v) { return .1f + .9f * v / 100; }

    @Override protected void onDraw(Canvas c) {
        int n = max / step;
        float gap = 4 * dp, w = (getWidth() - gap * (n - 1)) / n, h = getHeight() - HEAD * dp, low = getHeight(), at = glide() / step - 1;
        for (int i = 0; i < n; i++) {
            float x = i * (w + gap), tall = h * (.22f + .78f * i / (n - 1));
            r.set(x, low - tall, x + w, low);
            p.setColor(Ui.GOLD);
            float wave = .5f + .5f * Beat.sin(Beat.time() * 3 - i * .55f);
            p.setAlpha(i * step < value ? Math.round(110 + 105f * i / (n - 1) + 40 * wave) : 34);
            c.drawRoundRect(r, w / 2, w / 2, p);
        }
        bubble(c, value + "% · " + word(value), at * (w + gap) + w / 2, low - h * (.22f + .78f * at / (n - 1)) - 2 * dp);
        beat.next(this, Beat.SMOOTH);
    }
}
