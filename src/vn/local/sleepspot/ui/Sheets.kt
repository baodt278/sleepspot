package vn.local.sleepspot.ui

import android.view.Gravity
import android.view.Window
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.ui.widget.Beating
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Pill

/** All open sheets, the last one on top. */
@Composable
internal fun Sheets(shell: Shell) { for (s in shell.sheets) key(s) { Panel(s, s === shell.sheets.lastOrNull()) } }

/** Rounded panel that slides up from the bottom. */
@Composable
private fun Panel(s: Sheet, top: Boolean) = Dialog({ s.close() }, DialogProperties(usePlatformDefaultWidth = false)) {
    val view = LocalView.current
    DisposableEffect(view) {
        (view.parent as? DialogWindowProvider)?.window?.settle()
        TestHands.roots += view
        onDispose { TestHands.roots -= view }
    }
    Beating(top) {
        CompositionLocalProvider(LocalPieces provides remember { Pieces(s.opened) }) {
            Column(Modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(28.dp)).background(LocalTheme.current.card).padding(20.dp, 22.dp, 20.dp, 20.dp)) { s.content(SheetScope(s, this)) }
        }
    }
}
private fun Window.settle() {
    setLayout(-1, -2)
    setGravity(Gravity.BOTTOM)
    setDimAmount(0.6f)
    @Suppress("DEPRECATION")
    setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN)
    setWindowAnimations(android.R.style.Animation_InputMethod)
}

/** Cancel on the left, the main button on the right. With close, the main button closes the sheet too. */
@Composable
internal fun SheetScope.Buttons(yes: String, close: Boolean = true, act: () -> Unit) = Row(Modifier.piece(20)) {
    Pill(tr("app.cancel"), Modifier.weight(2f)) { this@Buttons.close() }
    Pill(yes, Modifier.padding(start = 10.dp).weight(3f), main = true) { if (close) this@Buttons.close(); act() }
}
