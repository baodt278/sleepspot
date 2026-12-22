package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.app.Dialog;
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
            hello.setBackground(card(a, Prefs.PATTERN.get(a), on ? a.theme.ring : a.theme.sleep));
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
        LinearLayout c = box(a, true), list = box(a, true);
        Dialog d = a.sheet(c);
        Tiles.header(a, c, R.drawable.ic_language, tr("welcome.language"), "");
        fill(a, list, BG, id -> {
            d.dismiss();
            if (id.equals(Lang.id())) return;
            Prefs.LANGUAGE.set(a, id);
            a.swap();
        });
        ScrollView s = new ScrollView(a);
        s.setVerticalScrollBarEnabled(false);
        s.addView(list);
        LinearLayout.LayoutParams p = wide(a, 8);
        if (list.getChildCount() > 3) p.height = dp(a, 470);
        c.addView(s, p);
        show(s, list);
        d.show();
    }

    /** Scrolls the chosen one into sight. */
    static void show(ScrollView s, LinearLayout list) {
        s.post(() -> {
            for (int i = 0; i < list.getChildCount(); i++) {
                ViewGroup row = (ViewGroup) list.getChildAt(i);
                for (int k = 0; k < row.getChildCount(); k++)
                    if (row.getChildAt(k).isSelected()) s.scrollTo(0, row.getTop() - (s.getHeight() - row.getHeight()) / 2);
            }
        });
    }
}
