package vn.local.sleepspot.alarm;

import android.app.*;
import android.content.Context;
import vn.local.sleepspot.data.*;

/** Schedules the one pending alarm. */
public final class Alarms {
    /** Spotify can need 30 s or more to start cold, so it is woken this long before the alarm. */
    private static final long PREPARE = 90_000;

    public static long next(Context c) { return Prefs.AT.get(c); }

    public static void set(Context c, long at) {
        Journal.note("alarm set for " + Journal.time(at));
        Prefs.AT.set(c, at);
        PendingIntent show = PendingIntent.getActivity(c, 1, Parts.main(c), 0);
        manager(c).setAlarmClock(new AlarmManager.AlarmClockInfo(at, show), ring(c));
        manager(c).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at - PREPARE, prepare(c));
    }

    public static void cancel(Context c) {
        Journal.note("alarm cancelled");
        Prefs.AT.set(c, 0L);
        manager(c).cancel(ring(c));
        manager(c).cancel(prepare(c));
    }

    /** After a reboot, or an app update: re-arm if the alarm is still ahead. */
    public static void restore(Context c) {
        long at = next(c);
        if (at > System.currentTimeMillis()) set(c, at); else if (at != 0) cancel(c);
    }

    private static AlarmManager manager(Context c) { return c.getSystemService(AlarmManager.class); }
    private static PendingIntent prepare(Context c) {
        return PendingIntent.getBroadcast(c, 6, Parts.prepare(c), 0);
    }
    private static PendingIntent ring(Context c) {
        return PendingIntent.getForegroundService(c, 2,
                Parts.alarm(c, "RING"), PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
