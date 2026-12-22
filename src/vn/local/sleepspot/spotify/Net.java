package vn.local.sleepspot.spotify;

import android.content.*;
import android.net.*;
import android.net.wifi.WifiManager;
import android.provider.Settings;
import vn.local.sleepspot.data.*;

/** The alarm needs the internet; people turn it off at night. */
public final class Net {
    public static boolean offline(Context c) { return c.getSystemService(ConnectivityManager.class).getActiveNetwork() == null; }

    /** For the journal. */
    public static String kind(Context c) {
        ConnectivityManager m = c.getSystemService(ConnectivityManager.class);
        NetworkCapabilities n = m.getNetworkCapabilities(m.getActiveNetwork());
        return n == null ? "none" : (n.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ? "Wi-Fi" : n.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? "mobile" : "other")
                + (n.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ? "" : ", no internet");
    }

    /**
     * Turns Wi-Fi on when there is no connection and the user allowed it. Android lets apps do this only while
     * targetSdkVersion is 28 or lower, which is why the manifest says 28. No app may switch mobile data on.
     */
    @SuppressWarnings("deprecation")
    public static void wake(Context c) {
        if (!Prefs.WIFI.get(c) || !offline(c)) return;
        WifiManager w = c.getApplicationContext().getSystemService(WifiManager.class);
        if (w.isWifiEnabled()) return;
        try { Journal.note("offline, Wi-Fi on: " + w.setWifiEnabled(true)); }
        catch (SecurityException e) { Journal.warn("Wi-Fi", e); }
    }

    /** The system's own small panel with the Wi-Fi and mobile data switches. */
    public static void panel(Context c) {
        try { c.startActivity(new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)); }
        catch (ActivityNotFoundException e) { c.startActivity(new Intent(Settings.ACTION_WIRELESS_SETTINGS)); }
    }
}
