package vn.local.sleepspot;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

/** Small helpers shared by the two screens. */
final class Ui {
    static int BG, CARD, GOLD, ON, TEXT, DIM;    // GOLD is the accent, ON is text on the accent
    static final int WHITE = 0xFFFFFFFF;
    static boolean EN;

    static String tr(String vi, String en) { return EN ? en : vi; }
    static void lang(Context c) { EN = "en".equals(Alarms.prefs(c).getString("lang", "vi")); }
    static String[] patterns() {
        return new String[]{tr("Trơn", "Plain"), tr("Sao đêm", "Stars"), tr("Sóng", "Waves"), tr("Chấm bi", "Dots"), tr("Mây", "Clouds"),
                tr("Trăng khuyết", "Moons"), tr("Mưa", "Rain"), tr("Bong bóng", "Bubbles"), tr("Zíc zắc", "Zigzag"), tr("Tam giác", "Triangles"),
                tr("Ô lưới", "Grid"), tr("Trái tim", "Hearts"), tr("Sao băng", "Shooting stars"), tr("Dãy núi", "Mountains")};
    }

    /** Call before super.onCreate. */
    static Theme apply(android.app.Activity a) {
        Theme t = Theme.of(a);
        lang(a);
        a.setTheme(t.style);
        BG = t.bg; CARD = t.card; GOLD = t.accent; ON = t.onAccent; TEXT = t.text; DIM = t.dim;
        return t;
    }

    static final Typeface BOLD = Typeface.create("sans-serif-medium", Typeface.NORMAL),
            LIGHT = Typeface.create("sans-serif-light", Typeface.NORMAL);

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static LinearLayout box(Context c, boolean vertical) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        if (!vertical) l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static TextView text(Context c, String s, float sp, int color, Typeface f) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color); t.setTypeface(f);
        return t;
    }

    static Drawable round(Context c, float radius, int... colors) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                colors.length == 1 ? new int[]{colors[0], colors[0]} : colors);
        g.setCornerRadius(dp(c, radius));
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), g, null);
    }

    /** Gradient card with the pattern the user picked drawn faintly on top. */
    static Drawable card(Context c, int pattern, int[] colors) {
        return new LayerDrawable(new Drawable[]{round(c, 20, colors), new Pattern(pattern, dp(c, 1), dp(c, 20))});
    }

    static ImageView icon(Context c, int res, int color, float size) {
        ImageView i = new ImageView(c);
        i.setImageResource(res); i.setColorFilter(color);
        i.setLayoutParams(new LinearLayout.LayoutParams(dp(c, size), dp(c, size)));
        return i;
    }

    static TextView pill(Context c, String s, int bg, int fg, View.OnClickListener l) {
        TextView t = text(c, s, 16, fg, BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 20), dp(c, 14), dp(c, 20), dp(c, 14));
        t.setBackground(round(c, 28, bg));
        t.setOnClickListener(l);
        return Press.on(t);
    }

    static LinearLayout.LayoutParams wide(Context c, float top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(c, top);
        return p;
    }
}
