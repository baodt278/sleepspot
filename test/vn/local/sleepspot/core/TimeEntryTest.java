package vn.local.sleepspot.core;

import static vn.local.sleepspot.Check.*;

public class TimeEntryTest {
    private static String type(String keys) {
        String s = "";
        for (char k : keys.toCharArray()) { String n = TimeEntry.type(s, k - '0'); if (n != null) s = n; }
        int[] t = TimeEntry.read(s);
        return t[0] + ":" + t[1];
    }

    public void theFourSidesOfTheDial() {
        same(12, TimeEntry.hour(0, -1, false)); same(3, TimeEntry.hour(1, 0, false)); same(6, TimeEntry.hour(0, 1, false)); same(9, TimeEntry.hour(-1, 0, false));
        same(0, TimeEntry.hour(0, -1, true)); same(15, TimeEntry.hour(1, 0, true)); same(18, TimeEntry.hour(0, 1, true)); same(21, TimeEntry.hour(-1, 0, true));
        same(0, TimeEntry.minute(0, -1)); same(15, TimeEntry.minute(1, 0)); same(30, TimeEntry.minute(0, 1)); same(45, TimeEntry.minute(-1, 0));
    }
    public void everyHourAndMinuteCanBeReached() {
        for (int h = 0; h < 24; h++) { double a = Math.PI * 2 * (h % 12) / 12; same(h, TimeEntry.hour(Math.sin(a), -Math.cos(a), TimeEntry.inner(h))); }
        for (int m = 0; m < 60; m++) { double a = Math.PI * 2 * m / 60; same(m, TimeEntry.minute(Math.sin(a), -Math.cos(a))); }
    }
    public void justLeftOfTheTopIsTheNearestStep() {
        same(0, TimeEntry.minute(-0.01, -1)); same(59, TimeEntry.minute(-0.1, -1)); same(12, TimeEntry.hour(-0.1, -1, false));
    }
    public void typingATime() {
        same("6:30", type("0630")); same("6:30", type("630")); same("23:59", type("2359")); same("7:50", type("75")); same("0:0", type(""));
        same("14:7", type("147"));
    }
    public void impossibleDigitsAreRefused() {
        same(null, TimeEntry.type("2", 4));
        same("23:0", type("2453"));                 // 4 and 5 are refused, 3 fits
        same("6:0", type("06306"));                 // a full time starts over
    }
    public void whateverIsTypedIsARealTime() {
        for (int n = 0; n < 100_000; n++) {
            String[] t = type(String.format("%05d", n)).split(":");
            yes(Integer.parseInt(t[0]) < 24 && Integer.parseInt(t[1]) < 60);
        }
    }
}
