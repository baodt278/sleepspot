package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.widget.*;
import vn.local.sleepspot.data.Prefs;
import vn.local.sleepspot.spotify.*;
import vn.local.sleepspot.ui.widget.StopView;

/** The second tab: which music wakes you, and what happens while the alarm rings. */
final class AlarmTab {
    static void draw(Screen a) {
        a.title(tr("Báo thức", "Alarm"));
        TextView total = text(a, "", 14, DIM, BOLD);
        a.page.addView(total, wide(a, 6));
        Runnable count = () -> {
            int n = Playlists.enabled(a).size();
            total.setText(n == 0 ? tr("Chưa bật playlist nào, sẽ dùng Top 50 Việt Nam", "No playlist is on, Top 50 Vietnam will be used")
                    : tr("Mỗi lần reo chọn ngẫu nhiên trong " + n + " playlist đang bật", "Each alarm picks at random from " + n + " enabled playlist" + (n == 1 ? "" : "s")));
        };
        count.run();
        PlaylistList.draw(a, count);

        a.head(tr("Khi báo thức reo", "When the alarm rings"));
        boolean raise = Prefs.RAISE.get(a);
        int vol = Prefs.VOLUME.get(a);
        a.fold("volume", tr("Âm lượng", "Volume"), raise ? tr("Tự kéo lên " + vol + "%", "Set to " + vol + "% by itself") : tr("Theo âm lượng của máy", "The phone's current volume"), c -> {
            a.toggle(c, tr("Tự kéo âm lượng", "Set the volume by itself"), tr("Kêu dù máy đang tắt tiếng, xong trả lại như cũ", "Rings even if muted, then puts it back"),
                    raise, on -> { Prefs.RAISE.set(a, on); a.render(); });
            if (raise) a.slider(c, 10, 100, vol, n -> n + "%", true, v -> Prefs.VOLUME.set(a, v));
            else note(a, c, tr("Nếu máy đang tắt tiếng, bạn sẽ không nghe thấy gì.", "If the phone is muted, you will hear nothing."), a.bad());
        });
        int fallback = Prefs.FALLBACK.get(a);
        a.fold("fallback", tr("Chuông dự phòng", "Backup alarm sound"), tr("Sau " + fallback + " giây không có nhạc", "After " + fallback + " seconds without music"), c -> {
            a.slider(c, 2, 24, fallback / 5, n -> n * 5 + tr(" giây", " seconds"), false, n -> Prefs.FALLBACK.set(a, n * 5));
            note(a, c, tr("Nếu Spotify chưa phát, máy dùng chuông mặc định. Spotify lên tiếng sau đó thì chuông tự nhường.",
                    "If Spotify is not playing, the phone's default sound is used. If Spotify starts later, it takes over."), DIM);
        });
        int stop = Prefs.STOP.get(a), snooze = Prefs.SNOOZE.get(a);
        String[] ways = StopView.names(), about = StopView.notes();
        a.fold("stop", tr("Cách tắt báo thức", "How to stop the alarm"), ways[stop], c -> {
            for (int n = 0; n < ways.length; n++) {
                int i = n;
                a.choice(c, ways[i], about[i], i == stop, () -> { Prefs.STOP.set(a, i); a.render(); });
            }
        });
        a.fold("snooze", tr("Báo lại", "Snooze"), snooze(snooze), c ->
                a.slider(c, 0, 30, snooze, AlarmTab::snooze, false, n -> Prefs.SNOOZE.set(a, n)));

        boolean secure = Preload.secure(a), wifi = Prefs.WIFI.get(a), early = Prefs.PRELOAD.get(a);
        String ready = !secure ? (wifi ? tr("Tự bật Wi‑Fi", "Turns on Wi‑Fi") : tr("Không tự bật Wi‑Fi", "Does not turn on Wi‑Fi"))
                : wifi && early ? tr("Tự bật Wi‑Fi, nạp sẵn playlist", "Turns on Wi‑Fi, loads the playlist early") : wifi ? tr("Tự bật Wi‑Fi", "Turns on Wi‑Fi")
                : early ? tr("Nạp sẵn playlist", "Loads the playlist early") : tr("Đang tắt hết", "All off");
        a.fold("connect", tr("Chuẩn bị Spotify", "Getting Spotify ready"), ready, c -> {
            a.toggle(c, tr("Tự bật Wi‑Fi", "Turn on Wi‑Fi"), tr("Trước khi reo, nếu máy không có mạng", "Before the alarm, if there is no internet"),
                    wifi, on -> { Prefs.WIFI.set(a, on); a.render(); });
            note(a, c, tr("Android không cho ứng dụng tự bật dữ liệu di động.", "Android does not let apps turn on mobile data."), DIM);
            if (!secure) return;             // a locked phone cannot switch playlists, see Preload
            a.toggle(c, tr("Nạp sẵn playlist", "Load the playlist early"), tr("Lúc đặt báo thức, Spotify hiện lên vài giây", "Spotify shows for a few seconds"),
                    early, on -> { Prefs.PRELOAD.set(a, on); a.render(); });
            note(a, c, early ? tr("Để báo thức phát đúng playlist khi máy khóa. Nếu sau đó bạn nghe nhạc khác, báo thức sẽ phát từ danh sách nghe sau cùng.",
                    "So the right playlist plays while the phone is locked. If you play something else afterwards, the alarm shuffles that instead.")
                    : tr("Khi máy khóa, báo thức sẽ phát từ danh sách bạn nghe gần nhất.", "While the phone is locked, the alarm shuffles whatever you played last."), DIM);
        });
        a.page.addView(pill(a, tr("Thử báo thức sau 15 giây", "Test the alarm in 15 seconds"), GOLD, ON,
                v -> AlarmSheets.confirm(a, System.currentTimeMillis() + 15_000)), wide(a, 20));
    }

    private static void note(Screen a, LinearLayout c, String s, int color) { c.addView(text(a, s, 13, color, BOLD), wide(a, 8)); }

    private static String snooze(int n) { return n == 0 ? tr("Không có nút báo lại", "No snooze button") : tr("Sau " + n + " phút", "After " + n + " min"); }
}
