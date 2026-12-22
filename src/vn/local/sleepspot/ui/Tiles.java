package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.*;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.*;
import vn.local.sleepspot.R;
import vn.local.sleepspot.ui.widget.*;

/** Choices shown as pictures: a row to slide when there are many, with a sheet that shows them all; and choices shown as lines. */
final class Tiles {
    private Tiles() {}

    private static final int FEW = 4;             // up to so many are all in sight, two in a row
    private static final Map<String, Integer> SLID = new HashMap<>();       // how far each row was pulled; the page is drawn again after every choice
    private static Dialog within;                 // while the pieces of a sheet are made: that sheet

    /** One of several pictures. make draws one of them and is called again for the sheet. */
    static void options(Screen a, LinearLayout c, int icon, String title, int count, int chosen, IntFunction<View> make) {
        if (count <= FEW) { grid(a, c, count, make); return; }
        strip(a, c, title, count, chosen, 150, make, () -> all(a, icon, title, (count + 1) / 2, chosen / 2, k -> { LinearLayout l = box(a, true); pair(a, l, count, k, make); return l; }));
    }

    /** A row that slides sideways, a bar under it and a button for the sheet with everything. width of one piece in dp; more shows everything. */
    static void strip(Screen a, LinearLayout c, String key, int count, int chosen, float width, IntFunction<View> make, Runnable more) {
        LinearLayout under = box(a, false);
        Row s = new Row(a);
        int side = c.getPaddingLeft(), base = Motion.keep(count);             // it runs to the edges of the card
        c.setClipToPadding(false);
        s.setPadding(side, 0, side, 0);
        Integer before = SLID.get(key);
        s.fill(count, dp(a, width), dp(a, 10), before != null ? before : -1 - Math.max(0, Math.min(chosen, count - 1)), i -> Motion.with(base + i, () -> make.apply(i)));
        LinearLayout.LayoutParams sp = wide(a, 10);
        sp.leftMargin = sp.rightMargin = -side;
        c.addView(s, sp);
        SlideBar bar = new SlideBar(a, s);
        under.addView(bar, new LinearLayout.LayoutParams(0, dp(a, 36), 1));
        TextView all = a.small(tr("app.see_all", count), v -> more.run());
        if (c == a.page) all.setBackground(round(a, 28, CARD));
        all.setPadding(dp(a, 16), dp(a, 9), dp(a, 16), dp(a, 9));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-2, -2);
        ap.leftMargin = dp(a, 16);
        under.addView(all, ap);
        c.addView(under, wide(a, 10));

