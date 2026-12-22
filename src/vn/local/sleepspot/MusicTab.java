package vn.local.sleepspot;

import static vn.local.sleepspot.Ui.*;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.view.*;
import android.widget.*;
import java.io.IOException;
import java.util.List;
import org.json.JSONObject;

final class MusicTab {
    private static boolean checking;

    static void draw(MainActivity a) {
        SharedPreferences p = Alarms.prefs(a);
        a.title(tr("Báo thức", "Alarm"));
        TextView total = text(a, "", 14, DIM, BOLD);
        a.page.addView(total, wide(a, 6));
        Runnable count = () -> {
            int n = Playlists.enabled(a).size();
            total.setText(n == 0 ? tr("Chưa bật playlist nào, sẽ dùng Top 50 Việt Nam", "No playlist is on, Top 50 Vietnam will be used")
                    : tr("Mỗi lần reo chọn ngẫu nhiên trong " + n + " playlist đang bật", "Each alarm picks at random from " + n + " enabled playlist" + (n == 1 ? "" : "s")));
        };
        count.run();
        int[] on0 = {Playlists.enabled(a).size(), Playlists.all(a).size()};
        a.fold("playlists", "Playlist", tr("Đang bật " + on0[0] + " trên " + on0[1], on0[0] + " of " + on0[1] + " on"), false, c -> {
            LinearLayout top = box(a, false);
            TextView add = pill(a, tr("+ Thêm", "+ Add"), GOLD, ON, v -> add(a));
            add.setTextSize(14);
            add.setPadding(dp(a, 4), dp(a, 11), dp(a, 4), dp(a, 11));
            top.addView(add, new LinearLayout.LayoutParams(0, -2, 1));
            LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(0, -2, 1);
            right.leftMargin = dp(a, 8);
            top.addView(a.small(checking ? tr("Đang kiểm tra…", "Checking…") : tr("Kiểm tra link", "Check links"), v -> checkAll(a)), right);
            c.addView(top, wide(a, 12));

            for (JSONObject o : Playlists.all(a)) {
                String id = o.optString("id");
                LinearLayout r = box(a, false);
                r.setPadding(0, dp(a, 10), 0, dp(a, 10));
                r.addView(a.label(o.optString("name"), state(o), color(a, o)), new LinearLayout.LayoutParams(0, -2, 1));
                Switch s = new Switch(a);
                s.setChecked(o.optBoolean("on"));
                s.setContentDescription(o.optString("name"));
                s.setOnCheckedChangeListener((v, on) -> { Store.set(a, Playlists.KEY, id, "on", on); count.run(); });
                r.addView(s);
                r.setOnClickListener(v -> edit(a, o));
                c.addView(r);
            }
            if (!Playlists.complete(a)) c.addView(a.small(tr("Khôi phục playlist gốc", "Restore built-in playlists"),
                    v -> { Playlists.restore(a); a.render(); }), wide(a, 8));
        });

        a.head(tr("Khi báo thức reo", "When the alarm rings"));
        boolean raise = p.getBoolean("raise", true);
        int vol = p.getInt("vol", 70);
        a.fold("volume", tr("Âm lượng", "Volume"), raise ? tr("Tự kéo lên " + vol + "%", "Set to " + vol + "% by itself") : tr("Theo âm lượng của máy", "The phone's current volume"), false, c -> {
            a.toggle(c, tr("Tự kéo âm lượng", "Set the volume by itself"), tr("Kêu dù máy đang tắt tiếng, xong trả lại như cũ", "Rings even if muted, then puts it back"),
                    raise, on -> { p.edit().putBoolean("raise", on).apply(); a.render(); });
            if (raise) a.slider(c, 10, 100, vol, n -> n + "%", true, v -> p.edit().putInt("vol", v).apply());
            else note(a, c, tr("Nếu máy đang tắt tiếng, bạn sẽ không nghe thấy gì.", "If the phone is muted, you will hear nothing."), a.bad());
        });
        a.fold("fallback", tr("Chuông dự phòng", "Backup alarm sound"), tr("Sau " + Alarms.fallback(a) + " giây không có nhạc", "After " + Alarms.fallback(a) + " seconds without music"), false, c -> {
            a.slider(c, 2, 24, Alarms.fallback(a) / 5, n -> n * 5 + tr(" giây", " seconds"), false, n -> p.edit().putInt("fallback", n * 5).apply());
            note(a, c, tr("Nếu Spotify chưa phát, máy dùng chuông mặc định. Spotify lên tiếng sau đó thì chuông tự nhường.",
                    "If Spotify is not playing, the phone's default sound is used. If Spotify starts later, it takes over."), DIM);
        });
        int stop = StopView.chosen(a), snooze = Alarms.snooze(a);
        String[] ways = StopView.names(), about = StopView.notes();
        a.fold("stop", tr("Cách tắt báo thức", "How to stop the alarm"), ways[stop], false, c -> {
            for (int n = 0; n < ways.length; n++) {
                int i = n;
                a.choice(c, ways[i], about[i], i == stop, () -> { p.edit().putInt("stop", i).apply(); a.render(); });
            }
        });
        a.fold("snooze", tr("Báo lại", "Snooze"), snooze(snooze), false, c ->
                a.slider(c, 0, 30, snooze, MusicTab::snooze, false, n -> p.edit().putInt("snooze", n).apply()));

        boolean secure = Preload.secure(a), wifi = Net.auto(a), early = p.getBoolean("preload", true);
        String ready = !secure ? (wifi ? tr("Tự bật Wi‑Fi", "Turns on Wi‑Fi") : tr("Không tự bật Wi‑Fi", "Does not turn on Wi‑Fi"))
                : wifi && early ? tr("Tự bật Wi‑Fi, nạp sẵn playlist", "Turns on Wi‑Fi, loads the playlist early") : wifi ? tr("Tự bật Wi‑Fi", "Turns on Wi‑Fi")
                : early ? tr("Nạp sẵn playlist", "Loads the playlist early") : tr("Đang tắt hết", "All off");
        a.fold("connect", tr("Chuẩn bị Spotify", "Getting Spotify ready"), ready, false, c -> {
            a.toggle(c, tr("Tự bật Wi‑Fi", "Turn on Wi‑Fi"), tr("Trước khi reo, nếu máy không có mạng", "Before the alarm, if there is no internet"),
                    wifi, on -> { p.edit().putBoolean("wifi", on).apply(); a.render(); });
            note(a, c, tr("Android không cho ứng dụng tự bật dữ liệu di động.", "Android does not let apps turn on mobile data."), DIM);
            if (!secure) return;             // a locked phone cannot switch playlists, see Preload
            a.toggle(c, tr("Nạp sẵn playlist", "Load the playlist early"), tr("Lúc đặt báo thức, Spotify hiện lên vài giây", "Spotify shows for a few seconds"),
                    early, on -> { p.edit().putBoolean("preload", on).apply(); a.render(); });
            note(a, c, early ? tr("Để báo thức phát đúng playlist khi máy khóa. Nếu sau đó bạn nghe nhạc khác, báo thức sẽ phát từ danh sách nghe sau cùng.",
                    "So the right playlist plays while the phone is locked. If you play something else afterwards, the alarm shuffles that instead.")
                    : tr("Khi máy khóa, báo thức sẽ phát từ danh sách bạn nghe gần nhất.", "While the phone is locked, the alarm shuffles whatever you played last."), DIM);
        });
        a.page.addView(pill(a, tr("Thử báo thức sau 15 giây", "Test the alarm in 15 seconds"), GOLD, ON,
                v -> a.confirm(System.currentTimeMillis() + 15_000)), wide(a, 20));
    }

