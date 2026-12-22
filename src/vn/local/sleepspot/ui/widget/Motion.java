package vn.local.sleepspot.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.*;

/**
 * A moving background in faint white, to lie over a gradient. Where everything is depends only on the clock, so nothing has
 * to be remembered between two pictures. Stands still when animations are turned off on the phone.
 */
public final class Motion extends View {
    /** Saved on people's phones, and the names of the texts motion.<id>. "weather" is replaced by the scene that fits the sky. */
    private static final String[] IDS = {"weather", "stars", "meteors", "rain", "snow", "clouds", "bubbles", "fireflies", "waves", "aurora"};
    public static List<String> all() { return Arrays.asList(IDS); }

    private static final int MOST = 140;
    private static final float TURN = (float) (2 * Math.PI);
    private final float dp = getResources().getDisplayMetrics().density, radius;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] a = new float[MOST], b = new float[MOST], s = new float[MOST], q = new float[MOST];       // 0..1, always the same
    private final Path path = new Path(), clip = new Path();
    private final RectF r = new RectF();
    private String scene;
    private float w, h;
    private int glowing;

    /** scene is one of the ids above, or "sun", "mist" and "storm", which only the weather brings. */
    public Motion(Context c, String scene, float radius) {
        super(c);
        this.scene = scene; this.radius = radius * dp;
        Random x = new Random(7);
        for (int i = 0; i < MOST; i++) { a[i] = x.nextFloat(); b[i] = x.nextFloat(); s[i] = x.nextFloat(); q[i] = x.nextFloat(); }
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    public void scene(String to) { if (!to.equals(scene)) { scene = to; invalidate(); } }

    @Override protected void onDraw(Canvas c) {
        w = getWidth(); h = getHeight();
        boolean moves = ValueAnimator.areAnimatorsEnabled();
        float t = moves ? (SystemClock.uptimeMillis() % 3_600_000) / 1000f : 20;
        c.save();
        if (radius > 0) { clip.reset(); clip.addRoundRect(0, 0, w, h, radius, radius, Path.Direction.CW); c.clipPath(clip); }
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(Color.WHITE); p.setStrokeCap(Paint.Cap.ROUND);
        switch (scene) {
            case "stars": stars(c, t, 1500); break;
            case "meteors": stars(c, t, 4000); meteors(c, t); break;
            case "rain": rain(c, t); break;
            case "storm": rain(c, t); lightning(c, t); break;
            case "snow": snow(c, t); break;
            case "clouds": clouds(c, t); break;
            case "bubbles": bubbles(c, t); break;
            case "fireflies": fireflies(c, t); break;
            case "waves": waves(c, t); break;
            case "aurora": aurora(c, t); break;
            case "sun": sun(c, t); break;
            case "mist": mist(c, t); break;
            default: break;
        }
        c.restore();
        if (moves && isShown()) postInvalidateOnAnimation();
    }

    /** So many for every piece of the screen of this many square dp, but at least a few. */
    private int count(float each) { return Math.max(6, Math.min(MOST, Math.round(w * h / dp / dp / each))); }
    private static float part(float x) { return x - (float) Math.floor(x); }
    private static float sin(float x) { return (float) Math.sin(x); }

    private void stars(Canvas c, float t, float each) {
        for (int i = 0, n = count(each); i < n; i++) {
            p.setAlpha(Math.round(35 + 165 * (.5f + .5f * sin(t * (.5f + 1.6f * q[i]) + a[i] * 40))));
            c.drawCircle(a[i] * w, b[i] * h, (.6f + 1.3f * s[i] * s[i]) * dp, p);
        }
    }
    private void meteors(Canvas c, float t) {
        p.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < 4; i++) {
            float every = 4 + 4 * s[i], turn = t / every + q[i], go = part(turn) * every / 1.1f;       // 1.1 s across, then a rest
            if (go > 1) continue;
            float seed = part((float) Math.floor(turn) * .37f + a[i]), len = (40 + 60 * s[i]) * dp, far = Math.min(w, h) * .9f;
            float x = w * (.35f + .75f * seed) - far * go, y = h * .45f * part(seed * 7) + far * .5f * go;
            p.setStrokeWidth(1.8f * dp);
            p.setColor(Color.WHITE);
            p.setAlpha(Math.round(200 * sin(go * TURN / 2)));
            p.setShader(new LinearGradient(x, y, x + len, y - len * .5f, Color.WHITE, 0x00FFFFFF, Shader.TileMode.CLAMP));
            c.drawLine(x, y, x + len, y - len * .5f, p);
            p.setShader(null);
        }
    }
    private void rain(Canvas c, float t) {
        p.setStyle(Paint.Style.STROKE);
        for (int i = 0, n = count(900); i < n; i++) {
            float len = (9 + 13 * s[i]) * dp, y = part(b[i] + t * (260 + 200 * s[i]) * dp / (h + len)) * (h + len) - len, x = a[i] * (w + h * .2f) - (y + len) * .2f;
            p.setStrokeWidth((1 + .7f * s[i]) * dp);
            p.setAlpha(Math.round(45 + 65 * s[i]));
            c.drawLine(x, y, x - len * .2f, y + len, p);
        }
    }
    /** One soft glow every few seconds, never a hard flicker. */
    private void lightning(Canvas c, float t) {
        float x = part(t / 7) * 7;
        if (x > .9f) return;
        p.setStyle(Paint.Style.FILL);
        p.setAlpha(Math.round(46 * sin(x / .9f * TURN / 2)));
        c.drawRect(0, 0, w, h, p);
    }
    private void snow(Canvas c, float t) {
        for (int i = 0, n = count(1900); i < n; i++) {
            float size = (1.3f + 2.4f * s[i]) * dp, y = part(b[i] + t * (18 + 26 * s[i]) * dp / (h + 2 * size)) * (h + 2 * size) - size;
            p.setAlpha(Math.round(70 + 110 * q[i]));
            c.drawCircle(a[i] * w + sin(t * (.4f + .5f * q[i]) + i) * 12 * dp, y, size, p);
        }
    }
    private void clouds(Canvas c, float t) {
        int n = Math.max(3, Math.min(7, Math.round(h / dp / 90)));
        for (int i = 0; i < n; i++) {
            float z = Math.min(1.5f, h / dp / 90) * (.8f + .7f * s[i]) * dp, wide = 110 * z, x = part(a[i] + t * (5 + 7 * q[i]) * dp / (w + wide)) * (w + wide) - wide, y = h * (i + .25f + .5f * b[i]) / n;
            p.setAlpha(Math.round(20 + 22 * q[i]));
            c.save();
            c.translate(x, y);
            c.scale(z, z);
            c.drawPath(CLOUD, p);
            c.restore();
        }
    }
    /** 110 wide. Made once: joining the pieces is too slow for every picture. */
    private static final Path CLOUD = new Path();
    static {
        CLOUD.addRoundRect(0, 0, 110, 26, 13, 13, Path.Direction.CW);
        for (float[] b : new float[][]{{34, 2, 19}, {64, -6, 26}}) {
            Path one = new Path();
            one.addCircle(b[0], b[1], b[2], Path.Direction.CW);
            CLOUD.op(one, Path.Op.UNION);
        }
    }

    private void bubbles(Canvas c, float t) {
        for (int i = 0, n = count(5200); i < n; i++) {
            float size = (4 + 15 * s[i] * s[i]) * dp, y = h + size - part(b[i] + t * (14 + 24 * q[i]) * dp / (h + 2 * size)) * (h + 2 * size), x = a[i] * w + sin(t * .7f + i * 2) * 8 * dp;
            p.setStyle(Paint.Style.FILL); p.setAlpha(18); c.drawCircle(x, y, size, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f * dp); p.setAlpha(70); c.drawCircle(x, y, size, p);
        }
    }

    /** A round light that fades to nothing, 1 wide around 0,0. */
    private void light(Canvas c, int color, float x, float y, float size, float alpha) {
        if (glowing != color) { glow.setShader(new RadialGradient(0, 0, 1, new int[]{color, color & 0xFFFFFF | 0x59000000, color & 0xFFFFFF}, new float[]{0, .35f, 1}, Shader.TileMode.CLAMP)); glowing = color; }
        glow.setAlpha(Math.round(255 * alpha));
        c.save();
        c.translate(x, y);
        c.scale(size, size);
        c.drawRect(-1, -1, 1, 1, glow);       // nothing is left of it at the corners, and it is faster than a circle
        c.restore();
    }
    private void fireflies(Canvas c, float t) {
        for (int i = 0, n = count(9000); i < n; i++) {
            float x = a[i] * w + sin(t * (.18f + .2f * q[i]) + i) * 34 * dp, y = b[i] * h + sin(t * (.22f + .16f * s[i]) + i * 2.3f) * 26 * dp;
            float on = Math.max(0, sin(t * (.7f + .6f * s[i]) + i * 1.7f));
            light(c, 0xFFFFE28A, x, y, (6 + 7 * s[i]) * dp, .15f + .75f * on);
        }
    }
    private void waves(Canvas c, float t) {
        for (int i = 0; i < 3; i++) {
            float base = h * (.70f + .09f * i), high = Math.min(h * .05f, 14 * dp), long_ = Math.max(w * (.9f - .15f * i), 60 * dp);
            path.reset();
            path.moveTo(0, h);
            for (float x = 0; x <= w + 6 * dp; x += 6 * dp) path.lineTo(x, base + high * sin(x / long_ * TURN + t * (.5f + .25f * i) * (i == 1 ? -1 : 1)) + high * .4f * sin(t * .8f + i));
            path.lineTo(w + 6 * dp, h);
            path.close();
            p.setAlpha(26);
            c.drawPath(path, p);
        }
    }
    /** Curtains of light: narrow strips side by side that fade out upwards, each a little higher and brighter than the one before. */
    private void aurora(Canvas c, float t) {
        int[] colors = {0xFFC79BFF, 0xFF9FD0FF, 0xFF7CF2C0};
        int n = Math.max(24, Math.min(90, Math.round(w / dp / 4)));
        float wide = w / n, tall = h * .38f;
        p.setAntiAlias(false);          // or there are lines between the strips
        for (int i = 0; i < 3; i++) {
            p.setColor(Color.WHITE);
            p.setShader(new LinearGradient(0, 0, 0, tall, new int[]{colors[i] & 0xFFFFFF, colors[i] & 0xFFFFFF | 0x66000000, colors[i], colors[i] & 0xFFFFFF}, new float[]{0, .5f, .8f, 1}, Shader.TileMode.CLAMP));
            for (int k = 0; k < n; k++) {
                float x = (k + .5f) / n, y = h * (.02f + .11f * i) + h * .06f * sin(x * 4 + t * (.25f + .08f * i) + i * 2) + h * .02f * sin(x * 11 - t * .4f + i);
                float on = .45f + .3f * sin(x * 9 + t * .5f + i * 2) + .25f * sin(x * 23 - t * .7f + i);
                p.setAlpha(Math.round(20 + 85 * Math.max(0, on)));
                c.save();
                c.translate(k * wide, y);
                c.drawRect(0, 0, wide, tall, p);
                c.restore();
            }
        }
        p.setShader(null);
        p.setAntiAlias(true);
    }
    private void sun(Canvas c, float t) {
        float x = w * .84f, y = h * .06f, size = Math.max(w, h) * .55f;
        light(c, 0xFFFFE9B0, x, y, size * (1 + .04f * sin(t * .6f)), .55f);
        for (int i = 0; i < 12; i++) {
            float turn = i * TURN / 12 + t * .05f, half = .07f;
            path.reset();
            path.moveTo(x, y);
            path.lineTo(x + size * 1.6f * (float) Math.cos(turn - half), y + size * 1.6f * sin(turn - half));
            path.lineTo(x + size * 1.6f * (float) Math.cos(turn + half), y + size * 1.6f * sin(turn + half));
            path.close();
            p.setAlpha(Math.round(11 + 5 * sin(t * .8f + i)));
            c.drawPath(path, p);
        }
    }
    private void mist(Canvas c, float t) {
        int n = Math.max(4, Math.min(9, Math.round(h / dp / 80)));
        for (int i = 0; i < n; i++) {
            float x = w * (.5f + .55f * sin(t * (.07f + .05f * q[i]) + i * 2.1f)), y = h * (i + .5f) / n;
            c.save();
            c.scale(1, .32f, x, y);
            light(c, 0xFFFFFFFF, x, y, w * (.55f + .3f * s[i]), .22f);
            c.restore();
        }
    }
}
