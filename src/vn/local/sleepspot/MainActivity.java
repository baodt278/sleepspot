package vn.local.sleepspot;

import static vn.local.sleepspot.Ui.*;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.transition.*;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.function.*;

public class MainActivity extends Activity {
    private static final long MIN = 60_000L;
    /** Sleep lengths offered, in minutes, shortest first: two naps, then 1 to 6 full cycles. */
    private static final int[] LENGTHS = {15, 30, 90, 180, 270, 360, 450, 540};
    private static final int[] ICONS = {R.drawable.ic_moon, R.drawable.ic_alarm, R.drawable.ic_palette, R.drawable.ic_tune};

    LinearLayout page, nav;
    private FrameLayout frame;
    private ScrollView scroll;
    int tab;
    String picked = "";               // name of what was just chosen, so its new view plays the press effect
    Theme theme;
    private boolean wakeMode;
    private long bed;                 // chosen bedtime, 0 = now
    private int wakeH = 7, wakeM = 0;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable everyMinute = this::minute;

    @Override protected void onCreate(Bundle b) {
        theme = apply(this);
        super.onCreate(b);
        Welcome.check(this);
        Clicks.load(this);
        SharedPreferences p = Alarms.prefs(this);
        wakeH = p.getInt("wh", 7); wakeM = p.getInt("wm", 0);
        frame = new FrameLayout(this);
        setContentView(frame);
        build();
        tab = b != null ? b.getInt("tab") : getIntent().getIntExtra("tab", 0);
        int y = b != null ? b.getInt("y") : getIntent().getIntExtra("y", 0);
        scroll.post(() -> scroll.scrollTo(0, y));
        if (Welcome.due(this)) welcome = new Welcome(this, frame);
    }

    private Welcome welcome;

    /** All questions answered. Without the permissions the alarm cannot play, so go there next. */
    void welcomed() {
        welcome = null;
        go(SettingsTab.missing(this) ? 3 : 0);
        Updater.onOpen(this);
    }
    @Override public void onBackPressed() { if (welcome == null || !welcome.back()) super.onBackPressed(); }

