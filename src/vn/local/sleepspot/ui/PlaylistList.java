package vn.local.sleepspot.ui;

import static vn.local.sleepspot.core.Lang.tr;
import static vn.local.sleepspot.ui.widget.Ui.*;

import android.app.Dialog;
import android.view.*;
import android.widget.*;
import java.io.IOException;
import java.util.*;
import org.json.JSONObject;
import vn.local.sleepspot.R;
import vn.local.sleepspot.core.*;
import vn.local.sleepspot.data.Store;
import vn.local.sleepspot.spotify.*;
import vn.local.sleepspot.ui.widget.*;

/** The card with the playlists, and the sheets to add and edit one. */
final class PlaylistList {
    private static boolean checking;

    private PlaylistList() {}

    /** count runs after a playlist is switched on or off. */
    static void draw(Screen a, Runnable total) {
        TextView[] says = {null};
        Runnable count = () -> { total.run(); says[0].setText(tr("playlists.now", Playlists.enabled(a).size(), Playlists.all(a).size())); };
        int on = Playlists.enabled(a).size(), all = Playlists.all(a).size();
        says[0] = a.fold("playlists", "Playlist", tr("playlists.now", on, all), c -> {
            LinearLayout top = box(a, false);
            TextView add = pill(a, tr("playlists.add_button"), GOLD, ON, v -> add(a));
            add.setTextSize(14);
            add.setPadding(dp(a, 4), dp(a, 11), dp(a, 4), dp(a, 11));
            top.addView(add, new LinearLayout.LayoutParams(0, -2, 1));
            LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(0, -2, 1);
            right.leftMargin = dp(a, 8);
            top.addView(a.small(checking ? tr("app.checking") : tr("playlists.check_links"), v -> checkAll(a)), right);
            c.addView(top, wide(a, 12));

            List<JSONObject> l = Playlists.all(a);
            Map<String, String> covers = covers(a);
            Runnable more = () -> {
                List<JSONObject> now = Playlists.all(a);              // some may have been switched on the page
                Tiles.all(a, R.drawable.ic_music, "Playlist", now.size(), 0, i -> line(a, now.get(i), covers, count)).setOnDismissListener(d -> { if (!a.isDestroyed()) a.render(); });
            };
            if (l.size() > 3) Tiles.strip(a, c, "playlists", l.size(), -1, 150, i -> tile(a, l.get(i), covers, count), more); else for (JSONObject o : l) c.addView(line(a, o, covers, count));
            c.addView(a.small(tr("playlists.shuffle_covers"), v -> { shuffle(a); a.render(); }), wide(a, 12));
            if (!Playlists.complete(a)) c.addView(a.small(tr("playlists.restore"),
                    v -> { Playlists.restore(a); a.render(); }), wide(a, 8));
        });
    }

    /** A tap switches it on or off, the pencil opens it. */
    private static View tile(Screen a, JSONObject o, Map<String, String> covers, Runnable count) {
        String id = o.optString("id");
        boolean[] on = {o.optBoolean("on")};
        Cover cover = Tiles.cover(a, id, covers.get(id), on[0]);
        FrameLayout f = Tiles.high(a, new FrameLayout(a), 84);
        f.addView(cover, new FrameLayout.LayoutParams(-1, -1));
        ImageView e = icon(a, R.drawable.ic_edit, WHITE, 40);
        e.setPadding(dp(a, 11), dp(a, 7), dp(a, 7), dp(a, 11));
        e.setContentDescription(tr("playlists.edit_title") + ": " + o.optString("name"));
        e.setOnClickListener(v -> edit(a, o));
        f.addView(e, new FrameLayout.LayoutParams(dp(a, 40), dp(a, 40), Gravity.TOP | Gravity.END));
        String name = o.optString("name"), now = state(o);
        boolean plain = now.equals(tr("playlists.untested"));
        LinearLayout t = Tiles.tile(a, name, BG, TEXT, on[0], f, () -> {});
        TextView s = text(a, !plain ? now : on[0] ? tr("playlists.is_on") : tr("playlists.is_off"), 12, color(a, o), BOLD);
        s.setSingleLine(true); s.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.addView(s);
        t.setOnClickListener(v -> {                    // only this tile changes, the page stays
            on[0] = !on[0];
            Store.set(a, Playlists.KEY, id, "on", on[0]);
            Tiles.mark(a, t, name, BG, on[0]);
            cover.on(on[0]);
            if (plain) s.setText(on[0] ? tr("playlists.is_on") : tr("playlists.is_off"));
            count.run();
        });
        return t;
    }

