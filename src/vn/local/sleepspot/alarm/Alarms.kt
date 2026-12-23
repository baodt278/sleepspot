package vn.local.sleepspot.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import vn.local.sleepspot.data.Journal
import vn.local.sleepspot.data.Parts
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.Ringing
import vn.local.sleepspot.data.service

/** Schedules the one pending alarm. */
object Alarms {
    /** Spotify can need 30 s or more to start cold, so it is woken this long before the alarm. */
    private const val PREPARE = 90_000L
    private const val LATE = 30_000L     // a sleeping phone may need some seconds

    fun next(c: Context): Long = Prefs.AT[c]

    fun set(c: Context, at: Long) {
        Journal.note("alarm set for ${Journal.time(at)}")
        Prefs.AT[c] = at
        val show = PendingIntent.getActivity(c, 1, Parts.main(c), 0)
        val m = c.service<AlarmManager>()
        m.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), ring(c))
        m.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at - PREPARE, prepare(c))
    }

    fun cancel(c: Context) {
        Journal.note("alarm cancelled")
        Prefs.AT[c] = 0L
        val m = c.service<AlarmManager>()
        m.cancel(ring(c))
        m.cancel(prepare(c))
    }

    /** After a reboot, or an app update: re-arm if the alarm is still ahead. */
    fun restore(c: Context) {
        val at = next(c)
        if (at > System.currentTimeMillis()) set(c, at) else if (at != 0L) cancel(c)
    }

    /** The app was opened. An alarm still waiting after its time was thrown away by the phone, together with the app. */
    fun look(c: Context) {
        val at = next(c)
        if (at == 0L || Ringing.on || System.currentTimeMillis() - at < LATE) return
        Journal.note("alarm never rang: ${Journal.time(at)}")
        cancel(c)
        Prefs.MISSED[c] = at
    }

    // The numbers and intents must stay as they are, or an alarm set before an update cannot be cancelled after it
    private fun prepare(c: Context) = PendingIntent.getBroadcast(c, 6, Parts.prepare(c), 0)
    private fun ring(c: Context) = PendingIntent.getForegroundService(c, 2, Parts.alarm(c, "RING"), PendingIntent.FLAG_UPDATE_CURRENT)
}
