package vn.local.sleepspot;

import static vn.local.sleepspot.Ui.*;

import android.content.SharedPreferences;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;

/** Asked once, on a fresh install: the language, then three yes/no choices. All of them can be changed later. */
final class Welcome {
    private static final String KEY = "welcome";
    private static final int STEPS = 4;

    private final MainActivity a;
    private final FrameLayout cover;
    private final View under;
    private int step;

    /** Call before anything is written to the settings: an empty file is what tells a new install from an update. */
    static void check(MainActivity a) {
        SharedPreferences p = Alarms.prefs(a);
        if (p.getAll().isEmpty()) p.edit().putBoolean(KEY, true).commit();
    }
    static boolean due(MainActivity a) { return Alarms.prefs(a).getBoolean(KEY, false); }

    Welcome(MainActivity a, FrameLayout frame) {
        this.a = a;
        cover = new FrameLayout(a);
        cover.setBackgroundColor(BG);
        cover.setClickable(true);           // nothing underneath can be tapped
        under = frame.getChildAt(0);
        under.setVisibility(View.INVISIBLE);        // screen readers would find it otherwise
        frame.addView(cover, new FrameLayout.LayoutParams(-1, -1));
        draw(1);
    }

    /** Back goes to the question before; false on the first one, so the app closes as usual. */
    boolean back() {
        if (step == 0) return false;
        step--;
        draw(-1);
        return true;
    }

    private void draw(int from) {
        cover.removeAllViews();
        LinearLayout l = box(a, true);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setPadding(dp(a, 28), dp(a, 40), dp(a, 28), dp(a, 32));
        LinearLayout dots = box(a, false);
        for (int i = 0; i < STEPS; i++) {
            View d = new View(a);
            d.setBackground(round(a, 4, i == step ? GOLD : CARD));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(a, i == step ? 28 : 8), dp(a, 8));
            p.leftMargin = p.rightMargin = dp(a, 4);
            dots.addView(d, p);
        }
        l.addView(dots, new LinearLayout.LayoutParams(-2, -2));
        l.addView(new Space(a), new LinearLayout.LayoutParams(1, 0, 1));
        if (step == 0) language(l);
        else if (step == 1) ask(l, R.drawable.ic_volume, "raise", tr("Tự kéo âm lượng khi báo thức reo?", "Set the volume by itself when the alarm rings?"),
                tr("Báo thức vẫn kêu dù máy đang tắt tiếng. Tắt báo thức xong, âm lượng trở về như cũ.", "The alarm rings even if your phone is muted. The volume goes back once you stop it."));
        else if (step == 2) ask(l, R.drawable.ic_wifi, "wifi", tr("Tự bật Wi‑Fi trước báo thức?", "Turn on Wi‑Fi before the alarm?"),
                tr("Nếu máy không có mạng, ứng dụng bật Wi‑Fi trước giờ reo khoảng 90 giây để Spotify phát được. Sau đó Wi‑Fi vẫn bật.", "If there is no internet, Wi‑Fi is turned on about 90 seconds before the alarm so Spotify can play. It stays on afterwards."));
        else ask(l, R.drawable.ic_music, "preload", tr("Nạp sẵn playlist khi đặt báo thức?", "Load the playlist when you set an alarm?"),
                tr("Cần cho máy khóa bằng vân tay, mã PIN hoặc hình vẽ, để báo thức phát đúng playlist bạn chọn. Spotify sẽ hiện lên khoảng 10 giây, không có tiếng.",
                        "Needed on phones locked with a fingerprint, PIN or pattern, so the alarm plays the playlists you chose. Spotify shows for about 10 seconds, muted."));
        cover.addView(l, new FrameLayout.LayoutParams(-1, -1));
        l.setAlpha(0);
        l.setTranslationX(dp(a, 40) * from);
        l.animate().alpha(1).translationX(0).setDuration(260).setInterpolator(new DecelerateInterpolator()).start();
    }

    private void language(LinearLayout l) {
        badge(l, R.drawable.ic_moon);
        words(l, "SleepSpot", "Chọn ngôn ngữ của bạn\nChoose your language");
        l.addView(new Space(a), new LinearLayout.LayoutParams(1, 0, 1));
        l.addView(answer("Tiếng Việt", true, () -> speak("vi")), wide(a, 0));
        l.addView(answer("English", true, () -> speak("en")), wide(a, 12));
    }

    private void speak(String id) {
        Alarms.prefs(a).edit().putString("lang", id).commit();
        lang(a);
        a.render();
        next();
    }

    private void ask(LinearLayout l, int icon, String key, String question, String why) {
        badge(l, icon);
        words(l, question, why);
        l.addView(new Space(a), new LinearLayout.LayoutParams(1, 0, 1));
        l.addView(answer(tr("Có", "Yes"), true, () -> save(key, true)), wide(a, 0));
        l.addView(answer(tr("Không", "No"), false, () -> save(key, false)), wide(a, 12));
        TextView later = text(a, tr("Đổi lại lúc nào cũng được trong tab Báo thức", "You can change this any time in the Alarm tab"), 13, DIM, BOLD);
        later.setGravity(Gravity.CENTER);
        l.addView(later, wide(a, 16));
    }

    private void save(String key, boolean yes) {
        Alarms.prefs(a).edit().putBoolean(key, yes).commit();
        next();
    }

    private void next() {
        if (++step < STEPS) { draw(1); return; }
        Alarms.prefs(a).edit().remove(KEY).commit();
        under.setVisibility(View.VISIBLE);
        a.welcomed();
        cover.animate().alpha(0).setDuration(300).withEndAction(() -> ((ViewGroup) cover.getParent()).removeView(cover)).start();
    }

    private void badge(LinearLayout l, int res) {
        FrameLayout f = new FrameLayout(a);
        f.setBackground(round(a, 48, CARD));
        f.addView(icon(a, res, GOLD, 44), new FrameLayout.LayoutParams(dp(a, 44), dp(a, 44), Gravity.CENTER));
        l.addView(f, new LinearLayout.LayoutParams(dp(a, 96), dp(a, 96)));
    }

    private void words(LinearLayout l, String big, String small) {
        TextView b = text(a, big, 26, TEXT, BOLD), s = text(a, small, 16, DIM, BOLD);
        b.setGravity(Gravity.CENTER);
        s.setGravity(Gravity.CENTER);
        s.setLineSpacing(0, 1.2f);
        l.addView(b, wide(a, 28));
        l.addView(s, wide(a, 14));
    }

    private TextView answer(String s, boolean main, Runnable act) { return pill(a, s, main ? GOLD : CARD, main ? ON : TEXT, v -> act.run()); }
}
