package vn.local.sleepspot.weather

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.io.IOException
import kotlin.concurrent.thread
import kotlin.math.roundToInt
import org.json.JSONException
import org.json.JSONObject
import vn.local.sleepspot.core.Weather
import vn.local.sleepspot.data.Journal
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.Web

/** The weather where the user lives, from Open-Meteo. It needs no account and gets nothing but a place, rounded to a kilometre. */
object Forecast {
    private const val AGAIN = 15_000L    // the Wi-Fi may only just have been turned on
    private var busy = false

    /** A town or district that was found. */
    class Place internal constructor(val name: String, val where: String, val at: String)

    /** Whether anything on the alarm screen needs the weather. */
    fun wanted(c: Context): Boolean = Prefs.PLACE[c].isNotEmpty() && (Prefs.WEATHER[c] || Prefs.RING_MOTION[c] == "weather")

    /** The weather at a time, from what was saved; null if it is not known. */
    fun at(c: Context, millis: Long): Weather.Now? = Weather.read(Prefs.WEATHER_DATA[c])?.at(millis)

    fun place(c: Context, name: String, at: String, gps: Boolean) {
        val e = Prefs.of(c).edit()
        Prefs.PLACE.put(e, at); Prefs.PLACE_NAME.put(e, name); Prefs.PLACE_GPS.put(e, gps)
        Prefs.WEATHER_DATA.put(e, ""); Prefs.WEATHER_AT.put(e, 0L)
        e.commit()
    }

    /** Gets a new forecast in the background if the saved one is older than this. done runs on the main thread, and only if there is something new. */
    fun refresh(context: Context, maxAge: Long, done: () -> Unit) {
        val c = context.applicationContext
        val age = System.currentTimeMillis() - Prefs.WEATHER_AT[c]
        if (busy || !wanted(c) || age in 0 until maxAge) return
        busy = true
        val place = Prefs.PLACE[c]
        thread {
            val got = tryFetch(place) ?: run { SystemClock.sleep(AGAIN); tryFetch(place) }
            Handler(Looper.getMainLooper()).post {
                busy = false
                if (place != Prefs.PLACE[c]) refresh(c, maxAge, done)      // moved meanwhile
                else if (got != null) {
                    val e = Prefs.of(c).edit()
                    Prefs.WEATHER_DATA.put(e, got.save()); Prefs.WEATHER_AT.put(e, System.currentTimeMillis())
                    e.apply()
                    done()
                }
            }
        }
    }
    private fun tryFetch(place: String): Weather? = try { fetch(place) }
        catch (e: IOException) { Journal.note("weather: ${e.javaClass.simpleName}"); null }
        catch (e: JSONException) { Journal.note("weather: ${e.javaClass.simpleName}"); null }

    private fun fetch(place: String): Weather {
        val (lat, lon) = place.split(',')
        val h = get("https://api.open-meteo.com/v1/forecast", "latitude" to lat, "longitude" to lon,
            "hourly" to "temperature_2m,weather_code,precipitation_probability,is_day", "timeformat" to "unixtime",
            "timezone" to "auto", "forecast_days" to "3").getJSONObject("hourly")
        val time = h.getJSONArray("time")
        fun numbers(name: String): IntArray { val a = h.getJSONArray(name); return IntArray(time.length()) { a.optDouble(it, 0.0).roundToInt() } }     // the chance of rain can be missing
        return Weather(time.getLong(0), numbers("temperature_2m"), numbers("weather_code"), numbers("precipitation_probability"), numbers("is_day"))
    }

    /** Places that match what was typed, best first; empty if there are none. Blocking. */
    fun search(typed: String, language: String): List<Place> = Weather.searches(typed).firstNotNullOfOrNull { s ->
        val a = get("https://geocoding-api.open-meteo.com/v1/search", "name" to s, "count" to "5", "language" to language).optJSONArray("results")
        List(a?.length() ?: 0) { a!!.getJSONObject(it) }.map { o ->
            val name = o.getString("name")
            val where = listOf("admin1", "country").map { o.optString(it) }.filter { it.isNotEmpty() && it != name }.joinToString(", ")
            Place(name, where, Weather.near(o.getDouble("latitude"), o.getDouble("longitude")))
        }.ifEmpty { null }
    }.orEmpty()

    private fun get(address: String, vararg query: Pair<String, String>): JSONObject {
        val u = Uri.parse(address).buildUpon().apply { for ((k, v) in query) appendQueryParameter(k, v) }.build()
        return JSONObject(String(Web.get(u.toString(), 500_000)))
    }
}
