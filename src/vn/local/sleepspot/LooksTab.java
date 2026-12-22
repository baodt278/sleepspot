package vn.local.sleepspot;

import static vn.local.sleepspot.Ui.*;

import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.*;

final class LooksTab {
    static void draw(MainActivity a) {
        SharedPreferences p = Alarms.prefs(a);
        a.title(tr("Giao diện", "Look"));

        a.head(tr("Ứng dụng", "App"));
        String[] faces = ClockFace.names(), pats = patterns();
        int clock = p.getInt("clock", 0);
        a.fold("clock", tr("Đồng hồ", "Clock"), faces[clock], true, c -> clocks(a, c, 0, clock, i -> { p.edit().putInt("clock", i).apply(); a.render(); }));
        a.fold("pattern", tr("Họa tiết trên thẻ", "Card pattern"), pats[a.pattern()], false, c ->
                grid(a, c, pats.length, i -> tile(a, pats[i], BG, TEXT, i == a.pattern(), sample(a, a.theme.sleep, i),
                        v -> { p.edit().putInt("pattern", i).apply(); a.render(); })));
        int press = p.getInt("press", Press.SINK);
        String[] effects = Press.names();
        a.fold("press", tr("Hiệu ứng nút bấm", "Button effect"), effects[press], false, c -> {
            for (int n = 0; n < effects.length; n++) {
                int i = n;
                a.choice(c, effects[i], "", i == press, () -> { p.edit().putInt("press", i).apply(); a.render(); });
            }
        });
        for (boolean light : new boolean[]{false, true}) {
            List<Theme> l = new ArrayList<>();
            for (Theme t : Theme.ALL) if (t.light == light) l.add(t);
            String now = a.theme.light == light ? a.theme.name() : tr(l.size() + " màu", l.size() + " themes");
            a.fold(light ? "light" : "dark", light ? tr("Màu sáng", "Light themes") : tr("Màu tối", "Dark themes"), now, false, c ->
                    grid(a, c, l.size(), i -> {
                        Theme t = l.get(i);
                        return tile(a, t.name(), t.bg, t.text, t == a.theme, sample(a, t.sleep, a.pattern()),
                                v -> { p.edit().putString("theme", t.id).apply(); a.swap(); });
                    }));
        }

        a.head(tr("Màn hình báo thức", "Alarm screen"));
        a.page.addView(pill(a, tr("Xem trước", "Preview"), GOLD, ON, v -> RingActivity.preview(a)), wide(a, 12));
        int back = p.getInt("ringBack", 0), pat = p.getInt("ringPattern", 0), face = p.getInt("ringClock", -1), snooze = Alarms.snooze(a);
        String[] backs = RingLook.names();
        int stop = StopView.chosen(a);
        String[] ways = StopView.names(), about = StopView.notes();
        a.fold("stop", tr("Cách tắt báo thức", "How to stop the alarm"), ways[stop], true, c -> {
            for (int n = 0; n < ways.length; n++) {
                int i = n;
                a.choice(c, ways[i], about[i], i == stop, () -> { p.edit().putInt("stop", i).apply(); a.render(); });
            }
        });
        a.fold("ringBack", tr("Màu nền", "Background"), backs[back], false, c -> grid(a, c, backs.length, i -> {
            View v = new View(a);
            v.setBackground(round(a, 14, RingLook.colors(a.theme, i)));
            v.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(a, 72)));
            return tile(a, backs[i], BG, TEXT, i == back, v, x -> { p.edit().putInt("ringBack", i).apply(); a.render(); });
        }));
        a.fold("ringPattern", tr("Họa tiết nền", "Background pattern"), pats[pat], false, c ->
                grid(a, c, pats.length, i -> tile(a, pats[i], BG, TEXT, i == pat, sample(a, RingLook.colors(a.theme, back), i),
                        v -> { p.edit().putInt("ringPattern", i).apply(); a.render(); })));
        a.fold("ringClock", tr("Kiểu và cỡ đồng hồ", "Clock style and size"), face < 0 ? tr("Giống trong ứng dụng", "Same as the app") : faces[face], false, c -> {
            a.slider(c, 80, 150, p.getInt("ringSize", 125), n -> tr("Cỡ ", "Size ") + n + "%", false, n -> p.edit().putInt("ringSize", n).apply());
            clocks(a, c, -1, face, i -> { p.edit().putInt("ringClock", i).apply(); a.render(); });
        });
        String hello = p.getString("ringText", "");
        a.fold("ringText", tr("Lời chào và nội dung", "Greeting and contents"), hello.isEmpty() ? RingLook.hello(a) : hello, false, c -> {
            EditText e = a.field(RingLook.hello(a), hello);
            e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
            e.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence x, int b, int n, int m) {}
                public void onTextChanged(CharSequence x, int b, int n, int m) {}
                public void afterTextChanged(Editable x) { p.edit().putString("ringText", x.toString().trim()).apply(); }
            });
            c.addView(e, wide(a, 4));
            a.toggle(c, tr("Hình mặt trăng", "Moon picture"), "", p.getBoolean("ringMoon", true), on -> p.edit().putBoolean("ringMoon", on).apply());
            a.toggle(c, tr("Tên bài hát", "Song name"), "", p.getBoolean("ringSong", true), on -> p.edit().putBoolean("ringSong", on).apply());
        });
        a.fold("snooze", tr("Báo lại", "Snooze"), snooze(snooze), false, c ->
                a.slider(c, 0, 30, snooze, LooksTab::snooze, false, n -> p.edit().putInt("snooze", n).apply()));
    }

    private static String snooze(int n) { return n == 0 ? tr("Không có nút báo lại", "No snooze button") : tr("Sau " + n + " phút", "After " + n + " min"); }

    /** Clock styles; from = -1 adds a first choice that follows the app's clock. */
    private static void clocks(MainActivity a, LinearLayout c, int from, int chosen, IntConsumer pick) {
        String[] faces = ClockFace.names();
        int app = Alarms.prefs(a).getInt("clock", 0);
        grid(a, c, faces.length - from, n -> {
            int i = n + from;
            ClockFace f = new ClockFace(a, i < 0 ? app : i, Alarms.at(10, 9), TEXT, DIM, GOLD, CARD);
            f.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(a, 104)));
            return tile(a, i < 0 ? tr("Giống ứng dụng", "Same as app") : faces[i], BG, TEXT, i == chosen, f, v -> pick.accept(i));
        });
    }

    private static View sample(MainActivity a, int[] grad, int pattern) {
        TextView t = text(a, "06:30", 24, WHITE, BOLD);
        t.setPadding(dp(a, 14), dp(a, 12), 0, dp(a, 12));
        t.setBackground(card(a, pattern, grad));
        t.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        return t;
    }

    private static void grid(MainActivity a, LinearLayout to, int count, IntFunction<View> make) {
        LinearLayout r = null;
        for (int i = 0; i < count; i++) {
            if (i % 2 == 0) { r = box(a, false); to.addView(r, wide(a, 10)); }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            if (i % 2 == 1) lp.leftMargin = dp(a, 10);
            r.addView(make.apply(i), lp);
        }
        if (count % 2 == 1) r.addView(new Space(a), new LinearLayout.LayoutParams(0, 1, 1));
    }

    private static View tile(MainActivity a, String name, int bg, int fg, boolean on, View sample, View.OnClickListener l) {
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
