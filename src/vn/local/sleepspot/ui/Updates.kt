package vn.local.sleepspot.ui

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlin.concurrent.thread
import vn.local.sleepspot.R
import vn.local.sleepspot.core.Lang
import vn.local.sleepspot.core.Release
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Journal
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.data.Ringing
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Words
import vn.local.sleepspot.ui.widget.tap
import vn.local.sleepspot.update.Updater

/** Asks for updates while the app is open and offers the one that was found. */
internal object Updates {
    private const val PAUSE = 60_000L            // between two looks when the app is opened again and again
    private const val ALARM_SOON = 10 * 60_000L
    private enum class Result { NONE, LATEST, READY, FAILED }

    private var busy by mutableStateOf(false)
    private var result by mutableStateOf(Result.NONE)        // of the last look
    private var found by mutableStateOf<String?>(null)       // a newer version that exists, downloaded or not
    private var looked = -PAUSE
    private var offered: String? = null          // the sheet opens by itself once for a version; the card stays

    fun ready(): Boolean = result == Result.READY
    /** What is known, in one line. */
    fun state(): String {
        val v = found
        if (busy) return if (v == null) tr("app.checking") else tr("update.loading", v)
        return when (result) {
            Result.READY -> tr("update.ready", v.orEmpty())
            Result.LATEST -> tr("update.up_to_date")
            Result.NONE -> tr("update.not_checked")
            Result.FAILED -> if (v == null) tr("update.failed") else tr("update.not_loaded", v)
        }
    }

    /** The card on top of the page, there for as long as a newer version is not installed. */
    fun LazyListScope.banner(shell: Shell) {
        val v = found ?: return
        piece("update", 0) {
            val t = LocalTheme.current
            Row(Modifier.padding(bottom = 18.dp).fillMaxWidth().tap { if (ready()) offer(shell, true) else check(shell, true) }.clip(CARD).background(t.accent).padding(14.dp, 12.dp, 16.dp, 12.dp),
                Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                Badge(R.drawable.ic_download, t.onAccent, t.accent)
                Column {
                    Words(tr("update.new_version", v), 16, t.onAccent)
                    Words(tr(if (busy) "update.card_loading" else if (ready()) "update.card_install" else "update.card_retry"), 13, t.onAccent)
                }
            }
        }
    }

    /** Called whenever the app comes to the front. */
    fun onOpen(shell: Shell) {
        val a = shell.a
        if (!Prefs.AUTO_UPDATE[a] || Ringing.on) return
        if (Prefs.AT[a] - System.currentTimeMillis() in 1 until ALARM_SOON) return
        if (Updater.ready(a) != null) { found = Prefs.UPDATE_NAME[a]; result = Result.READY }
        else if (ready()) { found = null; result = Result.NONE }
        if (ready()) offer(shell, false)
        if (SystemClock.elapsedRealtime() - looked > PAUSE) check(shell, false)
    }

    fun check(shell: Shell, asked: Boolean) {
        if (busy) return
        busy = true
        looked = SystemClock.elapsedRealtime()
        val a = shell.a
        val app = a.applicationContext
        thread {
            val done = try { if (Updater.fetch(app) { version -> app.mainExecutor.execute { found = version } }) Result.READY else Result.LATEST }
                catch (e: Exception) { Journal.warn("update", e); if (Updater.ready(app) != null) Result.READY else Result.FAILED }     // offline, but it was downloaded before
            app.mainExecutor.execute {
                busy = false
                result = done
                if (done == Result.READY) found = Prefs.UPDATE_NAME[app] else if (done == Result.LATEST) found = null
                if (ready() && !a.isDestroyed && a.hasWindowFocus()) offer(shell, asked)
            }
        }
    }

    fun offer(shell: Shell, asked: Boolean) {
        val a = shell.a
        val version = Prefs.UPDATE_NAME[a]
        if (!asked && version == offered) return
        offered = version
        Updater.quiet(a)
        shell.show {
            val t = LocalTheme.current
            Header(R.drawable.ic_download, tr("update.new_version", version), tr("update.new_version_note"), Modifier.piece(0))
            Box(Modifier.piece(14).height(200.dp).clip(RoundedCornerShape(14.dp)).background(t.bg).verticalScroll(rememberScrollState()).padding(14.dp, 12.dp)) {
                Words(Release.notes(Prefs.UPDATE_NOTES[a], Lang.id()), 14, t.text, font = FontFamily.Default)
            }
            Buttons(tr("update.install")) { Updater.install(a) }
        }
    }
}
