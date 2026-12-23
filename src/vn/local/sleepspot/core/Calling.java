package vn.local.sleepspot.core;

/**
 * Decides, once a second, whether to open the playlist's link while the alarm rings and nothing plays yet. After a
 * reboot Spotify starts slowly and forgets its first link, and a phone may silently refuse to open another app from the
 * background. Neither tells us, so the link is opened again, first of all when the alarm screen is there to do it.
 */
public final class Calling {
    private static final int BLIND = 4, AGAIN = 10, SLOW = 30, QUICK = 4, MOST = 8;       // seconds, seconds, seconds, times, times
    private int opens, last;
    private boolean seen;                // the last time was from the alarm screen, which no phone refuses

    /** screen: the alarm screen is in front. there: Spotify shows signs of life, so silence is not a lost link. */
    public boolean next(int sec, boolean screen, boolean there) {
        boolean go;
        if (opens == 0) go = sec >= 1 && (screen || sec >= BLIND);
        else if (opens >= MOST) go = false;
        else go = screen && !seen && sec - last >= 2 || !there && sec - last >= (opens < QUICK ? AGAIN : SLOW);
        if (go) opened(sec, screen);
        return go;
    }

    /** Opened for another reason. */
    public void opened(int sec, boolean screen) { opens++; last = sec; seen = screen; }
}
