package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.*;
import vn.local.sleepspot.R;
import vn.local.sleepspot.core.*;
import vn.local.sleepspot.data.Prefs;
import vn.local.sleepspot.ui.widget.*;
import vn.local.sleepspot.weather.Forecast;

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
                    Tiles.grid(a, c, l.size(), i -> {
                        Theme t = l.get(i);
                        return Tiles.tile(a, t.name(), t.bg, t.text, t == a.theme, sample(a, t.sleep, pattern),
                                () -> { Prefs.THEME.set(a, t.id); a.swap(); });
                    }));
        }
        a.fold("clock", tr("look.clock"), faces[clock], c -> clocks(a, c, 0, clock, i -> { Prefs.CLOCK.set(a, i); a.render(); }));
        a.fold("pattern", tr("look.card_pattern"), pats[pattern], c ->
                Tiles.grid(a, c, pats.length, i -> Tiles.tile(a, pats[i], BG, TEXT, i == pattern, sample(a, a.theme.sleep, i),
                        () -> { Prefs.PATTERN.set(a, i); a.render(); })));

        int picker = Prefs.PICKER.get(a);
        String[] pickers = TimeInput.names();
        a.fold("picker", tr("look.time_picker"), pickers[picker], c -> {
            Tiles.grid(a, c, pickers.length, i -> {
                PickerSample s = new PickerSample(a, i);
                s.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(a, 92)));
                return Tiles.tile(a, pickers[i], BG, TEXT, i == picker, s, () -> { Prefs.PICKER.set(a, i); a.render(); });
            });
            c.addView(a.small(tr("look.try_it"), v -> AlarmSheets.time(a, pickers[picker], 6, 30, null, (hour, min) -> {})), wide(a, 14));
        });

        a.head(tr("look.touch"));
        int press = Prefs.PRESS.get(a);
        String[] effects = Press.names();
        a.fold("press", tr("look.button_effect"), effects[press], c -> {
            Tiles.grid(a, c, effects.length, i -> {
                FrameLayout f = Tiles.high(a, new FrameLayout(a), 64);
                TextView b = Screen.center(text(a, "SleepSpot", 13, i == press ? ON : TEXT, BOLD));
                b.setBackground(round(a, 20, i == press ? GOLD : CARD));
                f.addView(b, new FrameLayout.LayoutParams(dp(a, 104), dp(a, 40), Gravity.CENTER));
                Press.demo(b, i);
                return Tiles.tile(a, effects[i], BG, TEXT, i == press, f, () -> { Prefs.PRESS.set(a, i); a.render(); });
            });
        });
        SoundList.draw(a);

        a.head(tr("look.alarm_screen"));
        a.page.addView(pill(a, R.drawable.ic_play, tr("look.preview"), GOLD, ON, v -> RingScreen.preview(a)), wide(a, 12));
        int back = Prefs.RING_BACK.get(a), pat = Prefs.RING_PATTERN.get(a), face = Prefs.RING_CLOCK.get(a);
        String[] backs = RingLook.names();
        a.fold("ringBack", tr("look.background"), backs[back], c -> Tiles.grid(a, c, backs.length, i -> {
            View v = new View(a);
            v.setBackground(round(a, 14, RingLook.colors(a.theme, i)));
            v.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(a, 72)));
            return Tiles.tile(a, backs[i], BG, TEXT, i == back, v, () -> { Prefs.RING_BACK.set(a, i); a.render(); });
        }));
        String motion = Prefs.RING_MOTION.get(a);
        boolean still = motion.isEmpty();
        List<String> moving = Motion.all();
        a.fold("ringPattern", tr("look.background_picture"), still ? pats[pat] : tr("motion." + motion), c -> {
            c.addView(text(a, tr("look.moving"), 14, DIM, BOLD));
            Tiles.grid(a, c, moving.size(), i -> {
                String id = moving.get(i);
                return Tiles.tile(a, tr("motion." + id), BG, TEXT, id.equals(motion), moving(a, id.equals("weather") ? sky(a) : id, back, 84), () -> {
                    Prefs.RING_MOTION.set(a, id);
                    a.render();
                    if (id.equals("weather") && Prefs.PLACE.get(a).isEmpty()) WeatherCard.where(a, false); else WeatherCard.onOpen(a);
                });
            });
            c.addView(text(a, tr("look.still"), 14, DIM, BOLD), wide(a, 20));
            Tiles.grid(a, c, pats.length, i -> Tiles.tile(a, pats[i], BG, TEXT, still && i == pat, sample(a, RingLook.colors(a.theme, back), i),
                    () -> { Prefs.RING_MOTION.set(a, ""); Prefs.RING_PATTERN.set(a, i); a.render(); }));
        });
        a.fold("ringClock", tr("look.ring_clock"), face < 0 ? tr("look.ring_clock_same") : faces[face], c -> {
            int style = face < 0 ? clock : face, size = Prefs.RING_SIZE.get(a);
            FrameLayout show = new FrameLayout(a);
            show.setBackground(card(a, RingLook.pattern(a), RingLook.colors(a.theme, back)));
            if (!still) show.addView(new Motion(a, motion.equals("weather") ? sky(a) : motion, 20));
            ClockFace big = new ClockFace(a, style, 0, WHITE, 0xB3FFFFFF, WHITE, 0x33000000);
            float full = ClockFace.height(style) / 100 * Math.min(1, 1.2f * 100 / ClockFace.height(style));      // everything fits at 150 %
            show.addView(big, new FrameLayout.LayoutParams(-1, dp(a, full * size), Gravity.CENTER));
            LinearLayout.LayoutParams sp = wide(a, 4);
            sp.height = dp(a, 196);
            c.addView(show, sp);
            a.ruler(c, tr("look.ring_clock"), 80, 150, 5, Math.round(size / 5f) * 5, n -> tr("look.size", n), n -> {
                Prefs.RING_SIZE.set(a, n);
                big.getLayoutParams().height = dp(a, full * n);
                big.requestLayout();
            });
            clocks(a, c, -1, face, i -> { Prefs.RING_CLOCK.set(a, i); a.render(); });
        });
        GreetingCard.draw(a);
        WeatherCard.draw(a);
    }

    /** Clock styles; from = -1 adds a first choice that follows the app's clock. */
    private static void clocks(Screen a, LinearLayout c, int from, int chosen, IntConsumer pick) {
        String[] faces = ClockFace.names();
        int app = Prefs.CLOCK.get(a);
        Tiles.grid(a, c, faces.length - from, n -> {
            int i = n + from;
            ClockFace f = new ClockFace(a, i < 0 ? app : i, SleepPlan.next(10, 9, System.currentTimeMillis()), TEXT, DIM, GOLD, CARD);
            f.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(a, 104)));
            return Tiles.tile(a, i < 0 ? tr("look.ring_clock_same_tile") : faces[i], BG, TEXT, i == chosen, f, () -> pick.accept(i));
        });
    }

    private static String sky(Screen a) {
        Weather.Now now = Forecast.at(a, System.currentTimeMillis());
        return now == null ? "clouds" : Weather.scene(now.sky, now.night);
    }
    private static View moving(Screen a, String scene, int back, float high) {
        FrameLayout f = Tiles.high(a, new FrameLayout(a), high);
        f.setBackground(round(a, 14, RingLook.colors(a.theme, back)));
        f.addView(new Motion(a, scene, 14));
        return f;
    }

    private static View sample(Screen a, int[] grad, int pattern) {
        TextView t = text(a, "06:30", 24, WHITE, BOLD);
        t.setPadding(dp(a, 14), dp(a, 12), 0, dp(a, 12));
        t.setBackground(card(a, pattern, grad));
        t.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return t;
    }
}
