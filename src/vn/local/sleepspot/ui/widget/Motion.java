package vn.local.sleepspot.ui.widget;

import static vn.local.sleepspot.ui.widget.Beat.*;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.util.*;

/**
 * A moving picture in faint white, to lie over the colours of a card or of the alarm screen. Where everything is depends
 * only on the clock, so nothing has to be remembered between two pictures.
 */
public final class Motion extends Drawable {
    /** Saved on people's phones, and the names of the texts motion.<id>. "weather" is replaced by the scene that fits the sky. */
    private static final String[] IDS = {"weather", "plain", "stars", "meteors", "rain", "snow", "clouds", "moons", "bubbles", "fireflies", "waves", "ripples", "aurora",
            "mountains", "hearts", "dots", "zigzag", "triangles", "grid"};
    /** Up to version 2.6 a number was saved. */
    private static final String[] OLD = {"plain", "stars", "ripples", "dots", "clouds", "moons", "rain", "bubbles", "zigzag", "triangles", "grid", "hearts", "meteors", "mountains"};
    /** All there are for cards; the alarm screen has "weather" as well, and first. */
    public static List<String> all(boolean ring) { return Arrays.asList(IDS).subList(ring ? 0 : 1, IDS.length); }
    /** What was chosen, or if nothing was since version 2.6, the picture with the old number. */
    static String chosen(String id, int old) { return !id.isEmpty() ? id : OLD[Math.max(0, Math.min(OLD.length - 1, old))]; }

    private static final float TURN = (float) (2 * Math.PI);
    /** The layers of each picture, for cards and, bigger, for a whole screen. */
    private static final Map<String, Layer[]> MADE = new HashMap<>();

