package vn.local.sleepspot.ui

import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import vn.local.sleepspot.core.Lang
import vn.local.sleepspot.ui.widget.Saved
import vn.local.sleepspot.ui.widget.Theme

/** What the main window shows, and what its tabs may ask of it. */
class Shell(val a: ComponentActivity) {
    val saved = Saved(a)
    var theme by mutableStateOf(Theme.of(a))
    var language by mutableStateOf(Lang.id())
    var tab by mutableIntStateOf(SLEEP)
    /** When this tab was opened: its pieces come in one by one. */
    var opened by mutableLongStateOf(0L)
        private set
    /** On the first tab: false = "I go to bed at", true = "I want to wake at". */
    var wakeMode by mutableStateOf(false)
    /** The bedtime that was chosen there, 0 = now. */
    var bed by mutableLongStateOf(0L)
    internal val pages = List(4) { LazyListState() }
    internal val sheets = mutableStateListOf<Sheet>()

    /** Goes on once a minute. */
    var now by mutableLongStateOf(System.currentTimeMillis())
        private set
    private var news by mutableIntStateOf(0)
    /** Something changed that is not a setting: the network, a permission, what Spotify does. Whoever looks at those calls watch() first. */
    fun refresh() { now = System.currentTimeMillis(); news++ }
    fun watch() { news }

    /** Opens a tab at its top. */
    fun go(tab: Int) {
        this.tab = tab
        opened = SystemClock.uptimeMillis()
        pages[tab].requestScrollToItem(0)
    }
    /** Puts a sheet on top. */
    fun show(closed: () -> Unit = {}, content: @Composable SheetScope.() -> Unit) { sheets += Sheet(this, closed, content) }

    companion object {
        const val SLEEP = 0
        const val ALARM = 1
        const val LOOKS = 2
        const val SETTINGS = 3
    }
}

/** A panel that came up from the bottom. */
class Sheet internal constructor(private val shell: Shell, private val closed: () -> Unit, internal val content: @Composable SheetScope.() -> Unit) {
    internal val opened = SystemClock.uptimeMillis()
    val open get() = this in shell.sheets
    fun close() { if (shell.sheets.remove(this)) closed() }
}

/** What is on a sheet stands in a column, and can close the sheet. */
class SheetScope internal constructor(internal val sheet: Sheet, column: ColumnScope) : ColumnScope by column {
    val open get() = sheet.open
    fun close() = sheet.close()
}

val LocalShell = staticCompositionLocalOf<Shell> { error("no shell") }
