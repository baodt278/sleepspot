package vn.local.sleepspot.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import vn.local.sleepspot.R
import vn.local.sleepspot.core.Lang
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Languages
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Motion
import vn.local.sleepspot.ui.widget.Scenery
import vn.local.sleepspot.ui.widget.Words
import vn.local.sleepspot.ui.widget.cardScene
import vn.local.sleepspot.ui.widget.tap

/** The languages as tiles, each one greeting in its own words. Used on first launch and in the Settings tab. */
@Composable
internal fun LanguageTiles(bg: Color, modifier: Modifier = Modifier) {
    val a = LocalShell.current.a
    val t = LocalTheme.current
    val l = remember { Languages.all(a) }
    Grid(l.size, modifier) { i ->
        val it = l[i]
        val on = it.id == Lang.id()
        Tile(it.name, on, bg = bg, note = if (on) tr("welcome.language_on") else Languages.translated(it.id), pick = { Prefs.LANGUAGE.save(a, it.id) }) {
            Scenery(cardScene(), if (on) t.ring else t.sleep, Modifier.fillMaxWidth().height(84.dp), Motion.MIDDLE, i, Alignment.Center) {
                Words(it.hello, 17, Color.White, Modifier.padding(horizontal = 8.dp), TextAlign.Center, 2)
            }
        }
    }
}

/** The card in the Settings tab; it opens the sheet below. */
@Composable
internal fun LanguageRow() {
    val shell = LocalShell.current
    val t = LocalTheme.current
    // "Language" stays readable for someone who picked one they cannot read
    val title = tr("settings.language")
    val now = remember { Languages.all(shell.a).firstOrNull { it.id == Lang.id() }?.name ?: Lang.id() }
    Row(Modifier.fillMaxWidth().tap { shell.chooseLanguage() }.clip(CARD).background(t.card).padding(14.dp, 14.dp, 18.dp, 14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Badge(R.drawable.ic_language)
        Label(if (title == "Language") title else "$title · Language", now, Modifier.weight(1f))
        Words("›", 26, t.dim)
    }
}

internal fun Shell.chooseLanguage() = show { Everything(R.drawable.ic_language, tr("welcome.language"), 1, 0) { LanguageTiles(LocalTheme.current.bg) } }
