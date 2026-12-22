package vn.local.sleepspot.spotify;

import android.content.Context;
import android.media.session.MediaController;
import android.os.*;
import java.util.function.IntConsumer;
import vn.local.sleepspot.core.Loading;
import vn.local.sleepspot.data.*;

/**
 * One try at making Spotify play a playlist, from opening its link to a clear yes or no. Opens only the user's playlists.
 * Spotify ignores the link of the playlist it already holds paused, whatever page it shows.
 */
final class Attempt {
    /** How it ended. Saved by Preload, so never change the numbers. */
    static final int DONE = 2, FAILED = 3, OFFLINE = 5;
    private static final int NETWORK = 10;      // seconds for Wi-Fi to connect after it was turned on

    String uri;
    private final Context c;
    private final Loading rule;
    private final IntConsumer end;
    private final Handler h = new Handler(Looper.getMainLooper());
    private int waited, last = -2;
    private long opened;                        // 0 = not yet
    private int agains;
    private final boolean any;                  // another playlist will do too
    private boolean shuffled, stay;

    /** enough: seconds of playing that count as success. */
    Attempt(Context c, String uri, boolean any, int enough, IntConsumer end) {
        this.c = c; this.uri = uri; this.any = any; this.end = end;
        rule = new Loading(enough);
    }

    void start() {
        Journal.note("load " + uri + ", network " + Net.kind(c));
        MediaController s = Spotify.session(c);
        if (s != null && Spotify.playing(c, s)) s.getTransportControls().pause();       // or it would pass for the new playlist
        Net.wake(c);
        h.postDelayed(this::first, 700);
    }

    private void first() {
        if (Net.offline(c) && Prefs.WIFI.get(c) && waited++ < NETWORK) { h.postDelayed(this::first, 1000); return; }
        opened = SystemClock.uptimeMillis();
        open();
        h.postDelayed(this::tick, 1000);
    }

    private void open() {
        Journal.note(rule.seconds() + "s open " + uri + ", network " + Net.kind(c));
        Spotify.open(c, uri + ":play");
    }

    private void again(int state) {
        boolean second = ++agains > 1;
        String o = second && any ? Playlists.other(c, uri) : uri;
        MediaController s = Spotify.session(c);
        if (second && o.equals(uri) && state == Loading.PAUSED && s != null) {      // this very playlist, then
            Journal.note(rule.seconds() + "s play");
            s.getTransportControls().play();
        } else { uri = o; open(); }
    }

    private void tick() {
        int state = Spotify.state(c);
        if (state != last) Journal.note(rule.seconds() + "s Spotify state " + state);
        last = state;
        if (state == Loading.PLAYING && !shuffled) {
            shuffled = true;
            MediaController s = Spotify.session(c);
            if (s != null) Spotify.shuffleOn(s);
        }
        switch (rule.next(state, !stay && !Net.offline(c))) {
            case Loading.DONE: finish(DONE); return;
            case Loading.GIVE_UP: finish(Net.offline(c) ? OFFLINE : FAILED); return;
            case Loading.AGAIN: again(state); break;
            default:
        }
        h.postDelayed(this::tick, 1000);
    }

    private void finish(int how) {
        Journal.note(rule.seconds() + "s load ended " + how);
        cancel();
        end.accept(how);
    }

    /** The app is on the screen again, by the user or because Spotify closed itself: go on, but open nothing any more. */
    void stay() {
        if (stay || opened == 0 || SystemClock.uptimeMillis() - opened < 1000) return;
        Journal.note(rule.seconds() + "s back in the app");
        stay = true;
    }
    boolean stays() { return stay; }

    /** Stops without a word. Also pauses a Spotify that is only loading, or it would start on its own later. */
    void cancel() {
        h.removeCallbacksAndMessages(null);
        MediaController s = opened == 0 || Ringing.on ? null : Spotify.session(c);
        if (s != null) s.getTransportControls().pause();
    }
}
