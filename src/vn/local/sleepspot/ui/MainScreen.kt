package vn.local.sleepspot.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vn.local.sleepspot.R
import vn.local.sleepspot.alarm.Alarms
import vn.local.sleepspot.alarm.Backup
import vn.local.sleepspot.core.Lang
import vn.local.sleepspot.core.SleepPlan.MIN
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Languages
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.spotify.Net
import vn.local.sleepspot.spotify.Preload
import vn.local.sleepspot.spotify.TrialPlay
import vn.local.sleepspot.ui.widget.Beating
import vn.local.sleepspot.ui.widget.Clicks
import vn.local.sleepspot.ui.widget.Icon
import vn.local.sleepspot.ui.widget.LocalSaved
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Theme
import vn.local.sleepspot.ui.widget.Words
import vn.local.sleepspot.ui.widget.now
import vn.local.sleepspot.ui.widget.tap
import vn.local.sleepspot.update.Updater

/** The main window: the four tabs, the bar to switch between them, and the first-run questions on top. */
open class MainScreen : ComponentActivity() {
    private lateinit var shell: Shell
    private var welcome by mutableStateOf<Welcome?>(null)
    private var before by mutableStateOf<Bitmap?>(null)          // the look that is fading away
    private val h = Handler(Looper.getMainLooper())
    private val everyMinute = Runnable { shell.refresh(); nextMinute() }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Welcome.check(this)
        Languages.use(this)
        Clicks.load(this)
        shell = Shell(this)
        dress()
        shell.go(b?.getInt("tab") ?: intent.getIntExtra("tab", Shell.SLEEP))
        if (b != null) shell.pages[shell.tab].requestScrollToItem(b.getInt("piece"), b.getInt("y")) else scroll(intent)
        if (Welcome.due(this)) welcome = Welcome(shell, ::welcomed)
        setContent { Window() }
    }
    private fun dress() = shell.theme.let { Theme.dress(this, it.bg, it.bg, it.card, it.light) }

    /** All questions answered. Without the permissions the alarm cannot play, so go there next. */
    private fun welcomed() {
        welcome = null
        shell.go(if (Permissions.missing(this)) Shell.SETTINGS else Shell.SLEEP)
        Updates.onOpen(shell)
    }

    override fun onSaveInstanceState(b: Bundle) {
        super.onSaveInstanceState(b)
        val page = shell.pages[shell.tab]
        b.putInt("tab", shell.tab); b.putInt("piece", page.firstVisibleItemIndex); b.putInt("y", page.firstVisibleItemScrollOffset)
    }
    override fun onNewIntent(i: Intent) {
        super.onNewIntent(i)
        if (i.hasExtra("tab")) shell.tab = i.getIntExtra("tab", Shell.SLEEP)
        scroll(i)
    }
    private fun scroll(i: Intent) { if (i.hasExtra("y")) shell.pages[shell.tab].requestScrollToItem(0, i.getIntExtra("y", 0)) }

    override fun onResume() {
        super.onResume()
        Alarms.look(this)
        Preload.back(this)
        Preload.front = shell::refresh
        TrialPlay.back()
        shell.refresh()
        nextMinute()
        shell.demo(demo)
        demo = 0
        Updater.schedule(this)
        Preload.warm(this)
        if (welcome == null) Updates.onOpen(shell)
        WeatherCard.onOpen(shell)
    }
    private fun nextMinute() { h.postDelayed(everyMinute, MIN - System.currentTimeMillis() % MIN + 50) }
    override fun onPause() { Preload.front = null; Backup.quiet(); h.removeCallbacks(everyMinute); super.onPause() }
    override fun onWindowFocusChanged(on: Boolean) { super.onWindowFocusChanged(on); Net.focused = on }
    override fun onDestroy() { shell.saved.close(); super.onDestroy() }

    /** Changes the look or the language with a cross-fade instead of a flash. */
    private fun swap() {
        // The graphics chip copies what it has on the screen anyway; to paint it all once more would take several pictures' time
        val all = window.decorView
        val at = findViewById<View>(android.R.id.content)
        if (all.width == 0 || !hasWindowFocus() && shell.sheets.isEmpty()) { changed(null); return }
        val place = IntArray(2)
        at.getLocationInWindow(place)
        val b = Bitmap.createBitmap(at.width, at.height, Bitmap.Config.ARGB_8888)
        PixelCopy.request(window, Rect(place[0], place[1], place[0] + at.width, place[1] + at.height), b, { if (!isDestroyed) changed(b.takeIf { _ -> it == PixelCopy.SUCCESS }) }, h)
    }
    private fun changed(old: Bitmap?) {
        before = old
        Languages.use(this)
        shell.language = Lang.id()
        shell.theme = Theme.of(this)
        dress()
    }

    @Composable
    private fun Window() = CompositionLocalProvider(LocalShell provides shell, LocalSaved provides shell.saved, LocalTheme provides shell.theme) {
        val view = LocalView.current
        DisposableEffect(view) { TestHands.roots += view; onDispose { TestHands.roots -= view } }
        val theme = Prefs.THEME.now()
        val language = Prefs.LANGUAGE.now()
        LaunchedEffect(theme, language) { if (Theme.of(this@MainScreen) !== shell.theme || language != shell.language) swap() }
        // Every text is looked up again in another language
        key(shell.language) {
            Beating(shell.sheets.isEmpty()) {
                Box(Modifier.fillMaxSize().background(LocalTheme.current.bg)) {
                    val w = welcome
                    if (w != null) w.Show() else Tabs()
                    before?.let { Fading(it) }
                }
            }
            Sheets(shell)
        }
    }

    @Composable
    private fun Fading(b: Bitmap) {
        val at = remember(b) { Animatable(1f) }
        LaunchedEffect(b) { at.animateTo(0f, tween(380, 40)); before = null }
        // Takes the taps on what is still changing
        Image(remember(b) { b.asImageBitmap() }, null, Modifier.fillMaxSize().graphicsLayer { alpha = at.value }.pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } })
    }

    @Composable
    private fun Tabs() = Column {
        val kept = rememberSaveableStateHolder()
        Box(Modifier.weight(1f)) {
            kept.SaveableStateProvider(shell.tab) {
                CompositionLocalProvider(LocalPieces provides remember(shell.opened) { Pieces(shell.opened) }) {
                    LazyColumn(Modifier.fillMaxSize().testTag("Page"), shell.pages[shell.tab], PaddingValues(20.dp, 24.dp, 20.dp, 28.dp), cacheWindow = AHEAD) {
                        if (shell.tab != Shell.SETTINGS) with(Updates) { banner(shell) }          // that tab has its own card for it
                        when (shell.tab) { Shell.SLEEP -> sleepTab(shell); Shell.ALARM -> alarmTab(shell); Shell.LOOKS -> looksTab(shell); else -> settingsTab(shell) }
                    }
                }
            }
        }
        val t = LocalTheme.current
        Row(Modifier.fillMaxWidth().height(68.dp).background(t.card)) {
            for ((i, tab) in TABS.withIndex()) {
                val color = if (i == shell.tab) t.accent else t.dim
                Column(Modifier.weight(1f).fillMaxHeight().tap(role = Role.Tab) { shell.go(i) }.semantics(mergeDescendants = true) { selected = i == shell.tab },
                    Arrangement.Center, Alignment.CenterHorizontally) {
                    Icon(tab.first, color, 24.dp)
                    Words(tr(tab.second), 12, color)
                }
            }
        }
    }

    companion object {
        private val TABS = listOf(R.drawable.ic_moon to "app.tab_sleep", R.drawable.ic_alarm to "app.tab_alarm",
            R.drawable.ic_palette to "app.tab_look", R.drawable.ic_tune to "app.tab_settings")
        /** Cards are made one screen ahead, a little in every pause between two pictures, and kept one screen behind: making one at the last moment shows as a hitch. */
        private val AHEAD = LazyLayoutCacheWindow(aheadFraction = 1f, behindFraction = 1f, isNonScrollCachingEnabled = true)
        /** Set only by TestReceiver, to look at the sheets without touching the phone. */
        var demo = 0
    }
}
