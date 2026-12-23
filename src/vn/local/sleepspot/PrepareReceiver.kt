package vn.local.sleepspot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.spotify.Net
import vn.local.sleepspot.spotify.Spotify
import vn.local.sleepspot.weather.Forecast

/** Shortly before the alarm: gets the internet and Spotify ready. */
class PrepareReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val at = Prefs.AT[c]                 // also used while the app is just open, often without any alarm
        if (at != 0L && at - System.currentTimeMillis() < 120_000) Net.wakeAlone(c)
        Spotify.wake(c)
        Forecast.refresh(c, 30 * 60_000L) {}
    }
}
