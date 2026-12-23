package vn.local.sleepspot;

import android.content.*;
import vn.local.sleepspot.data.Prefs;
import vn.local.sleepspot.spotify.*;
import vn.local.sleepspot.weather.Forecast;

/** Shortly before the alarm: gets the internet and Spotify ready. */
public class PrepareReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        long at = Prefs.AT.get(c);           // also used while the app is just open, often without any alarm
        if (at != 0 && at - System.currentTimeMillis() < 120_000) Net.wakeAlone(c);
        Spotify.wake(c);
        Forecast.refresh(c, 30 * 60_000L, () -> {});
    }
}
