package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;
import vn.local.sleepspot.R;
import vn.local.sleepspot.core.Lang;
import vn.local.sleepspot.data.*;
import vn.local.sleepspot.ui.widget.*;

/** The languages as tiles, each one greeting in its own words. Used on first launch and in the Settings tab. */
final class LanguageList {
    private LanguageList() {}

    static void fill(Screen a, LinearLayout c, int bg, Consumer<String> pick) {
        List<Languages.Item> l = Languages.all(a);
        Tiles.grid(a, c, l.size(), i -> {
            Languages.Item it = l.get(i);
            boolean on = it.id.equals(Lang.id());
            TextView hello = Screen.center(text(a, it.hello, 17, WHITE, BOLD));
            hello.setMaxLines(2);
            hello.setPadding(dp(a, 8), 0, dp(a, 8), 0);
            hello.setBackground(card(a, scene(a), on ? a.theme.ring : a.theme.sleep, Motion.MIDDLE));
            LinearLayout t = Tiles.tile(a, it.name, bg, TEXT, on, Tiles.high(a, hello, 84), () -> pick.accept(it.id));
            TextView other = text(a, on ? tr("welcome.language_on") : Languages.translated(it.id), 12, DIM, BOLD);
            other.setSingleLine(true);
            t.addView(other);
            return t;
        });
    }

    /** The card in the Settings tab; it opens the sheet below. */
    static void row(Screen a) {
        // "Language" stays readable for someone who picked one they cannot read
        String title = tr("settings.language"), now = Lang.id();
        for (Languages.Item i : Languages.all(a)) if (i.id.equals(now)) now = i.name;
        LinearLayout r = box(a, false);
        r.setBackground(round(a, 20, CARD));
        r.setPadding(dp(a, 14), dp(a, 14), dp(a, 18), dp(a, 14));
        r.addView(Tiles.badge(a, R.drawable.ic_language, BG, GOLD));
        r.addView(a.label(title.equals("Language") ? title : title + " · Language", now, DIM), new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(text(a, "›", 26, DIM, BOLD));
        r.setOnClickListener(v -> sheet(a));
        a.page.addView(Press.on(r), wide(a, 16));
    }

    static void sheet(Screen a) {
        Tiles.all(a, R.drawable.ic_language, tr("welcome.language"), 1, 0, i -> {
            LinearLayout l = box(a, true);
            fill(a, l, BG, id -> {
                if (id.equals(Lang.id())) return;
                Prefs.LANGUAGE.set(a, id);
                a.swap();
            });
            return l;
        });
    }
}
