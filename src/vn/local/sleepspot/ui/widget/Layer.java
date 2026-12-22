package vn.local.sleepspot.ui.widget;

import android.graphics.*;
import java.util.*;
import java.util.function.Consumer;

/**
 * A piece of a moving picture that repeats: painted once, after that only pushed around by the graphics chip, which is
 * smooth and costs next to nothing. All cards with the same picture share it.
 */
final class Layer {
    private static final float TURN = (float) (2 * Math.PI);
    private final BitmapShader shader;
    private final float w, h;           // in pixels; the picture repeats after this
    private final Matrix m = new Matrix();
    private final boolean ground;       // stands on the bottom of the card instead of repeating downwards
    int color = Color.WHITE, low = 255, high = 255;             // alpha goes from low to high and back
    float beat = 1, phase;                                      // of the alpha, in rounds of 2 pi seconds
    float vx, vy, swayX, swayY, sway = 1;                       // pixels a second, pixels, speed

    /** w and h in units of this many pixels; paint works in those units and may draw over the edges. */
    Layer(float w, float h, float unit, boolean ground, Consumer<Canvas> paint) {
        int pw = Math.max(1, Math.round(w * unit)), ph = Math.max(1, Math.round(h * unit));
        this.w = pw; this.h = ph; this.ground = ground;
        Bitmap b = Bitmap.createBitmap(pw, ph, Bitmap.Config.ALPHA_8);
        Canvas c = new Canvas(b);
        c.scale(pw / w, ph / h);
        for (int x = -1; x <= 1; x++) for (int y = ground ? 0 : -1; y <= (ground ? 0 : 1); y++) {
            c.save();
            c.translate(x * w, y * h);
            paint.accept(c);
            c.restore();
        }
        shader = new BitmapShader(b, Shader.TileMode.REPEAT, ground ? Shader.TileMode.CLAMP : Shader.TileMode.REPEAT);
    }
    Layer moves(float vx, float vy) { this.vx = vx; this.vy = vy; return this; }
    Layer sways(float x, float y, float speed) { swayX = x; swayY = y; sway = speed; return this; }
    Layer glows(int low, int high, float beat, float phase) { this.low = low; this.high = high; this.beat = beat; this.phase = phase; return this; }
    Layer in(int color) { this.color = color; return this; }

    /** Prepares p to paint this layer at a moment. top and tall are only for one that stands on the ground: where it starts, and how high it gets. */
    boolean ready(Paint p, double t, float top, float tall) {
        float on = low == high ? 1 : .5f + .5f * (float) Math.sin((t * beat + phase) % TURN);
        int alpha = Math.round(low + (high - low) * on);
        if (alpha <= 2) return false;
        m.reset();
        if (ground) m.setScale(1, tall / h);
        double s = Math.sin((t * sway + phase * 1.7) % TURN), z = Math.cos((t * sway * .8 + phase) % TURN);
        m.postTranslate((float) ((vx * t) % w + swayX * s), (float) (ground ? top + swayY * z : (vy * t) % h + swayY * z));
        shader.setLocalMatrix(m);
        p.setShader(shader);
        // not through the alpha of the paint, which a picture of only shades ignores on Android 10
        p.setColorFilter(new PorterDuffColorFilter(Math.min(255, alpha) << 24 | color & 0xFFFFFF, PorterDuff.Mode.SRC_IN));
        return true;
    }
}