    /** The same over the whole width, with a switch; a tap opens it. */
    private static View line(Screen a, JSONObject o, Map<String, String> covers, Runnable count) {
        String id = o.optString("id");
        LinearLayout r = box(a, false);
        r.setPadding(0, dp(a, 10), 0, dp(a, 10));
        Cover cover = Tiles.cover(a, id, covers.get(id), o.optBoolean("on"));
        r.addView(cover);
        r.addView(a.label(o.optString("name"), state(o), color(a, o)), new LinearLayout.LayoutParams(0, -2, 1));
        Switch s = new Switch(a);
        s.setChecked(o.optBoolean("on"));
        s.setContentDescription(o.optString("name"));
        s.setOnCheckedChangeListener((v, x) -> { Store.set(a, Playlists.KEY, id, "on", x); cover.on(x); count.run(); });
        r.addView(s);
        r.setOnClickListener(Tiles.then(() -> edit(a, o)));
        return r;
    }

    /** The picture of each playlist: the one picked for it, or else one dealt out by its link. */
    private static Map<String, String> covers(Screen a) {
        List<String> ids = new ArrayList<>();
        Map<String, String> out = new HashMap<>();
        List<JSONObject> l = Playlists.all(a);
        for (JSONObject o : l) ids.add(o.optString("id"));
        int[] dealt = Deal.byName(ids, Cover.IDS.length);
        for (int i = 0; i < dealt.length; i++) {
            String own = l.get(i).optString("cover");
            out.put(ids.get(i), Cover.index(own) >= 0 ? own : Cover.IDS[dealt[i]]);
        }
        return out;
    }
    private static void shuffle(Screen a) {
        List<JSONObject> l = Playlists.all(a);
        int[] dealt = Deal.shuffled(l.size(), Cover.IDS.length, new Random());
        for (int i = 0; i < dealt.length; i++) Store.put(l.get(i), "cover", Cover.IDS[dealt[i]]);
        Store.save(a, Playlists.KEY, l);
    }

    /** All pictures in a row to pick one, and a button that picks for you; both show it on the cover above at once. */
    private static void pictures(Screen a, LinearLayout c, String id, int[] now, Cover above) {
        int all = Cover.IDS.length;
        Row s = new Row(a);
        FrameLayout[] spots = new FrameLayout[all];
        Runnable mark = () -> {
            for (int i = 0; i < all; i++) if (spots[i] != null) {
                spots[i].setBackground(round(a, 16, i == now[0] ? GOLD : BG));
                spots[i].setSelected(i == now[0]);
            }
            above.show(Cover.IDS[now[0]]);
            s.center(now[0]);
        };
        s.fill(all, dp(a, 56), dp(a, 8), -1 - now[0], i -> {
            FrameLayout f = spots[i] = new FrameLayout(a);
            f.setPadding(dp(a, 3), dp(a, 3), dp(a, 3), dp(a, 3));
            f.setBackground(round(a, 16, i == now[0] ? GOLD : BG));
            f.setSelected(i == now[0]);
            // A height of its own: on Android 14 a picture that fills its parent takes the whole sheet
            f.addView(Tiles.cover(a, id, Cover.IDS[i], true), new FrameLayout.LayoutParams(-1, dp(a, 50)));
            f.setContentDescription(tr("cover." + Cover.IDS[i]));
            f.setOnClickListener(x -> { now[0] = i; mark.run(); });
            return f;
        });
        c.addView(s, wide(a, 12));
        c.addView(a.small(tr("playlists.random_cover"), v -> { now[0] = Deal.other(now[0], all, new Random()); mark.run(); }), wide(a, 10));
    }

    private static String state(JSONObject o) {
        if (o.optString("id").equals(TrialPlay.running())) return tr("playlists.testing");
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
        Tiles.header(a, c, R.drawable.ic_music, tr("playlists.add_title"), tr("playlists.add_how"));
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
        int[] cover = {Cover.index(covers(a).get(id))};
        int before = cover[0];
        Cover above = Tiles.cover(a, id, Cover.IDS[before], true);
        Tiles.header(a, c, above, tr("playlists.edit_title"), state(o));
        EditText name = a.field(tr("app.name"), o.optString("name"));
        c.addView(name, wide(a, 14));
        pictures(a, c, id, cover, above);
        Runnable save = () -> {
            if (cover[0] != before) Store.set(a, Playlists.KEY, id, "cover", Cover.IDS[cover[0]]);
            String n = name.getText().toString().trim();
            if (!n.isEmpty()) Store.set(a, Playlists.KEY, id, "name", n);
        };
        LinearLayout r = box(a, false);
        r.addView(a.small("▶  " + tr("playlists.test_play"), v -> { save.run(); d.dismiss(); TrialPlay.start(a, id); a.render(); }), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.leftMargin = dp(a, 8);
        r.addView(a.delete(() -> { Store.remove(a, Playlists.KEY, id); d.dismiss(); a.render(); }), p);
        c.addView(r, wide(a, 12));
        Tiles.tip(a, c, tr("playlists.test_play_note"), DIM);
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
