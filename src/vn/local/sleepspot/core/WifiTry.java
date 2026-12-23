package vn.local.sleepspot.core;

/** What one try at turning Wi-Fi on says about the phone. Xiaomi's HyperOS wants a tap every time, useless while asleep. */
public final class WifiTry {
    public static final int ALONE = 0, ASKS = 1, UNCLEAR = 2;
    private static final int QUICK = 1000;

    private WifiTry() {}

    /** Before the first try: whether to count on a question. Finding out at night would leave it on top of the alarm, and it never closes by itself. */
    public static boolean likelyAsks(String maker, int sdk) { return maker.equalsIgnoreCase("xiaomi") && sdk >= 34; }

    /**
     * took: how long Android needed to answer, a question may hold it up. covered: something came over the app within a
     * second. soon, later: Wi-Fi was coming on after a second, and after four.
     */
    public static int read(boolean accepted, long took, boolean covered, boolean soon, boolean later) {
        if (!accepted || took > QUICK) return ASKS;
        return soon ? ALONE : later && !covered ? UNCLEAR : ASKS;       // coming on late can be a slow phone as well as a tap
    }
}
