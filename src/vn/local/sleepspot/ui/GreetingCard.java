package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.text.*;
import android.view.View;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;
import vn.local.sleepspot.R;
import vn.local.sleepspot.core.Greeting;
import vn.local.sleepspot.data.Prefs;
import vn.local.sleepspot.ui.widget.RingLook;

/** What the alarm screen says: a new greeting every time, a ready-made one, or the user's own words. */
final class GreetingCard {
    private GreetingCard() {}

    /** One that could come up right now, for the preview. */
    static String random() { return Greeting.random(new Random(), Calendar.getInstance().get(Calendar.HOUR_OF_DAY), ""); }

    static void draw(Screen a) {
        String now = Prefs.RING_HELLO.get(a);
        boolean random = now.equals(Greeting.RANDOM), own = !random && !Greeting.all().contains(now);
        a.fold("ringText", tr("look.ring_text"), random ? tr("look.greeting_random") : RingLook.greeting(a, "")[0], c -> {
            LinearLayout show = box(a, true);
            show.setBackground(card(a, Prefs.RING_PATTERN.get(a), RingLook.colors(a.theme, Prefs.RING_BACK.get(a))));
            show.setPadding(dp(a, 16), dp(a, 20), dp(a, 16), dp(a, 20));
            TextView big = Screen.center(text(a, "", 19, WHITE, BOLD)), small = Screen.center(text(a, "", 14, 0xD9FFFFFF, BOLD));
            show.addView(big, wide(a, 0));
            show.addView(small, wide(a, 4));
            Runnable say = () -> { String[] s = RingLook.greeting(a, random()); big.setText(s[0]); small.setText(s[1]); small.setVisibility(s[1].isEmpty() ? View.GONE : View.VISIBLE); };
            say.run();
            c.addView(show, wide(a, 4));

            Consumer<String> pick = id -> { Prefs.RING_HELLO.set(a, id); a.render(); };
            if (random) c.addView(a.small(tr("look.greeting_another"), v -> say.run()), wide(a, 10));
            Tiles.line(a, c, tr("look.greeting_random"), tr("look.greeting_random_note"), random, () -> pick.accept(Greeting.RANDOM));
            Tiles.line(a, c, tr("look.greeting_own"), tr("look.greeting_own_note"), own, () -> pick.accept(Greeting.OWN));
            if (own) {
                c.addView(field(a, tr("hello.time"), Prefs.RING_TEXT, 80, say), wide(a, 8));
                c.addView(field(a, tr("look.greeting_more"), Prefs.RING_NOTE, 140, say), wide(a, 8));
            }
            for (String id : Greeting.all()) Tiles.line(a, c, tr("hello." + id), tr("hello." + id + "_note"), id.equals(now), () -> pick.accept(id));

            a.toggle(c, R.drawable.ic_moon, tr("look.moon_picture"), "", Prefs.RING_MOON.get(a), on -> Prefs.RING_MOON.set(a, on));
            a.toggle(c, R.drawable.ic_music, tr("look.song_name"), "", Prefs.RING_SONG.get(a), on -> Prefs.RING_SONG.set(a, on));
        });
    }

    private static EditText field(Screen a, String hint, Prefs.Key<String> key, int max, Runnable changed) {
        EditText e = a.field(hint, key.get(a));
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence x, int b, int n, int m) {}
            public void onTextChanged(CharSequence x, int b, int n, int m) {}
            public void afterTextChanged(Editable x) { key.set(a, x.toString().trim()); changed.run(); }
        });
        return e;
    }
}
