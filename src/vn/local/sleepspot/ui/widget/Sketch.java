package vn.local.sleepspot.ui.widget;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Small moving drawings for the tiles, made of rounded boxes and words. */
abstract class Sketch extends View {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF r = new RectF();
    final float dp = getResources().getDisplayMetrics().density;

    Sketch(Context c) {
        super(c);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Ui.BOLD);
    }
    private final Beat beat = new Beat();
    /** At the end of onDraw: the next picture, please. */
    final void beat(int pace) { beat.next(this, pace); }
    /** x, y is the middle. */
    void box(Canvas c, float x, float y, float w, float h, float round, int color) {
        p.setColor(color);
        r.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2);
        c.drawRoundRect(r, round * dp, round * dp, p);
    }
    void word(Canvas c, String s, float x, float y, float size, int color) {
        p.setTextSize(size * dp); p.setColor(color);
        c.drawText(s, x, y - (p.ascent() + p.descent()) / 2, p);
    }
}
