package vn.local.sleepspot.ui.widget;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** A small drawing of a TimeInput style, for the tiles in the Look tab. */
public final class PickerSample extends View {
    private final int style;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float dp, mid;

    public PickerSample(Context c, int style) {
        super(c);
        this.style = style;
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Ui.BOLD);
    }

    private void box(Canvas c, float x, float y, float w, float h, float round, int color) {
        p.setColor(color);
        r.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2);
        c.drawRoundRect(r, round * dp, round * dp, p);
    }
    private void word(Canvas c, String s, float x, float y, float size, int color) {
        p.setTextSize(size * dp); p.setColor(color);
        c.drawText(s, x, y - (p.ascent() + p.descent()) / 2, p);
    }

    @Override protected void onDraw(Canvas c) {
        dp = getResources().getDisplayMetrics().density;
        mid = getWidth() / 2f;
        float y = getHeight() / 2f, side = 28 * dp;
        if (style == TimeInput.DIAL) {
            p.setColor(Ui.CARD);
            c.drawCircle(mid, y, 38 * dp, p);
            p.setColor(Ui.DIM);
            for (int i = 0; i < 12; i++) c.drawCircle(mid + 30 * dp * (float) Math.sin(i * Math.PI / 6), y - 30 * dp * (float) Math.cos(i * Math.PI / 6), 1.8f * dp, p);
            p.setColor(Ui.GOLD);
            p.setStrokeWidth(2 * dp);
            float x = mid + 30 * dp * (float) Math.sin(Math.PI / 3), h = y - 30 * dp * (float) Math.cos(Math.PI / 3);
            c.drawLine(mid, y, x, h, p);
            c.drawCircle(x, h, 6 * dp, p);
            c.drawCircle(mid, y, 2.5f * dp, p);
        } else if (style == TimeInput.KEYS) {
            for (int i = 0; i < 9; i++) {
                float x = mid + (i % 3 - 1) * 30 * dp, h = y + (i / 3 - 1) * 26 * dp;
                box(c, x, h, 26 * dp, 22 * dp, 8, Ui.CARD);
                word(c, "" + (i + 1), x, h, 12, Ui.TEXT);
            }
        } else for (int i = -1; i <= 1; i += 2) {
            float x = mid + i * side;
            String now = i < 0 ? "06" : "30", up = i < 0 ? "05" : "29", down = i < 0 ? "07" : "31";
            if (style == TimeInput.STEPS) {
                box(c, x, y - 28 * dp, 40 * dp, 18 * dp, 9, Ui.CARD);
                box(c, x, y + 28 * dp, 40 * dp, 18 * dp, 9, Ui.CARD);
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
                word(c, up, x, y - 27 * dp, 12, Ui.DIM);
                word(c, down, x, y + 27 * dp, 12, Ui.DIM);
            }
            word(c, now, x, y, 19, style == TimeInput.FLAT ? Ui.GOLD : Ui.TEXT);
        }
        if (style != TimeInput.DIAL && style != TimeInput.KEYS) word(c, ":", mid, y, 17, Ui.GOLD);
    }
}
