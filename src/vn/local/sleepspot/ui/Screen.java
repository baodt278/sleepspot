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

    LinearLayout page;
    int tab;
    String picked = "";               // name of what was just chosen, so its new view plays the press effect
    Theme theme;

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

    LinearLayout panel(String name) {
        LinearLayout c = box(this, true);
        c.setBackground(round(this, 20, CARD));
        c.setPadding(dp(this, 18), dp(this, 16), dp(this, 18), dp(this, 16));
        c.addView(text(this, name, 17, TEXT, BOLD));
        page.addView(c, wide(this, 16));
        return c;
    }

    /** A card whose contents fold away; it remembers whether it was open. */
    void fold(String key, String name, String now, Consumer<LinearLayout> fill) { fold(key, name, now, false, fill); }
    void fold(String key, String name, String now, boolean openAtFirst, Consumer<LinearLayout> fill) {
        Prefs.Key<Boolean> saved = Prefs.open(key, openAtFirst);
        boolean[] open = {saved.get(this)};
        LinearLayout c = box(this, true), head = box(this, false), body = box(this, true);
        c.setBackground(round(this, 20, CARD));
        head.setBackground(round(this, 20, CARD));
        head.setPadding(dp(this, 18), dp(this, 14), dp(this, 14), dp(this, 14));
        head.setMinimumHeight(dp(this, 64));
        head.addView(label(name, now, DIM), new LinearLayout.LayoutParams(0, -2, 1));
        ImageView arrow = icon(this, R.drawable.ic_expand, DIM, 26);
        arrow.setRotation(open[0] ? 180 : 0);
        head.addView(arrow);
        body.setPadding(dp(this, 18), 0, dp(this, 18), dp(this, 18));
        body.setVisibility(open[0] ? View.VISIBLE : View.GONE);
        if (open[0]) fill.accept(body);
        head.setContentDescription(name + ", " + now + ", " + (open[0] ? tr("đang mở", "expanded") : tr("đang đóng", "collapsed")));
        head.setOnClickListener(v -> {
            open[0] = !open[0];
            saved.set(this, open[0]);
            if (open[0] && body.getChildCount() == 0) fill.accept(body);
            head.setContentDescription(name + ", " + now + ", " + (open[0] ? tr("đang mở", "expanded") : tr("đang đóng", "collapsed")));
            TransitionManager.beginDelayedTransition(page, new TransitionSet().addTransition(new ChangeBounds())
                    .addTransition(new Fade()).setDuration(240));
            body.setVisibility(open[0] ? View.VISIBLE : View.GONE);
            arrow.animate().rotation(open[0] ? 180 : 0).setDuration(240).start();
        });
        c.addView(head);
        c.addView(body);
        page.addView(c, wide(this, 16));
    }

    /** Small heading between groups of cards. */
    void head(String s) { page.addView(text(this, s, 15, DIM, BOLD), wide(this, 26)); }

    /** One line of a list where only one can be chosen. */
    void choice(LinearLayout c, String name, String note, boolean on, Runnable pick) {
        LinearLayout r = box(this, false);
        r.setPadding(0, dp(this, 8), 0, dp(this, 8));
        RadioButton b = new RadioButton(this);
        b.setChecked(on); b.setClickable(false);
        r.addView(b);
        LinearLayout t = label(name, note, DIM);
        t.setPadding(dp(this, 8), 0, 0, 0);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        r.setOnClickListener(v -> { picked = name; pick.run(); });
        if (on && picked.equals(name)) Press.pop(r); else Press.on(r);
        c.addView(r);
    }

    /** A name with a switch on the right. */
    void toggle(LinearLayout c, String name, String note, boolean on, Consumer<Boolean> save) {
        LinearLayout r = box(this, false);
        r.addView(label(name, note, DIM), new LinearLayout.LayoutParams(0, -2, 1));
        Switch s = new Switch(this);
        s.setChecked(on);
        s.setContentDescription(name);
        s.setOnCheckedChangeListener((v, x) -> save.accept(x));
        r.addView(s);
        r.setOnClickListener(v -> s.toggle());      // the whole line, not just the small switch
        c.addView(r, wide(this, 10));
    }

    /** Clicks on every step, higher to the right. With loudness, the click is as loud as the value. */
    void slider(LinearLayout c, int min, int max, int value, IntFunction<String> show, boolean loudness, IntConsumer save) {
        TextView v = text(this, show.apply(value), 28, GOLD, LIGHT);
        c.addView(v, wide(this, 6));
        SeekBar s = new SeekBar(this);
        s.setMin(min); s.setMax(max); s.setProgress(value);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int n, boolean user) {
                v.setText(show.apply(n));
                save.accept(n);
                if (!user) return;
                if (n == min || n == max) Clicks.lock(Screen.this);
                else Clicks.tick(Screen.this, 0.8f + 0.45f * (n - min) / (max - min), loudness ? 0.1f + 0.9f * n / 100 : .8f);
                b.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) { b.post(() -> render()); }      // the card shows the value in its heading
        });
        c.addView(s, wide(this, 8));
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
        TextView t = small(tr("Xóa", "Delete"), null);
        t.setTextColor(bad());
        boolean[] armed = {false};
        t.setOnClickListener(v -> {
            if (armed[0]) { act.run(); return; }
            armed[0] = true;
            t.setText(tr("Chạm lần nữa để xóa", "Tap again to delete"));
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
        Dialog d = new Dialog(this);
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
        r.addView(pill(this, tr("Thôi", "Cancel"), BG, TEXT, v -> d.dismiss()), new LinearLayout.LayoutParams(0, -2, 2));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 3);
        p.leftMargin = dp(this, 10);
        r.addView(pill(this, yes, GOLD, ON, v -> { if (close) d.dismiss(); act.run(); }), p);
        c.addView(r, wide(this, 20));
    }

    static TextView center(TextView t) { t.setGravity(Gravity.CENTER); return t; }
}
