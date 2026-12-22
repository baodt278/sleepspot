package vn.local.sleepspot.ui.widget;

import android.content.Context;
import android.graphics.*;
import vn.local.sleepspot.core.StopWay;

/** A small moving drawing of a way to stop the alarm. */
public final class StopSample extends Sketch {
    private final int way;
    public StopSample(Context c, int way) { super(c); this.way = way; }

    @Override protected void onDraw(Canvas c) {
        float x = getWidth() / 2f, y = getHeight() / 2f, w = Math.min(getWidth() - 12 * dp, 120 * dp), t = Beat.time(), at = Beat.part(t / 3);      // one round takes three seconds
        if (way == StopWay.TAP) {
            box(c, x, y, w, 34 * dp, 17, Ui.CARD);
            p.setColor(Ui.GOLD);
            for (int i = 0; i < 2; i++) { float out = Beat.part(at * 2 + i * .5f); p.setAlpha(Math.round(130 * (1 - out))); c.drawCircle(x, y, (8 + 22 * out) * dp, p); }
            p.setAlpha(255); c.drawCircle(x, y, (8 - 1.5f * Math.max(0, Beat.sin(at * 12.57f))) * dp, p);
        } else if (way == StopWay.SLIDE) {
            box(c, x, y, w, 34 * dp, 17, Ui.CARD);
            p.setColor(Ui.GOLD);
            float knob = x - w / 2 + 17 * dp + (w - 34 * dp) * Beat.ease(at * 1.8f - .3f);
            for (int i = 0; i < 3; i++) if (x + (4 + i * 13) * dp > knob + 18 * dp) word(c, "›", x + (4 + i * 13) * dp, y - 2 * dp, 24, Ui.GOLD);
            p.setColor(Ui.GOLD);
            c.drawCircle(knob, y, 14 * dp, p);
        } else if (way == StopWay.HOLD) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(6 * dp); p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(Ui.CARD); c.drawCircle(x, y, 28 * dp, p);
            p.setColor(Ui.GOLD); r.set(x - 28 * dp, y - 28 * dp, x + 28 * dp, y + 28 * dp);
            c.drawArc(r, -90, 360 * Math.min(1, at * 1.5f), false, p);
            p.setStyle(Paint.Style.FILL);
            word(c, "2s", x, y, 17, Ui.TEXT);
        } else if (way == StopWay.MANY) {
            for (int i = 0; i < 10; i++) {
                p.setColor(i < at * 14 ? Ui.GOLD : Ui.CARD);
                c.drawCircle(x + (i % 5 - 2) * 22 * dp, y + (i / 5 * 2 - 1) * 12 * dp, 8 * dp, p);
            }
        } else {
            word(c, "7 × 8 = ?", x, y - 15 * dp, 17, Ui.TEXT);
            boolean done = at > .45f;
            String[] s = {"54", "56", "63"};
            for (int i = 0; i < 3; i++) {
                box(c, x + (i - 1) * 38 * dp, y + 17 * dp, 34 * dp, 26 * dp, 9, i == 1 && done ? Ui.GOLD : Ui.CARD);
                word(c, s[i], x + (i - 1) * 38 * dp, y + 17 * dp, 13, i == 1 && done ? Ui.ON : Ui.DIM);
            }
        }
        beat(Beat.SMOOTH);
    }
}
