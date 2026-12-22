package vn.local.sleepspot.spotify;

import static vn.local.sleepspot.core.Lang.tr;

import android.content.Context;
import android.widget.Toast;
import vn.local.sleepspot.data.*;

/** Plays one playlist for a few seconds exactly the way the alarm does, records the outcome, and comes back. */
public final class TrialPlay {
    private static Attempt now;

    /** The playlist being tried, or null. */
    public static String running() { return now == null ? null : now.uri; }

    public static void start(Context any, String uri) {
        if (now != null || Ringing.on) return;
        Context c = any.getApplicationContext();
        now = new Attempt(c, uri, false, 5, how -> done(c, how));
        now.start();
    }

    private static void done(Context c, int how) {
        String uri = now.uri;
        boolean stays = now.stays();
        now = null;
        // Leaving early or having no network says nothing about the playlist
        if (how == Attempt.DONE) Store.set(c, Playlists.KEY, uri, "state", "played", "info", Spotify.title(Spotify.session(c)).replace("\n", " · "));
        else if (how == Attempt.OFFLINE) Toast.makeText(c, tr("playlists.offline"), Toast.LENGTH_LONG).show();
        else if (!stays) Store.set(c, Playlists.KEY, uri, "state", "silent", "info", "");
        Preload.comeBack(c, stays, 1);
    }

    /** The app is on the screen again. */
    public static void back() {
        if (now != null) now.stay();
    }

    /** The real alarm wins. */
    public static void stop() {
        if (now != null) now.cancel();
        now = null;
    }
}