    private static void note(MainActivity a, LinearLayout c, String s, int color) { c.addView(text(a, s, 13, color, BOLD), wide(a, 8)); }

    private static String snooze(int n) { return n == 0 ? tr("Không có nút báo lại", "No snooze button") : tr("Sau " + n + " phút", "After " + n + " min"); }

    private static String state(JSONObject o) {
        if (o.optString("id").equals(Tester.running)) return tr("Đang thử phát…", "Testing…");
        switch (o.optString("state")) {
            case "played": return tr("Phát được: ", "Plays: ") + o.optString("info");
            case "silent": return tr("Không phát được", "Did not play");
            case "link": return tr("Link hoạt động", "Link works");
            case "dead": return tr("Link không tồn tại", "Link not found");
            default: return tr("Chạm để sửa hoặc thử", "Tap to edit or test");
        }
    }
    private static int color(MainActivity a, JSONObject o) {
        String s = o.optString("state");
        return s.equals("played") || s.equals("link") ? a.good() : s.equals("silent") || s.equals("dead") ? a.bad() : DIM;
    }

    static void add(MainActivity a) {
        LinearLayout c = box(a, true);
        Dialog d = a.sheet(c);
        c.addView(text(a, tr("Thêm playlist", "Add a playlist"), 20, TEXT, BOLD));
        c.addView(text(a, tr("Trong Spotify: mở playlist › Chia sẻ › Sao chép liên kết", "In Spotify: open a playlist › Share › Copy link"), 14, DIM, BOLD), wide(a, 6));
        EditText link = a.field(tr("Dán link Spotify", "Paste a Spotify link"), ""), name = a.field(tr("Tên (để trống sẽ tự lấy)", "Name (blank = use Spotify's)"), "");
        c.addView(link, wide(a, 14));
        c.addView(name, wide(a, 10));
        TextView note = text(a, "", 14, a.bad(), BOLD);
        c.addView(note, wide(a, 8));
        boolean[] busy = {false};
        a.buttons(c, d, tr("Thêm", "Add"), false, () -> {
            if (busy[0]) return;
            List<String> found = Playlists.parse(link.getText().toString());
            if (found.isEmpty()) { note.setText(tr("Chưa thấy link playlist hợp lệ", "That is not a playlist link")); return; }
            String uri = found.get(0);
            JSONObject same = Store.find(Playlists.all(a), uri);
            if (same != null) { note.setText(tr("Đã có rồi: ", "Already in the list: ") + same.optString("name")); return; }
            busy[0] = true;
            note.setTextColor(DIM);
            note.setText(tr("Đang kiểm tra…", "Checking…"));
            new Thread(() -> {
                String title = null, state = "link";
                try { title = Playlists.lookup(uri); if (title == null) state = "dead"; }
                catch (IOException offline) { state = ""; }
                String t = title, st = state;
                a.runOnUiThread(() -> {
                    busy[0] = false;
                    if (!d.isShowing()) return;              // cancelled while we were asking
                    if (st.equals("dead")) {
                        note.setTextColor(a.bad());
                        note.setText(tr("Spotify không tìm thấy link này", "Spotify cannot find this link"));
                        return;
                    }
                    String n = name.getText().toString().trim();
                    if (n.isEmpty()) n = t != null && !t.isEmpty() ? t : tr("Playlist của tôi", "My playlist");
                    List<JSONObject> l = Playlists.all(a);
                    l.add(0, Store.item("id", uri, "name", n, "on", true, "state", st));
                    Store.save(a, Playlists.KEY, l);
                    d.dismiss();
                    a.render();
                });
            }).start();
        });
        d.show();
    }

