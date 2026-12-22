package vn.local.sleepspot.ui.widget;

import android.content.Context;
import android.graphics.*;

/** A small moving drawing of a TimeInput style, for the tiles in the Look tab. */
public final class PickerSample extends Sketch {
    private final int style;

    public PickerSample(Context c, int style) {
        super(c);
        this.style = style;
    }

    @Override protected void onDraw(Canvas c) {
        float mid = getWidth() / 2f, y = getHeight() / 2f, side = 28 * dp, t = Beat.time() / 1.5f, turn = (float) Math.floor(t) + Beat.ease((t - (float) Math.floor(t)) * 3 - 2);      // stands, then goes on by one
        if (style == TimeInput.DIAL) {
            p.setColor(Ui.CARD);
            c.drawCircle(mid, y, 38 * dp, p);
            p.setColor(Ui.DIM);
            for (int i = 0; i < 12; i++) c.drawCircle(mid + 30 * dp * (float) Math.sin(i * Math.PI / 6), y - 30 * dp * (float) Math.cos(i * Math.PI / 6), 1.8f * dp, p);
            p.setColor(Ui.GOLD);
            p.setStrokeWidth(2 * dp);
            float x = mid + 30 * dp * (float) Math.sin(turn * Math.PI / 6), h = y - 30 * dp * (float) Math.cos(turn * Math.PI / 6);
            c.drawLine(mid, y, x, h, p);
            c.drawCircle(x, h, 6 * dp, p);
            c.drawCircle(mid, y, 2.5f * dp, p);
        } else if (style == TimeInput.KEYS) {
            int down = new int[]{0, 6, 2, 9}[Math.round(turn) % 4] - 1;
            for (int i = 0; i < 9; i++) {
                float x = mid + (i % 3 - 1) * 30 * dp, h = y + (i / 3 - 1) * 26 * dp;
                box(c, x, h, 26 * dp, 22 * dp, 8, i == down ? Ui.GOLD : Ui.CARD);
                word(c, "" + (i + 1), x, h, 12, i == down ? Ui.ON : Ui.TEXT);
            }
        } else for (int i = -1; i <= 1; i += 2) {
            float x = mid + i * side;
            int first = i < 0 ? 6 : 30, now = first + (i < 0 ? 0 : (int) Math.floor(turn) % 20);         // only the minutes move
            float go = i < 0 ? 0 : turn - (float) Math.floor(turn);
            if (style == TimeInput.STEPS) {
                box(c, x, y - 28 * dp, 40 * dp, 18 * dp, 9, Ui.CARD);
                box(c, x, y + 28 * dp, 40 * dp, 18 * dp, 9, Ui.CARD);
                word(c, two(first + (i < 0 ? 0 : Math.round(turn) % 20)), x, y, 19, Ui.TEXT);
                word(c, "+", x, y - 28 * dp, 14, Ui.GOLD);
                word(c, "−", x, y + 28 * dp, 14, Ui.GOLD);
            } else {
                if (style == TimeInput.GEAR) {
                    box(c, x, y, 46 * dp, 78 * dp, 8, Ui.CARD);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f * dp);
                    box(c, x, y, 40 * dp, 26 * dp, 6, Ui.GOLD);
                    p.setStyle(Paint.Style.FILL);
                } else {
                    box(c, x, y - 15 * dp, 36 * dp, 1.6f * dp, 0, Ui.GOLD);
                    box(c, x, y + 15 * dp, 36 * dp, 1.6f * dp, 0, Ui.GOLD);
                }
                c.save();
                c.clipRect(x - 24 * dp, y - 38 * dp, x + 24 * dp, y + 38 * dp);
                for (int k = -1; k <= 2; k++) {
                    float off = k - go, near = Math.max(0, 1 - Math.abs(off));
                    word(c, two(now + k), x, y + off * 27 * dp, 12 + 7 * near, near < .5f ? Ui.DIM : style == TimeInput.FLAT ? Ui.GOLD : Ui.TEXT);
                }
                c.restore();
            }
        }
        if (style != TimeInput.DIAL && style != TimeInput.KEYS) word(c, ":", mid, y, 17, Ui.GOLD);
        beat(Beat.SMOOTH);
    }
    private static String two(int n) { return n < 10 ? "0" + n : "" + n; }
}
