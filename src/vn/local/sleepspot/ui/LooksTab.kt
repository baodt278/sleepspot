package vn.local.sleepspot.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.min
import kotlin.math.roundToInt
import vn.local.sleepspot.R
import vn.local.sleepspot.core.SleepPlan
import vn.local.sleepspot.core.Weather
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.ui.widget.ClockFace
import vn.local.sleepspot.ui.widget.LocalSaved
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Motion
import vn.local.sleepspot.ui.widget.Moving
import vn.local.sleepspot.ui.widget.PickerSample
import vn.local.sleepspot.ui.widget.Pill
import vn.local.sleepspot.ui.widget.Press
import vn.local.sleepspot.ui.widget.RingLook
import vn.local.sleepspot.ui.widget.Scenery
import vn.local.sleepspot.ui.widget.Small
import vn.local.sleepspot.ui.widget.Theme
import vn.local.sleepspot.ui.widget.TimeInput
import vn.local.sleepspot.ui.widget.Words
import vn.local.sleepspot.ui.widget.cardScene
import vn.local.sleepspot.ui.widget.now

/** The third tab: how the app and the alarm screen look and feel. */
internal fun LazyListScope.looksTab(shell: Shell) {
    val a = shell.a
    title(tr("app.tab_look"))

    head(tr("look.app"))
    themes("dark", R.drawable.ic_moon, false)
    themes("light", R.drawable.ic_sun, true)
    fold("clock", R.drawable.ic_clock, tr("look.clock"), { ClockFace.names()[Prefs.CLOCK.now()] }) { Clocks(tr("look.clock"), 0, Prefs.CLOCK.now()) { Prefs.CLOCK[a] = it } }
    fold("pattern", R.drawable.ic_grid, tr("look.card_picture"), { tr("motion." + cardScene()) }) {
        Scenes(tr("look.card_picture"), Motion.all(false), cardScene(), LocalTheme.current.sleep) { Prefs.CARD_MOTION[a] = it }
    }
    fold("picker", R.drawable.ic_alarm, tr("look.time_picker"), { TimeInput.names()[Prefs.PICKER.now()] }) {
        val t = LocalTheme.current
        val now = Prefs.PICKER.now()
        val names = TimeInput.names()
        Options(R.drawable.ic_clock, tr("look.time_picker"), names.size, now) { i ->
            Tile(names[i], i == now, pick = { Prefs.PICKER[a] = i }) { Moving(t, i, modifier = Modifier.fillMaxWidth().height(92.dp)) { PickerSample(it, t, i) } }
        }
        Small(tr("look.try_it"), Modifier.padding(top = 14.dp).fillMaxWidth()) { shell.askTime(names[now], 6, 30) { _, _ -> } }
    }

    head(tr("look.touch"))
    fold("press", R.drawable.ic_touch, tr("look.button_effect"), { Press.names()[Prefs.PRESS.now()] }) {
        val t = LocalTheme.current
        val now = Prefs.PRESS.now()
        val names = Press.names()
        Options(R.drawable.ic_touch, tr("look.button_effect"), names.size, now) { i ->
            Tile(names[i], i == now, pick = { Prefs.PRESS[a] = i }) {
                Box(Modifier.fillMaxWidth().height(64.dp), Alignment.Center) {
                    Box(Modifier.size(104.dp, 40.dp).then(Press.demo(i)).clip(RoundedCornerShape(20.dp)).background(if (i == now) t.accent else t.card), Alignment.Center) {
                        Words("SleepSpot", 13, if (i == now) t.onAccent else t.text)
                    }
                }
            }
        }
    }
    soundCard()

    head(tr("look.alarm_screen"))
    piece("preview", 12) { Pill(tr("look.preview"), Modifier.fillMaxWidth(), main = true, icon = R.drawable.ic_play) { RingScreen.preview(a) } }
    fold("ringBack", R.drawable.ic_palette, tr("look.background"), { RingLook.names()[Prefs.RING_BACK.now()] }) {
        val t = LocalTheme.current
        val now = Prefs.RING_BACK.now()
        val names = RingLook.names()
        val scene = RingLook.scene(RingLook.motion(LocalSaved.current), sky())
        Options(R.drawable.ic_palette, tr("look.background"), names.size, now) { i ->
            Tile(names[i], i == now, pick = { Prefs.RING_BACK[a] = i }) { Scenery(scene, RingLook.colors(t, i), Modifier.fillMaxWidth().height(92.dp), number = i) }
        }
    }
    fold("ringPattern", R.drawable.ic_grid, tr("look.background_picture"), { tr("motion." + RingLook.motion(LocalSaved.current)) }) {
        Scenes(tr("look.background_picture"), Motion.all(true), RingLook.motion(LocalSaved.current), ringColors()) { id ->
            Prefs.RING_MOTION[a] = id
            if (id == "weather" && Prefs.PLACE[a].isEmpty()) shell.askPlace(false) else WeatherCard.onOpen(shell)
        }
    }
    fold("ringClock", R.drawable.ic_clock, tr("look.ring_clock"), { Prefs.RING_CLOCK.now().let { if (it < 0) tr("look.ring_clock_same") else ClockFace.names()[it] } }) { RingClock() }
    greetingCard()
    weatherCard()
}

