package vn.local.sleepspot.spotify;

import static vn.local.sleepspot.core.Lang.tr;

import android.app.KeyguardManager;
import android.content.*;
import android.media.AudioManager;
import android.media.session.MediaController;
import android.os.*;
import android.util.Log;
import org.json.JSONObject;
import vn.local.sleepspot.data.*;

/**
 * A locked phone cannot switch Spotify to another playlist, but it can go on with what Spotify already has. So on phones
 * with a secure lock the playlist is chosen when the alarm is set: Spotify opens muted, starts it, and is paused again.
 */
public final class Preload {
    static final int BUSY = 1, DONE = 2, FAILED = 3, IN_USE = 4;
    private static final int LIMIT = 50;
    private static final Handler h = new Handler(Looper.getMainLooper());
    private static String uri;           // non-null while working
    private static int sec, tries, heard;

    public static boolean secure(Context c) { return c.getSystemService(KeyguardManager.class).isKeyguardSecure(); }
    public static boolean wanted(Context c) { return secure(c) && Prefs.PRELOAD.get(c); }

    /** Lets Spotify start in the background while the user is still picking a time. */
    public static void warm(Context c) {
        if (wanted(c) && uri == null && !Ringing.on && Spotify.session(c) == null) c.sendBroadcast(Parts.prepare(c));
    }

    public static void start(Context any) {
        Context c = any.getApplicationContext();
        long at = Prefs.AT.get(c);
        Prefs.LOAD_AT.set(c, 0L);
        if (!wanted(c) || uri != null || TrialPlay.running != null || at - System.currentTimeMillis() < 60_000) return;
        MediaController s = Spotify.session(c);
        if (s != null && Spotify.playing(c, s)) { save(c, at, "", IN_USE); return; }      // never cut off what is being listened to
        Net.wake(c);
        uri = Playlists.random(c);
        sec = tries = heard = 0;
        save(c, at, uri, BUSY);
        AudioManager am = c.getSystemService(AudioManager.class);
        Prefs.QUIET_FROM.save(c, am.getStreamVolume(AudioManager.STREAM_MUSIC));
        am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0);
        Spotify.open(c, uri + ":play");
        h.postDelayed(() -> tick(c), 1000);
    }

    private static void tick(Context c) {
        if (uri == null) return;
        MediaController s = Spotify.session(c);
        if (s != null && Spotify.playing(c, s)) {
            if (++heard == 1) Spotify.shuffleOn(s);
            if (heard >= 3) { s.getTransportControls().pause(); end(c, DONE); return; }
        } else if (s != null && heard == 0 && (++tries == 7 || tries == 17 || tries == 27)) {
            Spotify.open(c, Spotify.ELSEWHERE);
            h.postDelayed(() -> { if (uri != null) Spotify.open(c, uri + ":play"); }, 1500);
        }
        if (++sec > LIMIT) end(c, FAILED); else h.postDelayed(() -> tick(c), 1000);
    }

    private static void end(Context c, int state) {
        Log.i(Parts.TAG, "preload " + uri + " state=" + state + " after " + sec + "s");
        save(c, Prefs.AT.get(c), uri, state);
        uri = null;
        // The pause needs a moment, or the last note comes through at full volume.
        h.postDelayed(() -> restoreVolume(c), 700);
        c.startActivity(Parts.main(c).putExtra("tab", 0).putExtra("y", 0).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }

    /** The alarm rings, or was cancelled, while this is still working. */
    public static void stop(Context c) {
        if (uri != null) {
            MediaController s = Spotify.session(c);
            if (s != null && !Ringing.on) s.getTransportControls().pause();
        }
        uri = null;
        restoreVolume(c);
    }

    /** Also called when the app opens, in case it was killed halfway. */
    public static void restoreVolume(Context c) {
        int v = Prefs.QUIET_FROM.get(c);
        if (v < 0 || uri != null) return;
        Prefs.QUIET_FROM.clear(c);
        c.getSystemService(AudioManager.class).setStreamVolume(AudioManager.STREAM_MUSIC, v, 0);
    }

    private static void save(Context c, long at, String u, int state) {
        Prefs.LOAD_STATE.put(Prefs.LOAD_URI.put(Prefs.LOAD_AT.put(Prefs.of(c).edit(), at), u), state).commit();
    }

    /** The playlist loaded for the alarm due at this time, or null. */
    public static String ready(Context c, long at) {
        return at != 0 && Prefs.LOAD_AT.get(c) == at && Prefs.LOAD_STATE.get(c) == DONE ? Prefs.LOAD_URI.get(c) : null;
    }

    /** One line for the card of the pending alarm, "" when there is nothing to say. */
    public static String note(Context c, long at) {
        if (Prefs.LOAD_AT.get(c) != at) return "";
        JSONObject o = Store.find(Playlists.all(c), Prefs.LOAD_URI.get(c));
        String name = o == null ? "" : o.optString("name");
        switch (Prefs.LOAD_STATE.get(c)) {
            case BUSY: return uri == null ? "" : tr("Đang nạp playlist ", "Loading ") + name + "…";
            case DONE: return tr("Sẽ phát từ ", "Will play from ") + name;
            case FAILED: return tr("Chưa nạp được playlist, sẽ phát danh sách nghe gần nhất", "Playlist not loaded, will play what you had last");
            default: return tr("Spotify đang phát nên giữ nguyên danh sách đó", "Spotify is playing, so that list stays");
        }
    }
}
