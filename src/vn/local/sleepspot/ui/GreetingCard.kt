package vn.local.sleepspot.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.Calendar
import java.util.Random
import vn.local.sleepspot.R
import vn.local.sleepspot.core.Greeting
import vn.local.sleepspot.core.tr
import vn.local.sleepspot.data.Prefs
import vn.local.sleepspot.ui.widget.Field
import vn.local.sleepspot.ui.widget.LocalSaved
import vn.local.sleepspot.ui.widget.LocalTheme
import vn.local.sleepspot.ui.widget.Motion
import vn.local.sleepspot.ui.widget.RingLook
import vn.local.sleepspot.ui.widget.Scenery
import vn.local.sleepspot.ui.widget.Small
import vn.local.sleepspot.ui.widget.Words
import vn.local.sleepspot.ui.widget.now

// What the alarm screen says: a new greeting every time, a ready-made one, or the user's own words.

/** One that could come up right now, for the preview. */
internal fun randomGreeting(): String = Greeting.random(Random(), Calendar.getInstance().get(Calendar.HOUR_OF_DAY), "")

internal fun LazyListScope.greetingCard() {
    fold("ringText", R.drawable.ic_edit, tr("look.ring_text"),
        { val s = LocalSaved.current; if (RingLook.chosen(s) == Greeting.RANDOM) tr("look.greeting_random") else RingLook.greeting(s, "").hello }) {
        val shell = LocalShell.current
        val s = LocalSaved.current
        val now = RingLook.chosen(s)
        var random by remember { mutableStateOf(randomGreeting()) }
        AsRinging(RingLook.greeting(s, random), Modifier.padding(top = 4.dp))
        if (now == Greeting.RANDOM) Small(tr("look.greeting_another"), Modifier.padding(top = 10.dp).fillMaxWidth()) { random = randomGreeting() }
        val ids = listOf(Greeting.RANDOM, Greeting.OWN) + Greeting.all()
        Options(R.drawable.ic_edit, tr("look.ring_text"), ids.size, ids.indexOf(now)) { i ->
            val id = ids[i]
            val pick = { Prefs.RING_HELLO[shell.a] = id }
            when (id) {
                Greeting.RANDOM -> GreetingTile(tr("look.greeting_random"), "?", id == now, pick)
                Greeting.OWN -> GreetingTile(tr("look.greeting_own"), if (RingLook.written(s)) RingLook.own(s).hello else tr("look.greeting_own_note"), id == now) { shell.writeGreeting() }
                else -> GreetingTile(tr("hello.${id}_note"), tr("hello.$id"), id == now, pick)
            }
        }
    }
    piece("song") {
        val a = LocalShell.current.a
        Box(Modifier.fillMaxWidth().clip(CARD).background(LocalTheme.current.card).padding(14.dp, 2.dp, 14.dp, 14.dp)) {
            Toggle(R.drawable.ic_music, tr("look.song_name"), tr("look.song_name_note"), Prefs.RING_SONG.now()) { Prefs.RING_SONG[a] = it }
        }
    }
}

@Composable
private fun GreetingTile(name: String, says: String, on: Boolean, pick: () -> Unit) = Tile(name, on, pick = pick) {
    Back(Modifier.height(84.dp)) { Words(says, if (says.length < 2) 30 else 14, Color.White, Modifier.padding(8.dp, 4.dp), TextAlign.Center, 3) }
}
/** As the alarm screen looks now. */
@Composable
private fun Back(modifier: Modifier, content: @Composable () -> Unit) =
    Scenery(RingLook.scene(RingLook.motion(LocalSaved.current), sky()), ringColors(), modifier.fillMaxWidth(), Motion.MIDDLE, align = Alignment.Center) { content() }

/** The words as they look on the alarm screen. */
@Composable
private fun AsRinging(w: RingLook.Words, modifier: Modifier) = Back(modifier) {
    Column(Modifier.padding(16.dp, 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Words(w.hello, 19, Color.White, align = TextAlign.Center)
        if (w.note.isNotEmpty()) Words(w.note, 14, Color(0xD9FFFFFF), Modifier.padding(top = 4.dp), TextAlign.Center)
    }
}

/** The user's own words. Nothing is kept until they are saved; saving nothing goes back to the usual greeting. */
internal fun Shell.writeGreeting() = show {
    val hello = rememberTextFieldState(saved[Prefs.RING_TEXT])
    val note = rememberTextFieldState(saved[Prefs.RING_NOTE])
    Header(R.drawable.ic_edit, tr("look.greeting_own"), tr("look.greeting_own_how"), Modifier.piece(0))
    AsRinging(RingLook.words(hello.text.trim().toString(), note.text.trim().toString()), Modifier.piece(14))
    Field(hello, tr("hello." + Greeting.usual()), Modifier.piece(10), 80)
    Field(note, tr("look.greeting_more"), Modifier.piece(10), 140)
    Buttons(tr("app.save")) {
        Prefs.RING_TEXT[a] = hello.text.trim().toString()
        Prefs.RING_NOTE[a] = note.text.trim().toString()
        Prefs.RING_HELLO[a] = Greeting.OWN
    }
}
