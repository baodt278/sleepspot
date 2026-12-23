package vn.local.sleepspot.data

import android.content.Context
import android.content.SharedPreferences
import vn.local.sleepspot.core.Defaults

/**
 * Every saved setting in one place; what each one is at first stands in assets/defaults/settings.properties. The names
 * in quotes are on people's phones already: changing one loses that setting on the next update.
 */
object Prefs {
    // The alarm
    val AT = long("at")                       // the pending alarm, 0 = none
    val MISSED = long("missed")               // the last one never rang, 0 = it did, or the user knows
    val SNOOZE = int("snooze")                // minutes, 0 = no snooze button
    val FALLBACK = int("fallback")            // seconds without music before the phone's own alarm sound
    val BACKUP_OWN = flag("backupOwn")        // a song of the user's instead of that sound, see alarm/Backup
    val BACKUP_NAME = text("backupName")      // its name, "" = none picked yet
    val STOP = int("stop")                    // see core/StopWay
    val RAISE = flag("raise")                 // set the volume while ringing
    val VOLUME = int("vol")                   // percent, used when RAISE is on
    val WIFI = flag("wifi")                   // turn Wi-Fi on before the alarm
    val WIFI_ASKS = flag("wifiAsks")          // this phone wants a tap each time, see spotify/Net
    val PRELOAD = flag("preload")             // load the playlist when the alarm is set

    // Sleep
    val FALL_ASLEEP = int("fall")             // minutes
    val WAKE_HOUR = int("wh")
    val WAKE_MINUTE = int("wm")

    // Look and touch
    val LANGUAGE = text("lang")
    val THEME = text("theme")
    val CLOCK = int("clock")
    val PATTERN = int("pattern")              // up to version 2.6; only read when CARD_MOTION is empty
    val CARD_MOTION = text("cardMotion")      // the moving picture on the cards, see ui/widget/Motion
    val PICKER = int("picker")                // how a time is entered
    val PRESS = int("press")
    val CLICKS = flag("clicks")
    val SOUND = text("sound")

    // The alarm screen. "ringMoon" was a switch up to 2.5: do not use that name again.
    val RING_BACK = int("ringBack")
    val RING_PATTERN = int("ringPattern")     // as PATTERN
    val RING_MOTION = text("ringMotion")      // the moving picture behind the alarm screen
    val RING_CLOCK = int("ringClock")         // -1 = same as CLOCK
    val RING_SIZE = int("ringSize")           // percent
    val RING_HELLO = text("ringHello")        // see core/Greeting; "" = the user's own words below
    val RING_TEXT = text("ringText")
    val RING_NOTE = text("ringNote")
    val HELLO_LAST = text("helloLast")        // so the next random one differs
    val RING_SONG = flag("ringSong")

    // The weather
    val WEATHER = flag("weather")             // show it on the alarm screen
    val PLACE = text("place")                 // "21.03,105.80", about a kilometre exact; "" = never asked
    val PLACE_NAME = text("placeName")
    val PLACE_GPS = flag("placeGps")          // follows the phone
    val PLACE_LOOKED = long("placeLooked")    // when the phone's place was last looked for on its own
    val PLACE_PAGE = flag("placePage")        // open the page with the location switch when it is off
    val WEATHER_DATA = text("weatherData")    // see core/Weather.save
    val WEATHER_AT = long("weatherAt")        // when that was fetched

    // Updates
    val AUTO_UPDATE = flag("autoUpdate")
    val UPDATE_AT = long("updAt")             // last time GitHub answered
    val UPDATE_NAME = text("updName")
    val UPDATE_NOTES = text("updNotes")

    // Bookkeeping
    val WELCOME = flag("welcome")             // the first-run questions are not finished
    val LOAD_AT = long("loadAt")              // the alarm a playlist was loaded for
    val LOAD_URI = text("loadUri")
    val LOAD_STATE = int("loadState")
    val QUIET_FROM = int("quietFrom")         // volume to give back, -1 = nothing to give back
    val OLD_LINKS = text("src")               // links typed into version 1

    /** Whether a card that folds away was left open. */
    fun open(card: String, normal: Boolean): Key<Boolean> = flag("open_$card") { normal }
    /** The fixed switch a built-in playlist had in version 1. */
    fun oldSwitch(playlist: String, normal: Boolean): Key<Boolean> = flag("p_$playlist") { normal }

    fun of(c: Context): SharedPreferences = c.getSharedPreferences("s", 0)

    /** One setting: `Prefs.VOLUME[context]` reads it, `Prefs.VOLUME[context] = 50` saves it. */
    class Key<T : Any> internal constructor(val name: String, first: () -> T,
                                            private val read: SharedPreferences.(String, T) -> T,
                                            private val write: SharedPreferences.Editor.(String, T) -> SharedPreferences.Editor) {
        /** What it is until the user changes it. */
        val normal: T by lazy(LazyThreadSafetyMode.PUBLICATION, first)

        operator fun get(p: SharedPreferences): T = p.read(name, normal)
        fun put(e: SharedPreferences.Editor, v: T): SharedPreferences.Editor = e.write(name, v)

        operator fun get(c: Context): T = get(of(c))
        operator fun set(c: Context, v: T) = put(of(c).edit(), v).apply()
        /** On the disk before this returns, for what must survive the app being killed the next moment. */
        fun save(c: Context, v: T) { put(of(c).edit(), v).commit() }
        fun clear(c: Context) { of(c).edit().remove(name).commit() }
    }

    private fun flag(name: String, first: () -> Boolean = { Defaults.setting(name).toBooleanStrict() }) =
        Key(name, first, SharedPreferences::getBoolean, SharedPreferences.Editor::putBoolean)
    private fun int(name: String) = Key(name, { Defaults.setting(name).toInt() }, SharedPreferences::getInt, SharedPreferences.Editor::putInt)
    private fun long(name: String) = Key(name, { Defaults.setting(name).toLong() }, SharedPreferences::getLong, SharedPreferences.Editor::putLong)
    private fun text(name: String) = Key(name, { Defaults.setting(name) }, { n, d -> getString(n, d) ?: d }, SharedPreferences.Editor::putString)
}
