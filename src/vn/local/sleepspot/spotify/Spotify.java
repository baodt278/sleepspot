package vn.local.sleepspot.spotify;

import android.content.*;
import android.media.*;
import android.media.session.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import vn.local.sleepspot.core.*;
import vn.local.sleepspot.data.*;

/**
 * The remote control for the Spotify app. Only a ":play" link really switches playlist: Spotify ignores playFromUri and
 * the like from other apps, and obeys nothing more than play, pause, shuffle and next.
 */
public final class Spotify {
    static final String PACKAGE = "com.spotify.music";

    private Spotify() {}

    /** Spotify's media session; null while it is not running, or without notification access. */
    public static MediaController session(Context x) {
        try {
            for (MediaController c : x.getSystemService(MediaSessionManager.class).getActiveSessions(Parts.listener(x)))
                if (PACKAGE.equals(c.getPackageName())) return c;
        } catch (SecurityException noAccess) { /* works without it, only less random */ }
        return null;
    }

    public static boolean playing(Context x, MediaController c) {
        if (c == null) return x.getSystemService(AudioManager.class).isMusicActive();
        PlaybackState s = c.getPlaybackState();
        return s != null && s.getState() == PlaybackState.STATE_PLAYING;
    }

    /** What it is doing, see core/Loading. */
    public static int state(Context x) {
        MediaController c = session(x);
        PlaybackState s = c == null ? null : c.getPlaybackState();
        return s != null ? s.getState() : playing(x, c) ? Loading.PLAYING : Loading.ABSENT;
    }

    /** "title\nartist" */
    public static String title(MediaController c) {
        MediaMetadata m = c == null ? null : c.getMetadata();
        if (m == null) return Lang.tr("ring.playing_from_spotify");
        return m.getString(MediaMetadata.METADATA_KEY_TITLE) + "\n" + m.getString(MediaMetadata.METADATA_KEY_ARTIST);
    }

    public static void shuffleOn(MediaController c) {
        Bundle b = new Bundle();
        b.putInt("android.support.v4.media.session.action.ARGUMENT_SHUFFLE_MODE", 1);
        c.getTransportControls().sendCustomAction("android.support.v4.media.session.action.SET_SHUFFLE_MODE", b);
    }

    public static Intent link(String uri) {
        return new Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setPackage(PACKAGE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
    static void open(Context c, String uri) {
        try { c.startActivity(link(uri)); } catch (Exception e) { Journal.warn("open " + uri, e); }
    }

    /** Starts Spotify's process quietly. No key event is attached, so nothing plays. */
    public static void wake(Context c) {
        Journal.note("waking Spotify");
        c.sendBroadcast(button());
    }

    /** The play button of a headset: works without Spotify's screen, even when it has no media session yet. */
    public static void playButton(Context c) {
        for (int action : new int[]{KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP})
            c.sendBroadcast(button().putExtra(Intent.EXTRA_KEY_EVENT, new KeyEvent(action, KeyEvent.KEYCODE_MEDIA_PLAY)));
    }

    /** The same button, given to a session that is already there. */
    public static void playButton(MediaController c) {
        for (int action : new int[]{KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP}) c.dispatchMediaButtonEvent(new KeyEvent(action, KeyEvent.KEYCODE_MEDIA_PLAY));
    }

    private static Intent button() {
        return new Intent(Intent.ACTION_MEDIA_BUTTON).setComponent(new ComponentName(PACKAGE,
                "com.spotify.mediasession.mediasession.receiver.MediaButtonReceiver"))
                .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
    }
}
