package vn.local.sleepspot.spotify;

import android.content.*;
import android.media.session.MediaController;
import android.os.*;
import android.util.Log;
import vn.local.sleepspot.data.*;

/** Plays one playlist for a few seconds exactly the way the alarm does, records the outcome, and comes back. */
public final class TrialPlay {
    public static String running;      // the playlist being tried, or null
    private static final Handler h = new Handler(Looper.getMainLooper());
    private static int sec, tries, heard;

    public static void start(Context any, String uri) {
        if (running != null || Ringing.on) return;
        Context c = any.getApplicationContext();
        running = uri; sec = tries = heard = 0;
        MediaController s = Spotify.session(c);
        if (Spotify.playing(c, s) && s != null) s.getTransportControls().pause();
        h.postDelayed(() -> { Spotify.open(c, uri + ":play"); tick(c); }, 700);
    }

    private static void tick(Context c) {
        if (Ringing.on) { running = null; return; }        // the real alarm wins
        MediaController s = Spotify.session(c);
        if (sec > 0 && Spotify.playing(c, s)) {
            if (++heard >= 5) { done(c, s, true); return; }
        } else if (s != null && heard == 0 && (++tries == 7 || tries == 17)) {
            String uri = running;
            Spotify.open(c, Spotify.ELSEWHERE);
            h.postDelayed(() -> { if (uri.equals(running)) Spotify.open(c, uri + ":play"); }, 1500);
        }
        if (++sec > 50) done(c, s, false); else h.postDelayed(() -> tick(c), 1000);
    }

    private static void done(Context c, MediaController s, boolean ok) {
        Log.i(Parts.TAG, "test " + running + " ok=" + ok + " after " + sec + "s");
        Store.set(c, Playlists.KEY, running, "state", ok ? "played" : "silent",
                "info", ok ? Spotify.title(s).replace("\n", " · ") : "");
        if (s != null) s.getTransportControls().pause();
        running = null;
        c.startActivity(Parts.main(c).putExtra("tab", 1)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }
}
