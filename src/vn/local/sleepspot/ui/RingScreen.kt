package vn.local.sleepspot.ui

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import vn.local.sleepspot.R
import vn.local.sleepspot.core.Weather
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Languages
import vn.local.sleepspot.data.Parts
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.Ringing
import vn.local.sleepspot.data.service
import vn.local.sleepspot.spotify.Spotify
import vn.local.sleepspot.ui.widget.Beating
import vn.local.sleepspot.ui.widget.ClockFace
import vn.local.sleepspot.ui.widget.Cover
import vn.local.sleepspot.ui.widget.GLASS
import vn.local.sleepspot.ui.widget.LocalSaved
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Motion
import vn.local.sleepspot.ui.widget.Moving
import vn.local.sleepspot.ui.widget.Pill
import vn.local.sleepspot.ui.widget.RingLook
import vn.local.sleepspot.ui.widget.Saved
import vn.local.sleepspot.ui.widget.StopView
import vn.local.sleepspot.ui.widget.Theme
import vn.local.sleepspot.ui.widget.Words
import vn.local.sleepspot.ui.widget.now

/** What is on the screen while the alarm rings. */
open class RingScreen : ComponentActivity(), Ringing.Screen {
    private var saved: Saved? = null
    private var preview = false
    private var status by mutableStateOf("")
    private var now by mutableLongStateOf(System.currentTimeMillis())

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        preview = intent.getBooleanExtra("preview", false) && !Ringing.on
        if (!preview && !Ringing.on) { finishAndRemoveTask(); return }
        if (!preview) Ringing.screen = this
        Languages.use(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // With no PIN set, clear the swipe lock so Spotify can really come to the front and start.
        val k = service<KeyguardManager>()
        if (!preview && !k.isKeyguardSecure) k.requestDismissKeyguard(this, null)

        val s = Saved(this).also { saved = it }
        val theme = Theme.of(this)
        val colors = RingLook.colors(theme, s[Prefs.RING_BACK])
        Theme.dress(this, colors[1], colors.first(), colors.last(), false)
        val words = RingLook.greeting(s, if (preview) randomGreeting() else Ringing.greeting)
        refresh()
        setContent {
            CompositionLocalProvider(LocalTheme provides theme, LocalSaved provides s) {
                val view = LocalView.current
                DisposableEffect(view) { TestHands.roots += view; onDispose { TestHands.roots -= view } }
                BackHandler { if (preview) finishAndRemoveTask() }           // a real alarm needs snooze or stop
                Beating { Page(colors, words) }
            }
        }
    }

    @Composable
    private fun Page(colors: List<Color>, words: RingLook.Words) {
        val data = Prefs.WEATHER_DATA.now()
        val weather = remember(now, data) { Weather.read(data)?.at(now) }
        val scene = RingLook.scene(RingLook.motion(LocalSaved.current), weather)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(colors))) {
            Moving(scene, modifier = Modifier.matchParentSize()) { Motion(it, scene, 0f) }
            Column(Modifier.fillMaxSize().padding(28.dp, 60.dp, 28.dp, 48.dp)) {
                // The buttons always keep their place; the clock shrinks when the rest needs room.
                Column(Modifier.weight(1f).fillMaxWidth().padding(bottom = 20.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                    val style = Prefs.RING_CLOCK.now().let { if (it < 0) Prefs.CLOCK.now() else it }
                    ClockFace.Show(style, 0, Color.White, Color.White.copy(.7f), Color.White, Color(0x33000000),
                        Modifier.padding(vertical = 14.dp).weight(1f, fill = false).fillMaxWidth().height((ClockFace.height(style) * Prefs.RING_SIZE.now() / 100f).dp))
                    Words(words.hello, 20, Color.White, align = TextAlign.Center, lines = 3)
                    if (words.note.isNotEmpty()) Words(words.note, 15, Color(0xD9FFFFFF), Modifier.padding(top = 6.dp), TextAlign.Center, 3)
                    if (weather != null && Prefs.WEATHER.now()) WeatherNow(weather, Modifier.padding(top = 18.dp))
                }
                if (Prefs.RING_SONG.now()) Song(status)
                val snooze = Prefs.SNOOZE.now()
                if (snooze > 0) Pill(tr("ring.snooze_notice", snooze), Modifier.padding(top = 20.dp).fillMaxWidth(), icon = R.drawable.ic_alarm, bg = GLASS, fg = Color.White) { send("SNOOZE") }
                StopView.Show(Prefs.STOP.now(), Modifier.padding(top = 12.dp)) { send("STOP") }
            }
        }
    }

    /** "title\nartist", or a single line of news. */
    @Composable
    private fun Song(s: String) = Row(Modifier.fillMaxWidth().clip(CARD).background(Color(0x33000000)).padding(16.dp, 16.dp, 18.dp, 16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Moving(modifier = Modifier.size(48.dp).clip(CircleShape).background(GLASS)) { Cover(it, "bars", 0, true) }
        val l = s.split("\n", limit = 2)
        Column(Modifier.weight(1f)) {
            Words(l[0], 17, Color.White, lines = if (l.size > 1) 1 else 2)          // long song names end in …, but a status message is shown whole
            if (l.size > 1) Words(l[1], 14, Color(0xCCFFFFFF), lines = 1)
        }
    }

    /** The real alarm may start while the preview is open. */
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); intent = i; if (preview) recreate() }

    override fun onResume() { super.onResume(); if (Ringing.screen === this) Ringing.front = true }
    override fun onPause() { if (Ringing.screen === this) Ringing.front = false; super.onPause() }
    private fun send(action: String) { if (preview) finishAndRemoveTask() else startService(Parts.alarm(this, action)) }
    /** The song Spotify has now, so the preview looks like the real thing. */
    private fun sample(): String = Spotify.session(this)?.takeIf { it.metadata != null }?.let(Spotify::title) ?: tr("ring.sample_song")

    override fun close() = finishAndRemoveTask()
    override fun refresh() {
        status = if (preview) sample() else Ringing.status
        now = System.currentTimeMillis()
    }
    override fun onDestroy() {
        if (Ringing.screen === this) Ringing.screen = null
        saved?.close()
        super.onDestroy()
    }

    companion object {
        /** Shows the screen without ringing; any button closes it. */
        fun preview(c: Context) = c.startActivity(Parts.ringScreen(c).putExtra("preview", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
