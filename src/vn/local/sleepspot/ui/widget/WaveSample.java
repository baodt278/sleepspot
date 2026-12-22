package vn.local.sleepspot.ui.widget;

import android.content.Context;
import android.graphics.*;
import java.util.Random;

/** A sound as a row of lines, always the same for the same name: loud at first, then fading. */
public final class WaveSample extends Sketch {
    private final String id;
    private final boolean on;
    public WaveSample(Context c, String id, boolean on) { super(c); this.id = id; this.on = on; }

    @Override protected void onDraw(Canvas c) {
        Random random = new Random(id.hashCode() * 0x5DEECE66DL);
        float t = Beat.time();
        int n = 17, every = 5 + random.nextInt(8);
        float gap = 6 * dp, y = getHeight() / 2f, x = getWidth() / 2f - gap * (n - 1) / 2;
        for (int i = 0; i < n; i++) {
            float fade = (float) Math.exp(-(i % every) * 2f / every), tall = getHeight() * (.12f + .8f * fade * (.45f + .55f * random.nextFloat()));
            tall *= on ? .7f + .3f * Beat.sin(t * 7 - i * .8f) : .88f + .12f * Beat.sin(t * 2 - i * .6f);
            box(c, x + i * gap, y, 3 * dp, tall, 2, on ? Ui.GOLD : Ui.DIM);
        }
        beat(Beat.SMOOTH);
    }
}
