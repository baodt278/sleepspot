package vn.local.sleepspot.ui.widget;

import static vn.local.sleepspot.core.Lang.tr;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.*;

/** Shows a time in the style the user picked. Runs by itself unless a fixed time is given; hands and digits glide either way. */
public final class ClockFace extends View {
    public static final int THIN = 0, BOLD = 1, LED = 2, FLIP = 3, CLASSIC = 4, MINIMAL = 5, ROMAN = 6, ORBIT = 7,
            OUTLINE = 8, NEON = 9, STACKED = 10, DOTS = 11, RINGS = 12, SKY = 13, TICKS = 14, DRUMS = 15;
    public static String[] names() {
        return new String[]{tr("clock.thin_digits"), tr("clock.bold_digits"), tr("clock.led"),
                tr("clock.flip_clock"), tr("clock.classic_dial"), tr("clock.minimal_dial"),
                tr("clock.roman_dial"), tr("clock.24_hour_ring"), tr("clock.outline"), tr("clock.neon"), tr("clock.stacked"), tr("clock.dots"),
                tr("clock.rings"), tr("clock.sky"), tr("clock.ticks"), tr("clock.drums")};
    }
    private static final int[] HEIGHTS = {84, 84, 96, 112, 224, 224, 224, 224, 84, 92, 190, 96, 224, 176, 224, 112};
    public static float height(int style) { return HEIGHTS[style]; }

    private static final String[] ROMANS = {"XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"};
    /** Rows of 5 dots from top to bottom, the left dot is the highest bit. */
    private static final int[][] MATRIX = {{14,17,19,21,25,17,14}, {4,12,4,4,4,4,14}, {14,17,1,2,4,8,31}, {31,2,4,2,1,17,14}, {2,6,10,18,31,2,2},
            {31,16,30,1,1,17,14}, {6,8,16,30,17,17,14}, {31,1,2,4,8,8,8}, {14,17,17,14,17,17,14}, {14,17,17,15,1,2,12}};
    private static final Typeface HEAVY = Typeface.create("sans-serif-black", 0), SERIF = Typeface.create(Typeface.SERIF, Typeface.BOLD);
    private static final float CHANGE = 550;        // ms that new digits take to come in
    private final int style, text, dim, accent, panel;
    private final long fixed;
    private final float dp;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Beat beat = new Beat();
    private String shown = "", before = "";     // "0630"
    private long since;
    private float go;                           // 0..1, how far the new digits have come in

    public ClockFace(Context c, int style, long fixed, int text, int dim, int accent, int panel) {
        super(c);
        this.style = style; this.fixed = fixed; this.text = text; this.dim = dim; this.accent = accent; this.panel = panel;
        dp = getResources().getDisplayMetrics().density;
    }

    public boolean sample;      // a minute passes every three seconds, to show how it changes
    public int maxHeight;       // 0 = take the height given
    @Override protected void onMeasure(int w, int h) {
        int size = MeasureSpec.getSize(h);
        setMeasuredDimension(MeasureSpec.getSize(w), maxHeight > 0 ? Math.min(size, maxHeight) : size);
    }

