package vn.local.sleepspot.core;

import static vn.local.sleepspot.core.Lang.tr;

import java.text.SimpleDateFormat;
import java.util.*;

/** When to wake up or go to bed, in whole 90-minute cycles. All moments are milliseconds, as in System.currentTimeMillis(). */
public final class SleepPlan {
    public static final long MIN = 60_000L;
    public static final int CYCLE = 90;
    /** Sleep lengths offered, in minutes, shortest first: two naps, then 1 to 6 full cycles. */
    private static final int[] LENGTHS = {15, 30, 90, 180, 270, 360, 450, 540};

    /** One suggestion: sleep this many minutes, and the moment to wake up (or go to bed). */
    public static final class Choice {
        public final int minutes;
        public final long at;
        Choice(int minutes, long at) { this.minutes = minutes; this.at = at; }
        public boolean nap() { return minutes < CYCLE; }
        public boolean recommended() { return minutes >= 5 * CYCLE; }
    }

    private SleepPlan() {}

    /** Wake-up times for someone who goes to bed at this moment and needs so many minutes to fall asleep. */
    public static List<Choice> wakeTimes(long bed, int fallAsleep) {
        List<Choice> out = new ArrayList<>();
        for (int n : LENGTHS) out.add(new Choice(n, (bed + (fallAsleep + n) * MIN) / MIN * MIN));
        return out;
    }

    /** Bedtimes for a fixed wake-up time. The ones already gone are left out. */
    public static List<Choice> bedtimes(long wake, int fallAsleep, long now) {
        List<Choice> out = new ArrayList<>();
        for (int n : LENGTHS) {
            long at = wake - (fallAsleep + n) * MIN;
            if (at >= now - MIN) out.add(new Choice(n, at));
        }
        return out;
    }

    /** The next moment after now when the clock shows h:m. */
    public static long next(int h, int m, long now) {
        Calendar k = Calendar.getInstance();
        k.setTimeInMillis(now);
        k.set(Calendar.HOUR_OF_DAY, h); k.set(Calendar.MINUTE, m);
        k.set(Calendar.SECOND, 0); k.set(Calendar.MILLISECOND, 0);
        if (k.getTimeInMillis() <= now) k.add(Calendar.DATE, 1);
        return k.getTimeInMillis();
    }

    /** "06:30" */
    public static String clock(long at) { return new SimpleDateFormat("HH:mm", Locale.US).format(new Date(at)); }

    /** "Chợp mắt 15 phút", "5 chu kỳ · 7 giờ 30 phút" */
    public static String length(int min) {
        if (min < CYCLE) return tr("plan.nap", min);
        int n = min / CYCLE;
        return tr("plan.cycles", n, span(min));
    }

    /** "45 phút", "7 giờ", "7 giờ 30 phút" */
    public static String span(long min) {
        long h = min / 60, m = min % 60;
        return h == 0 ? tr("plan.minutes", m) : m == 0 ? tr("plan.hours", h) : tr("plan.hours_minutes", h, m);
    }

    /** Minutes of real sleep between going to bed and the alarm. */
    public static int asleep(long bed, int fallAsleep, long alarm) { return (int) Math.max(0, (alarm - bed + MIN / 2) / MIN - fallAsleep); }

    /** What that much sleep means: a nap, whole cycles (give or take 10 minutes), or waking up inside one. */
    public static String verdict(int asleep) {
        if (asleep <= 0) return tr("plan.no_sleep");
        if (asleep < CYCLE - 10) return tr("plan.nap", asleep);
        int whole = Math.round(asleep / (float) CYCLE);
        if (Math.abs(asleep - whole * CYCLE) <= 10) return tr("plan.full_cycles", whole);
        return tr("plan.inside_cycle", asleep / CYCLE + 1);
    }

    /** "Hôm nay", "Ngày mai" */
    public static String day(long at, long now) {
        Calendar a = Calendar.getInstance(), n = Calendar.getInstance();
        a.setTimeInMillis(at); n.setTimeInMillis(now);
        return a.get(Calendar.DAY_OF_YEAR) == n.get(Calendar.DAY_OF_YEAR) ? tr("plan.today") : tr("plan.tomorrow");
    }

    /** Time from now until then, rounded to the nearest minute. */
    public static String left(long at, long now) {
        long m = Math.max(0, at - now + MIN / 2) / MIN;
        return m < 1 ? tr("plan.less_than_a_minute") : span(m);
    }
}
