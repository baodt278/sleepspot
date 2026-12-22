package vn.local.sleepspot.ui.widget;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** A light that crosses the main button every few seconds. */
final class Glint extends Drawable {
    private static final float EVERY = 5, LONG = .9f;
    private final Paint p = new Paint();
    private final Path clip = new Path();
    private final Beat beat = new Beat();
    private final float radius, wide;

    Glint(Context c, float radius) {
        this.radius = Ui.dp(c, radius);
        wide = Ui.dp(c, 70);
        p.setShader(new LinearGradient(0, 0, wide, 0, new int[]{0x00FFFFFF, 0x59FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
    }
    @Override public void draw(Canvas c) {
        float at = Beat.part(Beat.time() / EVERY) * EVERY / LONG;
        beat.next(Beat.host(this), at < 1 ? Beat.SMOOTH : Beat.REST);
        if (at >= 1 || !Beat.on()) return;
        Rect b = getBounds();
        clip.reset();
        float r = Math.min(radius, b.height() / 2f);
        clip.addRoundRect(b.left, b.top, b.right, b.bottom, r, r, Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        c.translate(b.left - wide * 1.5f + (b.width() + wide * 2) * Beat.ease(at), b.top);
        c.skew(-.35f, 0);
        c.drawRect(0, 0, wide, b.height(), p);
        c.restore();
    }
    @Override public void setAlpha(int a) {}
    @Override public void setColorFilter(ColorFilter f) {}
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
