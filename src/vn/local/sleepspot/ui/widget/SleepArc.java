package vn.local.sleepspot.ui.widget;

import static vn.local.sleepspot.core.Lang.tr;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.util.function.IntConsumer;
import vn.local.sleepspot.R;
import vn.local.sleepspot.core.Gauge;

/** The moon on its way over the sky: how many minutes it takes to fall asleep. */
public final class SleepArc extends Level {
    private static final float EDGE = 26;        // room for the moon outside the line
    private final RectF r = new RectF();
    private final Drawable moon;

    public SleepArc(Context c, int value, IntConsumer change, Runnable done) {
        super(c, tr("settings.fall_asleep"), 0, 45, 1, value, change, done);
        moon = c.getDrawable(R.drawable.ic_moon).mutate();
        moon.setTint(Ui.ON);
        p.setTextAlign(Paint.Align.CENTER);
        p.setStrokeCap(Paint.Cap.ROUND);
    }

    private float radius() { return Math.min(getWidth() / 2f, getHeight() - 30 * dp) - EDGE * dp; }
    private float middle() { return radius() + EDGE * dp; }

    @Override int at(float x, float y) { return Gauge.arc(x - getWidth() / 2f, y - middle(), min, max); }
    @Override boolean grabs(float x, float y) { return Math.abs(Math.hypot(x - getWidth() / 2f, y - middle()) - radius()) < 30 * dp && y < middle() + 24 * dp; }

    @Override protected void onDraw(Canvas c) {
        float x0 = getWidth() / 2f, y0 = middle(), rad = radius(), part = (value - min) / (float) (max - min);
        r.set(x0 - rad, y0 - rad, x0 + rad, y0 + rad);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(12 * dp);
        p.setColor(Ui.BG);
        c.drawArc(r, 180, 180, false, p);
        p.setColor(Ui.GOLD);
        if (part > 0) c.drawArc(r, 180, 180 * part, false, p);
        p.setStyle(Paint.Style.FILL);
        for (int m = min; m <= max; m += 15) {              // marks inside the line
            double a = Math.PI * (1 - (m - min) / (double) (max - min));
            p.setColor(Ui.DIM);
            p.setTypeface(Ui.BOLD);
            p.setTextSize(12 * dp);
            float in = rad - 34 * dp;
            c.drawText("" + m, x0 + in * (float) Math.cos(a), y0 - in * (float) Math.sin(a) - (p.ascent() + p.descent()) / 2, p);
        }
        double a = Math.PI * (1 - part);
        float x = x0 + rad * (float) Math.cos(a), y = y0 - rad * (float) Math.sin(a);
        p.setColor(Ui.GOLD);
        float glow = .5f + .5f * Beat.sin(Beat.time() * 1.6f);
        p.setAlpha(Math.round(30 + 40 * glow));
        c.drawCircle(x, y, (21 + 4 * glow) * dp, p);
        p.setAlpha(255);
        c.drawCircle(x, y, 18 * dp, p);
        int s = Math.round(11 * dp);
        moon.setBounds(Math.round(x) - s, Math.round(y) - s, Math.round(x) + s, Math.round(y) + s);
        moon.draw(c);
        p.setColor(Ui.TEXT);
        p.setTypeface(Ui.BOLD);
        p.setTextSize(38 * dp);
        c.drawText("" + value, x0, y0 - 14 * dp, p);
        p.setColor(Ui.DIM);
        p.setTypeface(Ui.BOLD);
        p.setTextSize(14 * dp);
        c.drawText(tr("settings.minutes"), x0, y0 + 8 * dp, p);
        beat.next(this, Beat.SMOOTH);
    }
}
