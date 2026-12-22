package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.graphics.drawable.GradientDrawable;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.*;
import vn.local.sleepspot.core.SleepPlan;
import vn.local.sleepspot.data.Prefs;
import vn.local.sleepspot.ui.widget.*;

/** The third tab: how the app and the alarm screen look and feel. */
final class LooksTab {
    static void draw(Screen a) {
        a.title(tr("app.tab_look"));

        a.head(tr("look.app"));
        String[] faces = ClockFace.names(), pats = patterns();
        int clock = Prefs.CLOCK.get(a), pattern = Prefs.PATTERN.get(a);
        for (boolean light : new boolean[]{false, true}) {
            List<Theme> l = new ArrayList<>();
            for (Theme t : Theme.ALL) if (t.light == light) l.add(t);
            String now = a.theme.light == light ? a.theme.name() : tr("look.theme_count", l.size());
            a.fold(light ? "light" : "dark", light ? tr("look.light_themes") : tr("look.dark_themes"), now, c ->
                    grid(a, c, l.size(), i -> {
                        Theme t = l.get(i);
                        return tile(a, t.name(), t.bg, t.text, t == a.theme, sample(a, t.sleep, pattern),
                                v -> { Prefs.THEME.set(a, t.id); a.swap(); });
                    }));
        }
        a.fold("clock", tr("look.clock"), faces[clock], c -> clocks(a, c, 0, clock, i -> { Prefs.CLOCK.set(a, i); a.render(); }));
        a.fold("pattern", tr("look.card_pattern"), pats[pattern], c ->
                grid(a, c, pats.length, i -> tile(a, pats[i], BG, TEXT, i == pattern, sample(a, a.theme.sleep, i),
                        v -> { Prefs.PATTERN.set(a, i); a.render(); })));

        int picker = Prefs.PICKER.get(a);
        String[] pickers = TimeInput.names();
        a.fold("picker", tr("look.time_picker"), pickers[picker], c -> {
            grid(a, c, pickers.length, i -> {
                PickerSample s = new PickerSample(a, i);
                s.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(a, 92)));
                return tile(a, pickers[i], BG, TEXT, i == picker, s, v -> { Prefs.PICKER.set(a, i); a.render(); });
            });
            c.addView(a.small(tr("look.try_it"), v -> AlarmSheets.time(a, pickers[picker], 6, 30, null, (hour, min) -> {})), wide(a, 14));
        });

        a.head(tr("look.touch"));
        int press = Prefs.PRESS.get(a);
        String[] effects = Press.names();
        a.fold("press", tr("look.button_effect"), effects[press], c -> {
            for (int n = 0; n < effects.length; n++) {
                int i = n;
                a.choice(c, effects[i], "", i == press, () -> { Prefs.PRESS.set(a, i); a.render(); });
            }
        });
        SoundList.draw(a);

        a.head(tr("look.alarm_screen"));
        a.page.addView(pill(a, tr("look.preview"), GOLD, ON, v -> RingScreen.preview(a)), wide(a, 12));
        int back = Prefs.RING_BACK.get(a), pat = Prefs.RING_PATTERN.get(a), face = Prefs.RING_CLOCK.get(a);
        String[] backs = RingLook.names();
        a.fold("ringBack", tr("look.background"), backs[back], c -> grid(a, c, backs.length, i -> {
            View v = new View(a);
            v.setBackground(round(a, 14, RingLook.colors(a.theme, i)));
            v.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(a, 72)));
            return tile(a, backs[i], BG, TEXT, i == back, v, x -> { Prefs.RING_BACK.set(a, i); a.render(); });
        }));
        a.fold("ringPattern", tr("look.background_pattern"), pats[pat], c ->
                grid(a, c, pats.length, i -> tile(a, pats[i], BG, TEXT, i == pat, sample(a, RingLook.colors(a.theme, back), i),
                        v -> { Prefs.RING_PATTERN.set(a, i); a.render(); })));
        a.fold("ringClock", tr("look.ring_clock"), face < 0 ? tr("look.ring_clock_same") : faces[face], c -> {
            a.slider(c, 80, 150, Prefs.RING_SIZE.get(a), n -> tr("look.size", n), n -> Prefs.RING_SIZE.set(a, n));
            clocks(a, c, -1, face, i -> { Prefs.RING_CLOCK.set(a, i); a.render(); });
        });
        String hello = Prefs.RING_TEXT.get(a);
        a.fold("ringText", tr("look.ring_text"), hello.isEmpty() ? RingLook.hello() : hello, c -> {
            EditText e = a.field(RingLook.hello(), hello);
            e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
            e.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence x, int b, int n, int m) {}
                public void onTextChanged(CharSequence x, int b, int n, int m) {}
                public void afterTextChanged(Editable x) { Prefs.RING_TEXT.set(a, x.toString().trim()); }
            });
            c.addView(e, wide(a, 4));
            a.toggle(c, tr("look.moon_picture"), "", Prefs.RING_MOON.get(a), on -> Prefs.RING_MOON.set(a, on));
            a.toggle(c, tr("look.song_name"), "", Prefs.RING_SONG.get(a), on -> Prefs.RING_SONG.set(a, on));
        });
    }

    /** Clock styles; from = -1 adds a first choice that follows the app's clock. */
    private static void clocks(Screen a, LinearLayout c, int from, int chosen, IntConsumer pick) {
        String[] faces = ClockFace.names();
        int app = Prefs.CLOCK.get(a);
        grid(a, c, faces.length - from, n -> {
            int i = n + from;
            ClockFace f = new ClockFace(a, i < 0 ? app : i, SleepPlan.next(10, 9, System.currentTimeMillis()), TEXT, DIM, GOLD, CARD);
            f.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(a, 104)));
            return tile(a, i < 0 ? tr("look.ring_clock_same_tile") : faces[i], BG, TEXT, i == chosen, f, v -> pick.accept(i));
        });
    }

    private static View sample(Screen a, int[] grad, int pattern) {
        TextView t = text(a, "06:30", 24, WHITE, BOLD);
        t.setPadding(dp(a, 14), dp(a, 12), 0, dp(a, 12));
        t.setBackground(card(a, pattern, grad));
        t.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return t;
    }

    private static void grid(Screen a, LinearLayout to, int count, IntFunction<View> make) {
        LinearLayout r = null;
        for (int i = 0; i < count; i++) {
            if (i % 2 == 0) { r = box(a, false); to.addView(r, wide(a, 10)); }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            if (i % 2 == 1) lp.leftMargin = dp(a, 10);
            r.addView(make.apply(i), lp);
        }
        if (count % 2 == 1) r.addView(new Space(a), new LinearLayout.LayoutParams(0, 1, 1));
    }

    private static View tile(Screen a, String name, int bg, int fg, boolean on, View sample, View.OnClickListener l) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg); d.setCornerRadius(dp(a, 20));
        d.setStroke(dp(a, on ? 3 : 1), on ? GOLD : (DIM & 0xFFFFFF) | 0x55000000);
        LinearLayout t = box(a, true);
        t.setBackground(d);
        t.setPadding(dp(a, 10), dp(a, 10), dp(a, 10), dp(a, 12));
        t.addView(sample);
        TextView n = text(a, (on ? "✓ " : "") + name, 13, fg, BOLD);
        n.setSingleLine(true); n.setEllipsize(TextUtils.TruncateAt.END);
        t.addView(n, wide(a, 8));
        t.setOnClickListener(v -> { a.picked = name; l.onClick(v); });
        if (on && a.picked.equals(name)) Press.pop(t); else Press.on(t);
        return t;
    }
}
