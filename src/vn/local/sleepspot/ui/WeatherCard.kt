package vn.local.sleepspot.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.local.sleepspot.R
import vn.local.sleepspot.core.Lang
import vn.local.sleepspot.core.Weather
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Journal
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.ui.widget.Field
import vn.local.sleepspot.ui.widget.Icon
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Motion
import vn.local.sleepspot.ui.widget.Pill
import vn.local.sleepspot.ui.widget.RingLook
import vn.local.sleepspot.ui.widget.Scenery
import vn.local.sleepspot.ui.widget.Small
import vn.local.sleepspot.ui.widget.Words
import vn.local.sleepspot.ui.widget.now
import vn.local.sleepspot.weather.Forecast
import vn.local.sleepspot.weather.Here

/** The weather on the alarm screen: the switch, where the user lives, and the piece that shows it. */
internal fun LazyListScope.weatherCard() = fold("weather", R.drawable.ic_cloud, tr("weather.title"), { if (Prefs.WEATHER.now()) place() else tr("weather.off") }) {
    val shell = LocalShell.current
    val a = shell.a
    val on = Prefs.WEATHER.now()
    val known = Prefs.PLACE.now().isNotEmpty()
    if (on) {
        val now = sky()
        Scenery(RingLook.scene("weather", now), ringColors(), Modifier.padding(top = 4.dp).fillMaxWidth(), Motion.MIDDLE, align = Alignment.Center) {
            if (now == null) Words(tr("weather.waiting"), 15, Color.White, Modifier.padding(12.dp, 18.dp), TextAlign.Center) else WeatherNow(now, Modifier.padding(12.dp, 18.dp))
        }
    }
    Toggle(R.drawable.ic_cloud, tr("weather.switch"), tr("weather.switch_note"), on) {
        if (it && !known) shell.askPlace(true)                   // stays off until there is a place
        else {
            Prefs.WEATHER[a] = it
            if (it) Forecast.refresh(a, WeatherCard.OLD) {}
        }
    }
    if (known) Small(tr("weather.change", place()), Modifier.padding(top = 14.dp).fillMaxWidth()) { shell.askPlace(false) }
    if (known && Prefs.PLACE_GPS.now()) Toggle(R.drawable.ic_here, tr("weather.page"), tr("weather.page_note"), Prefs.PLACE_PAGE.now()) { Prefs.PLACE_PAGE[a] = it }
    Tip(tr("weather.privacy"))
}
@Composable
private fun place() = if (Prefs.PLACE_GPS.now()) tr("weather.here") else Prefs.PLACE_NAME.now()

/** "27° · Cloudy" with its picture, and what the next hours bring. White, for the alarm screen. */
@Composable
internal fun WeatherNow(n: Weather.Now, modifier: Modifier = Modifier) = Row(modifier, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Icon(when (n.sky) {
        "clear" -> if (n.night) R.drawable.ic_moon else R.drawable.ic_sun
        "fog" -> R.drawable.ic_fog
        "drizzle", "rain" -> R.drawable.ic_rain
        "snow" -> R.drawable.ic_snow
        "storm" -> R.drawable.ic_storm
        else -> R.drawable.ic_cloud
    }, Color.White, 34.dp)
    Column {
        Words(tr("weather.now", n.temp, tr("sky." + n.sky)), 17, Color.White)
        val next = tr("weather.next", n.low, n.high)
        Words(if (n.advice.isEmpty()) next else next + " · " + tr("advice." + n.advice), 14, Color(0xD9FFFFFF))
    }
}

/** Asks where the user is. With turnOn, the weather is turned on once there is an answer. */
internal fun Shell.askPlace(turnOn: Boolean) = show({ WeatherCard.back = null }) {
    val t = LocalTheme.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    var note by remember { mutableStateOf<String?>(null) }       // the name of a text
    var busy by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf(emptyList<Forecast.Place>()) }
    val typed = rememberTextFieldState()

    fun pick(name: String, at: String, gps: Boolean) {
        Forecast.place(a, name, at, gps)
        if (turnOn) Prefs.WEATHER.save(a, true)
        Forecast.refresh(a, 0) {}
        close()
    }
    fun look() {
        if (!Here.on(a)) { note = "weather.gps_off"; return }
        busy = true
        note = "weather.looking"
        Here.find(a) { at ->
            busy = false
            if (open) { if (at == null) note = "weather.not_here" else pick("", at, true) }
        }
    }
    fun start() { if (Here.on(a)) look() else { WeatherCard.back = ::look; WeatherCard.page(a) } }
    // later: the answer comes just before the app is back on the screen, which would take back at once
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { a.window.decorView.post { if (Here.allowed(a)) start() else note = "weather.not_allowed" } }
    fun search() {
        val s = typed.text.trim().toString()
        if (busy || s.isEmpty()) return
        busy = true
        keyboard?.hide()
        found = emptyList()
        note = "weather.searching"
        val language = Lang.id()
        scope.launch {
            val l = withContext(Dispatchers.IO) { try { Forecast.search(s, language) } catch (x: Exception) { Journal.note("place search: " + x.javaClass.simpleName); null } }
            busy = false
            note = if (l == null) "weather.no_internet" else if (l.isEmpty()) "weather.not_found" else null
            found = l.orEmpty()
        }
    }

    Header(R.drawable.ic_place, tr("weather.where"), tr("weather.where_why"), Modifier.piece(0))
    Pill(tr("weather.use_here"), Modifier.piece(16), main = true, icon = R.drawable.ic_here) { if (!busy) { if (Here.allowed(a)) start() else ask.launch(Here.PERMISSIONS) } }
    Row(Modifier.piece(12), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Field(typed, tr("weather.type"), Modifier.weight(1f), keyboard = KeyboardOptions(imeAction = ImeAction.Search), done = ::search)
        Pill(tr("weather.search"), size = 14, padding = PaddingValues(18.dp, 14.dp), act = ::search)
    }
    note?.let { Words(tr(it), 14, if (busy) t.dim else t.bad, Modifier.piece(12)) }
    for (p in found) Line(p.name, p.where, false) { pick(p.name, p.at, false) }
    Small(tr("app.cancel"), Modifier.piece(14)) { close() }
}

internal object WeatherCard {
    const val OLD = 30 * 60_000L
    private const val MOVED = 3 * 3600_000L
    /** Once the user returns from the page with the location switch. */
    var back: (() -> Unit)? = null

    /** Whenever the app comes to the front. Someone who chose "where I am" may have travelled. */
    fun onOpen(shell: Shell) {
        val a = shell.a
        val next = back
        back = null
        if (next != null) { next(); return }
        if (!Forecast.wanted(a)) return
        val now = System.currentTimeMillis()
        if (!Prefs.PLACE_GPS[a] || !Here.allowed(a) || abs(now - Prefs.PLACE_LOOKED[a]) < MOVED) { Forecast.refresh(a, OLD) {}; return }
        Prefs.PLACE_LOOKED.save(a, now)          // first, so that the page opens once and not again on the way back
        if (!Here.on(a) && Prefs.PLACE_PAGE[a]) { back = { follow(a) }; page(a) } else follow(a)
    }
    private fun follow(c: Context) = Here.find(c) { at ->
        if (at != null && Prefs.PLACE_GPS[c] && at != Prefs.PLACE[c]) Forecast.place(c, "", at, true)
        Forecast.refresh(c, OLD) {}
    }
    /** No app may turn on the location itself, so this is as close as it gets. */
    fun page(c: Context) {
        try { c.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)) }
        catch (e: ActivityNotFoundException) { Journal.warn("location settings", e) }
    }
}
