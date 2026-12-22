package vn.local.sleepspot.ui;

import static vn.local.sleepspot.ui.widget.Ui.*;

import android.graphics.Color;
import android.graphics.drawable.*;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.function.*;
import vn.local.sleepspot.R;
import vn.local.sleepspot.ui.widget.Press;

/** Choices shown as pictures, two in a row, and choices shown as lines. */
final class Tiles {
    private Tiles() {}

    static void grid(Screen a, LinearLayout to, int count, IntFunction<View> make) {
        LinearLayout r = null;
        for (int i = 0; i < count; i++) {
            if (i % 2 == 0) { r = box(a, false); r.setBaselineAligned(false); to.addView(r, wide(a, 10)); }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            if (i % 2 == 1) lp.leftMargin = dp(a, 10);
            r.addView(make.apply(i), lp);
        }
        if (count % 2 == 1) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1);
            lp.leftMargin = dp(a, 10);
            r.addView(new Space(a), lp);
        }
    }

    private static Drawable frame(Screen a, int bg, boolean on) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg); d.setCornerRadius(dp(a, 20));
        d.setStroke(dp(a, on ? 3 : 1), on ? GOLD : (DIM & 0xFFFFFF) | 0x55000000);
        return d;
    }
    /** key tells the choices of one page apart, so the one just chosen can play the press effect. */
    private static void act(Screen a, View t, String key, boolean on, Runnable pick) {
        t.setSelected(on);
        t.setOnClickListener(v -> { a.picked = key; pick.run(); });
        if (on && a.picked.equals(key)) Press.pop(t); else Press.on(t);
    }

    static LinearLayout tile(Screen a, String name, int bg, int fg, boolean on, View sample, Runnable pick) {
        LinearLayout t = box(a, true);
        t.setBackground(frame(a, bg, on));
        t.setPadding(dp(a, 10), dp(a, 10), dp(a, 10), dp(a, 12));
        t.addView(sample);
        TextView n = text(a, (on ? "✓ " : "") + name, 13, fg, BOLD);
        n.setSingleLine(true); n.setEllipsize(TextUtils.TruncateAt.END);
        t.addView(n, wide(a, 8));
        act(a, t, name, on, pick);
        return t;
    }
    /** Lets a label take two lines where a switch or a button leaves little room. */
    static LinearLayout wrap(LinearLayout label) {
        for (int i = 0; i < label.getChildCount(); i++) { TextView t = (TextView) label.getChildAt(i); t.setSingleLine(false); t.setMaxLines(2); }
        return label;
    }

    /** For a drawing that fills the width of its tile. */
    static <T extends View> T high(Screen a, T v, float height) { v.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(a, height))); return v; }

    static void line(Screen a, LinearLayout c, String name, String note, boolean on, Runnable pick) {
        LinearLayout r = box(a, false);
        r.setBackground(frame(a, BG, on));
        r.setPadding(dp(a, 16), dp(a, 12), dp(a, 14), dp(a, 12));
        LinearLayout t = box(a, true);
        t.addView(text(a, name, 15, TEXT, BOLD));
        if (!note.isEmpty()) t.addView(text(a, note, 13, DIM, BOLD));
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        if (on) r.addView(text(a, "✓", 18, GOLD, BOLD));
        act(a, r, name, on, pick);
        c.addView(r, wide(a, 8));
    }

    /** A picture in a round spot. */
    static View badge(Screen a, int icon, int bg, int fg) {
        FrameLayout f = new FrameLayout(a);
        f.setBackground(round(a, 20, bg));
        f.addView(icon(a, icon, fg, 21), new FrameLayout.LayoutParams(dp(a, 21), dp(a, 21), Gravity.CENTER));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40));
        p.rightMargin = dp(a, 14);
        f.setLayoutParams(p);
        return f;
    }

    /** The top of a card or a sheet: a picture, what this is, and a line about it. */
    static void header(Screen a, LinearLayout c, View picture, String name, String note) {
        LinearLayout r = box(a, false);
        r.addView(picture);
        LinearLayout t = wrap(a.label(name, note, DIM));
        ((TextView) t.getChildAt(0)).setTextSize(18);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(r, wide(a, 0));
    }
    static void header(Screen a, LinearLayout c, int icon, String name, String note) { header(a, c, badge(a, icon, BG, GOLD), name, note); }

    /** Something worth knowing, set apart from what can be tapped. */
    static void tip(Screen a, LinearLayout c, String s, int color) {
        LinearLayout r = box(a, false);
        r.setBackground(round(a, 14, BG));
        r.setPadding(dp(a, 12), dp(a, 10), dp(a, 14), dp(a, 10));
        r.addView(icon(a, R.drawable.ic_info, color, 18));
        TextView t = text(a, s, 13, color, BOLD);
        t.setPadding(dp(a, 10), 0, 0, 0);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(r, wide(a, 12));
    }

    /** A playlist's cover: colours of its own, always the same ones. */
    static View cover(Screen a, String id) {
        TextView v = Screen.center(text(a, "♪", 20, WHITE, BOLD));
        float hue = Math.floorMod(id.hashCode() * 47, 360);
        v.setBackground(round(a, 12, Color.HSVToColor(new float[]{hue, .6f, .8f}), Color.HSVToColor(new float[]{(hue + 40) % 360, .7f, .5f})));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44));
        p.rightMargin = dp(a, 14);
        v.setLayoutParams(p);
        return v;
    }

    /** A row of usual values to tap instead of pulling the ruler above. */
    static void quick(Screen a, LinearLayout c, int now, IntFunction<String> show, IntConsumer pick, int... values) {
        LinearLayout r = box(a, false);
        for (int m : values) {
            TextView t = a.small(show.apply(m), v -> { pick.accept(m); a.render(); });
            if (m == now) { t.setBackground(round(a, 28, GOLD)); t.setTextColor(ON); }
            LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, -2, 1);
            if (r.getChildCount() > 0) q.leftMargin = dp(a, 8);
            r.addView(t, q);
        }
        c.addView(r, wide(a, 14));
    }

    static final java.util.Map<String, Integer> ICONS = new java.util.HashMap<>();
    static {
        Object[] l = {"playlists", R.drawable.ic_music, "volume", R.drawable.ic_volume, "fallback", R.drawable.ic_bell, "stop", R.drawable.ic_touch, "snooze", R.drawable.ic_alarm,
                "connect", R.drawable.ic_wifi, "dark", R.drawable.ic_moon, "light", R.drawable.ic_sun, "clock", R.drawable.ic_clock, "pattern", R.drawable.ic_grid, "picker", R.drawable.ic_alarm,
                "press", R.drawable.ic_touch, "sounds", R.drawable.ic_volume, "ringBack", R.drawable.ic_palette, "ringPattern", R.drawable.ic_grid, "ringClock", R.drawable.ic_clock,
                "ringText", R.drawable.ic_edit, "permissions", R.drawable.ic_lock, "weather", R.drawable.ic_cloud};
        for (int i = 0; i < l.length; i += 2) ICONS.put((String) l[i], (Integer) l[i + 1]);
    }
}
