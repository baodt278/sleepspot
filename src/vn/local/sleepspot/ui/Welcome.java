package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import vn.local.sleepspot.R;
import vn.local.sleepspot.data.*;

/** Asked once, on a fresh install: the language, then three yes/no choices. All of them can be changed later. */
final class Welcome {
    private static final int STEPS = 4;

    private final Screen a;
    private final FrameLayout cover;
    private final View under;
    private final Runnable done;
    private int step;

    /** Call before anything is written to the settings: an empty file is what tells a new install from an update. */
    static void check(Screen a) {
        if (Prefs.of(a).getAll().isEmpty()) {
            Prefs.LANGUAGE.save(a, Languages.fromPhone(a));
            Languages.use(a);
            Prefs.WELCOME.save(a, true);
        }
    }
    static boolean due(Screen a) { return Prefs.WELCOME.get(a); }

    Welcome(Screen a, FrameLayout frame, Runnable done) {
        this.a = a; this.done = done;
        cover = new FrameLayout(a);
        cover.setBackgroundColor(BG);
        cover.setClickable(true);           // nothing underneath can be tapped
        under = frame.getChildAt(0);
        under.setVisibility(View.INVISIBLE);        // screen readers would find it otherwise
        frame.addView(cover, new FrameLayout.LayoutParams(-1, -1));
        draw(1);
    }

    /** Back goes to the question before; false on the first one, so the app closes as usual. */
    boolean back() {
        if (step == 0) return false;
        step--;
        draw(-1);
        return true;
    }

    private void draw(int from) {
        cover.removeAllViews();
        LinearLayout l = box(a, true);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setPadding(dp(a, 28), dp(a, 40), dp(a, 28), dp(a, 32));
        LinearLayout dots = box(a, false);
        for (int i = 0; i < STEPS; i++) {
            View d = new View(a);
            d.setBackground(round(a, 4, i == step ? GOLD : CARD));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(a, i == step ? 28 : 8), dp(a, 8));
            p.leftMargin = p.rightMargin = dp(a, 4);
            dots.addView(d, p);
        }
        l.addView(dots, new LinearLayout.LayoutParams(-2, -2));
        l.addView(new Space(a), step == 0 ? new LinearLayout.LayoutParams(1, dp(a, 36)) : new LinearLayout.LayoutParams(1, 0, 1));
        if (step == 0) language(l);
        else if (step == 1) ask(l, R.drawable.ic_volume, Prefs.RAISE, tr("welcome.volume"),
                tr("welcome.volume_why"));
        else if (step == 2) ask(l, R.drawable.ic_wifi, Prefs.WIFI, tr("welcome.wifi"),
                tr("welcome.wifi_why"));
        else ask(l, R.drawable.ic_music, Prefs.PRELOAD, tr("welcome.preload"),
                tr("welcome.preload_why"));
        cover.addView(l, new FrameLayout.LayoutParams(-1, -1));
        l.setAlpha(0);
        l.setTranslationX(dp(a, 40) * from);
        l.animate().alpha(1).translationX(0).setDuration(260).setInterpolator(new DecelerateInterpolator()).start();
    }

    private void language(LinearLayout l) {
        badge(l, R.drawable.ic_moon);
        words(l, "SleepSpot", tr("welcome.language"));
        ScrollView s = new ScrollView(a);
        LinearLayout list = box(a, true);
        LanguageList.fill(a, list, CARD, this::speak);
        s.addView(list);
        LinearLayout.LayoutParams p = wide(a, 24);
        p.height = 0; p.weight = 1;         // all the room there is; it scrolls when there are many
        l.addView(s, p);
        Tiles.show(s, list);
        l.addView(answer(tr("welcome.next"), true, this::next), wide(a, 20));
    }

    private void speak(String id) {
        Prefs.LANGUAGE.save(a, id);
        Languages.use(a);
        a.render();
        draw(0);
    }

    private void ask(LinearLayout l, int icon, Prefs.Key<Boolean> key, String question, String why) {
        badge(l, icon);
        words(l, question, why);
        l.addView(new Space(a), new LinearLayout.LayoutParams(1, 0, 1));
        Tiles.grid(a, l, 2, i -> {
            boolean yes = i == 0;
            FrameLayout f = Tiles.high(a, new FrameLayout(a), 84);
            f.setBackground(card(a, yes ? "stars" : "plain", yes ? a.theme.ring : new int[]{BG, BG}));
            f.addView(icon(a, yes ? R.drawable.ic_check : R.drawable.ic_close, yes ? WHITE : DIM, 40), new FrameLayout.LayoutParams(dp(a, 40), dp(a, 40), Gravity.CENTER));
            return Tiles.tile(a, yes ? tr("welcome.yes") : tr("welcome.no"), CARD, TEXT, key.get(a) == yes, f, () -> { key.save(a, yes); next(); });
        });
        TextView later = text(a, tr("welcome.change_later"), 13, DIM, BOLD);
        later.setGravity(Gravity.CENTER);
        l.addView(later, wide(a, 16));
    }

    private void next() {
        if (++step < STEPS) { draw(1); return; }
        Prefs.WELCOME.clear(a);
        under.setVisibility(View.VISIBLE);
        done.run();
        cover.animate().alpha(0).setDuration(300).withEndAction(() -> ((ViewGroup) cover.getParent()).removeView(cover)).start();
    }

    private void badge(LinearLayout l, int res) {
        FrameLayout f = new FrameLayout(a);
        f.setBackground(round(a, 48, CARD));
        f.addView(icon(a, res, GOLD, 44), new FrameLayout.LayoutParams(dp(a, 44), dp(a, 44), Gravity.CENTER));
        l.addView(f, new LinearLayout.LayoutParams(dp(a, 96), dp(a, 96)));
    }

    private void words(LinearLayout l, String big, String small) {
        TextView b = text(a, big, 26, TEXT, BOLD), s = text(a, small, 16, DIM, BOLD);
        b.setGravity(Gravity.CENTER);
        s.setGravity(Gravity.CENTER);
        s.setLineSpacing(0, 1.2f);
        l.addView(b, wide(a, 28));
        l.addView(s, wide(a, 14));
    }

    private TextView answer(String s, boolean main, Runnable act) { return pill(a, s, main ? GOLD : CARD, main ? ON : TEXT, v -> act.run()); }
}
