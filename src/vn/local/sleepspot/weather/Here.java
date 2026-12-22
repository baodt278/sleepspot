package vn.local.sleepspot.weather;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
import java.util.function.Consumer;
import vn.local.sleepspot.core.Weather;

/** Where the phone is, asked only while the app is open. */
public final class Here {
    public static final String[] PERMISSIONS = {Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};
    private static final long FRESH = 3600_000L, GIVE_UP = 30_000;

    private Here() {}

    public static boolean allowed(Context c) { return c.checkSelfPermission(PERMISSIONS[1]) == PackageManager.PERMISSION_GRANTED; }
    /** The switch for the whole phone. */
    public static boolean on(Context c) { return c.getSystemService(LocationManager.class).isLocationEnabled(); }

    /** The place, rounded, or null when it could not be found in half a minute. Main thread. */
    @SuppressLint("MissingPermission")
    public static void find(Context context, Consumer<String> got) {
        Context c = context.getApplicationContext();
        if (!allowed(c) || !on(c)) { got.accept(null); return; }
        LocationManager m = c.getSystemService(LocationManager.class);
        Location last = null;
        for (String p : m.getProviders(true)) {
            Location l = m.getLastKnownLocation(p);
            if (l != null && (last == null || l.getTime() > last.getTime())) last = l;
        }
        if (last != null && System.currentTimeMillis() - last.getTime() < FRESH) { got.accept(near(last)); return; }

        Handler h = new Handler(Looper.getMainLooper());
        boolean[] done = {false};
        LocationListener[] l = new LocationListener[1];
        Consumer<Location> end = x -> {
            if (done[0]) return;
            done[0] = true;
            m.removeUpdates(l[0]);
            h.removeCallbacksAndMessages(null);
            got.accept(x == null ? null : near(x));
        };
        l[0] = new LocationListener() {
            @Override public void onLocationChanged(Location x) { end.accept(x); }
            @Override public void onStatusChanged(String p, int s, Bundle b) {}
            @Override public void onProviderEnabled(String p) {}
            @Override public void onProviderDisabled(String p) {}
        };
        for (String p : new String[]{LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER})
            if (m.getProviders(true).contains(p)) m.requestLocationUpdates(p, 0, 0, l[0], Looper.getMainLooper());
        h.postDelayed(() -> end.accept(null), GIVE_UP);
    }
    private static String near(Location l) { return Weather.near(l.getLatitude(), l.getLongitude()); }
}