    @Override protected void onDraw(Canvas c) {
        long real = System.currentTimeMillis();
        Calendar k = Calendar.getInstance();
        float s = k.get(Calendar.SECOND) + (Beat.on() ? k.get(Calendar.MILLISECOND) / 1000f : 0);
        if (fixed != 0) k.setTimeInMillis(fixed);
        if (sample && Beat.on()) k.add(Calendar.MINUTE, (int) (real / 3000 % 20));
        int h = k.get(Calendar.HOUR_OF_DAY), m = k.get(Calendar.MINUTE);
        String now = String.format(Locale.US, "%02d%02d", h, m);
        if (!now.equals(shown)) {
            before = shown.isEmpty() ? now : shown;
            shown = now;
            since = real;
            setContentDescription(now.substring(0, 2) + ":" + now.substring(2));
        }
        go = !Beat.on() ? 1 : Beat.ease((real - since) / CHANGE);
        float w = getWidth(), ht = getHeight(), x = w / 2, y = ht / 2, size = Math.min(ht * .76f, w * .36f), R = Math.min(w, ht) / 2 - 3 * dp;
        p.setStrokeCap(Paint.Cap.ROUND);
        switch (style) {
            case THIN: time(c, x, y, size, text, Ui.LIGHT, s); break;
            case BOLD: time(c, x, y, size, text, HEAVY, s); break;
            case OUTLINE:
                p.setStrokeWidth(size * .028f); p.setStrokeJoin(Paint.Join.ROUND);
                time(c, x, y, size, text, HEAVY, s);
                break;
            case NEON: neon(c, x, y, size, s); break;
            case STACKED: stacked(c, x, y, Math.min(ht * .56f, w * .6f)); break;
            case DRUMS: drums(c, x, y, Math.min(ht * .8f, w * .27f)); break;
            case LED: led(c, h, m, colon(s), w, ht); break;
            case DOTS: dots(c, w, ht, s); break;
            case FLIP: flip(c, 0, w, ht, -1); flip(c, 2, w, ht, 1); break;
            case RINGS: rings(c, h, m, s, x, y, R); break;
            case TICKS: ticks(c, s, x, y, R); break;
            case SKY: sky(c, h, m, x, w, ht, s); break;
            default: dial(c, h, m, s, x, y, R);
        }
        p.setStyle(Paint.Style.FILL);
        if (Beat.on()) beat.next(this, Beat.SMOOTH); else if (fixed == 0) postInvalidateDelayed(1000 - real % 1000);
    }

    /** The colon breathes once in two seconds. */
    private static float colon(float s) { return Beat.on() ? .3f + .7f * (.5f + .5f * (float) Math.cos(s * Math.PI)) : 1; }

    private void digits(Canvas c, String s, float x, float y, float size, int color, Typeface f) {
        p.setStyle(Paint.Style.FILL); font(size, color, f);
        c.drawText(s, x, y - (p.ascent() + p.descent()) / 2, p);
    }
    private void font(float size, int color, Typeface f) {
        p.setColor(color); p.setTypeface(f); p.setTextSize(size);
        p.setTextAlign(Paint.Align.CENTER); p.setFontFeatureSettings("tnum");
    }

    /** One of the four digits; while it changes the old one leaves upwards and the new one follows. */
    private void digit(Canvas c, int i, float x, float y, float size) {
        String now = shown.substring(i, i + 1), old = before.substring(i, i + 1);
        float base = y - (p.ascent() + p.descent()) / 2;
        if (go >= 1 || now.equals(old)) { c.drawText(now, x, base, p); return; }
        int alpha = p.getAlpha();
        p.setAlpha(Math.round(alpha * (1 - go)));
        c.drawText(old, x, base - size * .5f * go, p);
        p.setAlpha(Math.round(alpha * go));
        c.drawText(now, x, base + size * .5f * (1 - go), p);
        p.setAlpha(alpha);
    }
    /** 06:30 around x, y; the outlined style draws only the edges. */
    private void time(Canvas c, float x, float y, float size, int color, Typeface f, float s) {
        p.setStyle(style == OUTLINE ? Paint.Style.STROKE : Paint.Style.FILL);
        font(size, color, f);
        float one = p.measureText("0"), mid = p.measureText(":");
        for (int i = 0; i < 4; i++) digit(c, i, x + (i - 1.5f) * one + (i < 2 ? -mid : mid) / 2, y, size);
        int alpha = p.getAlpha();
        p.setAlpha(Math.round(alpha * colon(s)));
        c.drawText(":", x, y - (p.ascent() + p.descent()) / 2 - size * .04f, p);
        p.setAlpha(alpha);
    }

