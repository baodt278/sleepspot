package vn.local.sleepspot;

import android.content.*;
import android.net.ConnectivityManager;
import android.net.wifi.WifiManager;
import android.provider.Settings;
import android.util.Log;

/** The alarm needs the internet; people turn it off at night. */
final class Net {
    static boolean offline(Context c) { return c.getSystemService(ConnectivityManager.class).getActiveNetwork() == null; }
    static boolean auto(Context c) { return Alarms.prefs(c).getBoolean("wifi", false); }

    /**
     * Turns Wi-Fi on when there is no connection and the user allowed it. Android lets apps do this only while
     * targetSdkVersion is 28 or lower, which is why the manifest says 28. No app may switch mobile data on.
     */
    @SuppressWarnings("deprecation")
    static void wake(Context c) {
        if (!auto(c) || !offline(c)) return;
        WifiManager w = c.getApplicationContext().getSystemService(WifiManager.class);
        if (w.isWifiEnabled()) return;
        try { Log.i(AlarmService.TAG, "offline, Wi-Fi on: " + w.setWifiEnabled(true)); }
        catch (SecurityException e) { Log.w(AlarmService.TAG, "Wi-Fi", e); }
    }

    /** The system's own small panel with the Wi-Fi and mobile data switches. */
    static void panel(Context c) {
        try { c.startActivity(new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)); }
        catch (ActivityNotFoundException e) { c.startActivity(new Intent(Settings.ACTION_WIRELESS_SETTINGS)); }
    }
}
