package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.app.*;
import android.graphics.drawable.*;
import android.text.TextUtils;
import android.transition.*;
import android.view.*;
import android.widget.*;
import java.util.function.*;
import vn.local.sleepspot.R;
import vn.local.sleepspot.data.Prefs;
import vn.local.sleepspot.ui.widget.*;

/** What the tabs draw on: one scrolling page, and the cards, rows and sheets they are made of. */
abstract class Screen extends Activity {
    static final int SLEEP = 0, ALARM = 1, LOOKS = 2, SETTINGS = 3;

    private static final int KEPT = 24;               // moving pictures a card can have, at most: see Motion.keep
    LinearLayout page;
    int tab;
    String picked = "";               // name of what was just chosen, so its new view plays the press effect
    Theme theme;
    boolean fresh;                    // the page is new and not just drawn again: its pieces come in one by one

    /** Draws the open tab again. */
    abstract void render();
    /** Opens a tab at its top. */
    abstract void go(int tab);
    /** Shows a new theme or language with a cross-fade. */
    abstract void swap();

    /** The gradient of the time cards; it differs between the two ways to choose a time. */
    abstract int[] cardColors();

    int good() { return theme.light ? 0xFF1E7D47 : 0xFF6FD99B; }
    int bad() { return theme.light ? 0xFFB3261E : 0xFFFF8A80; }

    // ---- on the page ----

    void title(String s) { page.addView(text(this, s, 28, TEXT, BOLD)); }

    LinearLayout panel(int icon, String name) {
        LinearLayout c = box(this, true);
        c.setBackground(round(this, 20, CARD));
        c.setPadding(dp(this, 14), dp(this, 14), dp(this, 14), dp(this, 16));
        Tiles.header(this, c, icon, name, "");
        page.addView(c, wide(this, 16));
        return c;
    }

