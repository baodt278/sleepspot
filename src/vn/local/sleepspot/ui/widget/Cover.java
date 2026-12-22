package vn.local.sleepspot.ui.widget;

import android.content.Context;
import android.graphics.*;
import java.util.Arrays;

/** The picture of a playlist, in white. It plays while on and stands still while off. */
public final class Cover extends Sketch {
    /** Saved with the playlists. */
    public static final String[] IDS = {"bars", "disc", "note", "headphones", "cassette", "radio", "mic", "speaker", "piano", "wave", "heart", "star", "moon", "sun", "cup", "flame"};
    private static final int WHITE = 0xFFFFFFFF, HALF = 0x8CFFFFFF, FAINT = 0x47FFFFFF;
    private static final float TURN = (float) (2 * Math.PI);
    private final Path path = new Path(), bite = new Path();
    private final float seed;
    private String id;
    private boolean on;
    private Canvas c;
    private float t;

    public Cover(Context c, String id, int seed, boolean on) {
        super(c);
        this.id = id; this.seed = Math.floorMod(seed, 60) / 10f; this.on = on;
        p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
    }
    public static int index(String id) { return Arrays.asList(IDS).indexOf(id); }
    public void on(boolean x) { on = x; invalidate(); }
    public void show(String id) { this.id = id; invalidate(); }

    @Override protected void onDraw(Canvas canvas) {
        c = canvas;
        t = on ? Beat.time() + seed : 0;
        c.save();
        c.translate(getWidth() / 2f, getHeight() / 2f);
        float unit = Math.min(getHeight(), getWidth()) * .54f / 24;       // drawn on a field from -12 to 12
        c.scale(unit, unit);
        switch (id) {
            case "disc": disc(); break;
            case "note": note(); break;
            case "headphones": headphones(); break;
            case "cassette": cassette(); break;
            case "radio": radio(); break;
            case "mic": mic(); break;
            case "speaker": speaker(); break;
            case "piano": piano(); break;
            case "wave": wave(); break;
            case "heart": heart(); break;
            case "star": star(); break;
            case "moon": moon(); break;
            case "sun": sun(); break;
            case "cup": cup(); break;
            case "flame": flame(); break;
            default: bars(4, 0, 10, 5.6f, 3.4f, 20);
        }
        c.restore();
        if (on) beat(Beat.SMOOTH);
    }

