package vn.local.sleepspot.spotify;

import static vn.local.sleepspot.core.Lang.tr;

import android.app.KeyguardManager;
import android.content.*;
import android.media.AudioManager;
import android.media.session.MediaController;
import android.os.*;
import org.json.JSONObject;
import vn.local.sleepspot.data.*;

/**
 * A locked phone cannot switch Spotify to another playlist, but it can go on with what Spotify already has. So on phones
 * with a secure lock the playlist is chosen when the alarm is set: Spotify opens muted, starts it, and is paused again.
 */
public final class Preload {
    /** Saved numbers; the other ways to end are in Attempt. */
    static final int BUSY = 1, IN_USE = 4;
    private static final Handler h = new Handler(Looper.getMainLooper());
    private static Attempt now;          // non-null while working

    public static boolean secure(Context c) { return c.getSystemService(KeyguardManager.class).isKeyguardSecure(); }
    public static boolean wanted(Context c) { return secure(c) && Prefs.PRELOAD.get(c); }

    /** Lets Spotify start in the background while the user is still picking a time. */
    public static void warm(Context c) {
        if (wanted(c) && now == null && !Ringing.on && Spotify.session(c) == null) c.sendBroadcast(Parts.prepare(c));
    }

    /** For the alarm that was just set. */
    public static void start(Context any) { start(any, false); }

    /** anyway: the user asked for it, even if that stops the music Spotify is playing. */
    public static void start(Context any, boolean anyway) {
        Context c = any.getApplicationContext();
        long at = Prefs.AT.get(c);
        if (now != null) { save(c, at, now.uri, BUSY); return; }       // only the time was changed
        Prefs.LOAD_AT.set(c, 0L);
        if (!wanted(c) || TrialPlay.running() != null || at - System.currentTimeMillis() < 60_000) return;
        MediaController s = Spotify.session(c);
        if (!anyway && s != null && Spotify.playing(c, s)) { save(c, at, "", IN_USE); return; }      // never cut off what is being listened to
        h.removeCallbacksAndMessages(null); waiting = false;
        restoreVolume(c);                // the one before may still have it at zero
        AudioManager am = c.getSystemService(AudioManager.class);
        Prefs.QUIET_FROM.save(c, am.getStreamVolume(AudioManager.STREAM_MUSIC));
        now = new Attempt(c, Playlists.random(c), true, 3, how -> end(c, how));
        save(c, at, now.uri, BUSY);
        am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0);
        now.start();
    }

    private static void end(Context c, int how) {
        boolean stays = now.stays();
        save(c, Prefs.AT.get(c), now.uri, how);
        now = null;
        // The pause needs a moment, or the last note comes through at full volume.
        waiting = true;
        h.postDelayed(() -> { waiting = false; restoreVolume(c); }, 700);
        comeBack(c, stays, 0);
    }

    /** Set while the app is on the screen: draws it anew. */
    public static Runnable front;

    /** stays: the app was brought back earlier, so nobody is waiting in Spotify. */
    static void comeBack(Context c, boolean stays, int tab) {
        if (front != null) front.run();
        else if (!stays) {
            Intent i = Parts.main(c).putExtra("tab", tab).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            c.startActivity(tab == 0 ? i.putExtra("y", 0) : i);        // the card of the alarm is at the top
        }
    }

    private static boolean waiting;      // the volume is about to be given back
    /** The app is on the screen again. */
    public static void back(Context c) {
        if (now != null) now.stay();
        if (!waiting) restoreVolume(c);        // in case it was killed halfway
    }

    /** The alarm rings, or was cancelled, while this is still working. */
    public static void stop(Context c) {
        h.removeCallbacksAndMessages(null); waiting = false;
        if (now != null) now.cancel();
        now = null;
        restoreVolume(c);
    }

    private static void restoreVolume(Context c) {
        int v = Prefs.QUIET_FROM.get(c);
        if (v < 0 || now != null) return;
        Prefs.QUIET_FROM.clear(c);
        c.getSystemService(AudioManager.class).setStreamVolume(AudioManager.STREAM_MUSIC, v, 0);
    }

    private static void save(Context c, long at, String u, int state) {
        Prefs.LOAD_STATE.put(Prefs.LOAD_URI.put(Prefs.LOAD_AT.put(Prefs.of(c).edit(), at), u), state).commit();
    }

    /** The playlist loaded for the alarm due at this time, or null. */
    public static String ready(Context c, long at) {
        return at != 0 && Prefs.LOAD_AT.get(c) == at && Prefs.LOAD_STATE.get(c) == Attempt.DONE ? Prefs.LOAD_URI.get(c) : null;
    }

    /** One line for the card of the pending alarm, "" when there is nothing to say. */
    public static String note(Context c, long at) {
        if (Prefs.LOAD_AT.get(c) != at) return "";
        JSONObject o = Store.find(Playlists.all(c), Prefs.LOAD_URI.get(c));
        String name = o == null ? "" : o.optString("name");
        switch (Prefs.LOAD_STATE.get(c)) {
            case BUSY: return now == null ? tr("preload.failed") : Net.offline(c) ? tr("preload.waiting") : tr("preload.loading", name);
            case Attempt.DONE: return tr("preload.done", name);
            case Attempt.FAILED: return tr("preload.failed");
            case Attempt.OFFLINE: return tr("preload.offline");
            default: return tr("preload.kept");
        }
    }

    /** Whether a button to load a playlist after all makes sense on that card. */
    public static boolean again(Context c, long at) {
        return now == null && wanted(c) && Prefs.LOAD_AT.get(c) == at && Prefs.LOAD_STATE.get(c) != Attempt.DONE && at - System.currentTimeMillis() > 60_000;
    }
}
