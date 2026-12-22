package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.app.Dialog;
import android.text.*;
import android.view.View;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;
import vn.local.sleepspot.R;
import vn.local.sleepspot.core.Greeting;
import vn.local.sleepspot.data.Prefs;
import vn.local.sleepspot.ui.widget.*;
import vn.local.sleepspot.weather.Forecast;

/** What the alarm screen says: a new greeting every time, a ready-made one, or the user's own words. */
final class GreetingCard {
    private GreetingCard() {}

    /** One that could come up right now, for the preview. */
    static String random() { return Greeting.random(new Random(), Calendar.getInstance().get(Calendar.HOUR_OF_DAY), ""); }

    static void draw(Screen a) {
        String now = RingLook.chosen(a);
        boolean random = now.equals(Greeting.RANDOM), own = now.equals(Greeting.OWN);
        a.fold("ringText", tr("look.ring_text"), random ? tr("look.greeting_random") : RingLook.greeting(a, "")[0], c -> {
            Consumer<String[]> say = sample(a, c, 4);
            say.accept(RingLook.greeting(a, random()));

            Consumer<String> pick = id -> { Prefs.RING_HELLO.set(a, id); a.render(); };
            if (random) c.addView(a.small(tr("look.greeting_another"), v -> say.accept(RingLook.greeting(a, random()))), wide(a, 10));
            boolean written = RingLook.written(a);
            List<String> ids = new ArrayList<>(Arrays.asList(Greeting.RANDOM, Greeting.OWN));
            ids.addAll(Greeting.all());
            Tiles.options(a, c, R.drawable.ic_edit, tr("look.ring_text"), ids.size(), ids.indexOf(now), i -> {
                String id = ids.get(i);
                if (i == 0) return tile(a, tr("look.greeting_random"), "?", random, () -> pick.accept(id));
                if (i == 1) return tile(a, tr("look.greeting_own"), written ? RingLook.own(a)[0] : tr("look.greeting_own_note"), own, () -> write(a));
                return tile(a, tr("hello." + id + "_note"), tr("hello." + id), id.equals(now), () -> pick.accept(id));
            });
        });

        LinearLayout c = box(a, true);
        c.setBackground(round(a, 20, CARD));
        c.setPadding(dp(a, 14), dp(a, 2), dp(a, 14), dp(a, 14));
        a.toggle(c, R.drawable.ic_music, tr("look.song_name"), tr("look.song_name_note"), Prefs.RING_SONG.get(a), on -> Prefs.RING_SONG.set(a, on));
        a.page.addView(c, wide(a, 16));
    }

    private static View tile(Screen a, String name, String says, boolean on, Runnable pick) {
        TextView t = Screen.center(text(a, says, says.length() < 2 ? 30 : 14, WHITE, BOLD));
        t.setMaxLines(3);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(dp(a, 8), dp(a, 4), dp(a, 8), dp(a, 4));
        t.setBackground(card(a, scene(a), RingLook.colors(a.theme, Prefs.RING_BACK.get(a)), Motion.MIDDLE));
        return Tiles.tile(a, name, BG, TEXT, on, Tiles.high(a, t, 84), pick);
    }
    private static String scene(Screen a) { return RingLook.scene(a, Forecast.at(a, System.currentTimeMillis())); }

    /** The user's own words. Nothing is kept until they are saved; saving nothing goes back to the usual greeting. */
    static void write(Screen a) {
        LinearLayout c = box(a, true);
        Dialog d = a.sheet(c);
        Tiles.header(a, c, R.drawable.ic_edit, tr("look.greeting_own"), tr("look.greeting_own_how"));
        Consumer<String[]> say = sample(a, c, 14);
        EditText hello = field(a, tr("hello.time"), Prefs.RING_TEXT.get(a), 80), note = field(a, tr("look.greeting_more"), Prefs.RING_NOTE.get(a), 140);
        Runnable show = () -> say.accept(RingLook.words(typed(hello), typed(note)));
        for (EditText e : new EditText[]{hello, note}) {
            c.addView(e, wide(a, 10));
            e.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence x, int b, int n, int m) {}
                public void onTextChanged(CharSequence x, int b, int n, int m) {}
                public void afterTextChanged(Editable x) { show.run(); }
            });
        }
        show.run();
        a.buttons(c, d, tr("app.save"), true, () -> {
            Prefs.RING_TEXT.set(a, typed(hello));
            Prefs.RING_NOTE.set(a, typed(note));
            Prefs.RING_HELLO.set(a, Greeting.OWN);
            a.render();
        });
        d.show();
    }
    private static String typed(EditText e) { return e.getText().toString().trim(); }

    private static EditText field(Screen a, String hint, String value, int max) {
        EditText e = a.field(hint, value);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        return e;
    }

    /** The words as they look on the alarm screen; the answer changes them. */
    private static Consumer<String[]> sample(Screen a, LinearLayout c, float top) {
        LinearLayout show = box(a, true);
        show.setBackground(card(a, scene(a), RingLook.colors(a.theme, Prefs.RING_BACK.get(a)), Motion.MIDDLE));
        show.setPadding(dp(a, 16), dp(a, 20), dp(a, 16), dp(a, 20));
        TextView big = Screen.center(text(a, "", 19, WHITE, BOLD)), small = Screen.center(text(a, "", 14, 0xD9FFFFFF, BOLD));
        show.addView(big, wide(a, 0));
        show.addView(small, wide(a, 4));
        c.addView(show, wide(a, top));
        return s -> { big.setText(s[0]); small.setText(s[1]); small.setVisibility(s[1].isEmpty() ? View.GONE : View.VISIBLE); };
    }
}