    private Paint fill(int color) { p.setStyle(Paint.Style.FILL); p.setColor(color); return p; }
    private Paint line(int color, float w) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); p.setColor(color); return p; }
    private void rect(float x, float y, float x2, float y2, float round) { r.set(x, y, x2, y2); c.drawRoundRect(r, round, round, p); }
    private void arc(float x, float y, float rad, float from, float sweep) { r.set(x - rad, y - rad, x + rad, y + rad); c.drawArc(r, from, sweep, false, p); }
    /** 0..1 and back, speed in rounds a second. */
    private float swing(float speed, float shift) { return .5f + .5f * Beat.sin(t * speed * TURN + shift); }

    private void bars(int n, float x, float low, float gap, float w, float high) {
        fill(WHITE);
        for (int i = 0; i < n; i++) {
            float up = high * (on ? .3f + .7f * Math.abs(Beat.sin(t * (2.3f + .5f * i) + i * 1.9f)) : .25f), at = x + (i - (n - 1) / 2f) * gap;
            rect(at - w / 2, low - up, at + w / 2, low, w / 3);
        }
    }
    private void disc() {
        c.drawCircle(0, 0, 12, fill(FAINT));
        line(HALF, 1);
        c.drawCircle(0, 0, 9.2f, p); c.drawCircle(0, 0, 6.6f, p);
        c.rotate(t * 100);
        line(WHITE, 1.7f);
        arc(0, 0, 9.2f, 10, 50); arc(0, 0, 9.2f, 190, 50); arc(0, 0, 6.6f, 20, 40); arc(0, 0, 6.6f, 200, 40);
        c.drawCircle(0, 0, 3.4f, fill(WHITE));
        c.drawCircle(1.6f, 0, .8f, fill(0x66000000));
    }
    private void note() {
        c.rotate(on ? 9 * Beat.sin(t * 3.2f) : 0);
        c.translate(0, on ? -1.6f * Math.abs(Beat.sin(t * 3.2f)) : 0);
        path.rewind();
        path.moveTo(-4, 7.5f); path.lineTo(-4, -7.5f); path.lineTo(9, -10.5f); path.lineTo(9, 4.5f);
        c.drawPath(path, line(WHITE, 2.4f));
        c.drawLine(-4, -5.6f, 9, -8.6f, line(WHITE, 4));
        fill(WHITE);
        r.set(-11, 4, -2.8f, 10.8f); c.drawOval(r, p);
        r.set(2, 1, 10.2f, 7.8f); c.drawOval(r, p);
    }
    private void headphones() {
        float push = .9f + .2f * swing(1.6f, 0);
        line(WHITE, 2.4f);
        arc(0, 1, 10, 180, 180);
        for (int side = -1; side <= 1; side += 2) {
            fill(WHITE);
            rect(side * 9.6f - 2.6f * push, 5 - 4.6f * push, side * 9.6f + 2.6f * push, 5 + 4.6f * push, 2);
        }
        bars(3, 0, 8, 3.6f, 2, 9);
    }
    private void cassette() {
        line(WHITE, 2);
        rect(-12, -8.5f, 12, 8.5f, 3);
        line(HALF, 1.6f);
        path.rewind(); path.moveTo(-6.5f, 8); path.lineTo(-5, 4.8f); path.lineTo(5, 4.8f); path.lineTo(6.5f, 8);
        c.drawPath(path, p);
        c.drawLine(-7, -5.6f, 7, -5.6f, p);
        for (int side = -1; side <= 1; side += 2) {
            c.save();
            c.translate(side * 5, -.4f);
            c.rotate(t * 130);
            c.drawCircle(0, 0, 3, line(WHITE, 1.5f));
            for (int i = 0; i < 3; i++) { c.drawLine(0, 1.1f, 0, 2.6f, p); c.rotate(120); }
            c.restore();
        }
    }
    private void radio() {
        line(WHITE, 2);
        rect(-12, -4, 12, 11, 3);
        c.drawLine(-7, -4.5f, 6, -11, p);
        float beat = swing(1.7f, 0);
        c.drawCircle(-5.2f, 3.5f, 4, line(WHITE, 1.6f));
        c.drawCircle(-5.2f, 3.5f, 1.4f + .9f * beat, fill(WHITE));
        line(HALF, 1.4f);
        c.drawLine(2, 0, 9, 0, p); c.drawLine(2, 7, 9, 7, p);
        float at = 2.6f + 5.8f * (on ? swing(.16f, 0) : .3f);
        c.drawLine(at, -1.6f, at, 1.8f, line(WHITE, 1.8f));
        c.drawCircle(3.2f, 4, .9f, fill(on && beat > .5f ? WHITE : HALF));
    }
    private void mic() {
        fill(WHITE);
        rect(-3.8f, -11.5f, 3.8f, 3, 3.8f);
        line(WHITE, 2);
        arc(0, -.6f, 7, 10, 160);
        c.drawLine(0, 6.6f, 0, 10.6f, p); c.drawLine(-3.6f, 11, 3.6f, 11, p);
        for (int i = 0; i < 2; i++) {
            line(((int) (on ? 40 + 200 * swing(1.1f, -i * 1.4f) : 90) << 24) | 0xFFFFFF, 1.6f);
            float far = 7.6f + i * 3.2f;
            arc(0, -5, far, -28, 56); arc(0, -5, far, 152, 56);
        }
    }
    private void speaker() {
        float beat = on ? (float) Math.pow(swing(1.9f, 0), 3) : 0;
        line(WHITE, 2);
        rect(-7.6f, -12, 7.6f, 12, 3);
        c.drawCircle(0, 4, 4.6f + .6f * beat, line(WHITE, 1.6f));
        c.drawCircle(0, 4, 1.7f + 1.2f * beat, fill(WHITE));
        c.drawCircle(0, -6, 2 + .5f * beat, p);
        line(((int) (150 * (on ? 1 - beat : .3f)) << 24) | 0xFFFFFF, 1.5f);
        arc(0, 0, 11 + 1.6f * beat, -24, 48); arc(0, 0, 11 + 1.6f * beat, 156, 48);
    }
    private void piano() {
        int key = on ? (int) (t * 3) * 7 % 5 : -1;
        for (int i = 0; i < 5; i++) {
            float x = -12 + i * 4.9f, down = i == key ? 1.6f : 0;
            fill(i == key ? WHITE : 0xC8FFFFFF);
            rect(x, -9 + down, x + 4.3f, 9 + down, 1.2f);
        }
        fill(0xB3101018);
        for (int i = 0; i < 4; i++) if (i != 1) { float x = -12 + (i + 1) * 4.9f - .3f; rect(x - 1.5f, -9, x + 1.5f, 1.5f, .8f); }
    }
    private void wave() {
        for (int k = 1; k >= 0; k--) {
            path.rewind();
            for (float x = -12; x <= 12; x += .75f) {
                float edge = 1 - x * x / 150, y = 8 * edge * Beat.sin(x * (.5f - .1f * k) + t * (4 - 1.4f * k) + k * 2) * (.7f + .3f * Beat.sin(t * 1.3f + k));
                if (x == -12) path.moveTo(x, y); else path.lineTo(x, y);
            }
            c.drawPath(path, line(k == 0 ? WHITE : HALF, 2.2f - .5f * k));
        }
    }
    private void heart() {
        float beat = on ? (float) (Math.pow(swing(1.1f, 0), 6) + .5 * Math.pow(swing(1.1f, -1.3f), 6)) : 0;
        c.drawPath(heart(1.15f + .12f * beat), fill(((int) (70 * (1 - Math.min(1, beat))) << 24) | 0xFFFFFF));
        c.drawPath(heart(.88f + .12f * beat), fill(WHITE));
    }
    private Path heart(float s) {
        path.rewind();
        path.moveTo(0, 10 * s);
        path.cubicTo(-16 * s, -1 * s, -10 * s, -13 * s, 0, -5 * s);
        path.cubicTo(10 * s, -13 * s, 16 * s, -1 * s, 0, 10 * s);
        return path;
    }
    private void star() {
        c.save();
        c.rotate(on ? 14 * Beat.sin(t * 1.5f) : 0);
        spikes(-1, 1, 10, 4.6f, 5, WHITE);
        c.restore();
        spikes(9.5f, -8, 3.4f * (on ? swing(.7f, 0) : .7f), 1, 4, WHITE);
        spikes(-10, 9.5f, 3 * (on ? swing(.7f, 2.4f) : .6f), .9f, 4, WHITE);
    }
    private void spikes(float x, float y, float out, float in, int n, int color) {
        path.rewind();
        for (int i = 0; i < 2 * n; i++) {
            double a = Math.PI * i / n - Math.PI / 2;
            float far = i % 2 == 0 ? out : Math.min(in, out), px = x + far * (float) Math.cos(a), py = y + far * (float) Math.sin(a);
            if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
        }
        path.close();
        c.drawPath(path, fill(color));
    }
    private void moon() {
        c.save();
        c.rotate(on ? 7 * Beat.sin(t * 1.2f) : 0);
        path.rewind(); bite.rewind();
        path.addCircle(-1.5f, 1, 10, Path.Direction.CW);
        bite.addCircle(3.4f, -2.4f, 8.6f, Path.Direction.CW);
        path.op(bite, Path.Op.DIFFERENCE);
        c.drawPath(path, fill(WHITE));
        c.restore();
        spikes(4, -3, 3.6f * (on ? .3f + .7f * swing(.6f, 0) : .8f), 1, 4, WHITE);
        spikes(9.6f, 3.5f, 2.6f * (on ? .3f + .7f * swing(.6f, 2.5f) : .8f), .8f, 4, WHITE);
    }
    private void sun() {
        c.drawCircle(0, 0, 5.4f, fill(WHITE));
        c.rotate(t * 24);
        for (int i = 0; i < 8; i++) {
            c.drawLine(0, 8, 0, 10 + 2 * swing(.8f, i * TURN / 4), line(WHITE, 2.2f));
            c.rotate(45);
        }
    }
    private void cup() {
        path.rewind();
        path.moveTo(-9, -1); path.lineTo(6, -1); path.lineTo(6, 5); path.cubicTo(6, 12, -9, 12, -9, 5); path.close();
        c.drawPath(path, fill(WHITE));
        line(WHITE, 2);
        arc(6.4f, 3.4f, 3.6f, -80, 160);
        for (int i = 0; i < 3; i++) {
            float up = on ? Beat.part(t * .4f + i / 3f) : .4f, x = -6 + i * 4.5f, y = -3.5f - 4 * up;
            path.rewind();
            path.moveTo(x, y); path.cubicTo(x + 2.2f, y - 1.6f, x - 2.2f, y - 3.2f, x, y - 4.8f);
            c.drawPath(path, line(((int) (220 * Math.sin(Math.PI * up)) << 24) | 0xFFFFFF, 1.6f));
        }
    }
    private void flame() {
        float a = on ? Beat.sin(t * 5) : 0, b = on ? Beat.sin(t * 7.3f + 1) : 0;
        tongue(1, a * 1.8f, b); c.drawPath(path, fill(HALF));
        c.translate(0, 3.6f);
        tongue(.62f, -b * 1.4f, a); c.drawPath(path, fill(WHITE));
    }
    /** s: size, lean: where its top bends to. */
    private void tongue(float s, float lean, float up) {
        path.rewind();
        path.moveTo(0, 11.5f * s);
        path.cubicTo(-13 * s, 10 * s, -9 * s, -1 * s, -3.5f * s, -4 * s);
        path.cubicTo(-2 * s, -7 * s, -1 * s + lean, -9 * s, lean, (-12 - up) * s);
        path.cubicTo(4 * s + lean, -7 * s, 12 * s, 1 * s, 8.5f * s, 7 * s);
        path.cubicTo(7 * s, 10 * s, 4 * s, 11.5f * s, 0, 11.5f * s);
        path.close();
    }
}
