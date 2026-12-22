package vn.local.sleepspot.weather;

import android.content.Context;
import android.net.Uri;
import android.os.*;
import android.util.Log;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;
import vn.local.sleepspot.core.Weather;
import vn.local.sleepspot.data.*;

/** The weather where the user lives, from Open-Meteo. It needs no account and gets nothing but a place, rounded to a kilometre. */
public final class Forecast {
    private static final long AGAIN = 15_000;       // the Wi-Fi may only just have been turned on
    private static boolean busy;

    private Forecast() {}

    /** A town or district that was found. */
    public static final class Place {
        public final String name, where, at;
        Place(String name, String where, String at) { this.name = name; this.where = where; this.at = at; }
    }

    /** Whether anything on the alarm screen needs the weather. */
    public static boolean wanted(Context c) { return !Prefs.PLACE.get(c).isEmpty() && (Prefs.WEATHER.get(c) || Prefs.RING_MOTION.get(c).equals("weather")); }

    /** The weather at a time, from what was saved; null if it is not known. */
    public static Weather.Now at(Context c, long millis) {
        Weather w = Weather.read(Prefs.WEATHER_DATA.get(c));
        return w == null ? null : w.at(millis);
    }

    public static void place(Context c, String name, String at, boolean gps) {
        Prefs.WEATHER_AT.put(Prefs.WEATHER_DATA.put(Prefs.PLACE_GPS.put(Prefs.PLACE_NAME.put(Prefs.PLACE.put(Prefs.of(c).edit(), at), name), gps), ""), 0L).commit();
    }

    /** Gets a new forecast in the background if the saved one is older than this. done runs on the main thread, and only if there is something new. */
    public static void refresh(Context context, long maxAge, Runnable done) {
        Context c = context.getApplicationContext();
        long age = System.currentTimeMillis() - Prefs.WEATHER_AT.get(c);
        if (busy || !wanted(c) || age >= 0 && age < maxAge) return;
        busy = true;
        String place = Prefs.PLACE.get(c);
        new Thread(() -> {
            Weather w = null;
            for (int i = 0; i < 2 && w == null; i++) {
                if (i > 0) SystemClock.sleep(AGAIN);
                try { w = fetch(place); } catch (IOException | JSONException e) { Log.w(Parts.TAG, "weather: " + e.getClass().getSimpleName()); }
            }
            Weather got = w;
            new Handler(Looper.getMainLooper()).post(() -> {
                busy = false;
                if (!place.equals(Prefs.PLACE.get(c))) { refresh(c, maxAge, done); return; }       // moved meanwhile
                if (got == null) return;
                Prefs.WEATHER_AT.put(Prefs.WEATHER_DATA.put(Prefs.of(c).edit(), got.save()), System.currentTimeMillis()).apply();
                done.run();
            });
        }).start();
    }

    private static Weather fetch(String place) throws IOException, JSONException {
        String[] at = place.split(",");
        JSONObject h = get(Uri.parse("https://api.open-meteo.com/v1/forecast").buildUpon().appendQueryParameter("latitude", at[0]).appendQueryParameter("longitude", at[1])
                .appendQueryParameter("hourly", "temperature_2m,weather_code,precipitation_probability,is_day").appendQueryParameter("timeformat", "unixtime")
                .appendQueryParameter("timezone", "auto").appendQueryParameter("forecast_days", "3").build()).getJSONObject("hourly");
        return new Weather(h.getJSONArray("time").getLong(0), numbers(h, "temperature_2m"), numbers(h, "weather_code"), numbers(h, "precipitation_probability"), numbers(h, "is_day"));
    }
    private static int[] numbers(JSONObject h, String name) throws JSONException {
        JSONArray a = h.getJSONArray(name);
        int[] out = new int[h.getJSONArray("time").length()];
        for (int i = 0; i < out.length; i++) out[i] = (int) Math.round(a.optDouble(i, 0));       // the chance of rain can be missing
        return out;
    }

    /** Places that match what was typed, best first; empty if there are none. Blocking. */
    public static List<Place> search(String typed, String language) throws IOException, JSONException {
        List<Place> out = new ArrayList<>();
        for (String s : Weather.searches(typed)) {
            JSONArray a = get(Uri.parse("https://geocoding-api.open-meteo.com/v1/search").buildUpon().appendQueryParameter("name", s)
                    .appendQueryParameter("count", "5").appendQueryParameter("language", language).build()).optJSONArray("results");
            for (int i = 0; a != null && i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                StringJoiner where = new StringJoiner(", ");
                for (String k : new String[]{"admin1", "country"}) if (!o.optString(k).isEmpty() && !o.optString(k).equals(o.getString("name"))) where.add(o.getString(k));
                out.add(new Place(o.getString("name"), where.toString(), Weather.near(o.getDouble("latitude"), o.getDouble("longitude"))));
            }
            if (!out.isEmpty()) break;
        }
        return out;
    }

    private static JSONObject get(Uri u) throws IOException, JSONException {
        HttpURLConnection h = (HttpURLConnection) new URL(u.toString()).openConnection();
        h.setConnectTimeout(10_000); h.setReadTimeout(10_000);
        h.setRequestProperty("User-Agent", "SleepSpot");
        try {
            if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            try (InputStream in = h.getInputStream()) { for (int n; (n = in.read(b)) > 0; ) { o.write(b, 0, n); if (o.size() > 500_000) throw new IOException("too large"); } }
            return new JSONObject(new String(o.toByteArray(), StandardCharsets.UTF_8));
        } finally { h.disconnect(); }
    }
}
