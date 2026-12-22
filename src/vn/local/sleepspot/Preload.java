package vn.local.sleepspot;

import android.app.KeyguardManager;
import android.content.*;
import android.media.AudioManager;
import android.media.session.MediaController;
import android.net.Uri;
import android.os.*;
import android.util.Log;
import org.json.JSONObject;

/**
 * A locked phone cannot switch Spotify to another playlist, but it can go on with what Spotify already has. So on phones
 * with a secure lock the playlist is chosen when the alarm is set: Spotify opens muted, starts it, and is paused again.
 */
final class Preload {
    static final int BUSY = 1, DONE = 2, FAILED = 3, IN_USE = 4;
    private static final int LIMIT = 50;
    private static final Handler h = new Handler(Looper.getMainLooper());
    private static String uri;           // non-null while working
    private static int sec, tries, heard;

    static boolean secure(Context c) { return c.getSystemService(KeyguardManager.class).isKeyguardSecure(); }
    static boolean wanted(Context c) { return secure(c) && Alarms.prefs(c).getBoolean("preload", true); }

    /** Lets Spotify start in the background while the user is still picking a time. */
    static void warm(Context c) {
        if (wanted(c) && uri == null && !AlarmService.ringing && AlarmService.spotify(c) == null) c.sendBroadcast(new Intent(c, PrepareReceiver.class));
    }

    static void start(Context any) {
        Context c = any.getApplicationContext();
        long at = Alarms.next(c);
        Alarms.prefs(c).edit().remove("loadAt").apply();
        if (!wanted(c) || uri != null || Tester.running != null || at - System.currentTimeMillis() < 60_000) return;
        MediaController s = AlarmService.spotify(c);
        if (s != null && AlarmService.playing(c, s)) { save(c, at, "", IN_USE); return; }      // never cut off what is being listened to
        Net.wake(c);
        uri = Playlists.random(c);
        sec = tries = heard = 0;
        save(c, at, uri, BUSY);
        AudioManager am = c.getSystemService(AudioManager.class);
        Alarms.prefs(c).edit().putInt("quietFrom", am.getStreamVolume(AudioManager.STREAM_MUSIC)).commit();
        am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0);
        open(c, uri + ":play");
        h.postDelayed(() -> tick(c), 1000);
    }

    private static void tick(Context c) {
        if (uri == null) return;
        MediaController s = AlarmService.spotify(c);
        if (s != null && AlarmService.playing(c, s)) {
            if (++heard == 1) AlarmService.shuffleOn(s);
            if (heard >= 3) { s.getTransportControls().pause(); end(c, DONE); return; }
        } else if (s != null && heard == 0 && (++tries == 7 || tries == 17 || tries == 27)) {
            open(c, "spotify:collection:tracks");
            h.postDelayed(() -> { if (uri != null) open(c, uri + ":play"); }, 1500);
        }
        if (++sec > LIMIT) end(c, FAILED); else h.postDelayed(() -> tick(c), 1000);
    }

    private static void end(Context c, int state) {
        Log.i(AlarmService.TAG, "preload " + uri + " state=" + state + " after " + sec + "s");
        save(c, Alarms.next(c), uri, state);
        uri = null;
        // The pause needs a moment, or the last note comes through at full volume.
        h.postDelayed(() -> restoreVolume(c), 700);
        c.startActivity(new Intent(c, MainActivity.class).putExtra("tab", 0).putExtra("y", 0).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }

    /** The alarm rings, or was cancelled, while this is still working. */
    static void stop(Context c) {
        if (uri != null) {
            MediaController s = AlarmService.spotify(c);
            if (s != null && !AlarmService.ringing) s.getTransportControls().pause();
        }
        uri = null;
        restoreVolume(c);
    }

    /** Also called when the app opens, in case it was killed halfway. */
    static void restoreVolume(Context c) {
        int v = Alarms.prefs(c).getInt("quietFrom", -1);
        if (v < 0 || uri != null) return;
        Alarms.prefs(c).edit().remove("quietFrom").commit();
        c.getSystemService(AudioManager.class).setStreamVolume(AudioManager.STREAM_MUSIC, v, 0);
    }

    private static void save(Context c, long at, String u, int state) {
        Alarms.prefs(c).edit().putLong("loadAt", at).putString("loadUri", u).putInt("loadState", state).commit();
    }

    /** The playlist loaded for the alarm due at this time, or null. */
    static String ready(Context c, long at) {
        SharedPreferences p = Alarms.prefs(c);
        return at != 0 && p.getLong("loadAt", 0) == at && p.getInt("loadState", 0) == DONE ? p.getString("loadUri", null) : null;
    }

    /** One line for the card of the pending alarm, "" when there is nothing to say. */
    static String note(Context c, long at) {
        SharedPreferences p = Alarms.prefs(c);
        if (p.getLong("loadAt", 0) != at) return "";
        JSONObject o = Store.find(Playlists.all(c), p.getString("loadUri", ""));
        String name = o == null ? "" : o.optString("name");
        switch (p.getInt("loadState", 0)) {
            case BUSY: return uri == null ? "" : Ui.tr("Đang nạp playlist ", "Loading ") + name + "…";
            case DONE: return Ui.tr("Sẽ phát từ ", "Will play from ") + name;
            case FAILED: return Ui.tr("Chưa nạp được playlist, sẽ phát danh sách nghe gần nhất", "Playlist not loaded, will play what you had last");
            default: return Ui.tr("Spotify đang phát nên giữ nguyên danh sách đó", "Spotify is playing, so that list stays");
        }
    }

    private static void open(Context c, String link) {
        try { c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)).setPackage(AlarmService.SPOTIFY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (Exception e) { Log.w(AlarmService.TAG, "preload open", e); }
    }
}
