package vn.local.sleepspot.ui.widget;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.util.Random;

/** Faint white decoration; the kinds are in the order of Ui.patterns(). */
public final class Pattern extends Drawable {
    private final int kind;
    private final float dp, radius;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip = new Path();

    public Pattern(int kind, float dp, float radius) { this.kind = kind; this.dp = dp; this.radius = radius; p.setColor(Color.WHITE); }

    @Override public void draw(Canvas c) {
        if (kind == 0) return;
        Rect b = getBounds();
        clip.reset();
        clip.addRoundRect(new RectF(b), radius, radius, Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        c.translate(b.left, b.top);
        float w = b.width(), h = b.height();
        p.setStyle(Paint.Style.FILL);
        if (kind == 1) {
            Random r = new Random(7);     // fixed seed: the same sky every time
            int n = Math.round(w / dp / 7);
            for (int i = 0; i < n; i++) {
                p.setAlpha(30 + r.nextInt(70));
                float x = r.nextFloat() * w, y = r.nextFloat() * h, s = (0.7f + r.nextFloat() * 1.1f) * dp;
                if (i % 6 == 0) sparkle(c, x, y, s * 3.2f); else c.drawCircle(x, y, s, p);
            }
        } else if (kind == 2) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f * dp); p.setAlpha(34);
            for (float y = 6 * dp; y < h + 12 * dp; y += 13 * dp) {
                Path q = new Path();
                q.moveTo(0, y);
                for (float x = 0; x < w; x += 44 * dp) { q.rQuadTo(11 * dp, -9 * dp, 22 * dp, 0); q.rQuadTo(11 * dp, 9 * dp, 22 * dp, 0); }
                c.drawPath(q, p);
            }
        } else if (kind == 3) {
            p.setAlpha(32);
            int row = 0;
            for (float y = 8 * dp; y < h; y += 14 * dp, row++)
                for (float x = (row % 2 == 0 ? 8 : 15) * dp; x < w; x += 14 * dp) c.drawCircle(x, y, 2 * dp, p);
        } else more(c, w, h);
        c.restore();
    }

    private interface Spot { void at(float x, float y, int i); }

    /** Staggered rows, so shapes do not line up in columns. */
    private void spread(float w, float h, float gapX, float gapY, Spot s) {
        int row = 0, i = 0;
        for (float y = gapY * .5f; y < h + gapY * .5f; y += gapY, row++)
            for (float x = gapX * (row % 2 == 0 ? .35f : .85f); x < w + gapX * .5f; x += gapX) s.at(x, y, i++);
    }

    private void line(float width, int alpha) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(width * dp); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); p.setAlpha(alpha); }

    private void more(Canvas c, float w, float h) {
        Random r = new Random(11);
        Path q = new Path();
        switch (kind) {
            case 4: // clouds
                p.setAlpha(30);
                spread(w, h, 78 * dp, 34 * dp, (x, y, i) -> {
                    float s = (i % 3 == 0 ? 1.15f : .85f) * dp;
                    Path k = new Path();
                    k.addRoundRect(new RectF(x - 17 * s, y - 1 * s, x + 17 * s, y + 9 * s), 5 * s, 5 * s, Path.Direction.CW);
                    for (float[] o : new float[][]{{-7, 0, 7}, {4, -3, 9}}) {
                        Path b = new Path();
                        b.addCircle(x + o[0] * s, y + o[1] * s, o[2] * s, Path.Direction.CW);
                        k.op(b, Path.Op.UNION);
                    }
                    c.drawPath(k, p);
                });
                break;
            case 5: // moons
                p.setAlpha(42);
                spread(w, h, 46 * dp, 30 * dp, (x, y, i) -> {
                    if (i % 3 == 2) { c.drawCircle(x, y, 1.3f * dp, p); return; }
                    Path k = new Path(), b = new Path();
                    k.addCircle(x, y, 8 * dp, Path.Direction.CW);
                    b.addCircle(x + 4 * dp, y - 3 * dp, 7 * dp, Path.Direction.CW);
                    k.op(b, Path.Op.DIFFERENCE);
                    c.drawPath(k, p);
                });
                break;
            case 6: // rain
                line(1.4f, 46);
                for (int i = 0, n = Math.min(260, Math.round(w * h / dp / dp / 330)); i < n; i++) {
                    float x = r.nextFloat() * w, y = r.nextFloat() * h, s = (7 + r.nextInt(8)) * dp;
                    c.drawLine(x, y, x - s * .35f, y + s, p);
                }
                break;
            case 7: // bubbles
                for (int i = 0, n = Math.min(70, Math.round(w * h / dp / dp / 1100)); i < n; i++) {
                    float x = r.nextFloat() * w, y = r.nextFloat() * h, s = (4 + r.nextInt(15)) * dp;
                    p.setStyle(Paint.Style.FILL); p.setAlpha(16); c.drawCircle(x, y, s, p);
                    line(1.1f, 48); c.drawCircle(x, y, s, p);
                }
                break;
            case 8: // zigzag
                line(1.6f, 34);
                for (float y = 8 * dp; y < h + 10 * dp; y += 14 * dp) {
                    q.moveTo(0, y);
                    for (float x = 0; x < w; x += 20 * dp) { q.lineTo(x + 10 * dp, y - 8 * dp); q.lineTo(x + 20 * dp, y); }
                }
                c.drawPath(q, p);
                break;
            case 9: // triangles
                line(1.3f, 44);
                spread(w, h, 36 * dp, 27 * dp, (x, y, i) -> {
                    c.save();
                    c.rotate(i * 47, x, y);
                    Path k = new Path();
                    k.moveTo(x, y - 7 * dp); k.lineTo(x + 6 * dp, y + 4 * dp); k.lineTo(x - 6 * dp, y + 4 * dp); k.close();
                    c.drawPath(k, p);
                    c.restore();
                });
                break;
            case 10: // grid
                line(1, 28);
                for (float x = 16 * dp; x < w; x += 16 * dp) c.drawLine(x, 0, x, h, p);
                for (float y = 16 * dp; y < h; y += 16 * dp) c.drawLine(0, y, w, y, p);
                break;
            case 11: // hearts
                p.setAlpha(38);
                spread(w, h, 40 * dp, 28 * dp, (x, y, i) -> {
                    float s = (i % 3 == 0 ? 7.5f : 5) * dp;
                    Path k = new Path();
                    k.moveTo(x, y + s);
                    k.cubicTo(x - 2 * s, y - .3f * s, x - .9f * s, y - 1.5f * s, x, y - .45f * s);
                    k.cubicTo(x + .9f * s, y - 1.5f * s, x + 2 * s, y - .3f * s, x, y + s);
                    c.drawPath(k, p);
                });
                break;
            case 12: // shooting stars
                for (int i = 0, n = Math.min(14, Math.round(w * h / dp / dp / 1500) + 2); i < n; i++) {
                    float x = r.nextFloat() * w, y = r.nextFloat() * h, s = (22 + r.nextInt(26)) * dp;
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f * dp); p.setAlpha(255);
                    p.setShader(new LinearGradient(x, y, x + s, y - s * .5f, 0x78FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                    c.drawLine(x, y, x + s, y - s * .5f, p);
                    p.setShader(null); p.setStyle(Paint.Style.FILL); p.setAlpha(120);
                    c.drawCircle(x, y, 1.9f * dp, p);
                }
                break;
            default: // mountains, three ranges from back to front
                p.setAlpha(24);
                for (int k = 0; k < 3; k++) {
                    float base = Math.min(h, 90 * dp), y = h - base * (.62f - k * .2f), step = (46 - k * 8) * dp;
                    q.reset();
                    q.moveTo(0, h); q.lineTo(0, y);
                    for (float x = 0; x < w; x += step) { q.lineTo(x + step * .5f, y - base * (.12f + r.nextFloat() * .22f)); q.lineTo(x + step, y); }
                    q.lineTo(w + step, h); q.close();
                    c.drawPath(q, p);
                }
        }
    }

    private void sparkle(Canvas c, float x, float y, float s) {
        Path q = new Path();
        q.moveTo(x, y - s); q.quadTo(x, y, x + s, y); q.quadTo(x, y, x, y + s); q.quadTo(x, y, x - s, y); q.quadTo(x, y, x, y - s);
        c.drawPath(q, p);
    }

    @Override public void setAlpha(int a) {}
    @Override public void setColorFilter(ColorFilter f) {}
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