    /** Tubes that glow, now a little more, now a little less. */
    private void neon(Canvas c, float x, float y, float size, float s) {
        float on = .5f + .5f * Beat.sin(Beat.time() * 1.9f);
        p.setShadowLayer(size * .18f, 0, 0, accent & 0xFFFFFF | Math.round(120 + 135 * on) << 24);     // the same width each time: a new one would have to be blurred again
        time(c, x, y, size, accent, Ui.LIGHT, s);
        p.clearShadowLayer();
        time(c, x, y, size, (0xCC << 24) | 0xFFFFFF, Ui.LIGHT, s);
    }

    private void stacked(Canvas c, float x, float y, float size) {
        p.setStyle(Paint.Style.FILL);
        for (int row = 0; row < 2; row++) {
            font(size, row == 0 ? text : accent, HEAVY);
            float one = p.measureText("0") * .97f;
            for (int i = 0; i < 2; i++) digit(c, row * 2 + i, x + (i - .5f) * one, y + (row - .5f) * size * .82f, size);
        }
    }

    /** Four drums; the numbers before and after can just be seen. */
    private void drums(Canvas c, float x, float y, float high) {
        float wide = high * .72f, gap = high * .1f, size = high * .62f;
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 4; i++) {
            float at = x + (i - 1.5f) * (wide + gap) + (i < 2 ? -gap : gap);
            r.set(at - wide / 2, y - high / 2, at + wide / 2, y + high / 2);
            p.setColor(panel);
            c.drawRoundRect(r, high * .12f, high * .12f, p);
            c.save();
            c.clipRect(r);
            int now = shown.charAt(i) - '0', old = before.charAt(i) - '0', full = i == 2 ? 6 : i == 0 ? 3 : 10;
            float part = now == old ? 1 : go;
            font(size, text, Ui.BOLD);
            float base = y - (p.ascent() + p.descent()) / 2;
            for (int n = -2; n <= 1; n++) {
                float off = n + 1 - part;
                String v = n == -1 ? "" + old : n == 0 ? "" + now : "" + (n < 0 ? (old + full - 1) % full : (now + 1) % full);
                if (part >= 1 && n == -1) v = "" + (now + full - 1) % full;
                p.setAlpha(Math.round(255 * Math.max(.16f, 1 - 1.1f * Math.abs(off))));
                c.drawText(v, at, base + off * size * .95f, p);
            }
            c.restore();
        }
        p.setColor(accent);
        c.drawCircle(x, y - high * .15f, high * .035f, p);
        c.drawCircle(x, y + high * .15f, high * .035f, p);
    }

    /** A board of lamps with a light running over it. */
    private void dots(Canvas c, float w, float h, float s) {
        float u = Math.min(w / 27, h / 8.2f), left = w / 2 - 12 * u, top = h / 2 - 3 * u, shine = Beat.part(Beat.time() / 4) * 60 - 10;
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 4; i++) {
            int col = i * 6 + (i > 1 ? 2 : 0);
            int[] now = MATRIX[shown.charAt(i) - '0'], old = MATRIX[before.charAt(i) - '0'];
            for (int y = 0; y < 7; y++) for (int x = 0; x < 5; x++) {
                float on = (now[y] >> 4 - x & 1) * go + (old[y] >> 4 - x & 1) * (1 - go), near = Math.max(0, 1 - Math.abs(col + x + y * .5f - shine) / 5);
                p.setColor(accent);
                p.setAlpha(Math.round(28 + (177 + 50 * near) * on));
                c.drawCircle(left + (col + x) * u, top + y * u, u * (.36f + .05f * on * near), p);
            }
        }
        for (int y = 2; y <= 4; y += 2) { p.setColor(accent); p.setAlpha(Math.round(255 * colon(s))); c.drawCircle(left + 12 * u, top + y * u, u * .4f, p); }
        p.setAlpha(255);
    }

    /** Hours, minutes and seconds as three rings that fill up. */
    private void rings(Canvas c, int h, int m, float s, float x, float y, float R) {
        float[] part = {(h % 12 * 60 + m) / 720f, (m * 60 + s) / 3600f, s / 60};
        int[] color = {accent, text, dim};
        float w = R * .095f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        for (int i = 0; i < 3; i++) {
            float at = R - w / 2 - i * w * 1.45f;
            r.set(x - at, y - at, x + at, y + at);
            p.setColor(color[i]); p.setAlpha(38);
            c.drawArc(r, 0, 360, false, p);
            p.setAlpha(255);
            c.drawArc(r, -90, Math.max(.5f, part[i] * 360), false, p);
        }
        time(c, x, y, R * .42f, text, Ui.LIGHT, s);
    }

    /** Sixty marks light up one by one with the seconds. */
    private void ticks(Canvas c, float s, float x, float y, float R) {
        p.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < 60; i++) {
            float back = s - i, on = back < 0 ? 0 : Math.min(1, back * 2) * (.45f + .55f * Math.max(0, 1 - back / 14));
            double a = Math.toRadians(i * 6);
            float sin = (float) Math.sin(a), cos = (float) Math.cos(a), in = R * (i % 5 == 0 ? .83f : .88f) - R * .03f * Math.max(0, 1 - Math.abs(back) / 2);
            p.setStrokeWidth(R * .022f);
            p.setColor(on > 0 ? accent : dim);
            p.setAlpha(Math.round(on > 0 ? 60 + 195 * on : 60));
            c.drawLine(x + sin * in, y - cos * in, x + sin * R * .97f, y - cos * R * .97f, p);
        }
        p.setAlpha(255);
        time(c, x, y, R * .54f, text, Ui.LIGHT, s);
    }

    /** The sun by day and the moon by night on their way from left to right. */
    private void sky(Canvas c, int h, int m, float x, float w, float ht, float s) {
        float R = Math.min(w * .42f, ht * .74f), y = ht * .88f, t = Beat.time();
        int now = h * 60 + m;
        boolean day = now >= 360 && now < 1080;
        double a = Math.PI * (1 - ((now + 1440 - (day ? 360 : 1080)) % 1440) / 720.0);
        float sx = x + R * (float) Math.cos(a), sy = y - R * (float) Math.sin(a), z = R * .105f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.6f * dp);
        p.setColor(dim); p.setAlpha(90);
        r.set(x - R, y - R, x + R, y + R);
        c.drawArc(r, 180, 180, false, p);
        c.drawLine(x - R * 1.13f, y, x + R * 1.13f, y, p);
        p.setStyle(Paint.Style.FILL);
        if (!day) for (int i = 0; i < 9; i++) {
            p.setColor(text);
            p.setAlpha(Math.round(40 + 130 * (.5f + .5f * Beat.sin(t * (1 + .2f * i) + i * 2))));
            double q = Math.PI * Beat.part(i * .618f + .1f);
            float far = R * (.72f + .2f * Beat.part(i * .37f));
            c.drawCircle(x + far * (float) Math.cos(q), y - far * (float) Math.sin(q), 1.3f * dp, p);
        }
        p.setColor(accent);
        float glow = .5f + .5f * Beat.sin(t * 1.4f);
        p.setAlpha(Math.round(28 + 26 * glow));
        c.drawCircle(sx, sy, z * (1.7f + .25f * glow), p);
        p.setAlpha(255);
        if (day) {
            c.drawCircle(sx, sy, z, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(z * .2f);
            for (int i = 0; i < 8; i++) { double q = i * Math.PI / 4 + t * .25f; float cos = (float) Math.cos(q), sin = (float) Math.sin(q); c.drawLine(sx + cos * z * 1.35f, sy + sin * z * 1.35f, sx + cos * z * 1.75f, sy + sin * z * 1.75f, p); }
        } else {
            moon.reset(); bite.reset();
            moon.addCircle(sx, sy, z * 1.15f, Path.Direction.CW);
            bite.addCircle(sx + z * .55f, sy - z * .35f, z, Path.Direction.CW);
            moon.op(bite, Path.Op.DIFFERENCE);
            c.drawPath(moon, p);
        }
        time(c, x, y - R * .38f, R * .4f, text, Ui.LIGHT, s);
    }
    private final Path moon = new Path(), bite = new Path();

    /** Two flaps; the upper half of the old number falls and turns into the lower half of the new one. from: the first of its two digits. */
    private void flip(Canvas c, int from, float w, float h, int side) {
        float ph = h * .92f, pw = Math.min(ph * 1.12f, w * .44f), x = w / 2 + side * (pw / 2 + 5 * dp), y = h / 2, size = Math.min(ph * .74f, pw * .74f);
        String now = shown.substring(from, from + 2), old = before.substring(from, from + 2);
        float part = now.equals(old) ? 1 : go;
        half(c, now, x, y, pw, ph, size, true, 1);
        half(c, part < 1 ? old : now, x, y, pw, ph, size, false, 1);
        if (part < .5f) half(c, old, x, y, pw, ph, size, true, 1 - 2 * part);
        else if (part < 1) half(c, now, x, y, pw, ph, size, false, 2 * part - 1);
        p.setStyle(Paint.Style.FILL); p.setColor(0x66000000);
        c.drawRect(x - pw / 2, y - dp, x + pw / 2, y + dp, p);
    }
    /** open: 1 = lies flat, 0 = seen from its edge. */
    private void half(Canvas c, String s, float x, float y, float pw, float ph, float size, boolean upper, float open) {
        c.save();
        c.scale(1, Math.max(.01f, open), x, y);
        if (upper) c.clipRect(x - pw / 2, y - ph / 2, x + pw / 2, y); else c.clipRect(x - pw / 2, y, x + pw / 2, y + ph / 2);
        r.set(x - pw / 2, y - ph / 2, x + pw / 2, y + ph / 2);
        p.setStyle(Paint.Style.FILL); p.setColor(panel);
        c.drawRoundRect(r, ph * .13f, ph * .13f, p);
        digits(c, s, x, y, size, text, Ui.BOLD);
        c.restore();
    }

    private void led(Canvas c, int h, int m, float colon, float w, float ht) {
        float dh = Math.min(ht * .8f, w * .3f), dw = dh * .54f, gap = dh * .2f, mid = dh * .3f;
        float x = w / 2 - (4 * dw + 2 * gap + mid) / 2, y = ht / 2 - dh / 2;
        digit(c, h / 10, x, y, dw, dh); x += dw + gap;
        digit(c, h % 10, x, y, dw, dh); x += dw;
        p.setStyle(Paint.Style.FILL); p.setColor(accent); p.setAlpha(Math.round(255 * colon));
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

    private void dial(Canvas c, int h, int m, float s, float x, float y, float R) {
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
            double at = Math.toRadians(day), on = Math.toRadians(s * 6);           // a light at the end, and a small one that goes round once a minute
            float glow = .5f + .5f * Beat.sin(Beat.time() * 1.8f), far = R - w;
            p.setStyle(Paint.Style.FILL);
            p.setAlpha(Math.round(40 + 50 * glow));
            c.drawCircle(x + far * (float) Math.sin(at), y - far * (float) Math.cos(at), w * (.8f + .25f * glow), p);
            p.setAlpha(230);
            c.drawCircle(x + R * .84f * (float) Math.sin(on), y - R * .84f * (float) Math.cos(on), R * .018f, p);
            time(c, x, y, R * .52f, text, Ui.LIGHT, s);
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
                    style == ROMAN ? SERIF : Ui.BOLD);
        }
        // a dial alone cannot tell 6 in the morning from 6 in the evening
        boolean low = h % 12 >= 4 && h % 12 < 9;      // keep it clear of the hour hand
        digits(c, shown.substring(0, 2) + ":" + shown.substring(2), x, y + R * (low ? -.4f : .4f), R * .15f, dim, Ui.BOLD);
        hand(c, x, y, (h % 12 + m / 60f) * 30, R * .48f, R * .055f, text);
        hand(c, x, y, (m + (fixed == 0 ? s / 60 : 0)) * 6, R * .72f, R * .035f, text);
        hand(c, x, y, s * 6, R * .8f, R * .014f, accent);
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
