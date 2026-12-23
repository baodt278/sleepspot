package vn.local.sleepspot.data;

import android.content.*;
import vn.local.sleepspot.core.*;

/**
 * Every saved setting, with its default, in one place. The names in quotes are on people's phones already: changing one
 * loses that setting on the next update.
 */
public final class Prefs {
    // The alarm
    public static final Key<Long> AT = number("at", 0L);                      // the pending alarm, 0 = none
    public static final Key<Long> MISSED = number("missed", 0L);              // the last one never rang, 0 = it did, or the user knows
    public static final Key<Integer> SNOOZE = number("snooze", 10);           // minutes, 0 = no snooze button
    public static final Key<Integer> FALLBACK = number("fallback", 30);       // seconds without music before the phone's own alarm sound
    public static final Key<Boolean> BACKUP_OWN = flag("backupOwn", false);   // a song of the user's instead of that sound, see alarm/Backup
    public static final Key<String> BACKUP_NAME = text("backupName", "");     // its name, "" = none picked yet
    public static final Key<Integer> STOP = number("stop", StopWay.TAP);
    public static final Key<Boolean> RAISE = flag("raise", true);             // set the volume while ringing
    public static final Key<Integer> VOLUME = number("vol", 70);              // percent, used when RAISE is on
    public static final Key<Boolean> WIFI = flag("wifi", false);              // turn Wi-Fi on before the alarm
    public static final Key<Boolean> WIFI_ASKS = flag("wifiAsks", false);     // this phone wants a tap each time, see spotify/Net
    public static final Key<Boolean> PRELOAD = flag("preload", true);         // load the playlist when the alarm is set

    // Sleep
    public static final Key<Integer> FALL_ASLEEP = number("fall", 14);        // minutes
    public static final Key<Integer> WAKE_HOUR = number("wh", 7);
    public static final Key<Integer> WAKE_MINUTE = number("wm", 0);

    // Look and touch
    public static final Key<String> LANGUAGE = text("lang", "vi");
    public static final Key<String> THEME = text("theme", "night");
    public static final Key<Integer> CLOCK = number("clock", 0);
    public static final Key<Integer> PATTERN = number("pattern", 1);          // up to version 2.6; only read when CARD_MOTION is empty
    public static final Key<String> CARD_MOTION = text("cardMotion", "");     // the moving picture on the cards, see ui/widget/Motion
    public static final Key<Integer> PICKER = number("picker", 0);            // how a time is entered
    public static final Key<Integer> PRESS = number("press", 0);
    public static final Key<Boolean> CLICKS = flag("clicks", true);
    public static final Key<String> SOUND = text("sound", "gear");

    // The alarm screen. "ringMoon" was a switch up to 2.5: do not use that name again.
    public static final Key<Integer> RING_BACK = number("ringBack", 0);
    public static final Key<Integer> RING_PATTERN = number("ringPattern", 0); // as PATTERN
    public static final Key<String> RING_MOTION = text("ringMotion", "");     // the moving picture behind the alarm screen
    public static final Key<Integer> RING_CLOCK = number("ringClock", -1);    // -1 = same as CLOCK
    public static final Key<Integer> RING_SIZE = number("ringSize", 125);     // percent
    public static final Key<String> RING_HELLO = text("ringHello", "");       // see core/Greeting; "" = the user's own words below
    public static final Key<String> RING_TEXT = text("ringText", "");
    public static final Key<String> RING_NOTE = text("ringNote", "");
    public static final Key<String> HELLO_LAST = text("helloLast", "");       // so the next random one differs
    public static final Key<Boolean> RING_SONG = flag("ringSong", true);

