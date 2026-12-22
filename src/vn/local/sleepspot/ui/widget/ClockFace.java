package vn.local.sleepspot.ui.widget;

import static vn.local.sleepspot.core.Lang.tr;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.*;

/** Shows a time in the style the user picked. Runs by itself unless a fixed time is given. */
public final class ClockFace extends View {
    public static final int THIN = 0, BOLD = 1, LED = 2, FLIP = 3, CLASSIC = 4, MINIMAL = 5, ROMAN = 6, ORBIT = 7;
    public static String[] names() {
        return new String[]{tr("Số mảnh", "Thin digits"), tr("Số đậm", "Bold digits"), tr("Điện tử LED", "LED"),
                tr("Lật số", "Flip clock"), tr("Kim cổ điển", "Classic dial"), tr("Kim tối giản", "Minimal dial"),
                tr("Số La Mã", "Roman dial"), tr("Vòng 24 giờ", "24-hour ring")};
    }
    public static float height(int style) { return style >= CLASSIC ? 224 : style == FLIP ? 112 : style == LED ? 96 : 84; }

    private static final String[] ROMANS = {"XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"};
    private final int style, text, dim, accent, panel;
    private final long fixed;
    private final float dp;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();

    public ClockFace(Context c, int style, long fixed, int text, int dim, int accent, int panel) {
        super(c);
        this.style = style; this.fixed = fixed; this.text = text; this.dim = dim; this.accent = accent; this.panel = panel;
        dp = getResources().getDisplayMetrics().density;
    }

    public int maxHeight;       // 0 = take the height given
    @Override protected void onMeasure(int w, int h) {
        int size = MeasureSpec.getSize(h);
        setMeasuredDimension(MeasureSpec.getSize(w), maxHeight > 0 ? Math.min(size, maxHeight) : size);
    }

    @Override protected void onDraw(Canvas c) {
        Calendar k = Calendar.getInstance();
        if (fixed != 0) k.setTimeInMillis(fixed);
        int h = k.get(Calendar.HOUR_OF_DAY), m = k.get(Calendar.MINUTE), s = k.get(Calendar.SECOND);
        String hm = String.format(Locale.US, "%02d:%02d", h, m);
        setContentDescription(hm);
        float w = getWidth(), ht = getHeight();
        p.setStrokeCap(Paint.Cap.ROUND);
        if (style <= BOLD) digits(c, hm, w / 2, ht / 2, Math.min(ht * .76f, w * .36f), text, style == BOLD ? Typeface.create("sans-serif-black", 0) : Ui.LIGHT);
        else if (style == LED) led(c, h, m, fixed != 0 || s % 2 == 0, w, ht);
        else if (style == FLIP) { flip(c, h, w, ht, -1); flip(c, m, w, ht, 1); }
        else dial(c, h, m, s, hm, w / 2, ht / 2, Math.min(w, ht) / 2 - 3 * dp);
        if (fixed == 0) postInvalidateDelayed(1000 - System.currentTimeMillis() % 1000);
    }

    private void digits(Canvas c, String s, float x, float y, float size, int color, Typeface f) {
        p.setStyle(Paint.Style.FILL); p.setColor(color); p.setTypeface(f); p.setTextSize(size);
        p.setTextAlign(Paint.Align.CENTER); p.setFontFeatureSettings("tnum");
        c.drawText(s, x, y - (p.ascent() + p.descent()) / 2, p);
    }

    private void flip(Canvas c, int v, float w, float h, int side) {
        float ph = h * .92f, pw = Math.min(ph * 1.12f, w * .44f), x = w / 2 + side * (pw / 2 + 5 * dp);
        r.set(x - pw / 2, h / 2 - ph / 2, x + pw / 2, h / 2 + ph / 2);
        p.setStyle(Paint.Style.FILL); p.setColor(panel);
        c.drawRoundRect(r, ph * .13f, ph * .13f, p);
        digits(c, String.format(Locale.US, "%02d", v), x, h / 2, Math.min(ph * .74f, pw * .74f), text, Ui.BOLD);
        p.setColor(0x66000000);
        c.drawRect(r.left, h / 2 - dp, r.right, h / 2 + dp, p);
    }

    private void led(Canvas c, int h, int m, boolean colon, float w, float ht) {
        float dh = Math.min(ht * .8f, w * .3f), dw = dh * .54f, gap = dh * .2f, mid = dh * .3f;
        float x = w / 2 - (4 * dw + 2 * gap + mid) / 2, y = ht / 2 - dh / 2;
        digit(c, h / 10, x, y, dw, dh); x += dw + gap;
        digit(c, h % 10, x, y, dw, dh); x += dw;
        p.setStyle(Paint.Style.FILL); p.setColor(accent); p.setAlpha(colon ? 255 : 40);
        c.drawCircle(x + mid / 2, y + dh * .32f, dh * .055f, p);
        c.drawCircle(x + mid / 2, y + dh * .68f, dh * .055f, p);
        x += mid;
        digit(c, m / 10, x, y, dw, dh); x += dw + gap;
        digit(c, m % 10, x, y, dw, dh);
    }

