package vn.local.sleepspot.core;

/**
 * Decides, once a second, what to do after Spotify was asked to play a playlist. It must never go on without end: a
 * player that is still loading is left alone, and a link is opened a few times at most.
 */
public final class Loading {
    /** AGAIN: it ignored the link, try once more. */
    public static final int WAIT = 0, AGAIN = 1, DONE = 2, GIVE_UP = 3;
    /** As in Android's PlaybackState; ABSENT when Spotify has nothing to watch yet. */
    public static final int ABSENT = -1, PAUSED = 2, PLAYING = 3;
    private static final int PATIENCE = 5, MORE = 2, LOST = 12, LIMIT = 45;        // seconds, times, seconds, seconds
    private final int enough;
    private int sec, idle, none, heard, again;

    /** enough: seconds of playing that count as success. */
    public Loading(int enough) { this.enough = enough; }

    public int seconds() { return sec; }
    /** Buffering, connecting or skipping: it has understood, and needs time or a better network. */
    public static boolean busy(int state) { return state == 6 || state >= 8 && state <= 11; }

    /** mayOpen: false without a network, when only what is on the phone plays, and once the user is back in the app. */
    public int next(int state, boolean mayOpen) {
        sec++;
        if (state == PLAYING) return ++heard >= enough ? DONE : WAIT;
        if (sec >= LIMIT) return GIVE_UP;
        if (state == ABSENT) {               // still starting, or it started and forgot the link meanwhile
            if (++none < LOST || !mayOpen || again == MORE) return WAIT;
            again++;
            none = 0;
            return AGAIN;
        }
        if (busy(state) || ++idle < PATIENCE) return WAIT;
        if (!mayOpen || again == MORE) return GIVE_UP;
        again++;
        idle = 0;
        return AGAIN;
    }
}