    static void edit(MainActivity a, JSONObject o) {
        String id = o.optString("id");
        LinearLayout c = box(a, true);
        Dialog d = a.sheet(c);
        c.addView(text(a, tr("Sửa playlist", "Edit playlist"), 20, TEXT, BOLD));
        TextView s = text(a, state(o), 14, color(a, o), BOLD);
        c.addView(s, wide(a, 6));
        EditText name = a.field(tr("Tên", "Name"), o.optString("name"));
        c.addView(name, wide(a, 14));
        Runnable save = () -> {
            String n = name.getText().toString().trim();
            if (!n.isEmpty()) Store.set(a, Playlists.KEY, id, "name", n);
        };
        LinearLayout r = box(a, false);
        r.addView(a.small(tr("Thử phát", "Test play"), v -> { save.run(); d.dismiss(); Tester.start(a, id); a.render(); }), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.leftMargin = dp(a, 8);
        r.addView(a.delete(() -> { Store.remove(a, Playlists.KEY, id); d.dismiss(); a.render(); }), p);
        c.addView(r, wide(a, 12));
        c.addView(text(a, tr("Thử phát sẽ mở Spotify, phát vài giây rồi tự quay lại.", "Test play opens Spotify for a few seconds, then comes back."), 13, DIM, BOLD), wide(a, 10));
        a.buttons(c, d, tr("Lưu", "Save"), true, () -> { save.run(); a.render(); });
        d.show();
    }

    static void checkAll(MainActivity a) {
        if (checking) return;
        checking = true;
        a.render();
        android.content.Context app = a.getApplicationContext();
        new Thread(() -> {
            boolean offline = false;
            for (JSONObject o : Playlists.all(app)) {
                String id = o.optString("id"), st;
                try { st = Playlists.lookup(id) == null ? "dead" : "link"; }
                catch (IOException e) { offline = true; break; }
                boolean keep = st.equals("link") && o.optString("state").equals("played");   // really playing says more
                if (!keep) new android.os.Handler(app.getMainLooper()).post(() -> Store.set(app, Playlists.KEY, id, "state", st));
            }
            boolean off = offline;
            a.runOnUiThread(() -> {
                checking = false;
                if (off) Toast.makeText(app, tr("Không kết nối được Spotify", "Could not reach Spotify"), Toast.LENGTH_LONG).show();
                if (!a.isDestroyed() && a.tab == 1) a.render();
            });
        }).start();
    }
}
