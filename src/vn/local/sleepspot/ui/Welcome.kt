package vn.local.sleepspot.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import vn.local.sleepspot.R
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Languages
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.ui.widget.Icon
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Pill
import vn.local.sleepspot.ui.widget.Words
import vn.local.sleepspot.ui.widget.now

/** Asked once, on a fresh install: the language, then three yes/no choices. All of them can be changed later. */
internal class Welcome(private val shell: Shell, private val done: () -> Unit) {
    private class Question(val icon: Int, val key: Prefs.Key<Boolean>, val text: String)
    private val questions = listOf(Question(R.drawable.ic_volume, Prefs.RAISE, "welcome.volume"), Question(R.drawable.ic_wifi, Prefs.WIFI, "welcome.wifi"),
        Question(R.drawable.ic_music, Prefs.PRELOAD, "welcome.preload"))
    private var step by mutableIntStateOf(0)         // 0 = the language, then the questions

    @Composable
    fun Show() {
        val t = LocalTheme.current
        BackHandler(step > 0) { step-- }             // on the first one the app closes as usual
        // Nothing underneath can be tapped
        Column(Modifier.fillMaxSize().background(t.bg).pointerInput(Unit) {}.padding(28.dp, 40.dp, 28.dp, 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0..questions.size) Box(Modifier.size(if (i == step) 28.dp else 8.dp, 8.dp).clip(CircleShape).background(if (i == step) t.accent else t.card))
            }
            AnimatedContent(step, Modifier.weight(1f), { (fadeIn(tween(260)) + slideInHorizontally(tween(260)) { if (targetState > initialState) it / 9 else -it / 9 }).togetherWith(fadeOut(tween(90))) }, label = "question") { n ->
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) { if (n == 0) Language() else Ask(questions[n - 1]) }
            }
        }
    }

    @Composable
    private fun ColumnScope.Language() {
        Spacer(Modifier.height(36.dp))
        Round(R.drawable.ic_moon)
        Title("SleepSpot", tr("welcome.language"))
        LanguageTiles(LocalTheme.current.card, Modifier.padding(top = 14.dp).weight(1f).verticalScroll(rememberScrollState()))
        Pill(tr("welcome.next"), Modifier.padding(top = 20.dp).fillMaxWidth(), main = true, act = ::next)
    }

    @Composable
    private fun ColumnScope.Ask(q: Question) {
        val t = LocalTheme.current
        val usual = q.key.now()                      // or the answer given before
        Spacer(Modifier.weight(1f))
        Round(q.icon)
        Title(tr(q.text), tr(q.text + "_why"))
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (yes in listOf(false, true)) Pill(tr(if (yes) "welcome.yes" else "welcome.no"), Modifier.weight(1f), main = yes == usual, bg = if (yes == usual) t.accent else t.card,
                fg = if (yes == usual) t.onAccent else t.text) { q.key.save(shell.a, yes); next() }
        }
    }

    private fun next() {
        if (step < questions.size) step++ else { Prefs.WELCOME.clear(shell.a); done() }
    }

    @Composable
    private fun Round(@DrawableRes icon: Int) = LocalTheme.current.let { t -> Box(Modifier.size(96.dp).clip(CircleShape).background(t.card), Alignment.Center) { Icon(icon, t.accent, 44.dp) } }

    @Composable
    private fun Title(big: String, small: String) {
        Words(big, 26, LocalTheme.current.text, Modifier.padding(top = 28.dp), TextAlign.Center)
        Words(small, 16, LocalTheme.current.dim, Modifier.padding(top = 14.dp), TextAlign.Center, spacing = 1.4f)
    }

    companion object {
        /** Call before anything is written to the settings: an empty file is what tells a new install from an update. */
        fun check(c: Context) {
            if (Prefs.of(c).all.isEmpty()) {
                Prefs.LANGUAGE.save(c, Languages.fromPhone(c))
                Prefs.WELCOME.save(c, true)
            }
        }
        fun due(c: Context): Boolean = Prefs.WELCOME[c]
    }
}