    /** Everything that depends on the theme colours. */
    private void build() {
        LinearLayout root = box(this, true);
        root.setBackgroundColor(BG);
        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        page = box(this, true);
        page.setPadding(dp(this, 20), dp(this, 24), dp(this, 20), dp(this, 28));
        scroll.addView(page);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        nav = box(this, false);
        nav.setBackgroundColor(CARD);
        root.addView(nav, new LinearLayout.LayoutParams(-1, dp(this, 68)));
        frame.removeAllViews();
        frame.addView(root);
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("tab", tab); b.putInt("y", scroll.getScrollY()); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); tab = i.getIntExtra("tab", tab); if (i.hasExtra("y")) scroll.postDelayed(() -> scroll.scrollTo(0, i.getIntExtra("y", 0)), 400); }
    @Override protected void onResume() { super.onResume(); TestHands.front = this; if (Theme.of(this) != theme || EN != "en".equals(Alarms.prefs(this).getString("lang", "vi"))) { recreate(); return; } render(); h.postDelayed(everyMinute, MIN - System.currentTimeMillis() % MIN + 50); showDemo(); Updater.schedule(this); Preload.restoreVolume(this); Preload.warm(this); if (welcome == null) Updater.onOpen(this); }
    @Override protected void onPause() { TestHands.front = null; h.removeCallbacks(everyMinute); super.onPause(); }

    /** Changes the look or the language with a cross-fade instead of a flash. */
    void swap() {
        Bitmap before = Bitmap.createBitmap(frame.getWidth(), frame.getHeight(), Bitmap.Config.ARGB_8888);
        frame.draw(new Canvas(before));
        int y = scroll.getScrollY();
        if (Theme.of(this) == theme) lang(this);
        else {
            theme = apply(this);
            Window w = getWindow();
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(BG));
            w.setStatusBarColor(BG);
            w.setNavigationBarColor(CARD);
            w.getDecorView().setSystemUiVisibility(theme.light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0);
            build();
        }
        render();
        scroll.post(() -> scroll.scrollTo(0, y));
        ImageView old = new ImageView(this);
        old.setImageBitmap(before);
        old.setClickable(true);          // no taps on what is still changing
        frame.addView(old, new FrameLayout.LayoutParams(-1, -1));
        old.animate().alpha(0).setStartDelay(40).setDuration(380).withEndAction(() -> frame.removeView(old)).start();
    }

    /** Rounded text box used in the sheets. */
    EditText field(String hint, String value) {
        EditText e = new EditText(this);
        e.setTextColor(TEXT); e.setHintTextColor(DIM); e.setTextSize(16);
        e.setHint(hint); e.setText(value); e.setSingleLine(true);
        e.setBackground(round(this, 14, BG));
        e.setPadding(dp(this, 16), dp(this, 14), dp(this, 16), dp(this, 14));
        return e;
    }

    /** Name on the left with a small note under it. */
    LinearLayout label(String name, String note, int noteColor) {
        LinearLayout t = box(this, true);
        TextView n = text(this, name, 16, TEXT, BOLD), w = text(this, note, 13, noteColor, BOLD);
        n.setSingleLine(true); n.setEllipsize(TextUtils.TruncateAt.END);
        w.setSingleLine(true); w.setEllipsize(TextUtils.TruncateAt.END);
        t.addView(n);
        if (!note.isEmpty()) t.addView(w);
        return t;
    }

    /** Delete button that needs a second tap. */
    TextView delete(Runnable act) {
        TextView t = small(tr("Xóa", "Delete"), null);
        t.setTextColor(bad());
        boolean[] armed = {false};
        t.setOnClickListener(v -> {
            if (armed[0]) { act.run(); return; }
            armed[0] = true;
            t.setText(tr("Chạm lần nữa để xóa", "Tap again to delete"));
        });
        return t;
    }
    int good() { return theme.light ? 0xFF1E7D47 : 0xFF6FD99B; }
    int bad() { return theme.light ? 0xFFB3261E : 0xFFFF8A80; }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        if (code != SettingsTab.PICK || result != RESULT_OK || data == null || data.getData() == null) return;
        String error = Clicks.add(this, data.getData());
        Toast.makeText(this, error == null ? tr("Đã thêm âm thanh", "Sound added") : error, Toast.LENGTH_LONG).show();
        render();
    }

    static int demo;     // set only by TestReceiver, to look at the sheets without touching the phone
    private void showDemo() {
        int x = demo; demo = 0;
        if (x == 1) confirm(System.currentTimeMillis() + 464 * MIN); else if (x == 2) choose(); else if (x == 3) pickAlarm(System.currentTimeMillis() + 74 * MIN);
        else if (x == 4) MusicTab.add(this); else if (x == 5) MusicTab.edit(this, Playlists.all(this).get(0));
        else if (x == 7) MusicTab.checkAll(this);
        else if (x == 6) SettingsTab.edit(this, Clicks.all(this).get(0));
    }
    private void minute() { if (tab == 0) render(); h.postDelayed(everyMinute, MIN - System.currentTimeMillis() % MIN + 50); }

    void go(int t) { tab = t; render(); scroll.scrollTo(0, 0); }

    void render() {
        nav.removeAllViews();
        String[] names = {tr("Ngủ", "Sleep"), tr("Báo thức", "Alarm"), tr("Giao diện", "Look"), tr("Cài đặt", "Settings")};
        for (int i = 0; i < ICONS.length; i++) {
            int n = i, color = i == tab ? GOLD : DIM;
            LinearLayout item = box(this, true);
            item.setGravity(Gravity.CENTER);
            item.addView(icon(this, ICONS[i], color, 24));
            item.addView(text(this, names[i], 12, color, BOLD), new LinearLayout.LayoutParams(-2, -2));
            item.setOnClickListener(v -> { picked = "tab" + n; go(n); });
            if (picked.equals("tab" + i)) Press.pop(item); else Press.on(item);
            nav.addView(item, new LinearLayout.LayoutParams(0, -1, 1));
        }
        page.removeAllViews();
        if (tab == 0) sleep(); else if (tab == 1) MusicTab.draw(this); else if (tab == 2) LooksTab.draw(this); else SettingsTab.draw(this);
        picked = "";
    }

    // ---- Ngủ ----

    private void sleep() {
        long next = Alarms.next(this);
        if (next > System.currentTimeMillis()) active(next); else title(tr("Bạn định ngủ bao lâu?", "How long will you sleep?"));

        LinearLayout seg = box(this, false);
        seg.setBackground(round(this, 24, CARD));
        seg.setPadding(dp(this, 4), dp(this, 4), dp(this, 4), dp(this, 4));
        segment(seg, tr("Tôi đi ngủ lúc", "I go to bed at"), false);
        segment(seg, tr("Tôi muốn dậy lúc", "I want to wake at"), true);
        page.addView(seg, wide(this, 24));

        long start = bed == 0 ? System.currentTimeMillis() : bed;
        long wake = Alarms.at(wakeH, wakeM), fall = Alarms.prefs(this).getInt("fall", 14) * MIN;
        int style = Alarms.prefs(this).getInt("clock", 0);
        LinearLayout clock = box(this, true);
        clock.setBackground(round(this, 24, CARD));
        clock.setPadding(dp(this, 20), dp(this, 18), dp(this, 20), dp(this, 18));
        TextView what = text(this, wakeMode ? tr("Giờ dậy", "Wake-up time") : tr("Giờ đi ngủ", "Bedtime"), 15, GOLD, BOLD);
        what.setGravity(Gravity.CENTER);
        clock.addView(what, wide(this, 0));
        ClockFace pick = new ClockFace(this, style, wakeMode ? wake : bed, TEXT, DIM, GOLD, BG);
        LinearLayout.LayoutParams cp = wide(this, 18);
        cp.height = dp(this, ClockFace.height(style));
        cp.bottomMargin = dp(this, 18);
        clock.addView(pick, cp);
        TextView hint = text(this, !wakeMode && bed == 0 ? tr("Bây giờ · chạm để đổi giờ", "Now · tap to change") : tr("Chạm để đổi giờ", "Tap to change"), 13, DIM, BOLD);
        hint.setGravity(Gravity.CENTER);
        clock.addView(hint, wide(this, 0));
        clock.setOnClickListener(v -> choose());
        Press.on(clock);
        page.addView(clock, wide(this, 16));

        if (wakeMode) page.addView(pill(this, tr("Đặt báo thức ", "Set alarm for ") + hm(wake), GOLD, ON, v -> confirm(wake)), wide(this, 18));
        page.addView(text(this, (wakeMode ? tr("Nên lên giường lúc", "Go to bed at") : tr("Nên dậy lúc", "Wake up at")) + tr(" (đã tính " + fall / MIN + " phút để ngủ)", " (incl. " + fall / MIN + " min to fall asleep)"), 15, DIM, BOLD), wide(this, 28));

        int shown = 0;
        for (int n : LENGTHS) {
            long t = wakeMode ? wake - n * MIN - fall : (start + fall + n * MIN) / MIN * MIN;
            if (wakeMode && t < System.currentTimeMillis() - MIN) continue;
            shown++;
            card(t, n, wakeMode ? wake : t);
        }
        if (shown == 0) page.addView(text(this, tr("Sát giờ dậy quá rồi, không còn đủ để ngủ 15 phút.", "Too close to wake-up time for even a 15-minute nap."), 16, TEXT, BOLD), wide(this, 12));
    }

    private void active(long at) {
        LinearLayout c = box(this, true);
        c.setBackground(round(this, 24, CARD));
        c.setPadding(dp(this, 22), dp(this, 20), dp(this, 22), dp(this, 20));
        LinearLayout top = box(this, false);
        top.addView(icon(this, R.drawable.ic_alarm, GOLD, 22));
        TextView l = text(this, tr("Báo thức đang bật", "Alarm is on"), 14, GOLD, BOLD);
        l.setPadding(dp(this, 8), 0, 0, 0);
        top.addView(l);
        c.addView(top);
        LinearLayout row = box(this, false);
        LinearLayout left = box(this, true);
        left.addView(text(this, hm(at), 52, TEXT, LIGHT));
        left.addView(text(this, tr("Còn ", "In ") + left(at), 14, DIM, BOLD));
        row.addView(left, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(pill(this, tr("Hủy", "Cancel"), BG, TEXT, v -> { Alarms.cancel(this); Preload.stop(this); render(); }));
        c.addView(row);
        String from = Preload.note(this, at);
        if (!from.isEmpty()) {
            LinearLayout list = box(this, false);
            list.addView(icon(this, R.drawable.ic_music, DIM, 18));
            TextView t = text(this, from, 14, DIM, BOLD);
            t.setPadding(dp(this, 8), 0, 0, 0);
            list.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            c.addView(list, wide(this, 14));
        }
        if (Net.offline(this)) {
            c.addView(text(this, Net.auto(this) ? tr("Máy đang không có mạng. Wi‑Fi sẽ tự bật trước khi báo thức reo.", "No internet. Wi‑Fi will turn on by itself before the alarm.")
                    : tr("Máy đang không có mạng, báo thức sẽ dùng chuông mặc định.", "No internet, the default alarm sound will be used."), 14, Net.auto(this) ? DIM : bad(), BOLD), wide(this, 12));
            c.addView(small(tr("Bật Wi‑Fi hoặc dữ liệu di động", "Turn on Wi‑Fi or mobile data"), v -> Net.panel(this)), wide(this, 10));
        }
        page.addView(c, wide(this, 0));
    }

    private void segment(LinearLayout seg, String s, boolean mode) {
        boolean on = wakeMode == mode;
        TextView t = pill(this, s, on ? GOLD : CARD, on ? ON : DIM, v -> { wakeMode = mode; render(); });
        t.setTextSize(14);
        t.setPadding(dp(this, 4), dp(this, 11), dp(this, 4), dp(this, 11));
        seg.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    }

    int pattern() { return Alarms.prefs(this).getInt("pattern", 1); }

    private void card(long shown, int n, long alarm) {
        LinearLayout c = box(this, false);
        c.setBackground(Ui.card(this, pattern(), wakeMode ? theme.wake : theme.sleep));
        c.setPadding(dp(this, 20), dp(this, 14), dp(this, 20), dp(this, 14));
        LinearLayout left = box(this, true);
        left.addView(text(this, hm(shown), 34, WHITE, BOLD));
        left.addView(text(this, length(n), 14, 0xE0FFFFFF, BOLD));
        c.addView(left, new LinearLayout.LayoutParams(0, -2, 1));
        String label = n < 90 ? tr("Nghỉ trưa", "Nap") : n >= 450 ? tr("Khuyên dùng", "Recommended") : null;
        if (label != null) {
            TextView tag = text(this, label, 12, 0xFF1A1A2E, BOLD);
            tag.setBackground(round(this, 12, theme.light ? WHITE : GOLD));
            tag.setPadding(dp(this, 10), dp(this, 4), dp(this, 10), dp(this, 4));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.rightMargin = dp(this, 14);
            c.addView(tag, p);
        }
        c.addView(icon(this, R.drawable.ic_alarm, WHITE, 26));
        c.setOnClickListener(v -> confirm(alarm));
        Press.on(c);
        page.addView(c, wide(this, 10));
    }

    private static String length(int min) {
        if (min < 90) return tr("Chợp mắt " + min + " phút", min + "-minute nap");
        int n = min / 90;
        return n + tr(" chu kỳ · ", n == 1 ? " cycle · " : " cycles · ") + span(min);
    }
    private static String span(long min) {
        String m = min % 60 + tr(" phút", " min");
        return min < 60 ? m : min / 60 + tr(" giờ", " h") + (min % 60 == 0 ? "" : " " + m);
    }

    private void choose() {
        Calendar k = Calendar.getInstance();
        if (bed != 0) k.setTimeInMillis(bed);
        if (wakeMode) pickTime(tr("Bạn muốn dậy lúc mấy giờ?", "What time do you want to wake up?"), wakeH, wakeM, null, (hour, min) -> {
            wakeH = hour; wakeM = min;
            Alarms.prefs(this).edit().putInt("wh", hour).putInt("wm", min).apply();
            render();
        });
        else pickTime(tr("Bạn đi ngủ lúc mấy giờ?", "What time do you go to bed?"), k.get(Calendar.HOUR_OF_DAY), k.get(Calendar.MINUTE),
                () -> { bed = 0; render(); }, (hour, min) -> { bed = Alarms.at(hour, min); render(); });
    }

    /** Any alarm time at all, starting the wheels from the given moment. */
    private void pickAlarm(long from) {
        Calendar k = Calendar.getInstance();
        k.setTimeInMillis(from);
        pickTime(tr("Báo thức lúc mấy giờ?", "What time should it ring?"), k.get(Calendar.HOUR_OF_DAY), k.get(Calendar.MINUTE), null,
                (hour, min) -> confirm(Alarms.at(hour, min)));
    }

    private interface Time { void got(int hour, int min); }

    /** Scroll wheels for hour and minute, in the theme's colours. */
    private void pickTime(String title, int h0, int m0, Runnable now, Time done) {
        LinearLayout c = box(this, true);
        Dialog d = sheet(c);
        c.addView(center(text(this, title, 18, TEXT, BOLD)), wide(this, 0));
        LinearLayout wheels = box(this, false);
        wheels.setGravity(Gravity.CENTER);
        // Start a few teeth away and roll into place, so it reads as a gear straight away.
        GearWheel hour = new GearWheel(this, 24, h0 - 3, 0.82f, tr("Giờ", "Hour")), min = new GearWheel(this, 60, m0 - 6, 1.08f, tr("Phút", "Minute"));
        wheels.addView(hour, new LinearLayout.LayoutParams(dp(this, 118), dp(this, 220)));
        TextView colon = center(text(this, ":", 34, GOLD, BOLD));
        wheels.addView(colon, new LinearLayout.LayoutParams(dp(this, 30), -2));
        wheels.addView(min, new LinearLayout.LayoutParams(dp(this, 118), dp(this, 220)));
        d.setOnShowListener(x -> { hour.spinTo(h0, 650); min.spinTo(m0, 900); });
        c.addView(wheels, wide(this, 12));
        if (now != null) c.addView(pill(this, tr("Ngủ ngay bây giờ", "Sleep right now"), BG, TEXT, v -> { d.dismiss(); now.run(); }), wide(this, 12));
        buttons(c, d, tr("Chọn", "Choose"), () -> done.got(hour.value(), min.value()));
        d.show();
    }

    void confirm(long first) {
        long[] at = {first};
        LinearLayout c = box(this, true);
        Dialog d = sheet(c);
        LinearLayout hero = box(this, true);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setBackground(Ui.card(this, pattern(), wakeMode ? theme.wake : theme.sleep));
        hero.setPadding(dp(this, 20), dp(this, 22), dp(this, 20), dp(this, 22));
        LinearLayout.LayoutParams wrap = new LinearLayout.LayoutParams(-2, -2);
        hero.addView(icon(this, R.drawable.ic_alarm, WHITE, 28));
        TextView big = text(this, "", 64, WHITE, LIGHT), after = text(this, "", 15, 0xE0FFFFFF, BOLD);
        hero.addView(big, wrap);
        hero.addView(after, new LinearLayout.LayoutParams(wrap));
        Runnable show = () -> { big.setText(hm(at[0])); after.setText(tr("Reo sau ", "Rings in ") + left(at[0])); };
        show.run();
        hero.setOnClickListener(v -> { d.dismiss(); pickAlarm(at[0]); });
        c.addView(hero, wide(this, 0));
        LinearLayout edit = box(this, false);
        edit.addView(nudge(tr("−5 phút", "−5 min"), at, -5, show), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams mid = new LinearLayout.LayoutParams(0, -2, 1);
        mid.leftMargin = mid.rightMargin = dp(this, 8);
        edit.addView(small(tr("Đổi giờ", "Change"), v -> { d.dismiss(); pickAlarm(at[0]); }), mid);
        edit.addView(nudge(tr("+5 phút", "+5 min"), at, 5, show), new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(edit, wide(this, 12));
        LinearLayout song = box(this, false);
        song.setGravity(Gravity.CENTER);
        song.addView(icon(this, R.drawable.ic_music, GOLD, 20));
        TextView t = text(this, tr("Một bài ngẫu nhiên từ Spotify", "A random song from Spotify"), 15, DIM, BOLD);
        t.setPadding(dp(this, 8), 0, 0, 0);
        song.addView(t, wrap);
        c.addView(song, wide(this, 18));
        buttons(c, d, tr("Đặt báo thức", "Set alarm"), () -> { Alarms.set(this, at[0]); go(0); Preload.start(this); render(); });
        d.show();
    }

    TextView small(String s, View.OnClickListener l) {
        TextView t = pill(this, s, BG, TEXT, l);
        t.setTextSize(14); t.setSingleLine(true);
        t.setPadding(dp(this, 4), dp(this, 11), dp(this, 4), dp(this, 11));
        return t;
    }

    /** Moves the time, never to less than a minute from now. */
    private TextView nudge(String s, long[] at, int min, Runnable show) {
        return small(s, v -> {
            long t = at[0] + min * MIN;
            if (t < System.currentTimeMillis() + MIN) return;
            at[0] = t;
            Clicks.tick(this, 1);
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            show.run();
        });
    }

    /** Rounded panel that slides up from the bottom. */
    Dialog sheet(LinearLayout content) {
        content.setPadding(dp(this, 20), dp(this, 22), dp(this, 20), dp(this, 20));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(CARD); bg.setCornerRadius(dp(this, 28));
        content.setBackground(bg);
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setContentView(content);
        Window w = d.getWindow();
        w.setBackgroundDrawable(new android.graphics.drawable.InsetDrawable(
                new android.graphics.drawable.ColorDrawable(0), dp(this, 12)));
        w.setLayout(-1, -2);
        w.setGravity(Gravity.BOTTOM);
        w.setDimAmount(0.6f);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
        w.setWindowAnimations(android.R.style.Animation_InputMethod);
        return d;
    }

    private void buttons(LinearLayout c, Dialog d, String yes, Runnable act) { buttons(c, d, yes, true, act); }

    void buttons(LinearLayout c, Dialog d, String yes, boolean close, Runnable act) {
        LinearLayout r = box(this, false);
        r.addView(pill(this, tr("Thôi", "Cancel"), BG, TEXT, v -> d.dismiss()), new LinearLayout.LayoutParams(0, -2, 2));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 3);
        p.leftMargin = dp(this, 10);
        r.addView(pill(this, yes, GOLD, ON, v -> { if (close) d.dismiss(); act.run(); }), p);
        c.addView(r, wide(this, 20));
    }

    private static TextView center(TextView t) { t.setGravity(Gravity.CENTER); return t; }

    // ---- shared ----

    void title(String s) { page.addView(text(this, s, 28, TEXT, BOLD)); }

    LinearLayout panel(String name) {
        LinearLayout c = box(this, true);
        c.setBackground(round(this, 20, CARD));
        c.setPadding(dp(this, 18), dp(this, 16), dp(this, 18), dp(this, 16));
        c.addView(text(this, name, 17, TEXT, BOLD));
        page.addView(c, wide(this, 16));
        return c;
    }

    /** A card whose contents fold away; it remembers whether it was open. */
    void fold(String key, String name, String now, boolean openAtFirst, Consumer<LinearLayout> fill) {
        SharedPreferences p = Alarms.prefs(this);
        boolean[] open = {p.getBoolean("open_" + key, openAtFirst)};
        LinearLayout c = box(this, true), head = box(this, false), body = box(this, true);
        c.setBackground(round(this, 20, CARD));
        head.setBackground(round(this, 20, CARD));
        head.setPadding(dp(this, 18), dp(this, 14), dp(this, 14), dp(this, 14));
        head.setMinimumHeight(dp(this, 64));
        head.addView(label(name, now, DIM), new LinearLayout.LayoutParams(0, -2, 1));
        ImageView arrow = icon(this, R.drawable.ic_expand, DIM, 26);
        arrow.setRotation(open[0] ? 180 : 0);
        head.addView(arrow);
        body.setPadding(dp(this, 18), 0, dp(this, 18), dp(this, 18));
        body.setVisibility(open[0] ? View.VISIBLE : View.GONE);
        if (open[0]) fill.accept(body);
        head.setContentDescription(name + ", " + now + ", " + (open[0] ? tr("đang mở", "expanded") : tr("đang đóng", "collapsed")));
        head.setOnClickListener(v -> {
            open[0] = !open[0];
            p.edit().putBoolean("open_" + key, open[0]).apply();
            if (open[0] && body.getChildCount() == 0) fill.accept(body);
            head.setContentDescription(name + ", " + now + ", " + (open[0] ? tr("đang mở", "expanded") : tr("đang đóng", "collapsed")));
            TransitionManager.beginDelayedTransition(page, new TransitionSet().addTransition(new ChangeBounds())
                    .addTransition(new Fade()).setDuration(240));
            body.setVisibility(open[0] ? View.VISIBLE : View.GONE);
            arrow.animate().rotation(open[0] ? 180 : 0).setDuration(240).start();
        });
        c.addView(head);
        c.addView(body);
        page.addView(c, wide(this, 16));
    }

    /** Small heading between groups of cards. */
    void head(String s) { page.addView(text(this, s, 15, DIM, BOLD), wide(this, 26)); }

    /** One line of a list where only one can be chosen. */
    void choice(LinearLayout c, String name, String note, boolean on, Runnable pick) {
        LinearLayout r = box(this, false);
        r.setPadding(0, dp(this, 8), 0, dp(this, 8));
        RadioButton b = new RadioButton(this);
        b.setChecked(on); b.setClickable(false);
        r.addView(b);
        LinearLayout t = label(name, note, DIM);
        t.setPadding(dp(this, 8), 0, 0, 0);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        r.setOnClickListener(v -> { picked = name; pick.run(); });
        if (on && picked.equals(name)) Press.pop(r); else Press.on(r);
        c.addView(r);
    }

    /** A name with a switch on the right. */
    void toggle(LinearLayout c, String name, String note, boolean on, Consumer<Boolean> save) {
        LinearLayout r = box(this, false);
        r.addView(label(name, note, DIM), new LinearLayout.LayoutParams(0, -2, 1));
        Switch s = new Switch(this);
        s.setChecked(on);
        s.setContentDescription(name);
        s.setOnCheckedChangeListener((v, x) -> save.accept(x));
        r.addView(s);
        r.setOnClickListener(v -> s.toggle());      // the whole line, not just the small switch
        c.addView(r, wide(this, 10));
    }

    /** Clicks on every step, higher to the right. With loudness, the click is as loud as the value. */
    void slider(LinearLayout c, int min, int max, int value, IntFunction<String> show, boolean loudness, IntConsumer save) {
        TextView v = text(this, show.apply(value), 28, GOLD, LIGHT);
        c.addView(v, wide(this, 6));
        SeekBar s = new SeekBar(this);
        s.setMin(min); s.setMax(max); s.setProgress(value);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int n, boolean user) {
                v.setText(show.apply(n));
                save.accept(n);
                if (!user) return;
                if (n == min || n == max) Clicks.lock(MainActivity.this);
                else Clicks.tick(MainActivity.this, 0.8f + 0.45f * (n - min) / (max - min), loudness ? 0.1f + 0.9f * n / 100 : .8f);
                b.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) { b.post(() -> render()); }      // the card shows the value in its heading
        });
        c.addView(s, wide(this, 8));
    }

    private static String hm(long t) { return new SimpleDateFormat("HH:mm", Locale.US).format(new Date(t)); }
    private static String left(long t) {
        long m = Math.max(0, t - System.currentTimeMillis() + MIN / 2) / MIN;
        return m < 1 ? tr("chưa đầy 1 phút", "less than a minute") : span(m);
    }
}
