package vn.local.sleepspot.core;

/** Turns the place of a finger into a value. */
public final class Gauge {
    private Gauge() {}

    /** On a half circle that runs from min on the left, over the top, to max on the right. x, y from its centre, y down. */
    public static int arc(double x, double y, int min, int max) {
        double part = y > 0 ? x < 0 ? 0 : 1 : 1 - Math.atan2(Math.abs(y), x) / Math.PI;
        return min + (int) Math.round(part * (max - min));
    }

    /** On a ruler with a line for every step; the nearest line counts. x from the first line, width to the last one. */
    public static int ticks(double x, double width, int step, int min, int max) {
        int n = (max - min) / step;
        return min + step * (int) Math.max(0, Math.min(n, Math.round(x / width * n)));
    }

    /** On a row of bars, one for every step up to max; the bar under the finger is the last one lit. x from the left. */
    public static int bars(double x, double width, int step, int min, int max) {
        int n = (int) Math.ceil(x / width * (max / step));
        return Math.max(min, Math.min(max, n * step));
    }
}