        s.post(() -> {
            if (before != null && chosen >= 0 && chosen < count) s.reveal(chosen);
            SLID.put(key, s.getScrollX());
            s.getViewTreeObserver().addOnScrollChangedListener(() -> { if (s.isAttachedToWindow()) SLID.put(key, s.getScrollX()); });
        });
    }

    /** A sheet with all there is, scrolling down to line now. Lines are made when they come into sight; they are all as high as the first. A choice closes it. */
    static Dialog all(Screen a, int icon, String title, int count, int now, IntFunction<View> make) {
        LinearLayout c = box(a, true), list = box(a, true);
        Dialog d = a.sheet(c);
        header(a, c, icon, title, "");
        int base = Motion.keep(2 * count), most = Math.round(a.getResources().getDisplayMetrics().heightPixels * .66f);
        FrameLayout[] spots = new FrameLayout[count];
        IntConsumer fill = i -> {
            if (i < 0 || i >= count || spots[i].getChildCount() > 0) return;
            within = d;
            spots[i].addView(Motion.with(base + 2 * i, () -> make.apply(i)));
            within = null;
        };
        for (int i = 0; i < count; i++) list.addView(spots[i] = new FrameLayout(a));
        fill.accept(0);
        spots[0].measure(View.MeasureSpec.makeMeasureSpec(a.getResources().getDisplayMetrics().widthPixels - dp(a, 74), View.MeasureSpec.EXACTLY), 0);
        int one = spots[0].getMeasuredHeight(), high = Math.min(one * count, most), start = Math.max(0, Math.min(one * count - high, now * one - (high - one) / 2));
        for (FrameLayout f : spots) f.setMinimumHeight(one);
        IntConsumer see = y -> { for (int i = y / one; i <= (y + high) / one; i++) fill.accept(i); };
        see.accept(start);
        boolean[] there = {false};
        ScrollView s = new ScrollView(a) {
            @Override protected void onLayout(boolean x, int l, int t, int r, int b) {
                super.onLayout(x, l, t, r, b);
                if (!there[0]) { there[0] = true; scrollTo(0, start); }
            }
            @Override protected void onScrollChanged(int x, int y, int oldX, int oldY) { super.onScrollChanged(x, y, oldX, oldY); see.accept(y); }
        };
        s.addView(list);
        s.setScrollbarFadingEnabled(false);
        s.setScrollBarStyle(View.SCROLLBARS_OUTSIDE_OVERLAY);
        s.setPadding(0, 0, dp(a, 10), 0);
        LinearLayout.LayoutParams p = wide(a, 8);
        p.height = high;
        c.addView(s, p);
        c.addView(a.small(tr("app.close"), v -> d.dismiss()), wide(a, 14));
        d.show();
        return d;
    }
    /** What a tap does; when the thing tapped is on a sheet with everything, that closes first. To be called while the piece is made. */
    static View.OnClickListener then(Runnable act) {
        Dialog in = within;
        return v -> { if (in != null) in.dismiss(); act.run(); };
    }

    /** Scrolls the chosen one into sight. */
    static void show(ScrollView s, LinearLayout list) {
        s.post(() -> {
            for (int i = 0; i < list.getChildCount(); i++) {
                View row = list.getChildAt(i);
                boolean on = row.isSelected();
                for (int k = 0; !on && row instanceof ViewGroup && k < ((ViewGroup) row).getChildCount(); k++) on = ((ViewGroup) row).getChildAt(k).isSelected();
                if (on) { s.scrollTo(0, row.getTop() - (s.getHeight() - row.getHeight()) / 2); return; }
            }
        });
    }

    static void grid(Screen a, LinearLayout to, int count, IntFunction<View> make) { for (int k = 0; k < (count + 1) / 2; k++) pair(a, to, count, k, make); }
    /** Line k of a grid with two in a line. */
    private static void pair(Screen a, LinearLayout to, int count, int k, IntFunction<View> make) {
        LinearLayout r = box(a, false);
        r.setBaselineAligned(false);
        to.addView(r, wide(a, 10));
        for (int i = 2 * k; i < 2 * k + 2; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, i < count ? -2 : 1, 1);
            if (i % 2 == 1) lp.leftMargin = dp(a, 10);
            r.addView(i < count ? make.apply(i) : new Space(a), lp);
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
        t.setOnClickListener(then(() -> { a.picked = key; pick.run(); }));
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
    /** Shows a tile as chosen or not without making it again. */
    static void mark(Screen a, LinearLayout t, String name, int bg, boolean on) {
        t.setBackground(frame(a, bg, on));
        t.setSelected(on);
        ((TextView) t.getChildAt(1)).setText((on ? "✓ " : "") + name);
        Press.pop(t);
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

    /** A playlist's cover: colours of its own, always the same ones. The picture moves while it is on. */
    static Cover cover(Screen a, String id, String picture, boolean on) {
        Cover v = new Cover(a, picture, id.hashCode(), on);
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

    static final Map<String, Integer> ICONS = new HashMap<>();
    static {
        Object[] l = {"playlists", R.drawable.ic_music, "volume", R.drawable.ic_volume, "fallback", R.drawable.ic_bell, "stop", R.drawable.ic_touch, "snooze", R.drawable.ic_alarm,
                "connect", R.drawable.ic_wifi, "dark", R.drawable.ic_moon, "light", R.drawable.ic_sun, "clock", R.drawable.ic_clock, "pattern", R.drawable.ic_grid, "picker", R.drawable.ic_alarm,
                "press", R.drawable.ic_touch, "sounds", R.drawable.ic_volume, "ringBack", R.drawable.ic_palette, "ringPattern", R.drawable.ic_grid, "ringClock", R.drawable.ic_clock,
                "ringText", R.drawable.ic_edit, "permissions", R.drawable.ic_lock, "weather", R.drawable.ic_cloud};
        for (int i = 0; i < l.length; i += 2) ICONS.put((String) l[i], (Integer) l[i + 1]);
    }
}