    private static final java.util.Map<String, Integer> TALL = new java.util.HashMap<>();      // how high the inside of each card was
    /** A card whose contents fold away; it remembers whether it was open. Returns the line with what is set now. */
    TextView fold(String key, String name, String now, Consumer<LinearLayout> fill) { return fold(key, name, now, false, fill); }
    TextView fold(String key, String name, String now, boolean openAtFirst, Consumer<LinearLayout> fill) {
        Prefs.Key<Boolean> saved = Prefs.open(key, openAtFirst);
        boolean[] open = {saved.get(this)};
        LinearLayout c = box(this, true), head = box(this, false);
        Later body = new Later(this);
        c.setBackground(round(this, 20, CARD));
        head.setBackground(round(this, 20, CARD));
        head.setPadding(dp(this, 14), dp(this, 14), dp(this, 14), dp(this, 14));
        head.setMinimumHeight(dp(this, 64));
        head.addView(Tiles.badge(this, Tiles.ICONS.get(key), BG, GOLD));
        LinearLayout says = label(name, now, DIM);
        head.addView(says, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView arrow = icon(this, R.drawable.ic_expand, DIM, 26);
        arrow.setRotation(open[0] ? 180 : 0);
        head.addView(arrow);
        body.setPadding(dp(this, 18), 0, dp(this, 18), dp(this, 18));
        body.setVisibility(open[0] ? View.VISIBLE : View.GONE);
        int number = Motion.keep(KEPT);
        Consumer<LinearLayout> make = b -> Motion.with(number, () -> { fill.accept(b); return null; });
        body.addOnLayoutChangeListener((v, l, t, right, b, l0, t0, r0, b0) -> { if (body.tall() > 0) TALL.put(key, body.tall()); });
        if (open[0]) body.fill(TALL.getOrDefault(key, 0), make);
        head.setContentDescription(name + ", " + now + ", " + (open[0] ? tr("app.expanded") : tr("app.collapsed")));
        head.setOnClickListener(v -> {
            open[0] = !open[0];
            saved.set(this, open[0]);
            if (open[0]) { body.removeAllViews(); body.fill(0, make); Enter.play(body); }
            head.setContentDescription(name + ", " + now + ", " + (open[0] ? tr("app.expanded") : tr("app.collapsed")));
            TransitionManager.beginDelayedTransition(page, new TransitionSet().addTransition(new ChangeBounds())
                    .addTransition(new Fade()).setDuration(240));
            body.setVisibility(open[0] ? View.VISIBLE : View.GONE);
            arrow.animate().rotation(open[0] ? 180 : 0).setDuration(240).start();
        });
        c.addView(head);
        c.addView(body);
        page.addView(c, wide(this, 16));
        return (TextView) says.getChildAt(1);
    }

    /** Small heading between groups of cards. */
    void head(String s) { page.addView(text(this, s, 15, DIM, BOLD), wide(this, 26)); }

    /** A picture and a name with a switch on the right; the picture lights up when it is on. */
    void toggle(LinearLayout c, int icon, String name, String note, boolean on, Consumer<Boolean> save) {
        LinearLayout r = box(this, false);
        r.addView(Tiles.badge(this, icon, on ? GOLD : BG, on ? ON : DIM));
        r.addView(Tiles.wrap(label(name, note, DIM)), new LinearLayout.LayoutParams(0, -2, 1));
        Switch s = new Switch(this);
        s.setChecked(on);
        s.setContentDescription(name);
        s.setOnCheckedChangeListener((v, x) -> { save.accept(x); r.postDelayed(this::render, 220); });
        r.addView(s);
        r.setOnClickListener(v -> s.toggle());      // the whole line, not just the small switch
        c.addView(r, wide(this, 12));
    }

    /** A ruler to pull with the value above it; save runs on every step. */
    void ruler(LinearLayout c, String name, int min, int max, int step, int value, IntFunction<String> show, IntConsumer save) {
        LinearLayout.LayoutParams p = wide(this, 8);
        p.height = dp(this, 50 + Ticks.HEAD);
        c.addView(new Ticks(this, name, min, max, step, value, show, save, this::render), p);
    }

    // ---- inside a card or a sheet ----

    /** Name on the left with a small note under it. */
    LinearLayout label(String name, String note, int noteColor) {
        LinearLayout t = box(this, true);
        TextView n = text(this, name, 16, TEXT, BOLD), w = text(this, note, 13, noteColor, BOLD);
        n.setSingleLine(true); n.setEllipsize(TextUtils.TruncateAt.END);
        w.setSingleLine(true); w.setEllipsize(TextUtils.TruncateAt.END);
        t.addView(n);
        if (!note.isEmpty()) t.addView(w);
        return t;
    }

    TextView small(String s, View.OnClickListener l) {
        TextView t = pill(this, s, BG, TEXT, l);
        t.setTextSize(14); t.setSingleLine(true);
        t.setPadding(dp(this, 4), dp(this, 11), dp(this, 4), dp(this, 11));
        return t;
    }

    /** Delete button that needs a second tap. */
    TextView delete(Runnable act) {
        TextView t = small(tr("app.delete"), null);
        t.setTextColor(bad());
        boolean[] armed = {false};
        t.setOnClickListener(v -> {
            if (armed[0]) { act.run(); return; }
            armed[0] = true;
            t.setText(tr("app.delete_again"));
        });
        return t;
    }
    /** Rounded text box used in the sheets. */
    EditText field(String hint, String value) {
        EditText e = new EditText(this);
        e.setTextColor(TEXT); e.setHintTextColor(DIM); e.setTextSize(16);
        e.setHint(hint); e.setText(value); e.setSingleLine(true);
        e.setBackground(round(this, 14, BG));
        e.setPadding(dp(this, 16), dp(this, 14), dp(this, 16), dp(this, 14));
        return e;
    }

    // ---- sheets ----

    /** Rounded panel that slides up from the bottom. */
    Dialog sheet(LinearLayout content) {
        content.setPadding(dp(this, 20), dp(this, 22), dp(this, 20), dp(this, 20));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD); bg.setCornerRadius(dp(this, 28));
        content.setBackground(bg);
        Enter.with(content);
        Dialog d = new Dialog(this);
        TestHands.sheet = d;
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setContentView(content);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new InsetDrawable(
                new ColorDrawable(0), dp(this, 12)));
        w.setLayout(-1, -2);
        w.setGravity(Gravity.BOTTOM);
        w.setDimAmount(0.6f);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
        w.setWindowAnimations(android.R.style.Animation_InputMethod);
        return d;
    }

    /** Cancel on the left, the main button on the right. With close, the main button closes the sheet too. */
    void buttons(LinearLayout c, Dialog d, String yes, boolean close, Runnable act) {
        LinearLayout r = box(this, false);
        r.addView(pill(this, tr("app.cancel"), BG, TEXT, v -> d.dismiss()), new LinearLayout.LayoutParams(0, -2, 2));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 3);
        p.leftMargin = dp(this, 10);
        r.addView(pill(this, yes, GOLD, ON, v -> { if (close) d.dismiss(); act.run(); }), p);
        c.addView(r, wide(this, 20));
    }

    static TextView center(TextView t) { t.setGravity(Gravity.CENTER); return t; }
}
