package vn.local.sleepspot.ui.widget;

import static vn.local.sleepspot.core.Lang.tr;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import vn.local.sleepspot.data.*;

/** The app's colours and the small pieces every screen is built from. */
public final class Ui {
    public static int BG, CARD, GOLD, ON, TEXT, DIM;    // GOLD is the accent, ON is text on the accent
    public static final int WHITE = 0xFFFFFFFF;

    public static String[] patterns() {
        return new String[]{tr("pattern.plain"), tr("pattern.stars"), tr("pattern.waves"), tr("pattern.dots"), tr("pattern.clouds"),
                tr("pattern.moons"), tr("pattern.rain"), tr("pattern.bubbles"), tr("pattern.zigzag"), tr("pattern.triangles"),
                tr("pattern.grid"), tr("pattern.hearts"), tr("pattern.shooting_stars"), tr("pattern.mountains")};
    }

    /** Call before super.onCreate. */
    public static Theme apply(android.app.Activity a) {
        Theme t = Theme.of(a);
        Languages.use(a);
        a.setTheme(t.style);
        BG = t.bg; CARD = t.card; GOLD = t.accent; ON = t.onAccent; TEXT = t.text; DIM = t.dim;
        return t;
    }

    public static final Typeface BOLD = Typeface.create("sans-serif-medium", Typeface.NORMAL),
            LIGHT = Typeface.create("sans-serif-light", Typeface.NORMAL);

    public static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    public static LinearLayout box(Context c, boolean vertical) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        if (!vertical) l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static TextView text(Context c, String s, float sp, int color, Typeface f) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color); t.setTypeface(f);
        return t;
    }

    public static Drawable round(Context c, float radius, int... colors) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                colors.length == 1 ? new int[]{colors[0], colors[0]} : colors);
        g.setCornerRadius(dp(c, radius));
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), g, null);
    }

    /** Gradient card with the pattern the user picked drawn faintly on top. */
    public static Drawable card(Context c, int pattern, int[] colors) {
        return new LayerDrawable(new Drawable[]{round(c, 20, colors), new Pattern(pattern, dp(c, 1), dp(c, 20))});
    }

    public static ImageView icon(Context c, int res, int color, float size) {
        ImageView i = new ImageView(c);
        i.setImageResource(res); i.setColorFilter(color);
        i.setLayoutParams(new LinearLayout.LayoutParams(dp(c, size), dp(c, size)));
        return i;
    }

    public static TextView pill(Context c, String s, int bg, int fg, View.OnClickListener l) {
        TextView t = text(c, s, 16, fg, BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 20), dp(c, 14), dp(c, 20), dp(c, 14));
        t.setBackground(round(c, 28, bg));
        t.setOnClickListener(l);
        return Press.on(t);
    }

    /** A pill with a picture before the words. */
    public static LinearLayout pill(Context c, int icon, String s, int bg, int fg, View.OnClickListener l) {
        LinearLayout r = box(c, false);
        r.setGravity(Gravity.CENTER);
        r.setPadding(dp(c, 16), dp(c, 14), dp(c, 20), dp(c, 14));
        r.setBackground(round(c, 28, bg));
        r.addView(icon(c, icon, fg, 20));
        TextView t = text(c, s, 16, fg, BOLD);
        t.setPadding(dp(c, 10), 0, 0, 0);
        r.addView(t);
        r.setOnClickListener(l);
        return Press.on(r);
    }

    public static LinearLayout.LayoutParams wide(Context c, float top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(c, top);
        return p;
    }
}
