package vn.local.sleepspot;

import android.content.*;
import android.media.session.*;
import android.net.Uri;
import android.os.*;
import android.util.Log;

/** Plays one playlist for a few seconds exactly the way the alarm does, records the outcome, and comes back. */
final class Tester {
    static String running;
    private static final Handler h = new Handler(Looper.getMainLooper());
    private static int sec, tries, heard;

    static void start(Context any, String uri) {
        if (running != null || AlarmService.ringing) return;
        Context c = any.getApplicationContext();
        running = uri; sec = tries = heard = 0;
        MediaController s = AlarmService.spotify(c);
        if (AlarmService.playing(c, s) && s != null) s.getTransportControls().pause();
        h.postDelayed(() -> { open(c, uri + ":play"); tick(c); }, 700);
    }

    private static void tick(Context c) {
        if (AlarmService.ringing) { running = null; return; }        // the real alarm wins
        MediaController s = AlarmService.spotify(c);
        if (sec > 0 && AlarmService.playing(c, s)) {
            if (++heard >= 5) { done(c, s, true); return; }
        } else if (s != null && heard == 0 && (++tries == 7 || tries == 17)) {
            String uri = running;
            open(c, "spotify:collection:tracks");
            h.postDelayed(() -> { if (uri.equals(running)) open(c, uri + ":play"); }, 1500);
        }
        if (++sec > 50) done(c, s, false); else h.postDelayed(() -> tick(c), 1000);
    }

    private static void done(Context c, MediaController s, boolean ok) {
        Log.i(AlarmService.TAG, "test " + running + " ok=" + ok + " after " + sec + "s");
        Store.set(c, Playlists.KEY, running, "state", ok ? "played" : "silent",
                "info", ok ? AlarmService.title(s).replace("\n", " · ") : "");
        if (s != null) s.getTransportControls().pause();
        running = null;
        c.startActivity(new Intent(c, MainActivity.class).putExtra("tab", 1)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }

    private static void open(Context c, String link) {
        try {
            c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)).setPackage(AlarmService.SPOTIFY)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) { Log.w(AlarmService.TAG, "test open", e); }
    }
}
