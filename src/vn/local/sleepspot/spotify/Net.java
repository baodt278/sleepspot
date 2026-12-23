package vn.local.sleepspot.spotify;

import android.content.*;
import android.net.*;
import android.net.wifi.WifiManager;
import android.os.*;
import android.provider.Settings;
import vn.local.sleepspot.core.WifiTry;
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

    /** Wi-Fi will really come on while the user sleeps. */
    public static boolean alone(Context c) { return Prefs.WIFI.get(c) && !asks(c); }
    private static boolean asks(Context c) {
        return Prefs.of(c).contains(Prefs.WIFI_ASKS.name) ? Prefs.WIFI_ASKS.get(c) : WifiTry.likelyAsks(Build.MANUFACTURER, Build.VERSION.SDK_INT);
    }

    /** Shortly before and at the alarm. On a phone that wants a tap every time a question would only be in the way. */
    public static void wakeAlone(Context c) {
        if (alone(c)) wake(c); else if (Prefs.WIFI.get(c) && offline(c)) Journal.note("offline, but this phone asks before Wi-Fi comes on");
    }

    /**
     * Turns Wi-Fi on when there is no connection and the user allowed it, and learns whether this phone does it without
     * asking. Android lets apps do this only while targetSdkVersion is 28 or lower, which is why the manifest says 28.
     * No app may switch mobile data on.
     */
    @SuppressWarnings("deprecation")
    public static void wake(Context any) {
        Context c = any.getApplicationContext();
        if (!Prefs.WIFI.get(c) || !offline(c) || trying) return;
        // Android refuses in airplane mode, which says nothing about the phone
        if (Settings.Global.getInt(c.getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0) != 0) { Journal.note("offline, airplane mode"); return; }
        WifiManager w = c.getSystemService(WifiManager.class);
        if (coming(w)) return;
        trying = true;
        boolean seen = Preload.front != null;
        new Thread(() -> {                   // a question on the screen may hold up the answer
            try {
                long from = SystemClock.uptimeMillis();
                boolean accepted = w.setWifiEnabled(true);
                long took = SystemClock.uptimeMillis() - from;
                SystemClock.sleep(1000);
                boolean soon = coming(w), covered = seen && !focused;
                if (!soon) SystemClock.sleep(3000);
                int read = WifiTry.read(accepted, took, covered, soon, coming(w));
                Journal.note("offline, Wi-Fi on: " + accepted + " in " + took + " ms, result " + read);
                if (read != WifiTry.UNCLEAR) Prefs.WIFI_ASKS.set(c, read == WifiTry.ASKS);
            } catch (SecurityException e) { Journal.warn("Wi-Fi", e); Prefs.WIFI_ASKS.set(c, true); }
            finally { trying = false; }
        }, "wifi").start();
    }
    private static volatile boolean trying;
    /** The app is on the screen and nothing of the phone is in front of it. */
    public static volatile boolean focused;
    private static boolean coming(WifiManager w) { return w.getWifiState() == WifiManager.WIFI_STATE_ENABLING || w.getWifiState() == WifiManager.WIFI_STATE_ENABLED; }

    /** The system's own small panel with the Wi-Fi and mobile data switches. */
    public static void panel(Context c) {
        try { c.startActivity(new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)); }
        catch (ActivityNotFoundException e) { c.startActivity(new Intent(Settings.ACTION_WIRELESS_SETTINGS)); }
    }
}
