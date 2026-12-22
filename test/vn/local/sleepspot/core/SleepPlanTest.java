package vn.local.sleepspot.core;

import static vn.local.sleepspot.Check.*;

import java.util.*;

public class SleepPlanTest {
    private static final long MIN = SleepPlan.MIN;

    private static long at(int day, int h, int m) { return new GregorianCalendar(2026, Calendar.DECEMBER, day, h, m, 0).getTimeInMillis(); }
    private static String times(List<SleepPlan.Choice> l) {
        StringBuilder s = new StringBuilder();
        for (SleepPlan.Choice c : l) s.append(c.minutes).append('=').append(SleepPlan.clock(c.at)).append(' ');
        return s.toString().trim();
    }

    public void wakeTimesAreNapsThenWholeCyclesAfterFallingAsleep() {
        same("15=22:30 30=22:45 90=23:45 180=01:15 270=02:45 360=04:15 450=05:45 540=07:15", times(SleepPlan.wakeTimes(at(22, 22, 0), 15)));
    }
    public void wakeTimesDropTheSeconds() {
        same(0L, SleepPlan.wakeTimes(at(22, 22, 0) + 42_123, 14).get(0).at % MIN);
    }
    public void bedtimesCountBackFromTheWakeUpTime() {
        same("15=06:30 30=06:15 90=05:15 180=03:45 270=02:15 360=00:45 450=23:15 540=21:45", times(SleepPlan.bedtimes(at(23, 7, 0), 15, at(22, 20, 0))));
    }
    public void bedtimesAlreadyGoneAreLeftOut() {
        same("15=06:30 30=06:15 90=05:15", times(SleepPlan.bedtimes(at(23, 7, 0), 15, at(23, 4, 0))));
        same("", times(SleepPlan.bedtimes(at(23, 7, 0), 15, at(23, 6, 50))));
    }
    public void aBedtimeRightNowStillCounts() {
        same("15=06:30", times(SleepPlan.bedtimes(at(23, 7, 0), 15, at(23, 6, 30) + 59_000)));
    }
    public void labelsForNapsAndLongNights() {
        List<SleepPlan.Choice> l = SleepPlan.wakeTimes(at(22, 22, 0), 0);
        yes(l.get(1).nap()); no(l.get(2).nap());
        no(l.get(5).recommended()); yes(l.get(6).recommended()); yes(l.get(7).recommended());
    }
    public void nextIsTodayOrTomorrow() {
        same(at(22, 23, 0), SleepPlan.next(23, 0, at(22, 22, 0)));
        same(at(23, 6, 30), SleepPlan.next(6, 30, at(22, 22, 0)));
    }
    public void nextIsNeverThisVeryMoment() {
        same(at(23, 22, 0), SleepPlan.next(22, 0, at(22, 22, 0)));
        same(at(23, 22, 0), SleepPlan.next(22, 0, at(22, 22, 0) + 30_000));
    }
    public void lengthsInWords() {
        same("Chợp mắt 15 phút", SleepPlan.length(15));
        same("1 chu kỳ · 1 giờ 30 phút", SleepPlan.length(90));
        same("6 chu kỳ · 9 giờ", SleepPlan.length(540));
        Lang.EN = true;
        same("30-minute nap", SleepPlan.length(30));
        same("1 cycle · 1 h 30 min", SleepPlan.length(90));
        same("2 cycles · 3 h", SleepPlan.length(180));
    }
    public void timeLeftIsRounded() {
        same("chưa đầy 1 phút", SleepPlan.left(29_000, 0));
        same("1 phút", SleepPlan.left(31_000, 0));
        same("1 giờ", SleepPlan.left(60 * MIN - 10_000, 0));
        same("7 giờ 44 phút", SleepPlan.left(464 * MIN, 0));
        same("chưa đầy 1 phút", SleepPlan.left(0, 5 * MIN));
    }
}
