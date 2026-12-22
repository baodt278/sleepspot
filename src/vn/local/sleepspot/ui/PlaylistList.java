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
        a.fold("playlists", "Playlist", tr("playlists.now", on, all), c -> {
            LinearLayout top = box(a, false);
            TextView add = pill(a, tr("playlists.add_button"), GOLD, ON, v -> add(a));
            add.setTextSize(14);
            add.setPadding(dp(a, 4), dp(a, 11), dp(a, 4), dp(a, 11));
            top.addView(add, new LinearLayout.LayoutParams(0, -2, 1));
            LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(0, -2, 1);
            right.leftMargin = dp(a, 8);
            top.addView(a.small(checking ? tr("app.checking") : tr("playlists.check_links"), v -> checkAll(a)), right);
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
            if (!Playlists.complete(a)) c.addView(a.small(tr("playlists.restore"),
                    v -> { Playlists.restore(a); a.render(); }), wide(a, 8));
        });
    }

    private static String state(JSONObject o) {
        if (o.optString("id").equals(TrialPlay.running)) return tr("playlists.testing");
        switch (o.optString("state")) {
            case "played": return tr("playlists.plays", o.optString("info"));
            case "silent": return tr("playlists.did_not_play");
            case "link": return tr("playlists.link_works");
            case "dead": return tr("playlists.link_not_found");
            default: return tr("playlists.untested");
        }
    }
    private static int color(Screen a, JSONObject o) {
        String s = o.optString("state");
        return s.equals("played") || s.equals("link") ? a.good() : s.equals("silent") || s.equals("dead") ? a.bad() : DIM;
    }

    static void add(Screen a) {
        LinearLayout c = box(a, true);
        Dialog d = a.sheet(c);
        c.addView(text(a, tr("playlists.add_title"), 20, TEXT, BOLD));
        c.addView(text(a, tr("playlists.add_how"), 14, DIM, BOLD), wide(a, 6));
        EditText link = a.field(tr("playlists.link"), ""), name = a.field(tr("playlists.name_hint"), "");
        c.addView(link, wide(a, 14));
        c.addView(name, wide(a, 10));
        TextView note = text(a, "", 14, a.bad(), BOLD);
        c.addView(note, wide(a, 8));
        boolean[] busy = {false};
        a.buttons(c, d, tr("playlists.add"), false, () -> {
            if (busy[0]) return;
            List<String> found = SpotifyLink.find(link.getText().toString());
            if (found.isEmpty()) { note.setText(tr("playlists.not_a_link")); return; }
            String uri = found.get(0);
            JSONObject same = Store.find(Playlists.all(a), uri);
            if (same != null) { note.setText(tr("playlists.already", same.optString("name"))); return; }
            busy[0] = true;
            note.setTextColor(DIM);
            note.setText(tr("app.checking"));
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
                        note.setText(tr("playlists.not_found"));
                        return;
                    }
                    String n = name.getText().toString().trim();
                    if (n.isEmpty()) n = t != null && !t.isEmpty() ? t : tr("playlists.my_playlist");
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
        c.addView(text(a, tr("playlists.edit_title"), 20, TEXT, BOLD));
        TextView s = text(a, state(o), 14, color(a, o), BOLD);
        c.addView(s, wide(a, 6));
        EditText name = a.field(tr("app.name"), o.optString("name"));
        c.addView(name, wide(a, 14));
        Runnable save = () -> {
            String n = name.getText().toString().trim();
            if (!n.isEmpty()) Store.set(a, Playlists.KEY, id, "name", n);
        };
        LinearLayout r = box(a, false);
        r.addView(a.small(tr("playlists.test_play"), v -> { save.run(); d.dismiss(); TrialPlay.start(a, id); a.render(); }), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.leftMargin = dp(a, 8);
        r.addView(a.delete(() -> { Store.remove(a, Playlists.KEY, id); d.dismiss(); a.render(); }), p);
        c.addView(r, wide(a, 12));
        c.addView(text(a, tr("playlists.test_play_note"), 13, DIM, BOLD), wide(a, 10));
        a.buttons(c, d, tr("app.save"), true, () -> { save.run(); a.render(); });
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
                if (off) Toast.makeText(app, tr("playlists.offline"), Toast.LENGTH_LONG).show();
                if (!a.isDestroyed() && a.tab == Screen.ALARM) a.render();
            });
        }).start();
    }
}
