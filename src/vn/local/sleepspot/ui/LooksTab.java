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
        String[] faces = ClockFace.names();
        int clock = Prefs.CLOCK.get(a);
        String scene = scene(a);
        for (boolean light : new boolean[]{false, true}) {
            List<Theme> l = new ArrayList<>();
            for (Theme t : Theme.ALL) if (t.light == light) l.add(t);
            String title = light ? tr("look.light_themes") : tr("look.dark_themes"), now = a.theme.light == light ? a.theme.name() : tr("look.theme_count", l.size());
            a.fold(light ? "light" : "dark", title, now, c ->
                    Tiles.options(a, c, light ? R.drawable.ic_sun : R.drawable.ic_moon, title, l.size(), l.indexOf(a.theme), i -> {
                        Theme t = l.get(i);
                        return Tiles.tile(a, t.name(), t.bg, t.text, t == a.theme, sample(a, t.sleep, scene),
                                () -> { Prefs.THEME.set(a, t.id); a.swap(); });
                    }));
        }
        a.fold("clock", tr("look.clock"), faces[clock], c -> clocks(a, c, tr("look.clock"), 0, clock, i -> { Prefs.CLOCK.set(a, i); a.render(); }));
        a.fold("pattern", tr("look.card_picture"), tr("motion." + scene), c -> scenes(a, c, tr("look.card_picture"), Motion.all(false), scene, a.theme.sleep, id -> { Prefs.CARD_MOTION.set(a, id); a.render(); }));

        int picker = Prefs.PICKER.get(a);
        String[] pickers = TimeInput.names();
        a.fold("picker", tr("look.time_picker"), pickers[picker], c -> {
            Tiles.options(a, c, R.drawable.ic_clock, tr("look.time_picker"), pickers.length, picker, i -> {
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
            Tiles.options(a, c, R.drawable.ic_touch, tr("look.button_effect"), effects.length, press, i -> {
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
        int back = Prefs.RING_BACK.get(a), face = Prefs.RING_CLOCK.get(a);
        String[] backs = RingLook.names();
        String motion = RingLook.motion(a), sky = sky(a, motion);
        int[] colors = RingLook.colors(a.theme, back);
        a.fold("ringBack", tr("look.background"), backs[back], c -> Tiles.options(a, c, R.drawable.ic_palette, tr("look.background"), backs.length, back, i ->
                Tiles.tile(a, backs[i], BG, TEXT, i == back, moving(a, sky, RingLook.colors(a.theme, i)), () -> { Prefs.RING_BACK.set(a, i); a.render(); })));
        a.fold("ringPattern", tr("look.background_picture"), tr("motion." + motion), c -> scenes(a, c, tr("look.background_picture"), Motion.all(true), motion, colors, id -> {
            Prefs.RING_MOTION.set(a, id);
            a.render();
            if (id.equals("weather") && Prefs.PLACE.get(a).isEmpty()) WeatherCard.where(a, false); else WeatherCard.onOpen(a);
        }));
        a.fold("ringClock", tr("look.ring_clock"), face < 0 ? tr("look.ring_clock_same") : faces[face], c -> {
            int style = face < 0 ? clock : face, size = Prefs.RING_SIZE.get(a);
            FrameLayout show = new FrameLayout(a);
            show.setBackground(card(a, sky, colors));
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
            clocks(a, c, tr("look.ring_clock"), -1, face, i -> { Prefs.RING_CLOCK.set(a, i); a.render(); });
        });
        GreetingCard.draw(a);
        WeatherCard.draw(a);
    }

    /** Clock styles; from = -1 adds a first choice that follows the app's clock. */
    private static void clocks(Screen a, LinearLayout c, String title, int from, int chosen, IntConsumer pick) {
        String[] faces = ClockFace.names();
        int app = Prefs.CLOCK.get(a);
        Tiles.options(a, c, R.drawable.ic_clock, title, faces.length - from, chosen - from, n -> {
            int i = n + from;
            ClockFace f = new ClockFace(a, i < 0 ? app : i, SleepPlan.next(10, 9, System.currentTimeMillis()), TEXT, DIM, GOLD, CARD);
            f.sample = true;
            f.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(a, 104)));
            return Tiles.tile(a, i < 0 ? tr("look.ring_clock_same_tile") : faces[i], BG, TEXT, i == chosen, f, () -> pick.accept(i));
        });
    }

    private static void scenes(Screen a, LinearLayout c, String title, List<String> ids, String chosen, int[] colors, Consumer<String> pick) {
        Tiles.options(a, c, R.drawable.ic_grid, title, ids.size(), ids.indexOf(chosen), i -> {
            String id = ids.get(i);
            return Tiles.tile(a, tr("motion." + id), BG, TEXT, id.equals(chosen), moving(a, sky(a, id), colors), () -> pick.accept(id));
        });
    }
    private static String sky(Screen a, String id) { return RingLook.scene(id, Forecast.at(a, System.currentTimeMillis())); }
    private static View moving(Screen a, String scene, int[] colors) {
        View v = Tiles.high(a, new View(a), 92);
        v.setBackground(card(a, scene, colors));
        return v;
    }

    private static View sample(Screen a, int[] colors, String scene) {
        TextView t = text(a, "06:30", 24, WHITE, BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(a, 14), 0, 0, 0);
        t.setBackground(card(a, scene, colors, Motion.LEFT));
        return Tiles.high(a, t, 72);
    }
}
