package vn.local.sleepspot.core;

/** The arithmetic behind the ways to enter a time. */
public final class TimeEntry {
    private TimeEntry() {}

    /**
     * The hour under a finger on a 24-hour dial: 12, 1 … 11 on the outer ring, 0, 13 … 23 on the inner one.
     * x and y are measured from the centre, y pointing down.
     */
    public static int hour(double x, double y, boolean inner) {
        int n = step(x, y, 12);
        return inner ? n == 0 ? 0 : n + 12 : n == 0 ? 12 : n;
    }
    public static int minute(double x, double y) { return step(x, y, 60); }
    public static boolean inner(int hour) { return hour == 0 || hour > 12; }

    /** Which of so many equal steps, clockwise from the top. */
    private static int step(double x, double y, int count) {
        double turn = Math.atan2(x, -y) / (2 * Math.PI);
        return Math.floorMod(Math.round(turn * count), count);
    }

    /**
     * Adds a digit to a time being typed from left to right ("", "0", "06", "063", "0630"), so that it always stays a
     * real time. A digit that can only be the last of its pair gets its zero by itself: 6 gives "06". A full time
     * starts over. Null when the digit cannot come here, as 5 after 2.
     */
    public static String type(String typed, int digit) {
        if (typed.length() >= 4) typed = "";
        if (typed.length() == 0 && digit > 2 || typed.length() == 2 && digit > 5) return typed + "0" + digit;
        if (typed.length() == 1 && typed.charAt(0) == '2' && digit > 3) return null;
        return typed + digit;
    }

    /** Hour and minute of what was typed so far, missing digits being zero. */
    public static int[] read(String typed) {
        String s = (typed + "0000").substring(0, 4);
        return new int[]{Integer.parseInt(s.substring(0, 2)), Integer.parseInt(s.substring(2))};
    }
}
