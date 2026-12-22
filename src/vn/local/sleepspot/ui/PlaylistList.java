package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.app.Dialog;
import android.view.*;
import android.widget.*;
import java.io.IOException;
import java.util.List;
import org.json.JSONObject;
import vn.local.sleepspot.core.SpotifyLink;
import vn.local.sleepspot.data.Store;
import vn.local.sleepspot.spotify.*;

/** The card with the playlists, and the sheets to add and edit one. */
final class PlaylistList {
    private static boolean checking;

    private PlaylistList() {}

    /** count runs after a playlist is switched on or off. */
    static void draw(Screen a, Runnable count) {
        int on = Playlists.enabled(a).size(), all = Playlists.all(a).size();
        a.fold("playlists", "Playlist", tr("Đang bật " + on + " trên " + all, on + " of " + all + " on"), c -> {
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
                s.setOnCheckedChangeListener((v, x) -> { Store.set(a, Playlists.KEY, id, "on", x); count.run(); });
                r.addView(s);
                r.setOnClickListener(v -> edit(a, o));
                c.addView(r);
            }
            if (!Playlists.complete(a)) c.addView(a.small(tr("Khôi phục playlist gốc", "Restore built-in playlists"),
                    v -> { Playlists.restore(a); a.render(); }), wide(a, 8));
        });
    }

    private static String state(JSONObject o) {
        if (o.optString("id").equals(TrialPlay.running)) return tr("Đang thử phát…", "Testing…");
        switch (o.optString("state")) {
            case "played": return tr("Phát được: ", "Plays: ") + o.optString("info");
            case "silent": return tr("Không phát được", "Did not play");
            case "link": return tr("Link hoạt động", "Link works");
            case "dead": return tr("Link không tồn tại", "Link not found");
            default: return tr("Chạm để sửa hoặc thử", "Tap to edit or test");
        }
    }
    private static int color(Screen a, JSONObject o) {
        String s = o.optString("state");
        return s.equals("played") || s.equals("link") ? a.good() : s.equals("silent") || s.equals("dead") ? a.bad() : DIM;
    }

    static void add(Screen a) {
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
            List<String> found = SpotifyLink.find(link.getText().toString());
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

    static void edit(Screen a, JSONObject o) {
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
        r.addView(a.small(tr("Thử phát", "Test play"), v -> { save.run(); d.dismiss(); TrialPlay.start(a, id); a.render(); }), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.leftMargin = dp(a, 8);
        r.addView(a.delete(() -> { Store.remove(a, Playlists.KEY, id); d.dismiss(); a.render(); }), p);
        c.addView(r, wide(a, 12));
        c.addView(text(a, tr("Thử phát sẽ mở Spotify, phát vài giây rồi tự quay lại.", "Test play opens Spotify for a few seconds, then comes back."), 13, DIM, BOLD), wide(a, 10));
        a.buttons(c, d, tr("Lưu", "Save"), true, () -> { save.run(); a.render(); });
        d.show();
    }

    static void checkAll(Screen a) {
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
                if (!a.isDestroyed() && a.tab == Screen.ALARM) a.render();
            });
        }).start();
    }
}