    private final float dp, radius;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG), glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path(), clip = new Path();
    private final Beat beat = new Beat();
    /** Where the words are; the picture is faint there. */
    public static final int NOWHERE = 0, LEFT = 1, MIDDLE = 2;
    private static final float FAINT = .16f;
    private final int words;
    private Shader veil;
    private float veiled;                                // for which width the veil is
    private final int number = made++;
    private static int made;
    /** To be called before a page is made. Each card is at another point of the same picture, and at the same one when the page is made again. */
    public static void restart() { made = 0; }
    /** Keeps n numbers for pieces that are only made once they are in sight, so that what comes after them stays the same. */
    public static int keep(int n) { made += n; return made - n; }
    public static <T> T with(int number, java.util.function.Supplier<T> make) {
        int next = made;
        made = number;
        try { return make.get(); } finally { made = next; }
    }
    private String scene;
    private float w, h;
    private int glowing;

    /** scene is one of the ids above except "weather", or "sun", "mist" and "storm", which only the weather brings. radius in dp, 0 for a whole screen. */
    public Motion(Context c, String scene, float radius) { this(c, scene, radius, NOWHERE); }
    public Motion(Context c, String scene, float radius, int words) {
        this.words = words;
        dp = c.getResources().getDisplayMetrics().density;
        this.scene = scene; this.radius = radius * dp;
    }
    public void scene(String to) { if (!to.equals(scene)) { scene = to; invalidateSelf(); } }

    @Override public void draw(Canvas c) {
        Rect o = getBounds();
        w = o.width(); h = o.height();
        if (scene.equals("plain") || w <= 0 || h <= 0) return;
        double t = clock() + (Beat.on() ? number % 12 * 41 : 0);
        c.save();
        c.translate(o.left, o.top);
        if (scene.equals("aurora")) {
            p.setColor(Color.WHITE);
            p.setShader((radius > 0 ? SMALL : BIG).at(clock(), number, w, h));
            area(c);
        } else {
            Layer[] all = MADE.computeIfAbsent(scene + (radius > 0), k -> make());
            float base = Math.min(h, 90 * dp);
            for (int i = 0; i < all.length; i++) {
                boolean sea = scene.equals("waves");
                float top = sea ? h * (.68f + .09f * i) : h - base, tall = sea ? Math.max(6 * dp, Math.min(24 * dp, h * .1f)) : base;
                if (all[i].ready(p, t, top, tall)) area(c);
            }
        }
        p.setShader(null);
        p.setColorFilter(null);
        if (scene.equals("storm")) lightning(c, (float) t);
        else if (scene.equals("meteors") || scene.equals("sun") || scene.equals("mist")) {
            if (radius > 0) { clip.reset(); clip.addRoundRect(0, 0, w, h, radius, radius, Path.Direction.CW); c.clipPath(clip); }
            p.setStyle(Paint.Style.FILL); p.setColor(Color.WHITE);
            if (scene.equals("sun")) sun(c, (float) t); else if (scene.equals("mist")) mist(c, (float) t); else meteors(c, (float) t);
            p.setShader(null); p.setStyle(Paint.Style.FILL);
        }
        c.restore();
        beat.next(host(this), SMOOTH);
    }
    /** The whole card, with its round corners. */
    private void area(Canvas c) {
        if (words != NOWHERE && p.getShader() != null) {
            if (veiled != w) {
                int low = Math.round(255 * FAINT) << 24, all = 0xFF000000;
                veil = words == LEFT ? new LinearGradient(0, 0, w, 0, new int[]{low, low, all, all}, new float[]{0, .4f, .66f, 1}, Shader.TileMode.CLAMP)
                        : new LinearGradient(0, 0, w, 0, new int[]{all, low, low, all}, new float[]{.04f, .3f, .7f, .96f}, Shader.TileMode.CLAMP);
                veiled = w;
            }
            p.setShader(new ComposeShader(p.getShader(), veil, PorterDuff.Mode.DST_IN));
        }
        if (radius > 0) c.drawRoundRect(0, 0, w, h, radius, radius, p); else c.drawRect(0, 0, w, h, p);
    }

    @Override public void setAlpha(int a) {}
    @Override public void setColorFilter(ColorFilter f) {}
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }

    // ---- what the layers look like, in dp; bigger and further apart on a whole screen ----

    private static final float FIELD = 190;                // things strewn about repeat after this
    private interface Thing { void draw(Canvas c, Paint q, float x, float y, float size, int i); }

    /** One layer of n things strewn over a field, each layer from another corner so they do not gather; size is 0..1. */
    private Layer strewn(int seed, int n, Thing d) {
        Random x = new Random(seed);
        float[][] at = new float[n][];
        for (int i = 0; i < n; i++) at[i] = new float[]{FIELD * part((i + .15f + .7f * x.nextFloat()) / n + seed * .37f), FIELD * part(i * .618f + .3f * x.nextFloat() + seed * .29f), x.nextFloat()};
        Paint q = brush();
        return new Layer(FIELD, FIELD, unit(), false, c -> { for (int i = 0; i < n; i++) d.draw(c, q, at[i][0], at[i][1], at[i][2], i); });
    }
    /** One layer of shapes in staggered rows; only those it is told to take. */
    private Layer rows(float gapX, float gapY, int across, int down, java.util.function.IntPredicate take, Thing d) {
        Paint q = brush();
        return new Layer(gapX * across, gapY * down, unit(), false, c -> {
            for (int r = 0; r < down; r++) for (int k = 0; k < across; k++)
                if (take.test(k + r)) d.draw(c, q, (k + (r % 2 == 0 ? .3f : .8f)) * gapX, (r + .5f) * gapY, 1, k + r * across);
        });
    }
    /** One layer that is only a line, repeated. */
    private Layer line(float w, float h, float thick, Path k) {
        Paint q = pen(thick);
        return new Layer(w, h, unit(), false, c -> c.drawPath(k, q));
    }
    private static Paint brush() { Paint q = new Paint(Paint.ANTI_ALIAS_FLAG); q.setColor(Color.WHITE); return q; }
    private static Paint pen(float thick) {
        Paint q = brush();
        q.setStyle(Paint.Style.STROKE); q.setStrokeWidth(thick); q.setStrokeCap(Paint.Cap.ROUND); q.setStrokeJoin(Paint.Join.ROUND);
        return q;
    }
    private float unit() { return radius > 0 ? dp : 1.6f * dp; }
    private static void shape(Canvas c, Path k, Paint q, float x, float y, float size, float turn) {
        c.save(); c.translate(x, y); c.rotate(turn); c.scale(size, size); c.drawPath(k, q); c.restore();
    }

    private Layer[] make() {
        float u = unit();
        Layer[] l = new Layer[3];
        switch (scene) {
            case "stars": case "meteors":
                for (int k = 0; k < 3; k++) l[k] = strewn(3 + k, scene.equals("stars") ? 9 : 4, (c, q, x, y, s, i) -> {
                    if (i % 4 == 0) shape(c, SPARK, q, x, y, 3 + 2.5f * s, 0); else c.drawCircle(x, y, .6f + 1.2f * s * s, q);
                }).glows(35, 195, 1 + .35f * k, k * 2.1f);
                return l;
            case "rain": case "storm":
                for (int k = 0; k < 3; k++) {
                    float v = (250 + 75 * k) * u, z = 9 + 5 * k;
                    Paint q = pen(1 + .3f * k);
                    l[k] = strewn(11 + k, 13, (c, no, x, y, s, i) -> c.drawLine(x, y, x - .2f * (z + 4 * s), y + z + 4 * s, q)).moves(-.2f * v, v).glows(55 + 25 * k, 55 + 25 * k, 1, 0);
                }
                return l;
            case "snow":
                for (int k = 0; k < 3; k++) {
                    float z = 1.1f + .8f * k;
                    l[k] = strewn(21 + k, 7, (c, q, x, y, s, i) -> c.drawCircle(x, y, z + .8f * s, q)).moves(0, (17 + 11 * k) * u).sways(9 * u, 0, .55f + .1f * k).glows(90 + 35 * k, 90 + 35 * k, 1, k * 2);
                }
                return l;
            case "bubbles":
                for (int k = 0; k < 3; k++) {
                    int n = k;
                    Paint q = pen(1.1f);
                    q.setAlpha(75);
                    l[k] = strewn(31 + k, 4 - k, (c, in, x, y, s, i) -> { float z = 3 + 5 * n + 4 * s; in.setAlpha(18); c.drawCircle(x, y, z, in); c.drawCircle(x, y, z, q); })
                            .moves(0, -(30 - 8 * k) * u).sways(7 * u, 0, .6f).glows(255, 255, 1, k * 2);
                }
                return l;
            case "fireflies":
                for (int k = 0; k < 3; k++) l[k] = strewn(41 + k, 3, (c, q, x, y, s, i) -> {
                    float z = 6 + 6 * s;
                    q.setShader(new RadialGradient(x, y, z, new int[]{0xFFFFFFFF, 0x59FFFFFF, 0x00FFFFFF}, new float[]{0, .35f, 1}, Shader.TileMode.CLAMP));
                    c.drawCircle(x, y, z, q);
                }).in(0xFFFFE28A).glows(20, 235, .8f + .25f * k, k * 2.1f).sways((k == 1 ? -22 : 24) * u, 15 * u, .25f + .06f * k);
                return l;
            case "clouds":
                l = new Layer[2];
                for (int k = 0; k < 2; k++) {
                    float z = .55f + .3f * k;
                    l[k] = strewn(51 + k, 2, (c, q, x, y, s, i) -> shape(c, CLOUD, q, x, y, z * (.85f + .3f * s), 0)).moves((5 + 6 * k) * u, 0).sways(0, 2 * u, .5f).glows(26 + 10 * k, 26 + 10 * k, 1, k * 2);
                }
                return l;
            case "moons":
                for (int k = 0; k < 3; k++) {
                    int n = k;
                    l[k] = rows(46, 30, 6, 6, i -> i % 3 == n, (c, q, x, y, s, i) -> { if (n == 2) c.drawCircle(x, y, 1.3f, q); else shape(c, MOON, q, x, y, 1, n * 12 - 6); }).moves(4 * u, 2 * u).glows(26, n == 2 ? 110 : 66, .9f, n * 2.1f);
                }
                return l;
            case "hearts":
                for (int k = 0; k < 3; k++) {
                    int n = k;
                    l[k] = rows(40, 28, 6, 6, i -> i % 3 == n, (c, q, x, y, s, i) -> shape(c, HEART, q, x, y, n == 0 ? 7.5f : 5, 0)).moves(0, -8 * u).sways(4 * u, 0, .8f).glows(26, 62, 1.1f, n * 2.1f);
                }
                return l;
            case "triangles":
                for (int k = 0; k < 3; k++) {
                    int n = k;
                    Paint q = pen(1.3f);
                    l[k] = rows(36, 27, 6, 6, i -> i % 3 == n, (c, no, x, y, s, i) -> shape(c, TRIANGLE, q, x, y, 1, i * 47)).moves(5 * u, -3 * u).sways(0, 2 * u, .8f).glows(28, 78, 1.1f, n * 2.1f);
                }
                return l;
            case "dots":
                l = new Layer[4];                         // a light runs through them, from one layer to the next
                for (int k = 0; k < 4; k++) { int n = k; l[k] = rows(14, 14, 4, 4, i -> i % 4 == n, (c, q, x, y, s, i) -> c.drawCircle(x, y, 2, q)).glows(14, 64, 1.5f, -n * TURN / 4); }
                return l;
            case "grid": {
                Path k = new Path();
                k.moveTo(8, -1); k.lineTo(8, 17); k.moveTo(-1, 8); k.lineTo(17, 8);
                l[0] = line(16, 16, 1, k).glows(30, 30, 1, 0);
                for (int n = 0; n < 2; n++) { int no = n; l[n + 1] = rows(48, 32, 2, 2, i -> i % 2 == no, (c, q, x, y, s, i) -> c.drawCircle(Math.round(x / 16) * 16 + 8, Math.round(y / 16) * 16 + 8, 2, q)).glows(0, 130, 1.2f, n * 3.1f); }
                for (Layer x : l) x.moves(5 * u, 5 * u);
                return l;
            }
            case "ripples": case "zigzag": {
                boolean sharp = scene.equals("zigzag");
                float turn = sharp ? 20 : 44, gap = sharp ? 14 : 13;
                l = new Layer[2];
                for (int k = 0; k < 2; k++) {
                    Path q = new Path();
                    q.moveTo(-turn, gap * (k + .5f));
                    for (int i = 0; i < 3; i++)
                        if (sharp) { q.rLineTo(turn / 2, -8); q.rLineTo(turn / 2, 8); } else { q.rQuadTo(turn / 4, -9, turn / 2, 0); q.rQuadTo(turn / 4, 9, turn / 2, 0); }
                    l[k] = line(turn, 2 * gap, 1.5f, q).moves((k == 0 ? 8 : -8) * u, 0).sways(0, 1.5f * u, .8f).glows(28, 52, .8f, k * 3);
                }
                return l;
            }
            case "waves":
                for (int k = 0; k < 3; k++) {
                    float turn = 270 - 50 * k;
                    Path q = new Path();
                    q.moveTo(0, 24);
                    for (float x = 0; x <= turn; x += 3) q.lineTo(x, 12 + 9 * sin(x / turn * TURN) + 1.8f * sin(x / turn * 2 * TURN + k));
                    q.lineTo(turn, 24); q.close();
                    Paint b = brush();
                    l[k] = new Layer(turn, 24, dp, true, c -> c.drawPath(q, b)).moves((k == 1 ? -30 : 22 + 7 * k) * dp, 0).sways(0, 2.5f * dp, .8f).glows(28, 28, 1, k * 2);
                }
                return l;
            case "mountains":                              // three ranges that pass by like outside a train, the near one fastest
                for (int k = 0; k < 3; k++) {
                    float step = 46 - k * 8, foot = 90 * (.38f + .2f * k);
                    Random x = new Random(61 + k);
                    Path q = new Path();
                    q.moveTo(0, 90); q.lineTo(0, foot);
                    for (int i = 0; i < 9; i++) { q.lineTo((i + .5f) * step, foot - 90 * (.12f + .22f * x.nextFloat())); q.lineTo((i + 1) * step, foot); }
                    q.lineTo(9 * step, 90); q.close();
                    Paint b = brush();
                    l[k] = new Layer(9 * step, 90, dp, true, c -> c.drawPath(q, b)).moves(-(3 + 4 * k) * dp, 0).glows(24, 24, 1, 0);
                }
                return l;
            default: return new Layer[0];
        }
    }
    // One unit big
    private static final Path CLOUD = new Path(), MOON = new Path(), HEART = new Path(), TRIANGLE = new Path(), SPARK = new Path();
    static {
        CLOUD.addRoundRect(0, 0, 110, 26, 13, 13, Path.Direction.CW);
        for (float[] b : new float[][]{{34, 2, 19}, {64, -6, 26}}) {
            Path one = new Path();
            one.addCircle(b[0], b[1], b[2], Path.Direction.CW);
            CLOUD.op(one, Path.Op.UNION);
        }
        Path bite = new Path();
        MOON.addCircle(0, 0, 8, Path.Direction.CW);
        bite.addCircle(4, -3, 7, Path.Direction.CW);
        MOON.op(bite, Path.Op.DIFFERENCE);
        HEART.moveTo(0, 1); HEART.cubicTo(-2, -.3f, -.9f, -1.5f, 0, -.45f); HEART.cubicTo(.9f, -1.5f, 2, -.3f, 0, 1);
        TRIANGLE.moveTo(0, -7); TRIANGLE.lineTo(6, 4); TRIANGLE.lineTo(-6, 4); TRIANGLE.close();
        SPARK.moveTo(0, -1); SPARK.quadTo(0, 0, 1, 0); SPARK.quadTo(0, 0, 0, 1); SPARK.quadTo(0, 0, -1, 0); SPARK.quadTo(0, 0, 0, -1);
    }

    // ---- what does not repeat ----

    /** Curtains of light, worked out for a few points only; the graphics chip fills in the rest softly. */
    private static final class Aurora {
        private final int W, H;
        private static final int[] COLORS = {0xC79BFF, 0x9FD0FF, 0x7CF2C0};
        private final int[] dots;
        private final Bitmap[] b = new Bitmap[2];      // one may still be on its way to the screen
        private final Matrix m = new Matrix();
        private int turn;
        private double last = -1;

        Aurora(int w, int h) { W = w; H = h; dots = new int[w * h]; for (int i = 0; i < 2; i++) b[i] = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); }

        /** All cards share it, each a different way round. */
        Shader at(double now, int number, float w, float h) {
            if (Math.abs(now - last) > .012) { paint((float) now); last = now; }
            BitmapShader s = new BitmapShader(b[turn], Shader.TileMode.MIRROR, Shader.TileMode.CLAMP);
            m.setScale(w / W, h / H);
            m.postTranslate(number % 4 * w * .55f, 0);
            s.setLocalMatrix(m);
            return s;
        }
        private void paint(float t) {
            for (int k = 0; k < W; k++) {
                float x = k / (float) W;
                float[] top = new float[3], on = new float[3];
                for (int i = 0; i < 3; i++) {
                    top[i] = .02f + .11f * i + .06f * sin(x * 4 + t * (.35f + .1f * i) + i * 2) + .02f * sin(x * 11 - t * .5f + i);
                    on[i] = (20 + 95 * Math.max(0, .45f + .3f * sin(x * 9 + t * .6f + i * 2) + .25f * sin(x * 21 - t * .8f + i))) / 255;
                }
                for (int j = 0; j < H; j++) {
                    float r = 0, g = 0, l = 0, a = 0;
                    for (int i = 0; i < 3; i++) {
                        float y = ((j + .5f) / H - top[i]) / .38f, f = y <= 0 || y >= 1 ? 0 : y < .8f ? .5f * y / .8f * (1 + y / .8f) : (1 - y) / .2f;      // slowly up, quickly down
                        f *= on[i];
                        r = r * (1 - f) + (COLORS[i] >> 16 & 255) * f; g = g * (1 - f) + (COLORS[i] >> 8 & 255) * f; l = l * (1 - f) + (COLORS[i] & 255) * f; a = a * (1 - f) + f;
                    }
                    int alpha = Math.round(a * 255);
                    dots[j * W + k] = alpha == 0 ? 0 : alpha << 24 | Math.min(255, Math.round(r / a)) << 16 | Math.min(255, Math.round(g / a)) << 8 | Math.min(255, Math.round(l / a));
                }
            }
            turn = 1 - turn;
            b[turn].setPixels(dots, 0, W, 0, 0, W, H);
        }
    }

    private static final Aurora SMALL = new Aurora(48, 24), BIG = new Aurora(72, 40);

    private void meteors(Canvas c, float t) {
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(1.8f * dp);
        for (int i = 0; i < 4; i++) {
            float some = part(i * .618f + .2f), every = 4 + 4 * some, turn = t / every + part(i * .37f), go = part(turn) * every / 1.1f;       // 1.1 s across, then a rest
            if (go > 1) continue;
            float seed = part((float) Math.floor(turn) * .37f + i * .23f), len = (40 + 60 * some) * dp, far = Math.min(w, h) * .9f;
            float x = w * (.35f + .75f * seed) - far * go, y = h * .45f * part(seed * 7) + far * .5f * go;
            p.setColor(Color.WHITE);
            float clear = words == NOWHERE ? 1 : words == LEFT ? ease((x / w - .4f) * 4) : ease((Math.abs(x / w - .5f) - .2f) * 4);
            p.setAlpha(Math.round(200 * sin(go * TURN / 2) * (FAINT + (1 - FAINT) * clear)));
            p.setShader(new LinearGradient(x, y, x + len, y - len * .5f, Color.WHITE, 0x00FFFFFF, Shader.TileMode.CLAMP));
            c.drawLine(x, y, x + len, y - len * .5f, p);
        }
    }
    /** One soft glow every few seconds, never a hard flicker. */
    private void lightning(Canvas c, float t) {
        float x = part(t / 7) * 7;
        if (x > .9f) return;
        p.setColor(Color.WHITE);
        p.setAlpha(Math.round(46 * sin(x / .9f * TURN / 2)));
        area(c);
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
            float x = w * (.5f + .55f * sin(t * (.07f + .05f * part(i * .37f + .1f)) + i * 2.1f)), y = h * (i + .5f) / n;
            c.save();
            c.scale(1, .32f, x, y);
            light(c, 0xFFFFFFFF, x, y, w * (.55f + .3f * part(i * .618f + .4f)), .22f);
            c.restore();
        }
    }
}
