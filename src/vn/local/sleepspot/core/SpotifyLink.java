package vn.local.sleepspot.core;

import java.util.*;
import java.util.regex.*;

/** Finds Spotify playlists, albums and artists in whatever text was pasted. */
public final class SpotifyLink {
    private static final Pattern LINK = Pattern.compile("(playlist|album|artist)[/:]([A-Za-z0-9]{22})");
    private SpotifyLink() {}

    /** As "spotify:playlist:…" addresses, in the order they appear. */
    public static List<String> find(String text) {
        List<String> out = new ArrayList<>();
        Matcher m = LINK.matcher(text);
        while (m.find()) out.add("spotify:" + m.group(1) + ":" + m.group(2));
        return out;
    }

    /** "spotify:playlist:x" as "https://open.spotify.com/playlist/x" */
    public static String web(String uri) {
        String[] p = uri.split(":");
        return "https://open.spotify.com/" + p[1] + "/" + p[2];
    }
}
