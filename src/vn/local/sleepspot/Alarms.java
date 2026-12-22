package vn.local.sleepspot;

import android.app.*;
import android.content.*;
import java.util.*;

/** Settings plus scheduling of the single pending alarm. */
final class Alarms {
    /** Spotify can need 30 s or more to start cold, so it is woken this long before the alarm. */
    private static final long PREPARE = 90_000;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("s", 0); }
    /** Snooze length in minutes, 0 = no snooze button. */
    static int snooze(Context c) { return prefs(c).getInt("snooze", 10); }
    /** Seconds without music before the phone's own alarm sound takes over. */
    static int fallback(Context c) { return prefs(c).getInt("fallback", 30); }
    static long next(Context c) { return prefs(c).getLong("at", 0); }

    static void set(Context c, long at) {
        prefs(c).edit().putLong("at", at).apply();
        PendingIntent show = PendingIntent.getActivity(c, 1, new Intent(c, MainActivity.class), 0);
        manager(c).setAlarmClock(new AlarmManager.AlarmClockInfo(at, show), ring(c));
        manager(c).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at - PREPARE, prepare(c));
    }

    static void cancel(Context c) {
        prefs(c).edit().remove("at").apply();
        manager(c).cancel(ring(c));
        manager(c).cancel(prepare(c));
    }

    /** After a reboot, or an app update: re-arm if the alarm is still ahead. */
    static void restore(Context c) {
        long at = next(c);
        if (at > System.currentTimeMillis()) set(c, at); else if (at != 0) cancel(c);
    }

    /** Next moment the clock shows h:m. */
    static long at(int h, int m) {
        Calendar k = Calendar.getInstance();
        k.set(Calendar.HOUR_OF_DAY, h); k.set(Calendar.MINUTE, m);
        k.set(Calendar.SECOND, 0); k.set(Calendar.MILLISECOND, 0);
        if (k.getTimeInMillis() <= System.currentTimeMillis()) k.add(Calendar.DATE, 1);
        return k.getTimeInMillis();
    }

    private static AlarmManager manager(Context c) { return c.getSystemService(AlarmManager.class); }
    private static PendingIntent prepare(Context c) {
        return PendingIntent.getBroadcast(c, 6, new Intent(c, PrepareReceiver.class), 0);
    }
    private static PendingIntent ring(Context c) {
        return PendingIntent.getForegroundService(c, 2,
                new Intent(c, AlarmService.class).setAction("RING"), PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
