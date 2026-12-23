package vn.local.sleepspot.spotify

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import kotlin.concurrent.thread
import vn.local.sleepspot.core.WifiTry
import vn.local.sleepspot.data.Journal
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.service

/** The alarm needs the internet; people turn it off at night. */
object Net {
    @Volatile private var trying = false
    /** The app is on the screen and nothing of the phone is in front of it. */
    @Volatile var focused = false

    fun offline(c: Context): Boolean = c.service<ConnectivityManager>().activeNetwork == null

    /** For the journal. */
    fun kind(c: Context): String {
        val m = c.service<ConnectivityManager>()
        val n = m.getNetworkCapabilities(m.activeNetwork) ?: return "none"
        val by = when {
            n.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            n.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "mobile"
            else -> "other"
        }
        return if (n.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) by else "$by, no internet"
    }

    /** Wi-Fi will really come on while the user sleeps. */
    fun alone(c: Context): Boolean = Prefs.WIFI[c] && !asks(c)
    private fun asks(c: Context) =
        if (Prefs.of(c).contains(Prefs.WIFI_ASKS.name)) Prefs.WIFI_ASKS[c] else WifiTry.likelyAsks(Build.MANUFACTURER, Build.VERSION.SDK_INT)

    /** Shortly before and at the alarm. On a phone that wants a tap every time a question would only be in the way. */
    fun wakeAlone(c: Context) {
        if (alone(c)) wake(c) else if (Prefs.WIFI[c] && offline(c)) Journal.note("offline, but this phone asks before Wi-Fi comes on")
    }

    /**
     * Turns Wi-Fi on when there is no connection and the user allowed it, and learns whether this phone does it without
     * asking. Android lets apps do this only while targetSdkVersion is 28 or lower, which is why the manifest says 28.
     * No app may switch mobile data on.
     */
    @Suppress("DEPRECATION")
    fun wake(any: Context) {
        val c = any.applicationContext
        if (!Prefs.WIFI[c] || !offline(c) || trying) return
        // Android refuses in airplane mode, which says nothing about the phone
        if (Settings.Global.getInt(c.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0) { Journal.note("offline, airplane mode"); return }
        val w = c.service<WifiManager>()
        if (coming(w)) return
        trying = true
        val seen = Preload.front != null
        thread(name = "wifi") {              // a question on the screen may hold up the answer
            try {
                val from = SystemClock.uptimeMillis()
                val accepted = w.setWifiEnabled(true)
                val took = SystemClock.uptimeMillis() - from
                SystemClock.sleep(1000)
                val soon = coming(w)
                val covered = seen && !focused
                if (!soon) SystemClock.sleep(3000)
                val read = WifiTry.read(accepted, took, covered, soon, coming(w))
                Journal.note("offline, Wi-Fi on: $accepted in $took ms, result $read")
                if (read != WifiTry.UNCLEAR) Prefs.WIFI_ASKS[c] = read == WifiTry.ASKS
            } catch (e: SecurityException) { Journal.warn("Wi-Fi", e); Prefs.WIFI_ASKS[c] = true }
            finally { trying = false }
        }
    }
    private fun coming(w: WifiManager) = w.wifiState == WifiManager.WIFI_STATE_ENABLING || w.wifiState == WifiManager.WIFI_STATE_ENABLED

    /** The system's own small panel with the Wi-Fi and mobile data switches. */
    fun panel(c: Context) {
        try { c.startActivity(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)) }
        catch (e: ActivityNotFoundException) { c.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }
    }
}