/** The weather now, if it is known; the screen follows when a new forecast comes in. */
@Composable
internal fun sky(): Weather.Now? {
    val now = LocalShell.current.now
    val data = Prefs.WEATHER_DATA.now()
    return remember(now, data) { Weather.read(data)?.at(now) }
}
@Composable
internal fun ringColors(): List<Color> = RingLook.colors(LocalTheme.current, Prefs.RING_BACK.now())

private fun LazyListScope.themes(key: String, @DrawableRes icon: Int, light: Boolean) {
    val l = Theme.ALL.filter { it.light == light }
    val title = tr(if (light) "look.light_themes" else "look.dark_themes")
    fold(key, icon, title, { LocalTheme.current.let { if (it.light == light) it.name else tr("look.theme_count", l.size) } }) {
        val shell = LocalShell.current
        val now = LocalTheme.current
        val scene = cardScene()
        Options(icon, title, l.size, l.indexOf(now)) { i ->
            val t = l[i]
            Tile(t.name, t === now, bg = t.bg, fg = t.text, pick = { Prefs.THEME[shell.a] = t.id }) {
                Scenery(scene, t.sleep, Modifier.fillMaxWidth().height(72.dp), Motion.LEFT, i, Alignment.CenterStart) { Words("06:30", 24, Color.White, Modifier.padding(start = 14.dp)) }
            }
        }
    }
}

@Composable
private fun RingClock() {
    val a = LocalShell.current.a
    val face = Prefs.RING_CLOCK.now()
    val style = if (face < 0) Prefs.CLOCK.now() else face
    val size = Prefs.RING_SIZE.now()
    val full = ClockFace.height(style) / 100 * min(1f, 1.2f * 100 / ClockFace.height(style))        // everything fits at 150 %
    Scenery(RingLook.scene(RingLook.motion(LocalSaved.current), sky()), ringColors(), Modifier.padding(top = 4.dp).fillMaxWidth().height(196.dp), align = Alignment.Center) {
        ClockFace.Show(style, 0, Color.White, Color.White.copy(.7f), Color.White, Color(0x33000000), Modifier.fillMaxWidth().height((full * size).dp))
    }
    Ruler(tr("look.ring_clock"), 80, 150, 5, (size / 5f).roundToInt() * 5, { tr("look.size", it) }) { Prefs.RING_SIZE[a] = it }
    Clocks(tr("look.ring_clock"), -1, face) { Prefs.RING_CLOCK[a] = it }
}

/** Clock styles; from = -1 adds a first choice that follows the app's clock. */
@Composable
private fun Clocks(title: String, from: Int, chosen: Int, pick: (Int) -> Unit) {
    val t = LocalTheme.current
    val faces = ClockFace.names()
    val time = remember { SleepPlan.next(10, 9, System.currentTimeMillis()) }
    Options(R.drawable.ic_clock, title, faces.size - from, chosen - from) { n ->
        val i = n + from
        Tile(if (i < 0) tr("look.ring_clock_same_tile") else faces[i], i == chosen, pick = { pick(i) }) {
            ClockFace.Show(if (i < 0) Prefs.CLOCK.now() else i, time, t.text, t.dim, t.accent, t.card, Modifier.fillMaxWidth().height(104.dp), sample = true)
        }
    }
}

@Composable
private fun Scenes(title: String, ids: List<String>, chosen: String, colors: List<Color>, pick: (String) -> Unit) {
    val sky = sky()
    Options(R.drawable.ic_grid, title, ids.size, ids.indexOf(chosen)) { i ->
        Tile(tr("motion." + ids[i]), ids[i] == chosen, pick = { pick(ids[i]) }) { Scenery(RingLook.scene(ids[i], sky), colors, Modifier.fillMaxWidth().height(92.dp), number = i) }
    }
}