    // The weather
    public static final Key<Boolean> WEATHER = flag("weather", false);        // show it on the alarm screen
    public static final Key<String> PLACE = text("place", "");                // "21.03,105.80", about a kilometre exact; "" = never asked
    public static final Key<String> PLACE_NAME = text("placeName", "");
    public static final Key<Boolean> PLACE_GPS = flag("placeGps", false);     // follows the phone
    public static final Key<Long> PLACE_LOOKED = number("placeLooked", 0L);   // when the phone's place was last looked for on its own
    public static final Key<Boolean> PLACE_PAGE = flag("placePage", false);   // open the page with the location switch when it is off
    public static final Key<String> WEATHER_DATA = text("weatherData", "");   // see core/Weather.save
    public static final Key<Long> WEATHER_AT = number("weatherAt", 0L);       // when that was fetched

    // Updates
    public static final Key<Boolean> AUTO_UPDATE = flag("autoUpdate", true);
    public static final Key<Long> UPDATE_AT = number("updAt", 0L);            // last time GitHub answered
    public static final Key<String> UPDATE_NAME = text("updName", "");
    public static final Key<String> UPDATE_NOTES = text("updNotes", "");

    // Bookkeeping
    public static final Key<Boolean> WELCOME = flag("welcome", false);        // the first-run questions are not finished
    public static final Key<Long> LOAD_AT = number("loadAt", 0L);             // the alarm a playlist was loaded for
    public static final Key<String> LOAD_URI = text("loadUri", "");
    public static final Key<Integer> LOAD_STATE = number("loadState", 0);
    public static final Key<Integer> QUIET_FROM = number("quietFrom", -1);    // volume to give back, -1 = nothing to give back
    public static final Key<String> OLD_LINKS = text("src", "");              // links typed into version 1

    /** Whether a card that folds away was left open. */
    public static Key<Boolean> open(String card, boolean normal) { return flag("open_" + card, normal); }
    /** The fixed switch a built-in playlist had in version 1. */
    public static Key<Boolean> oldSwitch(String playlist, boolean normal) { return flag("p_" + playlist, normal); }

    private Prefs() {}
    public static SharedPreferences of(Context c) { return c.getSharedPreferences("s", 0); }

    /** One setting. */
    public abstract static class Key<T> {
        public final String name;
        public final T normal;
        Key(String name, T normal) { this.name = name; this.normal = normal; }

        public abstract T get(SharedPreferences p);
        public abstract SharedPreferences.Editor put(SharedPreferences.Editor e, T v);

        public final T get(Context c) { return get(of(c)); }
        public final void set(Context c, T v) { put(of(c).edit(), v).apply(); }
        /** On the disk before this returns, for what must survive the app being killed the next moment. */
        public final void save(Context c, T v) { put(of(c).edit(), v).commit(); }
        public final void clear(Context c) { of(c).edit().remove(name).commit(); }
    }

    private static Key<Boolean> flag(String name, boolean normal) {
        return new Key<Boolean>(name, normal) {
            @Override public Boolean get(SharedPreferences p) { return p.getBoolean(name, normal); }
            @Override public SharedPreferences.Editor put(SharedPreferences.Editor e, Boolean v) { return e.putBoolean(name, v); }
        };
    }
    private static Key<Integer> number(String name, int normal) {
        return new Key<Integer>(name, normal) {
            @Override public Integer get(SharedPreferences p) { return p.getInt(name, normal); }
            @Override public SharedPreferences.Editor put(SharedPreferences.Editor e, Integer v) { return e.putInt(name, v); }
        };
    }
    private static Key<Long> number(String name, long normal) {
        return new Key<Long>(name, normal) {
            @Override public Long get(SharedPreferences p) { return p.getLong(name, normal); }
            @Override public SharedPreferences.Editor put(SharedPreferences.Editor e, Long v) { return e.putLong(name, v); }
        };
    }
    private static Key<String> text(String name, String normal) {
        return new Key<String>(name, normal) {
            @Override public String get(SharedPreferences p) { return p.getString(name, normal); }
            @Override public SharedPreferences.Editor put(SharedPreferences.Editor e, String v) { return e.putString(name, v); }
        };
    }
}
