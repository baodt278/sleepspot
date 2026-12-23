package vn.local.sleepspot.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import vn.local.sleepspot.core.Weather
import vn.local.sleepspot.data.service

/** Where the phone is, asked only while the app is open. */
object Here {
    val PERMISSIONS = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    private const val FRESH = 3600_000L
    private const val GIVE_UP = 30_000L

    fun allowed(c: Context): Boolean = c.checkSelfPermission(PERMISSIONS[1]) == PackageManager.PERMISSION_GRANTED
    /** The switch for the whole phone. */
    fun on(c: Context): Boolean = c.service<LocationManager>().isLocationEnabled

    /** The place, rounded, or null when it could not be found in half a minute. Main thread. */
    @SuppressLint("MissingPermission")
    fun find(context: Context, got: (String?) -> Unit) {
        val c = context.applicationContext
        if (!allowed(c) || !on(c)) { got(null); return }
        val m = c.service<LocationManager>()
        val last = m.getProviders(true).mapNotNull { m.getLastKnownLocation(it) }.maxByOrNull { it.time }
        if (last != null && System.currentTimeMillis() - last.time < FRESH) { got(near(last)); return }

        val h = Handler(Looper.getMainLooper())
        var done = false
        // Every method is written out: older Androids call them although newer ones have defaults
        val l = object : LocationListener {
            fun end(x: Location?) {
                if (done) return
                done = true
                m.removeUpdates(this)
                h.removeCallbacksAndMessages(null)
                got(x?.let(::near))
            }
            override fun onLocationChanged(x: Location) = end(x)
            @Deprecated("Deprecated in Java") override fun onStatusChanged(p: String?, s: Int, b: Bundle?) {}
            override fun onProviderEnabled(p: String) {}
            override fun onProviderDisabled(p: String) {}
        }
        for (p in listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER))
            if (p in m.getProviders(true)) m.requestLocationUpdates(p, 0, 0f, l, Looper.getMainLooper())
        h.postDelayed({ l.end(null) }, GIVE_UP)
    }
    private fun near(l: Location) = Weather.near(l.latitude, l.longitude)
}