    /** Bits: 0 top, 1 upper left, 2 upper right, 3 middle, 4 lower left, 5 lower right, 6 bottom. */
    private void digit(Canvas c, int v, float x, float y, float w, float h) {
        boolean[] on = new boolean[7];
        int[][] lit = {{0,1,2,4,5,6}, {2,5}, {0,2,3,4,6}, {0,2,3,5,6}, {1,2,3,5}, {0,1,3,5,6}, {0,1,3,4,5,6}, {0,2,5}, {0,1,2,3,4,5,6}, {0,1,2,3,5,6}};
        for (int i : lit[v]) on[i] = true;
        float t = h * .1f, g = t * .62f, mid = h / 2;
        float[][] seg = {{g, 0, w - g, 0}, {0, g, 0, mid - g}, {w, g, w, mid - g}, {g, mid, w - g, mid},
                {0, mid + g, 0, h - g}, {w, mid + g, w, h - g}, {g, h, w - g, h}};
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(t); p.setColor(accent);
        for (int i = 0; i < 7; i++) {
            p.setAlpha(on[i] ? 255 : 26);
            c.drawLine(x + seg[i][0], y + seg[i][1], x + seg[i][2], y + seg[i][3], p);
        }
        p.setAlpha(255);
    }

    private void dial(Canvas c, int h, int m, int s, String hm, float x, float y, float R) {
        p.setStyle(Paint.Style.FILL); p.setColor(panel);
        c.drawCircle(x, y, R, p);
        p.setStyle(Paint.Style.STROKE);
        if (style == ORBIT) {
            float w = R * .09f, day = (h * 60 + m) / 1440f * 360;
            r.set(x - R + w, y - R + w, x + R - w, y + R - w);
            p.setStrokeWidth(w); p.setColor(dim); p.setAlpha(60);
            c.drawArc(r, 0, 360, false, p);
            p.setColor(accent);
            c.drawArc(r, -90, Math.max(1, day), false, p);
            digits(c, hm, x, y, R * .52f, text, Ui.LIGHT);
            for (int i = 0; i < 4; i++) {
                double a = Math.toRadians(i * 90);
                digits(c, String.valueOf(i * 6), x + (float) Math.sin(a) * R * .74f, y - (float) Math.cos(a) * R * .74f, R * .12f, dim, Ui.BOLD);
            }
            return;
        }
        if (style != MINIMAL) {
            p.setStrokeWidth(R * .018f); p.setColor(accent); p.setAlpha(150);
            c.drawCircle(x, y, R - R * .01f, p);
        }
        for (int i = 0; i < 60; i++) {
            boolean big = i % 5 == 0;
            if (!big && style != CLASSIC) continue;
            if (style == MINIMAL && i % 15 != 0) continue;
            p.setStyle(Paint.Style.STROKE); p.setColor(big ? text : dim); p.setStrokeWidth(R * (big ? .025f : .01f));
            double a = Math.toRadians(i * 6);
            float sin = (float) Math.sin(a), cos = (float) Math.cos(a), in = R * (big ? .87f : .91f), out = R * .94f;
            c.drawLine(x + sin * in, y - cos * in, x + sin * out, y - cos * out, p);
        }
        if (style != MINIMAL) for (int i = 0; i < 12; i++) {
            double a = Math.toRadians(i * 30);
            digits(c, style == ROMAN ? ROMANS[i] : String.valueOf(i == 0 ? 12 : i), x + (float) Math.sin(a) * R * .72f,
                    y - (float) Math.cos(a) * R * .72f, R * (style == ROMAN ? .13f : .17f), text,
                    style == ROMAN ? Typeface.create(Typeface.SERIF, Typeface.BOLD) : Ui.BOLD);
        }
        // a dial alone cannot tell 6 in the morning from 6 in the evening
        boolean low = h % 12 >= 4 && h % 12 < 9;      // keep it clear of the hour hand
        digits(c, hm, x, y + R * (low ? -.4f : .4f), R * .15f, dim, Ui.BOLD);
        hand(c, x, y, (h % 12 + m / 60f) * 30, R * .48f, R * .055f, text);
        hand(c, x, y, (m + (fixed == 0 ? s / 60f : 0)) * 6, R * .72f, R * .035f, text);
        if (fixed == 0) hand(c, x, y, s * 6, R * .8f, R * .014f, accent);
        p.setStyle(Paint.Style.FILL); p.setColor(accent);
        c.drawCircle(x, y, R * .05f, p);
    }

    private void hand(Canvas c, float x, float y, float deg, float len, float width, int color) {
        double a = Math.toRadians(deg);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(width); p.setColor(color);
        c.drawLine(x - (float) Math.sin(a) * len * .14f, y + (float) Math.cos(a) * len * .14f,
                x + (float) Math.sin(a) * len, y - (float) Math.cos(a) * len, p);
    }
}
