package vn.local.sleepspot.ui;

import static vn.local.sleepspot.ui.widget.Ui.*;

import android.view.*;
import android.widget.*;
import java.util.Map;
import java.util.function.Consumer;
import vn.local.sleepspot.core.Lang;
import vn.local.sleepspot.data.Languages;
import vn.local.sleepspot.ui.widget.Press;

/** One line for every language: its code, its own name, and its name in the language now shown. */
final class LanguageList {
    private LanguageList() {}

    /** row is the colour of the lines, mark that of the round codes; both depend on what the list lies on. */
    static void fill(Screen a, LinearLayout c, int row, int mark, Consumer<String> pick) {
        for (Map.Entry<String, String> l : Languages.all(a).entrySet()) {
            String id = l.getKey();
            boolean on = id.equals(Lang.id());
            LinearLayout r = box(a, false);
            r.setBackground(round(a, 18, row));
            r.setPadding(dp(a, 12), dp(a, 10), dp(a, 16), dp(a, 10));
            TextView code = Screen.center(text(a, id.split("-")[0].toUpperCase(java.util.Locale.ROOT), 14, on ? ON : TEXT, BOLD));
            code.setBackground(round(a, 21, on ? GOLD : mark));
            r.addView(code, new LinearLayout.LayoutParams(dp(a, 42), dp(a, 42)));
            LinearLayout t = a.label(l.getValue(), on ? "" : Languages.translated(id), DIM);
            t.setPadding(dp(a, 14), 0, 0, 0);
            r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            if (on) r.addView(text(a, "✓", 20, GOLD, BOLD));
            r.setMinimumHeight(dp(a, 64));
            r.setSelected(on);
            r.setOnClickListener(v -> { if (!on) { a.picked = id; pick.accept(id); } });
            if (on && a.picked.equals(id)) { a.picked = ""; Press.pop(r); } else Press.on(r);
            c.addView(r, wide(a, c.getChildCount() == 0 ? 0 : 8));
        }
    }
}
