package vn.local.sleepspot.spotify;

import android.content.Context;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;
import vn.local.sleepspot.core.SpotifyLink;
import vn.local.sleepspot.data.*;

/** The user's playlists. Fields: id (spotify: URI), name, on, state, info, cover (its picture, when one was picked). */
public final class Playlists {
    /** state: "" never checked, link = link exists, dead = link not found, played = really played, silent = did not play */
    public static final String KEY = "playlists";

    /** Spotify's own playlists: id, name, and "1" when on by default. */
    private static final String[][] BUILT_IN = {
        {"37i9dQZEVXbLdGSmz6xilI", "Top 50 Việt Nam", "1"}, {"37i9dQZF1DWVOaOWiVD1Lf", "Thiên Hạ Nghe Gì", "1"},
        {"37i9dQZF1DX4g8Gs5nUhpp", "V-Pop Không Thể Thiếu", "1"}, {"37i9dQZF1DXcBWIGoYBM5M", "Today's Top Hits", "1"},
        {"37i9dQZEVXbMDoHDwVN2tF", "Top 50 Global", "1"}, {"37i9dQZF1DX9tPFwDMOaN1", "K-Pop ON!", "1"},
        {"37i9dQZF1DXc5e2bJhV6pu", "Morning Motivation", "1"}, {"37i9dQZF1DX0UrRvztWcAU", "Wake Up Happy", "1"},
        {"37i9dQZF1DX3rxVfibe1L0", "Mood Booster", "1"}, {"37i9dQZF1DXdPec7aLTmlC", "Happy Hits!", "1"},
        {"37i9dQZF1DX5Ejj0EkURtP", "All Out 2010s", "0"}, {"37i9dQZF1DX4UtSsGT1Sbe", "All Out 80s", "0"},
        {"37i9dQZF1DWXRqgorJj26U", "Rock Classics", "0"}, {"37i9dQZF1DX0XUsuxWHRQd", "RapCaviar", "0"},
        {"37i9dQZF1DX4WYpdgoIcn6", "Chill Hits", "0"}, {"37i9dQZF1DWTwnEm1IYyoj", "Soft Pop Hits", "0"},
        {"37i9dQZF1DX6ziVCJnEm59", "Your Favorite Coffeehouse", "0"}, {"37i9dQZF1DWWQRwui0ExPn", "lofi beats", "0"},
        {"37i9dQZF1DX4sWSpwq3LiO", "Peaceful Piano", "0"},
    };

    public static List<JSONObject> all(Context c) {
        if (!Store.exists(c, KEY)) {                       // first run, or coming from the version with fixed switches
            List<JSONObject> l = new ArrayList<>();
            for (String[] b : BUILT_IN) l.add(Store.item("id", "spotify:playlist:" + b[0], "name", b[1],
                    "on", Prefs.oldSwitch(b[0], "1".equals(b[2])).get(c)));
            int n = 0;
            for (String uri : SpotifyLink.find(Prefs.OLD_LINKS.get(c)))
                if (Store.find(l, uri) == null) l.add(n++, Store.item("id", uri, "name", "Playlist của tôi " + n, "on", true));
            Store.save(c, KEY, l);
        }
        return Store.load(c, KEY);
    }

    /** Puts back built-ins that were deleted; everything else stays as it is. */
    public static void restore(Context c) {
        List<JSONObject> l = all(c);
        for (String[] b : BUILT_IN) if (Store.find(l, "spotify:playlist:" + b[0]) == null)
            l.add(Store.item("id", "spotify:playlist:" + b[0], "name", b[1], "on", "1".equals(b[2])));
        Store.save(c, KEY, l);
    }
    public static boolean complete(Context c) {
        List<JSONObject> l = all(c);
        for (String[] b : BUILT_IN) if (Store.find(l, "spotify:playlist:" + b[0]) == null) return false;
        return true;
    }

    /** One that is on, other than this one; this one when there is no other. */
    public static String other(Context c, String uri) {
        List<String> l = enabled(c);
        l.remove(uri);
        return l.isEmpty() ? uri : l.get(new Random().nextInt(l.size()));
    }

    public static List<String> enabled(Context c) {
        List<String> out = new ArrayList<>();
        for (JSONObject o : all(c)) if (o.optBoolean("on")) out.add(o.optString("id"));
        return out;
    }

    public static String random(Context c) {
        List<String> l = enabled(c);
        return l.isEmpty() ? "spotify:playlist:" + BUILT_IN[0][0] : l.get(new Random().nextInt(l.size()));
    }

    /** Asks Spotify's public oEmbed page for the title. Null when the link does not exist. Not for the main thread. */
    public static String lookup(String uri) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL("https://open.spotify.com/oembed?url="
                + URLEncoder.encode(SpotifyLink.web(uri), "UTF-8")).openConnection();
        h.setConnectTimeout(8000); h.setReadTimeout(8000);
        try {
            int code = h.getResponseCode();
            if (code == 404 || code == 400) return null;
            if (code != 200) throw new IOException("HTTP " + code);
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[4096];
            try (InputStream in = h.getInputStream()) { for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n); }
            return new JSONObject(new String(o.toByteArray(), StandardCharsets.UTF_8)).optString("title");
        } catch (JSONException e) { throw new IOException(e); } finally { h.disconnect(); }
    }
}
